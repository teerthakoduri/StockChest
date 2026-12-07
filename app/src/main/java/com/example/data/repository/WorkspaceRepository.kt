package com.example.data.repository

import com.example.data.local.BackupSupplier
import com.example.data.local.DeliveryVehicle
import com.example.data.local.InventoryItem
import com.example.data.local.MovementType
import com.example.data.local.ProductBatch
import com.example.data.local.ReorderOrder
import com.example.data.local.SharedWorkspaceSummary
import com.example.data.local.StockMovement
import com.example.data.local.WarehouseLocation
import com.example.data.local.WorkspaceMembership
import com.example.data.local.WorkspaceRole
import kotlinx.coroutines.flow.Flow

interface WorkspaceRepository {
  val items: Flow<List<InventoryItem>>
  val movements: Flow<List<StockMovement>>
  val orders: Flow<List<ReorderOrder>>
  val warehouses: Flow<List<WarehouseLocation>>
  val batches: Flow<List<ProductBatch>>
  val vehicles: Flow<List<DeliveryVehicle>>
  val backupSuppliers: Flow<List<BackupSupplier>>
  val teamMembers: Flow<List<WorkspaceMembership>>
  val sharedWorkspaces: Flow<List<SharedWorkspaceSummary>>
  val workspaceProfile: Flow<Pair<String, String>>
  val currentUserMemberRole: Flow<WorkspaceRole?>

  suspend fun ensureOwnWorkspaceProfile(preferredOrgName: String? = null)
  suspend fun updateOrganizationName(name: String): TransactionOutcome
  suspend fun grantMemberAccess(
    email: String,
    displayName: String,
    role: WorkspaceRole,
    organizationName: String,
  ): TransactionOutcome
  suspend fun revokeMemberAccess(memberEmail: String): TransactionOutcome
  suspend fun removeMemberAccess(memberEmail: String): TransactionOutcome

  suspend fun saveItem(
    item: InventoryItem,
    selectedWarehouse: String,
    actor: String = "",
  ): Result<Pair<String, ReorderOrder?>>
  suspend fun deleteItem(itemDocId: String): Result<Unit>
  suspend fun adjustStock(
    itemDocId: String,
    delta: Int,
    reason: String,
    actor: String = "",
  ): TransactionOutcome
  suspend fun recordTransaction(
    itemDocId: String,
    type: MovementType,
    amountOrCount: Int,
    reason: String,
    actor: String = "",
    warehouseName: String = "",
  ): TransactionOutcome
  suspend fun releaseReserve(itemDocId: String, actor: String = ""): TransactionOutcome
  suspend fun holdReserve(
    itemDocId: String,
    amount: Int = 10,
    actor: String = "",
  ): TransactionOutcome

  suspend fun addWarehouse(name: String, code: String, binsCsv: String): TransactionOutcome
  suspend fun updateWarehouseBins(warehouseDocId: String, binsCsv: String): TransactionOutcome
  suspend fun transferWarehouseStock(
    itemDocId: String,
    fromWarehouse: String,
    toWarehouse: String,
    toBin: String,
    quantity: Int,
    actor: String = "",
  ): TransactionOutcome

  suspend fun addBatch(
    itemDocId: String,
    code: String,
    quantity: Int,
    expiryDateMillis: Long?,
    actor: String = "",
  ): TransactionOutcome

  suspend fun addVehicle(
    plate: String,
    vehicleType: String,
    supplier: String,
    dayOffset: Int,
    hour: Int,
    minute: Int,
    dock: String,
    cargoSummary: String,
    cargoPairs: String,
  ): TransactionOutcome

  suspend fun addBackupSupplier(
    mainSupplier: String,
    backupName: String,
    leadTimeDays: Int,
    priceDeltaLabel: String,
  ): TransactionOutcome
  suspend fun switchSupplierToBackup(mainSupplier: String): TransactionOutcome

  suspend fun applyForecastTuning(
    itemDocId: String,
    recommendedReorderPoint: Int,
    recommendedOrderQty: Int,
    rationale: String,
  ): ReorderOrder?
  suspend fun runAutoReorderSweep(): List<ReorderOrder>
  suspend fun createLeadTimeSuggestedPo(itemDocId: String): TransactionOutcome
  suspend fun applyClearanceDiscount(itemDocId: String, discountPercent: Int = 20): TransactionOutcome
  suspend fun createManualOrder(item: InventoryItem, quantity: Int, rationale: String): ReorderOrder

  suspend fun approveOrder(orderDocId: String)
  suspend fun approveAllPending()
  suspend fun markOrderSent(orderDocId: String)
  suspend fun receiveOrder(orderDocId: String, actor: String = "")
  suspend fun cancelOrder(orderDocId: String)

  suspend fun exportInventoryCsv(): String
  suspend fun exportMovementsCsv(): String
  suspend fun exportBackupJson(): String
  suspend fun restoreBackupJson(json: String): TransactionOutcome
  suspend fun buildExecutiveSummaryReport(): String

  suspend fun deleteAllUserCloudData(
    personalUid: String = "",
    personalEmail: String = "",
  ): Result<Unit>
}
