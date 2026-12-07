package com.example.data.local

import com.squareup.moshi.JsonClass

enum class StockHealth {
  HEALTHY,
  LOW,
  CRITICAL,
}

enum class ReorderStatus {
  PENDING,
  APPROVED,
  SENT,
  RECEIVED,
  CANCELLED,
}

enum class MovementType(val label: String, val isOutbound: Boolean) {
  SALE("Sale", true),
  RECEIVE("Receive", false),
  RETURN("Return", false),
  DAMAGED("Damaged", true),
  LOST("Lost", true),
  DISCREPANCY("Discrepancy", false),
  RESERVE("Reserve", true),
  TRANSFER("Transfer", false),
}

enum class WorkspaceRole(val label: String, val subtitle: String) {
  OWNER("Owner", "Full admin, team roles, pricing, deletes & billing"),
  MANAGER("Manager", "Add/edit SKUs, warehouses, fleets & approve POs"),
  EMPLOYEE("Employee", "Floor operator: scan SKUs, adjust stock & request POs");

  val canManageTeam: Boolean
    get() = this == OWNER

  val canDeleteRecords: Boolean
    get() = this == OWNER

  val canRestoreBackup: Boolean
    get() = this == OWNER

  val canManageCatalog: Boolean
    get() = this == OWNER || this == MANAGER

  val canManageWarehousesAndOps: Boolean
    get() = this == OWNER || this == MANAGER

  val canApproveOrders: Boolean
    get() = this == OWNER || this == MANAGER

  val canAdjustStock: Boolean
    get() = true

  val canRequestPendingOrder: Boolean
    get() = true

  companion object {
    fun fromString(raw: String?): WorkspaceRole =
      when (raw?.trim()?.uppercase(java.util.Locale.US)) {
        "OWNER" -> OWNER
        "MANAGER" -> MANAGER
        else -> EMPLOYEE
      }

    fun normalizeEmail(email: String): String = email.trim().lowercase(java.util.Locale.US)
  }
}

data class WorkspaceMembership(
  val email: String = "",
  val displayName: String = "",
  val role: WorkspaceRole = WorkspaceRole.EMPLOYEE,
  val status: String = "ACTIVE",
  val ownerUid: String = "",
  val ownerName: String = "",
  val organizationName: String = "",
  val updatedAtMillis: Long = 0L,
) {
  val isActive: Boolean
    get() = status.equals("ACTIVE", ignoreCase = true)
}

data class SharedWorkspaceSummary(
  val ownerUid: String = "",
  val ownerName: String = "",
  val organizationName: String = "",
  val memberEmail: String = "",
  val role: WorkspaceRole = WorkspaceRole.EMPLOYEE,
  val status: String = "ACTIVE",
  val updatedAtMillis: Long = 0L,
) {
  val isActive: Boolean
    get() = status.equals("ACTIVE", ignoreCase = true)

  val displayTitle: String
    get() = organizationName.ifBlank { ownerName.ifBlank { "Shared Organization" } }
}

@JsonClass(generateAdapter = true)
data class InventoryItem(
  val docId: String = "",
  val sku: String = "",
  val name: String = "",
  val category: String = "",
  val supplier: String = "",
  val quantity: Int = 0,
  val reorderPoint: Int = 10,
  val reorderQuantity: Int = 25,
  val dailyUsageRate: Double = 1.0,
  val leadTimeDays: Int = 3,
  val unitCost: Double = 0.0,
  val sellingPrice: Double = 0.0,
  val reserveQuantity: Int = 0,
  val batchCode: String = "",
  val expiryDateMillis: Long? = null,
  val binLocation: String = "",
  val warehouseQuantities: Map<String, Int> = emptyMap(),
  val warehouseBins: Map<String, String> = emptyMap(),
  val autoReorderEnabled: Boolean = true,
  val hsnCode: String = "",
  val gstRatePercent: Int = 18,
  val updatedAtMillis: Long = 0L,
) {
  val id: String
    get() = docId

  val health: StockHealth
    get() =
      when {
        quantity <= 0 || quantity <= (reorderPoint / 2).coerceAtLeast(1) -> StockHealth.CRITICAL
        quantity <= reorderPoint -> StockHealth.LOW
        else -> StockHealth.HEALTHY
      }

  val daysOfCover: Int
    get() =
      if (dailyUsageRate <= 0.0) 999
      else (quantity / dailyUsageRate).toInt().coerceAtLeast(0)

  val totalValue: Double
    get() = quantity * unitCost

  val unitGstAmount: Double
    get() = unitCost * (gstRatePercent.coerceIn(0, 28) / 100.0)

  val totalGstCreditValue: Double
    get() = quantity * unitGstAmount

  val marginPercent: Int
    get() =
      if (sellingPrice <= 0.0) 0
      else (((sellingPrice - unitCost) / sellingPrice) * 100.0).toInt().coerceIn(0, 99)

  fun daysUntilExpiry(nowMillis: Long = System.currentTimeMillis()): Int? {
    val exp = expiryDateMillis ?: return null
    return ((exp - nowMillis) / 86_400_000L).toInt()
  }

  fun binForWarehouse(warehouseName: String): String =
    warehouseBins[warehouseName]?.takeIf { it.isNotBlank() } ?: binLocation
}

@JsonClass(generateAdapter = true)
data class StockMovement(
  val docId: String = "",
  val itemDocId: String = "",
  val itemName: String = "",
  val sku: String = "",
  val type: String = MovementType.SALE.label,
  val delta: Int = 0,
  val resultingQuantity: Int = 0,
  val reason: String = "",
  val actor: String = "",
  val warehouseName: String = "",
  val timestampMillis: Long = System.currentTimeMillis(),
) {
  val id: String
    get() = docId
}

@JsonClass(generateAdapter = true)
data class ReorderOrder(
  val docId: String = "",
  val itemDocId: String = "",
  val itemName: String = "",
  val sku: String = "",
  val supplier: String = "",
  val orderQuantity: Int = 1,
  val estimatedCost: Double = 0.0,
  val status: String = ReorderStatus.PENDING.name,
  val autoGenerated: Boolean = false,
  val rationale: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
) {
  val id: String
    get() = docId

  val statusEnum: ReorderStatus
    get() = ReorderStatus.entries.firstOrNull { it.name == status } ?: ReorderStatus.PENDING

  val requiresEWayBill: Boolean
    get() = estimatedCost >= 50_000.0
}

@JsonClass(generateAdapter = true)
data class WarehouseLocation(
  val docId: String = "",
  val name: String = "",
  val code: String = "",
  val binsCsv: String = "",
  val primaryLocation: Boolean = false,
) {
  val id: String
    get() = docId.ifBlank { name }

  fun parsedBins(): List<String> =
    binsCsv
      .split(",")
      .map { it.trim().uppercase() }
      .filter { it.isNotEmpty() }
      .distinct()
}

@JsonClass(generateAdapter = true)
data class ProductBatch(
  val docId: String = "",
  val itemDocId: String = "",
  val sku: String = "",
  val itemName: String = "",
  val code: String = "",
  val quantity: Int = 0,
  val expiryDateMillis: Long? = null,
) {
  val id: String
    get() = docId

  fun daysUntilExpiry(nowMillis: Long = System.currentTimeMillis()): Int? {
    val exp = expiryDateMillis ?: return null
    return ((exp - nowMillis) / 86_400_000L).toInt()
  }
}

@JsonClass(generateAdapter = true)
data class DeliveryVehicle(
  val docId: String = "",
  val plate: String = "",
  val vehicleType: String = "",
  val supplier: String = "",
  val dayOffset: Int = 0,
  val hour: Int = 9,
  val minute: Int = 0,
  val dock: String = "D1",
  val cargoSummary: String = "",
  val cargoPairs: String = "",
) {
  val id: String
    get() = docId

  fun parsedCargo(): List<Pair<String, Int>> =
    cargoPairs
      .split(";")
      .mapNotNull { token ->
        val parts = token.split(":")
        val qty = parts.getOrNull(1)?.toIntOrNull()
        if (parts.size == 2 && parts[0].isNotBlank() && qty != null) parts[0] to qty else null
      }

  fun formattedTime(): String =
    "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
}

@JsonClass(generateAdapter = true)
data class BackupSupplier(
  val docId: String = "",
  val mainSupplier: String = "",
  val backupName: String = "",
  val leadTimeDays: Int = 2,
  val priceDeltaLabel: String = "+0%",
) {
  val id: String
    get() = docId
}
