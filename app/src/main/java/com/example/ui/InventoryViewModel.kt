package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiForecastRepository
import com.example.data.ai.AiForecastSummary
import com.example.data.ai.AiSafetyGuard
import com.example.data.ai.DemandForecast
import com.example.data.ai.InventoryAnalyticsCalculator
import com.example.data.ai.MissingUserGeminiKeyException
import com.example.data.local.AiForecastMode
import com.example.data.local.AppPreferencesStore
import com.example.data.local.BackupSupplier
import com.example.data.local.DeliveryVehicle
import com.example.data.local.InventoryItem
import com.example.data.local.MovementType
import com.example.data.local.ProductBatch
import com.example.data.local.ReorderOrder
import com.example.data.local.ReorderStatus
import com.example.data.local.SharedWorkspaceSummary
import com.example.data.local.StockHealth
import com.example.data.local.StockMovement
import com.example.data.demo.DemoInventoryRepository
import com.example.data.local.WarehouseLocation
import com.example.data.local.WorkspaceMembership
import com.example.data.local.WorkspaceRole
import com.example.data.repository.StockMath
import com.example.data.repository.WorkspaceRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class StockFilter(val label: String) {
  ALL("All"),
  LOW("Low / Out"),
  CRITICAL("Critical"),
  EXPIRING("Expiring Soon"),
  AUTO_REORDER("Auto-Reorder"),
}

enum class StockSort(val label: String) {
  DEFAULT("Priority"),
  COVER("AI Cover"),
  STOCK("Stock"),
  NAME("Name"),
  PRICE("Price"),
  SKU("SKU"),
}

data class AiChatMessage(
  val sender: String,
  val text: String,
)

sealed interface ForecastUiState {
  data object Idle : ForecastUiState
  data object Loading : ForecastUiState
  data object NeedsApiKey : ForecastUiState
  data class Ready(val summary: AiForecastSummary) : ForecastUiState
  data class Error(val message: String) : ForecastUiState
}

sealed interface ApiKeyVerificationState {
  data object Idle : ApiKeyVerificationState
  data object Checking : ApiKeyVerificationState
  data class Verified(val message: String) : ApiKeyVerificationState
  data class Failed(val message: String) : ApiKeyVerificationState
}

private data class CoreSnapshot(
  val items: List<InventoryItem>,
  val orders: List<ReorderOrder>,
  val movements: List<StockMovement>,
  val warehouses: List<WarehouseLocation>,
)

private data class OpsSnapshot(
  val batches: List<ProductBatch>,
  val vehicles: List<DeliveryVehicle>,
  val backupSuppliers: List<BackupSupplier>,
)

private data class FilterSnapshot(
  val query: String,
  val filter: StockFilter,
  val category: String?,
  val warehouseFilter: String?,
  val sortOption: StockSort,
  val sortAscending: Boolean,
)

private data class AiSnapshot(
  val forecast: ForecastUiState,
  val chat: List<AiChatMessage>,
  val answering: Boolean,
  val hasUserGeminiKey: Boolean,
  val maskedGeminiKey: String?,
  val aiSetupSkipped: Boolean,
  val aiForecastMode: AiForecastMode,
)

private data class TeamSnapshot(
  val organizationName: String,
  val workspaceOwnerName: String,
  val resolvedMemberRole: WorkspaceRole?,
  val hasRoleSnapshot: Boolean,
  val teamMembers: List<WorkspaceMembership>,
  val sharedWorkspaces: List<SharedWorkspaceSummary>,
  val ownerPreviewRole: WorkspaceRole,
)

data class InventoryUiState(
  val isDemoMode: Boolean = false,
  val userId: String = "",
  val userName: String = "",
  val userEmail: String = "",
  val activeWorkspaceId: String = "",
  val workspaceOwnerName: String = "",
  val organizationName: String = "",
  val actualRole: WorkspaceRole = WorkspaceRole.OWNER,
  val ownerPreviewRole: WorkspaceRole = WorkspaceRole.OWNER,
  val effectiveRole: WorkspaceRole = WorkspaceRole.OWNER,
  val isMembershipRevoked: Boolean = false,
  val teamMembers: List<WorkspaceMembership> = emptyList(),
  val sharedWorkspaces: List<SharedWorkspaceSummary> = emptyList(),
  val items: List<InventoryItem> = emptyList(),
  val filteredItems: List<InventoryItem> = emptyList(),
  val categories: List<String> = emptyList(),
  val orders: List<ReorderOrder> = emptyList(),
  val movements: List<StockMovement> = emptyList(),
  val warehouses: List<WarehouseLocation> = emptyList(),
  val batches: List<ProductBatch> = emptyList(),
  val vehicles: List<DeliveryVehicle> = emptyList(),
  val backupSuppliers: List<BackupSupplier> = emptyList(),
  val searchQuery: String = "",
  val activeFilter: StockFilter = StockFilter.ALL,
  val selectedCategory: String? = null,
  val selectedWarehouseFilter: String? = null,
  val sortOption: StockSort = StockSort.DEFAULT,
  val sortAscending: Boolean = true,
  val totalUnits: Int = 0,
  val wellStockedCount: Int = 0,
  val lowOrCriticalCount: Int = 0,
  val expiringSoonCount: Int = 0,
  val pendingOrderCount: Int = 0,
  val openReorderCount: Int = 0,
  val totalReserveUnits: Int = 0,
  val totalInventoryValue: Double = 0.0,
  val totalRetailValue: Double = 0.0,
  val forecastState: ForecastUiState = ForecastUiState.Idle,
  val chatMessages: List<AiChatMessage> = emptyList(),
  val isAiAnswering: Boolean = false,
  val hasUserGeminiKey: Boolean = false,
  val maskedGeminiKey: String? = null,
  val aiSetupSkipped: Boolean = false,
  val aiForecastMode: AiForecastMode = AiForecastMode.BOTH_OPTIONAL,
) {
  val isOwnWorkspace: Boolean
    get() = isDemoMode || activeWorkspaceId.isBlank() || activeWorkspaceId == userId

  val isPreviewingRole: Boolean
    get() = !isDemoMode && actualRole == WorkspaceRole.OWNER && ownerPreviewRole != WorkspaceRole.OWNER

  val workspaceDisplayTitle: String
    get() =
      organizationName.ifBlank {
        if (isOwnWorkspace) "${userName.substringBefore(" ").ifBlank { "My" }} StockChest"
        else workspaceOwnerName.ifBlank { "Shared Workspace" }
      }
}

class InventoryViewModel(
  private val uid: String,
  private val userName: String,
  private val userEmail: String,
  private val repository: WorkspaceRepository,
  private val aiForecastRepository: AiForecastRepository,
  private val preferencesStore: AppPreferencesStore? = null,
  private val activeWorkspaceId: String = uid,
  private val isDemoMode: Boolean = false,
) : ViewModel() {

  private val searchQuery = MutableStateFlow("")
  private val activeFilter = MutableStateFlow(StockFilter.ALL)
  private val selectedCategory = MutableStateFlow<String?>(null)
  private val selectedWarehouseFilter = MutableStateFlow<String?>(null)
  private val sortState = MutableStateFlow(StockSort.DEFAULT to true)
  private val forecastState = MutableStateFlow<ForecastUiState>(ForecastUiState.Idle)
  private val chatMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
  private val isAiAnswering = MutableStateFlow(false)
  private val fallbackHasKey = MutableStateFlow(false)
  private val fallbackMaskedKey = MutableStateFlow<String?>(null)
  private val fallbackAiSkipped = MutableStateFlow(false)
  private val fallbackAiMode = MutableStateFlow(AiForecastMode.BOTH_OPTIONAL)
  private val ownerPreviewRole = MutableStateFlow(WorkspaceRole.OWNER)
  private val roleLoaded = MutableStateFlow(isDemoMode || activeWorkspaceId == uid)
  private val resolvedMemberRole =
    MutableStateFlow<WorkspaceRole?>(if (isDemoMode || activeWorkspaceId == uid) WorkspaceRole.OWNER else null)

  init {
    viewModelScope.launch {
      if (isDemoMode) {
        repository.currentUserMemberRole.collect { role ->
          resolvedMemberRole.value = role ?: WorkspaceRole.OWNER
          roleLoaded.value = true
        }
      } else if (activeWorkspaceId == uid) {
        repository.ensureOwnWorkspaceProfile()
      } else {
        repository.currentUserMemberRole.collect { role ->
          resolvedMemberRole.value = role
          roleLoaded.value = true
        }
      }
    }
  }

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  private val _keyVerificationState =
    MutableStateFlow<ApiKeyVerificationState>(ApiKeyVerificationState.Idle)
  val keyVerificationState: StateFlow<ApiKeyVerificationState> = _keyVerificationState.asStateFlow()

  private val coreFlow =
    combine(
      repository.items,
      repository.orders,
      repository.movements,
      repository.warehouses,
    ) { items, orders, movements, warehouses ->
      CoreSnapshot(items, orders, movements, warehouses)
    }

  private val opsFlow =
    combine(
      repository.batches,
      repository.vehicles,
      repository.backupSuppliers,
    ) { batches, vehicles, backups ->
      OpsSnapshot(batches, vehicles, backups)
    }

  private val filterFlow =
    combine(
      combine(searchQuery, activeFilter, selectedCategory) { q, f, c -> Triple(q, f, c) },
      selectedWarehouseFilter,
      sortState,
    ) { (q, f, c), wh, sort ->
      FilterSnapshot(
        query = q,
        filter = f,
        category = c,
        warehouseFilter = wh,
        sortOption = sort.first,
        sortAscending = sort.second,
      )
    }

  private val keyMetaFlow =
    combine(
      preferencesStore?.hasUserGeminiKey ?: fallbackHasKey,
      preferencesStore?.maskedKeyPreview ?: fallbackMaskedKey,
      preferencesStore?.aiSetupSkipped ?: fallbackAiSkipped,
      preferencesStore?.aiForecastMode ?: fallbackAiMode,
    ) { hasKey, masked, skipped, aiMode ->
      listOf(hasKey, masked, skipped, aiMode)
    }

  private val aiFlow =
    combine(forecastState, chatMessages, isAiAnswering, keyMetaFlow) {
        forecast,
        chat,
        answering,
        meta ->
      AiSnapshot(
        forecast = forecast,
        chat = chat,
        answering = answering,
        hasUserGeminiKey = meta[0] as Boolean,
        maskedGeminiKey = meta[1] as String?,
        aiSetupSkipped = meta[2] as Boolean,
        aiForecastMode = meta[3] as AiForecastMode,
      )
    }

  private val teamFlow =
    combine(
      combine(repository.workspaceProfile, resolvedMemberRole, roleLoaded) { prof, role, loaded ->
        Triple(prof, role, loaded)
      },
      repository.teamMembers,
      repository.sharedWorkspaces,
      ownerPreviewRole,
    ) { (prof, role, loaded), members, shared, preview ->
      TeamSnapshot(
        organizationName = prof.first,
        workspaceOwnerName = prof.second,
        resolvedMemberRole = role,
        hasRoleSnapshot = loaded,
        teamMembers = members,
        sharedWorkspaces = shared,
        ownerPreviewRole = preview,
      )
    }

  val uiState: StateFlow<InventoryUiState> =
    combine(coreFlow, opsFlow, filterFlow, aiFlow, teamFlow) { core, ops, flt, ai, team ->
        val actual =
          when {
            isDemoMode -> team.resolvedMemberRole ?: WorkspaceRole.OWNER
            activeWorkspaceId == uid -> WorkspaceRole.OWNER
            else -> team.resolvedMemberRole ?: WorkspaceRole.EMPLOYEE
          }
        val revoked =
          !isDemoMode && activeWorkspaceId != uid && team.hasRoleSnapshot && team.resolvedMemberRole == null
        val effective =
          when {
            isDemoMode -> actual
            actual == WorkspaceRole.OWNER -> team.ownerPreviewRole
            else -> actual
          }
        val now = System.currentTimeMillis()
        val normalizedQuery = flt.query.trim().lowercase()
        val filtered =
          core.items.filter { item ->
            val matchesQuery =
              normalizedQuery.isEmpty() ||
                item.name.lowercase().contains(normalizedQuery) ||
                item.sku.lowercase().contains(normalizedQuery) ||
                item.supplier.lowercase().contains(normalizedQuery) ||
                item.category.lowercase().contains(normalizedQuery) ||
                item.hsnCode.lowercase().contains(normalizedQuery) ||
                item.binLocation.lowercase().contains(normalizedQuery) ||
                item.warehouseBins.values.any { it.lowercase().contains(normalizedQuery) }

            val matchesCategory = flt.category == null || item.category == flt.category
            val matchesWarehouse =
              flt.warehouseFilter == null || (item.warehouseQuantities[flt.warehouseFilter] ?: 0) > 0

            val daysToExp = item.daysUntilExpiry(now)
            val matchesFilter =
              when (flt.filter) {
                StockFilter.ALL -> true
                StockFilter.LOW -> item.health != StockHealth.HEALTHY
                StockFilter.CRITICAL -> item.health == StockHealth.CRITICAL
                StockFilter.EXPIRING -> daysToExp != null && daysToExp <= 14
                StockFilter.AUTO_REORDER -> item.autoReorderEnabled
              }
            matchesQuery && matchesCategory && matchesWarehouse && matchesFilter
          }

        val sortedFiltered =
          when (flt.sortOption) {
            StockSort.DEFAULT -> filtered
            StockSort.COVER ->
              if (flt.sortAscending) filtered.sortedBy { it.daysOfCover }
              else filtered.sortedByDescending { it.daysOfCover }
            StockSort.STOCK ->
              if (flt.sortAscending) filtered.sortedBy { it.quantity }
              else filtered.sortedByDescending { it.quantity }
            StockSort.NAME ->
              if (flt.sortAscending) filtered.sortedBy { it.name.lowercase() }
              else filtered.sortedByDescending { it.name.lowercase() }
            StockSort.PRICE ->
              if (flt.sortAscending) filtered.sortedBy { it.sellingPrice }
              else filtered.sortedByDescending { it.sellingPrice }
            StockSort.SKU ->
              if (flt.sortAscending) filtered.sortedBy { it.sku }
              else filtered.sortedByDescending { it.sku }
          }

        InventoryUiState(
          isDemoMode = isDemoMode,
          userId = uid,
          userName = userName,
          userEmail = userEmail,
          activeWorkspaceId = activeWorkspaceId,
          workspaceOwnerName = team.workspaceOwnerName,
          organizationName = team.organizationName,
          actualRole = actual,
          ownerPreviewRole = if (isDemoMode) actual else team.ownerPreviewRole,
          effectiveRole = effective,
          isMembershipRevoked = revoked,
          teamMembers = team.teamMembers,
          sharedWorkspaces = team.sharedWorkspaces,
          items = core.items,
          filteredItems = sortedFiltered,
          categories = core.items.map { it.category }.distinct().sorted(),
          orders = core.orders,
          movements = core.movements,
          warehouses = core.warehouses,
          batches = ops.batches,
          vehicles = ops.vehicles,
          backupSuppliers = ops.backupSuppliers,
          searchQuery = flt.query,
          activeFilter = flt.filter,
          selectedCategory = flt.category,
          selectedWarehouseFilter = flt.warehouseFilter,
          sortOption = flt.sortOption,
          sortAscending = flt.sortAscending,
          totalUnits = core.items.sumOf { it.quantity },
          wellStockedCount = core.items.count { it.health == StockHealth.HEALTHY },
          lowOrCriticalCount = core.items.count { it.health != StockHealth.HEALTHY },
          expiringSoonCount = core.items.count { (it.daysUntilExpiry(now) ?: Int.MAX_VALUE) <= 10 },
          pendingOrderCount = core.orders.count { it.statusEnum == ReorderStatus.PENDING },
          openReorderCount =
            core.orders.count {
              it.statusEnum == ReorderStatus.PENDING ||
                it.statusEnum == ReorderStatus.APPROVED ||
                it.statusEnum == ReorderStatus.SENT
            },
          totalReserveUnits = core.items.sumOf { it.reserveQuantity },
          totalInventoryValue = core.items.sumOf { it.totalValue },
          totalRetailValue = core.items.sumOf { it.quantity * it.sellingPrice },
          forecastState = ai.forecast,
          chatMessages = ai.chat,
          isAiAnswering = ai.answering,
          hasUserGeminiKey = ai.hasUserGeminiKey,
          maskedGeminiKey = ai.maskedGeminiKey,
          aiSetupSkipped = ai.aiSetupSkipped,
          aiForecastMode = ai.aiForecastMode,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue =
          InventoryUiState(
            isDemoMode = isDemoMode,
            userId = uid,
            userName = userName,
            userEmail = userEmail,
            activeWorkspaceId = activeWorkspaceId,
          ),
      )

  fun setDemoRole(role: WorkspaceRole) {
    if (!isDemoMode) return
    val demoRepo = repository as? DemoInventoryRepository ?: return
    viewModelScope.launch {
      demoRepo.setDemoRole(role)
      ownerPreviewRole.value = role
      _snackbarMessage.value = "Demo Role switched to ${role.label} (${role.subtitle})"
    }
  }

  fun resetDemoData() {
    if (!isDemoMode) return
    val demoRepo = repository as? DemoInventoryRepository ?: return
    viewModelScope.launch {
      val outcome = demoRepo.resetDemoData()
      ownerPreviewRole.value = WorkspaceRole.OWNER
      searchQuery.value = ""
      activeFilter.value = StockFilter.ALL
      selectedCategory.value = null
      selectedWarehouseFilter.value = null
      forecastState.value = ForecastUiState.Idle
      chatMessages.value = emptyList()
      _snackbarMessage.value = outcome.message
    }
  }

  fun setOwnerPreviewRole(role: WorkspaceRole) {
    if (isDemoMode) {
      setDemoRole(role)
      return
    }
    if (uiState.value.actualRole != WorkspaceRole.OWNER) return
    ownerPreviewRole.value = role
    _snackbarMessage.value =
      if (role == WorkspaceRole.OWNER) "Switched back to Owner mode"
      else "Previewing ${role.label} mode UI"
  }

  fun updateOrganizationName(name: String) {
    if (uiState.value.actualRole != WorkspaceRole.OWNER) {
      _snackbarMessage.value = "Only the Owner can rename the organization."
      return
    }
    viewModelScope.launch {
      _snackbarMessage.value = repository.updateOrganizationName(name).message
    }
  }

  fun grantTeamMemberAccess(email: String, displayName: String, role: WorkspaceRole) {
    if (uiState.value.actualRole != WorkspaceRole.OWNER) {
      _snackbarMessage.value = "Only the Owner can manage team access."
      return
    }
    viewModelScope.launch {
      val orgName = uiState.value.workspaceDisplayTitle
      _snackbarMessage.value =
        repository.grantMemberAccess(email, displayName, role, orgName).message
    }
  }

  fun revokeTeamMemberAccess(emailLower: String) {
    if (uiState.value.actualRole != WorkspaceRole.OWNER) {
      _snackbarMessage.value = "Only the Owner can revoke access."
      return
    }
    viewModelScope.launch {
      _snackbarMessage.value = repository.revokeMemberAccess(emailLower).message
    }
  }

  fun removeTeamMemberAccess(emailLower: String) {
    if (uiState.value.actualRole != WorkspaceRole.OWNER) {
      _snackbarMessage.value = "Only the Owner can remove teammates."
      return
    }
    viewModelScope.launch {
      _snackbarMessage.value = repository.removeMemberAccess(emailLower).message
    }
  }

  private fun requireManagerRole(actionName: String): Boolean {
    if (!uiState.value.effectiveRole.canManageCatalog) {
      _snackbarMessage.value = "$actionName requires Manager or Owner role."
      return false
    }
    return true
  }

  private fun requireOwnerRole(actionName: String): Boolean {
    if (!uiState.value.effectiveRole.canManageTeam) {
      _snackbarMessage.value = "$actionName requires Owner role."
      return false
    }
    return true
  }

  private fun actorFirstName(): String = userName.substringBefore(" ").ifBlank { "Owner" }

  fun updateSearchQuery(query: String) {
    searchQuery.value = query
  }

  fun selectFilter(filter: StockFilter) {
    activeFilter.value = filter
  }

  fun selectCategory(category: String?) {
    selectedCategory.value = category
  }

  fun selectWarehouseFilter(warehouseName: String?) {
    selectedWarehouseFilter.value = warehouseName
  }

  fun selectSort(option: StockSort) {
    val current = sortState.value
    sortState.value =
      if (current.first == option && option != StockSort.DEFAULT) {
        option to !current.second
      } else {
        option to (option != StockSort.PRICE)
      }
  }

  fun clearSnackbar() {
    _snackbarMessage.value = null
  }

  fun showMessage(message: String) {
    _snackbarMessage.value = message
  }

  fun resetKeyVerificationState() {
    _keyVerificationState.value = ApiKeyVerificationState.Idle
  }

  fun verifyAndSaveUserGeminiKey(rawKey: String) {
    val clean = rawKey.trim()
    if (clean.length < 10) {
      _keyVerificationState.value =
        ApiKeyVerificationState.Failed("Paste a complete Gemini API key (usually starts with AIza).")
      return
    }
    if (_keyVerificationState.value is ApiKeyVerificationState.Checking) return
    viewModelScope.launch {
      _keyVerificationState.value = ApiKeyVerificationState.Checking
      val result = aiForecastRepository.verifyUserApiKey(clean)
      result
        .onSuccess { okMessage ->
          val store = preferencesStore
          if (store == null || store.saveUserGeminiKey(clean)) {
            if (forecastState.value is ForecastUiState.NeedsApiKey) {
              forecastState.value = ForecastUiState.Idle
            }
            _keyVerificationState.value = ApiKeyVerificationState.Verified(okMessage)
            _snackbarMessage.value = "Gemini API key verified & saved locally."
          } else {
            _keyVerificationState.value =
              ApiKeyVerificationState.Failed("Key verified, but could not save to device keystore.")
          }
        }
        .onFailure { err ->
          _keyVerificationState.value =
            ApiKeyVerificationState.Failed(err.localizedMessage ?: "Key verification failed.")
        }
    }
  }

  fun saveUserGeminiKey(rawKey: String) {
    val store = preferencesStore ?: return
    if (store.saveUserGeminiKey(rawKey)) {
      if (forecastState.value is ForecastUiState.NeedsApiKey) {
        forecastState.value = ForecastUiState.Idle
      }
      _keyVerificationState.value = ApiKeyVerificationState.Verified("Saved locally on this device.")
      _snackbarMessage.value = "Gemini API key saved locally on this device."
    } else {
      _keyVerificationState.value =
        ApiKeyVerificationState.Failed("Could not save Gemini API key. Check key format.")
      _snackbarMessage.value = "Could not save Gemini API key. Check key format."
    }
  }

  fun clearUserGeminiKey() {
    preferencesStore?.clearUserGeminiKey()
    _keyVerificationState.value = ApiKeyVerificationState.Idle
    _snackbarMessage.value = "Removed Gemini API key from this device."
  }

  fun skipAiSetup() {
    preferencesStore?.markAiSkipped(true)
    _snackbarMessage.value = "AI skipped — all inventory, GST & warehouse tools remain active."
  }

  fun setAiForecastMode(mode: AiForecastMode) {
    fallbackAiMode.value = mode
    preferencesStore?.setAiForecastMode(mode)
    if (mode == AiForecastMode.BUILTIN_MATH) {
      if (forecastState.value is ForecastUiState.NeedsApiKey || forecastState.value is ForecastUiState.Idle) {
        runOfflineAnalytics()
      }
      _snackbarMessage.value = "Switched to Built-in Math (0 tokens)"
    } else if (mode == AiForecastMode.GEMINI_BYOK) {
      _snackbarMessage.value = "Switched to Own Gemini Key mode"
    } else {
      _snackbarMessage.value = "AI mode set to Both (Built-in Math + Gemini)"
    }
  }

  fun askAi(question: String) {
    if (isAiAnswering.value) return
    val validated = AiSafetyGuard.validatePrompt(question)
    if (validated.isFailure) {
      _snackbarMessage.value =
        validated.exceptionOrNull()?.localizedMessage ?: "Enter a valid warehouse question."
      return
    }
    val clean = validated.getOrThrow()
    viewModelScope.launch {
      val baseHistory = chatMessages.value + AiChatMessage("You", clean)
      chatMessages.value = baseHistory + AiChatMessage("Gemini AI", "Thinking...")
      isAiAnswering.value = true
      try {
        val currentItems = repository.items.first()
        val currentOrders = repository.orders.first()
        val currentMovs = repository.movements.first()
        val currentWh = repository.warehouses.first()
        val currentVehicles = repository.vehicles.first()
        aiForecastRepository
          .answerQuestionStream(
            question = clean,
            items = currentItems,
            orders = currentOrders,
            movements = currentMovs,
            warehouses = currentWh,
            vehicles = currentVehicles,
          )
          .collect { partial ->
            chatMessages.value = baseHistory + AiChatMessage("Gemini AI", partial)
          }
      } catch (e: CancellationException) {
        throw e
      } catch (_: MissingUserGeminiKeyException) {
        chatMessages.value =
          baseHistory +
            AiChatMessage(
              "Gemini AI",
              "No Gemini API key saved on this device. Tap 'Add Key' above to use your own Google AI Studio tokens, or skip AI and use on-device analytics.",
            )
      } catch (e: Exception) {
        chatMessages.value =
          baseHistory +
            AiChatMessage("Gemini AI", "Error: ${e.localizedMessage ?: "Unable to reach Gemini AI."}")
      } finally {
        isAiAnswering.value = false
      }
    }
  }

  fun reportAiMessage(messageIndex: Int) {
    val current = chatMessages.value
    if (messageIndex !in current.indices) return
    chatMessages.value = current.filterIndexed { index, _ -> index != messageIndex }
    _snackbarMessage.value = "AI response flagged and removed from chat."
  }

  suspend fun deleteAllCloudData(): Result<Unit> =
    if (isDemoMode) Result.success(Unit)
    else repository.deleteAllUserCloudData(personalUid = uid, personalEmail = userEmail)

  fun adjustStock(item: InventoryItem, delta: Int, reason: String) {
    if (delta == 0) return
    viewModelScope.launch {
      val outcome = repository.adjustStock(item.docId, delta, reason, actorFirstName())
      if (outcome.autoOrder != null) {
        _snackbarMessage.value =
          "Auto-reorder queued: ${outcome.autoOrder.orderQuantity}x ${item.sku} (${outcome.autoOrder.supplier})"
      } else if (!outcome.success) {
        _snackbarMessage.value = outcome.message
      }
    }
  }

  fun recordTransaction(
    item: InventoryItem,
    type: MovementType,
    amountOrCount: Int,
    reason: String,
    warehouseName: String = "",
  ) {
    viewModelScope.launch {
      val outcome =
        repository.recordTransaction(
          itemDocId = item.docId,
          type = type,
          amountOrCount = amountOrCount,
          reason = reason,
          actor = actorFirstName(),
          warehouseName = warehouseName,
        )
      _snackbarMessage.value =
        outcome.autoOrder?.let { "${outcome.message} Auto-PO queued." } ?: outcome.message
    }
  }

  fun recordTransactionBySku(skuInput: String, type: MovementType, amount: Int, reason: String) {
    val clean = skuInput.trim()
    val match =
      uiState.value.items.firstOrNull { it.sku.equals(clean, ignoreCase = true) }
        ?: uiState.value.items.firstOrNull { it.name.contains(clean, ignoreCase = true) }
    if (match == null) {
      _snackbarMessage.value = "No SKU matching '$clean' found."
      return
    }
    recordTransaction(match, type, amount, reason.ifBlank { "Barcode / SKU scan (${match.sku})" })
  }

  fun releaseReserve(item: InventoryItem) {
    if (!requireManagerRole("Releasing reserve stock")) return
    viewModelScope.launch {
      _snackbarMessage.value = repository.releaseReserve(item.docId, actorFirstName()).message
    }
  }

  fun holdReserve(item: InventoryItem, amount: Int = 10) {
    if (!requireManagerRole("Holding reserve stock")) return
    viewModelScope.launch {
      val outcome = repository.holdReserve(item.docId, amount, actorFirstName())
      _snackbarMessage.value =
        outcome.autoOrder?.let { "${outcome.message} Auto-PO queued." } ?: outcome.message
    }
  }

  fun saveItem(item: InventoryItem, selectedWarehouse: String) {
    if (!requireManagerRole("Adding or editing SKUs")) return
    viewModelScope.launch {
      repository
        .saveItem(item, selectedWarehouse, actorFirstName())
        .onSuccess { (_, autoOrder) ->
          _snackbarMessage.value =
            if (autoOrder != null) {
              "Saved ${item.sku} & queued auto-reorder (${autoOrder.orderQuantity} units)"
            } else {
              "Saved ${item.name}"
            }
        }
        .onFailure { err ->
          _snackbarMessage.value = err.localizedMessage ?: "Failed to save product."
        }
    }
  }

  fun deleteItem(item: InventoryItem) {
    if (!requireOwnerRole("Deleting SKUs")) return
    viewModelScope.launch {
      repository
        .deleteItem(item.docId)
        .onSuccess { _snackbarMessage.value = "Removed ${item.sku}" }
        .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Failed to remove item." }
    }
  }

  fun addWarehouse(name: String, code: String = "", binsCsv: String = "") {
    if (!requireManagerRole("Adding warehouses")) return
    viewModelScope.launch {
      _snackbarMessage.value = repository.addWarehouse(name, code, binsCsv).message
    }
  }

  fun updateWarehouseBins(warehouseDocId: String, binsCsv: String) {
    if (!requireManagerRole("Updating bin zones")) return
    viewModelScope.launch {
      _snackbarMessage.value = repository.updateWarehouseBins(warehouseDocId, binsCsv).message
    }
  }

  fun transferWarehouseStock(
    itemDocId: String,
    fromWarehouse: String,
    toWarehouse: String,
    toBin: String,
    quantity: Int,
  ) {
    if (!requireManagerRole("Inter-warehouse transfers")) return
    viewModelScope.launch {
      _snackbarMessage.value =
        repository
          .transferWarehouseStock(
            itemDocId = itemDocId,
            fromWarehouse = fromWarehouse,
            toWarehouse = toWarehouse,
            toBin = toBin,
            quantity = quantity,
            actor = actorFirstName(),
          )
          .message
    }
  }

  fun addBatch(itemDocId: String, code: String, quantity: Int, expiryDateMillis: Long?) {
    if (!requireManagerRole("Adding batches")) return
    viewModelScope.launch {
      _snackbarMessage.value =
        repository.addBatch(itemDocId, code, quantity, expiryDateMillis, actorFirstName()).message
    }
  }

  fun addVehicle(
    plate: String,
    vehicleType: String,
    supplier: String,
    dayOffset: Int,
    hour: Int,
    minute: Int,
    dock: String,
    cargoSummary: String,
    cargoPairs: String,
  ) {
    if (!requireManagerRole("Scheduling delivery vehicles")) return
    viewModelScope.launch {
      _snackbarMessage.value =
        repository
          .addVehicle(plate, vehicleType, supplier, dayOffset, hour, minute, dock, cargoSummary, cargoPairs)
          .message
    }
  }

  fun addBackupSupplier(
    mainSupplier: String,
    backupName: String,
    leadTimeDays: Int,
    priceDeltaLabel: String,
  ) {
    if (!requireManagerRole("Adding backup suppliers")) return
    viewModelScope.launch {
      _snackbarMessage.value =
        repository.addBackupSupplier(mainSupplier, backupName, leadTimeDays, priceDeltaLabel).message
    }
  }

  fun switchSupplierToBackup(mainSupplier: String) {
    if (!requireManagerRole("Switching suppliers")) return
    viewModelScope.launch {
      _snackbarMessage.value = repository.switchSupplierToBackup(mainSupplier).message
    }
  }

  fun runDemandAnalysis() {
    viewModelScope.launch {
      forecastState.value = ForecastUiState.Loading
      try {
        val currentItems = repository.items.first()
        val recentMovements = repository.movements.first()
        val fleet = repository.vehicles.first()
        val summary = aiForecastRepository.analyzeDemand(currentItems, recentMovements, fleet)
        forecastState.value = ForecastUiState.Ready(summary)
      } catch (e: CancellationException) {
        throw e
      } catch (_: MissingUserGeminiKeyException) {
        forecastState.value = ForecastUiState.NeedsApiKey
      } catch (e: Exception) {
        forecastState.value =
          ForecastUiState.Error(e.localizedMessage ?: "Live Gemini AI forecast failed.")
      }
    }
  }

  fun runOfflineAnalytics() {
    viewModelScope.launch {
      val currentItems = repository.items.first()
      val recentMovements = repository.movements.first()
      val fleet = repository.vehicles.first()
      val summary =
        InventoryAnalyticsCalculator.computeOfflineSummary(currentItems, recentMovements, fleet)
      forecastState.value = ForecastUiState.Ready(summary)
    }
  }

  fun applyForecastAndReorder(forecast: DemandForecast) {
    if (!requireManagerRole("Applying reorder tuning")) return
    viewModelScope.launch {
      val order =
        repository.applyForecastTuning(
          itemDocId = forecast.itemId,
          recommendedReorderPoint = forecast.recommendedReorderPoint,
          recommendedOrderQty = forecast.recommendedOrderQty,
          rationale = forecast.rationale,
        )
      _snackbarMessage.value =
        if (order != null) {
          "Applied Gemini tuning & queued ${order.orderQuantity}x ${forecast.sku}"
        } else {
          "Updated ${forecast.sku} reorder point to ${forecast.recommendedReorderPoint}"
        }
    }
  }

  fun runAutoReorderSweep() {
    if (!requireManagerRole("Running auto-order sweep")) return
    viewModelScope.launch {
      val created = repository.runAutoReorderSweep()
      _snackbarMessage.value =
        if (created.isEmpty()) {
          "All low-stock auto-reorder items already have open orders"
        } else {
          "Queued ${created.size} automated purchase order(s)"
        }
    }
  }

  fun createManualReorder(item: InventoryItem, quantity: Int) {
    viewModelScope.launch {
      val order =
        repository.createManualOrder(
          item = item,
          quantity = quantity,
          rationale = "Manual reorder requested by ${actorFirstName()} (${uiState.value.effectiveRole.label}).",
        )
      _snackbarMessage.value = "Requested PO for ${order.orderQuantity}x ${item.sku}"
    }
  }

  fun createLeadTimeSuggestedPo(item: InventoryItem) {
    if (!requireManagerRole("Drafting suggested POs")) return
    viewModelScope.launch {
      _snackbarMessage.value = repository.createLeadTimeSuggestedPo(item.docId).message
    }
  }

  fun applyClearanceDiscount(itemDocId: String, discountPercent: Int = 20) {
    if (!requireManagerRole("Applying clearance pricing")) return
    viewModelScope.launch {
      _snackbarMessage.value = repository.applyClearanceDiscount(itemDocId, discountPercent).message
    }
  }

  fun compute14DayFlow(): List<com.example.data.ai.FlowGapProjection> =
    InventoryAnalyticsCalculator.compute14DayFlow(uiState.value.items, uiState.value.vehicles)

  fun approveOrder(orderDocId: String) {
    if (!requireManagerRole("Approving POs")) return
    viewModelScope.launch {
      repository.approveOrder(orderDocId)
      _snackbarMessage.value = "Purchase order approved"
    }
  }

  fun approveAllPending() {
    if (!requireManagerRole("Approving POs")) return
    viewModelScope.launch {
      repository.approveAllPending()
      _snackbarMessage.value = "All pending purchase orders approved"
    }
  }

  fun markOrderSent(orderDocId: String) {
    if (!requireManagerRole("Marking POs sent")) return
    viewModelScope.launch {
      repository.markOrderSent(orderDocId)
      _snackbarMessage.value = "Purchase order marked as sent"
    }
  }

  fun receiveOrder(orderDocId: String) {
    if (!requireManagerRole("Receiving POs")) return
    viewModelScope.launch {
      repository.receiveOrder(orderDocId, actorFirstName())
      _snackbarMessage.value = "Stock received and inventory updated"
    }
  }

  fun cancelOrder(orderDocId: String) {
    if (!requireManagerRole("Cancelling POs")) return
    viewModelScope.launch {
      repository.cancelOrder(orderDocId)
      _snackbarMessage.value = "Purchase order cancelled"
    }
  }

  suspend fun buildInventoryCsv(): String = repository.exportInventoryCsv()
  suspend fun buildMovementsCsv(): String = repository.exportMovementsCsv()
  suspend fun buildBackupJson(): String = repository.exportBackupJson()
  suspend fun buildExecutiveSummaryReport(): String = repository.buildExecutiveSummaryReport()

  fun restoreBackupJson(json: String) {
    if (!requireOwnerRole("Restoring JSON backup")) return
    viewModelScope.launch {
      val outcome = repository.restoreBackupJson(json)
      _snackbarMessage.value = outcome.message
    }
  }

  class Factory(
    private val uid: String,
    private val userName: String,
    private val userEmail: String,
    private val repository: WorkspaceRepository,
    private val aiForecastRepository: AiForecastRepository,
    private val preferencesStore: AppPreferencesStore? = null,
    private val activeWorkspaceId: String = uid,
    private val isDemoMode: Boolean = false,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return InventoryViewModel(
        uid = uid,
        userName = userName,
        userEmail = userEmail,
        repository = repository,
        aiForecastRepository = aiForecastRepository,
        preferencesStore = preferencesStore,
        activeWorkspaceId = activeWorkspaceId,
        isDemoMode = isDemoMode,
      ) as T
    }
  }
}
