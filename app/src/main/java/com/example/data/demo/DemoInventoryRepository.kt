package com.example.data.demo

import android.content.Context
import com.example.data.local.BackupSupplier
import com.example.data.local.DeliveryVehicle
import com.example.data.local.InventoryItem
import com.example.data.local.MovementType
import com.example.data.local.ProductBatch
import com.example.data.local.ReorderOrder
import com.example.data.local.ReorderStatus
import com.example.data.local.SharedWorkspaceSummary
import com.example.data.local.StockMovement
import com.example.data.local.WarehouseLocation
import com.example.data.local.WorkspaceMembership
import com.example.data.local.WorkspaceRole
import com.example.data.repository.StockMath
import com.example.data.repository.StockPulseBackup
import com.example.data.repository.TransactionOutcome
import com.example.data.repository.WorkspaceRepository
import com.example.util.IndiaFormat
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface DemoStatePersistence {
  fun readJson(): String?
  fun writeJson(json: String)
  fun clear()
}

class SharedPrefsDemoPersistence(context: Context) : DemoStatePersistence {
  private val prefs =
    context.applicationContext.getSharedPreferences(PREFS_DEMO_NAME, Context.MODE_PRIVATE)

  override fun readJson(): String? = prefs.getString(KEY_DEMO_SNAPSHOT, null)

  override fun writeJson(json: String) {
    prefs.edit().putString(KEY_DEMO_SNAPSHOT, json).apply()
  }

  override fun clear() {
    prefs.edit().remove(KEY_DEMO_SNAPSHOT).apply()
  }

  companion object {
    private const val PREFS_DEMO_NAME = "stockchest_demo_workspace_v1"
    private const val KEY_DEMO_SNAPSHOT = "demo_snapshot_json"
  }
}

@JsonClass(generateAdapter = true)
data class DemoMemberDto(
  val email: String = "",
  val displayName: String = "",
  val roleName: String = WorkspaceRole.EMPLOYEE.name,
  val status: String = "ACTIVE",
  val updatedAtMillis: Long = 0L,
)

@JsonClass(generateAdapter = true)
data class DemoPersistedSnapshot(
  val organizationName: String = DemoSampleDataProvider.DEMO_ORG_NAME,
  val ownerDisplayName: String = DemoSampleDataProvider.DEMO_USER_NAME,
  val demoRoleName: String = WorkspaceRole.OWNER.name,
  val backup: StockPulseBackup = StockPulseBackup(),
  val members: List<DemoMemberDto> = emptyList(),
)

/**
 * 100% isolated offline repository for StockChest Demo Mode.
 * Zero Firebase / Firestore / Auth dependencies: reads and mutates only in-memory StateFlows
 * backed by an optional device-local SharedPreferences JSON snapshot.
 */
class DemoInventoryRepository(
  private val persistence: DemoStatePersistence? = null,
) : WorkspaceRepository {

  private val mutex = Mutex()
  private val moshi = Moshi.Builder().build()
  private val backupAdapter by lazy { moshi.adapter(StockPulseBackup::class.java).indent("  ") }
  private val snapshotAdapter by lazy { moshi.adapter(DemoPersistedSnapshot::class.java) }

  private val _items = MutableStateFlow<List<InventoryItem>>(emptyList())
  private val _movements = MutableStateFlow<List<StockMovement>>(emptyList())
  private val _orders = MutableStateFlow<List<ReorderOrder>>(emptyList())
  private val _warehouses = MutableStateFlow<List<WarehouseLocation>>(emptyList())
  private val _batches = MutableStateFlow<List<ProductBatch>>(emptyList())
  private val _vehicles = MutableStateFlow<List<DeliveryVehicle>>(emptyList())
  private val _backupSuppliers = MutableStateFlow<List<BackupSupplier>>(emptyList())
  private val _teamMembers = MutableStateFlow<List<WorkspaceMembership>>(emptyList())
  private val _workspaceProfile =
    MutableStateFlow(DemoSampleDataProvider.DEMO_ORG_NAME to DemoSampleDataProvider.DEMO_USER_NAME)
  private val _demoRole = MutableStateFlow(WorkspaceRole.OWNER)

  val demoRole: Flow<WorkspaceRole> = _demoRole.asStateFlow()

  override val items: Flow<List<InventoryItem>> = _items.asStateFlow()
  override val movements: Flow<List<StockMovement>> = _movements.asStateFlow()
  override val orders: Flow<List<ReorderOrder>> = _orders.asStateFlow()
  override val warehouses: Flow<List<WarehouseLocation>> = _warehouses.asStateFlow()
  override val batches: Flow<List<ProductBatch>> = _batches.asStateFlow()
  override val vehicles: Flow<List<DeliveryVehicle>> = _vehicles.asStateFlow()
  override val backupSuppliers: Flow<List<BackupSupplier>> = _backupSuppliers.asStateFlow()
  override val teamMembers: Flow<List<WorkspaceMembership>> = _teamMembers.asStateFlow()
  override val sharedWorkspaces: Flow<List<SharedWorkspaceSummary>> = flowOf(emptyList())
  override val workspaceProfile: Flow<Pair<String, String>> = _workspaceProfile.asStateFlow()
  override val currentUserMemberRole: Flow<WorkspaceRole?> = _demoRole.asStateFlow()

  init {
    loadInitialState()
  }

  private fun loadInitialState() {
    val restored =
      persistence?.readJson()?.let { raw ->
        runCatching { snapshotAdapter.fromJson(raw) }.getOrNull()
      }
    if (restored != null && restored.backup.items.isNotEmpty()) {
      applySnapshot(restored)
    } else {
      val seed = DemoSampleDataProvider.buildDefaultSeed()
      applySeed(seed, WorkspaceRole.OWNER)
      persistCurrentState()
    }
  }

  private fun applySeed(seed: DemoSeedBundle, role: WorkspaceRole) {
    _items.value = seed.backup.items.sortedBy { it.quantity }
    _movements.value = seed.backup.movements.sortedByDescending { it.timestampMillis }
    _orders.value = seed.backup.orders.sortedByDescending { it.createdAtMillis }
    _warehouses.value = seed.backup.warehouses.sortedBy { it.name.lowercase(Locale.US) }
    _batches.value = seed.backup.batches.sortedBy { it.expiryDateMillis ?: Long.MAX_VALUE }
    _vehicles.value = seed.backup.vehicles.sortedBy { it.dayOffset }
    _backupSuppliers.value = seed.backup.backupSuppliers.sortedBy { it.mainSupplier.lowercase(Locale.US) }
    _teamMembers.value = seed.teamMembers.sortedBy { it.email }
    _workspaceProfile.value = seed.organizationName to seed.ownerDisplayName
    _demoRole.value = role
  }

  private fun applySnapshot(snapshot: DemoPersistedSnapshot) {
    _items.value = snapshot.backup.items.sortedBy { it.quantity }
    _movements.value = snapshot.backup.movements.sortedByDescending { it.timestampMillis }
    _orders.value = snapshot.backup.orders.sortedByDescending { it.createdAtMillis }
    _warehouses.value = snapshot.backup.warehouses.sortedBy { it.name.lowercase(Locale.US) }
    _batches.value = snapshot.backup.batches.sortedBy { it.expiryDateMillis ?: Long.MAX_VALUE }
    _vehicles.value = snapshot.backup.vehicles.sortedBy { it.dayOffset }
    _backupSuppliers.value =
      snapshot.backup.backupSuppliers.sortedBy { it.mainSupplier.lowercase(Locale.US) }
    _teamMembers.value =
      snapshot.members.map { dto ->
        WorkspaceMembership(
          email = dto.email,
          displayName = dto.displayName,
          role = WorkspaceRole.fromString(dto.roleName),
          status = dto.status,
          ownerUid = DemoSampleDataProvider.DEMO_USER_ID,
          ownerName = snapshot.ownerDisplayName,
          organizationName = snapshot.organizationName,
          updatedAtMillis = dto.updatedAtMillis,
        )
      }.sortedBy { it.email }
    _workspaceProfile.value = snapshot.organizationName to snapshot.ownerDisplayName
    _demoRole.value = WorkspaceRole.fromString(snapshot.demoRoleName)
  }

  private fun persistCurrentState() {
    val store = persistence ?: return
    val prof = _workspaceProfile.value
    val snapshot =
      DemoPersistedSnapshot(
        organizationName = prof.first,
        ownerDisplayName = prof.second,
        demoRoleName = _demoRole.value.name,
        backup =
          StockPulseBackup(
            app = "StockChest Demo",
            version = 4,
            createdAtMillis = System.currentTimeMillis(),
            items = _items.value,
            movements = _movements.value,
            orders = _orders.value,
            warehouses = _warehouses.value,
            batches = _batches.value,
            vehicles = _vehicles.value,
            backupSuppliers = _backupSuppliers.value,
          ),
        members =
          _teamMembers.value.map {
            DemoMemberDto(
              email = it.email,
              displayName = it.displayName,
              roleName = it.role.name,
              status = it.status,
              updatedAtMillis = it.updatedAtMillis,
            )
          },
      )
    runCatching { store.writeJson(snapshotAdapter.toJson(snapshot)) }
  }

  fun currentDemoRole(): WorkspaceRole = _demoRole.value

  suspend fun setDemoRole(role: WorkspaceRole) =
    mutex.withLock {
      _demoRole.value = role
      persistCurrentState()
    }

  suspend fun resetDemoData(): TransactionOutcome =
    mutex.withLock {
      persistence?.clear()
      val seed = DemoSampleDataProvider.buildDefaultSeed()
      applySeed(seed, WorkspaceRole.OWNER)
      persistCurrentState()
      TransactionOutcome(true, "Demo workspace reset to fresh Indian sample data (Owner role).")
    }

  override suspend fun ensureOwnWorkspaceProfile(preferredOrgName: String?) {
    if (!preferredOrgName.isNullOrBlank()) {
      mutex.withLock {
        val currentOwner = _workspaceProfile.value.second
        _workspaceProfile.value = preferredOrgName.trim().take(120) to currentOwner
        persistCurrentState()
      }
    }
  }

  override suspend fun updateOrganizationName(name: String): TransactionOutcome =
    mutex.withLock {
      if (_demoRole.value != WorkspaceRole.OWNER) {
        return@withLock TransactionOutcome(false, "Demo RBAC: only the Owner can rename the organization.")
      }
      val cleanOrg = name.trim().take(120)
      if (cleanOrg.isEmpty()) {
        return@withLock TransactionOutcome(false, "Enter an organization or store name.")
      }
      val ownerName = _workspaceProfile.value.second
      _workspaceProfile.value = cleanOrg to ownerName
      _teamMembers.value =
        _teamMembers.value.map {
          it.copy(organizationName = cleanOrg, updatedAtMillis = System.currentTimeMillis())
        }
      persistCurrentState()
      TransactionOutcome(true, "Demo organization updated to $cleanOrg (local only)")
    }

  override suspend fun grantMemberAccess(
    email: String,
    displayName: String,
    role: WorkspaceRole,
    organizationName: String,
  ): TransactionOutcome =
    mutex.withLock {
      if (_demoRole.value != WorkspaceRole.OWNER) {
        return@withLock TransactionOutcome(false, "Demo RBAC: only the Owner can manage team access.")
      }
      if (role == WorkspaceRole.OWNER) {
        return@withLock TransactionOutcome(false, "Choose Manager or Employee for team members.")
      }
      val targetEmail = WorkspaceRole.normalizeEmail(email)
      if (!targetEmail.contains("@") || !targetEmail.contains(".") || targetEmail.length > 160) {
        return@withLock TransactionOutcome(false, "Enter a valid Google email address.")
      }
      val cleanName =
        displayName.trim().ifBlank { targetEmail.substringBefore("@") }.take(120)
      val cleanOrg =
        organizationName.trim().ifBlank { _workspaceProfile.value.first }.take(120)
      val now = System.currentTimeMillis()
      val updatedMember =
        WorkspaceMembership(
          email = targetEmail,
          displayName = cleanName,
          role = role,
          status = "ACTIVE",
          ownerUid = DemoSampleDataProvider.DEMO_USER_ID,
          ownerName = _workspaceProfile.value.second,
          organizationName = cleanOrg,
          updatedAtMillis = now,
        )
      _teamMembers.value =
        (_teamMembers.value.filterNot { it.email == targetEmail } + updatedMember).sortedBy { it.email }
      persistCurrentState()
      TransactionOutcome(
        true,
        "[Demo Simulated] Granted ${role.label} access to $targetEmail (no email or Firebase write).",
      )
    }

  override suspend fun revokeMemberAccess(memberEmail: String): TransactionOutcome =
    mutex.withLock {
      if (_demoRole.value != WorkspaceRole.OWNER) {
        return@withLock TransactionOutcome(false, "Demo RBAC: only the Owner can revoke access.")
      }
      val targetEmail = WorkspaceRole.normalizeEmail(memberEmail)
      var found = false
      _teamMembers.value =
        _teamMembers.value.map { member ->
          if (member.email == targetEmail) {
            found = true
            member.copy(status = "REVOKED", updatedAtMillis = System.currentTimeMillis())
          } else {
            member
          }
        }
      if (!found) return@withLock TransactionOutcome(false, "Member not found.")
      persistCurrentState()
      TransactionOutcome(true, "[Demo Simulated] Revoked access for $targetEmail")
    }

  override suspend fun removeMemberAccess(memberEmail: String): TransactionOutcome =
    mutex.withLock {
      if (_demoRole.value != WorkspaceRole.OWNER) {
        return@withLock TransactionOutcome(false, "Demo RBAC: only the Owner can remove teammates.")
      }
      val targetEmail = WorkspaceRole.normalizeEmail(memberEmail)
      _teamMembers.value = _teamMembers.value.filterNot { it.email == targetEmail }
      persistCurrentState()
      TransactionOutcome(true, "[Demo Simulated] Removed $targetEmail from demo roster")
    }

  override suspend fun saveItem(
    item: InventoryItem,
    selectedWarehouse: String,
    actor: String,
  ): Result<Pair<String, ReorderOrder?>> =
    mutex.withLock {
      runCatching {
        val resolvedActor = actor.ifBlank { "Demo" }
        val cleanSku = item.sku.trim().uppercase(Locale.US)
        val cleanWarehouse = selectedWarehouse.trim()
        val cleanBin = item.binLocation.trim().uppercase(Locale.US)
        val existingWhMap = item.warehouseQuantities.toMutableMap()
        val existingBinsMap = item.warehouseBins.toMutableMap()

        if (cleanWarehouse.isNotBlank()) {
          val currentWhSum = existingWhMap.values.sum()
          if (existingWhMap.isEmpty() || item.docId.isBlank()) {
            existingWhMap.clear()
            existingWhMap[cleanWarehouse] = item.quantity.coerceAtLeast(0)
          } else if (currentWhSum != item.quantity) {
            val adjusted =
              StockMath.allocateQuantityDelta(existingWhMap, cleanWarehouse, item.quantity - currentWhSum)
            existingWhMap.clear()
            existingWhMap.putAll(adjusted)
          }
          if (cleanBin.isNotBlank()) {
            existingBinsMap[cleanWarehouse] = cleanBin
          }
          ensureWarehouseExistsLocked(cleanWarehouse, cleanBin)
        }

        val isCreate = item.docId.isBlank()
        val docId = if (isCreate) "demo-sku-${newId()}" else item.docId
        val now = System.currentTimeMillis()
        val normalized =
          item.copy(
            docId = docId,
            sku = cleanSku,
            name = item.name.trim(),
            category = item.category.trim().ifBlank { "General" },
            supplier = item.supplier.trim(),
            quantity = item.quantity.coerceAtLeast(0),
            reorderPoint = item.reorderPoint.coerceAtLeast(1),
            reorderQuantity = item.reorderQuantity.coerceAtLeast(1),
            dailyUsageRate = item.dailyUsageRate.coerceAtLeast(0.1),
            leadTimeDays = item.leadTimeDays.coerceAtLeast(1),
            unitCost = item.unitCost.coerceAtLeast(0.0),
            sellingPrice = item.sellingPrice.coerceAtLeast(0.0),
            reserveQuantity = item.reserveQuantity.coerceAtLeast(0),
            binLocation = cleanBin,
            warehouseQuantities = existingWhMap,
            warehouseBins = existingBinsMap,
            hsnCode = item.hsnCode.trim().uppercase(Locale.US),
            gstRatePercent = item.gstRatePercent.coerceIn(0, 28),
            updatedAtMillis = now,
          )

        _items.value =
          (_items.value.filterNot { it.docId == docId } + normalized).sortedBy { it.quantity }

        if (isCreate) {
          logMovementLocked(
            itemDocId = docId,
            itemName = normalized.name,
            sku = normalized.sku,
            type = MovementType.RECEIVE.label,
            delta = normalized.quantity,
            resultingQuantity = normalized.quantity,
            reason = "Initial Demo Stock",
            actor = resolvedActor,
            warehouseName = cleanWarehouse,
          )
          if (normalized.batchCode.isNotBlank() && normalized.quantity > 0) {
            val newBatch =
              ProductBatch(
                docId = "demo-batch-${newId()}",
                itemDocId = docId,
                sku = normalized.sku,
                itemName = normalized.name,
                code = normalized.batchCode.trim().uppercase(Locale.US),
                quantity = normalized.quantity,
                expiryDateMillis = normalized.expiryDateMillis,
              )
            _batches.value =
              (_batches.value + newBatch).sortedBy { it.expiryDateMillis ?: Long.MAX_VALUE }
          }
        }

        val autoOrder = triggerAutoReorderIfNeededLocked(normalized)
        persistCurrentState()
        docId to autoOrder
      }
    }

  override suspend fun deleteItem(itemDocId: String): Result<Unit> =
    mutex.withLock {
      runCatching {
        _batches.value = _batches.value.filterNot { it.itemDocId == itemDocId }
        _items.value = _items.value.filterNot { it.docId == itemDocId }
        persistCurrentState()
      }
    }

  override suspend fun adjustStock(
    itemDocId: String,
    delta: Int,
    reason: String,
    actor: String,
  ): TransactionOutcome {
    val type = if (delta >= 0) MovementType.RECEIVE else MovementType.SALE
    return recordTransaction(itemDocId, type, abs(delta), reason, actor)
  }

  override suspend fun recordTransaction(
    itemDocId: String,
    type: MovementType,
    amountOrCount: Int,
    reason: String,
    actor: String,
    warehouseName: String,
  ): TransactionOutcome =
    mutex.withLock {
      recordTransactionLocked(itemDocId, type, amountOrCount, reason, actor, warehouseName)
    }

  private fun recordTransactionLocked(
    itemDocId: String,
    type: MovementType,
    amountOrCount: Int,
    reason: String,
    actor: String,
    warehouseName: String,
  ): TransactionOutcome {
    if (amountOrCount < 0 || (type != MovementType.DISCREPANCY && amountOrCount == 0)) {
      return TransactionOutcome(false, "Enter a valid quantity.")
    }
    val item =
      _items.value.firstOrNull { it.docId == itemDocId }
        ?: return TransactionOutcome(false, "Product not found.")
    val delta =
      when (type) {
        MovementType.SALE,
        MovementType.DAMAGED,
        MovementType.LOST,
        MovementType.RESERVE -> -amountOrCount
        MovementType.RECEIVE,
        MovementType.RETURN -> amountOrCount
        MovementType.DISCREPANCY -> amountOrCount - item.quantity
        MovementType.TRANSFER -> 0
      }

    val newQuantity = item.quantity + delta
    if (newQuantity < 0) {
      return TransactionOutcome(
        false,
        "Blocked: ${type.label} of $amountOrCount exceeds available stock (${item.quantity}).",
      )
    }

    val primaryWh =
      warehouseName.takeIf { it.isNotBlank() }
        ?: item.warehouseQuantities.keys.firstOrNull()
        ?: ""
    val updatedWhMap = StockMath.allocateQuantityDelta(item.warehouseQuantities, primaryWh, delta)
    val newReserve =
      if (type == MovementType.RESERVE) item.reserveQuantity + amountOrCount else item.reserveQuantity
    val updatedItem =
      item.copy(
        quantity = newQuantity,
        reserveQuantity = newReserve,
        warehouseQuantities = updatedWhMap,
        updatedAtMillis = System.currentTimeMillis(),
      )

    _items.value =
      (_items.value.filterNot { it.docId == itemDocId } + updatedItem).sortedBy { it.quantity }
    applyFifoBatchDeltaLocked(updatedItem, delta)
    logMovementLocked(
      itemDocId = itemDocId,
      itemName = updatedItem.name,
      sku = updatedItem.sku,
      type = type.label,
      delta = delta,
      resultingQuantity = newQuantity,
      reason = reason.ifBlank { type.label },
      actor = actor.ifBlank { "Demo" },
      warehouseName = primaryWh,
    )
    val autoOrder = triggerAutoReorderIfNeededLocked(updatedItem)
    persistCurrentState()
    return TransactionOutcome(
      success = true,
      message = "${type.label} recorded. ${updatedItem.name} now $newQuantity.",
      autoOrder = autoOrder,
    )
  }

  override suspend fun releaseReserve(itemDocId: String, actor: String): TransactionOutcome =
    mutex.withLock {
      val item =
        _items.value.firstOrNull { it.docId == itemDocId }
          ?: return@withLock TransactionOutcome(false, "Product not found.")
      if (item.reserveQuantity <= 0) {
        return@withLock TransactionOutcome(false, "No reserve units held for ${item.sku}.")
      }
      val released = item.reserveQuantity
      val newQuantity = item.quantity + released
      val primaryWh = item.warehouseQuantities.keys.firstOrNull() ?: ""
      val updatedWhMap = StockMath.allocateQuantityDelta(item.warehouseQuantities, primaryWh, released)
      val updated =
        item.copy(
          quantity = newQuantity,
          reserveQuantity = 0,
          warehouseQuantities = updatedWhMap,
          updatedAtMillis = System.currentTimeMillis(),
        )
      _items.value =
        (_items.value.filterNot { it.docId == itemDocId } + updated).sortedBy { it.quantity }
      logMovementLocked(
        itemDocId = itemDocId,
        itemName = item.name,
        sku = item.sku,
        type = MovementType.RECEIVE.label,
        delta = released,
        resultingQuantity = newQuantity,
        reason = "Reserve stock released to floor",
        actor = actor.ifBlank { "Demo" },
        warehouseName = primaryWh,
      )
      persistCurrentState()
      TransactionOutcome(true, "Released $released reserve units for ${item.name}.")
    }

  override suspend fun holdReserve(itemDocId: String, amount: Int, actor: String): TransactionOutcome =
    mutex.withLock {
      val item =
        _items.value.firstOrNull { it.docId == itemDocId }
          ?: return@withLock TransactionOutcome(false, "Product not found.")
      val safeAmount = amount.coerceAtLeast(1)
      if (item.quantity < safeAmount) {
        return@withLock TransactionOutcome(false, "Need at least $safeAmount units in stock to reserve.")
      }
      recordTransactionLocked(itemDocId, MovementType.RESERVE, safeAmount, "Safety reserve hold", actor, "")
    }

  override suspend fun addWarehouse(name: String, code: String, binsCsv: String): TransactionOutcome =
    mutex.withLock {
      val cleanName = name.trim()
      if (cleanName.isEmpty()) return@withLock TransactionOutcome(false, "Enter a warehouse name.")
      if (_warehouses.value.any { it.name.equals(cleanName, ignoreCase = true) }) {
        return@withLock TransactionOutcome(false, "Warehouse '$cleanName' already exists.")
      }
      val cleanCode =
        code.trim().uppercase(Locale.US).ifBlank {
          cleanName.take(4).uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "")
        }
      val added =
        WarehouseLocation(
          docId = "demo-wh-${newId()}",
          name = cleanName,
          code = cleanCode,
          binsCsv = binsCsv.trim().uppercase(Locale.US),
          primaryLocation = _warehouses.value.isEmpty(),
        )
      _warehouses.value = (_warehouses.value + added).sortedBy { it.name.lowercase(Locale.US) }
      persistCurrentState()
      TransactionOutcome(true, "Added warehouse: $cleanName")
    }

  override suspend fun updateWarehouseBins(warehouseDocId: String, binsCsv: String): TransactionOutcome =
    mutex.withLock {
      val cleanCsv = binsCsv.trim().uppercase(Locale.US)
      var found = false
      _warehouses.value =
        _warehouses.value.map { wh ->
          if (wh.docId == warehouseDocId) {
            found = true
            wh.copy(binsCsv = cleanCsv)
          } else {
            wh
          }
        }
      if (!found) return@withLock TransactionOutcome(false, "Warehouse not found.")
      persistCurrentState()
      TransactionOutcome(true, "Updated bin zones")
    }

  override suspend fun transferWarehouseStock(
    itemDocId: String,
    fromWarehouse: String,
    toWarehouse: String,
    toBin: String,
    quantity: Int,
    actor: String,
  ): TransactionOutcome =
    mutex.withLock {
      if (fromWarehouse == toWarehouse) {
        return@withLock TransactionOutcome(false, "Select two different warehouses.")
      }
      if (quantity <= 0) {
        return@withLock TransactionOutcome(false, "Enter a positive quantity.")
      }
      val item =
        _items.value.firstOrNull { it.docId == itemDocId }
          ?: return@withLock TransactionOutcome(false, "Product not found.")
      val whMap = item.warehouseQuantities.toMutableMap()
      if (whMap.isEmpty() && item.quantity > 0) {
        whMap[fromWarehouse] = item.quantity
      }
      val avail = whMap[fromWarehouse] ?: 0
      if (avail < quantity) {
        return@withLock TransactionOutcome(false, "Only $avail units available in $fromWarehouse.")
      }
      whMap[fromWarehouse] = avail - quantity
      whMap[toWarehouse] = (whMap[toWarehouse] ?: 0) + quantity
      val binsMap = item.warehouseBins.toMutableMap()
      val cleanToBin = toBin.trim().uppercase(Locale.US)
      if (cleanToBin.isNotBlank()) {
        binsMap[toWarehouse] = cleanToBin
      }
      val updated =
        item.copy(
          warehouseQuantities = whMap,
          warehouseBins = binsMap,
          updatedAtMillis = System.currentTimeMillis(),
        )
      _items.value =
        (_items.value.filterNot { it.docId == itemDocId } + updated).sortedBy { it.quantity }
      ensureWarehouseExistsLocked(toWarehouse, cleanToBin)
      val binNote = if (cleanToBin.isNotBlank()) " (Bin $cleanToBin)" else ""
      logMovementLocked(
        itemDocId = itemDocId,
        itemName = item.name,
        sku = item.sku,
        type = MovementType.TRANSFER.label,
        delta = 0,
        resultingQuantity = item.quantity,
        reason = "$quantity u: $fromWarehouse -> $toWarehouse$binNote",
        actor = actor.ifBlank { "Demo" },
        warehouseName = toWarehouse,
      )
      persistCurrentState()
      TransactionOutcome(true, "Transferred $quantity ${item.sku}: $fromWarehouse -> $toWarehouse$binNote")
    }

  override suspend fun addBatch(
    itemDocId: String,
    code: String,
    quantity: Int,
    expiryDateMillis: Long?,
    actor: String,
  ): TransactionOutcome =
    mutex.withLock {
      val cleanCode = code.trim().uppercase(Locale.US)
      if (cleanCode.isEmpty() || quantity <= 0) {
        return@withLock TransactionOutcome(false, "Enter a batch code and positive quantity.")
      }
      val item =
        _items.value.firstOrNull { it.docId == itemDocId }
          ?: return@withLock TransactionOutcome(false, "Product not found.")
      if (_batches.value.any { it.itemDocId == itemDocId && it.code.equals(cleanCode, ignoreCase = true) }) {
        return@withLock TransactionOutcome(false, "Batch '$cleanCode' already exists for ${item.sku}.")
      }
      val newBatch =
        ProductBatch(
          docId = "demo-batch-${newId()}",
          itemDocId = itemDocId,
          sku = item.sku,
          itemName = item.name,
          code = cleanCode,
          quantity = quantity,
          expiryDateMillis = expiryDateMillis,
        )
      _batches.value = (_batches.value + newBatch).sortedBy { it.expiryDateMillis ?: Long.MAX_VALUE }

      val newQty = item.quantity + quantity
      val primaryWh = item.warehouseQuantities.keys.firstOrNull() ?: ""
      val updatedWh = StockMath.allocateQuantityDelta(item.warehouseQuantities, primaryWh, quantity)
      val updatedItem =
        item.copy(
          quantity = newQty,
          batchCode = item.batchCode.ifBlank { cleanCode },
          expiryDateMillis = item.expiryDateMillis ?: expiryDateMillis,
          warehouseQuantities = updatedWh,
          updatedAtMillis = System.currentTimeMillis(),
        )
      _items.value =
        (_items.value.filterNot { it.docId == itemDocId } + updatedItem).sortedBy { it.quantity }
      logMovementLocked(
        itemDocId = itemDocId,
        itemName = item.name,
        sku = item.sku,
        type = MovementType.RECEIVE.label,
        delta = quantity,
        resultingQuantity = newQty,
        reason = "New batch $cleanCode",
        actor = actor.ifBlank { "Demo" },
        warehouseName = primaryWh,
      )
      persistCurrentState()
      TransactionOutcome(true, "Batch $cleanCode added (+$quantity units for ${item.name}).")
    }

  override suspend fun addVehicle(
    plate: String,
    vehicleType: String,
    supplier: String,
    dayOffset: Int,
    hour: Int,
    minute: Int,
    dock: String,
    cargoSummary: String,
    cargoPairs: String,
  ): TransactionOutcome =
    mutex.withLock {
      if (plate.isBlank() || supplier.isBlank()) {
        return@withLock TransactionOutcome(false, "Enter vehicle plate and supplier.")
      }
      val cleanPlate = plate.trim().uppercase(Locale.US)
      val vehicle =
        DeliveryVehicle(
          docId = "demo-veh-${newId()}",
          plate = cleanPlate,
          vehicleType = vehicleType.trim().ifBlank { "Truck" },
          supplier = supplier.trim(),
          dayOffset = dayOffset.coerceIn(0, 30),
          hour = hour.coerceIn(0, 23),
          minute = minute.coerceIn(0, 59),
          dock = dock.trim().uppercase(Locale.US).ifBlank { "D1" },
          cargoSummary = cargoSummary.trim(),
          cargoPairs = cargoPairs.trim().uppercase(Locale.US),
        )
      _vehicles.value = (_vehicles.value + vehicle).sortedBy { it.dayOffset }
      persistCurrentState()
      TransactionOutcome(true, "Scheduled vehicle $cleanPlate")
    }

  override suspend fun addBackupSupplier(
    mainSupplier: String,
    backupName: String,
    leadTimeDays: Int,
    priceDeltaLabel: String,
  ): TransactionOutcome =
    mutex.withLock {
      if (mainSupplier.isBlank() || backupName.isBlank()) {
        return@withLock TransactionOutcome(false, "Enter main and backup supplier names.")
      }
      val added =
        BackupSupplier(
          docId = "demo-bak-${newId()}",
          mainSupplier = mainSupplier.trim(),
          backupName = backupName.trim(),
          leadTimeDays = leadTimeDays.coerceAtLeast(1),
          priceDeltaLabel = priceDeltaLabel.trim().ifBlank { "+0%" },
        )
      _backupSuppliers.value =
        (_backupSuppliers.value + added).sortedBy { it.mainSupplier.lowercase(Locale.US) }
      persistCurrentState()
      TransactionOutcome(true, "Saved backup supplier ${backupName.trim()}")
    }

  override suspend fun switchSupplierToBackup(mainSupplier: String): TransactionOutcome =
    mutex.withLock {
      val backup =
        _backupSuppliers.value.firstOrNull { it.mainSupplier == mainSupplier }
          ?: return@withLock TransactionOutcome(false, "No backup configured for $mainSupplier.")
      val matchingIds =
        _orders.value
          .filter {
            it.supplier == mainSupplier &&
              (it.statusEnum == ReorderStatus.PENDING || it.statusEnum == ReorderStatus.APPROVED)
          }
          .map { it.docId }
          .toSet()
      if (matchingIds.isEmpty()) {
        return@withLock TransactionOutcome(false, "No pending or approved orders with $mainSupplier.")
      }
      _orders.value =
        _orders.value.map { order ->
          if (order.docId in matchingIds) {
            order.copy(
              supplier = backup.backupName,
              rationale = "${order.rationale} [Backup: ${backup.backupName}, ${backup.priceDeltaLabel}]",
            )
          } else {
            order
          }
        }
      persistCurrentState()
      TransactionOutcome(true, "Switched ${matchingIds.size} order(s) to ${backup.backupName}.")
    }

  override suspend fun applyForecastTuning(
    itemDocId: String,
    recommendedReorderPoint: Int,
    recommendedOrderQty: Int,
    rationale: String,
  ): ReorderOrder? =
    mutex.withLock {
      val item = _items.value.firstOrNull { it.docId == itemDocId } ?: return@withLock null
      val newPoint = max(1, recommendedReorderPoint)
      val newOrderQty = max(1, recommendedOrderQty)
      val updated =
        item.copy(
          reorderPoint = newPoint,
          reorderQuantity = newOrderQty,
          autoReorderEnabled = true,
          updatedAtMillis = System.currentTimeMillis(),
        )
      _items.value =
        (_items.value.filterNot { it.docId == itemDocId } + updated).sortedBy { it.quantity }
      val order =
        if (updated.quantity <= updated.reorderPoint) {
          createOrderIfNoneOpenLocked(updated, autoGenerated = true, rationale = rationale)
        } else {
          null
        }
      persistCurrentState()
      order
    }

  override suspend fun runAutoReorderSweep(): List<ReorderOrder> =
    mutex.withLock {
      val created = mutableListOf<ReorderOrder>()
      for (item in _items.value) {
        if (item.autoReorderEnabled && item.quantity <= item.reorderPoint) {
          triggerAutoReorderIfNeededLocked(item)?.let { created.add(it) }
        }
      }
      if (created.isNotEmpty()) persistCurrentState()
      created
    }

  override suspend fun createLeadTimeSuggestedPo(itemDocId: String): TransactionOutcome =
    mutex.withLock {
      val item =
        _items.value.firstOrNull { it.docId == itemDocId }
          ?: return@withLock TransactionOutcome(false, "Product not found.")
      if (countOpenOrdersForItemLocked(itemDocId) > 0) {
        return@withLock TransactionOutcome(false, "An open PO already exists for ${item.sku}.")
      }
      val suggested = StockMath.computeSuggestedReorderQty(item)
      if (suggested <= 0) {
        return@withLock TransactionOutcome(false, "${item.sku} already covers lead time + 7d.")
      }
      val order =
        createManualOrderLocked(
          item = item,
          quantity = suggested,
          rationale = "Lead-time suggestion: ${max(1, item.leadTimeDays)}d delivery + 7d buffer.",
        )
      persistCurrentState()
      TransactionOutcome(true, "Drafted PO for ${order.orderQuantity} x ${item.sku}.")
    }

  override suspend fun applyClearanceDiscount(itemDocId: String, discountPercent: Int): TransactionOutcome =
    mutex.withLock {
      val item =
        _items.value.firstOrNull { it.docId == itemDocId }
          ?: return@withLock TransactionOutcome(false, "Product not found.")
      val pct = discountPercent.coerceIn(5, 60)
      val discounted = item.sellingPrice * (100 - pct) / 100.0
      val floorPrice = max(0.50, item.unitCost * 0.65)
      val finalPrice = round(max(floorPrice, discounted) * 100.0) / 100.0
      if (finalPrice >= item.sellingPrice) {
        return@withLock TransactionOutcome(false, "${item.sku} is already at floor clearance price.")
      }
      _items.value =
        _items.value.map {
          if (it.docId == itemDocId) {
            it.copy(sellingPrice = finalPrice, updatedAtMillis = System.currentTimeMillis())
          } else {
            it
          }
        }
      persistCurrentState()
      TransactionOutcome(true, "Marked ${item.name} down $pct% to ${IndiaFormat.formatInr(finalPrice)}.")
    }

  override suspend fun createManualOrder(
    item: InventoryItem,
    quantity: Int,
    rationale: String,
  ): ReorderOrder =
    mutex.withLock {
      val created = createManualOrderLocked(item, quantity, rationale)
      persistCurrentState()
      created
    }

  override suspend fun approveOrder(orderDocId: String) =
    mutex.withLock {
      _orders.value =
        _orders.value.map { o ->
          if (o.docId == orderDocId && o.statusEnum == ReorderStatus.PENDING) {
            o.copy(status = ReorderStatus.APPROVED.name)
          } else {
            o
          }
        }
      persistCurrentState()
    }

  override suspend fun approveAllPending() =
    mutex.withLock {
      _orders.value =
        _orders.value.map { o ->
          if (o.statusEnum == ReorderStatus.PENDING) o.copy(status = ReorderStatus.APPROVED.name) else o
        }
      persistCurrentState()
    }

  override suspend fun markOrderSent(orderDocId: String) =
    mutex.withLock {
      _orders.value =
        _orders.value.map { o ->
          if (
            o.docId == orderDocId &&
              (o.statusEnum == ReorderStatus.APPROVED || o.statusEnum == ReorderStatus.PENDING)
          ) {
            o.copy(status = ReorderStatus.SENT.name)
          } else {
            o
          }
        }
      persistCurrentState()
    }

  override suspend fun receiveOrder(orderDocId: String, actor: String) =
    mutex.withLock {
      val order = _orders.value.firstOrNull { it.docId == orderDocId } ?: return@withLock
      if (order.statusEnum == ReorderStatus.RECEIVED || order.statusEnum == ReorderStatus.CANCELLED) {
        return@withLock
      }
      _orders.value =
        _orders.value.map {
          if (it.docId == orderDocId) it.copy(status = ReorderStatus.RECEIVED.name) else it
        }
      val reason = if (order.autoGenerated) "Auto-Reorder Received" else "PO Received"
      recordTransactionLocked(
        itemDocId = order.itemDocId,
        type = MovementType.RECEIVE,
        amountOrCount = order.orderQuantity,
        reason = reason,
        actor = actor,
        warehouseName = "",
      )
    }

  override suspend fun cancelOrder(orderDocId: String) =
    mutex.withLock {
      _orders.value =
        _orders.value.map { o ->
          if (
            o.docId == orderDocId &&
              (o.statusEnum == ReorderStatus.PENDING ||
                o.statusEnum == ReorderStatus.APPROVED ||
                o.statusEnum == ReorderStatus.SENT)
          ) {
            o.copy(status = ReorderStatus.CANCELLED.name)
          } else {
            o
          }
        }
      persistCurrentState()
    }

  override suspend fun exportInventoryCsv(): String =
    buildString {
      appendLine("SKU,Name,Category,HSN,GST%,Supplier,Qty,Reserve,Min,Cost(INR),MRP(INR),Bin,Warehouses")
      _items.value.forEach { item ->
        val whStr =
          item.warehouseQuantities.entries.joinToString("; ") { (wh, qty) ->
            val bin = item.binForWarehouse(wh).ifBlank { "-" }
            "$wh($bin)=$qty"
          }
        appendLine(
          listOf(
            csvCell(item.sku),
            csvCell(item.name),
            csvCell(item.category),
            csvCell(item.hsnCode),
            item.gstRatePercent.toString(),
            csvCell(item.supplier),
            item.quantity.toString(),
            item.reserveQuantity.toString(),
            item.reorderPoint.toString(),
            "%.2f".format(Locale.US, item.unitCost),
            "%.2f".format(Locale.US, item.sellingPrice),
            csvCell(item.binLocation),
            csvCell(whStr),
          ).joinToString(",")
        )
      }
    }

  override suspend fun exportMovementsCsv(): String {
    val fmt = SimpleDateFormat("dd-MM-yyyy HH:mm", IndiaFormat.INDIA_LOCALE)
    return buildString {
      appendLine("Time,SKU,Product,Type,Delta,Balance,Warehouse,Actor,Reason")
      _movements.value.take(200).forEach { m ->
        appendLine(
          listOf(
            csvCell(fmt.format(Date(m.timestampMillis))),
            csvCell(m.sku),
            csvCell(m.itemName),
            csvCell(m.type),
            m.delta.toString(),
            m.resultingQuantity.toString(),
            csvCell(m.warehouseName),
            csvCell(m.actor),
            csvCell(m.reason),
          ).joinToString(",")
        )
      }
    }
  }

  override suspend fun exportBackupJson(): String {
    val backup =
      StockPulseBackup(
        app = "StockChest Demo",
        version = 4,
        createdAtMillis = System.currentTimeMillis(),
        items = _items.value,
        movements = _movements.value,
        orders = _orders.value,
        warehouses = _warehouses.value,
        batches = _batches.value,
        vehicles = _vehicles.value,
        backupSuppliers = _backupSuppliers.value,
      )
    return backupAdapter.toJson(backup)
  }

  override suspend fun restoreBackupJson(json: String): TransactionOutcome =
    mutex.withLock {
      val parsed =
        runCatching { backupAdapter.fromJson(json) }.getOrNull()
          ?: return@withLock TransactionOutcome(false, "Invalid StockChest JSON backup file.")
      _items.value = parsed.items.sortedBy { it.quantity }
      _movements.value = parsed.movements.sortedByDescending { it.timestampMillis }
      _orders.value = parsed.orders.sortedByDescending { it.createdAtMillis }
      _warehouses.value = parsed.warehouses.sortedBy { it.name.lowercase(Locale.US) }
      _batches.value = parsed.batches.sortedBy { it.expiryDateMillis ?: Long.MAX_VALUE }
      _vehicles.value = parsed.vehicles.sortedBy { it.dayOffset }
      _backupSuppliers.value =
        parsed.backupSuppliers.sortedBy { it.mainSupplier.lowercase(Locale.US) }
      persistCurrentState()
      TransactionOutcome(true, "Restored ${parsed.items.size} SKUs into local Demo workspace.")
    }

  override suspend fun buildExecutiveSummaryReport(): String {
    val allItems = _items.value
    val allOrders = _orders.value
    val allVehicles = _vehicles.value
    val now = System.currentTimeMillis()
    val stockCost = allItems.sumOf { it.totalValue }
    val retailVal = allItems.sumOf { it.quantity * it.sellingPrice }
    val lowCount = allItems.count { it.quantity <= it.reorderPoint }
    val expCount = allItems.count { (it.daysUntilExpiry(now) ?: Int.MAX_VALUE) <= 10 }
    val openOrders =
      allOrders.count {
        it.statusEnum == ReorderStatus.PENDING ||
          it.statusEnum == ReorderStatus.APPROVED ||
          it.statusEnum == ReorderStatus.SENT
      }
    val gstCredit = allItems.sumOf { it.totalGstCreditValue }
    val eWayOrders =
      allOrders.count {
        it.requiresEWayBill &&
          (it.statusEnum == ReorderStatus.PENDING ||
            it.statusEnum == ReorderStatus.APPROVED ||
            it.statusEnum == ReorderStatus.SENT)
      }
    return buildString {
      appendLine("StockChest DEMO MODE — Executive Inventory Summary (India / INR)")
      appendLine("Organization: ${_workspaceProfile.value.first}")
      appendLine("Generated: ${IndiaFormat.formatTimestampFull(now)}")
      appendLine()
      appendLine("- Active SKUs: ${allItems.size} (${allItems.sumOf { it.quantity }} floor, ${allItems.sumOf { it.reserveQuantity }} reserve)")
      appendLine("- Stock Cost: ${IndiaFormat.formatInr(stockCost)} | Retail MRP Value: ${IndiaFormat.formatInr(retailVal)}")
      appendLine("- Estimated Input GST Credit: ${IndiaFormat.formatInr(gstCredit)}")
      appendLine("- Low Alerts: $lowCount | Expiring <=10d: $expCount")
      appendLine("- Open POs: $openOrders ($eWayOrders requiring e-Way Bill >= ₹50,000) | Today's Vehicles: ${allVehicles.count { it.dayOffset == 0 }}")
      val urgent = allItems.filter { it.quantity <= it.reorderPoint }.take(5)
      if (urgent.isNotEmpty()) {
        appendLine()
        appendLine("Priority Reorders:")
        urgent.forEach {
          appendLine("* ${it.name} (${it.sku}): ${it.quantity} in stock, min ${it.reorderPoint}, suggest ${StockMath.computeSuggestedReorderQty(it)}u")
        }
      }
    }
  }

  override suspend fun deleteAllUserCloudData(
    personalUid: String,
    personalEmail: String,
  ): Result<Unit> = Result.success(Unit)

  private fun ensureWarehouseExistsLocked(name: String, binCode: String) {
    val existing = _warehouses.value
    val match = existing.firstOrNull { it.name.equals(name, ignoreCase = true) }
    if (match == null) {
      val added =
        WarehouseLocation(
          docId = "demo-wh-${newId()}",
          name = name,
          code = name.take(4).uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), ""),
          binsCsv = binCode,
          primaryLocation = existing.isEmpty(),
        )
      _warehouses.value = (existing + added).sortedBy { it.name.lowercase(Locale.US) }
    } else if (binCode.isNotBlank() && !match.parsedBins().contains(binCode)) {
      val updatedCsv = (match.parsedBins() + binCode).joinToString(", ")
      _warehouses.value =
        existing.map { if (it.docId == match.docId) it.copy(binsCsv = updatedCsv) else it }
    }
  }

  private fun applyFifoBatchDeltaLocked(item: InventoryItem, delta: Int) {
    val itemBatches =
      _batches.value
        .filter { it.itemDocId == item.docId }
        .sortedBy { it.expiryDateMillis ?: Long.MAX_VALUE }
    if (itemBatches.isEmpty()) return

    val updatedBatches = _batches.value.toMutableList()
    if (delta < 0) {
      var toDeduct = -delta
      for (b in itemBatches) {
        if (toDeduct <= 0) break
        updatedBatches.removeAll { it.docId == b.docId }
        if (b.quantity <= toDeduct) {
          toDeduct -= b.quantity
        } else {
          updatedBatches.add(b.copy(quantity = b.quantity - toDeduct))
          toDeduct = 0
        }
      }
    } else if (delta > 0) {
      val newest = itemBatches.maxByOrNull { it.expiryDateMillis ?: Long.MAX_VALUE }
      if (newest != null) {
        updatedBatches.removeAll { it.docId == newest.docId }
        updatedBatches.add(newest.copy(quantity = newest.quantity + delta))
      }
    }
    _batches.value = updatedBatches.sortedBy { it.expiryDateMillis ?: Long.MAX_VALUE }
  }

  private fun triggerAutoReorderIfNeededLocked(item: InventoryItem): ReorderOrder? {
    if (!item.autoReorderEnabled || item.quantity > item.reorderPoint) return null
    val rationale =
      if (item.quantity == 0) {
        "Urgent auto-order: ${item.sku} is out of stock (${item.reserveQuantity} in reserve)."
      } else {
        "Auto-triggered: stock (${item.quantity}) reached reorder point (${item.reorderPoint})."
      }
    return createOrderIfNoneOpenLocked(item, autoGenerated = true, rationale = rationale)
  }

  private fun createOrderIfNoneOpenLocked(
    item: InventoryItem,
    autoGenerated: Boolean,
    rationale: String,
  ): ReorderOrder? {
    if (countOpenOrdersForItemLocked(item.docId) > 0) return null
    val qty = item.reorderQuantity.coerceAtLeast(1)
    val estCost = qty * item.unitCost
    val order =
      ReorderOrder(
        docId = "demo-po-${newId()}",
        itemDocId = item.docId,
        itemName = item.name,
        sku = item.sku,
        supplier = item.supplier,
        orderQuantity = qty,
        estimatedCost = estCost,
        status = ReorderStatus.PENDING.name,
        autoGenerated = autoGenerated,
        rationale = rationale,
        createdAtMillis = System.currentTimeMillis(),
      )
    _orders.value = (listOf(order) + _orders.value).sortedByDescending { it.createdAtMillis }
    return order
  }

  private fun createManualOrderLocked(
    item: InventoryItem,
    quantity: Int,
    rationale: String,
  ): ReorderOrder {
    val safeQty = quantity.coerceAtLeast(1)
    val order =
      ReorderOrder(
        docId = "demo-po-${newId()}",
        itemDocId = item.docId,
        itemName = item.name,
        sku = item.sku,
        supplier = item.supplier,
        orderQuantity = safeQty,
        estimatedCost = safeQty * item.unitCost,
        status = ReorderStatus.PENDING.name,
        autoGenerated = false,
        rationale = rationale,
        createdAtMillis = System.currentTimeMillis(),
      )
    _orders.value = (listOf(order) + _orders.value).sortedByDescending { it.createdAtMillis }
    return order
  }

  private fun countOpenOrdersForItemLocked(itemDocId: String): Int =
    _orders.value.count {
      it.itemDocId == itemDocId &&
        (it.statusEnum == ReorderStatus.PENDING ||
          it.statusEnum == ReorderStatus.APPROVED ||
          it.statusEnum == ReorderStatus.SENT)
    }

  private fun logMovementLocked(
    itemDocId: String,
    itemName: String,
    sku: String,
    type: String,
    delta: Int,
    resultingQuantity: Int,
    reason: String,
    actor: String,
    warehouseName: String,
  ) {
    val movement =
      StockMovement(
        docId = "demo-mov-${newId()}",
        itemDocId = itemDocId,
        itemName = itemName,
        sku = sku,
        type = type,
        delta = delta,
        resultingQuantity = resultingQuantity,
        reason = reason,
        actor = actor.ifBlank { "Demo" },
        warehouseName = warehouseName,
        timestampMillis = System.currentTimeMillis(),
      )
    _movements.value = (listOf(movement) + _movements.value).take(200)
  }

  private fun newId(): String = UUID.randomUUID().toString().take(8)

  private fun csvCell(raw: String): String {
    val escaped = raw.replace("\"", "\"\"")
    return "\"$escaped\""
  }
}
