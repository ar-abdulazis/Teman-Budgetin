package com.example

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.backup.BackupManager
import com.example.data.SampleFinanceData
import com.example.data.local.AppPreferences
import com.example.data.local.FinanceRepository
import com.example.data.local.TemanBudgetinDatabase
import com.example.data.remote.EmailAndAccountAuthHelper
import com.example.data.remote.FirestoreFinanceRepository
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.authStateFlow
import com.example.data.remote.signOut
import com.example.model.SyncConflictItem
import com.example.model.ThemePreference
import com.example.model.TransactionType
import com.example.ui.components.InsufficientFundsDialog
import com.example.ui.components.LocalMergePromptDialog
import com.example.ui.components.ProfileAvatarView
import com.example.ui.components.SyncConflictResolutionDialog
import com.example.ui.components.SyncStatusCenterSheet
import com.example.notifications.SpendingNotificationManager
import com.example.ui.screens.AddTransactionScreen
import com.example.ui.screens.AnalisisScreen
import com.example.ui.screens.AnggaranScreen
import com.example.ui.screens.AsetScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BelanjaScreen
import com.example.ui.screens.DasborScreen
import com.example.ui.screens.DompetScreen
import com.example.ui.screens.KategoriScreen
import com.example.ui.screens.KeluargaScreen
import com.example.ui.screens.LainnyaScreen
import com.example.ui.screens.LaporanScreen
import com.example.ui.screens.ModeSinkronisasiScreen
import com.example.ui.screens.PanduanScreen
import com.example.ui.screens.ProfilScreen
import com.example.ui.screens.TransaksiScreen
import com.example.ui.screens.TujuanScreen
import com.example.ui.screens.UtangScreen
import com.example.ui.screens.ZakatScreen
import com.example.ui.theme.TemanBudgetinTheme
import com.example.viewmodel.MainUiState
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_DASBOR = "dasbor"
const val ROUTE_TRANSAKSI = "transaksi"
const val ROUTE_ANGGARAN = "anggaran"
const val ROUTE_TUJUAN = "tujuan"
const val ROUTE_LAINNYA = "lainnya"
const val ROUTE_ADD_TRANSACTION = "tambah_transaksi"
const val ROUTE_DOMPET = "dompet"
const val ROUTE_MODE_SINKRONISASI = "mode_sinkronisasi"
const val ROUTE_UTANG = "utang"
const val ROUTE_BELANJA = "belanja"
const val ROUTE_ANALISIS = "analisis"
const val ROUTE_KELUARGA = "keluarga"
const val ROUTE_LAPORAN = "laporan"
const val ROUTE_KATEGORI = "kategori"
const val ROUTE_ASET = "aset"
const val ROUTE_ZAKAT = "zakat"
const val ROUTE_PROFIL = "profil"
const val ROUTE_PANDUAN = "panduan"

private data class MainNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainTabs = listOf(
    MainNavTab(
        route = ROUTE_DASBOR,
        label = "Dasbor",
        selectedIcon = Icons.Outlined.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard
    ),
    MainNavTab(
        route = ROUTE_TRANSAKSI,
        label = "Transaksi",
        selectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong,
        unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong
    ),
    MainNavTab(
        route = ROUTE_ANGGARAN,
        label = "Anggaran",
        selectedIcon = Icons.Outlined.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet
    ),
    MainNavTab(
        route = ROUTE_TUJUAN,
        label = "Tujuan",
        selectedIcon = Icons.Outlined.Flag,
        unselectedIcon = Icons.Outlined.Flag
    ),
    MainNavTab(
        route = ROUTE_LAINNYA,
        label = "Lainnya",
        selectedIcon = Icons.Outlined.MoreHoriz,
        unselectedIcon = Icons.Outlined.MoreHoriz
    )
)

class MainActivity : ComponentActivity() {
    private var incomingEmailLinkState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        captureIncomingEmailLink(intent)
        val appPreferences = AppPreferences(applicationContext)

        setContent {
            AppContent(
                appPreferences = appPreferences,
                incomingEmailLink = incomingEmailLinkState,
                onConsumeIncomingEmailLink = { incomingEmailLinkState = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureIncomingEmailLink(intent)
    }

    private fun captureIncomingEmailLink(intent: Intent?) {
        val rawLink = intent?.data?.toString()
        if (!rawLink.isNullOrBlank() && EmailAndAccountAuthHelper.isSignInWithEmailLink(rawLink)) {
            incomingEmailLinkState = rawLink
        }
    }
}

private fun isDeviceCurrentlyOnline(context: Context): Boolean {
    return runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(true)
}

@Composable
fun AppContent(
    appPreferences: AppPreferences,
    incomingEmailLink: String? = null,
    onConsumeIncomingEmailLink: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val authStateFlowInstance = remember { authStateFlow() }
    val currentUser by authStateFlowInstance.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var isOfflineSession by remember { mutableStateOf(appPreferences.isOfflineSessionActive()) }
    var isCheckingAutoSignIn by remember { mutableStateOf(currentUser == null && !isOfflineSession) }
    var themePref by remember { mutableStateOf(appPreferences.getThemePreference()) }

    LaunchedEffect(currentUser?.uid) {
        if (currentUser != null && isOfflineSession) {
            appPreferences.setOfflineSessionActive(false)
            isOfflineSession = false
        }
    }

    LaunchedEffect(isOfflineSession) {
        if (currentUser == null && !isOfflineSession) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { isCheckingAutoSignIn = false },
                onUnauthenticated = { isCheckingAutoSignIn = false },
                scope = scope
            )
        } else {
            isCheckingAutoSignIn = false
        }
    }

    val systemDark = isSystemInDarkTheme()
    val activeUser = currentUser

    if (activeUser == null && !isOfflineSession) {
        val isDark = when (themePref) {
            ThemePreference.SYSTEM -> systemDark
            ThemePreference.LIGHT -> false
            ThemePreference.DARK -> true
        }
        TemanBudgetinTheme(darkTheme = isDark) {
            AuthScreen(
                isCheckingAutoSignIn = isCheckingAutoSignIn,
                isDarkTheme = isDark,
                onToggleTheme = {
                    val next = if (isDark) ThemePreference.LIGHT else ThemePreference.DARK
                    appPreferences.setThemePreference(next)
                    themePref = next
                },
                onAuthSuccess = {
                    appPreferences.setOfflineSessionActive(false)
                    isOfflineSession = false
                    isCheckingAutoSignIn = false
                },
                onUseOfflineMode = {
                    appPreferences.setOfflineSessionActive(true)
                    isOfflineSession = true
                    isCheckingAutoSignIn = false
                },
                incomingEmailLink = incomingEmailLink,
                onConsumeIncomingEmailLink = onConsumeIncomingEmailLink
            )
        }
    } else {
        val isOfflineMode = activeUser == null
        val sessionKey = activeUser?.uid ?: "local"
        key(sessionKey) {
            val firestoreRepository = remember(sessionKey) {
                val appContext = context.applicationContext
                val db = FirebaseFirestore.getInstance(
                    appContext.getString(R.string.firestore_database_id)
                )
                FirestoreFinanceRepository(db = db, auth = Firebase.auth)
            }
            val localRepository = remember(sessionKey) {
                FinanceRepository(TemanBudgetinDatabase.getInstance(context.applicationContext))
            }
            val displayName = if (isOfflineMode) {
                appPreferences.getLocalDisplayName()
            } else {
                activeUser?.displayName?.takeIf { it.isNotBlank() }
                    ?: activeUser?.email?.substringBefore("@")
                    ?: "Pengguna"
            }
            val initialOnline = remember(context, isOfflineMode) {
                if (isOfflineMode) false else isDeviceCurrentlyOnline(context)
            }

            val viewModel: MainViewModel = viewModel(
                key = sessionKey,
                factory = MainViewModel.Factory(
                    firestoreRepository = firestoreRepository,
                    appPreferences = appPreferences,
                    currentUserId = sessionKey,
                    currentUserDisplayName = displayName,
                    currentUserEmail = activeUser?.email,
                    localRepository = localRepository,
                    isOfflineMode = isOfflineMode,
                    initialOnlineState = initialOnline,
                    saveSafetyBackup = { rawJson, prefix ->
                        BackupManager.saveInternalSafetyBackup(
                            context = context.applicationContext,
                            rawJson = rawJson,
                            prefix = prefix
                        )
                    }
                )
            )

            DisposableEffect(context, isOfflineMode) {
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                if (cm == null || isOfflineMode) {
                    onDispose {}
                } else {
                    val callback = object : ConnectivityManager.NetworkCallback() {
                        override fun onAvailable(network: Network) {
                            viewModel.updateDeviceOnlineStatus(true)
                        }

                        override fun onLost(network: Network) {
                            viewModel.updateDeviceOnlineStatus(isDeviceCurrentlyOnline(context))
                        }
                    }
                    val req = NetworkRequest.Builder()
                        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                        .build()
                    runCatching { cm.registerNetworkCallback(req, callback) }
                    onDispose {
                        runCatching { cm.unregisterNetworkCallback(callback) }
                    }
                }
            }

            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.themePreference) {
                themePref = uiState.themePreference
            }

            val isDarkTheme = when (uiState.themePreference) {
                ThemePreference.SYSTEM -> systemDark
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            TemanBudgetinTheme(darkTheme = isDarkTheme) {
                TemanBudgetinApp(
                    uiState = uiState,
                    isDarkTheme = isDarkTheme,
                    viewModel = viewModel,
                    pendingEmailLinkToConsume = incomingEmailLink,
                    onConsumePendingEmailLink = onConsumeIncomingEmailLink,
                    onSwitchToAuthScreen = {
                        appPreferences.setOfflineSessionActive(false)
                        isOfflineSession = false
                    },
                    onSignOut = {
                        appPreferences.setOfflineSessionActive(false)
                        isOfflineSession = false
                        signOut(credentialManager = credentialManager, scope = scope)
                    }
                )
            }
        }
    }
}

@Composable
fun TemanBudgetinApp(
    uiState: MainUiState,
    isDarkTheme: Boolean,
    viewModel: MainViewModel,
    pendingEmailLinkToConsume: String? = null,
    onConsumePendingEmailLink: () -> Unit = {},
    onSwitchToAuthScreen: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val routeNow = currentDestination?.route
    val isSubScreen = routeNow?.startsWith(ROUTE_ADD_TRANSACTION) == true ||
        routeNow?.startsWith(ROUTE_DOMPET) == true ||
        routeNow == ROUTE_MODE_SINKRONISASI ||
        routeNow == ROUTE_UTANG ||
        routeNow == ROUTE_BELANJA ||
        routeNow == ROUTE_ANALISIS ||
        routeNow == ROUTE_KELUARGA ||
        routeNow == ROUTE_LAPORAN ||
        routeNow == ROUTE_KATEGORI ||
        routeNow == ROUTE_ASET ||
        routeNow == ROUTE_ZAKAT ||
        routeNow == ROUTE_PROFIL ||
        routeNow == ROUTE_PANDUAN

    val appPreferences = remember(context) { AppPreferences(context.applicationContext) }
    LaunchedEffect(
        uiState.isLoading,
        uiState.isDemoMode,
        uiState.spendingAlerts,
        uiState.userProfile.notificationsEnabled,
        uiState.userProfile.notificationDigestFrequency
    ) {
        if (!uiState.isLoading && !uiState.isDemoMode) {
            SpendingNotificationManager.maybeDispatchSpendingDigest(
                context = context.applicationContext,
                alerts = uiState.spendingAlerts,
                profile = uiState.userProfile,
                appPreferences = appPreferences,
                referenceDay = uiState.referenceDay
            )
        }
    }

    var activeConflictDialogItem by remember { mutableStateOf<SyncConflictItem?>(null) }
    var showSyncCenterSheet by remember { mutableStateOf(false) }

    uiState.pendingLocalMergeSummary?.let { summary ->
        LocalMergePromptDialog(
            summary = summary,
            onMergeToCloud = { viewModel.mergeLocalDataToCloud() },
            onKeepLocalOnly = { viewModel.keepLocalDataOfflineOnly() }
        )
    }

    if (showSyncCenterSheet) {
        SyncStatusCenterSheet(
            profile = uiState.userProfile,
            isOfflineMode = uiState.isOfflineMode,
            isDeviceOnline = uiState.isDeviceOnline,
            isDemoMode = uiState.isDemoMode,
            isSyncingNow = uiState.isSyncingNow,
            items = uiState.syncStatusItems,
            conflicts = uiState.syncConflicts,
            onRetryItem = { entityKey -> viewModel.retrySyncItem(entityKey) },
            onRetryAll = { viewModel.manualSyncNow() },
            onOpenConflict = { conflict ->
                showSyncCenterSheet = false
                activeConflictDialogItem = conflict
            },
            onOpenAuth = {
                showSyncCenterSheet = false
                onSwitchToAuthScreen()
            },
            onDismiss = { showSyncCenterSheet = false }
        )
    }

    activeConflictDialogItem?.let { conflict ->
        val conflictIndex = (uiState.syncConflicts.indexOfFirst {
            it.entityType == conflict.entityType && it.entityId == conflict.entityId
        }.takeIf { it >= 0 } ?: 0) + 1
        SyncConflictResolutionDialog(
            conflict = conflict,
            totalConflicts = uiState.syncConflicts.size.coerceAtLeast(1),
            conflictIndex = conflictIndex,
            onResolve = { action ->
                viewModel.resolveSyncConflict(conflict, action)
                activeConflictDialogItem = uiState.syncConflicts.firstOrNull {
                    !(it.entityType == conflict.entityType && it.entityId == conflict.entityId)
                }
            },
            onDismiss = { activeConflictDialogItem = null }
        )
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openAddTransaction(type: TransactionType, editId: String? = null) {
        val route = if (editId != null) {
            "$ROUTE_ADD_TRANSACTION?type=${type.name}&txId=$editId"
        } else {
            "$ROUTE_ADD_TRANSACTION?type=${type.name}"
        }
        navController.navigate(route)
    }

    fun openWallets(
        walletId: String? = null,
        openUnallocated: Boolean = false,
        transferToWalletId: String? = null
    ) {
        val route = buildString {
            append("$ROUTE_DOMPET?openUnallocated=$openUnallocated")
            if (!walletId.isNullOrBlank()) {
                append("&walletId=$walletId")
            }
            if (!transferToWalletId.isNullOrBlank()) {
                append("&transferToWalletId=$transferToWalletId")
            }
        }
        navController.navigate(route)
    }

    uiState.insufficientFundsPrompt?.let { promptDetails ->
        InsufficientFundsDialog(
            details = promptDetails,
            onDismiss = { viewModel.dismissInsufficientFundsPrompt() },
            onSelectAlternativeWallet = { altWalletId ->
                viewModel.selectAlternativeWalletForForm(altWalletId)
            },
            onTransferFunds = { targetWalletId ->
                viewModel.requestFundTransferToWallet(targetWalletId)
                openWallets(transferToWalletId = targetWalletId)
            },
            onEditAmount = { viewModel.requestEditAmountFromInsufficientFunds() },
            onOpenSyncCenter = {
                viewModel.dismissInsufficientFundsPrompt()
                showSyncCenterSheet = true
            }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavRail && !isSubScreen) {
                    androidx.compose.foundation.layout.Column {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            modifier = Modifier.testTag("main_bottom_nav")
                        ) {
                            mainTabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_tab_${tab.route}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail && !isSubScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        header = {
                            Box(modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)) {
                                ProfileAvatarView(
                                    displayName = uiState.userProfile.displayName,
                                    photoUri = uiState.userProfile.photoUri,
                                    size = 38.dp,
                                    onClick = { navController.navigate(ROUTE_PROFIL) },
                                    contentDescriptionLabel = "Profil",
                                    modifier = Modifier.testTag("nav_rail_profil")
                                )
                            }
                        },
                        modifier = Modifier.testTag("main_nav_rail")
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_rail_${tab.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_DASBOR,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_DASBOR) {
                        DasborScreen(
                            uiState = uiState,
                            isDarkTheme = isDarkTheme,
                            onToggleTheme = { viewModel.toggleQuickTheme(isDarkTheme) },
                            onRefresh = { viewModel.refreshDashboard() },
                            onToggleDemoMode = { viewModel.setDemoMode(it) },
                            onSelectFilter = { viewModel.selectTimeFilter(it) },
                            onApplyCustomRange = { start, end ->
                                viewModel.setCustomDateRange(start, end)
                            },
                            onAddTransactionClick = { type -> openAddTransaction(type) },
                            onApproveRecurring = { viewModel.approveRecurringProposal(it) },
                            onSkipRecurring = { viewModel.skipRecurringProposal(it) },
                            onSeeAllBudgets = { navigateToTab(ROUTE_ANGGARAN) },
                            onSeeAllGoals = { navigateToTab(ROUTE_TUJUAN) },
                            onOpenDebts = { navController.navigate(ROUTE_UTANG) },
                            onOpenShopping = { navController.navigate(ROUTE_BELANJA) },
                            onOpenAnalysis = { navController.navigate(ROUTE_ANALISIS) },
                            onOpenReports = { navController.navigate(ROUTE_LAPORAN) },
                            onOpenProfile = { navController.navigate(ROUTE_PROFIL) },
                            onOpenSyncConflicts = {
                                activeConflictDialogItem = uiState.syncConflicts.firstOrNull()
                            },
                            onOpenSyncCenter = { showSyncCenterSheet = true },
                            onRetrySync = { viewModel.manualSyncNow() },
                            onOpenTransaction = { tx -> openAddTransaction(tx.type, tx.id) },
                            onDismissCloudMessages = { viewModel.dismissCloudMessages() },
                            onOpenWallets = { walletId, openUnallocated ->
                                openWallets(walletId = walletId, openUnallocated = openUnallocated)
                            },
                            onOpenModeAndSync = { navController.navigate(ROUTE_MODE_SINKRONISASI) },
                            onOpenTransactions = { navigateToTab(ROUTE_TRANSAKSI) },
                            onOpenGuide = { navController.navigate(ROUTE_PANDUAN) },
                            onDismissOnboarding = { viewModel.dismissOnboarding() },
                            onSelectWalletFilter = { viewModel.setDashboardWalletFilter(it) },
                            onToggleCategoryFilter = { viewModel.toggleDashboardCategoryFilter(it) },
                            onSelectTypeFilter = { viewModel.setDashboardTypeFilter(it) },
                            onSelectEssentialFilter = { viewModel.setDashboardEssentialFilter(it) },
                            onClearDashboardFilters = { viewModel.clearDashboardFilters() },
                            onReviewEssentialTransactions = { filter ->
                                viewModel.setTransactionEssentialFilter(filter)
                                navigateToTab(ROUTE_TRANSAKSI)
                            }
                        )
                    }

                    composable(ROUTE_TRANSAKSI) {
                        TransaksiScreen(
                            uiState = uiState,
                            onSearchQueryChange = { viewModel.updateTransactionSearchQuery(it) },
                            onTypeFilterChange = { viewModel.selectTransactionTypeFilter(it) },
                            onAddTransactionClick = { type -> openAddTransaction(type) },
                            onEditTransactionClick = { txId ->
                                val existing = viewModel.findTransactionById(txId)
                                openAddTransaction(existing?.type ?: TransactionType.EXPENSE, txId)
                            },
                            onDeleteTransaction = { viewModel.deleteTransaction(it) },
                            onApproveRecurring = { viewModel.approveRecurringProposal(it) },
                            onSkipRecurring = { viewModel.skipRecurringProposal(it) },
                            onOpenAnalysis = { navController.navigate(ROUTE_ANALISIS) },
                            onOpenCategories = { navController.navigate(ROUTE_KATEGORI) },
                            onPreviewReset = { scope -> viewModel.previewTransactionReset(scope) },
                            onExecuteReset = { scope -> viewModel.executeTransactionReset(scope) },
                            onUndoReset = { logId -> viewModel.undoTransactionReset(logId) },
                            onDismissUndoBanner = { viewModel.dismissResetUndoBanner() },
                            onOpenSyncCenter = { showSyncCenterSheet = true },
                            onRetrySync = { viewModel.manualSyncNow() },
                            onDismissCloudMessages = { viewModel.dismissCloudMessages() },
                            onShareTransactionToFamily = { family, tx ->
                                viewModel.shareTransactionToFamily(family, tx)
                            },
                            onWalletFilterChange = { viewModel.setTransactionWalletFilter(it) },
                            onCategoryFilterChange = { viewModel.setTransactionCategoryFilter(it) },
                            onEssentialFilterChange = { viewModel.setTransactionEssentialFilter(it) },
                            onClearAllFilters = { viewModel.clearTransactionFilters() },
                            onAssignTransactionCategory = { txId, categoryId ->
                                viewModel.assignTransactionCategory(txId, categoryId)
                            }
                        )
                    }

                    composable(ROUTE_ANGGARAN) {
                        AnggaranScreen(
                            uiState = uiState,
                            onToggleDemoMode = { viewModel.setDemoMode(it) },
                            onUpsertBudget = { catId, limit -> viewModel.upsertBudget(catId, limit) },
                            onDeleteBudget = { viewModel.deleteBudget(it) },
                            onDismissCloudMessages = { viewModel.dismissCloudMessages() },
                            onRetrySync = { viewModel.manualSyncNow() },
                            onOpenSyncCenter = { showSyncCenterSheet = true }
                        )
                    }

                    composable(ROUTE_TUJUAN) {
                        TujuanScreen(
                            uiState = uiState,
                            onToggleDemoMode = { viewModel.setDemoMode(it) },
                            onSaveGoal = { existingId, title, cat, target, initialCollected, targetDate ->
                                viewModel.saveGoal(existingId, title, cat, target, initialCollected, targetDate)
                            },
                            onAddContribution = { goalId, amt, note, sourceAccountId ->
                                viewModel.addGoalContribution(goalId, amt, note, sourceAccountId)
                            },
                            onDeleteGoal = { viewModel.deleteGoal(it) },
                            onAddGoalAllocation = { goalId, walletId, amt, note ->
                                viewModel.addGoalAllocation(goalId, walletId, amt, note)
                            },
                            onDeleteGoalAllocation = { allocId ->
                                viewModel.deleteGoalAllocation(allocId)
                            },
                            onToggleGoalAllocationLock = { allocId, locked ->
                                viewModel.toggleGoalAllocationLock(allocId, locked)
                            },
                            onRecordGoalRealTransfer = { goalId, fromId, toId, amt, dateDay, fee, note ->
                                viewModel.recordGoalRealTransfer(goalId, fromId, toId, amt, dateDay, fee, note)
                            },
                            onRecordGoalUsage = { goalId, walletId, amt, dateDay, note, alsoExpense, catId ->
                                viewModel.recordGoalUsage(goalId, walletId, amt, dateDay, note, alsoExpense, catId)
                            },
                            onDismissCloudMessages = { viewModel.dismissCloudMessages() },
                            onRetrySync = { viewModel.manualSyncNow() },
                            onOpenSyncCenter = { showSyncCenterSheet = true }
                        )
                    }

                    composable(ROUTE_LAINNYA) {
                        LainnyaScreen(
                            uiState = uiState,
                            onOpenDebts = { navController.navigate(ROUTE_UTANG) },
                            onOpenShopping = { navController.navigate(ROUTE_BELANJA) },
                            onOpenAnalysis = { navController.navigate(ROUTE_ANALISIS) },
                            onOpenReports = { navController.navigate(ROUTE_LAPORAN) },
                            onOpenFamily = { navController.navigate(ROUTE_KELUARGA) },
                            onOpenCategories = { navController.navigate(ROUTE_KATEGORI) },
                            onOpenAssets = { navController.navigate(ROUTE_ASET) },
                            onOpenZakat = { navController.navigate(ROUTE_ZAKAT) },
                            onOpenProfile = { navController.navigate(ROUTE_PROFIL) },
                            onOpenSyncCenter = { showSyncCenterSheet = true },
                            onOpenWallets = { openWallets() },
                            onOpenModeAndSync = { navController.navigate(ROUTE_MODE_SINKRONISASI) },
                            onOpenGuide = { navController.navigate(ROUTE_PANDUAN) },
                            onSwitchToAuthScreen = onSwitchToAuthScreen,
                            onSignOut = onSignOut,
                            onSelectThemePreference = { viewModel.setThemePreference(it) },
                            onToggleDemoMode = { viewModel.setDemoMode(it) },
                            onResetDemoData = { viewModel.resetDemoData() },
                            onClearLocalData = { viewModel.clearLocalData() }
                        )
                    }

                    composable(ROUTE_PANDUAN) {
                        PanduanScreen(
                            onBack = { navController.popBackStack() },
                            onReopenOnboarding = {
                                viewModel.reopenOnboarding()
                                navController.popBackStack()
                                navigateToTab(ROUTE_DASBOR)
                            },
                            onOpenBackup = {
                                navController.popBackStack()
                                navController.navigate(ROUTE_PROFIL)
                            }
                        )
                    }

                    composable(
                        route = "$ROUTE_DOMPET?walletId={walletId}&openUnallocated={openUnallocated}&transferToWalletId={transferToWalletId}",
                        arguments = listOf(
                            navArgument("walletId") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            },
                            navArgument("openUnallocated") {
                                type = NavType.BoolType
                                defaultValue = false
                            },
                            navArgument("transferToWalletId") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) { backStackEntry ->
                        val walletIdArg = backStackEntry.arguments?.getString("walletId")
                        val openUnallocatedArg = backStackEntry.arguments?.getBoolean("openUnallocated") ?: false
                        val transferToWalletIdArg = backStackEntry.arguments?.getString("transferToWalletId")
                        DompetScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onSaveWallet = { existingId, name, type, initBal, initDate, ownerName, note ->
                                viewModel.saveWallet(
                                    existingId = existingId,
                                    name = name,
                                    walletType = type,
                                    initialBalanceRupiah = initBal,
                                    initialBalanceDateEpochDay = initDate,
                                    ownerName = ownerName,
                                    note = note
                                )
                            },
                            onToggleArchiveWallet = { walletId, archive ->
                                viewModel.toggleArchiveWallet(walletId, archive)
                            },
                            onRecordTransfer = { fromId, toId, amount, dateDay, note, fee, goalId ->
                                viewModel.recordWalletTransfer(
                                    fromWalletId = fromId,
                                    toWalletId = toId,
                                    amountRupiah = amount,
                                    dateEpochDay = dateDay,
                                    note = note,
                                    feeRupiah = fee,
                                    linkedGoalId = goalId
                                )
                            },
                            onDeleteTransfer = { transferId ->
                                viewModel.deleteWalletTransfer(transferId)
                            },
                            onRecordReconciliation = { walletId, actualBal, reason, recordAdj, checkedDate ->
                                viewModel.recordWalletReconciliation(
                                    walletId = walletId,
                                    actualBalanceRupiah = actualBal,
                                    reason = reason,
                                    recordAdjustmentTx = recordAdj,
                                    checkedDateEpochDay = checkedDate
                                )
                            },
                            onAllocateLegacyTransaction = { txId, targetWalletId ->
                                viewModel.allocateLegacyTransaction(txId, targetWalletId)
                            },
                            onAllocateLegacyTransactionsBatch = { txIds, targetWalletId ->
                                viewModel.allocateLegacyTransactionsBatch(txIds, targetWalletId)
                            },
                            onDismissMessages = { viewModel.dismissCloudMessages() },
                            onSetDefaultWallet = { walletId -> viewModel.setDefaultWallet(walletId) },
                            initialSelectedWalletId = walletIdArg,
                            initialOpenUnallocated = openUnallocatedArg,
                            initialTransferToWalletId = transferToWalletIdArg,
                            onConsumeTransferPrefill = { viewModel.consumePendingWalletTransferToId() }
                        )
                    }

                    composable(ROUTE_MODE_SINKRONISASI) {
                        ModeSinkronisasiScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onToggleDemoMode = { viewModel.setDemoMode(it) },
                            onResetDemoData = { viewModel.resetDemoData() },
                            onSyncNow = { viewModel.manualSyncNow() },
                            onRetryItem = { entityKey -> viewModel.retrySyncItem(entityKey) },
                            onOpenConflict = { conflict -> activeConflictDialogItem = conflict },
                            onSwitchToAuthScreen = onSwitchToAuthScreen,
                            onClearLocalData = { viewModel.clearLocalData() },
                            onDismissMessages = { viewModel.dismissCloudMessages() }
                        )
                    }

                    composable(ROUTE_PROFIL) {
                        ProfilScreen(
                            uiState = uiState,
                            pendingEmailLinkToConsume = pendingEmailLinkToConsume,
                            onConsumePendingEmailLink = onConsumePendingEmailLink,
                            onBack = { navController.popBackStack() },
                            onUpdateProfile = { name, photoUri, currency ->
                                viewModel.updateProfileSettings(name, photoUri, currency)
                            },
                            onSelectCurrency = { viewModel.setCurrencyOption(it) },
                            onSelectThemePreference = { viewModel.setThemePreference(it) },
                            onUpdateNotifications = { enabled, dueDebt, recurring ->
                                viewModel.setNotificationSettings(enabled, dueDebt, recurring)
                            },
                            onManualSyncNow = { viewModel.manualSyncNow() },
                            onMergeLocalToCloud = { viewModel.mergeLocalDataToCloud() },
                            onKeepLocalOnly = { viewModel.keepLocalDataOfflineOnly() },
                            onResolveConflict = { conflict, action ->
                                viewModel.resolveSyncConflict(conflict, action)
                            },
                            onBuildBackupJson = { viewModel.buildBackupJson() },
                            onInspectBackup = { viewModel.inspectBackupJson(it) },
                            onRestoreBackup = { raw, mode -> viewModel.restoreFromBackup(raw, mode) },
                            onOpenReports = { navController.navigate(ROUTE_LAPORAN) },
                            onSignOutOrSwitchToAuth = {
                                if (uiState.isOfflineMode) onSwitchToAuthScreen() else onSignOut()
                            },
                            onDeleteAccountAndData = { delCloud, delLocal ->
                                viewModel.deleteAccountAndDataSuspend(delCloud, delLocal)
                            },
                            onFinishAccountDeletion = {
                                if (uiState.isOfflineMode) {
                                    onSwitchToAuthScreen()
                                } else {
                                    onSignOut()
                                }
                            },
                            onOpenSyncCenter = { showSyncCenterSheet = true },
                            onRetrySync = { viewModel.manualSyncNow() },
                            onDismissCloudMessages = { viewModel.dismissCloudMessages() },
                            onUpdateExtendedNotifications = { enabled, dueDebt, recurring, digest, threshold, budgetAlert, nonEssentialAlert ->
                                viewModel.setExtendedNotificationSettings(
                                    notificationsEnabled = enabled,
                                    dueDebtReminder = dueDebt,
                                    recurringReminder = recurring,
                                    digestFrequency = digest,
                                    spendingThresholdRupiah = threshold,
                                    budgetAlertEnabled = budgetAlert,
                                    nonEssentialSurgeAlertEnabled = nonEssentialAlert
                                )
                            },
                            onOpenTransaction = { tx -> openAddTransaction(tx.type, tx.id) }
                        )
                    }

                    composable(ROUTE_KATEGORI) {
                        KategoriScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onSaveCategory = { existingId, name, type, colorHex, iconKey, incomeRole, classification ->
                                viewModel.saveCategory(
                                    existingId = existingId,
                                    name = name,
                                    type = type,
                                    colorHex = colorHex,
                                    iconKey = iconKey,
                                    incomeRole = incomeRole,
                                    classification = classification
                                )
                            },
                            onToggleArchive = { viewModel.toggleArchiveCategory(it) },
                            onDeleteCategory = { viewModel.deleteCategory(it) },
                            onDismissCloudMessages = { viewModel.dismissCloudMessages() }
                        )
                    }

                    composable(ROUTE_ASET) {
                        AsetScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onToggleDemoMode = { viewModel.setDemoMode(it) },
                            onSaveAsset = { existingId, name, categoryLabel, ownerName, purchaseDateEpochDay, purchasePriceRupiah, currentEstimatedValueRupiah, note ->
                                viewModel.saveAsset(
                                    existingId = existingId,
                                    name = name,
                                    categoryLabel = categoryLabel,
                                    ownerName = ownerName,
                                    purchaseDateEpochDay = purchaseDateEpochDay,
                                    purchasePriceRupiah = purchasePriceRupiah,
                                    currentEstimatedValueRupiah = currentEstimatedValueRupiah,
                                    note = note
                                )
                            },
                            onDeleteAsset = { viewModel.deleteAsset(it) },
                            onSaveInvestmentAccount = { existingId, name, provider, instrument, note ->
                                viewModel.saveInvestmentAccount(existingId, name, provider, instrument, note)
                            },
                            onDeleteInvestmentAccount = { viewModel.deleteInvestmentAccount(it) },
                            onRecordInvestmentTransaction = { invId, walletId, kind, amt, fee, dateDay, note ->
                                viewModel.recordInvestmentTransaction(invId, walletId, kind, amt, fee, dateDay, note)
                            },
                            onDeleteInvestmentTransaction = { viewModel.deleteInvestmentTransaction(it) },
                            onRecordInvestmentValuation = { invId, valAmt, dateDay, sourceNote ->
                                viewModel.recordInvestmentValuation(invId, valAmt, dateDay, sourceNote)
                            },
                            onDismissCloudMessages = { viewModel.dismissCloudMessages() },
                            onRetrySync = { viewModel.manualSyncNow() }
                        )
                    }

                    composable(ROUTE_ZAKAT) {
                        ZakatScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onToggleDemoMode = { viewModel.setDemoMode(it) },
                            onUpdateZakatConfig = { viewModel.updateZakatConfig(it) },
                            onRecordZakatPayment = { amt, walletId, dateDay, note ->
                                viewModel.recordZakatPayment(amt, walletId, dateDay, note)
                            },
                            onDismissCloudMessages = { viewModel.dismissCloudMessages() }
                        )
                    }

                    composable(ROUTE_KELUARGA) {
                        KeluargaScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onSelectFamily = { viewModel.selectFamily(it) },
                            onCreateFamily = { viewModel.createFamily(it) },
                            onInviteMember = { family, email -> viewModel.inviteFamilyMember(family, email) },
                            onAcceptInvitation = { viewModel.acceptInvitation(it) },
                            onDeclineInvitation = { viewModel.declineInvitation(it) },
                            onRevokeMember = { family, targetUid -> viewModel.revokeMemberAccess(family, targetUid) },
                            onRevokeInvitation = { viewModel.revokePendingInvitation(it) },
                            onLeaveFamily = { viewModel.leaveFamily(it) },
                            onShareTransaction = { family, tx -> viewModel.shareTransactionToFamily(family, tx) },
                            onDeleteSharedRecord = { famId, recId -> viewModel.deleteSharedRecord(famId, recId) },
                            onDismissMessages = { viewModel.dismissCloudMessages() },
                            onSwitchToAuthScreen = onSwitchToAuthScreen,
                            onRetrySync = { viewModel.manualSyncNow() },
                            onOpenSyncCenter = { showSyncCenterSheet = true }
                        )
                    }

                    composable(ROUTE_ANALISIS) {
                        AnalisisScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onToggleDemoMode = { viewModel.setDemoMode(it) },
                            onSelectFilter = { viewModel.selectTimeFilter(it) },
                            onApplyCustomRange = { start, end -> viewModel.setCustomDateRange(start, end) },
                            onOpenTransaction = { tx -> openAddTransaction(tx.type, tx.id) },
                            onDismissCloudMessages = { viewModel.dismissCloudMessages() },
                            onRetrySync = { viewModel.manualSyncNow() }
                        )
                    }

                    composable(ROUTE_LAPORAN) {
                        LaporanScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onToggleDemoMode = { viewModel.setDemoMode(it) },
                            onSelectFilter = { viewModel.selectTimeFilter(it) },
                            onApplyCustomRange = { start, end -> viewModel.setCustomDateRange(start, end) },
                            onGoogleSheetsAuthorized = { token -> viewModel.onGoogleSheetsAuthorized(token) },
                            onDisconnectGoogleSheets = { viewModel.disconnectGoogleSheets() },
                            onExportToGoogleSheets = { viewModel.exportReportToGoogleSheets() },
                            onSetGoogleSheetsBusy = { busy -> viewModel.setGoogleSheetsBusy(busy) },
                            onReportFeedback = { msg, isErr -> viewModel.setReportFeedback(msg, isErr) },
                            onDismissMessages = { viewModel.dismissReportMessages() }
                        )
                    }

                    composable(ROUTE_UTANG) {
                        UtangScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onToggleDemoMode = { viewModel.setDemoMode(it) },
                            onSaveDebt = { existingId, kind, party, principal, dueDay, schedule, note, priority, interestPct, penaltyRupiah, minPayRupiah, srcWalletId, deductOnCreate ->
                                viewModel.saveDebt(
                                    existingId = existingId,
                                    kind = kind,
                                    partyName = party,
                                    initialPrincipalRupiah = principal,
                                    dueDateEpochDay = dueDay,
                                    scheduleLabel = schedule,
                                    note = note,
                                    priority = priority,
                                    monthlyInterestPercent = interestPct,
                                    latePenaltyRupiah = penaltyRupiah,
                                    minimumPaymentRupiah = minPayRupiah,
                                    sourceWalletId = srcWalletId,
                                    deductFromWalletOnCreate = deductOnCreate
                                )
                            },
                            onRecordPayment = { debtId, amt, paidDay, note, alsoRecordTx, accountId, interestOrFee ->
                                viewModel.recordDebtPayment(
                                    debtId = debtId,
                                    amountRupiah = amt,
                                    paidDateEpochDay = paidDay,
                                    note = note,
                                    alsoRecordTransaction = alsoRecordTx,
                                    accountId = accountId,
                                    interestOrFeeRupiah = interestOrFee
                                )
                            },
                            onDeleteDebt = { viewModel.deleteDebt(it) },
                            onDismissCloudMessages = { viewModel.dismissCloudMessages() },
                            onRetrySync = { viewModel.manualSyncNow() },
                            onOpenSyncCenter = { showSyncCenterSheet = true }
                        )
                    }

                    composable(ROUTE_BELANJA) {
                        BelanjaScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onToggleDemoMode = { viewModel.setDemoMode(it) },
                            onSelectPeriod = { viewModel.selectShoppingPeriod(it) },
                            onSaveShoppingItem = { existingId, name, qty, price, catId, period ->
                                viewModel.saveShoppingItem(existingId, name, qty, price, catId, period)
                            },
                            onTogglePurchased = { viewModel.toggleShoppingPurchased(it) },
                            onDeleteShoppingItem = { viewModel.deleteShoppingItem(it) },
                            onConvertToExpense = { items, accountId, dateDay ->
                                viewModel.convertShoppingItemsToExpense(items, accountId, dateDay)
                            },
                            onDismissCloudMessages = { viewModel.dismissCloudMessages() },
                            onRetrySync = { viewModel.manualSyncNow() },
                            onOpenSyncCenter = { showSyncCenterSheet = true }
                        )
                    }

                    composable(
                        route = "$ROUTE_ADD_TRANSACTION?type={type}&txId={txId}",
                        arguments = listOf(
                            navArgument("type") {
                                type = NavType.StringType
                                defaultValue = TransactionType.EXPENSE.name
                            },
                            navArgument("txId") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) { backStackEntry ->
                        val typeArg = backStackEntry.arguments?.getString("type")
                        val txIdArg = backStackEntry.arguments?.getString("txId")
                        val existingTx = txIdArg?.let { viewModel.findTransactionById(it) }
                        val initialType = existingTx?.type ?: runCatching {
                            TransactionType.valueOf(typeArg ?: TransactionType.EXPENSE.name)
                        }.getOrDefault(TransactionType.EXPENSE)

                        AddTransactionScreen(
                            initialType = initialType,
                            existingTransaction = existingTx,
                            isDemoMode = uiState.isDemoMode,
                            isOfflineMode = uiState.isOfflineMode,
                            isDeviceOnline = uiState.isDeviceOnline,
                            categories = uiState.categories,
                            accounts = uiState.accounts,
                            wallets = uiState.wallets,
                            walletBalances = uiState.walletBalances,
                            defaultWalletId = uiState.defaultWalletId,
                            selectedAlternativeWalletEvent = uiState.selectedAlternativeWalletEvent,
                            focusAmountInputNonce = uiState.focusAmountInputNonce,
                            debts = uiState.debtSummaries.map { it.debt },
                            onOpenCategories = { navController.navigate(ROUTE_KATEGORI) },
                            onBack = { navController.popBackStack() },
                            onSaveTransaction = { existingId, type, amount, categoryId, accountId, dateEpochDay, note, isRecurring, freq, linkedDebtId, createDebtFromLoan, loanPartyName, loanDueDateEpochDay, loanPriority, clientTransactionId ->
                                viewModel.saveTransaction(
                                    existingId = existingId,
                                    type = type,
                                    amountRupiah = amount,
                                    categoryId = categoryId,
                                    accountId = accountId,
                                    dateEpochDay = dateEpochDay,
                                    note = note,
                                    isRecurring = isRecurring,
                                    recurrenceFrequency = freq,
                                    linkedDebtId = linkedDebtId,
                                    createDebtFromLoan = createDebtFromLoan,
                                    loanPartyName = loanPartyName,
                                    loanDueDateEpochDay = loanDueDateEpochDay,
                                    loanPriority = loanPriority,
                                    clientTransactionId = clientTransactionId
                                )
                            },
                            onDeleteTransaction = if (existingTx != null) {
                                { id ->
                                    viewModel.deleteTransaction(id)
                                    navController.popBackStack()
                                }
                            } else null
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Dasbor Cloud")
@Composable
fun DasborLightPreview() {
    TemanBudgetinTheme(darkTheme = false) {
        DasborScreen(
            uiState = MainUiState(isLoading = false, isDemoMode = false),
            isDarkTheme = false,
            onToggleTheme = {},
            onRefresh = {},
            onToggleDemoMode = {},
            onSelectFilter = {},
            onApplyCustomRange = { _, _ -> },
            onAddTransactionClick = {},
            onApproveRecurring = {},
            onSkipRecurring = {},
            onSeeAllBudgets = {},
            onSeeAllGoals = {},
            onOpenDebts = {},
            onOpenShopping = {},
            onOpenAnalysis = {},
            onOpenTransaction = {}
        )
    }
}

@Preview(showBackground = true, name = "Dasbor Mode Demo Gelap")
@Composable
fun DasborDarkPreview() {
    TemanBudgetinTheme(darkTheme = true) {
        DasborScreen(
            uiState = MainUiState(
                isLoading = false,
                isDemoMode = true,
                transactions = SampleFinanceData.createDemoTransactions(),
                budgets = SampleFinanceData.demoBudgets
            ),
            isDarkTheme = true,
            onToggleTheme = {},
            onRefresh = {},
            onToggleDemoMode = {},
            onSelectFilter = {},
            onApplyCustomRange = { _, _ -> },
            onAddTransactionClick = {},
            onApproveRecurring = {},
            onSkipRecurring = {},
            onSeeAllBudgets = {},
            onSeeAllGoals = {},
            onOpenDebts = {},
            onOpenShopping = {},
            onOpenAnalysis = {},
            onOpenTransaction = {}
        )
    }
}
