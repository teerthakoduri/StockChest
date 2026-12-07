package com.example.data.repository

import android.util.Log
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
import com.example.util.IndiaFormat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.round
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await

enum class OperationType {
  CREATE,
  UPDATE,
  DELETE,
  LIST,
  GET,
  WRITE,
}

data class FirestoreErrorInfo(
  val error: String,
  val operationType: OperationType,
  val path: String?,
  val userId: String?,
  val isPermissionDenied: Boolean,
)

data class TransactionOutcome(
  val success: Boolean,
  val message: String,
  val autoOrder: ReorderOrder? = null,
)

@JsonClass(generateAdapter = true)
data class StockPulseBackup(
  val app: String = "StockChest",
  val version: Int = 4,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val items: List<InventoryItem> = emptyList(),
  val movements: List<StockMovement> = emptyList(),
  val orders: List<ReorderOrder> = emptyList(),
  val warehouses: List<WarehouseLocation> = emptyList(),
  val batches: List<ProductBatch> = emptyList(),
  val vehicles: List<DeliveryVehicle> = emptyList(),
  val backupSuppliers: List<BackupSupplier> = emptyList(),
)

object StockMath {
  fun computeSuggestedReorderQty(item: InventoryItem): Int {
    val coverWindow = max(1, item.leadTimeDays) + 7
    val target = ceil(item.dailyUsageRate * coverWindow + item.reorderPoint - item.quantity).toInt()
    return max(0, target)
  }

  fun allocateQuantityDelta(
    currentMap: Map<String, Int>,
    primaryWarehouse: String,
    delta: Int,
  ): Map<String, Int> {
    if (currentMap.isEmpty()) {
      return if (primaryWarehouse.isNotBlank()) {
        mapOf(primaryWarehouse to max(0, delta))
      } else {
        emptyMap()
      }
    }
    val updated = currentMap.toMutableMap()
    if (delta >= 0) {
      val target = primaryWarehouse.takeIf { it.isNotBlank() } ?: updated.keys.first()
      updated[target] = (updated[target] ?: 0) + delta
    } else {
      var remainingToDeduct = -delta
      val orderedKeys =
        listOfNotNull(primaryWarehouse.takeIf { it.isNotBlank() && it in updated }) +
          updated.keys.filter { it != primaryWarehouse }
      for (key in orderedKeys) {
        if (remainingToDeduct <= 0) break
        val avail = updated[key] ?: 0
        val take = minOf(avail, remainingToDeduct)
        updated[key] = avail - take
        remainingToDeduct -= take
      }
    }
    return updated.mapValues { (_, v) -> max(0, v) }
  }
}

private const val TAG = "InventoryRepository"

class InventoryRepository(
  private val firestore: FirebaseFirestore,
  private val uid: String,
  private val defaultActor: String,
  private val currentUserUid: String = uid,
  private val currentUserEmail: String = "",
  private val currentUserName: String = defaultActor,
) : WorkspaceRepository {

  private val currentEmailLower = WorkspaceRole.normalizeEmail(currentUserEmail)

  private fun userDoc() = firestore.collection("users").document(uid)
  private fun itemsCol(): CollectionReference = userDoc().collection("items")
  private fun movementsCol(): CollectionReference = userDoc().collection("movements")
  private fun ordersCol(): CollectionReference = userDoc().collection("orders")
  private fun warehousesCol(): CollectionReference = userDoc().collection("warehouses")
  private fun batchesCol(): CollectionReference = userDoc().collection("batches")
  private fun vehiclesCol(): CollectionReference = userDoc().collection("vehicles")
  private fun backupsCol(): CollectionReference = userDoc().collection("backupSuppliers")
  private fun membersCol(): CollectionReference = userDoc().collection("members")
  private fun directoryWorkspacesCol(emailLower: String = currentEmailLower): CollectionReference =
    firestore.collection("directory").document(emailLower).collection("workspaces")

  private val backupAdapter by lazy {
    Moshi.Builder().build().adapter(StockPulseBackup::class.java).indent("  ")
  }

  private fun handleFirestoreError(
    operationType: OperationType,
    path: String?,
    error: Throwable,
  ): FirestoreErrorInfo {
    val auth = FirebaseAuth.getInstance()
    val ffe = error as? FirebaseFirestoreException
    val isPermDenied = ffe?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
    val info =
      FirestoreErrorInfo(
        error = error.message ?: "Unknown Firestore error",
        operationType = operationType,
        path = path,
        userId = auth.currentUser?.uid,
        isPermissionDenied = isPermDenied,
      )
    Log.e(
      TAG,
      "Firestore ${info.operationType} failed at ${info.path} (uid=${info.userId}): ${info.error}",
      error,
    )
    return info
  }

  override val items: Flow<List<InventoryItem>> =
    observeCollection(
      query = itemsCol().orderBy("quantity", Query.Direction.ASCENDING),
      path = "users/$uid/items",
      mapper = ::docToItem,
    )

  override val movements: Flow<List<StockMovement>> =
    observeCollection(
      query = movementsCol().orderBy("createdAt", Query.Direction.DESCENDING).limit(150),
      path = "users/$uid/movements",
      mapper = ::docToMovement,
    )

  override val orders: Flow<List<ReorderOrder>> =
    observeCollection(
      query = ordersCol().orderBy("createdAt", Query.Direction.DESCENDING),
      path = "users/$uid/orders",
      mapper = ::docToOrder,
    )

  override val warehouses: Flow<List<WarehouseLocation>> =
    observeCollection(
      query = warehousesCol().orderBy("name", Query.Direction.ASCENDING),
      path = "users/$uid/warehouses",
      mapper = ::docToWarehouse,
    )

  override val batches: Flow<List<ProductBatch>> =
    observeCollection(
      query = batchesCol().orderBy("createdAt", Query.Direction.DESCENDING),
      path = "users/$uid/batches",
      mapper = ::docToBatch,
    )

  override val vehicles: Flow<List<DeliveryVehicle>> =
    observeCollection(
      query = vehiclesCol().orderBy("dayOffset", Query.Direction.ASCENDING),
      path = "users/$uid/vehicles",
      mapper = ::docToVehicle,
    )

  override val backupSuppliers: Flow<List<BackupSupplier>> =
    observeCollection(
      query = backupsCol().orderBy("mainSupplier", Query.Direction.ASCENDING),
      path = "users/$uid/backupSuppliers",
      mapper = ::docToBackupSupplier,
    )

  override val teamMembers: Flow<List<WorkspaceMembership>> =
    observeCollection(
      query = membersCol().orderBy("email", Query.Direction.ASCENDING),
      path = "users/$uid/members",
      mapper = ::docToMembership,
    )

  override val sharedWorkspaces: Flow<List<SharedWorkspaceSummary>> =
    if (currentEmailLower.isBlank()) {
      flowOf(emptyList())
    } else {
      observeCollection(
        query = directoryWorkspacesCol(currentEmailLower),
        path = "directory/$currentEmailLower/workspaces",
        mapper = ::docToSharedWorkspace,
      )
    }

  override val workspaceProfile: Flow<Pair<String, String>> =
    callbackFlow {
      val registration =
        userDoc().addSnapshotListener { snapshot, error ->
          if (error != null) {
            close(error)
            return@addSnapshotListener
          }
          val orgName = snapshot?.getString("organizationName").orEmpty()
          val ownerName = snapshot?.getString("displayName").orEmpty()
          trySend(orgName to ownerName)
        }
      awaitClose { registration.remove() }
    }.catch { err ->
      if (err is CancellationException) throw err
      val info = handleFirestoreError(OperationType.GET, "users/$uid", err)
      if (info.isPermissionDenied) {
        emit("" to "")
      } else {
        throw err
      }
    }

  override val currentUserMemberRole: Flow<WorkspaceRole?> =
    when {
      currentUserUid == uid -> flowOf(WorkspaceRole.OWNER)
      currentEmailLower.isBlank() -> flowOf(null)
      else ->
        callbackFlow {
          val docRef = membersCol().document(currentEmailLower)
          val registration =
            docRef.addSnapshotListener { snapshot, error ->
              if (error != null) {
                close(error)
                return@addSnapshotListener
              }
              val membership = snapshot?.let(::docToMembership)
              val activeRole =
                if (membership != null && membership.isActive) membership.role else null
              trySend(activeRole)
            }
          awaitClose { registration.remove() }
        }.catch { err ->
          if (err is CancellationException) throw err
          val info =
            handleFirestoreError(OperationType.GET, "users/$uid/members/$currentEmailLower", err)
          if (info.isPermissionDenied) {
            emit(null)
          } else {
            throw err
          }
        }
    }

  override suspend fun ensureOwnWorkspaceProfile(preferredOrgName: String?) {
    if (currentUserUid != uid) return
    runCatching {
      val snap = userDoc().get().await()
      val existingOrg = snap.getString("organizationName").orEmpty()
      val resolvedOrg =
        preferredOrgName?.trim()?.takeIf { it.isNotEmpty() }
          ?: existingOrg.ifBlank { "${currentUserName.ifBlank { defaultActor }} StockChest" }
      val payload =
        hashMapOf<String, Any>(
          "uid" to uid,
          "displayName" to currentUserName.ifBlank { defaultActor }.take(120),
          "email" to currentEmailLower.take(160),
          "organizationName" to resolvedOrg.take(120),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      userDoc().set(payload).await()
    }.onFailure {
      if (it is CancellationException) throw it
      handleFirestoreError(OperationType.WRITE, "users/$uid", it)
    }
  }

  override suspend fun updateOrganizationName(name: String): TransactionOutcome {
    if (currentUserUid != uid) {
      return TransactionOutcome(false, "Only the workspace Owner can rename the organization.")
    }
    val cleanOrg = name.trim().take(120)
    if (cleanOrg.isEmpty()) {
      return TransactionOutcome(false, "Enter an organization or store name.")
    }
    return try {
      userDoc().set(
        hashMapOf(
          "uid" to uid,
          "displayName" to currentUserName.ifBlank { defaultActor }.take(120),
          "email" to currentEmailLower.take(160),
          "organizationName" to cleanOrg,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()

      val members = membersCol().get().await().documents.mapNotNull(::docToMembership)
      if (members.isNotEmpty()) {
        val wb = firestore.batch()
        members.forEach { m ->
          wb.update(
            membersCol().document(m.email),
            mapOf("organizationName" to cleanOrg, "updatedAt" to FieldValue.serverTimestamp()),
          )
          val dirRef = directoryWorkspacesCol(m.email).document(uid)
          if (dirRef.get().await().exists()) {
            wb.update(
              dirRef,
              mapOf("organizationName" to cleanOrg, "updatedAt" to FieldValue.serverTimestamp()),
            )
          }
        }
        wb.commit().await()
      }
      TransactionOutcome(true, "Organization updated to $cleanOrg")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(OperationType.UPDATE, "users/$uid", e)
      TransactionOutcome(false, e.localizedMessage ?: "Could not rename organization.")
    }
  }

  override suspend fun grantMemberAccess(
    email: String,
    displayName: String,
    role: WorkspaceRole,
    organizationName: String,
  ): TransactionOutcome {
    if (currentUserUid != uid) {
      return TransactionOutcome(false, "Only the workspace Owner can grant team access.")
    }
    if (role == WorkspaceRole.OWNER) {
      return TransactionOutcome(false, "Choose Manager or Employee for team members.")
    }
    val targetEmail = WorkspaceRole.normalizeEmail(email)
    if (!targetEmail.contains("@") || !targetEmail.contains(".") || targetEmail.length > 160) {
      return TransactionOutcome(false, "Enter a valid Google email address.")
    }
    if (currentEmailLower.isNotBlank() && targetEmail == currentEmailLower) {
      return TransactionOutcome(false, "You are already the Owner of this workspace.")
    }
    val cleanName =
      displayName.trim().ifBlank { targetEmail.substringBefore("@") }.take(120)
    val cleanOrg =
      organizationName.trim().ifBlank { "${currentUserName.ifBlank { defaultActor }} StockChest" }.take(120)
    val cleanOwnerName = currentUserName.trim().ifBlank { defaultActor }.take(120)

    return try {
      val memberRef = membersCol().document(targetEmail)
      val directoryRef = directoryWorkspacesCol(targetEmail).document(uid)
      val existingMember = memberRef.get().await()
      val existingDir = directoryRef.get().await()

      val wb = firestore.batch()
      if (existingMember.exists()) {
        wb.update(
          memberRef,
          mapOf(
            "displayName" to cleanName,
            "role" to role.name,
            "status" to "ACTIVE",
            "ownerName" to cleanOwnerName,
            "organizationName" to cleanOrg,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      } else {
        wb.set(
          memberRef,
          hashMapOf(
            "email" to targetEmail,
            "displayName" to cleanName,
            "role" to role.name,
            "status" to "ACTIVE",
            "ownerUid" to uid,
            "ownerName" to cleanOwnerName,
            "organizationName" to cleanOrg,
            "grantedByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }

      if (existingDir.exists()) {
        wb.update(
          directoryRef,
          mapOf(
            "ownerName" to cleanOwnerName,
            "organizationName" to cleanOrg,
            "role" to role.name,
            "status" to "ACTIVE",
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      } else {
        wb.set(
          directoryRef,
          hashMapOf(
            "ownerUid" to uid,
            "ownerName" to cleanOwnerName,
            "organizationName" to cleanOrg,
            "memberEmail" to targetEmail,
            "role" to role.name,
            "status" to "ACTIVE",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }

      wb.commit().await()
      TransactionOutcome(true, "Granted ${role.label} access to $targetEmail")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(OperationType.WRITE, "users/$uid/members/$targetEmail", e)
      TransactionOutcome(false, e.localizedMessage ?: "Could not grant access.")
    }
  }

  override suspend fun revokeMemberAccess(memberEmail: String): TransactionOutcome {
    if (currentUserUid != uid) {
      return TransactionOutcome(false, "Only the workspace Owner can revoke access.")
    }
    val targetEmail = WorkspaceRole.normalizeEmail(memberEmail)
    return try {
      val memberRef = membersCol().document(targetEmail)
      val dirRef = directoryWorkspacesCol(targetEmail).document(uid)
      val wb = firestore.batch()
      wb.update(
        memberRef,
        mapOf("status" to "REVOKED", "updatedAt" to FieldValue.serverTimestamp()),
      )
      if (dirRef.get().await().exists()) {
        wb.update(
          dirRef,
          mapOf("status" to "REVOKED", "updatedAt" to FieldValue.serverTimestamp()),
        )
      }
      wb.commit().await()
      TransactionOutcome(true, "Revoked access for $targetEmail")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(OperationType.UPDATE, "users/$uid/members/$targetEmail", e)
      TransactionOutcome(false, e.localizedMessage ?: "Failed to revoke access.")
    }
  }

  override suspend fun removeMemberAccess(memberEmail: String): TransactionOutcome {
    if (currentUserUid != uid) {
      return TransactionOutcome(false, "Only the workspace Owner can remove teammates.")
    }
    val targetEmail = WorkspaceRole.normalizeEmail(memberEmail)
    return try {
      val wb = firestore.batch()
      wb.delete(membersCol().document(targetEmail))
      wb.delete(directoryWorkspacesCol(targetEmail).document(uid))
      wb.commit().await()
      TransactionOutcome(true, "Removed $targetEmail from workspace")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(OperationType.DELETE, "users/$uid/members/$targetEmail", e)
      TransactionOutcome(false, e.localizedMessage ?: "Failed to remove teammate.")
    }
  }

  private fun <T> observeCollection(
    query: Query,
    path: String,
    mapper: (DocumentSnapshot) -> T?,
  ): Flow<List<T>> =
    callbackFlow {
      val registration =
        query.addSnapshotListener { snapshot, error ->
          if (error != null) {
            close(error)
            return@addSnapshotListener
          }
          val list = snapshot?.documents?.mapNotNull(mapper).orEmpty()
          trySend(list)
        }
      awaitClose { registration.remove() }
    }.catch { err ->
      if (err is CancellationException) throw err
      val info = handleFirestoreError(OperationType.LIST, path, err)
      if (info.isPermissionDenied) {
        emit(emptyList())
      } else {
        throw err
      }
    }

  override suspend fun saveItem(
    item: InventoryItem,
    selectedWarehouse: String,
    actor: String,
  ): Result<Pair<String, ReorderOrder?>> =
    runCatching {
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
        ensureWarehouseExists(cleanWarehouse, cleanBin)
      }

      val normalized =
        item.copy(
          sku = cleanSku,
          name = item.name.trim(),
          category = item.category.trim().ifBlank { "General" },
          supplier = item.supplier.trim(),
          binLocation = cleanBin,
          warehouseQuantities = existingWhMap,
          warehouseBins = existingBinsMap,
          hsnCode = item.hsnCode.trim().uppercase(Locale.US),
          gstRatePercent = item.gstRatePercent.coerceIn(0, 28),
        )

      val docRef =
        if (normalized.docId.isBlank()) {
          itemsCol().document()
        } else {
          itemsCol().document(normalized.docId)
        }

      if (normalized.docId.isBlank()) {
        val payload = itemPayload(normalized, isCreate = true)
        docRef.set(payload).await()
        logMovement(
          itemDocId = docRef.id,
          itemName = normalized.name,
          sku = normalized.sku,
          type = MovementType.RECEIVE.label,
          delta = normalized.quantity,
          resultingQuantity = normalized.quantity,
          reason = "Initial Stock",
          actor = actor,
          warehouseName = cleanWarehouse,
        )
        if (normalized.batchCode.isNotBlank() && normalized.quantity > 0) {
          batchesCol().document().set(
            hashMapOf(
              "itemDocId" to docRef.id,
              "sku" to normalized.sku,
              "itemName" to normalized.name,
              "code" to normalized.batchCode.trim().uppercase(Locale.US),
              "quantity" to normalized.quantity,
              "expiryDateMillis" to normalized.expiryDateMillis,
              "createdAt" to FieldValue.serverTimestamp(),
            )
          ).await()
        }
      } else {
        val payload = itemPayload(normalized, isCreate = false)
        docRef.update(payload).await()
      }

      val savedItem = normalized.copy(docId = docRef.id)
      val autoOrder = triggerAutoReorderIfNeeded(savedItem)
      docRef.id to autoOrder
    }.onFailure {
      if (it is CancellationException) throw it
      handleFirestoreError(OperationType.WRITE, "users/$uid/items", it)
    }

  override suspend fun deleteItem(itemDocId: String): Result<Unit> =
    runCatching {
      val batchSnap = batchesCol().whereEqualTo("itemDocId", itemDocId).get().await()
      val batch = firestore.batch()
      batchSnap.documents.forEach { batch.delete(it.reference) }
      batch.delete(itemsCol().document(itemDocId))
      batch.commit().await()
      Unit
    }.onFailure {
      if (it is CancellationException) throw it
      handleFirestoreError(OperationType.DELETE, "users/$uid/items/$itemDocId", it)
    }

  override suspend fun adjustStock(
    itemDocId: String,
    delta: Int,
    reason: String,
    actor: String,
  ): TransactionOutcome {
    val type = if (delta >= 0) MovementType.RECEIVE else MovementType.SALE
    return recordTransaction(itemDocId, type, kotlin.math.abs(delta), reason, actor)
  }

  override suspend fun recordTransaction(
    itemDocId: String,
    type: MovementType,
    amountOrCount: Int,
    reason: String,
    actor: String,
    warehouseName: String,
  ): TransactionOutcome {
    return try {
      if (amountOrCount < 0 || (type != MovementType.DISCREPANCY && amountOrCount == 0)) {
        return TransactionOutcome(false, "Enter a valid quantity.")
      }

      val itemRef = itemsCol().document(itemDocId)
      val txResult =
        firestore.runTransaction { tx ->
          val snapshot = tx.get(itemRef)
          val item = docToItem(snapshot) ?: return@runTransaction null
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
            throw IllegalStateException(
              "Blocked: ${type.label} of $amountOrCount exceeds available stock (${item.quantity})."
            )
          }

          val primaryWh =
            warehouseName.takeIf { it.isNotBlank() }
              ?: item.warehouseQuantities.keys.firstOrNull()
              ?: ""
          val updatedWhMap = StockMath.allocateQuantityDelta(item.warehouseQuantities, primaryWh, delta)
          val newReserve =
            if (type == MovementType.RESERVE) item.reserveQuantity + amountOrCount else item.reserveQuantity

          val updateFields =
            hashMapOf<String, Any>(
              "quantity" to newQuantity,
              "warehouseQuantities" to updatedWhMap.mapValues { it.value.toLong() },
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          if (newReserve != item.reserveQuantity) {
            updateFields["reserveQuantity"] = newReserve
          }
          tx.update(itemRef, updateFields)

          val updatedItem =
            item.copy(
              quantity = newQuantity,
              reserveQuantity = newReserve,
              warehouseQuantities = updatedWhMap,
            )
          Triple(updatedItem, delta, primaryWh)
        }.await() ?: return TransactionOutcome(false, "Product not found.")

      val (updatedItem, delta, primaryWh) = txResult
      val newQuantity = updatedItem.quantity

      runCatching { applyFifoBatchDelta(updatedItem, delta) }

      logMovement(
        itemDocId = itemDocId,
        itemName = updatedItem.name,
        sku = updatedItem.sku,
        type = type.label,
        delta = delta,
        resultingQuantity = newQuantity,
        reason = reason.ifBlank { type.label },
        actor = actor,
        warehouseName = primaryWh,
      )

      val autoOrder = triggerAutoReorderIfNeeded(updatedItem)
      TransactionOutcome(
        success = true,
        message = "${type.label} recorded. ${updatedItem.name} now $newQuantity.",
        autoOrder = autoOrder,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: IllegalStateException) {
      TransactionOutcome(false, e.message ?: "Blocked by stock check.")
    } catch (e: Exception) {
      handleFirestoreError(OperationType.UPDATE, "users/$uid/items/$itemDocId", e)
      TransactionOutcome(false, e.localizedMessage ?: "Failed to update stock.")
    }
  }

  override suspend fun releaseReserve(itemDocId: String, actor: String): TransactionOutcome {
    return try {
      val item = docToItem(itemsCol().document(itemDocId).get().await())
        ?: return TransactionOutcome(false, "Product not found.")
      if (item.reserveQuantity <= 0) {
        return TransactionOutcome(false, "No reserve units held for ${item.sku}.")
      }
      val released = item.reserveQuantity
      val newQuantity = item.quantity + released
      val primaryWh = item.warehouseQuantities.keys.firstOrNull() ?: ""
      val updatedWhMap = StockMath.allocateQuantityDelta(item.warehouseQuantities, primaryWh, released)

      itemsCol().document(itemDocId).update(
        mapOf(
          "quantity" to newQuantity,
          "reserveQuantity" to 0,
          "warehouseQuantities" to updatedWhMap.mapValues { it.value.toLong() },
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()

      logMovement(
        itemDocId = itemDocId,
        itemName = item.name,
        sku = item.sku,
        type = MovementType.RECEIVE.label,
        delta = released,
        resultingQuantity = newQuantity,
        reason = "Reserve stock released to floor",
        actor = actor,
        warehouseName = primaryWh,
      )
      TransactionOutcome(true, "Released $released reserve units for ${item.name}.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(OperationType.UPDATE, "users/$uid/items/$itemDocId", e)
      TransactionOutcome(false, e.localizedMessage ?: "Unable to release reserve.")
    }
  }

  override suspend fun holdReserve(
    itemDocId: String,
    amount: Int,
    actor: String,
  ): TransactionOutcome {
    val doc = runCatching { itemsCol().document(itemDocId).get().await() }.getOrNull()
    val item = doc?.let(::docToItem) ?: return TransactionOutcome(false, "Product not found.")
    val safeAmount = amount.coerceAtLeast(1)
    if (item.quantity < safeAmount) {
      return TransactionOutcome(false, "Need at least $safeAmount units in stock to reserve.")
    }
    return recordTransaction(itemDocId, MovementType.RESERVE, safeAmount, "Safety reserve hold", actor)
  }

  override suspend fun addWarehouse(name: String, code: String, binsCsv: String): TransactionOutcome {
    val cleanName = name.trim()
    if (cleanName.isEmpty()) return TransactionOutcome(false, "Enter a warehouse name.")
    return try {
      val existing = warehousesCol().get().await().documents.mapNotNull(::docToWarehouse)
      if (existing.any { it.name.equals(cleanName, ignoreCase = true) }) {
        return TransactionOutcome(false, "Warehouse '$cleanName' already exists.")
      }
      val cleanCode =
        code.trim().uppercase(Locale.US).ifBlank {
          cleanName.take(4).uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "")
        }
      warehousesCol().document().set(
        hashMapOf(
          "name" to cleanName,
          "code" to cleanCode,
          "binsCsv" to binsCsv.trim().uppercase(Locale.US),
          "primaryLocation" to existing.isEmpty(),
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      TransactionOutcome(true, "Added warehouse: $cleanName")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(OperationType.CREATE, "users/$uid/warehouses", e)
      TransactionOutcome(false, e.localizedMessage ?: "Could not add warehouse.")
    }
  }

  override suspend fun updateWarehouseBins(warehouseDocId: String, binsCsv: String): TransactionOutcome {
    return try {
      warehousesCol().document(warehouseDocId).update("binsCsv", binsCsv.trim().uppercase(Locale.US)).await()
      TransactionOutcome(true, "Updated bin zones")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(OperationType.UPDATE, "users/$uid/warehouses/$warehouseDocId", e)
      TransactionOutcome(false, e.localizedMessage ?: "Failed to update bins.")
    }
  }

  override suspend fun transferWarehouseStock(
    itemDocId: String,
    fromWarehouse: String,
    toWarehouse: String,
    toBin: String,
    quantity: Int,
    actor: String,
  ): TransactionOutcome {
    if (fromWarehouse == toWarehouse) return TransactionOutcome(false, "Select two different warehouses.")
    if (quantity <= 0) return TransactionOutcome(false, "Enter a positive quantity.")
    return try {
      val item = docToItem(itemsCol().document(itemDocId).get().await())
        ?: return TransactionOutcome(false, "Product not found.")
      val whMap = item.warehouseQuantities.toMutableMap()
      if (whMap.isEmpty() && item.quantity > 0) {
        whMap[fromWarehouse] = item.quantity
      }
      val avail = whMap[fromWarehouse] ?: 0
      if (avail < quantity) {
        return TransactionOutcome(false, "Only $avail units available in $fromWarehouse.")
      }
      whMap[fromWarehouse] = avail - quantity
      whMap[toWarehouse] = (whMap[toWarehouse] ?: 0) + quantity

      val binsMap = item.warehouseBins.toMutableMap()
      val cleanToBin = toBin.trim().uppercase(Locale.US)
      if (cleanToBin.isNotBlank()) {
        binsMap[toWarehouse] = cleanToBin
      }

      itemsCol().document(itemDocId).update(
        mapOf(
          "warehouseQuantities" to whMap.mapValues { it.value.toLong() },
          "warehouseBins" to binsMap,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()

      ensureWarehouseExists(toWarehouse, cleanToBin)
      val binNote = if (cleanToBin.isNotBlank()) " (Bin $cleanToBin)" else ""
      logMovement(
        itemDocId = itemDocId,
        itemName = item.name,
        sku = item.sku,
        type = MovementType.TRANSFER.label,
        delta = 0,
        resultingQuantity = item.quantity,
        reason = "$quantity u: $fromWarehouse -> $toWarehouse$binNote",
        actor = actor,
        warehouseName = toWarehouse,
      )
      TransactionOutcome(true, "Transferred $quantity ${item.sku}: $fromWarehouse -> $toWarehouse$binNote")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(OperationType.UPDATE, "users/$uid/items/$itemDocId", e)
      TransactionOutcome(false, e.localizedMessage ?: "Transfer failed.")
    }
  }

  override suspend fun addBatch(
    itemDocId: String,
    code: String,
    quantity: Int,
    expiryDateMillis: Long?,
    actor: String,
  ): TransactionOutcome {
    val cleanCode = code.trim().uppercase(Locale.US)
    if (cleanCode.isEmpty() || quantity <= 0) {
      return TransactionOutcome(false, "Enter a batch code and positive quantity.")
    }
    return try {
      val item = docToItem(itemsCol().document(itemDocId).get().await())
        ?: return TransactionOutcome(false, "Product not found.")
      val existing =
        batchesCol().whereEqualTo("itemDocId", itemDocId).get().await().documents.mapNotNull(::docToBatch)
      if (existing.any { it.code.equals(cleanCode, ignoreCase = true) }) {
        return TransactionOutcome(false, "Batch '$cleanCode' already exists for ${item.sku}.")
      }
      batchesCol().document().set(
        hashMapOf(
          "itemDocId" to itemDocId,
          "sku" to item.sku,
          "itemName" to item.name,
          "code" to cleanCode,
          "quantity" to quantity,
          "expiryDateMillis" to expiryDateMillis,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()

      val newQty = item.quantity + quantity
      val primaryWh = item.warehouseQuantities.keys.firstOrNull() ?: ""
      val updatedWh = StockMath.allocateQuantityDelta(item.warehouseQuantities, primaryWh, quantity)
      itemsCol().document(itemDocId).update(
        mapOf(
          "quantity" to newQty,
          "batchCode" to item.batchCode.ifBlank { cleanCode },
          "expiryDateMillis" to (item.expiryDateMillis ?: expiryDateMillis),
          "warehouseQuantities" to updatedWh.mapValues { it.value.toLong() },
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()

      logMovement(
        itemDocId = itemDocId,
        itemName = item.name,
        sku = item.sku,
        type = MovementType.RECEIVE.label,
        delta = quantity,
        resultingQuantity = newQty,
        reason = "New batch $cleanCode",
        actor = actor,
        warehouseName = primaryWh,
      )
      TransactionOutcome(true, "Batch $cleanCode added (+$quantity units for ${item.name}).")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(OperationType.CREATE, "users/$uid/batches", e)
      TransactionOutcome(false, e.localizedMessage ?: "Failed to add batch.")
    }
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
  ): TransactionOutcome {
    if (plate.isBlank() || supplier.isBlank()) {
      return TransactionOutcome(false, "Enter vehicle plate and supplier.")
    }
    return try {
      vehiclesCol().document().set(
        hashMapOf(
          "plate" to plate.trim().uppercase(Locale.US),
          "vehicleType" to vehicleType.trim().ifBlank { "Truck" },
          "supplier" to supplier.trim(),
          "dayOffset" to dayOffset.coerceIn(0, 30),
          "hour" to hour.coerceIn(0, 23),
          "minute" to minute.coerceIn(0, 59),
          "dock" to dock.trim().uppercase(Locale.US).ifBlank { "D1" },
          "cargoSummary" to cargoSummary.trim(),
          "cargoPairs" to cargoPairs.trim().uppercase(Locale.US),
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      TransactionOutcome(true, "Scheduled vehicle ${plate.trim().uppercase(Locale.US)}")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(OperationType.CREATE, "users/$uid/vehicles", e)
      TransactionOutcome(false, e.localizedMessage ?: "Could not schedule vehicle.")
    }
  }

  override suspend fun addBackupSupplier(
    mainSupplier: String,
    backupName: String,
    leadTimeDays: Int,
    priceDeltaLabel: String,
  ): TransactionOutcome {
    if (mainSupplier.isBlank() || backupName.isBlank()) {
      return TransactionOutcome(false, "Enter main and backup supplier names.")
    }
    return try {
      backupsCol().document().set(
        hashMapOf(
          "mainSupplier" to mainSupplier.trim(),
          "backupName" to backupName.trim(),
          "leadTimeDays" to leadTimeDays.coerceAtLeast(1),
          "priceDeltaLabel" to priceDeltaLabel.trim().ifBlank { "+0%" },
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      TransactionOutcome(true, "Saved backup supplier ${backupName.trim()}")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(OperationType.CREATE, "users/$uid/backupSuppliers", e)
      TransactionOutcome(false, e.localizedMessage ?: "Could not add backup supplier.")
    }
  }

  override suspend fun switchSupplierToBackup(mainSupplier: String): TransactionOutcome {
    return try {
      val backup =
        backupsCol().get().await().documents.mapNotNull(::docToBackupSupplier)
          .firstOrNull { it.mainSupplier == mainSupplier }
          ?: return TransactionOutcome(false, "No backup configured for $mainSupplier.")
      val openOrders =
        ordersCol().get().await().documents.mapNotNull(::docToOrder).filter {
          it.supplier == mainSupplier &&
            (it.statusEnum == ReorderStatus.PENDING || it.statusEnum == ReorderStatus.APPROVED)
        }
      if (openOrders.isEmpty()) {
        return TransactionOutcome(false, "No pending or approved orders with $mainSupplier.")
      }
      val batch = firestore.batch()
      openOrders.forEach { order ->
        batch.update(
          ordersCol().document(order.docId),
          mapOf(
            "supplier" to backup.backupName,
            "rationale" to "${order.rationale} [Backup: ${backup.backupName}, ${backup.priceDeltaLabel}]",
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      TransactionOutcome(true, "Switched ${openOrders.size} order(s) to ${backup.backupName}.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(OperationType.UPDATE, "users/$uid/orders", e)
      TransactionOutcome(false, e.localizedMessage ?: "Failed to switch supplier.")
    }
  }

  override suspend fun applyForecastTuning(
    itemDocId: String,
    recommendedReorderPoint: Int,
    recommendedOrderQty: Int,
    rationale: String,
  ): ReorderOrder? {
    return try {
      val item = docToItem(itemsCol().document(itemDocId).get().await()) ?: return null
      val newPoint = max(1, recommendedReorderPoint)
      val newOrderQty = max(1, recommendedOrderQty)
      itemsCol().document(itemDocId).update(
        mapOf(
          "reorderPoint" to newPoint,
          "reorderQuantity" to newOrderQty,
          "autoReorderEnabled" to true,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      val updated =
        item.copy(reorderPoint = newPoint, reorderQuantity = newOrderQty, autoReorderEnabled = true)
      if (updated.quantity <= updated.reorderPoint) {
        createOrderIfNoneOpen(updated, autoGenerated = true, rationale = rationale)
      } else {
        null
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(OperationType.UPDATE, "users/$uid/items/$itemDocId", e)
      null
    }
  }

  override suspend fun runAutoReorderSweep(): List<ReorderOrder> {
    return try {
      val allItems = itemsCol().get().await().documents.mapNotNull(::docToItem)
      val created = mutableListOf<ReorderOrder>()
      for (item in allItems) {
        if (item.autoReorderEnabled && item.quantity <= item.reorderPoint) {
          triggerAutoReorderIfNeeded(item)?.let { created.add(it) }
        }
      }
      created
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(OperationType.LIST, "users/$uid/items", e)
      emptyList()
    }
  }

  override suspend fun createLeadTimeSuggestedPo(itemDocId: String): TransactionOutcome {
    return try {
      val item = docToItem(itemsCol().document(itemDocId).get().await())
        ?: return TransactionOutcome(false, "Product not found.")
      if (countOpenOrdersForItem(itemDocId) > 0) {
        return TransactionOutcome(false, "An open PO already exists for ${item.sku}.")
      }
      val suggested = StockMath.computeSuggestedReorderQty(item)
      if (suggested <= 0) {
        return TransactionOutcome(false, "${item.sku} already covers lead time + 7d.")
      }
      val order =
        createManualOrder(
          item = item,
          quantity = suggested,
          rationale = "Lead-time suggestion: ${max(1, item.leadTimeDays)}d delivery + 7d buffer.",
        )
      TransactionOutcome(true, "Drafted PO for $suggested x ${item.sku}.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(OperationType.CREATE, "users/$uid/orders", e)
      TransactionOutcome(false, e.localizedMessage ?: "Failed to draft PO.")
    }
  }

  override suspend fun applyClearanceDiscount(itemDocId: String, discountPercent: Int): TransactionOutcome {
    return try {
      val item = docToItem(itemsCol().document(itemDocId).get().await())
        ?: return TransactionOutcome(false, "Product not found.")
      val pct = discountPercent.coerceIn(5, 60)
      val discounted = item.sellingPrice * (100 - pct) / 100.0
      val floorPrice = max(0.50, item.unitCost * 0.65)
      val finalPrice = round(max(floorPrice, discounted) * 100.0) / 100.0
      if (finalPrice >= item.sellingPrice) {
        return TransactionOutcome(false, "${item.sku} is already at floor clearance price.")
      }
      itemsCol().document(itemDocId).update(
        mapOf(
          "sellingPrice" to finalPrice,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      TransactionOutcome(true, "Marked ${item.name} down $pct% to ${IndiaFormat.formatInr(finalPrice)}.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(OperationType.UPDATE, "users/$uid/items/$itemDocId", e)
      TransactionOutcome(false, e.localizedMessage ?: "Failed to apply discount.")
    }
  }

  override suspend fun createManualOrder(item: InventoryItem, quantity: Int, rationale: String): ReorderOrder {
    val safeQty = quantity.coerceAtLeast(1)
    val docRef = ordersCol().document()
    val estCost = safeQty * item.unitCost
    docRef.set(
      hashMapOf(
        "itemDocId" to item.docId,
        "itemName" to item.name,
        "sku" to item.sku,
        "supplier" to item.supplier,
        "orderQuantity" to safeQty,
        "estimatedCost" to estCost,
        "status" to ReorderStatus.PENDING.name,
        "autoGenerated" to false,
        "rationale" to rationale,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    ).await()
    return ReorderOrder(
      docId = docRef.id,
      itemDocId = item.docId,
      itemName = item.name,
      sku = item.sku,
      supplier = item.supplier,
      orderQuantity = safeQty,
      estimatedCost = estCost,
      status = ReorderStatus.PENDING.name,
      autoGenerated = false,
      rationale = rationale,
    )
  }

  override suspend fun approveOrder(orderDocId: String) {
    runCatching {
      val order = docToOrder(ordersCol().document(orderDocId).get().await()) ?: return
      if (order.statusEnum == ReorderStatus.PENDING) {
        ordersCol().document(orderDocId).update(
          mapOf("status" to ReorderStatus.APPROVED.name, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
      }
    }.onFailure {
      if (it is CancellationException) throw it
      handleFirestoreError(OperationType.UPDATE, "users/$uid/orders/$orderDocId", it)
    }
  }

  override suspend fun approveAllPending() {
    runCatching {
      val pending = ordersCol().whereEqualTo("status", ReorderStatus.PENDING.name).get().await()
      if (pending.isEmpty) return
      val batch = firestore.batch()
      pending.documents.forEach {
        batch.update(
          it.reference,
          mapOf("status" to ReorderStatus.APPROVED.name, "updatedAt" to FieldValue.serverTimestamp()),
        )
      }
      batch.commit().await()
    }.onFailure {
      if (it is CancellationException) throw it
      handleFirestoreError(OperationType.UPDATE, "users/$uid/orders", it)
    }
  }

  override suspend fun markOrderSent(orderDocId: String) {
    runCatching {
      val order = docToOrder(ordersCol().document(orderDocId).get().await()) ?: return
      if (order.statusEnum == ReorderStatus.APPROVED || order.statusEnum == ReorderStatus.PENDING) {
        ordersCol().document(orderDocId).update(
          mapOf("status" to ReorderStatus.SENT.name, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
      }
    }.onFailure {
      if (it is CancellationException) throw it
      handleFirestoreError(OperationType.UPDATE, "users/$uid/orders/$orderDocId", it)
    }
  }

  override suspend fun receiveOrder(orderDocId: String, actor: String) {
    runCatching {
      val order = docToOrder(ordersCol().document(orderDocId).get().await()) ?: return
      if (order.statusEnum == ReorderStatus.RECEIVED || order.statusEnum == ReorderStatus.CANCELLED) return
      ordersCol().document(orderDocId).update(
        mapOf("status" to ReorderStatus.RECEIVED.name, "updatedAt" to FieldValue.serverTimestamp())
      ).await()
      val reason = if (order.autoGenerated) "Auto-Reorder Received" else "PO Received"
      recordTransaction(order.itemDocId, MovementType.RECEIVE, order.orderQuantity, reason, actor)
    }.onFailure {
      if (it is CancellationException) throw it
      handleFirestoreError(OperationType.UPDATE, "users/$uid/orders/$orderDocId", it)
    }
  }

  override suspend fun cancelOrder(orderDocId: String) {
    runCatching {
      val order = docToOrder(ordersCol().document(orderDocId).get().await()) ?: return
      if (
        order.statusEnum == ReorderStatus.PENDING ||
          order.statusEnum == ReorderStatus.APPROVED ||
          order.statusEnum == ReorderStatus.SENT
      ) {
        ordersCol().document(orderDocId).update(
          mapOf("status" to ReorderStatus.CANCELLED.name, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
      }
    }.onFailure {
      if (it is CancellationException) throw it
      handleFirestoreError(OperationType.UPDATE, "users/$uid/orders/$orderDocId", it)
    }
  }

  override suspend fun exportInventoryCsv(): String {
    val allItems = itemsCol().get().await().documents.mapNotNull(::docToItem)
    return buildString {
      appendLine("SKU,Name,Category,HSN,GST%,Supplier,Qty,Reserve,Min,Cost(INR),MRP(INR),Bin,Warehouses")
      allItems.forEach { item ->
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
  }

  override suspend fun exportMovementsCsv(): String {
    val allMovs =
      movementsCol().orderBy("createdAt", Query.Direction.DESCENDING).limit(200).get().await()
        .documents.mapNotNull(::docToMovement)
    val fmt = SimpleDateFormat("dd-MM-yyyy HH:mm", IndiaFormat.INDIA_LOCALE)
    return buildString {
      appendLine("Time,SKU,Product,Type,Delta,Balance,Warehouse,Actor,Reason")
      allMovs.forEach { m ->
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
        items = itemsCol().get().await().documents.mapNotNull(::docToItem),
        movements = movementsCol().get().await().documents.mapNotNull(::docToMovement),
        orders = ordersCol().get().await().documents.mapNotNull(::docToOrder),
        warehouses = warehousesCol().get().await().documents.mapNotNull(::docToWarehouse),
        batches = batchesCol().get().await().documents.mapNotNull(::docToBatch),
        vehicles = vehiclesCol().get().await().documents.mapNotNull(::docToVehicle),
        backupSuppliers = backupsCol().get().await().documents.mapNotNull(::docToBackupSupplier),
      )
    return backupAdapter.toJson(backup)
  }

  override suspend fun restoreBackupJson(json: String): TransactionOutcome {
    val parsed =
      runCatching { backupAdapter.fromJson(json) }.getOrNull()
        ?: return TransactionOutcome(false, "Invalid StockChest JSON backup file.")
    return try {
      // Clear existing collections before importing
      clearCollection(itemsCol())
      clearCollection(movementsCol())
      clearCollection(ordersCol())
      clearCollection(warehousesCol())
      clearCollection(batchesCol())
      clearCollection(vehiclesCol())
      clearCollection(backupsCol())

      val oldToNewItemId = mutableMapOf<String, String>()
      parsed.warehouses.forEach { w ->
        val ref = if (w.docId.isNotBlank()) warehousesCol().document(w.docId) else warehousesCol().document()
        ref.set(
          hashMapOf(
            "name" to w.name,
            "code" to w.code,
            "binsCsv" to w.binsCsv,
            "primaryLocation" to w.primaryLocation,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      parsed.items.forEach { item ->
        val ref = if (item.docId.isNotBlank()) itemsCol().document(item.docId) else itemsCol().document()
        oldToNewItemId[item.docId] = ref.id
        ref.set(itemPayload(item.copy(docId = ref.id), isCreate = true)).await()
      }
      parsed.batches.forEach { b ->
        val ref = batchesCol().document()
        val mappedId = oldToNewItemId[b.itemDocId] ?: b.itemDocId
        if (mappedId.isNotBlank()) {
          ref.set(
            hashMapOf(
              "itemDocId" to mappedId,
              "sku" to b.sku,
              "itemName" to b.itemName,
              "code" to b.code,
              "quantity" to b.quantity,
              "expiryDateMillis" to b.expiryDateMillis,
              "createdAt" to FieldValue.serverTimestamp(),
            )
          ).await()
        }
      }
      parsed.vehicles.forEach { v ->
        vehiclesCol().document().set(
          hashMapOf(
            "plate" to v.plate,
            "vehicleType" to v.vehicleType,
            "supplier" to v.supplier,
            "dayOffset" to v.dayOffset.coerceIn(0, 30),
            "hour" to v.hour.coerceIn(0, 23),
            "minute" to v.minute.coerceIn(0, 59),
            "dock" to v.dock,
            "cargoSummary" to v.cargoSummary,
            "cargoPairs" to v.cargoPairs,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      parsed.backupSuppliers.forEach { s ->
        backupsCol().document().set(
          hashMapOf(
            "mainSupplier" to s.mainSupplier,
            "backupName" to s.backupName,
            "leadTimeDays" to max(1, s.leadTimeDays),
            "priceDeltaLabel" to s.priceDeltaLabel,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      TransactionOutcome(true, "Restored ${parsed.items.size} SKUs to cloud storage.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(OperationType.WRITE, "users/$uid", e)
      TransactionOutcome(false, e.localizedMessage ?: "Backup restore failed.")
    }
  }

  override suspend fun buildExecutiveSummaryReport(): String {
    val allItems = itemsCol().get().await().documents.mapNotNull(::docToItem)
    val allOrders = ordersCol().get().await().documents.mapNotNull(::docToOrder)
    val allVehicles = vehiclesCol().get().await().documents.mapNotNull(::docToVehicle)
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
    val eWayOrders = allOrders.count { it.requiresEWayBill && (it.statusEnum == ReorderStatus.PENDING || it.statusEnum == ReorderStatus.APPROVED || it.statusEnum == ReorderStatus.SENT) }
    return buildString {
      appendLine("StockChest — Executive Inventory Summary (India / INR)")
      appendLine("User ID: $uid")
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

  private suspend fun ensureWarehouseExists(name: String, binCode: String) {
    val existing = warehousesCol().get().await().documents.mapNotNull(::docToWarehouse)
    val match = existing.firstOrNull { it.name.equals(name, ignoreCase = true) }
    if (match == null) {
      warehousesCol().document().set(
        hashMapOf(
          "name" to name,
          "code" to name.take(4).uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), ""),
          "binsCsv" to binCode,
          "primaryLocation" to existing.isEmpty(),
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    } else if (binCode.isNotBlank() && !match.parsedBins().contains(binCode)) {
      val updatedCsv = (match.parsedBins() + binCode).joinToString(", ")
      warehousesCol().document(match.docId).update("binsCsv", updatedCsv).await()
    }
  }

  private suspend fun applyFifoBatchDelta(item: InventoryItem, delta: Int) {
    val batches =
      batchesCol().whereEqualTo("itemDocId", item.docId).get().await()
        .documents.mapNotNull(::docToBatch)
        .sortedBy { it.expiryDateMillis ?: Long.MAX_VALUE }
    if (delta < 0 && batches.isNotEmpty()) {
      var toDeduct = -delta
      val wb = firestore.batch()
      for (b in batches) {
        if (toDeduct <= 0) break
        val ref = batchesCol().document(b.docId)
        if (b.quantity <= toDeduct) {
          toDeduct -= b.quantity
          wb.delete(ref)
        } else {
          wb.update(ref, "quantity", b.quantity - toDeduct)
          toDeduct = 0
        }
      }
      wb.commit().await()
    } else if (delta > 0 && batches.isNotEmpty()) {
      val newest = batches.maxByOrNull { it.expiryDateMillis ?: Long.MAX_VALUE }
      if (newest != null) {
        batchesCol().document(newest.docId).update("quantity", newest.quantity + delta).await()
      }
    }
  }

  private suspend fun triggerAutoReorderIfNeeded(item: InventoryItem): ReorderOrder? {
    if (!item.autoReorderEnabled || item.quantity > item.reorderPoint) return null
    val rationale =
      if (item.quantity == 0) {
        "Urgent auto-order: ${item.sku} is out of stock (${item.reserveQuantity} in reserve)."
      } else {
        "Auto-triggered: stock (${item.quantity}) reached reorder point (${item.reorderPoint})."
      }
    return createOrderIfNoneOpen(item, autoGenerated = true, rationale = rationale)
  }

  private suspend fun createOrderIfNoneOpen(
    item: InventoryItem,
    autoGenerated: Boolean,
    rationale: String,
  ): ReorderOrder? {
    if (countOpenOrdersForItem(item.docId) > 0) return null
    val qty = item.reorderQuantity.coerceAtLeast(1)
    val estCost = qty * item.unitCost
    val docRef = ordersCol().document()
    docRef.set(
      hashMapOf(
        "itemDocId" to item.docId,
        "itemName" to item.name,
        "sku" to item.sku,
        "supplier" to item.supplier,
        "orderQuantity" to qty,
        "estimatedCost" to estCost,
        "status" to ReorderStatus.PENDING.name,
        "autoGenerated" to autoGenerated,
        "rationale" to rationale,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    ).await()
    return ReorderOrder(
      docId = docRef.id,
      itemDocId = item.docId,
      itemName = item.name,
      sku = item.sku,
      supplier = item.supplier,
      orderQuantity = qty,
      estimatedCost = estCost,
      status = ReorderStatus.PENDING.name,
      autoGenerated = autoGenerated,
      rationale = rationale,
    )
  }

  private suspend fun countOpenOrdersForItem(itemDocId: String): Int {
    val docs = ordersCol().whereEqualTo("itemDocId", itemDocId).get().await().documents
    return docs.count { doc ->
      val status = doc.getString("status")
      status == ReorderStatus.PENDING.name ||
        status == ReorderStatus.APPROVED.name ||
        status == ReorderStatus.SENT.name
    }
  }

  private suspend fun logMovement(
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
    movementsCol().document().set(
      hashMapOf(
        "itemDocId" to itemDocId,
        "itemName" to itemName,
        "sku" to sku,
        "type" to type,
        "delta" to delta,
        "resultingQuantity" to resultingQuantity,
        "reason" to reason,
        "actor" to actor.ifBlank { defaultActor },
        "warehouseName" to warehouseName,
        "createdAt" to FieldValue.serverTimestamp(),
      )
    ).await()
  }

  override suspend fun deleteAllUserCloudData(
    personalUid: String,
    personalEmail: String,
  ): Result<Unit> =
    runCatching {
      val personalDoc = firestore.collection("users").document(personalUid)
      clearCollection(personalDoc.collection("items"))
      clearCollection(personalDoc.collection("movements"))
      clearCollection(personalDoc.collection("orders"))
      clearCollection(personalDoc.collection("warehouses"))
      clearCollection(personalDoc.collection("batches"))
      clearCollection(personalDoc.collection("vehicles"))
      clearCollection(personalDoc.collection("backupSuppliers"))
      val personalMembers = personalDoc.collection("members").get().await()
      personalMembers.documents.forEach { doc ->
        val memberEmail = doc.id
        runCatching { directoryWorkspacesCol(memberEmail).document(personalUid).delete().await() }
      }
      clearCollection(personalDoc.collection("members"))
      val normEmail = WorkspaceRole.normalizeEmail(personalEmail)
      if (normEmail.isNotBlank()) {
        runCatching { clearCollection(directoryWorkspacesCol(normEmail)) }
      }
      personalDoc.delete().await()
      Unit
    }.onFailure {
      if (it is CancellationException) throw it
      handleFirestoreError(OperationType.DELETE, "users/$personalUid", it)
    }

  private suspend fun clearCollection(col: CollectionReference) {
    val snap = col.get().await()
    if (snap.isEmpty) return
    snap.documents.chunked(450).forEach { chunk ->
      val wb = firestore.batch()
      chunk.forEach { wb.delete(it.reference) }
      wb.commit().await()
    }
  }

  private fun itemPayload(item: InventoryItem, isCreate: Boolean): HashMap<String, Any?> {
    val map =
      hashMapOf<String, Any?>(
        "sku" to item.sku,
        "name" to item.name,
        "category" to item.category,
        "supplier" to item.supplier,
        "quantity" to item.quantity.coerceAtLeast(0),
        "reorderPoint" to item.reorderPoint.coerceAtLeast(1),
        "reorderQuantity" to item.reorderQuantity.coerceAtLeast(1),
        "dailyUsageRate" to item.dailyUsageRate.coerceAtLeast(0.1),
        "leadTimeDays" to item.leadTimeDays.coerceAtLeast(1),
        "unitCost" to item.unitCost.coerceAtLeast(0.0),
        "sellingPrice" to item.sellingPrice.coerceAtLeast(0.0),
        "reserveQuantity" to item.reserveQuantity.coerceAtLeast(0),
        "batchCode" to item.batchCode,
        "expiryDateMillis" to item.expiryDateMillis,
        "binLocation" to item.binLocation,
        "warehouseQuantities" to item.warehouseQuantities.mapValues { it.value.toLong() },
        "warehouseBins" to item.warehouseBins,
        "autoReorderEnabled" to item.autoReorderEnabled,
        "hsnCode" to item.hsnCode.trim().uppercase(Locale.US),
        "gstRatePercent" to item.gstRatePercent.coerceIn(0, 28),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    if (isCreate) {
      map["createdAt"] = FieldValue.serverTimestamp()
    }
    return map
  }

  private fun docToItem(doc: DocumentSnapshot): InventoryItem? {
    val data = doc.data ?: return null
    val rawWh = data["warehouseQuantities"] as? Map<*, *>
    val whMap =
      rawWh?.entries?.associate {
        it.key.toString() to ((it.value as? Number)?.toInt() ?: 0).coerceAtLeast(0)
      } ?: emptyMap()
    val rawBins = data["warehouseBins"] as? Map<*, *>
    val binsMap =
      rawBins?.entries?.associate { it.key.toString() to (it.value?.toString() ?: "") } ?: emptyMap()
    val updatedAt =
      doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
        ?: System.currentTimeMillis()
    return InventoryItem(
      docId = doc.id,
      sku = data["sku"] as? String ?: "",
      name = data["name"] as? String ?: "",
      category = data["category"] as? String ?: "General",
      supplier = data["supplier"] as? String ?: "",
      quantity = ((data["quantity"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
      reorderPoint = ((data["reorderPoint"] as? Number)?.toInt() ?: 10).coerceAtLeast(1),
      reorderQuantity = ((data["reorderQuantity"] as? Number)?.toInt() ?: 25).coerceAtLeast(1),
      dailyUsageRate = ((data["dailyUsageRate"] as? Number)?.toDouble() ?: 1.0).coerceAtLeast(0.1),
      leadTimeDays = ((data["leadTimeDays"] as? Number)?.toInt() ?: 3).coerceAtLeast(1),
      unitCost = ((data["unitCost"] as? Number)?.toDouble() ?: 0.0).coerceAtLeast(0.0),
      sellingPrice = ((data["sellingPrice"] as? Number)?.toDouble() ?: 0.0).coerceAtLeast(0.0),
      reserveQuantity = ((data["reserveQuantity"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
      batchCode = data["batchCode"] as? String ?: "",
      expiryDateMillis = (data["expiryDateMillis"] as? Number)?.toLong(),
      binLocation = data["binLocation"] as? String ?: "",
      warehouseQuantities = whMap,
      warehouseBins = binsMap,
      autoReorderEnabled = data["autoReorderEnabled"] as? Boolean ?: true,
      hsnCode = data["hsnCode"] as? String ?: "",
      gstRatePercent = ((data["gstRatePercent"] as? Number)?.toInt() ?: 18).coerceIn(0, 28),
      updatedAtMillis = updatedAt,
    )
  }

  private fun docToMovement(doc: DocumentSnapshot): StockMovement? {
    val data = doc.data ?: return null
    val ts =
      doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
        ?: System.currentTimeMillis()
    return StockMovement(
      docId = doc.id,
      itemDocId = data["itemDocId"] as? String ?: "",
      itemName = data["itemName"] as? String ?: "",
      sku = data["sku"] as? String ?: "",
      type = data["type"] as? String ?: MovementType.SALE.label,
      delta = (data["delta"] as? Number)?.toInt() ?: 0,
      resultingQuantity = ((data["resultingQuantity"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
      reason = data["reason"] as? String ?: "",
      actor = data["actor"] as? String ?: defaultActor,
      warehouseName = data["warehouseName"] as? String ?: "",
      timestampMillis = ts,
    )
  }

  private fun docToOrder(doc: DocumentSnapshot): ReorderOrder? {
    val data = doc.data ?: return null
    val ts =
      doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
        ?: System.currentTimeMillis()
    return ReorderOrder(
      docId = doc.id,
      itemDocId = data["itemDocId"] as? String ?: "",
      itemName = data["itemName"] as? String ?: "",
      sku = data["sku"] as? String ?: "",
      supplier = data["supplier"] as? String ?: "",
      orderQuantity = ((data["orderQuantity"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
      estimatedCost = ((data["estimatedCost"] as? Number)?.toDouble() ?: 0.0).coerceAtLeast(0.0),
      status = data["status"] as? String ?: ReorderStatus.PENDING.name,
      autoGenerated = data["autoGenerated"] as? Boolean ?: false,
      rationale = data["rationale"] as? String ?: "",
      createdAtMillis = ts,
    )
  }

  private fun docToWarehouse(doc: DocumentSnapshot): WarehouseLocation? {
    val data = doc.data ?: return null
    return WarehouseLocation(
      docId = doc.id,
      name = data["name"] as? String ?: "",
      code = data["code"] as? String ?: "",
      binsCsv = data["binsCsv"] as? String ?: "",
      primaryLocation = data["primaryLocation"] as? Boolean ?: false,
    )
  }

  private fun docToBatch(doc: DocumentSnapshot): ProductBatch? {
    val data = doc.data ?: return null
    return ProductBatch(
      docId = doc.id,
      itemDocId = data["itemDocId"] as? String ?: "",
      sku = data["sku"] as? String ?: "",
      itemName = data["itemName"] as? String ?: "",
      code = data["code"] as? String ?: "",
      quantity = ((data["quantity"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
      expiryDateMillis = (data["expiryDateMillis"] as? Number)?.toLong(),
    )
  }

  private fun docToVehicle(doc: DocumentSnapshot): DeliveryVehicle? {
    val data = doc.data ?: return null
    return DeliveryVehicle(
      docId = doc.id,
      plate = data["plate"] as? String ?: "",
      vehicleType = data["vehicleType"] as? String ?: "",
      supplier = data["supplier"] as? String ?: "",
      dayOffset = ((data["dayOffset"] as? Number)?.toInt() ?: 0).coerceIn(0, 30),
      hour = ((data["hour"] as? Number)?.toInt() ?: 9).coerceIn(0, 23),
      minute = ((data["minute"] as? Number)?.toInt() ?: 0).coerceIn(0, 59),
      dock = data["dock"] as? String ?: "D1",
      cargoSummary = data["cargoSummary"] as? String ?: "",
      cargoPairs = data["cargoPairs"] as? String ?: "",
    )
  }

  private fun docToBackupSupplier(doc: DocumentSnapshot): BackupSupplier? {
    val data = doc.data ?: return null
    return BackupSupplier(
      docId = doc.id,
      mainSupplier = data["mainSupplier"] as? String ?: "",
      backupName = data["backupName"] as? String ?: "",
      leadTimeDays = ((data["leadTimeDays"] as? Number)?.toInt() ?: 2).coerceAtLeast(1),
      priceDeltaLabel = data["priceDeltaLabel"] as? String ?: "+0%",
    )
  }

  private fun docToMembership(doc: DocumentSnapshot): WorkspaceMembership? {
    val data = doc.data ?: return null
    val ts =
      doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
        ?: 0L
    return WorkspaceMembership(
      email = data["email"] as? String ?: doc.id,
      displayName = data["displayName"] as? String ?: "",
      role = WorkspaceRole.fromString(data["role"] as? String),
      status = data["status"] as? String ?: "ACTIVE",
      ownerUid = data["ownerUid"] as? String ?: uid,
      ownerName = data["ownerName"] as? String ?: "",
      organizationName = data["organizationName"] as? String ?: "",
      updatedAtMillis = ts,
    )
  }

  private fun docToSharedWorkspace(doc: DocumentSnapshot): SharedWorkspaceSummary? {
    val data = doc.data ?: return null
    val ts =
      doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
        ?: 0L
    return SharedWorkspaceSummary(
      ownerUid = data["ownerUid"] as? String ?: doc.id,
      ownerName = data["ownerName"] as? String ?: "",
      organizationName = data["organizationName"] as? String ?: "",
      memberEmail = data["memberEmail"] as? String ?: currentEmailLower,
      role = WorkspaceRole.fromString(data["role"] as? String),
      status = data["status"] as? String ?: "ACTIVE",
      updatedAtMillis = ts,
    )
  }

  private fun csvCell(raw: String): String {
    val escaped = raw.replace("\"", "\"\"")
    return "\"$escaped\""
  }
}
