package com.example

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.AuthUiState
import com.example.auth.AuthViewModel
import com.example.data.ai.GeminiAiForecastRepository
import com.example.data.demo.DemoAiForecastRepository
import com.example.data.demo.DemoInventoryRepository
import com.example.data.demo.DemoSampleDataProvider
import com.example.data.demo.SharedPrefsDemoPersistence
import com.example.data.local.AppPreferencesStore
import com.example.data.local.InventoryItem
import com.example.data.local.MovementType
import com.example.data.local.ReorderOrder
import com.example.data.local.TermsLegalCopy
import com.example.data.repository.InventoryRepository
import com.example.firebase.configureAppCheck
import com.example.ui.InventoryViewModel
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.GlassClayBackdrop
import com.example.ui.components.StockPulseSplashScreen
import com.example.ui.screens.AddEditItemDialog
import com.example.ui.screens.AddWarehouseDialog
import com.example.ui.screens.AdjustStockDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DeleteAccountConfirmDialog
import com.example.ui.screens.DemoResetConfirmDialog
import com.example.ui.screens.ForecastScreen
import com.example.ui.screens.GeminiKeySetupDialog
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.OperationsHubScreen
import com.example.ui.screens.OrdersOpsSection
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.SendPoEmailDialog
import com.example.ui.screens.SimulatedPoEmailPreviewDialog
import com.example.ui.screens.StockMovementLogDialog
import com.example.ui.screens.TeamAccessDialog
import com.example.ui.screens.TermsConsentScreen
import com.example.ui.screens.TermsViewerDialog
import com.example.ui.screens.UserProfileDialog
import com.example.ui.screens.WarehousesHubScreen
import com.example.ui.theme.StockPulseTheme
import com.example.util.IndiaFormat
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class AppTab {
  HOME,
  HUBS,
  STOCK,
  AI,
  ORDERS,
}

private enum class ScannerTarget {
  MAIN_CATALOG,
  ADD_EDIT_SKU,
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    FirebaseApp.initializeApp(this)
    configureAppCheck(this, intent)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    setContent {
      StockPulseRoot()
    }
  }
}

@Composable
fun StockPulseRoot(
  authViewModel: AuthViewModel = viewModel(),
) {
  val context = LocalContext.current
  val appContext = context.applicationContext
  val preferencesStore = remember(appContext) { AppPreferencesStore(appContext) }
  val termsAccepted by preferencesStore.termsAccepted.collectAsStateWithLifecycle()
  val darkThemeEnabled by preferencesStore.darkThemeEnabled.collectAsStateWithLifecycle()
  val demoModeActive by preferencesStore.isDemoModeActive.collectAsStateWithLifecycle()
  val authState by authViewModel.authState.collectAsStateWithLifecycle()
  val isSigningIn by authViewModel.isSigningIn.collectAsStateWithLifecycle()
  var splashMinElapsed by remember { mutableStateOf(false) }
  var showAuthTermsDialog by remember { mutableStateOf(false) }

  LaunchedEffect(authState) {
    if (authState is AuthUiState.SignedIn && demoModeActive) {
      preferencesStore.setDemoModeActive(false)
    }
  }

  LaunchedEffect(darkThemeEnabled) {
    (context as? ComponentActivity)?.enableEdgeToEdge(
      statusBarStyle =
        if (darkThemeEnabled) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
      navigationBarStyle =
        if (darkThemeEnabled) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
    )
  }

  LaunchedEffect(Unit) {
    delay(1250)
    splashMinElapsed = true
  }

  LaunchedEffect(termsAccepted) {
    if (termsAccepted) {
      authViewModel.attemptAutoSignInIfNeeded(context)
    }
  }

  val showSplash = !splashMinElapsed || (termsAccepted && authState is AuthUiState.Loading)

  StockPulseTheme(
    darkTheme = darkThemeEnabled,
    onToggleDarkTheme = { preferencesStore.setDarkThemeEnabled(!darkThemeEnabled) },
  ) {

  Box(modifier = Modifier.fillMaxSize()) {
  GlassClayBackdrop(isDarkTheme = darkThemeEnabled)

  Crossfade(
    targetState =
      when {
        showSplash -> "SPLASH"
        !termsAccepted -> "TERMS"
        authState is AuthUiState.SignedIn -> "APP"
        authState is AuthUiState.SignedOut && demoModeActive -> "DEMO"
        authState is AuthUiState.SignedOut -> "AUTH"
        else -> "SPLASH"
      },
    animationSpec = tween(420),
    label = "root_splash_transition",
  ) { screenKey ->
    when (screenKey) {
      "SPLASH" -> {
        StockPulseSplashScreen(
          statusLabel =
            if (termsAccepted && authState is AuthUiState.Loading) "Signing in..."
            else "Loading inventory...",
        )
      }
      "TERMS" -> {
        TermsConsentScreen(
          onAccept = { preferencesStore.acceptTerms() },
          onDecline = { (context as? ComponentActivity)?.finish() },
        )
      }
      "AUTH" -> {
        val signedOut = authState as? AuthUiState.SignedOut
        AuthScreen(
          isLoading = isSigningIn,
          errorMessage = signedOut?.errorMessage,
          onDemoModeClick = { preferencesStore.setDemoModeActive(true) },
          onSignInClick = { authViewModel.signInWithGoogle(context) },
          onOpenTerms = { showAuthTermsDialog = true },
        )
      }
      "DEMO" -> {
        key("demo_session") {
          val demoPersistence = remember(appContext) { SharedPrefsDemoPersistence(appContext) }
          val demoRepository = remember(demoPersistence) { DemoInventoryRepository(demoPersistence) }
          val demoAiRepo = remember { DemoAiForecastRepository() }
          val demoViewModel: InventoryViewModel =
            viewModel(
              key = "demo_local_vm",
              factory =
                InventoryViewModel.Factory(
                  uid = DemoSampleDataProvider.DEMO_USER_ID,
                  userName = DemoSampleDataProvider.DEMO_USER_NAME,
                  userEmail = DemoSampleDataProvider.DEMO_USER_EMAIL,
                  repository = demoRepository,
                  aiForecastRepository = demoAiRepo,
                  preferencesStore = preferencesStore,
                  activeWorkspaceId = DemoSampleDataProvider.DEMO_USER_ID,
                  isDemoMode = true,
                ),
            )
          StockPulseApp(
            viewModel = demoViewModel,
            isDarkTheme = darkThemeEnabled,
            onToggleTheme = { preferencesStore.setDarkThemeEnabled(!darkThemeEnabled) },
            onSignOut = { preferencesStore.setDemoModeActive(false) },
            onSwitchToGoogleSignIn = { authViewModel.signInWithGoogle(context) },
          )
        }
      }
      "APP" -> {
        val signedIn = authState as? AuthUiState.SignedIn
        if (signedIn != null) {
          key(signedIn.uid) {
            var activeWorkspaceId by rememberSaveable(signedIn.uid) {
              mutableStateOf(preferencesStore.getSelectedWorkspaceId(signedIn.uid))
            }
            val effectiveWorkspaceId = activeWorkspaceId.ifBlank { signedIn.uid }

            key(signedIn.uid, effectiveWorkspaceId) {
              val firestore = remember(appContext) {
                FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
              }
              val actor = signedIn.displayName.substringBefore(" ").ifBlank { "Owner" }
              val repository = remember(
                firestore,
                signedIn.uid,
                effectiveWorkspaceId,
                actor,
                signedIn.email,
                signedIn.displayName,
              ) {
                InventoryRepository(
                  firestore = firestore,
                  uid = effectiveWorkspaceId,
                  defaultActor = actor,
                  currentUserUid = signedIn.uid,
                  currentUserEmail = signedIn.email,
                  currentUserName = signedIn.displayName,
                )
              }
              val aiRepo = remember(preferencesStore) {
                GeminiAiForecastRepository(apiKeyProvider = preferencesStore)
              }
              val invViewModel: InventoryViewModel =
                viewModel(
                  key = "${signedIn.uid}::$effectiveWorkspaceId",
                  factory =
                    InventoryViewModel.Factory(
                      uid = signedIn.uid,
                      userName = signedIn.displayName,
                      userEmail = signedIn.email,
                      repository = repository,
                      aiForecastRepository = aiRepo,
                      preferencesStore = preferencesStore,
                      activeWorkspaceId = effectiveWorkspaceId,
                    ),
                )
              StockPulseApp(
                viewModel = invViewModel,
                isDarkTheme = darkThemeEnabled,
                onToggleTheme = { preferencesStore.setDarkThemeEnabled(!darkThemeEnabled) },
                onSelectWorkspace = { nextWorkspaceId ->
                  val resolved = nextWorkspaceId.ifBlank { signedIn.uid }
                  preferencesStore.setSelectedWorkspaceId(signedIn.uid, resolved)
                  activeWorkspaceId = resolved
                },
                onSignOut = { authViewModel.signOut(context) },
                onDeleteAccount = { onDone ->
                  authViewModel.deleteAccountAndData(
                    context = context,
                    deleteCloudData = { invViewModel.deleteAllCloudData() },
                    clearLocalSecrets = { preferencesStore.clearUserGeminiKey() },
                    onResult = { ok, msg ->
                      if (ok) {
                        preferencesStore.setSelectedWorkspaceId(signedIn.uid, signedIn.uid)
                      }
                      Toast.makeText(appContext, msg, Toast.LENGTH_LONG).show()
                      onDone(ok, msg)
                    },
                  )
                },
              )
            }
          }
        }
      }
    }
  }

  if (showAuthTermsDialog) {
    TermsViewerDialog(onDismiss = { showAuthTermsDialog = false })
  }
  }
  }
}

@Composable
fun StockPulseApp(
  viewModel: InventoryViewModel,
  isDarkTheme: Boolean = true,
  onToggleTheme: () -> Unit = {},
  onSelectWorkspace: (String) -> Unit = {},
  onSignOut: () -> Unit,
  onSwitchToGoogleSignIn: () -> Unit = {},
  onDeleteAccount: ((Boolean, String) -> Unit) -> Unit = { cb -> cb(false, "Unavailable") },
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val keyVerificationState by viewModel.keyVerificationState.collectAsStateWithLifecycle()
  val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
  var selectedOpsSection by rememberSaveable { mutableStateOf(OrdersOpsSection.PURCHASE_ORDERS) }
  var showAddEditDialog by remember { mutableStateOf(false) }
  var editingItem by remember { mutableStateOf<InventoryItem?>(null) }
  var prefilledSkuForAdd by remember { mutableStateOf("") }
  var adjustingItem by remember { mutableStateOf<InventoryItem?>(null) }
  var showMovementLog by remember { mutableStateOf(false) }
  var showUserProfile by remember { mutableStateOf(false) }
  var showTeamAccess by remember { mutableStateOf(false) }
  var showDeleteAccountConfirm by remember { mutableStateOf(false) }
  var showDemoResetConfirm by remember { mutableStateOf(false) }
  var isDeletingAccount by remember { mutableStateOf(false) }
  var showAddWarehouse by remember { mutableStateOf(false) }
  var showGeminiKeySetup by remember { mutableStateOf(false) }
  var showTermsViewer by remember { mutableStateOf(false) }
  var activeScanner by remember { mutableStateOf<ScannerTarget?>(null) }
  var emailOrder by remember { mutableStateOf<ReorderOrder?>(null) }
  var simulatedEmailPreview by remember { mutableStateOf<Triple<String, String, String>?>(null) }

  // Zero-permission SAF document launchers for CSV/JSON export & backup restore
  val exportInventoryCsvLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
      if (uri != null) {
        scope.launch {
          val csv = viewModel.buildInventoryCsv()
          runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray()) }
          }.onSuccess {
            viewModel.showMessage("Exported inventory CSV")
          }.onFailure {
            viewModel.showMessage("Could not save CSV: ${it.localizedMessage}")
          }
        }
      }
    }

  val exportMovementsCsvLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
      if (uri != null) {
        scope.launch {
          val csv = viewModel.buildMovementsCsv()
          runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray()) }
          }.onSuccess {
            viewModel.showMessage("Exported stock movements CSV")
          }.onFailure {
            viewModel.showMessage("Could not save CSV: ${it.localizedMessage}")
          }
        }
      }
    }

  val exportBackupJsonLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      if (uri != null) {
        scope.launch {
          val json = viewModel.buildBackupJson()
          runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
          }.onSuccess {
            viewModel.showMessage("Saved StockChest JSON backup")
          }.onFailure {
            viewModel.showMessage("Backup failed: ${it.localizedMessage}")
          }
        }
      }
    }

  val importBackupJsonLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        scope.launch {
          val json =
            runCatching {
              context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
          if (json.isNullOrBlank()) {
            viewModel.showMessage("Could not read selected backup file.")
          } else {
            viewModel.restoreBackupJson(json)
          }
        }
      }
    }

  LaunchedEffect(snackbarMessage) {
    val msg = snackbarMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.clearSnackbar()
  }

  LaunchedEffect(uiState.isMembershipRevoked) {
    if (uiState.isMembershipRevoked && !uiState.isOwnWorkspace) {
      Toast.makeText(
        context,
        "Access to ${uiState.workspaceDisplayTitle} was revoked or removed. Switched back to your workspace.",
        Toast.LENGTH_LONG,
      ).show()
      onSelectWorkspace(uiState.userId)
    }
  }

  if (currentTab != AppTab.HOME) {
    BackHandler { currentTab = AppTab.HOME }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    val navGlassColor =
      if (isDarkTheme) Color(0xCC121B36) else Color(0xDBFFFFFF)
    val railGlassColor =
      if (isDarkTheme) Color(0xBF121B36) else Color(0xCCFFFFFF)
    val fabShadowColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)

    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      floatingActionButton = {
        if (currentTab == AppTab.STOCK && uiState.effectiveRole.canManageCatalog) {
          FloatingActionButton(
            onClick = {
              editingItem = null
              prefilledSkuForAdd = ""
              showAddEditDialog = true
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier =
              Modifier
                .shadow(
                  elevation = 10.dp,
                  shape = RoundedCornerShape(20.dp),
                  ambientColor = fabShadowColor,
                  spotColor = fabShadowColor,
                )
                .testTag("add_item_fab"),
          ) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = stringResource(R.string.action_add_item),
            )
          }
        }
      },
      bottomBar = {
        if (!useRail) {
          NavigationBar(containerColor = navGlassColor, tonalElevation = 0.dp) {
            AppTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { currentTab = tab },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                icon = {
                  TabIcon(
                    tab = tab,
                    selected = selected,
                    alertCount = uiState.lowOrCriticalCount,
                    openOrderCount = uiState.openReorderCount,
                  )
                },
                label = { Text(tabLabel(tab), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("nav_${tab.name}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (uiState.isDemoMode) {
          DemoModeBanner(
            activeRole = uiState.effectiveRole,
            onSelectRole = viewModel::setDemoRole,
            onResetDemo = { showDemoResetConfirm = true },
            onSignInGoogle = onSwitchToGoogleSignIn,
            onExitDemo = onSignOut,
          )
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
          if (useRail) {
            NavigationRail(containerColor = railGlassColor) {
              AppTab.entries.forEach { tab ->
                val selected = currentTab == tab
                NavigationRailItem(
                  selected = selected,
                  onClick = { currentTab = tab },
                  icon = {
                    TabIcon(
                      tab = tab,
                      selected = selected,
                      alertCount = uiState.lowOrCriticalCount,
                      openOrderCount = uiState.openReorderCount,
                    )
                  },
                  label = { Text(tabLabel(tab), maxLines = 1) },
                  modifier = Modifier.testTag("rail_${tab.name}"),
                )
              }
            }
          }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          AnimatedContent(
            targetState = currentTab,
            transitionSpec = {
              val forward = targetState.ordinal >= initialState.ordinal
              val slideOffset: (Int) -> Int = { full -> if (forward) full / 12 else -full / 12 }
              (slideInHorizontally(tween(240, easing = FastOutSlowInEasing), slideOffset) + fadeIn(tween(220))) togetherWith
                (slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { -slideOffset(it) } + fadeOut(tween(150)))
            },
            label = "main_tab_transition",
          ) { tab ->
            when (tab) {
              AppTab.HOME ->
                OverviewScreen(
                  uiState = uiState,
                  onSelectItem = { adjustingItem = it },
                  onReleaseReserve = viewModel::releaseReserve,
                  onRunAutoSweep = viewModel::runAutoReorderSweep,
                  onOpenScanner = { activeScanner = ScannerTarget.MAIN_CATALOG },
                  onOpenHubs = { currentTab = AppTab.HUBS },
                  onOpenCategoryInStock = { cat ->
                    viewModel.selectCategory(cat)
                    currentTab = AppTab.STOCK
                  },
                  onOpenOpsSection = { section ->
                    selectedOpsSection = section
                    currentTab = AppTab.ORDERS
                  },
                  onOpenProfile = { showUserProfile = true },
                  onSignOut = onSignOut,
                  onOpenTeamAccess = { showTeamAccess = true },
                )
              AppTab.HUBS ->
                WarehousesHubScreen(
                  uiState = uiState,
                  onOpenProfile = { showUserProfile = true },
                  onSignOut = onSignOut,
                  onOpenStockForWarehouse = { warehouseName ->
                    viewModel.selectWarehouseFilter(warehouseName)
                    currentTab = AppTab.STOCK
                  },
                  onAddWarehouse = viewModel::addWarehouse,
                  onUpdateWarehouseBins = viewModel::updateWarehouseBins,
                  onTransferStock = viewModel::transferWarehouseStock,
                  onAddBatch = viewModel::addBatch,
                  onDraftSuggestedPo = viewModel::createLeadTimeSuggestedPo,
                  onApplyClearance = { viewModel.applyClearanceDiscount(it) },
                  onOpenTeamAccess = { showTeamAccess = true },
                )
              AppTab.STOCK ->
                InventoryScreen(
                  uiState = uiState,
                  onSearchChange = viewModel::updateSearchQuery,
                  onSelectFilter = viewModel::selectFilter,
                  onSelectCategory = viewModel::selectCategory,
                  onSelectWarehouseFilter = viewModel::selectWarehouseFilter,
                  onOpenAddWarehouse = { showAddWarehouse = true },
                  onSelectSort = viewModel::selectSort,
                  onOpenCameraScanner = { activeScanner = ScannerTarget.MAIN_CATALOG },
                  onQuickScanTransaction = viewModel::recordTransactionBySku,
                  onQuickAdjust = viewModel::adjustStock,
                  onSelectItem = { adjustingItem = it },
                  onOpenMovementLog = { showMovementLog = true },
                )
              AppTab.AI ->
                ForecastScreen(
                  uiState = uiState,
                  onSetAiMode = viewModel::setAiForecastMode,
                  onRunForecast = viewModel::runDemandAnalysis,
                  onRunOfflineAnalytics = viewModel::runOfflineAnalytics,
                  onOpenGeminiKeySetup = { showGeminiKeySetup = true },
                  onApplyForecast = viewModel::applyForecastAndReorder,
                  onRunAutoReorderSweep = viewModel::runAutoReorderSweep,
                  onApproveAllPending = viewModel::approveAllPending,
                  onAskAi = viewModel::askAi,
                  onReportAiMessage = viewModel::reportAiMessage,
                  onOpenProfile = { showUserProfile = true },
                  onSignOut = onSignOut,
                  onOpenTeamAccess = { showTeamAccess = true },
                )
              AppTab.ORDERS ->
                OperationsHubScreen(
                  uiState = uiState,
                  selectedSection = selectedOpsSection,
                  onSelectSection = { selectedOpsSection = it },
                  onOpenProfile = { showUserProfile = true },
                  onSignOut = onSignOut,
                  onOpenTeamAccess = { showTeamAccess = true },
                  onApproveOrder = viewModel::approveOrder,
                  onApproveAllPending = viewModel::approveAllPending,
                  onMarkOrderSent = viewModel::markOrderSent,
                  onSendOrderEmail = { emailOrder = it },
                  onReceiveOrder = viewModel::receiveOrder,
                  onCancelOrder = viewModel::cancelOrder,
                  onRunAutoSweep = viewModel::runAutoReorderSweep,
                  onAskAiCloseGaps = {
                    viewModel.askAi(
                      "Which products will run out before their next delivery, and what should I do about each one?"
                    )
                    currentTab = AppTab.AI
                  },
                  onAddVehicle = viewModel::addVehicle,
                  onReleaseReserve = viewModel::releaseReserve,
                  onHoldReserve = { viewModel.holdReserve(it) },
                  onAddBackupSupplier = viewModel::addBackupSupplier,
                  onSwitchSupplierToBackup = viewModel::switchSupplierToBackup,
                  onSaveStocktake = { item, counted, reason ->
                    viewModel.recordTransaction(
                      item,
                      MovementType.DISCREPANCY,
                      counted,
                      reason,
                    )
                  },
                  onExportBackupJson = { exportBackupJsonLauncher.launch("stockchest-backup.json") },
                  onImportBackupJson = {
                    importBackupJsonLauncher.launch(arrayOf("application/json", "*/*"))
                  },
                  onExportInventoryCsv = { exportInventoryCsvLauncher.launch("stockchest-inventory.csv") },
                  onExportMovementsCsv = { exportMovementsCsvLauncher.launch("stockchest-movements.csv") },
                  onCopyInventoryCsv = {
                    scope.launch {
                      val csv = viewModel.buildInventoryCsv()
                      val clipboard =
                        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                      clipboard?.setPrimaryClip(ClipData.newPlainText("StockChest Inventory CSV", csv))
                      viewModel.showMessage("Inventory CSV copied to clipboard")
                    }
                  },
                  onShareExecutiveSummary = {
                    scope.launch {
                      val report = viewModel.buildExecutiveSummaryReport()
                      val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "StockChest — Executive Inventory Summary")
                        putExtra(Intent.EXTRA_TEXT, report)
                      }
                      try {
                        context.startActivity(Intent.createChooser(shareIntent, "Share Inventory Summary"))
                      } catch (_: ActivityNotFoundException) {
                        viewModel.showMessage("No share target available on device")
                      }
                    }
                  },
                )
            }
          }
        }
        }
      }
    }
  }

  if (showAddEditDialog) {
    AddEditItemDialog(
      existing = editingItem,
      prefilledSku = prefilledSkuForAdd,
      warehouses = uiState.warehouses,
      initialWarehouse = uiState.selectedWarehouseFilter.orEmpty(),
      canDelete = uiState.effectiveRole.canDeleteRecords,
      onOpenScanner = { activeScanner = ScannerTarget.ADD_EDIT_SKU },
      onDismiss = {
        showAddEditDialog = false
        prefilledSkuForAdd = ""
      },
      onSave = { saved, selectedWarehouse ->
        viewModel.saveItem(saved, selectedWarehouse)
        showAddEditDialog = false
        prefilledSkuForAdd = ""
      },
      onDelete = { toDelete ->
        viewModel.deleteItem(toDelete)
        showAddEditDialog = false
        prefilledSkuForAdd = ""
      },
    )
  }

  adjustingItem?.let { item ->
    AdjustStockDialog(
      item = item,
      canEditSku = uiState.effectiveRole.canManageCatalog,
      canManageReserve = uiState.effectiveRole.canManageWarehousesAndOps,
      onDismiss = { adjustingItem = null },
      onConfirmTransaction = { type, amountOrCount, reason, warehouseName ->
        viewModel.recordTransaction(item, type, amountOrCount, reason, warehouseName)
        adjustingItem = null
      },
      onReleaseReserve = {
        viewModel.releaseReserve(item)
        adjustingItem = null
      },
      onHoldReserve = {
        viewModel.holdReserve(item)
        adjustingItem = null
      },
      onEditItem = {
        editingItem = item
        prefilledSkuForAdd = ""
        adjustingItem = null
        showAddEditDialog = true
      },
      onManualReorder = {
        viewModel.createManualReorder(item, item.reorderQuantity)
        adjustingItem = null
      },
    )
  }

  if (showMovementLog) {
    StockMovementLogDialog(
      movements = uiState.movements,
      onDismiss = { showMovementLog = false },
    )
  }

  if (showUserProfile) {
    UserProfileDialog(
      isDemoMode = uiState.isDemoMode,
      userId = uiState.userId,
      userName = uiState.userName,
      userEmail = uiState.userEmail,
      workspaceTitle = uiState.workspaceDisplayTitle,
      activeRole = uiState.effectiveRole,
      sharedWorkspaceCount = uiState.sharedWorkspaces.count { it.isActive && it.ownerUid != uiState.userId },
      hasGeminiKey = uiState.hasUserGeminiKey,
      maskedGeminiKey = uiState.maskedGeminiKey,
      isDarkTheme = isDarkTheme,
      onToggleTheme = onToggleTheme,
      onOpenTeamAccess = {
        showUserProfile = false
        showTeamAccess = true
      },
      onSwitchToGoogleSignIn = {
        showUserProfile = false
        onSwitchToGoogleSignIn()
      },
      onOpenGitHubRepo = {
        runCatching {
          context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(TermsLegalCopy.GITHUB_REPO_URL)))
        }.onFailure {
          viewModel.showMessage("Could not open browser for GitHub repository")
        }
      },
      onOpenGeminiKeySetup = {
        showUserProfile = false
        showGeminiKeySetup = true
      },
      onOpenTerms = {
        showUserProfile = false
        showTermsViewer = true
      },
      onCopyUid = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("StockChest User ID", uiState.userId))
        viewModel.showMessage("User ID copied to clipboard")
      },
      onSignOut = {
        showUserProfile = false
        onSignOut()
      },
      onRequestDeleteAccount = {
        showUserProfile = false
        showDeleteAccountConfirm = true
      },
      onDismiss = { showUserProfile = false },
    )
  }

  if (showTeamAccess) {
    TeamAccessDialog(
      isDemoMode = uiState.isDemoMode,
      ownUid = uiState.userId,
      activeWorkspaceId = uiState.activeWorkspaceId,
      organizationName = uiState.organizationName,
      actualRole = uiState.actualRole,
      ownerPreviewRole = uiState.ownerPreviewRole,
      effectiveRole = uiState.effectiveRole,
      teamMembers = uiState.teamMembers,
      sharedWorkspaces = uiState.sharedWorkspaces,
      onSelectWorkspace = { targetWorkspaceId ->
        showTeamAccess = false
        onSelectWorkspace(targetWorkspaceId)
      },
      onSetOwnerPreviewRole = viewModel::setOwnerPreviewRole,
      onSaveOrganizationName = viewModel::updateOrganizationName,
      onGrantMember = viewModel::grantTeamMemberAccess,
      onRevokeMember = viewModel::revokeTeamMemberAccess,
      onRemoveMember = viewModel::removeTeamMemberAccess,
      onDismiss = { showTeamAccess = false },
    )
  }

  if (showDeleteAccountConfirm) {
    DeleteAccountConfirmDialog(
      isDeleting = isDeletingAccount,
      onConfirmDelete = {
        isDeletingAccount = true
        onDeleteAccount { ok, msg ->
          isDeletingAccount = false
          showDeleteAccountConfirm = false
          if (!ok) {
            viewModel.showMessage(msg)
          }
        }
      },
      onDismiss = { showDeleteAccountConfirm = false },
    )
  }

  if (showGeminiKeySetup) {
    GeminiKeySetupDialog(
      hasExistingKey = uiState.hasUserGeminiKey,
      maskedExistingKey = uiState.maskedGeminiKey,
      verificationState = keyVerificationState,
      onVerifyAndSaveKey = viewModel::verifyAndSaveUserGeminiKey,
      onSaveKeyWithoutTest = viewModel::saveUserGeminiKey,
      onClearKey = viewModel::clearUserGeminiKey,
      onSkipAi = viewModel::skipAiSetup,
      onResetVerification = viewModel::resetKeyVerificationState,
      onDismiss = { showGeminiKeySetup = false },
    )
  }

  if (showTermsViewer) {
    TermsViewerDialog(onDismiss = { showTermsViewer = false })
  }

  if (showAddWarehouse) {
    AddWarehouseDialog(
      onAdd = viewModel::addWarehouse,
      onDismiss = { showAddWarehouse = false },
    )
  }

  if (showDemoResetConfirm) {
    DemoResetConfirmDialog(
      onConfirmReset = {
        viewModel.resetDemoData()
        showDemoResetConfirm = false
      },
      onDismiss = { showDemoResetConfirm = false },
    )
  }

  activeScanner?.let { target ->
    BarcodeScannerDialog(
      title =
        if (target == ScannerTarget.ADD_EDIT_SKU) "Scan Product Barcode / QR"
        else "Scan to Find or Add SKU",
      isDemoMode = uiState.isDemoMode,
      demoSampleSkus = if (uiState.isDemoMode) DemoSampleDataProvider.quickSampleBarcodes else emptyList(),
      onDismiss = { activeScanner = null },
      onCodeScanned = { code ->
        val clean = code.trim().uppercase(Locale.US)
        activeScanner = null
        when (target) {
          ScannerTarget.ADD_EDIT_SKU -> {
            prefilledSkuForAdd = clean
          }
          ScannerTarget.MAIN_CATALOG -> {
            val match = uiState.items.firstOrNull { it.sku.equals(clean, ignoreCase = true) }
            if (match != null) {
              adjustingItem = match
            } else if (uiState.effectiveRole.canManageCatalog) {
              editingItem = null
              prefilledSkuForAdd = clean
              showAddEditDialog = true
              viewModel.showMessage("Scanned new code $clean — fill item details to add.")
            } else {
              viewModel.showMessage("SKU $clean not found. Ask a Manager or Owner to add new SKUs.")
            }
          }
        }
      },
    )
  }

  emailOrder?.let { order ->
    val poCode = order.docId.take(6).uppercase(Locale.US).ifBlank { "PO" }
    SendPoEmailDialog(
      order = order,
      onDismiss = { emailOrder = null },
      onSend = { recipient ->
        val subject = "Purchase Order #$poCode - ${order.sku} (${order.orderQuantity} units)"
        val body =
          buildString {
            appendLine("Hello ${order.supplier} Team,")
            appendLine()
            appendLine("Please process Purchase Order #$poCode:")
            appendLine("- Item: ${order.itemName} (${order.sku})")
            appendLine("- Quantity: ${order.orderQuantity} units")
            appendLine("- Estimated Total: ${IndiaFormat.formatInr(order.estimatedCost)}")
            if (order.requiresEWayBill) {
              appendLine("- Compliance: GST e-Way Bill required (order value >= ₹50,000)")
            }
            appendLine("- Notes: ${order.rationale}")
            appendLine()
            appendLine("Regards,")
            appendLine(uiState.userName.ifBlank { "StockChest India Operations" })
          }
        viewModel.markOrderSent(order.id)
        if (uiState.isDemoMode) {
          simulatedEmailPreview = Triple(recipient, subject, body)
        } else {
          val intent =
            Intent(Intent.ACTION_SENDTO).apply {
              data = Uri.parse("mailto:")
              putExtra(Intent.EXTRA_EMAIL, arrayOf(recipient))
              putExtra(Intent.EXTRA_SUBJECT, subject)
              putExtra(Intent.EXTRA_TEXT, body)
            }
          try {
            context.startActivity(intent)
          } catch (_: ActivityNotFoundException) {
            viewModel.showMessage("PO #$poCode marked Sent (no email app configured on device)")
          }
        }
        emailOrder = null
      },
    )
  }

  simulatedEmailPreview?.let { (recipient, subject, body) ->
    SimulatedPoEmailPreviewDialog(
      recipient = recipient,
      subject = subject,
      body = body,
      onDismiss = { simulatedEmailPreview = null },
    )
  }
}

@Composable
private fun tabLabel(tab: AppTab): String =
  when (tab) {
    AppTab.HOME -> stringResource(R.string.nav_overview)
    AppTab.HUBS -> stringResource(R.string.nav_hubs)
    AppTab.STOCK -> stringResource(R.string.nav_inventory)
    AppTab.AI -> stringResource(R.string.nav_ai)
    AppTab.ORDERS -> stringResource(R.string.nav_reorders)
  }

@Composable
private fun TabIcon(
  tab: AppTab,
  selected: Boolean,
  alertCount: Int,
  openOrderCount: Int,
) {
  when (tab) {
    AppTab.HOME -> {
      val icon = if (selected) Icons.Filled.Dashboard else Icons.Outlined.Dashboard
      Icon(icon, contentDescription = stringResource(R.string.nav_overview))
    }
    AppTab.HUBS -> {
      val icon = if (selected) Icons.Filled.Apartment else Icons.Outlined.Apartment
      Icon(icon, contentDescription = stringResource(R.string.nav_hubs))
    }
    AppTab.STOCK -> {
      val icon = if (selected) Icons.Filled.Inventory2 else Icons.Outlined.Inventory2
      if (alertCount > 0) {
        BadgedBox(badge = { Badge { Text(alertCount.toString()) } }) {
          Icon(icon, contentDescription = stringResource(R.string.nav_inventory))
        }
      } else {
        Icon(icon, contentDescription = stringResource(R.string.nav_inventory))
      }
    }
    AppTab.AI -> {
      val icon = if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
      Icon(icon, contentDescription = stringResource(R.string.nav_ai))
    }
    AppTab.ORDERS -> {
      val icon = if (selected) Icons.Filled.LocalShipping else Icons.Outlined.LocalShipping
      if (openOrderCount > 0) {
        BadgedBox(badge = { Badge { Text(openOrderCount.toString()) } }) {
          Icon(icon, contentDescription = stringResource(R.string.nav_reorders))
        }
      } else {
        Icon(icon, contentDescription = stringResource(R.string.nav_reorders))
      }
    }
  }
}
