package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.backup.BackupManager
import com.example.backup.BackupSnapshotData
import com.example.calculation.DateUtils
import com.example.calculation.DebtRecommendationCalculator
import com.example.calculation.FinanceCalculator
import com.example.calculation.OutgoingBalanceCheckResult
import com.example.calculation.ReportBuilder
import com.example.calculation.RuleAnalysisCalculator
import com.example.calculation.TransactionResetHelper
import com.example.calculation.TransactionValidator
import com.example.calculation.WalletBalanceValidator
import com.example.calculation.ZakatCalculator
import com.example.data.SampleFinanceData
import com.example.data.local.AppPreferences
import com.example.data.local.DebtMetadataEntity
import com.example.data.local.FinanceRepository
import com.example.data.local.LocalAccountProfileEntity
import com.example.data.local.SyncEntityType
import com.example.data.local.SyncMetadataEntity
import com.example.data.local.SyncRecordStatus
import com.example.data.local.TransactionMetadataEntity
import com.example.data.remote.CloudFinanceGateway
import com.example.data.remote.EmailAndAccountAuthHelper
import com.example.data.remote.FirestoreFinanceRepository
import com.example.data.remote.extractFriendlyFirestoreError
import com.example.export.GoogleSheetExportResult
import com.example.export.GoogleSheetsExporter
import com.example.model.Account
import com.example.model.AccountBalanceItem
import com.example.model.AssetItem
import com.example.model.AuthMethodType
import com.example.model.BackupPayloadSummary
import com.example.model.BackupRestoreMode
import com.example.model.BudgetItem
import com.example.model.Category
import com.example.model.CategoryClassification
import com.example.model.CategoryIncomeRole
import com.example.model.CurrencyOption
import com.example.model.DashboardFilterCriteria
import com.example.model.DashboardSummary
import com.example.model.DateRange
import com.example.model.DebtItem
import com.example.model.DebtKind
import com.example.model.DebtPayment
import com.example.model.DebtPriority
import com.example.model.DebtRecommendationReport
import com.example.model.DebtSummaryItem
import com.example.model.EssentialFilter
import com.example.model.FamilyGroup
import com.example.model.FamilyInvitation
import com.example.model.FinancialReport
import com.example.model.GoalAllocation
import com.example.model.GoalContribution
import com.example.model.GoalItem
import com.example.model.GoalSummaryItem
import com.example.model.GoalUsage
import com.example.model.InsufficientFundsDetails
import com.example.model.InvestmentAccount
import com.example.model.InvestmentAccountSummary
import com.example.model.InvestmentTransaction
import com.example.model.InvestmentTransactionKind
import com.example.model.InvestmentValuation
import com.example.model.LocalDataMergeSummary
import com.example.model.NotificationDigestFrequency
import com.example.model.RecurrenceFrequency
import com.example.model.RecurringDueProposal
import com.example.model.ResetLogItem
import com.example.model.ResetTransactionPreview
import com.example.model.RuleAnalysisReport
import com.example.model.SharedFamilyRecord
import com.example.model.ShoppingItem
import com.example.model.ShoppingPeriod
import com.example.model.SpendingNotificationAlert
import com.example.model.SyncConflictAction
import com.example.model.SyncConflictItem
import com.example.model.SyncEntityStatusItem
import com.example.model.SyncStateStatus
import com.example.model.ThemePreference
import com.example.model.TimeFilter
import com.example.model.Transaction
import com.example.model.TransactionNature
import com.example.model.TransactionResetScope
import com.example.model.TransactionType
import com.example.notifications.SpendingNotificationManager
import com.example.model.UnallocatedSummary
import com.example.model.UserProfileState
import com.example.model.Wallet
import com.example.model.WalletBalanceBlockReason
import com.example.model.WalletBalanceItem
import com.example.model.WalletReconciliationLog
import com.example.model.WalletTransfer
import com.example.model.WalletType
import com.example.model.ZakatConfig
import com.example.model.ZakatSummary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class MainUiState(
    val isLoading: Boolean = true,
    val isDemoMode: Boolean = false,
    val currentUserId: String = "",
    val currentUserDisplayName: String = "",
    val currentUserEmail: String? = null,
    val cloudErrorMessage: String? = null,
    val cloudStatusMessage: String? = null,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val selectedFilter: TimeFilter = TimeFilter.MONTHLY,
    val customRange: DateRange = DateRange(
        startEpochDay = DateUtils.todayEpochDay() - 14L,
        endEpochDay = DateUtils.todayEpochDay()
    ),
    val referenceDay: Long = DateUtils.todayEpochDay(),
    val accounts: List<Account> = SampleFinanceData.localAccounts,
    val categories: List<Category> = SampleFinanceData.defaultCategories,
    val transactions: List<Transaction> = emptyList(),
    val budgets: List<BudgetItem> = emptyList(),
    val debtSummaries: List<DebtSummaryItem> = emptyList(),
    val goalSummaries: List<GoalSummaryItem> = emptyList(),
    val goalContributions: List<GoalContribution> = emptyList(),
    val shoppingItems: List<ShoppingItem> = emptyList(),
    val assets: List<AssetItem> = emptyList(),
    val resetLogs: List<ResetLogItem> = emptyList(),
    val lastUndoableResetLog: ResetLogItem? = null,
    val debtRecommendationReport: DebtRecommendationReport = DebtRecommendationCalculator.buildRecommendations(
        debtSummaries = emptyList(),
        transactions = emptyList(),
        categories = SampleFinanceData.defaultCategories,
        referenceDay = DateUtils.todayEpochDay()
    ),
    val selectedShoppingPeriod: ShoppingPeriod = ShoppingPeriod.DAILY,
    val transactionSearchQuery: String = "",
    val transactionTypeFilter: TransactionType? = null,
    val transactionWalletIdFilter: String? = null,
    val transactionCategoryIdFilter: String? = null,
    val transactionEssentialFilter: EssentialFilter = EssentialFilter.ALL,
    val dashboardWalletIdFilter: String? = null,
    val dashboardCategoryIdsFilter: Set<String> = emptySet(),
    val dashboardTypeFilter: TransactionType? = null,
    val dashboardEssentialFilter: EssentialFilter = EssentialFilter.ALL,
    val onboardingDismissed: Boolean = false,
    val spendingAlerts: List<SpendingNotificationAlert> = emptyList(),
    val topPriorityAlert: SpendingNotificationAlert? = null,
    val dueRecurringProposals: List<RecurringDueProposal> = emptyList(),
    val families: List<FamilyGroup> = emptyList(),
    val selectedFamilyId: String? = null,
    val incomingInvitations: List<FamilyInvitation> = emptyList(),
    val sentInvitations: List<FamilyInvitation> = emptyList(),
    val sharedFamilyRecords: List<SharedFamilyRecord> = emptyList(),
    val dashboardSummary: DashboardSummary = FinanceCalculator.calculateDashboardSummary(
        transactions = emptyList(),
        categories = SampleFinanceData.defaultCategories,
        budgets = emptyList(),
        goals = emptyList(),
        filter = TimeFilter.MONTHLY,
        customRange = DateRange(DateUtils.todayEpochDay() - 14L, DateUtils.todayEpochDay()),
        referenceDay = DateUtils.todayEpochDay()
    ),
    val accountBalances: List<AccountBalanceItem> = FinanceCalculator.calculateAccountBalances(
        accounts = SampleFinanceData.localAccounts,
        transactions = emptyList()
    ),
    val ruleAnalysisReport: RuleAnalysisReport = RuleAnalysisCalculator.analyze(
        transactions = emptyList(),
        categories = SampleFinanceData.defaultCategories,
        budgets = emptyList(),
        debts = emptyList(),
        debtPayments = emptyList(),
        filter = TimeFilter.MONTHLY,
        customRange = DateRange(DateUtils.todayEpochDay() - 14L, DateUtils.todayEpochDay()),
        referenceDay = DateUtils.todayEpochDay()
    ),
    val financialReport: FinancialReport = ReportBuilder.buildReport(
        transactions = emptyList(),
        categories = SampleFinanceData.defaultCategories,
        accounts = SampleFinanceData.localAccounts,
        budgets = emptyList(),
        filter = TimeFilter.MONTHLY,
        customRange = DateRange(DateUtils.todayEpochDay() - 14L, DateUtils.todayEpochDay()),
        referenceDay = DateUtils.todayEpochDay(),
        isDemoMode = false
    ),
    val isGoogleSheetsConnected: Boolean = false,
    val isGoogleSheetsBusy: Boolean = false,
    val lastExportedSheet: GoogleSheetExportResult? = null,
    val reportMessage: String? = null,
    val reportErrorMessage: String? = null,
    val isOfflineMode: Boolean = false,
    val isDeviceOnline: Boolean = true,
    val isSyncingNow: Boolean = false,
    val userProfile: UserProfileState = UserProfileState(),
    val pendingLocalMergeSummary: LocalDataMergeSummary? = null,
    val syncConflicts: List<SyncConflictItem> = emptyList(),
    val syncStatusItems: List<SyncEntityStatusItem> = emptyList(),
    val wallets: List<Wallet> = SampleFinanceData.defaultBuiltInWallets(),
    val defaultWalletId: String? = null,
    val walletTransfers: List<WalletTransfer> = emptyList(),
    val walletBalances: List<WalletBalanceItem> = FinanceCalculator.calculateWalletBalances(
        wallets = SampleFinanceData.defaultBuiltInWallets(),
        transactions = emptyList(),
        transfers = emptyList()
    ),
    val unallocatedSummary: UnallocatedSummary = UnallocatedSummary(),
    val unallocatedTransactions: List<Transaction> = emptyList(),
    val goalAllocations: List<GoalAllocation> = emptyList(),
    val goalUsages: List<GoalUsage> = emptyList(),
    val walletReconciliations: List<WalletReconciliationLog> = emptyList(),
    val zakatConfig: ZakatConfig = ZakatConfig(),
    val zakatSummary: ZakatSummary = ZakatCalculator.calculate(
        config = ZakatConfig(),
        transactions = emptyList(),
        categories = SampleFinanceData.defaultCategories,
        referenceDay = DateUtils.todayEpochDay()
    ),
    val investmentAccounts: List<InvestmentAccount> = emptyList(),
    val investmentTransactions: List<InvestmentTransaction> = emptyList(),
    val investmentValuations: List<InvestmentValuation> = emptyList(),
    val investmentSummaries: List<InvestmentAccountSummary> = emptyList(),
    val lockedGoalAllocationIds: Set<String> = emptySet(),
    val insufficientFundsPrompt: InsufficientFundsDetails? = null,
    val hasBalanceSyncConflict: Boolean = false,
    val pendingWalletTransferToId: String? = null,
    val selectedAlternativeWalletEvent: Pair<Long, String>? = null,
    val focusAmountInputNonce: Long = 0L
)

private data class UiControlState(
    val isLoading: Boolean = true,
    val isDemoMode: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val currencyOption: CurrencyOption = CurrencyOption.IDR,
    val notificationsEnabled: Boolean = true,
    val dueDebtReminderEnabled: Boolean = true,
    val recurringReminderEnabled: Boolean = true,
    val notificationDigestFrequency: NotificationDigestFrequency = NotificationDigestFrequency.DAILY,
    val spendingAlertThresholdRupiah: Long = 0L,
    val budgetAlertEnabled: Boolean = true,
    val nonEssentialSurgeAlertEnabled: Boolean = true,
    val onboardingDismissed: Boolean = false,
    val localDisplayNameOverride: String? = null,
    val localAvatarPhotoUri: String? = null,
    val isDeviceOnline: Boolean = true,
    val hasCompletedInitialCloudCheck: Boolean = false,
    val isSyncingNow: Boolean = false,
    val syncFailureReasons: Map<String, String> = emptyMap(),
    val lastSafetyBackupLabel: String? = null,
    val pendingLocalMergeSummary: LocalDataMergeSummary? = null,
    val conflicts: Map<String, ConflictPayloadPair> = emptyMap(),
    val selectedFilter: TimeFilter = TimeFilter.MONTHLY,
    val customRange: DateRange = DateRange(
        startEpochDay = DateUtils.todayEpochDay() - 14L,
        endEpochDay = DateUtils.todayEpochDay()
    ),
    val referenceDay: Long = DateUtils.todayEpochDay(),
    val dashboardWalletIdFilter: String? = null,
    val dashboardCategoryIdsFilter: Set<String> = emptySet(),
    val dashboardTypeFilter: TransactionType? = null,
    val dashboardEssentialFilter: EssentialFilter = EssentialFilter.ALL,
    val transactionSearchQuery: String = "",
    val transactionTypeFilter: TransactionType? = null,
    val transactionWalletIdFilter: String? = null,
    val transactionCategoryIdFilter: String? = null,
    val transactionEssentialFilter: EssentialFilter = EssentialFilter.ALL,
    val selectedShoppingPeriod: ShoppingPeriod = ShoppingPeriod.DAILY,
    val cloudErrorMessage: String? = null,
    val cloudStatusMessage: String? = null,
    val lastUndoableResetLogId: String? = null,
    val isGoogleSheetsConnected: Boolean = false,
    val isGoogleSheetsBusy: Boolean = false,
    val lastExportedSheet: GoogleSheetExportResult? = null,
    val reportMessage: String? = null,
    val reportErrorMessage: String? = null,
    val defaultWalletId: String? = null,
    val lockedGoalAllocationIds: Set<String> = emptySet(),
    val insufficientFundsPrompt: InsufficientFundsDetails? = null,
    val pendingWalletTransferToId: String? = null,
    val selectedAlternativeWalletEvent: Pair<Long, String>? = null,
    val focusAmountInputNonce: Long = 0L
)

private data class FinanceDataBundle(
    val transactions: List<Transaction> = emptyList(),
    val budgets: List<BudgetItem> = emptyList(),
    val debts: List<DebtItem> = emptyList(),
    val debtPayments: List<DebtPayment> = emptyList(),
    val goals: List<GoalItem> = emptyList(),
    val goalContributions: List<GoalContribution> = emptyList(),
    val shoppingItems: List<ShoppingItem> = emptyList(),
    val categories: List<Category> = SampleFinanceData.defaultCategories,
    val assets: List<AssetItem> = emptyList(),
    val resetLogs: List<ResetLogItem> = emptyList(),
    val wallets: List<Wallet> = SampleFinanceData.defaultBuiltInWallets(),
    val walletTransfers: List<WalletTransfer> = emptyList(),
    val goalAllocations: List<GoalAllocation> = emptyList(),
    val goalUsages: List<GoalUsage> = emptyList(),
    val walletReconciliations: List<WalletReconciliationLog> = emptyList(),
    val zakatConfig: ZakatConfig = ZakatConfig(),
    val investmentAccounts: List<InvestmentAccount> = emptyList(),
    val investmentTransactions: List<InvestmentTransaction> = emptyList(),
    val investmentValuations: List<InvestmentValuation> = emptyList()
)

private data class LocalEnrichmentBundle(
    val categories: List<Category> = SampleFinanceData.defaultCategories,
    val txMeta: Map<String, TransactionMetadataEntity> = emptyMap(),
    val debtMeta: Map<String, DebtMetadataEntity> = emptyMap(),
    val assets: List<AssetItem> = emptyList(),
    val resetLogs: List<ResetLogItem> = emptyList(),
    val wallets: List<Wallet> = SampleFinanceData.defaultBuiltInWallets(),
    val walletTransfers: List<WalletTransfer> = emptyList()
)

private data class LocalV6Bundle(
    val goalAllocations: List<GoalAllocation> = emptyList(),
    val goalUsages: List<GoalUsage> = emptyList(),
    val walletReconciliations: List<WalletReconciliationLog> = emptyList(),
    val zakatConfig: ZakatConfig = ZakatConfig(),
    val investmentAccounts: List<InvestmentAccount> = emptyList(),
    val investmentTransactions: List<InvestmentTransaction> = emptyList(),
    val investmentValuations: List<InvestmentValuation> = emptyList()
)

private data class LocalFullBundle(
    val core: FinanceDataBundle = FinanceDataBundle(),
    val enrich: LocalEnrichmentBundle = LocalEnrichmentBundle(),
    val syncMetaList: List<SyncMetadataEntity> = emptyList(),
    val localProfile: LocalAccountProfileEntity? = null,
    val v6: LocalV6Bundle = LocalV6Bundle()
)

private data class FamilyAndProfileBundle(
    val families: List<FamilyGroup> = emptyList(),
    val selectedFamilyId: String? = null,
    val incomingInvitations: List<FamilyInvitation> = emptyList(),
    val sentInvitations: List<FamilyInvitation> = emptyList(),
    val sharedRecords: List<SharedFamilyRecord> = emptyList(),
    val cloudProfile: FirestoreFinanceRepository.CloudUserProfileData? = null
)

private const val SYNC_STATUS_PENDING_DELETE = SyncRecordStatus.PENDING_DELETE

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val firestoreRepository: CloudFinanceGateway,
    private val appPreferences: AppPreferences,
    private val currentUserId: String,
    private val currentUserDisplayName: String,
    private val currentUserEmail: String?,
    private val localRepository: FinanceRepository? = null,
    private val isOfflineMode: Boolean = false,
    initialOnlineState: Boolean = true,
    private val saveSafetyBackup: ((rawJson: String, prefix: String) -> Result<String>)? = null
) : ViewModel() {

    private val effectiveProfileId: String = if (isOfflineMode) "local" else currentUserId

    private val controlState = MutableStateFlow(
        UiControlState(
            isLoading = true,
            isDemoMode = appPreferences.isDemoMode(),
            themePreference = appPreferences.getThemePreference(),
            currencyOption = appPreferences.getCurrencyOption(),
            notificationsEnabled = appPreferences.areNotificationsEnabled(),
            dueDebtReminderEnabled = appPreferences.isDueDebtReminderEnabled(),
            recurringReminderEnabled = appPreferences.isRecurringReminderEnabled(),
            notificationDigestFrequency = appPreferences.getNotificationDigestFrequency(),
            spendingAlertThresholdRupiah = appPreferences.getSpendingAlertThresholdRupiah(),
            budgetAlertEnabled = appPreferences.isBudgetAlertEnabled(),
            nonEssentialSurgeAlertEnabled = appPreferences.isNonEssentialSurgeAlertEnabled(),
            onboardingDismissed = appPreferences.isOnboardingDismissed(),
            localDisplayNameOverride = if (isOfflineMode) appPreferences.getLocalDisplayName() else null,
            localAvatarPhotoUri = appPreferences.getAvatarPhotoUri(),
            isDeviceOnline = initialOnlineState && !isOfflineMode,
            hasCompletedInitialCloudCheck = isOfflineMode,
            defaultWalletId = appPreferences.getDefaultWalletId(),
            lockedGoalAllocationIds = appPreferences.getLockedGoalAllocationIds()
        )
    )

    private enum class ReservationKind { TX, TRANSFER, INVEST }

    private data class PendingOutgoingReservation(
        val dedupKey: String?,
        val walletId: String,
        val totalDebitRupiah: Long,
        val kind: ReservationKind,
        val primaryId: String,
        val expectedTxAmount: Long? = null,
        val feeTxId: String? = null,
        val expiresAtMillis: Long
    )

    private val selectedFamilyIdFlow = MutableStateFlow<String?>(null)
    private val demoBundle = MutableStateFlow(createInitialDemoBundle(DateUtils.todayEpochDay()))
    private val recentlySyncedTxOverrides = MutableStateFlow<Map<String, Transaction>>(emptyMap())
    private val inFlightTransactionSaveIds = mutableSetOf<String>()
    private val transactionSaveLock = Any()
    private val pendingOutgoingLock = Any()
    private val pendingOutgoingReservations = mutableListOf<PendingOutgoingReservation>()
    private var sheetsAccessToken: String? = null

    private fun isCloudTransactionUpToDate(cloudTx: Transaction, overrideTx: Transaction): Boolean {
        return cloudTx.id == overrideTx.id &&
            cloudTx.type == overrideTx.type &&
            cloudTx.amountRupiah == overrideTx.amountRupiah &&
            cloudTx.categoryId == overrideTx.categoryId &&
            cloudTx.accountId == overrideTx.accountId &&
            cloudTx.dateEpochDay == overrideTx.dateEpochDay &&
            cloudTx.note == overrideTx.note &&
            cloudTx.isRecurring == overrideTx.isRecurring &&
            cloudTx.recurrenceFrequency == overrideTx.recurrenceFrequency &&
            cloudTx.nextDueEpochDay == overrideTx.nextDueEpochDay
    }

    private fun <T> Flow<T>.toSafeCloudFlow(fallback: T, errorMessage: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            controlState.update {
                it.copy(
                    isLoading = false,
                    hasCompletedInitialCloudCheck = true,
                    cloudErrorMessage = extractFriendlyFirestoreError(rootError, errorMessage)
                )
            }
            emit(fallback)
        }

    private val cloudPrivateBundleFlow: Flow<FinanceDataBundle> = if (isOfflineMode) {
        flowOf(FinanceDataBundle())
    } else {
        combine(
            combine(
                firestoreRepository.observeTransactions(currentUserId)
                    .toSafeCloudFlow(emptyList(), "Gagal memuat transaksi dari Firestore."),
                firestoreRepository.observeBudgets(currentUserId)
                    .toSafeCloudFlow(emptyList(), "Gagal memuat anggaran dari Firestore.")
            ) { txs, buds -> txs to buds },
            combine(
                firestoreRepository.observeDebts(currentUserId)
                    .toSafeCloudFlow(emptyList(), "Gagal memuat daftar utang dari Firestore."),
                firestoreRepository.observeDebtPayments(currentUserId)
                    .toSafeCloudFlow(emptyList(), "Gagal memuat pembayaran utang dari Firestore.")
            ) { debts, pays -> debts to pays },
            combine(
                firestoreRepository.observeGoals(currentUserId)
                    .toSafeCloudFlow(emptyList(), "Gagal memuat target dana dari Firestore."),
                firestoreRepository.observeGoalContributions(currentUserId)
                    .toSafeCloudFlow(emptyList(), "Gagal memuat setoran target dari Firestore.")
            ) { goals, contribs -> goals to contribs },
            firestoreRepository.observeShoppingItems(currentUserId)
                .toSafeCloudFlow(emptyList(), "Gagal memuat daftar belanja dari Firestore.")
        ) { (txs, buds), (debts, pays), (goals, contribs), shopping ->
            FinanceDataBundle(
                transactions = txs,
                budgets = buds,
                debts = debts,
                debtPayments = pays,
                goals = goals,
                goalContributions = contribs,
                shoppingItems = shopping
            )
        }.onEach { cloudData ->
            if (!controlState.value.hasCompletedInitialCloudCheck) {
                controlState.update { it.copy(hasCompletedInitialCloudCheck = true) }
            }
            if (recentlySyncedTxOverrides.value.isNotEmpty()) {
                recentlySyncedTxOverrides.update { current ->
                    current.filterNot { (_, ovTx) ->
                        cloudData.transactions.any { isCloudTransactionUpToDate(it, ovTx) }
                    }
                }
            }
        }
    }

    private val cloudWithOverridesFlow: Flow<Pair<FinanceDataBundle, Map<String, Transaction>>> = combine(
        cloudPrivateBundleFlow,
        recentlySyncedTxOverrides
    ) { cloudData, overrides ->
        cloudData to overrides
    }

    private val localEnrichmentFlow: Flow<LocalEnrichmentBundle> = if (localRepository == null) {
        flowOf(LocalEnrichmentBundle())
    } else {
        combine(
            combine(localRepository.localCategories, localRepository.localTransactionMetadataMap) { cats, txMeta -> cats to txMeta },
            localRepository.localDebtMetadataMap,
            localRepository.localAssets,
            localRepository.localResetLogs,
            combine(localRepository.localWallets, localRepository.localWalletTransfers) { wallets, transfers -> wallets to transfers }
        ) { (cats, txMeta), debtMeta, assets, logs, (wallets, transfers) ->
            LocalEnrichmentBundle(
                categories = cats,
                txMeta = txMeta,
                debtMeta = debtMeta,
                assets = assets,
                resetLogs = logs,
                wallets = wallets,
                walletTransfers = transfers
            )
        }
    }

    private val localV6Flow: Flow<LocalV6Bundle> = if (localRepository == null) {
        flowOf(LocalV6Bundle())
    } else {
        combine(
            combine(localRepository.localGoalAllocations, localRepository.localGoalUsages) { allocs, usages -> allocs to usages },
            localRepository.localWalletReconciliations,
            localRepository.localZakatConfig,
            combine(
                localRepository.localInvestmentAccounts,
                localRepository.localInvestmentTransactions,
                localRepository.localInvestmentValuations
            ) { accs, txs, vals -> Triple(accs, txs, vals) }
        ) { (allocs, usages), reconciliations, zakatCfg, (invAccs, invTxs, invVals) ->
            LocalV6Bundle(
                goalAllocations = allocs,
                goalUsages = usages,
                walletReconciliations = reconciliations,
                zakatConfig = zakatCfg,
                investmentAccounts = invAccs,
                investmentTransactions = invTxs,
                investmentValuations = invVals
            )
        }
    }

    private val localFullBundleFlow: Flow<LocalFullBundle> = if (localRepository == null) {
        flowOf(LocalFullBundle())
    } else {
        val coreFlow = combine(
            combine(localRepository.localTransactions, localRepository.localBudgets) { txs, buds -> txs to buds },
            combine(localRepository.localDebts, localRepository.localDebtPayments) { debts, pays -> debts to pays },
            combine(localRepository.localGoals, localRepository.localGoalContributions) { goals, contribs -> goals to contribs },
            localRepository.localShoppingItems
        ) { (txs, buds), (debts, pays), (goals, contribs), shopping ->
            FinanceDataBundle(
                transactions = txs,
                budgets = buds,
                debts = debts,
                debtPayments = pays,
                goals = goals,
                goalContributions = contribs,
                shoppingItems = shopping
            )
        }
        combine(
            coreFlow,
            localEnrichmentFlow,
            localRepository.syncMetadataList,
            localRepository.observeLocalProfile(effectiveProfileId),
            localV6Flow
        ) { core, enrich, syncMeta, profile, v6 ->
            LocalFullBundle(
                core = core,
                enrich = enrich,
                syncMetaList = syncMeta,
                localProfile = profile,
                v6 = v6
            )
        }
    }

    private val familiesFlow = if (isOfflineMode) {
        flowOf(emptyList())
    } else {
        firestoreRepository.observeFamilies(currentUserId)
            .toSafeCloudFlow(emptyList(), "Gagal memuat ruang keluarga.")
    }

    private val effectiveFamilyFlow = combine(familiesFlow, selectedFamilyIdFlow) { families, selectedId ->
        val effective = families.firstOrNull { it.id == selectedId } ?: families.firstOrNull()
        families to effective?.id
    }

    private val sharedRecordsFlow = effectiveFamilyFlow
        .map { (_, effectiveId) -> effectiveId }
        .flatMapLatest { familyId ->
            if (isOfflineMode || familyId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                firestoreRepository.observeSharedRecords(familyId, currentUserId)
                    .toSafeCloudFlow(emptyList(), "Gagal memuat catatan keluarga yang dibagikan.")
            }
        }

    private val cloudProfileFlow = if (isOfflineMode) {
        flowOf(null)
    } else {
        firestoreRepository.observeUserProfile(currentUserId)
            .catch { emit(null) }
    }

    private val familyAndProfileBundleFlow = combine(
        effectiveFamilyFlow,
        if (isOfflineMode) flowOf(emptyList()) else firestoreRepository.observeIncomingInvitations(currentUserId, currentUserEmail)
            .toSafeCloudFlow(emptyList(), "Gagal memuat undangan keluarga masuk."),
        if (isOfflineMode) flowOf(emptyList()) else firestoreRepository.observeSentInvitations(currentUserId)
            .toSafeCloudFlow(emptyList(), "Gagal memuat undangan terkirim."),
        sharedRecordsFlow,
        cloudProfileFlow
    ) { (families, effectiveId), incoming, sent, shared, cloudProfile ->
        FamilyAndProfileBundle(
            families = families,
            selectedFamilyId = effectiveId,
            incomingInvitations = incoming,
            sentInvitations = sent,
            sharedRecords = shared,
            cloudProfile = cloudProfile
        )
    }

    val uiState: StateFlow<MainUiState> = combine(
        controlState,
        cloudWithOverridesFlow,
        localFullBundleFlow,
        demoBundle,
        familyAndProfileBundleFlow
    ) { ctrl, (cloudData, txOverrides), localFull, demoData, familyBundle ->
        val localEnrich = localFull.enrich
        val syncMap = localFull.syncMetaList.associateBy { it.entityKey }

        val activeData = when {
            ctrl.isDemoMode -> demoData
            isOfflineMode -> {
                val localCore = localFull.core
                val offlineTxs = localCore.transactions
                    .filter { OfflineSyncHelper.isOwnedByLocalOrLegacy(SyncEntityType.TRANSACTION, it.id, syncMap) }
                    .map { tx ->
                        val meta = localEnrich.txMeta[tx.id]
                        if (meta != null) {
                            tx.copy(
                                nature = meta.toNature(),
                                linkedDebtId = meta.linkedDebtId,
                                linkedGoalId = meta.linkedGoalId,
                                linkedTransferId = meta.linkedTransferId
                            )
                        } else tx
                    }
                val offlineBudgets = localCore.budgets
                    .filter { OfflineSyncHelper.isOwnedByLocalOrLegacy(SyncEntityType.BUDGET, it.id, syncMap) }
                val offlineDebts = localCore.debts
                    .filter { OfflineSyncHelper.isOwnedByLocalOrLegacy(SyncEntityType.DEBT, it.id, syncMap) }
                    .map { debt ->
                        val meta = localEnrich.debtMeta[debt.id]
                        if (meta != null) {
                            debt.copy(
                                priority = meta.toPriority(),
                                monthlyInterestPercent = meta.monthlyInterestPercent,
                                latePenaltyRupiah = meta.latePenaltyRupiah,
                                minimumPaymentRupiah = meta.minimumPaymentRupiah,
                                sourceWalletId = meta.sourceWalletId,
                                disbursementTransactionId = meta.disbursementTxId
                            )
                        } else debt
                    }
                val offlineDebtIds = offlineDebts.map { it.id }.toSet()
                val offlinePayments = localCore.debtPayments.filter { it.debtId in offlineDebtIds }
                val offlineGoals = localCore.goals
                    .filter { OfflineSyncHelper.isOwnedByLocalOrLegacy(SyncEntityType.GOAL, it.id, syncMap) }
                val offlineGoalIds = offlineGoals.map { it.id }.toSet()
                val offlineContribs = localCore.goalContributions.filter { it.goalId in offlineGoalIds }
                val offlineShopping = localCore.shoppingItems
                    .filter { OfflineSyncHelper.isOwnedByLocalOrLegacy(SyncEntityType.SHOPPING_ITEM, it.id, syncMap) }
                val v6 = localFull.v6
                FinanceDataBundle(
                    transactions = offlineTxs,
                    budgets = offlineBudgets,
                    debts = offlineDebts,
                    debtPayments = offlinePayments,
                    goals = offlineGoals,
                    goalContributions = offlineContribs,
                    shoppingItems = offlineShopping,
                    categories = localEnrich.categories,
                    assets = localEnrich.assets,
                    resetLogs = localEnrich.resetLogs.filter { !it.isDemoLog },
                    wallets = localEnrich.wallets,
                    walletTransfers = localEnrich.walletTransfers,
                    goalAllocations = v6.goalAllocations,
                    goalUsages = v6.goalUsages,
                    walletReconciliations = v6.walletReconciliations,
                    zakatConfig = v6.zakatConfig,
                    investmentAccounts = v6.investmentAccounts,
                    investmentTransactions = v6.investmentTransactions,
                    investmentValuations = v6.investmentValuations
                )
            }
            else -> {
                fun isLocalWriteQueuedOrFailed(meta: SyncMetadataEntity?): Boolean {
                    return meta?.ownerProfileId == currentUserId &&
                        (meta.syncStatus == SyncRecordStatus.PENDING_SYNC || meta.syncStatus == SyncRecordStatus.FAILED)
                }

                val localTxAllocationMap = localFull.core.transactions.associate { it.id to it.isWalletAllocated }
                val pendingTxMap = localFull.core.transactions.filter {
                    isLocalWriteQueuedOrFailed(syncMap[SyncMetadataEntity.key(SyncEntityType.TRANSACTION, it.id)])
                }.associateBy { it.id }
                val pendingDeleteTxIds = syncMap.values
                    .filter {
                        it.entityType == SyncEntityType.TRANSACTION &&
                            it.ownerProfileId == currentUserId &&
                            it.syncStatus == SYNC_STATUS_PENDING_DELETE
                    }.map { it.entityId }.toSet()

                val syncedOverrides = txOverrides.filterKeys { it !in pendingDeleteTxIds }
                val baseTxs = cloudData.transactions
                    .filterNot { it.id in pendingDeleteTxIds }
                    .map { cloudTx -> pendingTxMap[cloudTx.id] ?: syncedOverrides[cloudTx.id] ?: cloudTx }
                val extraLocalTxs = (syncedOverrides + pendingTxMap).values
                    .filter { p -> baseTxs.none { it.id == p.id } }
                val mergedTxs = (extraLocalTxs + baseTxs)
                    .sortedByDescending { it.dateEpochDay }
                    .map { tx ->
                        val meta = localEnrich.txMeta[tx.id]
                        val isAllocated = localTxAllocationMap[tx.id]
                            ?: (tx.accountId.isNotBlank() && tx.accountId != "unallocated")
                        val withMeta = if (meta != null) {
                            tx.copy(
                                nature = meta.toNature(),
                                linkedDebtId = meta.linkedDebtId,
                                linkedGoalId = meta.linkedGoalId,
                                linkedTransferId = meta.linkedTransferId
                            )
                        } else tx
                        withMeta.copy(isWalletAllocated = isAllocated)
                    }

                val pendingBudgets = localFull.core.budgets.filter {
                    isLocalWriteQueuedOrFailed(syncMap[SyncMetadataEntity.key(SyncEntityType.BUDGET, it.id)])
                }.associateBy { it.id }
                val pendingDeleteBudgetIds = syncMap.values
                    .filter {
                        it.entityType == SyncEntityType.BUDGET &&
                            it.ownerProfileId == currentUserId &&
                            it.syncStatus == SYNC_STATUS_PENDING_DELETE
                    }.map { it.entityId }.toSet()
                val mergedBudgets = (
                    pendingBudgets.values.filter { p -> cloudData.budgets.none { it.id == p.id } } +
                        cloudData.budgets.filterNot { it.id in pendingDeleteBudgetIds }.map { pendingBudgets[it.id] ?: it }
                    )

                val pendingDebts = localFull.core.debts.filter {
                    isLocalWriteQueuedOrFailed(syncMap[SyncMetadataEntity.key(SyncEntityType.DEBT, it.id)])
                }.associateBy { it.id }
                val pendingDeleteDebtIds = syncMap.values
                    .filter {
                        it.entityType == SyncEntityType.DEBT &&
                            it.ownerProfileId == currentUserId &&
                            it.syncStatus == SYNC_STATUS_PENDING_DELETE
                    }.map { it.entityId }.toSet()
                val mergedDebts = (
                    pendingDebts.values.filter { p -> cloudData.debts.none { it.id == p.id } } +
                        cloudData.debts.filterNot { it.id in pendingDeleteDebtIds }.map { pendingDebts[it.id] ?: it }
                    ).map { debt ->
                    val meta = localEnrich.debtMeta[debt.id]
                    if (meta != null) {
                        debt.copy(
                            priority = meta.toPriority(),
                            monthlyInterestPercent = meta.monthlyInterestPercent,
                            latePenaltyRupiah = meta.latePenaltyRupiah,
                            minimumPaymentRupiah = meta.minimumPaymentRupiah,
                            sourceWalletId = meta.sourceWalletId,
                            disbursementTransactionId = meta.disbursementTxId
                        )
                    } else debt
                }

                val pendingPayments = localFull.core.debtPayments.filter {
                    isLocalWriteQueuedOrFailed(syncMap[SyncMetadataEntity.key(SyncEntityType.DEBT_PAYMENT, it.id)])
                }
                val mergedPayments = (
                    pendingPayments.filter { p -> cloudData.debtPayments.none { it.id == p.id } } +
                        cloudData.debtPayments
                    ).filterNot { it.debtId in pendingDeleteDebtIds }

                val pendingGoals = localFull.core.goals.filter {
                    isLocalWriteQueuedOrFailed(syncMap[SyncMetadataEntity.key(SyncEntityType.GOAL, it.id)])
                }.associateBy { it.id }
                val pendingDeleteGoalIds = syncMap.values
                    .filter {
                        it.entityType == SyncEntityType.GOAL &&
                            it.ownerProfileId == currentUserId &&
                            it.syncStatus == SYNC_STATUS_PENDING_DELETE
                    }.map { it.entityId }.toSet()
                val mergedGoals = (
                    pendingGoals.values.filter { p -> cloudData.goals.none { it.id == p.id } } +
                        cloudData.goals.filterNot { it.id in pendingDeleteGoalIds }.map { pendingGoals[it.id] ?: it }
                    )

                val pendingContribs = localFull.core.goalContributions.filter {
                    isLocalWriteQueuedOrFailed(syncMap[SyncMetadataEntity.key(SyncEntityType.GOAL_CONTRIBUTION, it.id)])
                }
                val mergedContribs = (
                    pendingContribs.filter { p -> cloudData.goalContributions.none { it.id == p.id } } +
                        cloudData.goalContributions
                    ).filterNot { it.goalId in pendingDeleteGoalIds }

                val pendingShop = localFull.core.shoppingItems.filter {
                    isLocalWriteQueuedOrFailed(syncMap[SyncMetadataEntity.key(SyncEntityType.SHOPPING_ITEM, it.id)])
                }.associateBy { it.id }
                val pendingDeleteShopIds = syncMap.values
                    .filter {
                        it.entityType == SyncEntityType.SHOPPING_ITEM &&
                            it.ownerProfileId == currentUserId &&
                            it.syncStatus == SYNC_STATUS_PENDING_DELETE
                    }.map { it.entityId }.toSet()
                val mergedShopping = (
                    pendingShop.values.filter { p -> cloudData.shoppingItems.none { it.id == p.id } } +
                        cloudData.shoppingItems.filterNot { it.id in pendingDeleteShopIds }.map { pendingShop[it.id] ?: it }
                    )

                val v6 = localFull.v6
                FinanceDataBundle(
                    transactions = mergedTxs,
                    budgets = mergedBudgets,
                    debts = mergedDebts,
                    debtPayments = mergedPayments,
                    goals = mergedGoals,
                    goalContributions = mergedContribs,
                    shoppingItems = mergedShopping,
                    categories = localEnrich.categories,
                    assets = localEnrich.assets,
                    resetLogs = localEnrich.resetLogs.filter { !it.isDemoLog },
                    wallets = localEnrich.wallets,
                    walletTransfers = localEnrich.walletTransfers,
                    goalAllocations = v6.goalAllocations,
                    goalUsages = v6.goalUsages,
                    walletReconciliations = v6.walletReconciliations,
                    zakatConfig = v6.zakatConfig,
                    investmentAccounts = v6.investmentAccounts,
                    investmentTransactions = v6.investmentTransactions,
                    investmentValuations = v6.investmentValuations
                )
            }
        }
        val activeWallets = activeData.wallets
        val activeAccounts = activeWallets.map { it.toAccount() }
            .ifEmpty { if (ctrl.isDemoMode) SampleFinanceData.demoAccounts else SampleFinanceData.localAccounts }
        val categories = activeData.categories
        val categoryLookup = categories + SampleFinanceData.systemTransferCategories

        val dashboardCriteria = DashboardFilterCriteria(
            timeFilter = ctrl.selectedFilter,
            customRange = ctrl.customRange,
            walletId = ctrl.dashboardWalletIdFilter,
            categoryIds = ctrl.dashboardCategoryIdsFilter,
            transactionType = ctrl.dashboardTypeFilter,
            essentialFilter = ctrl.dashboardEssentialFilter
        )
        val rawSummary = FinanceCalculator.calculateDashboardSummary(
            transactions = activeData.transactions,
            categories = categoryLookup,
            budgets = activeData.budgets,
            goals = activeData.goals,
            goalContributions = activeData.goalContributions,
            debts = activeData.debts,
            debtPayments = activeData.debtPayments,
            shoppingItems = activeData.shoppingItems,
            filter = ctrl.selectedFilter,
            customRange = ctrl.customRange,
            referenceDay = ctrl.referenceDay,
            goalAllocations = activeData.goalAllocations,
            goalUsages = activeData.goalUsages,
            transfers = activeData.walletTransfers,
            wallets = activeWallets,
            filterCriteria = dashboardCriteria
        )
        val enrichedTrendPoints = FinanceCalculator.enrichTrendPointsWithBalance(
            basePoints = rawSummary.trendPoints,
            allTransactions = activeData.transactions,
            wallets = activeWallets,
            transfers = activeData.walletTransfers,
            filter = ctrl.selectedFilter,
            customRange = ctrl.customRange,
            referenceDay = ctrl.referenceDay,
            investmentTransactions = activeData.investmentTransactions,
            walletIdFilter = ctrl.dashboardWalletIdFilter
        )
        val summary = rawSummary.copy(trendPoints = enrichedTrendPoints)
        val pendingOutgoingCounts = if (ctrl.isDemoMode || isOfflineMode) {
            emptyMap()
        } else {
            localFull.core.transactions
                .filter { tx ->
                    val meta = syncMap[SyncMetadataEntity.key(SyncEntityType.TRANSACTION, tx.id)]
                    tx.type == TransactionType.EXPENSE &&
                        tx.isWalletAllocated &&
                        meta?.ownerProfileId == currentUserId &&
                        (meta.syncStatus == SyncRecordStatus.PENDING_SYNC || meta.syncStatus == SyncRecordStatus.FAILED)
                }
                .groupingBy { it.accountId }
                .eachCount()
        }
        val txConflictsFromMap = ctrl.conflicts.values.filterIsInstance<ConflictPayloadPair.TxPair>()
        val conflictMetaTxIds = if (ctrl.isDemoMode || isOfflineMode) {
            emptySet()
        } else {
            localFull.syncMetaList
                .filter {
                    it.ownerProfileId == currentUserId &&
                        it.entityType == SyncEntityType.TRANSACTION &&
                        it.syncStatus == SyncRecordStatus.CONFLICT
                }
                .map { it.entityId }
                .toSet()
        }
        val syncConflictWalletIds = buildSet {
            txConflictsFromMap.forEach { pair ->
                if (pair.local.accountId.isNotBlank()) add(pair.local.accountId)
                if (pair.cloud.accountId.isNotBlank()) add(pair.cloud.accountId)
            }
            if (conflictMetaTxIds.isNotEmpty()) {
                localFull.core.transactions
                    .filter { it.id in conflictMetaTxIds && it.accountId.isNotBlank() }
                    .forEach { add(it.accountId) }
                cloudData.transactions
                    .filter { it.id in conflictMetaTxIds && it.accountId.isNotBlank() }
                    .forEach { add(it.accountId) }
            }
        }
        val hasBalanceSyncConflict = !ctrl.isDemoMode && !isOfflineMode &&
            (txConflictsFromMap.isNotEmpty() || conflictMetaTxIds.isNotEmpty())
        val effectiveAllocations = activeData.goalAllocations.map { alloc ->
            alloc.copy(
                isLockedFromSpending = alloc.isLockedFromSpending || alloc.id in ctrl.lockedGoalAllocationIds
            )
        }
        val walletBalances = FinanceCalculator.calculateWalletBalances(
            wallets = activeWallets,
            transactions = activeData.transactions,
            transfers = activeData.walletTransfers,
            categories = categoryLookup,
            goalAllocations = effectiveAllocations,
            investmentTransactions = activeData.investmentTransactions,
            investmentAccounts = activeData.investmentAccounts,
            referenceDay = ctrl.referenceDay,
            lockedGoalAllocationIds = ctrl.lockedGoalAllocationIds,
            pendingSyncOutgoingWalletCounts = pendingOutgoingCounts,
            syncConflictWalletIds = syncConflictWalletIds
        )
        val zakatSummary = ZakatCalculator.calculate(
            config = activeData.zakatConfig,
            transactions = activeData.transactions,
            categories = categoryLookup,
            referenceDay = ctrl.referenceDay
        )
        val investmentSummaries = FinanceCalculator.calculateInvestmentSummaries(
            accounts = activeData.investmentAccounts,
            transactions = activeData.investmentTransactions,
            valuations = activeData.investmentValuations
        )
        val unallocatedTxs = activeData.transactions
            .filter { !it.isWalletAllocated || it.accountId.isBlank() || it.accountId == "unallocated" }
            .sortedByDescending { it.dateEpochDay }
        val unallocatedSummary = FinanceCalculator.calculateUnallocatedSummary(activeData.transactions)
        val balances = walletBalances.map { wb ->
            AccountBalanceItem(
                account = wb.wallet.toAccount(),
                currentBalanceRupiah = wb.currentBalanceRupiah
            )
        }
        val dueRecurring = FinanceCalculator.findDueRecurringProposals(
            transactions = activeData.transactions,
            categories = categoryLookup,
            accounts = activeAccounts,
            todayEpochDay = ctrl.referenceDay
        )
        val analysisReport = RuleAnalysisCalculator.analyze(
            transactions = activeData.transactions,
            categories = categoryLookup,
            budgets = activeData.budgets,
            debts = activeData.debts,
            debtPayments = activeData.debtPayments,
            filter = ctrl.selectedFilter,
            customRange = ctrl.customRange,
            referenceDay = ctrl.referenceDay
        )
        val report = ReportBuilder.buildReport(
            transactions = activeData.transactions,
            categories = categoryLookup,
            accounts = activeAccounts,
            budgets = activeData.budgets,
            filter = ctrl.selectedFilter,
            customRange = ctrl.customRange,
            referenceDay = ctrl.referenceDay,
            isDemoMode = ctrl.isDemoMode
        )
        val debtRecs = DebtRecommendationCalculator.buildRecommendations(
            debtSummaries = summary.debtSummaries,
            transactions = activeData.transactions,
            categories = categoryLookup,
            referenceDay = ctrl.referenceDay
        )
        val undoableReset = ctrl.lastUndoableResetLogId?.let { targetId ->
            activeData.resetLogs.firstOrNull { it.id == targetId && !it.wasUndone }
        }

        val firebaseUser = if (isOfflineMode) null else runCatching { Firebase.auth.currentUser }.getOrNull()
        val syncStatusItems = OfflineSyncHelper.buildSyncStatusItems(
            transactions = activeData.transactions,
            budgets = activeData.budgets,
            debts = activeData.debts,
            debtPayments = activeData.debtPayments,
            goals = activeData.goals,
            goalContributions = activeData.goalContributions,
            shoppingItems = activeData.shoppingItems,
            assets = activeData.assets,
            categories = activeData.categories,
            syncMetadataList = localFull.syncMetaList,
            currentProfileId = effectiveProfileId,
            isOfflineMode = isOfflineMode,
            isDemoMode = ctrl.isDemoMode,
            conflicts = ctrl.conflicts,
            failureReasons = ctrl.syncFailureReasons
        )
        val syncedCount = syncStatusItems.count { it.status == SyncStateStatus.SYNCED }
        val pendingSyncCount = syncStatusItems.count { it.status == SyncStateStatus.PENDING_SYNC }
        val failedCount = syncStatusItems.count { it.status == SyncStateStatus.FAILED }
        val deviceOnlyCount = syncStatusItems.count { it.status == SyncStateStatus.DEVICE_ONLY }
        val conflictCount = maxOf(
            ctrl.conflicts.size,
            syncStatusItems.count { it.status == SyncStateStatus.CONFLICT }
        )
        val resolvedSyncStatus = OfflineSyncHelper.resolveOverallSyncStatus(
            isDemoMode = ctrl.isDemoMode,
            isOfflineMode = isOfflineMode,
            isDeviceOnline = ctrl.isDeviceOnline,
            hasCompletedInitialCloudCheck = ctrl.hasCompletedInitialCloudCheck,
            syncedCount = syncedCount,
            pendingCount = pendingSyncCount,
            failedCount = failedCount,
            deviceOnlyCount = deviceOnlyCount,
            conflictCount = conflictCount
        )
        val lastSyncMillis = syncMap.values
            .filter { it.ownerProfileId == currentUserId && it.lastSyncedAtMillis != null }
            .maxOfOrNull { it.lastSyncedAtMillis ?: 0L }

        val resolvedDisplayName = when {
            isOfflineMode -> ctrl.localDisplayNameOverride
                ?: localFull.localProfile?.displayName
                ?: currentUserDisplayName
            else -> familyBundle.cloudProfile?.displayName
                ?: localFull.localProfile?.displayName
                ?: firebaseUser?.displayName?.takeIf { it.isNotBlank() }
                ?: currentUserDisplayName
        }
        val resolvedEmail = if (isOfflineMode) {
            null
        } else {
            firebaseUser?.email ?: familyBundle.cloudProfile?.email ?: currentUserEmail
        }
        val resolvedProfile = UserProfileState(
            uid = if (isOfflineMode) "local" else currentUserId,
            isOfflineProfile = isOfflineMode,
            displayName = resolvedDisplayName,
            username = familyBundle.cloudProfile?.username ?: localFull.localProfile?.username,
            email = resolvedEmail,
            isEmailVerified = firebaseUser?.isEmailVerified ?: false,
            photoUri = ctrl.localAvatarPhotoUri
                ?: localFull.localProfile?.photoUri
                ?: firebaseUser?.photoUrl?.toString(),
            linkedMethods = if (isOfflineMode) {
                listOf(AuthMethodType.OFFLINE_LOCAL)
            } else {
                EmailAndAccountAuthHelper.inspectLinkedMethods(firebaseUser)
            },
            currency = ctrl.currencyOption,
            notificationsEnabled = ctrl.notificationsEnabled,
            dueDebtReminderEnabled = ctrl.dueDebtReminderEnabled,
            recurringReminderEnabled = ctrl.recurringReminderEnabled,
            notificationDigestFrequency = ctrl.notificationDigestFrequency,
            spendingAlertThresholdRupiah = ctrl.spendingAlertThresholdRupiah,
            budgetAlertEnabled = ctrl.budgetAlertEnabled,
            nonEssentialSurgeAlertEnabled = ctrl.nonEssentialSurgeAlertEnabled,
            syncStatus = resolvedSyncStatus,
            syncedCount = syncedCount,
            pendingSyncCount = pendingSyncCount,
            failedCount = failedCount,
            deviceOnlyCount = deviceOnlyCount,
            conflictCount = conflictCount,
            lastSyncedAtMillis = lastSyncMillis,
            lastSafetyBackupLabel = ctrl.lastSafetyBackupLabel
        )
        val alertsSummary = if (dashboardCriteria.hasExtraFilters) {
            FinanceCalculator.calculateDashboardSummary(
                transactions = activeData.transactions,
                categories = categoryLookup,
                budgets = activeData.budgets,
                goals = activeData.goals,
                goalContributions = activeData.goalContributions,
                debts = activeData.debts,
                debtPayments = activeData.debtPayments,
                shoppingItems = activeData.shoppingItems,
                filter = ctrl.selectedFilter,
                customRange = ctrl.customRange,
                referenceDay = ctrl.referenceDay,
                goalAllocations = activeData.goalAllocations,
                goalUsages = activeData.goalUsages,
                transfers = activeData.walletTransfers,
                wallets = activeWallets
            )
        } else {
            summary
        }
        val spendingAlerts = SpendingNotificationManager.evaluateSpendingAlerts(
            summary = alertsSummary,
            allTransactions = activeData.transactions,
            categories = categoryLookup,
            debts = alertsSummary.debtSummaries,
            dueRecurring = dueRecurring,
            profile = resolvedProfile,
            filter = ctrl.selectedFilter,
            customRange = ctrl.customRange,
            referenceDay = ctrl.referenceDay,
            ruleReport = analysisReport
        )

        MainUiState(
            isLoading = ctrl.isLoading,
            isDemoMode = ctrl.isDemoMode,
            currentUserId = if (isOfflineMode) "local" else currentUserId,
            currentUserDisplayName = resolvedDisplayName,
            currentUserEmail = resolvedEmail,
            cloudErrorMessage = ctrl.cloudErrorMessage,
            cloudStatusMessage = ctrl.cloudStatusMessage,
            themePreference = ctrl.themePreference,
            selectedFilter = ctrl.selectedFilter,
            customRange = ctrl.customRange,
            referenceDay = ctrl.referenceDay,
            accounts = activeAccounts,
            categories = categories,
            transactions = activeData.transactions,
            budgets = activeData.budgets,
            debtSummaries = summary.debtSummaries,
            goalSummaries = summary.goalSummaries,
            goalContributions = activeData.goalContributions,
            shoppingItems = activeData.shoppingItems,
            assets = activeData.assets,
            resetLogs = activeData.resetLogs,
            lastUndoableResetLog = undoableReset,
            debtRecommendationReport = debtRecs,
            selectedShoppingPeriod = ctrl.selectedShoppingPeriod,
            transactionSearchQuery = ctrl.transactionSearchQuery,
            transactionTypeFilter = ctrl.transactionTypeFilter,
            transactionWalletIdFilter = ctrl.transactionWalletIdFilter,
            transactionCategoryIdFilter = ctrl.transactionCategoryIdFilter,
            transactionEssentialFilter = ctrl.transactionEssentialFilter,
            dashboardWalletIdFilter = ctrl.dashboardWalletIdFilter,
            dashboardCategoryIdsFilter = ctrl.dashboardCategoryIdsFilter,
            dashboardTypeFilter = ctrl.dashboardTypeFilter,
            dashboardEssentialFilter = ctrl.dashboardEssentialFilter,
            onboardingDismissed = ctrl.onboardingDismissed,
            spendingAlerts = spendingAlerts,
            topPriorityAlert = spendingAlerts.firstOrNull(),
            dueRecurringProposals = dueRecurring,
            families = familyBundle.families,
            selectedFamilyId = familyBundle.selectedFamilyId,
            incomingInvitations = familyBundle.incomingInvitations,
            sentInvitations = familyBundle.sentInvitations,
            sharedFamilyRecords = familyBundle.sharedRecords,
            dashboardSummary = summary,
            accountBalances = balances,
            ruleAnalysisReport = analysisReport,
            financialReport = report,
            isGoogleSheetsConnected = ctrl.isGoogleSheetsConnected,
            isGoogleSheetsBusy = ctrl.isGoogleSheetsBusy,
            lastExportedSheet = ctrl.lastExportedSheet,
            reportMessage = ctrl.reportMessage,
            reportErrorMessage = ctrl.reportErrorMessage,
            isOfflineMode = isOfflineMode,
            isDeviceOnline = ctrl.isDeviceOnline,
            isSyncingNow = ctrl.isSyncingNow,
            userProfile = resolvedProfile,
            pendingLocalMergeSummary = ctrl.pendingLocalMergeSummary,
            syncConflicts = ctrl.conflicts.values.map { it.conflictItem },
            syncStatusItems = syncStatusItems,
            wallets = activeWallets,
            defaultWalletId = ctrl.defaultWalletId?.takeIf { defId ->
                activeWallets.any { it.id == defId && !it.isArchived }
            },
            walletTransfers = activeData.walletTransfers,
            walletBalances = walletBalances,
            unallocatedSummary = unallocatedSummary,
            unallocatedTransactions = unallocatedTxs,
            goalAllocations = effectiveAllocations,
            goalUsages = activeData.goalUsages,
            walletReconciliations = activeData.walletReconciliations,
            zakatConfig = activeData.zakatConfig,
            zakatSummary = zakatSummary,
            investmentAccounts = activeData.investmentAccounts,
            investmentTransactions = activeData.investmentTransactions,
            investmentValuations = activeData.investmentValuations,
            investmentSummaries = investmentSummaries,
            lockedGoalAllocationIds = ctrl.lockedGoalAllocationIds,
            insufficientFundsPrompt = ctrl.insufficientFundsPrompt,
            hasBalanceSyncConflict = hasBalanceSyncConflict,
            pendingWalletTransferToId = ctrl.pendingWalletTransferToId,
            selectedAlternativeWalletEvent = ctrl.selectedAlternativeWalletEvent,
            focusAmountInputNonce = ctrl.focusAmountInputNonce
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = MainUiState(
            isLoading = true,
            isDemoMode = appPreferences.isDemoMode(),
            currentUserId = if (isOfflineMode) "local" else currentUserId,
            currentUserDisplayName = currentUserDisplayName,
            currentUserEmail = if (isOfflineMode) null else currentUserEmail,
            themePreference = appPreferences.getThemePreference(),
            isOfflineMode = isOfflineMode,
            isDeviceOnline = initialOnlineState && !isOfflineMode,
            defaultWalletId = appPreferences.getDefaultWalletId(),
            lockedGoalAllocationIds = appPreferences.getLockedGoalAllocationIds()
        )
    )

    init {
        viewModelScope.launch {
            localRepository?.ensureDefaultCategoriesSeeded()
            localRepository?.ensureDefaultWalletsSeeded(controlState.value.referenceDay)
            if (isOfflineMode) {
                if (localRepository != null) {
                    val existingLocalProfile = localRepository.observeLocalProfile("local").first()
                    if (existingLocalProfile == null) {
                        localRepository.upsertLocalProfile(
                            LocalAccountProfileEntity(
                                profileId = "local",
                                displayName = appPreferences.getLocalDisplayName(),
                                photoUri = appPreferences.getAvatarPhotoUri(),
                                currencyCode = appPreferences.getCurrencyOption().code,
                                notificationsEnabled = appPreferences.areNotificationsEnabled()
                            )
                        )
                    }
                }
            } else {
                firestoreRepository.ensureUserProfile(currentUserDisplayName, currentUserEmail)
                    .onFailure { err ->
                        controlState.update {
                            it.copy(cloudErrorMessage = extractFriendlyFirestoreError(err, "Gagal menyinkronkan profil akun."))
                        }
                    }
                checkPendingLocalDataForMerge()
            }
            delay(300L)
            controlState.update { it.copy(isLoading = false) }
        }

        if (!isOfflineMode && localRepository != null) {
            viewModelScope.launch {
                cloudPrivateBundleFlow.collect { cloudData ->
                    mirrorCloudSnapshotSafely(cloudData)
                }
            }
        }
    }

    fun dismissCloudMessages() {
        controlState.update { it.copy(cloudErrorMessage = null, cloudStatusMessage = null) }
    }

    fun dismissInsufficientFundsPrompt() {
        controlState.update { it.copy(insufficientFundsPrompt = null) }
    }

    fun requestFundTransferToWallet(walletId: String) {
        controlState.update {
            it.copy(
                insufficientFundsPrompt = null,
                pendingWalletTransferToId = walletId
            )
        }
    }

    fun consumePendingWalletTransferToId() {
        controlState.update { it.copy(pendingWalletTransferToId = null) }
    }

    fun selectAlternativeWalletForForm(walletId: String) {
        controlState.update {
            it.copy(
                insufficientFundsPrompt = null,
                selectedAlternativeWalletEvent = System.nanoTime() to walletId
            )
        }
    }

    fun requestEditAmountFromInsufficientFunds() {
        controlState.update {
            it.copy(
                insufficientFundsPrompt = null,
                focusAmountInputNonce = it.focusAmountInputNonce + 1L
            )
        }
    }

    fun toggleGoalAllocationLock(allocationId: String, locked: Boolean) {
        if (allocationId.isBlank()) return
        appPreferences.setGoalAllocationLocked(allocationId, locked)
        val updatedSet = appPreferences.getLockedGoalAllocationIds()
        controlState.update {
            it.copy(
                lockedGoalAllocationIds = updatedSet,
                cloudStatusMessage = if (locked) {
                    "Alokasi dana dikunci dari saldo yang bisa dibelanjakan."
                } else {
                    "Alokasi dana tetap virtual dan tidak memotong saldo belanja."
                },
                cloudErrorMessage = null
            )
        }
    }

    private fun validateAndReserveOutgoing(
        walletId: String,
        principalRupiah: Long,
        feeRupiah: Long = 0L,
        actionTitle: String,
        editingExistingDebitRupiah: Long = 0L,
        excludedDestinationWalletId: String? = null,
        kind: ReservationKind = ReservationKind.TX,
        primaryId: String,
        expectedTxAmount: Long? = null,
        feeTxId: String? = null,
        dedupKey: String? = null
    ): Boolean {
        val currentState = uiState.value
        val now = System.currentTimeMillis()
        synchronized(pendingOutgoingLock) {
            pendingOutgoingReservations.removeAll { res ->
                now >= res.expiresAtMillis || when (res.kind) {
                    ReservationKind.TX -> currentState.transactions.any { tx ->
                        tx.id == res.primaryId &&
                            tx.accountId == res.walletId &&
                            (res.expectedTxAmount == null || tx.amountRupiah == res.expectedTxAmount)
                    }
                    ReservationKind.TRANSFER -> currentState.walletTransfers.any { it.id == res.primaryId } &&
                        (res.feeTxId == null || currentState.transactions.any { it.id == res.feeTxId })
                    ReservationKind.INVEST -> currentState.investmentTransactions.any { it.id == res.primaryId } &&
                        (res.feeTxId == null || currentState.transactions.any { it.id == res.feeTxId })
                }
            }
            if (!dedupKey.isNullOrBlank() && pendingOutgoingReservations.any { it.dedupKey == dedupKey }) {
                return false
            }
            val inFlightReserved = pendingOutgoingReservations
                .filter { it.walletId == walletId }
                .sumOf { it.totalDebitRupiah }

            val check = WalletBalanceValidator.validateOutgoing(
                walletId = walletId,
                principalRupiah = principalRupiah,
                feeRupiah = feeRupiah,
                actionTitle = actionTitle,
                walletBalances = currentState.walletBalances,
                editingExistingDebitRupiah = editingExistingDebitRupiah,
                inFlightReservedRupiah = inFlightReserved,
                excludedDestinationWalletId = excludedDestinationWalletId,
                hasGlobalSyncConflict = currentState.hasBalanceSyncConflict
            )
            return when (check) {
                is OutgoingBalanceCheckResult.Allowed -> {
                    val netReserve = (principalRupiah + feeRupiah - editingExistingDebitRupiah.coerceAtLeast(0L))
                        .coerceAtLeast(0L)
                    pendingOutgoingReservations.add(
                        PendingOutgoingReservation(
                            dedupKey = dedupKey,
                            walletId = walletId,
                            totalDebitRupiah = netReserve,
                            kind = kind,
                            primaryId = primaryId,
                            expectedTxAmount = expectedTxAmount,
                            feeTxId = feeTxId,
                            expiresAtMillis = now + 5_000L
                        )
                    )
                    true
                }
                is OutgoingBalanceCheckResult.InvalidAmount -> {
                    controlState.update { it.copy(cloudErrorMessage = check.message, cloudStatusMessage = null) }
                    false
                }
                is OutgoingBalanceCheckResult.WalletNotFound -> {
                    controlState.update { it.copy(cloudErrorMessage = check.message, cloudStatusMessage = null) }
                    false
                }
                is OutgoingBalanceCheckResult.Blocked -> {
                    val msg = when (check.details.blockReason) {
                        WalletBalanceBlockReason.SYNC_CONFLICT_UNVERIFIED ->
                            check.details.conflictMessage
                        WalletBalanceBlockReason.LEGACY_NEGATIVE_BALANCE ->
                            "Saldo dompet ${check.details.walletName} negatif dan perlu ditinjau sebelum transaksi keluar."
                        WalletBalanceBlockReason.INSUFFICIENT_FUNDS ->
                            "Saldo dompet ${check.details.walletName} tidak mencukupi."
                    }
                    controlState.update {
                        it.copy(
                            insufficientFundsPrompt = check.details,
                            cloudErrorMessage = msg,
                            cloudStatusMessage = null
                        )
                    }
                    false
                }
            }
        }
    }

    fun refreshDashboard() {
        viewModelScope.launch {
            controlState.update { it.copy(isLoading = true, cloudErrorMessage = null) }
            if (!isOfflineMode && controlState.value.isDeviceOnline) {
                syncPendingChanges(showSuccessMessage = false)
            }
            delay(400L)
            controlState.update { it.copy(isLoading = false) }
        }
    }

    fun updateDeviceOnlineStatus(online: Boolean) {
        val prev = controlState.value.isDeviceOnline
        val effectiveOnline = online && !isOfflineMode
        controlState.update { it.copy(isDeviceOnline = effectiveOnline) }
        if (!isOfflineMode && !prev && effectiveOnline) {
            viewModelScope.launch {
                syncPendingChanges(showSuccessMessage = false)
            }
        }
    }

    fun setDemoMode(enabled: Boolean) {
        appPreferences.setDemoMode(enabled)
        controlState.update { it.copy(isDemoMode = enabled, lastUndoableResetLogId = null) }
    }

    fun resetDemoData() {
        val today = DateUtils.todayEpochDay()
        demoBundle.value = createInitialDemoBundle(today)
        controlState.update { it.copy(referenceDay = today, lastUndoableResetLogId = null) }
    }

    fun selectTimeFilter(filter: TimeFilter) {
        controlState.update { it.copy(selectedFilter = filter) }
    }

    fun setCustomDateRange(startEpochDay: Long, endEpochDay: Long) {
        val safeStart = minOf(startEpochDay, endEpochDay)
        val safeEnd = maxOf(startEpochDay, endEpochDay)
        controlState.update {
            it.copy(
                selectedFilter = TimeFilter.CUSTOM,
                customRange = DateRange(safeStart, safeEnd)
            )
        }
    }

    private fun launchCloudWrite(
        fallbackError: String,
        successMessage: String? = null,
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            block()
                .onSuccess {
                    if (successMessage != null) {
                        controlState.update {
                            it.copy(cloudStatusMessage = successMessage, cloudErrorMessage = null)
                        }
                    }
                }
                .onFailure { err ->
                    controlState.update {
                        it.copy(cloudErrorMessage = extractFriendlyFirestoreError(err, fallbackError))
                    }
                }
        }
    }

    // --- Categories (Create, Edit, Archive, Protected Delete) ---
    fun saveCategory(
        existingId: String?,
        name: String,
        type: TransactionType,
        colorHex: Long,
        iconKey: String,
        incomeRole: CategoryIncomeRole = CategoryIncomeRole.REGULAR_INCOME,
        classification: CategoryClassification = CategoryClassification.UNSPECIFIED
    ): Boolean {
        val cleanName = name.trim().take(48)
        if (cleanName.isBlank()) return false
        val currentCategories = uiState.value.categories
        val existing = existingId?.let { id -> currentCategories.firstOrNull { it.id == id } }
        val resolvedType = existing?.type ?: type
        val resolvedRole = when {
            existing?.id == "cat_loan_receipt" -> CategoryIncomeRole.LOAN_RECEIPT
            resolvedType == TransactionType.EXPENSE -> CategoryIncomeRole.REGULAR_INCOME
            else -> incomeRole
        }
        val resolvedClassification = when {
            resolvedType == TransactionType.INCOME -> CategoryClassification.UNSPECIFIED
            existing?.isDeletionProtected == true -> CategoryClassification.ESSENTIAL
            else -> classification
        }
        val category = Category(
            id = existing?.id ?: "cat_custom_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            type = resolvedType,
            colorHex = colorHex,
            iconKey = iconKey.ifBlank { "receipt" },
            isArchived = existing?.isArchived ?: false,
            isBuiltIn = existing?.isBuiltIn ?: false,
            incomeRole = resolvedRole,
            classification = resolvedClassification
        )

        if (controlState.value.isDemoMode) {
            demoBundle.update { b ->
                val updated = if (existing != null && b.categories.any { it.id == existing.id }) {
                    b.categories.map { if (it.id == existing.id) category else it }
                } else {
                    b.categories + category
                }
                b.copy(categories = updated)
            }
        } else {
            viewModelScope.launch {
                localRepository?.upsertCategory(category)
                controlState.update {
                    it.copy(
                        cloudStatusMessage = "Kategori \"${category.name}\" disimpan.",
                        cloudErrorMessage = null
                    )
                }
            }
        }
        return true
    }

    fun deleteCategory(categoryId: String): Boolean {
        val current = uiState.value.categories.firstOrNull { it.id == categoryId }
        if (current == null || current.isDeletionProtected) {
            controlState.update {
                it.copy(
                    cloudErrorMessage = "Kategori kebutuhan pokok bawaan (${current?.name ?: "ini"}) dilindungi dan tidak dapat dihapus. Anda tetap dapat mengedit atau mengarsipkannya."
                )
            }
            return false
        }
        if (controlState.value.isDemoMode) {
            demoBundle.update { b ->
                b.copy(categories = b.categories.filterNot { it.id == categoryId })
            }
        } else {
            viewModelScope.launch {
                val deleted = localRepository?.deleteCategory(categoryId) ?: false
                controlState.update {
                    if (deleted) {
                        it.copy(
                            cloudStatusMessage = "Kategori \"${current.name}\" dihapus. Transaksi lama tetap aman dan ditandai Belum dikategorikan.",
                            cloudErrorMessage = null
                        )
                    } else {
                        it.copy(
                            cloudErrorMessage = "Kategori kebutuhan pokok bawaan tidak dapat dihapus."
                        )
                    }
                }
            }
        }
        return true
    }

    fun assignTransactionCategory(txId: String, categoryId: String) {
        val targetCat = uiState.value.categories.firstOrNull { it.id == categoryId } ?: return
        val existingTx = uiState.value.transactions.firstOrNull { it.id == txId } ?: return
        if (controlState.value.isDemoMode || existingTx.isDemoData) {
            demoBundle.update { b ->
                b.copy(
                    transactions = b.transactions.map { tx ->
                        if (tx.id == txId) tx.copy(categoryId = categoryId) else tx
                    }
                )
            }
            return
        }
        val updatedTx = existingTx.copy(categoryId = categoryId)
        viewModelScope.launch {
            val synced = syncEntityWrite(
                entityType = SyncEntityType.TRANSACTION,
                entityId = updatedTx.id,
                localWrite = { localRepository?.assignTransactionCategory(txId, categoryId) },
                cloudWrite = { firestoreRepository.upsertTransaction(updatedTx) },
                onCloudSuccess = { recentlySyncedTxOverrides.update { it + (updatedTx.id to updatedTx) } }
            )
            if (synced) {
                controlState.update {
                    it.copy(
                        cloudStatusMessage = "Kategori transaksi diubah ke \"${targetCat.name}\".",
                        cloudErrorMessage = null
                    )
                }
            }
        }
    }

    fun toggleArchiveCategory(categoryId: String) {
        val current = uiState.value.categories.firstOrNull { it.id == categoryId } ?: return
        val updated = current.copy(isArchived = !current.isArchived)
        if (controlState.value.isDemoMode) {
            demoBundle.update { b ->
                b.copy(categories = b.categories.map { if (it.id == categoryId) updated else it })
            }
        } else {
            viewModelScope.launch {
                localRepository?.upsertCategory(updated)
                controlState.update {
                    it.copy(
                        cloudStatusMessage = if (updated.isArchived) {
                            "Kategori \"${updated.name}\" diarsipkan. Transaksi lama tetap aman."
                        } else {
                            "Kategori \"${updated.name}\" diaktifkan kembali."
                        },
                        cloudErrorMessage = null
                    )
                }
            }
        }
    }

    // --- Assets ---
    fun saveAsset(
        existingId: String?,
        name: String,
        categoryLabel: String,
        ownerName: String,
        purchaseDateEpochDay: Long?,
        purchasePriceRupiah: Long,
        currentEstimatedValueRupiah: Long,
        note: String
    ): Boolean {
        val cleanName = name.trim().take(80)
        if (cleanName.isBlank() || purchasePriceRupiah < 0L || currentEstimatedValueRupiah < 0L) return false
        val isDemo = controlState.value.isDemoMode
        val asset = AssetItem(
            id = existingId ?: "asset_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            categoryLabel = categoryLabel.trim().ifBlank { "Aset Keluarga" }.take(50),
            ownerName = ownerName.trim().ifBlank { "Keluarga" }.take(60),
            purchaseDateEpochDay = purchaseDateEpochDay,
            purchasePriceRupiah = purchasePriceRupiah,
            currentEstimatedValueRupiah = currentEstimatedValueRupiah,
            note = note.trim().take(240),
            isDemoData = isDemo
        )

        if (isDemo) {
            demoBundle.update { b ->
                val list = if (existingId != null && b.assets.any { it.id == existingId }) {
                    b.assets.map { if (it.id == existingId) asset else it }
                } else {
                    listOf(asset) + b.assets
                }
                b.copy(assets = list)
            }
        } else {
            viewModelScope.launch {
                localRepository?.upsertAsset(asset)
                controlState.update {
                    it.copy(cloudStatusMessage = "Aset \"${asset.name}\" disimpan secara lokal.", cloudErrorMessage = null)
                }
            }
        }
        return true
    }

    fun deleteAsset(assetId: String) {
        if (controlState.value.isDemoMode) {
            demoBundle.update { b -> b.copy(assets = b.assets.filterNot { it.id == assetId }) }
        } else {
            viewModelScope.launch {
                localRepository?.deleteAsset(assetId)
                controlState.update {
                    it.copy(cloudStatusMessage = "Catatan aset dihapus.", cloudErrorMessage = null)
                }
            }
        }
    }

    private suspend fun syncEntityWrite(
        entityType: String,
        entityId: String,
        localWrite: suspend () -> Unit,
        cloudWrite: suspend () -> Result<Unit>,
        offlineQueuedMessage: String = "Perubahan tersimpan di perangkat (Menunggu sinkronisasi).",
        onCloudSuccess: (() -> Unit)? = null
    ): Boolean {
        localWrite()
        val key = SyncMetadataEntity.key(entityType, entityId)
        if (isOfflineMode) {
            localRepository?.markSyncStatus(
                entityType = entityType,
                entityId = entityId,
                ownerProfileId = "local",
                syncStatus = SyncRecordStatus.LOCAL_ONLY
            )
            controlState.update {
                it.copy(
                    cloudStatusMessage = "Catatan tersimpan di perangkat ini.",
                    cloudErrorMessage = null
                )
            }
            return true
        }
        if (!controlState.value.isDeviceOnline) {
            if (entityType == SyncEntityType.TRANSACTION) {
                recentlySyncedTxOverrides.update { it - entityId }
            }
            localRepository?.markSyncStatus(
                entityType = entityType,
                entityId = entityId,
                ownerProfileId = currentUserId,
                syncStatus = SyncRecordStatus.PENDING_SYNC
            )
            controlState.update {
                it.copy(
                    syncFailureReasons = it.syncFailureReasons - key,
                    cloudStatusMessage = offlineQueuedMessage,
                    cloudErrorMessage = null
                )
            }
            return false
        }
        if (entityType == SyncEntityType.TRANSACTION) {
            recentlySyncedTxOverrides.update { it - entityId }
        }
        localRepository?.markSyncStatus(
            entityType = entityType,
            entityId = entityId,
            ownerProfileId = currentUserId,
            syncStatus = SyncRecordStatus.PENDING_SYNC
        )
        return cloudWrite()
            .onSuccess {
                onCloudSuccess?.invoke()
                localRepository?.markSyncStatus(
                    entityType = entityType,
                    entityId = entityId,
                    ownerProfileId = currentUserId,
                    syncStatus = SyncRecordStatus.SYNCED,
                    lastSyncedAtMillis = System.currentTimeMillis()
                )
                controlState.update {
                    it.copy(
                        syncFailureReasons = it.syncFailureReasons - key,
                        hasCompletedInitialCloudCheck = true,
                        cloudStatusMessage = "Perubahan disimpan & tersinkron ke cloud.",
                        cloudErrorMessage = null
                    )
                }
            }
            .onFailure { err ->
                val safeReason = OfflineSyncHelper.sanitizeSyncFailureReason(err)
                localRepository?.markSyncStatus(
                    entityType = entityType,
                    entityId = entityId,
                    ownerProfileId = currentUserId,
                    syncStatus = SyncRecordStatus.FAILED
                )
                controlState.update {
                    it.copy(
                        syncFailureReasons = it.syncFailureReasons + (key to safeReason),
                        cloudStatusMessage = null,
                        cloudErrorMessage = safeReason
                    )
                }
            }
            .isSuccess
    }

    private suspend fun syncEntityDelete(
        entityType: String,
        entityId: String,
        localDelete: suspend () -> Unit,
        cloudDelete: suspend () -> Result<Unit>
    ) {
        val key = SyncMetadataEntity.key(entityType, entityId)
        if (isOfflineMode) {
            localDelete()
            controlState.update {
                it.copy(cloudStatusMessage = "Catatan dihapus dari perangkat.", cloudErrorMessage = null)
            }
            return
        }
        if (!controlState.value.isDeviceOnline) {
            if (entityType == SyncEntityType.TRANSACTION) {
                recentlySyncedTxOverrides.update { it - entityId }
            }
            localRepository?.markSyncStatus(
                entityType = entityType,
                entityId = entityId,
                ownerProfileId = currentUserId,
                syncStatus = SYNC_STATUS_PENDING_DELETE
            )
            controlState.update {
                it.copy(
                    syncFailureReasons = it.syncFailureReasons - key,
                    cloudStatusMessage = "Penghapusan disimpan lokal. Menunggu sinkronisasi saat online.",
                    cloudErrorMessage = null
                )
            }
            return
        }
        cloudDelete()
            .onSuccess {
                if (entityType == SyncEntityType.TRANSACTION) {
                    recentlySyncedTxOverrides.update { it - entityId }
                }
                localDelete()
                controlState.update {
                    it.copy(
                        syncFailureReasons = it.syncFailureReasons - key,
                        cloudStatusMessage = "Catatan dihapus dari perangkat & cloud.",
                        cloudErrorMessage = null
                    )
                }
            }
            .onFailure { err ->
                val safeReason = OfflineSyncHelper.sanitizeSyncFailureReason(err)
                localRepository?.markSyncStatus(
                    entityType = entityType,
                    entityId = entityId,
                    ownerProfileId = currentUserId,
                    syncStatus = SYNC_STATUS_PENDING_DELETE
                )
                controlState.update {
                    it.copy(
                        syncFailureReasons = it.syncFailureReasons + (key to safeReason),
                        cloudErrorMessage = safeReason
                    )
                }
            }
    }

    // --- Transaction Reset (Preview, Execute, Undo, Persistent Logs) ---
    fun previewTransactionReset(scope: TransactionResetScope): ResetTransactionPreview {
        return TransactionResetHelper.buildPreview(
            transactions = uiState.value.transactions,
            scope = scope,
            referenceDay = controlState.value.referenceDay
        )
    }

    fun executeTransactionReset(scope: TransactionResetScope) {
        val preview = previewTransactionReset(scope)
        if (preview.matchingTransactions.isEmpty()) {
            controlState.update {
                it.copy(
                    cloudStatusMessage = "Tidak ada transaksi pada periode ${preview.periodLabel} untuk direset.",
                    cloudErrorMessage = null
                )
            }
            return
        }

        val isDemo = controlState.value.isDemoMode
        val deletedIds = preview.matchingTransactions.map { it.id }.toSet()
        val logId = "rst_${UUID.randomUUID().toString().take(8)}"
        val log = ResetLogItem(
            id = logId,
            scope = scope,
            periodLabel = preview.periodLabel,
            deletedCount = preview.transactionCount,
            totalAmountRupiah = preview.totalNominalRupiah,
            snapshotJson = TransactionResetHelper.encodeTransactionsSnapshot(preview.matchingTransactions),
            wasUndone = false,
            isDemoLog = isDemo,
            createdAtMillis = System.currentTimeMillis()
        )

        when {
            isDemo -> {
                demoBundle.update { b ->
                    b.copy(
                        transactions = b.transactions.filterNot { it.id in deletedIds },
                        resetLogs = listOf(log) + b.resetLogs
                    )
                }
                controlState.update {
                    it.copy(
                        lastUndoableResetLogId = logId,
                        cloudStatusMessage = "Reset ${preview.transactionCount} transaksi (${preview.periodLabel}) selesai. Profil, kategori, utang, aset, target dana & belanja tetap aman.",
                        cloudErrorMessage = null
                    )
                }
            }
            isOfflineMode -> {
                viewModelScope.launch {
                    localRepository?.deleteTransactionsByIds(deletedIds.toList())
                    localRepository?.insertResetLog(log)
                    controlState.update {
                        it.copy(
                            lastUndoableResetLogId = logId,
                            cloudStatusMessage = "Reset ${preview.transactionCount} transaksi lokal (${preview.periodLabel}) selesai. Profil, kategori, utang, aset, target dana & belanja tetap aman.",
                            cloudErrorMessage = null
                        )
                    }
                }
            }
            else -> {
                viewModelScope.launch {
                    if (controlState.value.isDeviceOnline) {
                        firestoreRepository.deleteTransactionsByIds(deletedIds.toList())
                            .onSuccess {
                                recentlySyncedTxOverrides.update { cur -> cur - deletedIds }
                                localRepository?.deleteTransactionsByIds(deletedIds.toList())
                                localRepository?.insertResetLog(log)
                                controlState.update {
                                    it.copy(
                                        lastUndoableResetLogId = logId,
                                        cloudStatusMessage = "Reset ${preview.transactionCount} transaksi (${preview.periodLabel}) selesai. Profil, kategori, utang, aset, target dana & belanja tetap aman.",
                                        cloudErrorMessage = null
                                    )
                                }
                            }
                            .onFailure { err ->
                                controlState.update {
                                    it.copy(cloudErrorMessage = extractFriendlyFirestoreError(err, "Gagal mereset transaksi."))
                                }
                            }
                    } else {
                        val now = System.currentTimeMillis()
                        val pendingDeletes = deletedIds.map { txId ->
                            SyncMetadataEntity(
                                entityKey = SyncMetadataEntity.key(SyncEntityType.TRANSACTION, txId),
                                entityType = SyncEntityType.TRANSACTION,
                                entityId = txId,
                                ownerProfileId = currentUserId,
                                syncStatus = SYNC_STATUS_PENDING_DELETE,
                                updatedAtMillis = now
                            )
                        }
                        localRepository?.upsertSyncMetadataBatch(pendingDeletes)
                        localRepository?.insertResetLog(log)
                        controlState.update {
                            it.copy(
                                lastUndoableResetLogId = logId,
                                cloudStatusMessage = "Reset ${preview.transactionCount} transaksi (${preview.periodLabel}) dicatat lokal (Menunggu sinkronisasi).",
                                cloudErrorMessage = null
                            )
                        }
                    }
                }
            }
        }
    }

    fun undoTransactionReset(logId: String) {
        val log = uiState.value.resetLogs.firstOrNull { it.id == logId && !it.wasUndone } ?: return
        val restored = TransactionResetHelper.decodeTransactionsSnapshot(log.snapshotJson)
        if (restored.isEmpty()) return

        when {
            controlState.value.isDemoMode -> {
                demoBundle.update { b ->
                    val existingIds = b.transactions.map { it.id }.toSet()
                    val toRestore = restored.filterNot { it.id in existingIds }
                    b.copy(
                        transactions = toRestore + b.transactions,
                        resetLogs = b.resetLogs.map { if (it.id == logId) it.copy(wasUndone = true) else it }
                    )
                }
                controlState.update {
                    it.copy(
                        lastUndoableResetLogId = if (it.lastUndoableResetLogId == logId) null else it.lastUndoableResetLogId,
                        cloudStatusMessage = "${restored.size} transaksi berhasil dipulihkan (Reset dibatalkan).",
                        cloudErrorMessage = null
                    )
                }
            }
            isOfflineMode -> {
                viewModelScope.launch {
                    localRepository?.upsertTransactionsBatch(restored)
                    val metaEntities = restored
                        .filter {
                            it.nature != TransactionNature.STANDARD ||
                                it.linkedDebtId != null ||
                                it.linkedGoalId != null
                        }
                        .map { tx ->
                            TransactionMetadataEntity(
                                txId = tx.id,
                                nature = tx.nature.name,
                                linkedDebtId = tx.linkedDebtId,
                                linkedGoalId = tx.linkedGoalId
                            )
                        }
                    localRepository?.upsertTransactionMetadataBatch(metaEntities)
                    val now = System.currentTimeMillis()
                    localRepository?.upsertSyncMetadataBatch(
                        restored.map { tx ->
                            SyncMetadataEntity(
                                entityKey = SyncMetadataEntity.key(SyncEntityType.TRANSACTION, tx.id),
                                entityType = SyncEntityType.TRANSACTION,
                                entityId = tx.id,
                                ownerProfileId = "local",
                                syncStatus = SyncRecordStatus.LOCAL_ONLY,
                                updatedAtMillis = now
                            )
                        }
                    )
                    localRepository?.markResetLogUndone(logId, true)
                    controlState.update {
                        it.copy(
                            lastUndoableResetLogId = if (it.lastUndoableResetLogId == logId) null else it.lastUndoableResetLogId,
                            cloudStatusMessage = "${restored.size} transaksi lokal berhasil dipulihkan (Reset dibatalkan).",
                            cloudErrorMessage = null
                        )
                    }
                }
            }
            else -> {
                viewModelScope.launch {
                    localRepository?.upsertTransactionsBatch(restored)
                    val metaEntities = restored
                        .filter {
                            it.nature != TransactionNature.STANDARD ||
                                it.linkedDebtId != null ||
                                it.linkedGoalId != null
                        }
                        .map { tx ->
                            TransactionMetadataEntity(
                                txId = tx.id,
                                nature = tx.nature.name,
                                linkedDebtId = tx.linkedDebtId,
                                linkedGoalId = tx.linkedGoalId
                            )
                        }
                    localRepository?.upsertTransactionMetadataBatch(metaEntities)
                    firestoreRepository.upsertTransactionsBatch(restored)
                        .onSuccess {
                            recentlySyncedTxOverrides.update { cur -> cur + restored.associateBy { it.id } }
                            val now = System.currentTimeMillis()
                            localRepository?.upsertSyncMetadataBatch(
                                restored.map { tx ->
                                    SyncMetadataEntity(
                                        entityKey = SyncMetadataEntity.key(SyncEntityType.TRANSACTION, tx.id),
                                        entityType = SyncEntityType.TRANSACTION,
                                        entityId = tx.id,
                                        ownerProfileId = currentUserId,
                                        syncStatus = SyncRecordStatus.SYNCED,
                                        updatedAtMillis = now,
                                        lastSyncedAtMillis = now
                                    )
                                }
                            )
                            localRepository?.markResetLogUndone(logId, true)
                            controlState.update {
                                it.copy(
                                    lastUndoableResetLogId = if (it.lastUndoableResetLogId == logId) null else it.lastUndoableResetLogId,
                                    cloudStatusMessage = "${restored.size} transaksi berhasil dipulihkan (Reset dibatalkan).",
                                    cloudErrorMessage = null
                                )
                            }
                        }
                        .onFailure { err ->
                            val now = System.currentTimeMillis()
                            localRepository?.upsertSyncMetadataBatch(
                                restored.map { tx ->
                                    SyncMetadataEntity(
                                        entityKey = SyncMetadataEntity.key(SyncEntityType.TRANSACTION, tx.id),
                                        entityType = SyncEntityType.TRANSACTION,
                                        entityId = tx.id,
                                        ownerProfileId = currentUserId,
                                        syncStatus = SyncRecordStatus.PENDING_SYNC,
                                        updatedAtMillis = now
                                    )
                                }
                            )
                            localRepository?.markResetLogUndone(logId, true)
                            controlState.update {
                                it.copy(cloudErrorMessage = extractFriendlyFirestoreError(err, "Dipulihkan lokal, menunggu sinkronisasi cloud."))
                            }
                        }
                }
            }
        }
    }

    fun dismissResetUndoBanner() {
        controlState.update { it.copy(lastUndoableResetLogId = null) }
    }

    // --- Wallets, Transfers & Legacy Allocation ---
    fun saveWallet(
        existingId: String?,
        name: String,
        walletType: WalletType,
        initialBalanceRupiah: Long,
        initialBalanceDateEpochDay: Long,
        ownerName: String,
        note: String
    ): Boolean {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return false
        val existing = existingId?.let { id -> uiState.value.wallets.firstOrNull { it.id == id } }
        val wallet = Wallet(
            id = existingId ?: "wallet_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            walletType = existing?.let {
                if (it.isBuiltIn) it.walletType else walletType
            } ?: walletType,
            initialBalanceRupiah = initialBalanceRupiah.coerceAtLeast(0L),
            initialBalanceDateEpochDay = initialBalanceDateEpochDay,
            ownerName = ownerName.trim(),
            note = note.trim(),
            isArchived = existing?.isArchived ?: false,
            isBuiltIn = existing?.isBuiltIn ?: false,
            isDemoData = controlState.value.isDemoMode
        )
        if (controlState.value.isDemoMode) {
            demoBundle.update { bundle ->
                val exists = bundle.wallets.any { it.id == wallet.id }
                val updated = if (exists) {
                    bundle.wallets.map { if (it.id == wallet.id) wallet else it }
                } else {
                    bundle.wallets + wallet
                }
                bundle.copy(wallets = updated)
            }
        } else {
            viewModelScope.launch {
                localRepository?.upsertWallet(wallet)
                controlState.update {
                    it.copy(
                        cloudStatusMessage = if (existingId == null) {
                            "Dompet \"$cleanName\" berhasil ditambahkan."
                        } else {
                            "Perubahan dompet \"$cleanName\" tersimpan."
                        },
                        cloudErrorMessage = null
                    )
                }
            }
        }
        return true
    }

    fun setDefaultWallet(walletId: String?) {
        if (walletId.isNullOrBlank()) {
            appPreferences.setDefaultWalletId(null)
            controlState.update {
                it.copy(
                    defaultWalletId = null,
                    cloudStatusMessage = "Dompet default dihapus. Anda dapat memilih dompet secara langsung setiap mencatat transaksi.",
                    cloudErrorMessage = null
                )
            }
            return
        }
        val target = uiState.value.wallets.firstOrNull { it.id == walletId && !it.isArchived }
        if (target == null) {
            controlState.update {
                it.copy(cloudErrorMessage = "Dompet tidak ditemukan atau sedang diarsipkan.", cloudStatusMessage = null)
            }
            return
        }
        appPreferences.setDefaultWalletId(target.id)
        controlState.update {
            it.copy(
                defaultWalletId = target.id,
                cloudStatusMessage = "Dompet \"${target.name}\" dijadikan dompet default.",
                cloudErrorMessage = null
            )
        }
    }

    fun toggleArchiveWallet(walletId: String, archive: Boolean) {
        val target = uiState.value.wallets.firstOrNull { it.id == walletId } ?: return
        if (archive && uiState.value.wallets.count { !it.isArchived && it.id != walletId } == 0) {
            controlState.update {
                it.copy(cloudErrorMessage = "Minimal harus ada satu dompet aktif.")
            }
            return
        }
        val clearDefault = archive && controlState.value.defaultWalletId == walletId
        if (clearDefault) {
            appPreferences.setDefaultWalletId(null)
        }
        if (controlState.value.isDemoMode) {
            demoBundle.update { bundle ->
                bundle.copy(wallets = bundle.wallets.map { if (it.id == walletId) it.copy(isArchived = archive) else it })
            }
            if (clearDefault) {
                controlState.update { it.copy(defaultWalletId = null) }
            }
        } else {
            viewModelScope.launch {
                localRepository?.setWalletArchived(walletId, archive)
                controlState.update {
                    it.copy(
                        defaultWalletId = if (clearDefault) null else it.defaultWalletId,
                        cloudStatusMessage = if (archive) {
                            "Dompet \"${target.name}\" diarsipkan. Semua riwayat transaksi tetap dipertahankan."
                        } else {
                            "Dompet \"${target.name}\" diaktifkan kembali."
                        },
                        cloudErrorMessage = null
                    )
                }
            }
        }
    }

    fun recordWalletTransfer(
        fromWalletId: String,
        toWalletId: String,
        amountRupiah: Long,
        dateEpochDay: Long,
        note: String,
        feeRupiah: Long = 0L,
        linkedGoalId: String? = null
    ): Boolean {
        if (fromWalletId.isBlank() || toWalletId.isBlank() || fromWalletId == toWalletId) {
            controlState.update { it.copy(cloudErrorMessage = "Pilih dompet asal dan tujuan yang berbeda.") }
            return false
        }
        if (amountRupiah <= 0L) {
            controlState.update { it.copy(cloudErrorMessage = "Nominal transfer harus lebih dari Rp0.") }
            return false
        }
        if (feeRupiah < 0L) {
            controlState.update { it.copy(cloudErrorMessage = "Biaya admin transfer tidak boleh negatif.") }
            return false
        }
        val cleanFee = feeRupiah
        val cleanGoalId = linkedGoalId?.takeIf { it.isNotBlank() }
        val isDemo = controlState.value.isDemoMode
        val transferId = "trf_${UUID.randomUUID().toString().take(8)}"
        val goalTitle = cleanGoalId?.let { gId ->
            uiState.value.goalSummaries.firstOrNull { it.goal.id == gId }?.goal?.title
        }
        val feeTx = if (cleanFee > 0L) {
            Transaction(
                id = "tx_fee_${UUID.randomUUID().toString().take(8)}",
                type = TransactionType.EXPENSE,
                amountRupiah = cleanFee,
                categoryId = "cat_transfer_fee",
                accountId = fromWalletId,
                dateEpochDay = dateEpochDay,
                note = "Biaya admin transfer" + if (note.isNotBlank()) ": ${note.trim()}" else "",
                isDemoData = isDemo,
                nature = TransactionNature.STANDARD,
                linkedGoalId = cleanGoalId,
                isWalletAllocated = true,
                linkedTransferId = transferId
            )
        } else null

        val allowed = validateAndReserveOutgoing(
            walletId = fromWalletId,
            principalRupiah = amountRupiah,
            feeRupiah = cleanFee,
            actionTitle = if (cleanGoalId != null) "Transfer Dana Tujuan" else "Transfer Antar Dompet",
            excludedDestinationWalletId = toWalletId,
            kind = ReservationKind.TRANSFER,
            primaryId = transferId,
            feeTxId = feeTx?.id
        )
        if (!allowed) return false

        val transfer = WalletTransfer(
            id = transferId,
            fromWalletId = fromWalletId,
            toWalletId = toWalletId,
            amountRupiah = amountRupiah,
            dateEpochDay = dateEpochDay,
            note = note.trim(),
            isDemoData = isDemo,
            feeRupiah = cleanFee,
            feeTransactionId = feeTx?.id,
            linkedGoalId = cleanGoalId
        )
        if (isDemo) {
            demoBundle.update { bundle ->
                bundle.copy(
                    walletTransfers = listOf(transfer) + bundle.walletTransfers,
                    transactions = if (feeTx != null) listOf(feeTx) + bundle.transactions else bundle.transactions
                )
            }
        } else {
            viewModelScope.launch {
                localRepository?.upsertWalletTransfer(transfer)
                if (feeTx != null) {
                    syncEntityWrite(
                        entityType = SyncEntityType.TRANSACTION,
                        entityId = feeTx.id,
                        localWrite = {
                            localRepository?.upsertTransaction(feeTx)
                            localRepository?.upsertTransactionMetadata(
                                txId = feeTx.id,
                                nature = TransactionNature.STANDARD,
                                linkedGoalId = cleanGoalId,
                                linkedTransferId = transferId
                            )
                        },
                        cloudWrite = { firestoreRepository.upsertTransaction(feeTx) }
                    )
                }
                val msg = buildString {
                    append("Transfer antar dompet dicatat (bukan pemasukan/pengeluaran konsumsi).")
                    if (goalTitle != null) append(" Ditautkan ke tujuan \"$goalTitle\".")
                    if (cleanFee > 0L) append(" Biaya admin dicatat sebagai transaksi terpisah.")
                }
                controlState.update {
                    it.copy(cloudStatusMessage = msg, cloudErrorMessage = null)
                }
            }
        }
        return true
    }

    fun deleteWalletTransfer(transferId: String) {
        val existing = uiState.value.walletTransfers.firstOrNull { it.id == transferId }
        val feeTxId = existing?.feeTransactionId
        if (controlState.value.isDemoMode) {
            demoBundle.update { bundle ->
                bundle.copy(
                    walletTransfers = bundle.walletTransfers.filterNot { it.id == transferId },
                    transactions = if (feeTxId != null) bundle.transactions.filterNot { it.id == feeTxId } else bundle.transactions
                )
            }
        } else {
            viewModelScope.launch {
                localRepository?.deleteWalletTransfer(transferId)
                if (feeTxId != null) {
                    syncEntityDelete(
                        entityType = SyncEntityType.TRANSACTION,
                        entityId = feeTxId,
                        localDelete = { localRepository?.deleteTransaction(feeTxId) },
                        cloudDelete = { firestoreRepository.deleteTransaction(feeTxId) }
                    )
                }
            }
        }
    }

    fun recordWalletReconciliation(
        walletId: String,
        actualBalanceRupiah: Long,
        reason: String,
        recordAdjustmentTx: Boolean,
        checkedDateEpochDay: Long = controlState.value.referenceDay
    ): Boolean {
        val walletBalance = uiState.value.walletBalances.firstOrNull { it.wallet.id == walletId } ?: return false
        val ledgerBalance = walletBalance.currentBalanceRupiah
        val discrepancy = actualBalanceRupiah - ledgerBalance
        val cleanReason = reason.trim()
        if (discrepancy != 0L && cleanReason.isBlank()) {
            controlState.update {
                it.copy(cloudErrorMessage = "Isi keterangan/alasan selisih sebelum menyimpan hasil pencocokan saldo.")
            }
            return false
        }
        val isDemo = controlState.value.isDemoMode
        val adjustmentTx = if (discrepancy != 0L && recordAdjustmentTx) {
            Transaction(
                id = "tx_rec_${UUID.randomUUID().toString().take(8)}",
                type = if (discrepancy > 0L) TransactionType.INCOME else TransactionType.EXPENSE,
                amountRupiah = kotlin.math.abs(discrepancy),
                categoryId = "cat_reconciliation",
                accountId = walletId,
                dateEpochDay = checkedDateEpochDay,
                note = "Penyesuaian rekonsiliasi (${walletBalance.wallet.name}): $cleanReason",
                isDemoData = isDemo,
                nature = TransactionNature.RECONCILIATION_ADJUSTMENT,
                isWalletAllocated = true
            )
        } else null

        val log = WalletReconciliationLog(
            id = "rec_${UUID.randomUUID().toString().take(8)}",
            walletId = walletId,
            ledgerBalanceRupiah = ledgerBalance,
            actualBalanceRupiah = actualBalanceRupiah,
            discrepancyRupiah = discrepancy,
            reason = cleanReason.ifBlank { "Saldo tercatat sesuai saldo aktual" },
            adjustmentTransactionId = adjustmentTx?.id,
            checkedDateEpochDay = checkedDateEpochDay,
            isDemoData = isDemo
        )

        if (isDemo) {
            val now = System.currentTimeMillis()
            demoBundle.update { b ->
                b.copy(
                    wallets = b.wallets.map { w ->
                        if (w.id == walletId) {
                            w.copy(
                                lastActualBalanceRupiah = actualBalanceRupiah,
                                lastReconciledEpochDay = checkedDateEpochDay,
                                lastReconciledAtMillis = now
                            )
                        } else w
                    },
                    walletReconciliations = listOf(log) + b.walletReconciliations,
                    transactions = if (adjustmentTx != null) listOf(adjustmentTx) + b.transactions else b.transactions
                )
            }
        } else {
            viewModelScope.launch {
                localRepository?.recordWalletReconciliation(
                    walletId = walletId,
                    actualBalanceRupiah = actualBalanceRupiah,
                    checkedDateEpochDay = checkedDateEpochDay,
                    log = log
                )
                if (adjustmentTx != null) {
                    syncEntityWrite(
                        entityType = SyncEntityType.TRANSACTION,
                        entityId = adjustmentTx.id,
                        localWrite = {
                            localRepository?.upsertTransaction(adjustmentTx)
                            localRepository?.upsertTransactionMetadata(
                                txId = adjustmentTx.id,
                                nature = TransactionNature.RECONCILIATION_ADJUSTMENT
                            )
                        },
                        cloudWrite = { firestoreRepository.upsertTransaction(adjustmentTx) }
                    )
                }
                controlState.update {
                    it.copy(
                        cloudStatusMessage = if (discrepancy == 0L) {
                            "Pencocokan saldo \"${walletBalance.wallet.name}\" tersimpan (cocok)."
                        } else if (adjustmentTx != null) {
                            "Pencocokan saldo & transaksi penyesuaian tersimpan."
                        } else {
                            "Hasil pencocokan selisih saldo dicatat tanpa mengubah transaksi lama."
                        },
                        cloudErrorMessage = null
                    )
                }
            }
        }
        return true
    }

    fun allocateLegacyTransaction(txId: String, targetWalletId: String) {
        val targetWallet = uiState.value.wallets.firstOrNull { it.id == targetWalletId } ?: return
        if (controlState.value.isDemoMode) {
            demoBundle.update { bundle ->
                bundle.copy(
                    transactions = bundle.transactions.map { tx ->
                        if (tx.id == txId) tx.copy(accountId = targetWalletId, isWalletAllocated = true) else tx
                    }
                )
            }
            return
        }
        val currentTx = uiState.value.transactions.firstOrNull { it.id == txId } ?: return
        val updatedTx = currentTx.copy(accountId = targetWalletId, isWalletAllocated = true)
        viewModelScope.launch {
            if (isOfflineMode) {
                localRepository?.allocateTransactionToWallet(txId, targetWalletId)
            } else {
                syncEntityWrite(
                    entityType = SyncEntityType.TRANSACTION,
                    entityId = updatedTx.id,
                    localWrite = { localRepository?.allocateTransactionToWallet(txId, targetWalletId) },
                    cloudWrite = { firestoreRepository.upsertTransaction(updatedTx) },
                    offlineQueuedMessage = "Alokasi ke \"${targetWallet.name}\" tersimpan lokal, menunggu sinkronisasi.",
                    onCloudSuccess = { recentlySyncedTxOverrides.update { it + (updatedTx.id to updatedTx) } }
                )
            }
            controlState.update {
                it.copy(
                    cloudStatusMessage = "Transaksi dialokasikan ke \"${targetWallet.name}\" tanpa mengubah nilai atau riwayatnya.",
                    cloudErrorMessage = null
                )
            }
        }
    }

    fun allocateLegacyTransactionsBatch(txIds: List<String>, targetWalletId: String) {
        if (txIds.isEmpty()) return
        val targetWallet = uiState.value.wallets.firstOrNull { it.id == targetWalletId } ?: return
        if (controlState.value.isDemoMode) {
            val idSet = txIds.toSet()
            demoBundle.update { bundle ->
                bundle.copy(
                    transactions = bundle.transactions.map { tx ->
                        if (tx.id in idSet) tx.copy(accountId = targetWalletId, isWalletAllocated = true) else tx
                    }
                )
            }
            return
        }
        val matchingTxs = uiState.value.transactions.filter { it.id in txIds.toSet() }
        viewModelScope.launch {
            localRepository?.allocateTransactionsBatchToWallet(txIds, targetWalletId)
            if (!isOfflineMode) {
                matchingTxs.forEach { tx ->
                    val updated = tx.copy(accountId = targetWalletId, isWalletAllocated = true)
                    syncEntityWrite(
                        entityType = SyncEntityType.TRANSACTION,
                        entityId = updated.id,
                        localWrite = { localRepository?.allocateTransactionToWallet(updated.id, targetWalletId) },
                        cloudWrite = { firestoreRepository.upsertTransaction(updated) },
                        onCloudSuccess = { recentlySyncedTxOverrides.update { it + (updated.id to updated) } }
                    )
                }
            }
            controlState.update {
                it.copy(
                    cloudStatusMessage = "${txIds.size} transaksi dialokasikan ke \"${targetWallet.name}\".",
                    cloudErrorMessage = null
                )
            }
        }
    }

    // --- Transactions ---
    fun saveTransaction(
        existingId: String?,
        type: TransactionType,
        amountRupiah: Long,
        categoryId: String,
        accountId: String,
        dateEpochDay: Long,
        note: String,
        isRecurring: Boolean,
        recurrenceFrequency: RecurrenceFrequency?,
        linkedDebtId: String? = null,
        createDebtFromLoan: Boolean = false,
        loanPartyName: String = "",
        loanDueDateEpochDay: Long? = null,
        loanPriority: DebtPriority = DebtPriority.MEDIUM,
        clientTransactionId: String? = null
    ): Boolean {
        val isDemo = controlState.value.isDemoMode
        val categoryLookup = (uiState.value.categories + SampleFinanceData.systemTransferCategories).associateBy { it.id }
        val selectedCat = categoryLookup[categoryId]
        val existingTx = existingId?.let { findTransactionById(it) }
        val validWalletIds = uiState.value.wallets
            .filter { !it.isArchived || it.id == existingTx?.accountId }
            .map { it.id }
            .toSet()

        val cleanDigits = if (amountRupiah > 0L) amountRupiah.toString() else ""
        val validation = TransactionValidator.validateComplete(
            rawDigits = cleanDigits,
            dateEpochDay = dateEpochDay,
            selectedCategory = selectedCat,
            expectedType = type,
            accountId = accountId,
            validAccountIds = validWalletIds,
            todayEpochDay = controlState.value.referenceDay
        )
        if (!validation.isValid || selectedCat == null) {
            val errMsg = validation.walletError
                ?: validation.categoryError
                ?: validation.amountError
                ?: validation.dateError
                ?: "Periksa kembali nominal, kategori, dompet tujuan, dan tanggal."
            controlState.update { it.copy(cloudErrorMessage = errMsg, cloudStatusMessage = null) }
            return false
        }

        val effectiveNature = when {
            type == TransactionType.INCOME &&
                (categoryId == "cat_loan_receipt" || selectedCat.incomeRole == CategoryIncomeRole.LOAN_RECEIPT) ->
                TransactionNature.LOAN_RECEIPT
            categoryId == "cat_debt_payment" -> TransactionNature.DEBT_PAYMENT
            categoryId == "cat_goal_transfer" -> TransactionNature.GOAL_TRANSFER
            else -> TransactionNature.STANDARD
        }

        val effectiveFreq = if (isRecurring) (recurrenceFrequency ?: RecurrenceFrequency.MONTHLY) else null
        val nextDue = if (isRecurring && effectiveFreq != null) {
            DateUtils.nextRecurrenceEpochDay(dateEpochDay, effectiveFreq)
        } else null

        var createdDebtItem: DebtItem? = null
        val resolvedLinkedDebtId: String? = when (effectiveNature) {
            TransactionNature.LOAN_RECEIPT -> {
                when {
                    !linkedDebtId.isNullOrBlank() -> linkedDebtId
                    createDebtFromLoan && existingTx?.linkedDebtId == null -> {
                        val newDebtId = "debt_loan_${UUID.randomUUID().toString().take(8)}"
                        createdDebtItem = DebtItem(
                            id = newDebtId,
                            kind = DebtKind.DEBT,
                            partyName = loanPartyName.trim().ifBlank {
                                note.trim().take(50).ifBlank { "Penerimaan Pinjaman" }
                            },
                            initialPrincipalRupiah = amountRupiah,
                            dueDateEpochDay = loanDueDateEpochDay,
                            scheduleLabel = "Dari penerimaan pinjaman",
                            note = note.trim().ifBlank { "Ditautkan dari transaksi penerimaan pinjaman" },
                            isDemoData = isDemo,
                            priority = loanPriority
                        )
                        newDebtId
                    }
                    else -> existingTx?.linkedDebtId
                }
            }
            TransactionNature.DEBT_PAYMENT -> linkedDebtId ?: existingTx?.linkedDebtId
            else -> null
        }

        val resolvedLinkedGoalId = if (effectiveNature == TransactionNature.GOAL_TRANSFER) {
            existingTx?.linkedGoalId
        } else null

        val txId = existingId?.takeIf { it.isNotBlank() }
            ?: clientTransactionId?.takeIf { it.isNotBlank() }
            ?: "tx_${UUID.randomUUID().toString().take(8)}"
        val tx = Transaction(
            id = txId,
            type = type,
            amountRupiah = amountRupiah,
            categoryId = categoryId,
            accountId = accountId,
            dateEpochDay = dateEpochDay,
            note = note.trim(),
            isRecurring = isRecurring,
            recurrenceFrequency = effectiveFreq,
            nextDueEpochDay = nextDue,
            isDemoData = isDemo,
            nature = effectiveNature,
            linkedDebtId = resolvedLinkedDebtId,
            linkedGoalId = resolvedLinkedGoalId,
            isWalletAllocated = true
        )

        if (type == TransactionType.EXPENSE) {
            val editingCredit = if (
                existingTx != null &&
                existingTx.type == TransactionType.EXPENSE &&
                existingTx.isWalletAllocated &&
                existingTx.accountId == accountId
            ) {
                existingTx.amountRupiah
            } else {
                0L
            }
            val allowed = validateAndReserveOutgoing(
                walletId = accountId,
                principalRupiah = amountRupiah,
                actionTitle = "Pengeluaran (${selectedCat.name})",
                editingExistingDebitRupiah = editingCredit,
                kind = ReservationKind.TX,
                primaryId = tx.id,
                expectedTxAmount = tx.amountRupiah,
                dedupKey = clientTransactionId?.takeIf { it.isNotBlank() }
            )
            if (!allowed) return false
        } else if (!clientTransactionId.isNullOrBlank()) {
            val dupAlreadyInFlight = synchronized(transactionSaveLock) {
                tx.id in inFlightTransactionSaveIds
            }
            if (dupAlreadyInFlight) return false
        }

        if (isDemo) {
            demoBundle.update { bundle ->
                val updatedTxs = if (bundle.transactions.any { it.id == tx.id }) {
                    bundle.transactions.map { if (it.id == tx.id) tx else it }
                } else {
                    listOf(tx) + bundle.transactions
                }
                val updatedDebts = if (createdDebtItem != null && bundle.debts.none { it.id == createdDebtItem!!.id }) {
                    bundle.debts + createdDebtItem!!
                } else {
                    bundle.debts
                }
                bundle.copy(transactions = updatedTxs, debts = updatedDebts)
            }
        } else {
            val acquired = synchronized(transactionSaveLock) {
                inFlightTransactionSaveIds.add(tx.id)
            }
            if (!acquired) {
                return false
            }
            viewModelScope.launch {
                try {
                    syncEntityWrite(
                        entityType = SyncEntityType.TRANSACTION,
                        entityId = tx.id,
                        localWrite = {
                            localRepository?.upsertTransaction(tx)
                            if (effectiveNature != TransactionNature.STANDARD ||
                                resolvedLinkedDebtId != null ||
                                resolvedLinkedGoalId != null
                            ) {
                                localRepository?.upsertTransactionMetadata(
                                    txId = tx.id,
                                    nature = effectiveNature,
                                    linkedDebtId = resolvedLinkedDebtId,
                                    linkedGoalId = resolvedLinkedGoalId
                                )
                            } else {
                                localRepository?.deleteTransactionMetadataByIds(listOf(tx.id))
                            }
                        },
                        cloudWrite = { firestoreRepository.upsertTransaction(tx) },
                        offlineQueuedMessage = "Transaksi tersimpan lokal. Menunggu sinkronisasi ke cloud.",
                        onCloudSuccess = {
                            recentlySyncedTxOverrides.update { it + (tx.id to tx) }
                        }
                    )
                    if (createdDebtItem != null) {
                        val newDebt = createdDebtItem!!
                        syncEntityWrite(
                            entityType = SyncEntityType.DEBT,
                            entityId = newDebt.id,
                            localWrite = { localRepository?.upsertDebt(newDebt) },
                            cloudWrite = { firestoreRepository.upsertDebt(newDebt) },
                            offlineQueuedMessage = "Utang tertaut tersimpan lokal. Menunggu sinkronisasi."
                        )
                    }
                } finally {
                    synchronized(transactionSaveLock) {
                        inFlightTransactionSaveIds.remove(tx.id)
                    }
                }
            }
        }
        return true
    }

    fun deleteTransaction(transactionId: String) {
        if (controlState.value.isDemoMode) {
            demoBundle.update { b -> b.copy(transactions = b.transactions.filterNot { it.id == transactionId }) }
        } else {
            viewModelScope.launch {
                syncEntityDelete(
                    entityType = SyncEntityType.TRANSACTION,
                    entityId = transactionId,
                    localDelete = { localRepository?.deleteTransaction(transactionId) },
                    cloudDelete = { firestoreRepository.deleteTransaction(transactionId) }
                )
            }
        }
    }

    fun approveRecurringProposal(proposal: RecurringDueProposal): Boolean {
        val template = proposal.templateTransaction
        val freq = template.recurrenceFrequency ?: return false
        val today = controlState.value.referenceDay
        val recordedDate = minOf(proposal.dueEpochDay, today)
        val nextDue = DateUtils.nextRecurrenceEpochDay(proposal.dueEpochDay, freq)

        val approvedTx = Transaction(
            id = "tx_rec_${UUID.randomUUID().toString().take(8)}",
            type = template.type,
            amountRupiah = template.amountRupiah,
            categoryId = template.categoryId,
            accountId = template.accountId,
            dateEpochDay = recordedDate,
            note = if (template.note.isNotBlank()) "${template.note} (Berulang disetujui)" else "Transaksi berulang disetujui",
            isRecurring = false,
            recurrenceFrequency = null,
            nextDueEpochDay = null,
            isDemoData = controlState.value.isDemoMode
        )
        if (template.type == TransactionType.EXPENSE) {
            val allowed = validateAndReserveOutgoing(
                walletId = template.accountId,
                principalRupiah = template.amountRupiah,
                actionTitle = "Transaksi Berulang (${proposal.categoryName})",
                kind = ReservationKind.TX,
                primaryId = approvedTx.id,
                expectedTxAmount = approvedTx.amountRupiah
            )
            if (!allowed) return false
        }
        val updatedTemplate = template.copy(nextDueEpochDay = nextDue)

        if (controlState.value.isDemoMode) {
            demoBundle.update { b ->
                b.copy(
                    transactions = listOf(approvedTx) + b.transactions.map {
                        if (it.id == template.id) updatedTemplate else it
                    }
                )
            }
        } else {
            viewModelScope.launch {
                syncEntityWrite(
                    entityType = SyncEntityType.TRANSACTION,
                    entityId = approvedTx.id,
                    localWrite = { localRepository?.upsertTransaction(approvedTx) },
                    cloudWrite = { firestoreRepository.upsertTransaction(approvedTx) },
                    onCloudSuccess = { recentlySyncedTxOverrides.update { it + (approvedTx.id to approvedTx) } }
                )
                syncEntityWrite(
                    entityType = SyncEntityType.TRANSACTION,
                    entityId = updatedTemplate.id,
                    localWrite = { localRepository?.upsertTransaction(updatedTemplate) },
                    cloudWrite = { firestoreRepository.upsertTransaction(updatedTemplate) },
                    onCloudSuccess = { recentlySyncedTxOverrides.update { it + (updatedTemplate.id to updatedTemplate) } }
                )
            }
        }
        return true
    }

    fun skipRecurringProposal(proposal: RecurringDueProposal) {
        val template = proposal.templateTransaction
        val freq = template.recurrenceFrequency ?: return
        val nextDue = DateUtils.nextRecurrenceEpochDay(proposal.dueEpochDay, freq)
        val updatedTemplate = template.copy(nextDueEpochDay = nextDue)

        if (controlState.value.isDemoMode) {
            demoBundle.update { b ->
                b.copy(transactions = b.transactions.map { if (it.id == template.id) updatedTemplate else it })
            }
        } else {
            viewModelScope.launch {
                syncEntityWrite(
                    entityType = SyncEntityType.TRANSACTION,
                    entityId = updatedTemplate.id,
                    localWrite = { localRepository?.upsertTransaction(updatedTemplate) },
                    cloudWrite = { firestoreRepository.upsertTransaction(updatedTemplate) },
                    onCloudSuccess = { recentlySyncedTxOverrides.update { it + (updatedTemplate.id to updatedTemplate) } }
                )
            }
        }
    }

    // --- Budgets ---
    fun upsertBudget(categoryId: String, limitRupiah: Long) {
        if (limitRupiah <= 0L) return
        val isDemo = controlState.value.isDemoMode
        val existing = uiState.value.budgets.firstOrNull { it.categoryId == categoryId }
        val budget = BudgetItem(
            id = existing?.id ?: "bgt_$categoryId",
            categoryId = categoryId,
            limitRupiah = limitRupiah,
            isDemoData = isDemo
        )
        if (isDemo) {
            demoBundle.update { b ->
                val list = if (b.budgets.any { it.id == budget.id }) {
                    b.budgets.map { if (it.id == budget.id) budget else it }
                } else b.budgets + budget
                b.copy(budgets = list)
            }
        } else {
            viewModelScope.launch {
                syncEntityWrite(
                    entityType = SyncEntityType.BUDGET,
                    entityId = budget.id,
                    localWrite = { localRepository?.upsertBudget(budget) },
                    cloudWrite = { firestoreRepository.upsertBudget(budget) }
                )
            }
        }
    }

    fun deleteBudget(budgetId: String) {
        if (controlState.value.isDemoMode) {
            demoBundle.update { b -> b.copy(budgets = b.budgets.filterNot { it.id == budgetId }) }
        } else {
            viewModelScope.launch {
                syncEntityDelete(
                    entityType = SyncEntityType.BUDGET,
                    entityId = budgetId,
                    localDelete = { localRepository?.deleteBudget(budgetId) },
                    cloudDelete = { firestoreRepository.deleteBudget(budgetId) }
                )
            }
        }
    }

    // --- Debts & Payments (Strictly Private to UID, NEVER Auto-Shared) ---
    fun saveDebt(
        existingId: String?,
        kind: DebtKind,
        partyName: String,
        initialPrincipalRupiah: Long,
        dueDateEpochDay: Long?,
        scheduleLabel: String,
        note: String,
        priority: DebtPriority = DebtPriority.MEDIUM,
        monthlyInterestPercent: Double? = null,
        latePenaltyRupiah: Long? = null,
        minimumPaymentRupiah: Long? = null,
        sourceWalletId: String? = null,
        deductFromWalletOnCreate: Boolean = false
    ): Boolean {
        if (partyName.isBlank()) {
            controlState.update { it.copy(cloudErrorMessage = "Nama pihak wajib diisi.") }
            return false
        }
        if (initialPrincipalRupiah <= 0L) {
            controlState.update { it.copy(cloudErrorMessage = "Nominal pokok harus lebih dari Rp 0.") }
            return false
        }
        val isDemo = controlState.value.isDemoMode
        val existing = existingId?.let { id ->
            uiState.value.debtSummaries.firstOrNull { it.debt.id == id }?.debt
        }
        val debtId = existingId ?: "debt_${UUID.randomUUID().toString().take(8)}"
        val shouldCreateDisbursement = existingId == null &&
            kind == DebtKind.RECEABLE &&
            deductFromWalletOnCreate &&
            !sourceWalletId.isNullOrBlank()

        val disburseTx = if (shouldCreateDisbursement) {
            Transaction(
                id = "tx_rcvb_${UUID.randomUUID().toString().take(8)}",
                type = TransactionType.EXPENSE,
                amountRupiah = initialPrincipalRupiah,
                categoryId = "cat_receivable_disbursement",
                accountId = sourceWalletId!!,
                dateEpochDay = controlState.value.referenceDay,
                note = "Pemberian piutang kepada ${partyName.trim()}",
                isDemoData = isDemo,
                nature = TransactionNature.RECEIVABLE_DISBURSEMENT,
                linkedDebtId = debtId,
                isWalletAllocated = true
            )
        } else null

        if (disburseTx != null) {
            val allowed = validateAndReserveOutgoing(
                walletId = disburseTx.accountId,
                principalRupiah = initialPrincipalRupiah,
                actionTitle = "Pemberian Pinjaman / Piutang (${partyName.trim()})",
                kind = ReservationKind.TX,
                primaryId = disburseTx.id,
                expectedTxAmount = disburseTx.amountRupiah
            )
            if (!allowed) return false
        }

        val item = DebtItem(
            id = debtId,
            kind = kind,
            partyName = partyName.trim(),
            initialPrincipalRupiah = initialPrincipalRupiah,
            dueDateEpochDay = dueDateEpochDay,
            scheduleLabel = scheduleLabel.trim().ifBlank { "Jadwal fleksibel" },
            note = note.trim(),
            isDemoData = isDemo,
            priority = priority,
            monthlyInterestPercent = monthlyInterestPercent?.takeIf { it > 0.0 },
            latePenaltyRupiah = latePenaltyRupiah?.takeIf { it > 0L },
            minimumPaymentRupiah = minimumPaymentRupiah?.takeIf { it > 0L },
            sourceWalletId = disburseTx?.accountId ?: existing?.sourceWalletId,
            disbursementTransactionId = disburseTx?.id ?: existing?.disbursementTransactionId
        )
        if (isDemo) {
            demoBundle.update { b ->
                val list = if (existingId != null && b.debts.any { it.id == existingId }) {
                    b.debts.map { if (it.id == existingId) item else it }
                } else b.debts + item
                b.copy(
                    debts = list,
                    transactions = if (disburseTx != null) listOf(disburseTx) + b.transactions else b.transactions
                )
            }
        } else {
            viewModelScope.launch {
                syncEntityWrite(
                    entityType = SyncEntityType.DEBT,
                    entityId = item.id,
                    localWrite = { localRepository?.upsertDebt(item) },
                    cloudWrite = { firestoreRepository.upsertDebt(item) }
                )
                if (disburseTx != null) {
                    syncEntityWrite(
                        entityType = SyncEntityType.TRANSACTION,
                        entityId = disburseTx.id,
                        localWrite = {
                            localRepository?.upsertTransaction(disburseTx)
                            localRepository?.upsertTransactionMetadata(
                                txId = disburseTx.id,
                                nature = TransactionNature.RECEIVABLE_DISBURSEMENT,
                                linkedDebtId = debtId
                            )
                        },
                        cloudWrite = { firestoreRepository.upsertTransaction(disburseTx) }
                    )
                }
            }
        }
        return true
    }

    fun deleteDebt(debtId: String) {
        if (controlState.value.isDemoMode) {
            demoBundle.update { b ->
                b.copy(
                    debts = b.debts.filterNot { it.id == debtId },
                    debtPayments = b.debtPayments.filterNot { it.debtId == debtId }
                )
            }
        } else {
            viewModelScope.launch {
                syncEntityDelete(
                    entityType = SyncEntityType.DEBT,
                    entityId = debtId,
                    localDelete = { localRepository?.deleteDebt(debtId) },
                    cloudDelete = { firestoreRepository.deleteDebt(debtId) }
                )
            }
        }
    }

    fun recordDebtPayment(
        debtId: String,
        amountRupiah: Long,
        paidDateEpochDay: Long,
        note: String,
        alsoRecordTransaction: Boolean,
        accountId: String,
        interestOrFeeRupiah: Long = 0L
    ): Boolean {
        if (amountRupiah <= 0L) {
            controlState.update { it.copy(cloudErrorMessage = "Nominal pembayaran harus lebih dari Rp 0.") }
            return false
        }
        if (interestOrFeeRupiah < 0L) {
            controlState.update { it.copy(cloudErrorMessage = "Bunga/biaya tidak boleh negatif.") }
            return false
        }
        val isDemo = controlState.value.isDemoMode
        val cleanInterest = interestOrFeeRupiah
        val targetDebt = uiState.value.debtSummaries.firstOrNull { it.debt.id == debtId }?.debt ?: return false
        val payment = DebtPayment(
            id = "dp_${UUID.randomUUID().toString().take(8)}",
            debtId = debtId,
            amountRupiah = amountRupiah,
            paidDateEpochDay = paidDateEpochDay,
            note = note.trim(),
            isDemoData = isDemo,
            interestOrFeeRupiah = cleanInterest,
            walletId = if (alsoRecordTransaction) accountId else null
        )
        val isDebt = targetDebt.kind == DebtKind.DEBT
        val optionalTx = if (alsoRecordTransaction) {
            Transaction(
                id = "tx_debt_${UUID.randomUUID().toString().take(8)}",
                type = if (isDebt) TransactionType.EXPENSE else TransactionType.INCOME,
                amountRupiah = amountRupiah,
                categoryId = "cat_debt_payment",
                accountId = accountId,
                dateEpochDay = paidDateEpochDay,
                note = if (isDebt) {
                    "Cicilan pokok utang: ${targetDebt.partyName}"
                } else {
                    "Pengembalian pokok piutang: ${targetDebt.partyName}"
                },
                isDemoData = isDemo,
                nature = TransactionNature.DEBT_PAYMENT,
                linkedDebtId = debtId,
                isWalletAllocated = true
            )
        } else null

        val optionalInterestTx = if (alsoRecordTransaction && cleanInterest > 0L) {
            Transaction(
                id = "tx_dint_${UUID.randomUUID().toString().take(8)}",
                type = if (isDebt) TransactionType.EXPENSE else TransactionType.INCOME,
                amountRupiah = cleanInterest,
                categoryId = if (isDebt) "cat_bills" else "cat_receivable_interest",
                accountId = accountId,
                dateEpochDay = paidDateEpochDay,
                note = if (isDebt) {
                    "Bunga/denda utang: ${targetDebt.partyName}"
                } else {
                    "Bunga/biaya piutang: ${targetDebt.partyName}"
                },
                isDemoData = isDemo,
                nature = if (isDebt) TransactionNature.STANDARD else TransactionNature.RECEIVABLE_INTEREST,
                linkedDebtId = debtId,
                isWalletAllocated = true
            )
        } else null

        if (alsoRecordTransaction && isDebt && optionalTx != null) {
            val allowed = validateAndReserveOutgoing(
                walletId = accountId,
                principalRupiah = amountRupiah,
                feeRupiah = cleanInterest,
                actionTitle = "Pembayaran Utang (${targetDebt.partyName})",
                kind = ReservationKind.TX,
                primaryId = optionalTx.id,
                expectedTxAmount = optionalTx.amountRupiah,
                feeTxId = optionalInterestTx?.id
            )
            if (!allowed) return false
        }

        if (isDemo) {
            val extraTxs = listOfNotNull(optionalTx, optionalInterestTx)
            demoBundle.update { b ->
                b.copy(
                    debtPayments = listOf(payment) + b.debtPayments,
                    transactions = extraTxs + b.transactions
                )
            }
        } else {
            viewModelScope.launch {
                syncEntityWrite(
                    entityType = SyncEntityType.DEBT_PAYMENT,
                    entityId = payment.id,
                    localWrite = { localRepository?.upsertDebtPayment(payment) },
                    cloudWrite = { firestoreRepository.upsertDebtPayment(payment) }
                )
                if (optionalTx != null) {
                    syncEntityWrite(
                        entityType = SyncEntityType.TRANSACTION,
                        entityId = optionalTx.id,
                        localWrite = {
                            localRepository?.upsertTransaction(optionalTx)
                            localRepository?.upsertTransactionMetadata(
                                txId = optionalTx.id,
                                nature = TransactionNature.DEBT_PAYMENT,
                                linkedDebtId = debtId
                            )
                        },
                        cloudWrite = { firestoreRepository.upsertTransaction(optionalTx) }
                    )
                }
                if (optionalInterestTx != null) {
                    syncEntityWrite(
                        entityType = SyncEntityType.TRANSACTION,
                        entityId = optionalInterestTx.id,
                        localWrite = {
                            localRepository?.upsertTransaction(optionalInterestTx)
                            localRepository?.upsertTransactionMetadata(
                                txId = optionalInterestTx.id,
                                nature = optionalInterestTx.nature,
                                linkedDebtId = debtId
                            )
                        },
                        cloudWrite = { firestoreRepository.upsertTransaction(optionalInterestTx) }
                    )
                }
            }
        }
        return true
    }

    // --- Goals & Contributions ---
    fun saveGoal(
        existingId: String?,
        title: String,
        categoryLabel: String,
        targetRupiah: Long,
        initialCollectedRupiah: Long,
        targetDateEpochDay: Long?
    ) {
        if (title.isBlank() || targetRupiah <= 0L) return
        val isDemo = controlState.value.isDemoMode
        val goalId = existingId ?: "goal_${UUID.randomUUID().toString().take(8)}"
        val goal = GoalItem(
            id = goalId,
            title = title.trim(),
            categoryLabel = categoryLabel.trim().ifBlank { "Tabungan Keluarga" },
            targetRupiah = targetRupiah,
            targetDateEpochDay = targetDateEpochDay,
            isDemoData = isDemo
        )
        val initialContrib = if (existingId == null && initialCollectedRupiah > 0L) {
            GoalContribution(
                id = "gc_${UUID.randomUUID().toString().take(8)}",
                goalId = goalId,
                amountRupiah = initialCollectedRupiah,
                dateEpochDay = controlState.value.referenceDay,
                note = "Saldo awal target",
                isDemoData = isDemo
            )
        } else null

        if (isDemo) {
            demoBundle.update { b ->
                val list = if (existingId != null && b.goals.any { it.id == existingId }) {
                    b.goals.map { if (it.id == existingId) goal else it }
                } else b.goals + goal
                b.copy(
                    goals = list,
                    goalContributions = if (initialContrib != null) b.goalContributions + initialContrib else b.goalContributions
                )
            }
        } else {
            viewModelScope.launch {
                val goalSynced = syncEntityWrite(
                    entityType = SyncEntityType.GOAL,
                    entityId = goal.id,
                    localWrite = { localRepository?.upsertGoal(goal) },
                    cloudWrite = { firestoreRepository.upsertGoal(goal) }
                )
                if (initialContrib != null && (goalSynced || isOfflineMode)) {
                    syncEntityWrite(
                        entityType = SyncEntityType.GOAL_CONTRIBUTION,
                        entityId = initialContrib.id,
                        localWrite = { localRepository?.upsertGoalContribution(initialContrib) },
                        cloudWrite = { firestoreRepository.upsertGoalContribution(initialContrib) }
                    )
                } else if (initialContrib != null) {
                    localRepository?.upsertGoalContribution(initialContrib)
                    localRepository?.markSyncStatus(
                        entityType = SyncEntityType.GOAL_CONTRIBUTION,
                        entityId = initialContrib.id,
                        ownerProfileId = currentUserId,
                        syncStatus = SyncRecordStatus.PENDING_SYNC
                    )
                }
            }
        }
    }

    fun addGoalContribution(
        goalId: String,
        amountRupiah: Long,
        note: String,
        sourceAccountId: String? = null
    ): Boolean {
        if (amountRupiah <= 0L) {
            controlState.update { it.copy(cloudErrorMessage = "Nominal setoran harus lebih dari Rp 0.") }
            return false
        }
        val isDemo = controlState.value.isDemoMode
        val today = controlState.value.referenceDay
        val goalTitle = uiState.value.goalSummaries.firstOrNull { it.goal.id == goalId }?.goal?.title ?: "Target Dana"
        val cleanNote = note.trim().ifBlank { "Setoran target dana" }
        val contrib = GoalContribution(
            id = "gc_${UUID.randomUUID().toString().take(8)}",
            goalId = goalId,
            amountRupiah = amountRupiah,
            dateEpochDay = today,
            note = cleanNote,
            isDemoData = isDemo
        )
        val transferTx = sourceAccountId?.takeIf { it.isNotBlank() }?.let { accId ->
            Transaction(
                id = "tx_goal_${UUID.randomUUID().toString().take(8)}",
                type = TransactionType.EXPENSE,
                amountRupiah = amountRupiah,
                categoryId = "cat_goal_transfer",
                accountId = accId,
                dateEpochDay = today,
                note = "Transfer target $goalTitle: $cleanNote",
                isDemoData = isDemo,
                nature = TransactionNature.GOAL_TRANSFER,
                linkedGoalId = goalId
            )
        }

        if (transferTx != null) {
            val allowed = validateAndReserveOutgoing(
                walletId = transferTx.accountId,
                principalRupiah = amountRupiah,
                actionTitle = "Setoran Target ($goalTitle)",
                kind = ReservationKind.TX,
                primaryId = transferTx.id,
                expectedTxAmount = transferTx.amountRupiah
            )
            if (!allowed) return false
        }

        if (isDemo) {
            demoBundle.update { b ->
                b.copy(
                    goalContributions = listOf(contrib) + b.goalContributions,
                    transactions = if (transferTx != null) listOf(transferTx) + b.transactions else b.transactions
                )
            }
        } else {
            viewModelScope.launch {
                syncEntityWrite(
                    entityType = SyncEntityType.GOAL_CONTRIBUTION,
                    entityId = contrib.id,
                    localWrite = { localRepository?.upsertGoalContribution(contrib) },
                    cloudWrite = { firestoreRepository.upsertGoalContribution(contrib) }
                )
                if (transferTx != null) {
                    syncEntityWrite(
                        entityType = SyncEntityType.TRANSACTION,
                        entityId = transferTx.id,
                        localWrite = {
                            localRepository?.upsertTransaction(transferTx)
                            localRepository?.upsertTransactionMetadata(
                                txId = transferTx.id,
                                nature = TransactionNature.GOAL_TRANSFER,
                                linkedGoalId = goalId
                            )
                        },
                        cloudWrite = { firestoreRepository.upsertTransaction(transferTx) }
                    )
                }
            }
        }
        return true
    }

    fun addGoalAllocation(
        goalId: String,
        walletId: String,
        amountRupiah: Long,
        note: String
    ): Boolean {
        if (amountRupiah <= 0L || walletId.isBlank()) return false
        val isDemo = controlState.value.isDemoMode
        val allocation = GoalAllocation(
            id = "galloc_${UUID.randomUUID().toString().take(8)}",
            goalId = goalId,
            walletId = walletId,
            amountRupiah = amountRupiah,
            dateEpochDay = controlState.value.referenceDay,
            note = note.trim().ifBlank { "Alokasi virtual di dompet" },
            isDemoData = isDemo
        )
        if (isDemo) {
            demoBundle.update { b ->
                b.copy(goalAllocations = listOf(allocation) + b.goalAllocations)
            }
        } else {
            viewModelScope.launch {
                localRepository?.upsertGoalAllocation(allocation)
                controlState.update {
                    it.copy(
                        cloudStatusMessage = "Alokasi virtual tujuan dicatat. Saldo dompet nyata tidak berpindah.",
                        cloudErrorMessage = null
                    )
                }
            }
        }
        return true
    }

    fun deleteGoalAllocation(allocationId: String) {
        if (controlState.value.isDemoMode) {
            demoBundle.update { b -> b.copy(goalAllocations = b.goalAllocations.filterNot { it.id == allocationId }) }
        } else {
            viewModelScope.launch {
                localRepository?.deleteGoalAllocation(allocationId)
            }
        }
    }

    fun recordGoalRealTransfer(
        goalId: String,
        fromWalletId: String,
        toWalletId: String,
        amountRupiah: Long,
        dateEpochDay: Long = controlState.value.referenceDay,
        feeRupiah: Long = 0L,
        note: String
    ): Boolean {
        val goalTitle = uiState.value.goalSummaries.firstOrNull { it.goal.id == goalId }?.goal?.title ?: "Tujuan Dana"
        val resolvedNote = note.trim().ifBlank { "Transfer nyata untuk $goalTitle" }
        return recordWalletTransfer(
            fromWalletId = fromWalletId,
            toWalletId = toWalletId,
            amountRupiah = amountRupiah,
            dateEpochDay = dateEpochDay,
            note = resolvedNote,
            feeRupiah = feeRupiah,
            linkedGoalId = goalId
        )
    }

    fun recordGoalUsage(
        goalId: String,
        walletId: String,
        amountRupiah: Long,
        dateEpochDay: Long = controlState.value.referenceDay,
        note: String,
        alsoRecordExpenseTx: Boolean = false,
        categoryId: String = "cat_groceries"
    ): Boolean {
        if (amountRupiah <= 0L || walletId.isBlank()) return false
        val isDemo = controlState.value.isDemoMode
        val goalTitle = uiState.value.goalSummaries.firstOrNull { it.goal.id == goalId }?.goal?.title ?: "Tujuan Dana"
        val cleanNote = note.trim().ifBlank { "Pemakaian dana $goalTitle" }
        val expenseTx = if (alsoRecordExpenseTx) {
            Transaction(
                id = "tx_guse_${UUID.randomUUID().toString().take(8)}",
                type = TransactionType.EXPENSE,
                amountRupiah = amountRupiah,
                categoryId = categoryId,
                accountId = walletId,
                dateEpochDay = dateEpochDay,
                note = "Penggunaan tujuan $goalTitle: $cleanNote",
                isDemoData = isDemo,
                nature = TransactionNature.GOAL_SPEND,
                linkedGoalId = goalId,
                isWalletAllocated = true
            )
        } else null
        if (expenseTx != null) {
            val allowed = validateAndReserveOutgoing(
                walletId = walletId,
                principalRupiah = amountRupiah,
                actionTitle = "Pemakaian Dana Tujuan ($goalTitle)",
                kind = ReservationKind.TX,
                primaryId = expenseTx.id,
                expectedTxAmount = expenseTx.amountRupiah
            )
            if (!allowed) return false
        }
        val usage = GoalUsage(
            id = "guse_${UUID.randomUUID().toString().take(8)}",
            goalId = goalId,
            walletId = walletId,
            amountRupiah = amountRupiah,
            dateEpochDay = dateEpochDay,
            note = cleanNote,
            linkedTransactionId = expenseTx?.id,
            isDemoData = isDemo
        )
        if (isDemo) {
            demoBundle.update { b ->
                b.copy(
                    goalUsages = listOf(usage) + b.goalUsages,
                    transactions = if (expenseTx != null) listOf(expenseTx) + b.transactions else b.transactions
                )
            }
        } else {
            viewModelScope.launch {
                localRepository?.upsertGoalUsage(usage)
                if (expenseTx != null) {
                    syncEntityWrite(
                        entityType = SyncEntityType.TRANSACTION,
                        entityId = expenseTx.id,
                        localWrite = {
                            localRepository?.upsertTransaction(expenseTx)
                            localRepository?.upsertTransactionMetadata(
                                txId = expenseTx.id,
                                nature = TransactionNature.GOAL_SPEND,
                                linkedGoalId = goalId
                            )
                        },
                        cloudWrite = { firestoreRepository.upsertTransaction(expenseTx) }
                    )
                }
                controlState.update {
                    it.copy(cloudStatusMessage = "Pemakaian dana tujuan dicatat.", cloudErrorMessage = null)
                }
            }
        }
        return true
    }

    fun deleteGoal(goalId: String) {
        if (controlState.value.isDemoMode) {
            demoBundle.update { b ->
                b.copy(
                    goals = b.goals.filterNot { it.id == goalId },
                    goalContributions = b.goalContributions.filterNot { it.goalId == goalId },
                    goalAllocations = b.goalAllocations.filterNot { it.goalId == goalId },
                    goalUsages = b.goalUsages.filterNot { it.goalId == goalId }
                )
            }
        } else {
            viewModelScope.launch {
                syncEntityDelete(
                    entityType = SyncEntityType.GOAL,
                    entityId = goalId,
                    localDelete = { localRepository?.deleteGoal(goalId) },
                    cloudDelete = { firestoreRepository.deleteGoal(goalId) }
                )
            }
        }
    }

    // --- Zakat Penghasilan (Opsional & Deterministik) ---
    fun updateZakatConfig(config: ZakatConfig) {
        val updated = config.copy(updatedAtMillis = System.currentTimeMillis())
        if (controlState.value.isDemoMode) {
            demoBundle.update { it.copy(zakatConfig = updated) }
        } else {
            viewModelScope.launch {
                localRepository?.upsertZakatConfig(updated)
                controlState.update {
                    it.copy(cloudStatusMessage = "Pengaturan estimasi zakat disimpan.", cloudErrorMessage = null)
                }
            }
        }
    }

    fun recordZakatPayment(
        amountRupiah: Long,
        walletId: String,
        dateEpochDay: Long = controlState.value.referenceDay,
        note: String
    ): Boolean {
        if (amountRupiah <= 0L || walletId.isBlank()) {
            controlState.update { it.copy(cloudErrorMessage = "Nominal zakat harus lebih dari Rp 0 dan dompet wajib dipilih.") }
            return false
        }
        val isDemo = controlState.value.isDemoMode
        val tx = Transaction(
            id = "tx_zkt_${UUID.randomUUID().toString().take(8)}",
            type = TransactionType.EXPENSE,
            amountRupiah = amountRupiah,
            categoryId = "cat_zakat_payment",
            accountId = walletId,
            dateEpochDay = dateEpochDay,
            note = note.trim().ifBlank { "Pembayaran zakat penghasilan" },
            isDemoData = isDemo,
            nature = TransactionNature.ZAKAT_PAYMENT,
            isWalletAllocated = true
        )
        val allowed = validateAndReserveOutgoing(
            walletId = walletId,
            principalRupiah = amountRupiah,
            actionTitle = "Pembayaran Zakat",
            kind = ReservationKind.TX,
            primaryId = tx.id,
            expectedTxAmount = tx.amountRupiah
        )
        if (!allowed) return false
        if (isDemo) {
            demoBundle.update { it.copy(transactions = listOf(tx) + it.transactions) }
        } else {
            viewModelScope.launch {
                syncEntityWrite(
                    entityType = SyncEntityType.TRANSACTION,
                    entityId = tx.id,
                    localWrite = {
                        localRepository?.upsertTransaction(tx)
                        localRepository?.upsertTransactionMetadata(
                            txId = tx.id,
                            nature = TransactionNature.ZAKAT_PAYMENT
                        )
                    },
                    cloudWrite = { firestoreRepository.upsertTransaction(tx) }
                )
            }
        }
        return true
    }

    // --- Investment Accounts, Cashflows & Manual Valuations ---
    fun saveInvestmentAccount(
        existingId: String?,
        name: String,
        providerName: String,
        instrumentType: String,
        note: String
    ): Boolean {
        val cleanName = name.trim().take(80)
        if (cleanName.isBlank()) return false
        val isDemo = controlState.value.isDemoMode
        val existing = existingId?.let { id -> uiState.value.investmentAccounts.firstOrNull { it.id == id } }
        val account = InvestmentAccount(
            id = existingId ?: "inv_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            providerName = providerName.trim().take(80),
            instrumentType = instrumentType.trim().ifBlank { "Reksadana / Tabungan" }.take(60),
            note = note.trim().take(240),
            isArchived = existing?.isArchived ?: false,
            isDemoData = isDemo,
            createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
        )
        if (isDemo) {
            demoBundle.update { b ->
                val list = if (existingId != null && b.investmentAccounts.any { it.id == existingId }) {
                    b.investmentAccounts.map { if (it.id == existingId) account else it }
                } else listOf(account) + b.investmentAccounts
                b.copy(investmentAccounts = list)
            }
        } else {
            viewModelScope.launch {
                localRepository?.upsertInvestmentAccount(account)
                controlState.update {
                    it.copy(cloudStatusMessage = "Rekening investasi \"$cleanName\" disimpan.", cloudErrorMessage = null)
                }
            }
        }
        return true
    }

    fun deleteInvestmentAccount(accountId: String) {
        if (controlState.value.isDemoMode) {
            demoBundle.update { b ->
                b.copy(
                    investmentAccounts = b.investmentAccounts.filterNot { it.id == accountId },
                    investmentTransactions = b.investmentTransactions.filterNot { it.investmentAccountId == accountId },
                    investmentValuations = b.investmentValuations.filterNot { it.investmentAccountId == accountId }
                )
            }
        } else {
            viewModelScope.launch {
                localRepository?.deleteInvestmentAccount(accountId)
            }
        }
    }

    fun recordInvestmentTransaction(
        investmentAccountId: String,
        walletId: String,
        kind: InvestmentTransactionKind,
        amountRupiah: Long,
        feeRupiah: Long = 0L,
        dateEpochDay: Long = controlState.value.referenceDay,
        note: String
    ): Boolean {
        if (amountRupiah <= 0L || investmentAccountId.isBlank() || walletId.isBlank()) {
            controlState.update { it.copy(cloudErrorMessage = "Nominal investasi harus lebih dari Rp 0 dan dompet wajib dipilih.") }
            return false
        }
        if (feeRupiah < 0L) {
            controlState.update { it.copy(cloudErrorMessage = "Biaya administrasi tidak boleh negatif.") }
            return false
        }
        val isDemo = controlState.value.isDemoMode
        val cleanFee = if (kind == InvestmentTransactionKind.DEPOSIT) feeRupiah else 0L
        val itxId = "itx_${UUID.randomUUID().toString().take(8)}"
        val accName = uiState.value.investmentAccounts.firstOrNull { it.id == investmentAccountId }?.name ?: "Investasi"
        val feeTx = if (cleanFee > 0L) {
            Transaction(
                id = "tx_ifee_${UUID.randomUUID().toString().take(8)}",
                type = TransactionType.EXPENSE,
                amountRupiah = cleanFee,
                categoryId = "cat_transfer_fee",
                accountId = walletId,
                dateEpochDay = dateEpochDay,
                note = "Biaya admin setoran investasi ($accName)",
                isDemoData = isDemo,
                nature = TransactionNature.STANDARD,
                isWalletAllocated = true,
                linkedTransferId = itxId
            )
        } else null

        if (kind == InvestmentTransactionKind.DEPOSIT) {
            val allowed = validateAndReserveOutgoing(
                walletId = walletId,
                principalRupiah = amountRupiah,
                feeRupiah = cleanFee,
                actionTitle = "Setoran Investasi ($accName)",
                kind = ReservationKind.INVEST,
                primaryId = itxId,
                feeTxId = feeTx?.id
            )
            if (!allowed) return false
        }

        val itx = InvestmentTransaction(
            id = itxId,
            investmentAccountId = investmentAccountId,
            walletId = walletId,
            kind = kind,
            amountRupiah = amountRupiah,
            feeRupiah = cleanFee,
            feeTransactionId = feeTx?.id,
            dateEpochDay = dateEpochDay,
            note = note.trim().ifBlank { kind.label },
            isDemoData = isDemo
        )
        if (isDemo) {
            demoBundle.update { b ->
                b.copy(
                    investmentTransactions = listOf(itx) + b.investmentTransactions,
                    transactions = if (feeTx != null) listOf(feeTx) + b.transactions else b.transactions
                )
            }
        } else {
            viewModelScope.launch {
                localRepository?.upsertInvestmentTransaction(itx)
                if (feeTx != null) {
                    syncEntityWrite(
                        entityType = SyncEntityType.TRANSACTION,
                        entityId = feeTx.id,
                        localWrite = {
                            localRepository?.upsertTransaction(feeTx)
                            localRepository?.upsertTransactionMetadata(
                                txId = feeTx.id,
                                nature = TransactionNature.STANDARD,
                                linkedTransferId = itxId
                            )
                        },
                        cloudWrite = { firestoreRepository.upsertTransaction(feeTx) }
                    )
                }
                controlState.update {
                    it.copy(
                        cloudStatusMessage = "${kind.label} ke \"$accName\" dicatat (pokok tidak dihitung pengeluaran konsumsi).",
                        cloudErrorMessage = null
                    )
                }
            }
        }
        return true
    }

    fun deleteInvestmentTransaction(txId: String) {
        val existing = uiState.value.investmentTransactions.firstOrNull { it.id == txId }
        val feeTxId = existing?.feeTransactionId
        if (controlState.value.isDemoMode) {
            demoBundle.update { b ->
                b.copy(
                    investmentTransactions = b.investmentTransactions.filterNot { it.id == txId },
                    transactions = if (feeTxId != null) b.transactions.filterNot { it.id == feeTxId } else b.transactions
                )
            }
        } else {
            viewModelScope.launch {
                localRepository?.deleteInvestmentTransaction(txId)
                if (feeTxId != null) {
                    syncEntityDelete(
                        entityType = SyncEntityType.TRANSACTION,
                        entityId = feeTxId,
                        localDelete = { localRepository?.deleteTransaction(feeTxId) },
                        cloudDelete = { firestoreRepository.deleteTransaction(feeTxId) }
                    )
                }
            }
        }
    }

    fun recordInvestmentValuation(
        investmentAccountId: String,
        valuationRupiah: Long,
        dateEpochDay: Long = controlState.value.referenceDay,
        sourceNote: String
    ): Boolean {
        if (valuationRupiah < 0L || investmentAccountId.isBlank()) return false
        val isDemo = controlState.value.isDemoMode
        val valuation = InvestmentValuation(
            id = "ival_${UUID.randomUUID().toString().take(8)}",
            investmentAccountId = investmentAccountId,
            valuationRupiah = valuationRupiah,
            dateEpochDay = dateEpochDay,
            sourceNote = sourceNote.trim().ifBlank { "Pembaruan valuasi manual" },
            isDemoData = isDemo
        )
        if (isDemo) {
            demoBundle.update { b ->
                b.copy(investmentValuations = listOf(valuation) + b.investmentValuations)
            }
        } else {
            viewModelScope.launch {
                localRepository?.upsertInvestmentValuation(valuation)
                controlState.update {
                    it.copy(
                        cloudStatusMessage = "Valuasi investasi diperbarui (catatan nilai saja, tidak mengubah arus kas dompet).",
                        cloudErrorMessage = null
                    )
                }
            }
        }
        return true
    }

    // --- Shopping List ---
    fun selectShoppingPeriod(period: ShoppingPeriod) {
        controlState.update { it.copy(selectedShoppingPeriod = period) }
    }

    fun saveShoppingItem(
        existingId: String?,
        name: String,
        quantityLabel: String,
        estimatedPriceRupiah: Long,
        categoryId: String,
        period: ShoppingPeriod
    ) {
        if (name.isBlank() || estimatedPriceRupiah <= 0L) return
        val isDemo = controlState.value.isDemoMode
        val existing = existingId?.let { id -> uiState.value.shoppingItems.firstOrNull { it.id == id } }
        val item = ShoppingItem(
            id = existingId ?: "shop_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            quantityLabel = quantityLabel.trim().ifBlank { "1 unit" },
            estimatedPriceRupiah = estimatedPriceRupiah,
            categoryId = categoryId,
            period = period,
            isPurchased = existing?.isPurchased ?: false,
            convertedTransactionId = existing?.convertedTransactionId,
            isDemoData = isDemo,
            createdAtEpochDay = existing?.createdAtEpochDay ?: controlState.value.referenceDay
        )
        if (isDemo) {
            demoBundle.update { b ->
                val list = if (existingId != null && b.shoppingItems.any { it.id == existingId }) {
                    b.shoppingItems.map { if (it.id == existingId) item else it }
                } else listOf(item) + b.shoppingItems
                b.copy(shoppingItems = list)
            }
        } else {
            viewModelScope.launch {
                syncEntityWrite(
                    entityType = SyncEntityType.SHOPPING_ITEM,
                    entityId = item.id,
                    localWrite = { localRepository?.upsertShoppingItem(item) },
                    cloudWrite = { firestoreRepository.upsertShoppingItem(item) }
                )
            }
        }
    }

    fun toggleShoppingPurchased(itemId: String) {
        val current = uiState.value.shoppingItems.firstOrNull { it.id == itemId } ?: return
        val updated = current.copy(isPurchased = !current.isPurchased)
        if (controlState.value.isDemoMode) {
            demoBundle.update { b ->
                b.copy(shoppingItems = b.shoppingItems.map { if (it.id == itemId) updated else it })
            }
        } else {
            viewModelScope.launch {
                syncEntityWrite(
                    entityType = SyncEntityType.SHOPPING_ITEM,
                    entityId = updated.id,
                    localWrite = { localRepository?.upsertShoppingItem(updated) },
                    cloudWrite = { firestoreRepository.upsertShoppingItem(updated) }
                )
            }
        }
    }

    fun deleteShoppingItem(itemId: String) {
        if (controlState.value.isDemoMode) {
            demoBundle.update { b -> b.copy(shoppingItems = b.shoppingItems.filterNot { it.id == itemId }) }
        } else {
            viewModelScope.launch {
                syncEntityDelete(
                    entityType = SyncEntityType.SHOPPING_ITEM,
                    entityId = itemId,
                    localDelete = { localRepository?.deleteShoppingItem(itemId) },
                    cloudDelete = { firestoreRepository.deleteShoppingItem(itemId) }
                )
            }
        }
    }

    fun convertShoppingItemsToExpense(
        itemsToConvert: List<ShoppingItem>,
        accountId: String,
        dateEpochDay: Long
    ): Boolean {
        val eligible = itemsToConvert.filter { it.isPurchased && it.convertedTransactionId == null && it.estimatedPriceRupiah > 0L }
        if (eligible.isEmpty() || accountId.isBlank()) return false
        val totalRequired = eligible.sumOf { it.estimatedPriceRupiah }
        if (totalRequired <= 0L) return false
        val isDemo = controlState.value.isDemoMode

        val newTransactions = mutableListOf<Transaction>()
        val updatedItemsMap = mutableMapOf<String, ShoppingItem>()

        eligible.groupBy { it.categoryId }.forEach { (catId, group) ->
            val txId = "tx_shop_${UUID.randomUUID().toString().take(8)}"
            val totalAmount = group.sumOf { it.estimatedPriceRupiah }
            val namesSummary = group.joinToString(", ") { "${it.name} (${it.quantityLabel})" }
            newTransactions.add(
                Transaction(
                    id = txId,
                    type = TransactionType.EXPENSE,
                    amountRupiah = totalAmount,
                    categoryId = catId,
                    accountId = accountId,
                    dateEpochDay = dateEpochDay,
                    note = "Belanja (${group.first().period.label}): $namesSummary",
                    isDemoData = isDemo
                )
            )
            group.forEach { item ->
                updatedItemsMap[item.id] = item.copy(convertedTransactionId = txId)
            }
        }

        val firstTx = newTransactions.firstOrNull() ?: return false
        val allowed = validateAndReserveOutgoing(
            walletId = accountId,
            principalRupiah = totalRequired,
            actionTitle = "Konversi Daftar Belanja (${eligible.size} item)",
            kind = ReservationKind.TX,
            primaryId = firstTx.id,
            expectedTxAmount = firstTx.amountRupiah
        )
        if (!allowed) return false

        if (isDemo) {
            demoBundle.update { b ->
                b.copy(
                    transactions = newTransactions + b.transactions,
                    shoppingItems = b.shoppingItems.map { updatedItemsMap[it.id] ?: it }
                )
            }
        } else {
            viewModelScope.launch {
                newTransactions.forEach { tx ->
                    syncEntityWrite(
                        entityType = SyncEntityType.TRANSACTION,
                        entityId = tx.id,
                        localWrite = { localRepository?.upsertTransaction(tx) },
                        cloudWrite = { firestoreRepository.upsertTransaction(tx) }
                    )
                }
                updatedItemsMap.values.forEach { shop ->
                    syncEntityWrite(
                        entityType = SyncEntityType.SHOPPING_ITEM,
                        entityId = shop.id,
                        localWrite = { localRepository?.upsertShoppingItem(shop) },
                        cloudWrite = { firestoreRepository.upsertShoppingItem(shop) }
                    )
                }
            }
        }
        return true
    }

    fun clearLocalData() {
        if (isOfflineMode) {
            viewModelScope.launch {
                localRepository?.clearAllLocalDataIncludingAssetsAndLogs()
                controlState.update {
                    it.copy(
                        cloudStatusMessage = "Semua data keuangan offline di perangkat ini telah dihapus.",
                        cloudErrorMessage = null
                    )
                }
            }
        } else {
            launchCloudWrite(
                fallbackError = "Gagal menghapus catatan akun dari Cloud Firestore.",
                successMessage = "Semua catatan pribadi Anda telah dihapus dari Cloud Firestore."
            ) {
                val res = firestoreRepository.clearAllUserData()
                if (res.isSuccess) {
                    localRepository?.clearAllLocalData()
                }
                res
            }
        }
    }

    // --- Family Sharing Actions (Explicit Opt-In & Invitation Flow) ---

    fun selectFamily(familyId: String) {
        selectedFamilyIdFlow.value = familyId
    }

    fun createFamily(name: String) {
        viewModelScope.launch {
            firestoreRepository.createFamily(name, currentUserDisplayName)
                .onSuccess { newFamilyId ->
                    selectedFamilyIdFlow.value = newFamilyId
                    controlState.update {
                        it.copy(
                            cloudStatusMessage = "Ruang keluarga \"$name\" dibuat. Hanya Anda yang tergabung saat ini.",
                            cloudErrorMessage = null
                        )
                    }
                }
                .onFailure { err ->
                    controlState.update {
                        it.copy(cloudErrorMessage = extractFriendlyFirestoreError(err, "Gagal membuat ruang keluarga."))
                    }
                }
        }
    }

    fun inviteFamilyMember(family: FamilyGroup, inviteeEmail: String) {
        launchCloudWrite(
            fallbackError = "Gagal mengirim undangan keluarga.",
            successMessage = "Undangan dikirim ke $inviteeEmail. Anggota baru bisa mengakses setelah menerima undangan."
        ) {
            firestoreRepository.sendFamilyInvitation(family, inviteeEmail, currentUserDisplayName)
        }
    }

    fun acceptInvitation(invitation: FamilyInvitation) {
        launchCloudWrite(
            fallbackError = "Gagal menerima undangan keluarga.",
            successMessage = "Undangan ke ${invitation.familyName} diterima."
        ) {
            firestoreRepository.acceptInvitation(invitation, currentUserDisplayName)
                .also { result ->
                    if (result.isSuccess) selectedFamilyIdFlow.value = invitation.familyId
                }
        }
    }

    fun declineInvitation(invitationId: String) {
        launchCloudWrite(
            fallbackError = "Gagal menolak undangan keluarga.",
            successMessage = "Undangan ditolak."
        ) {
            firestoreRepository.declineInvitation(invitationId)
        }
    }

    fun revokeMemberAccess(family: FamilyGroup, targetUid: String) {
        val relatedInviteId = uiState.value.sentInvitations.firstOrNull {
            it.familyId == family.id && it.inviteeUid == targetUid
        }?.id
        val sharedRecordIds = uiState.value.sharedFamilyRecords
            .filter { it.familyId == family.id }
            .map { it.id }

        launchCloudWrite(
            fallbackError = "Gagal mencabut akses anggota.",
            successMessage = "Akses anggota berhasil dicabut dari ruang keluarga."
        ) {
            firestoreRepository.revokeMemberAccess(family, targetUid, relatedInviteId, sharedRecordIds)
        }
    }

    fun revokePendingInvitation(invitationId: String) {
        launchCloudWrite(
            fallbackError = "Gagal mencabut undangan.",
            successMessage = "Undangan dicabut."
        ) {
            firestoreRepository.revokePendingInvitation(invitationId)
        }
    }

    fun leaveFamily(family: FamilyGroup) {
        val sharedRecordIds = uiState.value.sharedFamilyRecords
            .filter { it.familyId == family.id }
            .map { it.id }
        launchCloudWrite(
            fallbackError = "Gagal keluar dari ruang keluarga.",
            successMessage = "Anda telah keluar dari ${family.name}."
        ) {
            firestoreRepository.leaveFamily(family, sharedRecordIds)
        }
    }

    fun shareTransactionToFamily(family: FamilyGroup, transaction: Transaction) {
        if (controlState.value.isDemoMode || transaction.isDemoData) {
            controlState.update {
                it.copy(cloudErrorMessage = "Data contoh Mode Demo tidak dapat dibagikan ke ruang keluarga.")
            }
            return
        }
        val categoryName = (uiState.value.categories + SampleFinanceData.systemTransferCategories)
            .firstOrNull { it.id == transaction.categoryId }?.name ?: "Lainnya"
        launchCloudWrite(
            fallbackError = "Gagal membagikan transaksi ke ruang keluarga.",
            successMessage = "Transaksi \"$categoryName\" dibagikan ke ${family.name}."
        ) {
            firestoreRepository.shareTransactionToFamily(family, transaction, categoryName, currentUserDisplayName)
        }
    }

    fun deleteSharedRecord(familyId: String, recordId: String) {
        launchCloudWrite(
            fallbackError = "Gagal menghapus catatan bersama.",
            successMessage = "Catatan bersama dihapus."
        ) {
            firestoreRepository.deleteSharedRecord(familyId, recordId)
        }
    }

    fun updateTransactionSearchQuery(query: String) {
        controlState.update { it.copy(transactionSearchQuery = query) }
    }

    fun selectTransactionTypeFilter(type: TransactionType?) {
        controlState.update { it.copy(transactionTypeFilter = type) }
    }

    fun setTransactionWalletFilter(walletId: String?) {
        controlState.update { it.copy(transactionWalletIdFilter = walletId?.takeIf { id -> id.isNotBlank() }) }
    }

    fun setTransactionCategoryFilter(categoryId: String?) {
        controlState.update { it.copy(transactionCategoryIdFilter = categoryId?.takeIf { id -> id.isNotBlank() }) }
    }

    fun setTransactionEssentialFilter(filter: EssentialFilter) {
        controlState.update { it.copy(transactionEssentialFilter = filter) }
    }

    fun clearTransactionFilters() {
        controlState.update {
            it.copy(
                transactionSearchQuery = "",
                transactionTypeFilter = null,
                transactionWalletIdFilter = null,
                transactionCategoryIdFilter = null,
                transactionEssentialFilter = EssentialFilter.ALL
            )
        }
    }

    fun setDashboardWalletFilter(walletId: String?) {
        controlState.update { it.copy(dashboardWalletIdFilter = walletId?.takeIf { id -> id.isNotBlank() }) }
    }

    fun toggleDashboardCategoryFilter(categoryId: String) {
        controlState.update { state ->
            val updated = state.dashboardCategoryIdsFilter.toMutableSet()
            if (categoryId in updated) updated.remove(categoryId) else updated.add(categoryId)
            state.copy(dashboardCategoryIdsFilter = updated)
        }
    }

    fun setDashboardCategoryFilters(categoryIds: Set<String>) {
        controlState.update { it.copy(dashboardCategoryIdsFilter = categoryIds) }
    }

    fun setDashboardTypeFilter(type: TransactionType?) {
        controlState.update { it.copy(dashboardTypeFilter = type) }
    }

    fun setDashboardEssentialFilter(filter: EssentialFilter) {
        controlState.update { it.copy(dashboardEssentialFilter = filter) }
    }

    fun clearDashboardFilters() {
        controlState.update {
            it.copy(
                dashboardWalletIdFilter = null,
                dashboardCategoryIdsFilter = emptySet(),
                dashboardTypeFilter = null,
                dashboardEssentialFilter = EssentialFilter.ALL
            )
        }
    }

    fun dismissOnboarding() {
        appPreferences.setOnboardingDismissed(true)
        controlState.update { it.copy(onboardingDismissed = true) }
    }

    fun reopenOnboarding() {
        appPreferences.setOnboardingDismissed(false)
        controlState.update { it.copy(onboardingDismissed = false) }
    }

    fun setThemePreference(preference: ThemePreference) {
        appPreferences.setThemePreference(preference)
        controlState.update { it.copy(themePreference = preference) }
    }

    fun toggleQuickTheme(currentlyDark: Boolean) {
        val next = if (currentlyDark) ThemePreference.LIGHT else ThemePreference.DARK
        setThemePreference(next)
    }

    fun findTransactionById(id: String): Transaction? {
        return uiState.value.transactions.firstOrNull { it.id == id }
    }

    // --- Reports & Google Sheets Integration ---

    fun setReportFeedback(message: String?, isError: Boolean = false) {
        controlState.update {
            if (isError) {
                it.copy(reportErrorMessage = message, reportMessage = null)
            } else {
                it.copy(reportMessage = message, reportErrorMessage = null)
            }
        }
    }

    fun dismissReportMessages() {
        controlState.update { it.copy(reportMessage = null, reportErrorMessage = null) }
    }

    fun onGoogleSheetsAuthorized(accessToken: String) {
        sheetsAccessToken = accessToken
        controlState.update {
            it.copy(
                isGoogleSheetsConnected = true,
                isGoogleSheetsBusy = false,
                reportMessage = "Akun Google berhasil dihubungkan dengan izin Google Sheets.",
                reportErrorMessage = null
            )
        }
    }

    fun disconnectGoogleSheets() {
        sheetsAccessToken = null
        controlState.update {
            it.copy(
                isGoogleSheetsConnected = false,
                isGoogleSheetsBusy = false,
                lastExportedSheet = null,
                reportMessage = "Koneksi Google Sheets diputuskan."
            )
        }
    }

    fun setGoogleSheetsBusy(busy: Boolean) {
        controlState.update { it.copy(isGoogleSheetsBusy = busy) }
    }

    fun exportReportToGoogleSheets() {
        val token = sheetsAccessToken
        if (!controlState.value.isGoogleSheetsConnected || token.isNullOrBlank()) {
            setReportFeedback(
                "Hubungkan akun Google dan setujui izin Google Sheets terlebih dahulu.",
                isError = true
            )
            return
        }
        val report = uiState.value.financialReport
        viewModelScope.launch {
            controlState.update {
                it.copy(isGoogleSheetsBusy = true, reportErrorMessage = null, reportMessage = null)
            }
            GoogleSheetsExporter.exportReportToGoogleSheets(token, report)
                .onSuccess { result ->
                    controlState.update {
                        it.copy(
                            isGoogleSheetsBusy = false,
                            lastExportedSheet = result,
                            reportMessage = "Laporan berhasil diekspor ke Google Sheets: \"${result.title}\".",
                            reportErrorMessage = null
                        )
                    }
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Gagal mengekspor laporan ke Google Sheets."
                    val tokenInvalid = msg.contains("HTTP 401") || msg.contains("HTTP 403")
                    if (tokenInvalid) {
                        sheetsAccessToken = null
                    }
                    controlState.update {
                        it.copy(
                            isGoogleSheetsBusy = false,
                            isGoogleSheetsConnected = if (tokenInvalid) false else it.isGoogleSheetsConnected,
                            reportErrorMessage = msg
                        )
                    }
                }
        }
    }

    // --- Offline Mirror, Merge, Conflict Resolution, Profile & Backup ---

    private suspend fun readLocalSnapshot(): LocalDataSnapshot {
        val repo = localRepository ?: return LocalDataSnapshot()
        return LocalDataSnapshot(
            transactions = repo.localTransactions.first(),
            budgets = repo.localBudgets.first(),
            debts = repo.localDebts.first(),
            debtPayments = repo.localDebtPayments.first(),
            goals = repo.localGoals.first(),
            goalContributions = repo.localGoalContributions.first(),
            shoppingItems = repo.localShoppingItems.first(),
            assets = repo.localAssets.first()
        )
    }

    private suspend fun mirrorCloudSnapshotSafely(cloudData: FinanceDataBundle) {
        val repo = localRepository ?: return
        val syncMap = repo.getAllSyncMetadataOnce().associateBy { it.entityKey }
        val now = System.currentTimeMillis()
        val syncToUpsert = mutableListOf<SyncMetadataEntity>()

        suspend fun <T> safeMirror(
            entityType: String,
            items: List<T>,
            idSelector: (T) -> String,
            saveLocal: suspend (T) -> Unit
        ) {
            for (item in items) {
                val id = idSelector(item)
                val key = SyncMetadataEntity.key(entityType, id)
                val meta = syncMap[key]
                // Never silently overwrite local-only, pending-sync, pending-delete, or conflicted rows
                if (meta != null && (meta.ownerProfileId != currentUserId || meta.syncStatus != SyncRecordStatus.SYNCED)) {
                    continue
                }
                val isUnmarkedLegacy = meta == null && when (entityType) {
                    SyncEntityType.TRANSACTION -> repo.localTransactions.first().any { it.id == id }
                    SyncEntityType.BUDGET -> repo.localBudgets.first().any { it.id == id }
                    SyncEntityType.DEBT -> repo.localDebts.first().any { it.id == id }
                    SyncEntityType.GOAL -> repo.localGoals.first().any { it.id == id }
                    SyncEntityType.SHOPPING_ITEM -> repo.localShoppingItems.first().any { it.id == id }
                    else -> false
                }
                if (isUnmarkedLegacy) continue
                saveLocal(item)
                syncToUpsert.add(
                    SyncMetadataEntity(
                        entityKey = key,
                        entityType = entityType,
                        entityId = id,
                        ownerProfileId = currentUserId,
                        syncStatus = SyncRecordStatus.SYNCED,
                        updatedAtMillis = now,
                        lastSyncedAtMillis = now
                    )
                )
            }
        }

        val existingLocalTxAllocation = repo.localTransactions.first().associate { it.id to it.isWalletAllocated }
        safeMirror(SyncEntityType.TRANSACTION, cloudData.transactions, { it.id }) { tx ->
            val preservedAllocation = existingLocalTxAllocation[tx.id] ?: tx.isWalletAllocated
            repo.upsertTransaction(tx.copy(isWalletAllocated = preservedAllocation))
        }
        safeMirror(SyncEntityType.BUDGET, cloudData.budgets, { it.id }) { repo.upsertBudget(it) }
        safeMirror(SyncEntityType.DEBT, cloudData.debts, { it.id }) { repo.upsertDebt(it) }
        safeMirror(SyncEntityType.DEBT_PAYMENT, cloudData.debtPayments, { it.id }) { repo.upsertDebtPayment(it) }
        safeMirror(SyncEntityType.GOAL, cloudData.goals, { it.id }) { repo.upsertGoal(it) }
        safeMirror(SyncEntityType.GOAL_CONTRIBUTION, cloudData.goalContributions, { it.id }) { repo.upsertGoalContribution(it) }
        safeMirror(SyncEntityType.SHOPPING_ITEM, cloudData.shoppingItems, { it.id }) { repo.upsertShoppingItem(it) }

        if (syncToUpsert.isNotEmpty()) {
            repo.upsertSyncMetadataBatch(syncToUpsert)
        }
    }

    private suspend fun checkPendingLocalDataForMerge() {
        val repo = localRepository ?: return
        if (appPreferences.hasResolvedLocalMergeForUid(currentUserId)) return
        val snapshot = readLocalSnapshot()
        val syncMeta = repo.getAllSyncMetadataOnce()
        val summary = OfflineSyncHelper.computePendingLocalMergeSummary(snapshot, syncMeta)
        if (summary.totalCount > 0) {
            controlState.update { it.copy(pendingLocalMergeSummary = summary) }
        }
    }

    fun mergeLocalDataToCloud() {
        if (isOfflineMode) return
        val repo = localRepository ?: return
        viewModelScope.launch {
            controlState.update { it.copy(isSyncingNow = true, cloudErrorMessage = null) }
            val snapshot = readLocalSnapshot()
            val syncMap = repo.getAllSyncMetadataOnce().associateBy { it.entityKey }
            val cloud = cloudPrivateBundleFlow.first()
            val cloudTxMap = cloud.transactions.associateBy { it.id }
            val cloudBudgetMap = cloud.budgets.associateBy { it.id }
            val cloudDebtMap = cloud.debts.associateBy { it.id }
            val cloudGoalMap = cloud.goals.associateBy { it.id }
            val cloudShopMap = cloud.shoppingItems.associateBy { it.id }

            val newConflicts = mutableMapOf<String, ConflictPayloadPair>()
            val now = System.currentTimeMillis()
            var mergedCount = 0
            var skippedDupCount = 0

            val localTxs = snapshot.transactions.filter {
                !it.isDemoData && OfflineSyncHelper.isOwnedByLocalOrLegacy(SyncEntityType.TRANSACTION, it.id, syncMap)
            }
            for (tx in localTxs) {
                val cloudMatch = cloudTxMap[tx.id]
                if (cloudMatch != null) {
                    if (OfflineSyncHelper.areTransactionsContentEqual(tx, cloudMatch)) {
                        repo.markSyncStatus(SyncEntityType.TRANSACTION, tx.id, currentUserId, SyncRecordStatus.SYNCED, now)
                        skippedDupCount++
                    } else {
                        val pair = OfflineSyncHelper.buildTransactionConflict(tx, cloudMatch)
                        newConflicts[pair.conflictItem.entityType + ":" + pair.conflictItem.entityId] = pair
                        repo.markSyncStatus(SyncEntityType.TRANSACTION, tx.id, currentUserId, SyncRecordStatus.CONFLICT)
                    }
                } else if (OfflineSyncHelper.hasTransactionFingerprintMatch(tx, cloud.transactions)) {
                    repo.markSyncStatus(SyncEntityType.TRANSACTION, tx.id, currentUserId, SyncRecordStatus.SYNCED, now)
                    skippedDupCount++
                } else {
                    if (firestoreRepository.upsertTransaction(tx).isSuccess) {
                        recentlySyncedTxOverrides.update { it + (tx.id to tx) }
                        repo.markSyncStatus(SyncEntityType.TRANSACTION, tx.id, currentUserId, SyncRecordStatus.SYNCED, now)
                        mergedCount++
                    }
                }
            }

            val localBudgets = snapshot.budgets.filter {
                !it.isDemoData && OfflineSyncHelper.isOwnedByLocalOrLegacy(SyncEntityType.BUDGET, it.id, syncMap)
            }
            for (b in localBudgets) {
                val cloudMatch = cloudBudgetMap[b.id]
                if (cloudMatch != null) {
                    if (OfflineSyncHelper.areBudgetsContentEqual(b, cloudMatch)) {
                        repo.markSyncStatus(SyncEntityType.BUDGET, b.id, currentUserId, SyncRecordStatus.SYNCED, now)
                    } else {
                        val pair = OfflineSyncHelper.buildBudgetConflict(b, cloudMatch)
                        newConflicts[pair.conflictItem.entityType + ":" + pair.conflictItem.entityId] = pair
                        repo.markSyncStatus(SyncEntityType.BUDGET, b.id, currentUserId, SyncRecordStatus.CONFLICT)
                    }
                } else if (firestoreRepository.upsertBudget(b).isSuccess) {
                    repo.markSyncStatus(SyncEntityType.BUDGET, b.id, currentUserId, SyncRecordStatus.SYNCED, now)
                    mergedCount++
                }
            }

            val localDebts = snapshot.debts.filter {
                !it.isDemoData && OfflineSyncHelper.isOwnedByLocalOrLegacy(SyncEntityType.DEBT, it.id, syncMap)
            }
            for (d in localDebts) {
                val cloudMatch = cloudDebtMap[d.id]
                if (cloudMatch != null) {
                    if (OfflineSyncHelper.areDebtsContentEqual(d, cloudMatch)) {
                        repo.markSyncStatus(SyncEntityType.DEBT, d.id, currentUserId, SyncRecordStatus.SYNCED, now)
                    } else {
                        val pair = OfflineSyncHelper.buildDebtConflict(d, cloudMatch)
                        newConflicts[pair.conflictItem.entityType + ":" + pair.conflictItem.entityId] = pair
                        repo.markSyncStatus(SyncEntityType.DEBT, d.id, currentUserId, SyncRecordStatus.CONFLICT)
                    }
                } else if (firestoreRepository.upsertDebt(d).isSuccess) {
                    repo.markSyncStatus(SyncEntityType.DEBT, d.id, currentUserId, SyncRecordStatus.SYNCED, now)
                    mergedCount++
                }
            }
            for (p in snapshot.debtPayments) {
                if (OfflineSyncHelper.isOwnedByLocalOrLegacy(SyncEntityType.DEBT_PAYMENT, p.id, syncMap)) {
                    if (firestoreRepository.upsertDebtPayment(p).isSuccess) {
                        repo.markSyncStatus(SyncEntityType.DEBT_PAYMENT, p.id, currentUserId, SyncRecordStatus.SYNCED, now)
                    }
                }
            }

            val localGoals = snapshot.goals.filter {
                !it.isDemoData && OfflineSyncHelper.isOwnedByLocalOrLegacy(SyncEntityType.GOAL, it.id, syncMap)
            }
            for (g in localGoals) {
                val cloudMatch = cloudGoalMap[g.id]
                if (cloudMatch != null) {
                    if (OfflineSyncHelper.areGoalsContentEqual(g, cloudMatch)) {
                        repo.markSyncStatus(SyncEntityType.GOAL, g.id, currentUserId, SyncRecordStatus.SYNCED, now)
                    } else {
                        val pair = OfflineSyncHelper.buildGoalConflict(g, cloudMatch)
                        newConflicts[pair.conflictItem.entityType + ":" + pair.conflictItem.entityId] = pair
                        repo.markSyncStatus(SyncEntityType.GOAL, g.id, currentUserId, SyncRecordStatus.CONFLICT)
                    }
                } else if (firestoreRepository.upsertGoal(g).isSuccess) {
                    repo.markSyncStatus(SyncEntityType.GOAL, g.id, currentUserId, SyncRecordStatus.SYNCED, now)
                    mergedCount++
                }
            }
            for (gc in snapshot.goalContributions) {
                if (OfflineSyncHelper.isOwnedByLocalOrLegacy(SyncEntityType.GOAL_CONTRIBUTION, gc.id, syncMap)) {
                    if (firestoreRepository.upsertGoalContribution(gc).isSuccess) {
                        repo.markSyncStatus(SyncEntityType.GOAL_CONTRIBUTION, gc.id, currentUserId, SyncRecordStatus.SYNCED, now)
                    }
                }
            }

            val localShop = snapshot.shoppingItems.filter {
                !it.isDemoData && OfflineSyncHelper.isOwnedByLocalOrLegacy(SyncEntityType.SHOPPING_ITEM, it.id, syncMap)
            }
            for (s in localShop) {
                val cloudMatch = cloudShopMap[s.id]
                if (cloudMatch != null) {
                    if (OfflineSyncHelper.areShoppingContentEqual(s, cloudMatch)) {
                        repo.markSyncStatus(SyncEntityType.SHOPPING_ITEM, s.id, currentUserId, SyncRecordStatus.SYNCED, now)
                    } else {
                        val pair = OfflineSyncHelper.buildShoppingConflict(s, cloudMatch)
                        newConflicts[pair.conflictItem.entityType + ":" + pair.conflictItem.entityId] = pair
                        repo.markSyncStatus(SyncEntityType.SHOPPING_ITEM, s.id, currentUserId, SyncRecordStatus.CONFLICT)
                    }
                } else if (firestoreRepository.upsertShoppingItem(s).isSuccess) {
                    repo.markSyncStatus(SyncEntityType.SHOPPING_ITEM, s.id, currentUserId, SyncRecordStatus.SYNCED, now)
                    mergedCount++
                }
            }

            appPreferences.markLocalMergeResolvedForUid(currentUserId)
            val statusMsg = buildString {
                append("$mergedCount catatan lokal digabungkan ke akun")
                if (skippedDupCount > 0) append(", $skippedDupCount duplikat dilewati")
                if (newConflicts.isNotEmpty()) append(", ${newConflicts.size} konflik butuh pilihan Anda")
                append(".")
            }
            controlState.update {
                it.copy(
                    isSyncingNow = false,
                    pendingLocalMergeSummary = null,
                    conflicts = it.conflicts + newConflicts,
                    cloudStatusMessage = statusMsg
                )
            }
        }
    }

    fun keepLocalDataOfflineOnly() {
        if (isOfflineMode) return
        val repo = localRepository ?: return
        viewModelScope.launch {
            val snapshot = readLocalSnapshot()
            val syncMap = repo.getAllSyncMetadataOnce().associateBy { it.entityKey }
            val now = System.currentTimeMillis()
            val entities = mutableListOf<SyncMetadataEntity>()

            fun markLocalIfLegacy(type: String, id: String) {
                val key = SyncMetadataEntity.key(type, id)
                if (syncMap[key] == null) {
                    entities.add(SyncMetadataEntity(key, type, id, "local", SyncRecordStatus.LOCAL_ONLY, now))
                }
            }

            snapshot.transactions.forEach { markLocalIfLegacy(SyncEntityType.TRANSACTION, it.id) }
            snapshot.budgets.forEach { markLocalIfLegacy(SyncEntityType.BUDGET, it.id) }
            snapshot.debts.forEach { markLocalIfLegacy(SyncEntityType.DEBT, it.id) }
            snapshot.debtPayments.forEach { markLocalIfLegacy(SyncEntityType.DEBT_PAYMENT, it.id) }
            snapshot.goals.forEach { markLocalIfLegacy(SyncEntityType.GOAL, it.id) }
            snapshot.goalContributions.forEach { markLocalIfLegacy(SyncEntityType.GOAL_CONTRIBUTION, it.id) }
            snapshot.shoppingItems.forEach { markLocalIfLegacy(SyncEntityType.SHOPPING_ITEM, it.id) }

            repo.upsertSyncMetadataBatch(entities)
            appPreferences.markLocalMergeResolvedForUid(currentUserId)
            controlState.update {
                it.copy(
                    pendingLocalMergeSummary = null,
                    cloudStatusMessage = "Data lokal tetap disimpan offline di Profil Lokal dan tidak diunggah ke cloud."
                )
            }
        }
    }

    private fun createPreOverwriteSafetyBackup(prefix: String): Result<String?> {
        val saver = saveSafetyBackup ?: return Result.success(null)
        val snapshotJson = buildBackupJson()
        return saver(snapshotJson, prefix).map { savedLabel ->
            controlState.update { it.copy(lastSafetyBackupLabel = savedLabel) }
            savedLabel
        }
    }

    fun resolveSyncConflict(conflict: SyncConflictItem, action: SyncConflictAction) {
        val repo = localRepository ?: return
        val key = "${conflict.entityType}:${conflict.entityId}"
        val pair = controlState.value.conflicts[key] ?: return
        viewModelScope.launch {
            var safetyBackupName: String? = null
            if (action == SyncConflictAction.USE_LOCAL || action == SyncConflictAction.USE_CLOUD) {
                val backupResult = createPreOverwriteSafetyBackup("conflict_${conflict.entityId}")
                if (backupResult.isFailure) {
                    controlState.update {
                        it.copy(
                            cloudErrorMessage = "Cadangan keamanan otomatis gagal dibuat. Penggantian dibatalkan agar data tidak hilang."
                        )
                    }
                    return@launch
                }
                safetyBackupName = backupResult.getOrNull()
            }

            val now = System.currentTimeMillis()
            val cloudWriteResult: Result<Unit> = when (pair) {
                is ConflictPayloadPair.TxPair -> {
                    when (action) {
                        SyncConflictAction.USE_LOCAL -> {
                            firestoreRepository.upsertTransaction(pair.local).also {
                                if (it.isSuccess) {
                                    recentlySyncedTxOverrides.update { cur -> cur + (pair.local.id to pair.local) }
                                    repo.upsertTransaction(pair.local)
                                }
                            }
                        }
                        SyncConflictAction.USE_CLOUD -> {
                            recentlySyncedTxOverrides.update { cur -> cur - pair.cloud.id }
                            repo.upsertTransaction(pair.cloud)
                            Result.success(Unit)
                        }
                        SyncConflictAction.KEEP_BOTH -> {
                            val dupCopy = pair.local.copy(id = "tx_lokal_${UUID.randomUUID().toString().take(8)}")
                            firestoreRepository.upsertTransaction(dupCopy).also {
                                if (it.isSuccess) {
                                    recentlySyncedTxOverrides.update { cur -> cur + (dupCopy.id to dupCopy) }
                                    repo.upsertTransaction(dupCopy)
                                    repo.upsertTransaction(pair.cloud)
                                    repo.markSyncStatus(SyncEntityType.TRANSACTION, dupCopy.id, currentUserId, SyncRecordStatus.SYNCED, now)
                                }
                            }
                        }
                    }
                }
                is ConflictPayloadPair.BudgetPair -> {
                    when (action) {
                        SyncConflictAction.USE_LOCAL -> {
                            firestoreRepository.upsertBudget(pair.local).also {
                                if (it.isSuccess) repo.upsertBudget(pair.local)
                            }
                        }
                        SyncConflictAction.USE_CLOUD -> {
                            repo.upsertBudget(pair.cloud)
                            Result.success(Unit)
                        }
                        SyncConflictAction.KEEP_BOTH -> {
                            val chosen = pair.local
                            firestoreRepository.upsertBudget(chosen).also {
                                if (it.isSuccess) repo.upsertBudget(chosen)
                            }
                        }
                    }
                }
                is ConflictPayloadPair.DebtPair -> {
                    when (action) {
                        SyncConflictAction.USE_LOCAL -> {
                            firestoreRepository.upsertDebt(pair.local).also {
                                if (it.isSuccess) repo.upsertDebt(pair.local)
                            }
                        }
                        SyncConflictAction.USE_CLOUD -> {
                            repo.upsertDebt(pair.cloud)
                            Result.success(Unit)
                        }
                        SyncConflictAction.KEEP_BOTH -> {
                            val dupCopy = pair.local.copy(id = "debt_lokal_${UUID.randomUUID().toString().take(8)}")
                            firestoreRepository.upsertDebt(dupCopy).also {
                                if (it.isSuccess) {
                                    repo.upsertDebt(dupCopy)
                                    repo.upsertDebt(pair.cloud)
                                    repo.markSyncStatus(SyncEntityType.DEBT, dupCopy.id, currentUserId, SyncRecordStatus.SYNCED, now)
                                }
                            }
                        }
                    }
                }
                is ConflictPayloadPair.GoalPair -> {
                    when (action) {
                        SyncConflictAction.USE_LOCAL -> {
                            firestoreRepository.upsertGoal(pair.local).also {
                                if (it.isSuccess) repo.upsertGoal(pair.local)
                            }
                        }
                        SyncConflictAction.USE_CLOUD -> {
                            repo.upsertGoal(pair.cloud)
                            Result.success(Unit)
                        }
                        SyncConflictAction.KEEP_BOTH -> {
                            val dupCopy = pair.local.copy(id = "goal_lokal_${UUID.randomUUID().toString().take(8)}")
                            firestoreRepository.upsertGoal(dupCopy).also {
                                if (it.isSuccess) {
                                    repo.upsertGoal(dupCopy)
                                    repo.upsertGoal(pair.cloud)
                                    repo.markSyncStatus(SyncEntityType.GOAL, dupCopy.id, currentUserId, SyncRecordStatus.SYNCED, now)
                                }
                            }
                        }
                    }
                }
                is ConflictPayloadPair.ShoppingPair -> {
                    when (action) {
                        SyncConflictAction.USE_LOCAL -> {
                            firestoreRepository.upsertShoppingItem(pair.local).also {
                                if (it.isSuccess) repo.upsertShoppingItem(pair.local)
                            }
                        }
                        SyncConflictAction.USE_CLOUD -> {
                            repo.upsertShoppingItem(pair.cloud)
                            Result.success(Unit)
                        }
                        SyncConflictAction.KEEP_BOTH -> {
                            val dupCopy = pair.local.copy(id = "shop_lokal_${UUID.randomUUID().toString().take(8)}")
                            firestoreRepository.upsertShoppingItem(dupCopy).also {
                                if (it.isSuccess) {
                                    repo.upsertShoppingItem(dupCopy)
                                    repo.upsertShoppingItem(pair.cloud)
                                    repo.markSyncStatus(SyncEntityType.SHOPPING_ITEM, dupCopy.id, currentUserId, SyncRecordStatus.SYNCED, now)
                                }
                            }
                        }
                    }
                }
            }

            if (cloudWriteResult.isSuccess) {
                repo.markSyncStatus(conflict.entityType, conflict.entityId, currentUserId, SyncRecordStatus.SYNCED, now)
                val backupNote = if (safetyBackupName != null) " (Cadangan lokal disimpan: $safetyBackupName)" else ""
                controlState.update {
                    it.copy(
                        conflicts = it.conflicts - key,
                        syncFailureReasons = it.syncFailureReasons - key,
                        cloudStatusMessage = "Penyesuaian \"${conflict.title}\" selesai$backupNote.",
                        cloudErrorMessage = null
                    )
                }
            } else {
                val safeReason = OfflineSyncHelper.sanitizeSyncFailureReason(cloudWriteResult.exceptionOrNull())
                repo.markSyncStatus(conflict.entityType, conflict.entityId, currentUserId, SyncRecordStatus.FAILED)
                controlState.update {
                    it.copy(
                        syncFailureReasons = it.syncFailureReasons + (key to safeReason),
                        cloudErrorMessage = safeReason
                    )
                }
            }
        }
    }

    fun manualSyncNow() {
        if (isOfflineMode) {
            controlState.update {
                it.copy(cloudStatusMessage = "Anda sedang dalam Mode Offline. Masuk atau daftar akun untuk menyinkronkan ke cloud.")
            }
            return
        }
        if (!controlState.value.isDeviceOnline) {
            controlState.update {
                it.copy(cloudErrorMessage = "Perangkat sedang offline. Sambungkan internet untuk menyinkronkan perubahan.")
            }
            return
        }
        viewModelScope.launch {
            syncPendingChanges(showSuccessMessage = true)
        }
    }

    fun retrySyncItem(entityKey: String) {
        if (isOfflineMode) {
            controlState.update {
                it.copy(cloudStatusMessage = "Item tersimpan di perangkat. Masuk ke akun cloud untuk menyinkronkan.")
            }
            return
        }
        if (!controlState.value.isDeviceOnline) {
            controlState.update {
                it.copy(cloudErrorMessage = "Perangkat sedang offline. Coba lagi setelah tersambung ke internet.")
            }
            return
        }
        val repo = localRepository ?: return
        viewModelScope.launch {
            controlState.update { it.copy(isSyncingNow = true, cloudErrorMessage = null) }
            val snapshot = readLocalSnapshot()
            val meta = repo.getAllSyncMetadataOnce().firstOrNull {
                it.entityKey == entityKey && it.ownerProfileId == currentUserId
            }
            if (meta == null) {
                controlState.update { it.copy(isSyncingNow = false) }
                return@launch
            }
            val now = System.currentTimeMillis()
            val (ok, failReason) = processSingleSyncMetadata(meta, snapshot, repo, now)
            controlState.update {
                it.copy(
                    isSyncingNow = false,
                    hasCompletedInitialCloudCheck = if (ok) true else it.hasCompletedInitialCloudCheck,
                    syncFailureReasons = if (ok) it.syncFailureReasons - entityKey else it.syncFailureReasons + (entityKey to (failReason ?: "Gagal disinkronkan.")),
                    cloudStatusMessage = if (ok) "Item berhasil disinkronkan ke cloud." else null,
                    cloudErrorMessage = if (ok) null else failReason
                )
            }
        }
    }

    private suspend fun processSingleSyncMetadata(
        meta: SyncMetadataEntity,
        snapshot: LocalDataSnapshot,
        repo: FinanceRepository,
        now: Long
    ): Pair<Boolean, String?> {
        return when (meta.syncStatus) {
            SyncRecordStatus.PENDING_SYNC,
            SyncRecordStatus.FAILED -> {
                var syncedTx: Transaction? = null
                val result = when (meta.entityType) {
                    SyncEntityType.TRANSACTION -> {
                        val tx = snapshot.transactions.firstOrNull { it.id == meta.entityId }
                        if (tx != null) {
                            syncedTx = tx
                            firestoreRepository.upsertTransaction(tx)
                        } else {
                            Result.success(Unit)
                        }
                    }
                    SyncEntityType.BUDGET -> snapshot.budgets.firstOrNull { it.id == meta.entityId }
                        ?.let { firestoreRepository.upsertBudget(it) } ?: Result.success(Unit)
                    SyncEntityType.DEBT -> snapshot.debts.firstOrNull { it.id == meta.entityId }
                        ?.let { firestoreRepository.upsertDebt(it) } ?: Result.success(Unit)
                    SyncEntityType.DEBT_PAYMENT -> snapshot.debtPayments.firstOrNull { it.id == meta.entityId }
                        ?.let { firestoreRepository.upsertDebtPayment(it) } ?: Result.success(Unit)
                    SyncEntityType.GOAL -> snapshot.goals.firstOrNull { it.id == meta.entityId }
                        ?.let { firestoreRepository.upsertGoal(it) } ?: Result.success(Unit)
                    SyncEntityType.GOAL_CONTRIBUTION -> snapshot.goalContributions.firstOrNull { it.id == meta.entityId }
                        ?.let { firestoreRepository.upsertGoalContribution(it) } ?: Result.success(Unit)
                    SyncEntityType.SHOPPING_ITEM -> snapshot.shoppingItems.firstOrNull { it.id == meta.entityId }
                        ?.let { firestoreRepository.upsertShoppingItem(it) } ?: Result.success(Unit)
                    else -> Result.success(Unit)
                }
                if (result.isSuccess) {
                    if (syncedTx != null) {
                        val tx = syncedTx!!
                        recentlySyncedTxOverrides.update { it + (tx.id to tx) }
                    }
                    repo.markSyncStatus(meta.entityType, meta.entityId, currentUserId, SyncRecordStatus.SYNCED, now)
                    true to null
                } else {
                    repo.markSyncStatus(meta.entityType, meta.entityId, currentUserId, SyncRecordStatus.FAILED)
                    false to OfflineSyncHelper.sanitizeSyncFailureReason(result.exceptionOrNull())
                }
            }
            SYNC_STATUS_PENDING_DELETE -> {
                val delRes = when (meta.entityType) {
                    SyncEntityType.TRANSACTION -> firestoreRepository.deleteTransaction(meta.entityId).also {
                        if (it.isSuccess) repo.deleteTransaction(meta.entityId)
                    }
                    SyncEntityType.BUDGET -> firestoreRepository.deleteBudget(meta.entityId).also {
                        if (it.isSuccess) repo.deleteBudget(meta.entityId)
                    }
                    SyncEntityType.DEBT -> firestoreRepository.deleteDebt(meta.entityId).also {
                        if (it.isSuccess) repo.deleteDebt(meta.entityId)
                    }
                    SyncEntityType.GOAL -> firestoreRepository.deleteGoal(meta.entityId).also {
                        if (it.isSuccess) repo.deleteGoal(meta.entityId)
                    }
                    SyncEntityType.SHOPPING_ITEM -> firestoreRepository.deleteShoppingItem(meta.entityId).also {
                        if (it.isSuccess) repo.deleteShoppingItem(meta.entityId)
                    }
                    else -> Result.success(Unit)
                }
                if (delRes.isSuccess) {
                    repo.deleteSyncMetadataKey(meta.entityType, meta.entityId)
                    true to null
                } else {
                    false to OfflineSyncHelper.sanitizeSyncFailureReason(delRes.exceptionOrNull())
                }
            }
            else -> true to null
        }
    }

    private suspend fun syncPendingChanges(showSuccessMessage: Boolean) {
        if (isOfflineMode || !controlState.value.isDeviceOnline) return
        val repo = localRepository ?: return
        controlState.update { it.copy(isSyncingNow = true) }
        val snapshot = readLocalSnapshot()
        val syncList = repo.getAllSyncMetadataOnce().filter { it.ownerProfileId == currentUserId }
        val now = System.currentTimeMillis()
        var syncedItems = 0
        var errorOccurred = false
        val updatedReasons = controlState.value.syncFailureReasons.toMutableMap()

        for (meta in syncList) {
            if (meta.syncStatus == SyncRecordStatus.PENDING_SYNC ||
                meta.syncStatus == SyncRecordStatus.FAILED ||
                meta.syncStatus == SYNC_STATUS_PENDING_DELETE
            ) {
                val (ok, reason) = processSingleSyncMetadata(meta, snapshot, repo, now)
                if (ok) {
                    syncedItems++
                    updatedReasons.remove(meta.entityKey)
                } else {
                    errorOccurred = true
                    updatedReasons[meta.entityKey] = reason ?: "Gagal disinkronkan ke cloud."
                }
            }
        }

        val afterSyncList = repo.getAllSyncMetadataOnce().filter { it.ownerProfileId == currentUserId }
        val remainingPending = afterSyncList.count {
            it.syncStatus == SyncRecordStatus.PENDING_SYNC || it.syncStatus == SYNC_STATUS_PENDING_DELETE
        }
        val remainingFailed = afterSyncList.count { it.syncStatus == SyncRecordStatus.FAILED }
        val hasRemainingConflicts = controlState.value.conflicts.isNotEmpty() ||
            afterSyncList.any { it.syncStatus == SyncRecordStatus.CONFLICT }
        val hasUnresolvedItems = remainingPending > 0 || remainingFailed > 0 || errorOccurred

        controlState.update {
            it.copy(
                isSyncingNow = false,
                hasCompletedInitialCloudCheck = true,
                syncFailureReasons = updatedReasons,
                cloudStatusMessage = when {
                    showSuccessMessage && syncedItems > 0 && !hasUnresolvedItems && !hasRemainingConflicts ->
                        "$syncedItems perubahan berhasil disinkronkan ke cloud."
                    showSuccessMessage && syncedItems > 0 && hasRemainingConflicts ->
                        "$syncedItems perubahan disinkronkan; masih ada data yang perlu penyesuaian Anda."
                    showSuccessMessage && syncedItems > 0 ->
                        "$syncedItems perubahan disinkronkan, sebagian lainnya masih menunggu atau gagal."
                    showSuccessMessage && hasRemainingConflicts ->
                        "Masih ada perbedaan data yang perlu penyesuaian Anda sebelum semua data tersinkron."
                    showSuccessMessage && hasUnresolvedItems ->
                        "Sebagian perubahan belum tersinkron. Ketuk indikator sinkronisasi untuk detail."
                    showSuccessMessage && !errorOccurred ->
                        "Semua data cloud sudah tersinkron."
                    else -> it.cloudStatusMessage
                },
                cloudErrorMessage = when {
                    errorOccurred -> "Sebagian perubahan gagal disinkronkan. Ketuk indikator sinkronisasi untuk melihat detail & coba lagi."
                    hasRemainingConflicts -> null
                    else -> it.cloudErrorMessage
                }
            )
        }
    }

    fun updateProfileSettings(
        displayName: String,
        photoUri: String?,
        currency: CurrencyOption
    ) {
        val cleanName = displayName.trim().ifBlank { "Pengguna Teman Budgetin" }.take(80)
        appPreferences.setCurrencyOption(currency)
        appPreferences.setAvatarPhotoUri(photoUri)
        if (isOfflineMode) {
            appPreferences.setLocalDisplayName(cleanName)
        }
        controlState.update {
            it.copy(
                currencyOption = currency,
                localDisplayNameOverride = if (isOfflineMode) cleanName else it.localDisplayNameOverride,
                localAvatarPhotoUri = photoUri
            )
        }
        viewModelScope.launch {
            localRepository?.upsertLocalProfile(
                LocalAccountProfileEntity(
                    profileId = effectiveProfileId,
                    displayName = cleanName,
                    username = uiState.value.userProfile.username,
                    photoUri = photoUri,
                    currencyCode = currency.code,
                    notificationsEnabled = controlState.value.notificationsEnabled
                )
            )
            if (!isOfflineMode) {
                val fbUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                if (fbUser != null) {
                    EmailAndAccountAuthHelper.updateDisplayName(fbUser, cleanName)
                }
                firestoreRepository.updateUserProfilePreferences(
                    displayName = cleanName,
                    email = currentUserEmail,
                    currencyCode = currency.code,
                    notificationsEnabled = controlState.value.notificationsEnabled
                )
            }
            controlState.update {
                it.copy(cloudStatusMessage = "Profil berhasil diperbarui.", cloudErrorMessage = null)
            }
        }
    }

    fun setCurrencyOption(currency: CurrencyOption) {
        updateProfileSettings(
            displayName = uiState.value.userProfile.displayName,
            photoUri = uiState.value.userProfile.photoUri,
            currency = currency
        )
    }

    fun setNotificationSettings(
        notificationsEnabled: Boolean,
        dueDebtReminder: Boolean,
        recurringReminder: Boolean
    ) {
        setExtendedNotificationSettings(
            notificationsEnabled = notificationsEnabled,
            dueDebtReminder = dueDebtReminder,
            recurringReminder = recurringReminder,
            digestFrequency = controlState.value.notificationDigestFrequency,
            spendingThresholdRupiah = controlState.value.spendingAlertThresholdRupiah,
            budgetAlertEnabled = controlState.value.budgetAlertEnabled,
            nonEssentialSurgeAlertEnabled = controlState.value.nonEssentialSurgeAlertEnabled
        )
    }

    fun setExtendedNotificationSettings(
        notificationsEnabled: Boolean,
        dueDebtReminder: Boolean,
        recurringReminder: Boolean,
        digestFrequency: NotificationDigestFrequency,
        spendingThresholdRupiah: Long,
        budgetAlertEnabled: Boolean,
        nonEssentialSurgeAlertEnabled: Boolean
    ) {
        val safeThreshold = spendingThresholdRupiah.coerceAtLeast(0L)
        appPreferences.setNotificationsEnabled(notificationsEnabled)
        appPreferences.setDueDebtReminderEnabled(dueDebtReminder)
        appPreferences.setRecurringReminderEnabled(recurringReminder)
        appPreferences.setNotificationDigestFrequency(digestFrequency)
        appPreferences.setSpendingAlertThresholdRupiah(safeThreshold)
        appPreferences.setBudgetAlertEnabled(budgetAlertEnabled)
        appPreferences.setNonEssentialSurgeAlertEnabled(nonEssentialSurgeAlertEnabled)
        controlState.update {
            it.copy(
                notificationsEnabled = notificationsEnabled,
                dueDebtReminderEnabled = dueDebtReminder,
                recurringReminderEnabled = recurringReminder,
                notificationDigestFrequency = digestFrequency,
                spendingAlertThresholdRupiah = safeThreshold,
                budgetAlertEnabled = budgetAlertEnabled,
                nonEssentialSurgeAlertEnabled = nonEssentialSurgeAlertEnabled
            )
        }
        if (!isOfflineMode) {
            viewModelScope.launch {
                firestoreRepository.updateUserProfilePreferences(
                    displayName = uiState.value.userProfile.displayName,
                    email = currentUserEmail,
                    currencyCode = controlState.value.currencyOption.code,
                    notificationsEnabled = notificationsEnabled
                )
            }
        }
    }

    fun buildBackupJson(): String {
        val state = uiState.value
        val snapshot = BackupSnapshotData(
            schemaVersion = BackupSnapshotData.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = System.currentTimeMillis(),
            displayName = state.userProfile.displayName,
            currencyCode = state.userProfile.currency.code,
            themePreference = state.themePreference,
            notificationsEnabled = state.userProfile.notificationsEnabled,
            categories = state.categories,
            transactions = state.transactions.filterNot { it.isDemoData },
            budgets = state.budgets.filterNot { it.isDemoData },
            debts = state.debtSummaries.map { it.debt }.filterNot { it.isDemoData },
            debtPayments = state.debtSummaries.flatMap { it.payments }.filterNot { it.isDemoData },
            goals = state.goalSummaries.map { it.goal }.filterNot { it.isDemoData },
            goalContributions = state.goalContributions.filterNot { it.isDemoData },
            shoppingItems = state.shoppingItems.filterNot { it.isDemoData },
            assets = state.assets.filterNot { it.isDemoData },
            resetLogs = state.resetLogs.filterNot { it.isDemoLog },
            wallets = state.wallets.filterNot { it.isDemoData },
            walletTransfers = state.walletTransfers.filterNot { it.isDemoData },
            goalAllocations = state.goalAllocations.filterNot { it.isDemoData },
            goalUsages = state.goalUsages.filterNot { it.isDemoData },
            walletReconciliations = state.walletReconciliations.filterNot { it.isDemoData },
            zakatConfig = state.zakatConfig,
            investmentAccounts = state.investmentAccounts.filterNot { it.isDemoData },
            investmentTransactions = state.investmentTransactions.filterNot { it.isDemoData },
            investmentValuations = state.investmentValuations.filterNot { it.isDemoData }
        )
        return BackupManager.exportToJson(snapshot)
    }

    fun inspectBackupJson(rawJson: String): Result<BackupPayloadSummary> =
        BackupManager.inspectBackup(rawJson)

    fun restoreFromBackup(rawJson: String, mode: BackupRestoreMode) {
        viewModelScope.launch {
            val parsed = BackupManager.parseFromJson(rawJson)
            parsed.onFailure { err ->
                controlState.update {
                    it.copy(cloudErrorMessage = err.localizedMessage ?: "Berkas cadangan tidak valid.")
                }
            }.onSuccess { snap ->
                val repo = localRepository
                if (mode == BackupRestoreMode.REPLACE) {
                    val backupResult = createPreOverwriteSafetyBackup("restore_replace")
                    if (backupResult.isFailure) {
                        controlState.update {
                            it.copy(
                                cloudErrorMessage = "Cadangan keamanan otomatis gagal dibuat. Pemulihan mode Ganti Penuh dibatalkan agar data tidak hilang."
                            )
                        }
                        return@launch
                    }
                    repo?.clearAllLocalDataIncludingAssetsAndLogs()
                    if (!isOfflineMode && controlState.value.isDeviceOnline) {
                        firestoreRepository.clearAllUserData()
                    }
                }

                val existingTxs = if (mode == BackupRestoreMode.REPLACE) emptyList() else uiState.value.transactions
                val (toInsertTxs, skippedTxs) = BackupManager.deduplicateTransactionsForMerge(existingTxs, snap.transactions)

                snap.categories.forEach { repo?.upsertCategory(it) }
                if (toInsertTxs.isNotEmpty()) {
                    repo?.upsertTransactionsBatch(toInsertTxs)
                    val txMetas = toInsertTxs
                        .filter {
                            it.nature != TransactionNature.STANDARD ||
                                it.linkedDebtId != null ||
                                it.linkedGoalId != null ||
                                it.linkedTransferId != null
                        }
                        .map {
                            TransactionMetadataEntity(
                                txId = it.id,
                                nature = it.nature.name,
                                linkedDebtId = it.linkedDebtId,
                                linkedGoalId = it.linkedGoalId,
                                linkedTransferId = it.linkedTransferId
                            )
                        }
                    repo?.upsertTransactionMetadataBatch(txMetas)
                }

                val existingBudgetIds = if (mode == BackupRestoreMode.REPLACE) emptySet() else uiState.value.budgets.map { it.id }.toSet()
                val budgetsToInsert = snap.budgets.filter { it.id !in existingBudgetIds }
                budgetsToInsert.forEach { repo?.upsertBudget(it) }

                val existingDebtIds = if (mode == BackupRestoreMode.REPLACE) emptySet() else uiState.value.debtSummaries.map { it.debt.id }.toSet()
                val debtsToInsert = snap.debts.filter { it.id !in existingDebtIds }
                debtsToInsert.forEach { repo?.upsertDebt(it) }

                val existingPayIds = if (mode == BackupRestoreMode.REPLACE) emptySet() else uiState.value.debtSummaries.flatMap { it.payments }.map { it.id }.toSet()
                val paysToInsert = snap.debtPayments.filter { it.id !in existingPayIds }
                paysToInsert.forEach { repo?.upsertDebtPayment(it) }

                val existingGoalIds = if (mode == BackupRestoreMode.REPLACE) emptySet() else uiState.value.goalSummaries.map { it.goal.id }.toSet()
                val goalsToInsert = snap.goals.filter { it.id !in existingGoalIds }
                goalsToInsert.forEach { repo?.upsertGoal(it) }

                val existingContribIds = if (mode == BackupRestoreMode.REPLACE) emptySet() else uiState.value.goalContributions.map { it.id }.toSet()
                val contribsToInsert = snap.goalContributions.filter { it.id !in existingContribIds }
                contribsToInsert.forEach { repo?.upsertGoalContribution(it) }

                val existingShopIds = if (mode == BackupRestoreMode.REPLACE) emptySet() else uiState.value.shoppingItems.map { it.id }.toSet()
                val shopToInsert = snap.shoppingItems.filter { it.id !in existingShopIds }
                shopToInsert.forEach { repo?.upsertShoppingItem(it) }

                val existingAssetIds = if (mode == BackupRestoreMode.REPLACE) emptySet() else uiState.value.assets.map { it.id }.toSet()
                snap.assets.filter { it.id !in existingAssetIds }.forEach { repo?.upsertAsset(it) }

                snap.resetLogs.forEach { repo?.insertResetLog(it) }

                val existingWalletIds = if (mode == BackupRestoreMode.REPLACE) emptySet() else uiState.value.wallets.map { it.id }.toSet()
                snap.wallets.filter { mode == BackupRestoreMode.REPLACE || it.id !in existingWalletIds }.forEach { repo?.upsertWallet(it) }

                val existingTransferIds = if (mode == BackupRestoreMode.REPLACE) emptySet() else uiState.value.walletTransfers.map { it.id }.toSet()
                snap.walletTransfers.filter { it.id !in existingTransferIds }.forEach { repo?.upsertWalletTransfer(it) }

                val existingAllocIds = if (mode == BackupRestoreMode.REPLACE) emptySet() else uiState.value.goalAllocations.map { it.id }.toSet()
                snap.goalAllocations.filter { it.id !in existingAllocIds }.forEach { repo?.upsertGoalAllocation(it) }

                val existingUsageIds = if (mode == BackupRestoreMode.REPLACE) emptySet() else uiState.value.goalUsages.map { it.id }.toSet()
                snap.goalUsages.filter { it.id !in existingUsageIds }.forEach { repo?.upsertGoalUsage(it) }

                val existingReconIds = if (mode == BackupRestoreMode.REPLACE) emptySet() else uiState.value.walletReconciliations.map { it.id }.toSet()
                snap.walletReconciliations.filter { it.id !in existingReconIds }.forEach { repo?.upsertWalletReconciliationLog(it) }

                snap.zakatConfig?.let { repo?.upsertZakatConfig(it) }

                val existingInvAccIds = if (mode == BackupRestoreMode.REPLACE) emptySet() else uiState.value.investmentAccounts.map { it.id }.toSet()
                snap.investmentAccounts.filter { it.id !in existingInvAccIds }.forEach { repo?.upsertInvestmentAccount(it) }

                val existingInvTxIds = if (mode == BackupRestoreMode.REPLACE) emptySet() else uiState.value.investmentTransactions.map { it.id }.toSet()
                snap.investmentTransactions.filter { it.id !in existingInvTxIds }.forEach { repo?.upsertInvestmentTransaction(it) }

                val existingInvValIds = if (mode == BackupRestoreMode.REPLACE) emptySet() else uiState.value.investmentValuations.map { it.id }.toSet()
                snap.investmentValuations.filter { it.id !in existingInvValIds }.forEach { repo?.upsertInvestmentValuation(it) }

                val now = System.currentTimeMillis()
                val targetOwner = effectiveProfileId
                val initialStatus = if (isOfflineMode) SyncRecordStatus.LOCAL_ONLY else SyncRecordStatus.PENDING_SYNC
                val syncEntries = buildList {
                    toInsertTxs.forEach { add(SyncMetadataEntity(SyncMetadataEntity.key(SyncEntityType.TRANSACTION, it.id), SyncEntityType.TRANSACTION, it.id, targetOwner, initialStatus, now)) }
                    budgetsToInsert.forEach { add(SyncMetadataEntity(SyncMetadataEntity.key(SyncEntityType.BUDGET, it.id), SyncEntityType.BUDGET, it.id, targetOwner, initialStatus, now)) }
                    debtsToInsert.forEach { add(SyncMetadataEntity(SyncMetadataEntity.key(SyncEntityType.DEBT, it.id), SyncEntityType.DEBT, it.id, targetOwner, initialStatus, now)) }
                    paysToInsert.forEach { add(SyncMetadataEntity(SyncMetadataEntity.key(SyncEntityType.DEBT_PAYMENT, it.id), SyncEntityType.DEBT_PAYMENT, it.id, targetOwner, initialStatus, now)) }
                    goalsToInsert.forEach { add(SyncMetadataEntity(SyncMetadataEntity.key(SyncEntityType.GOAL, it.id), SyncEntityType.GOAL, it.id, targetOwner, initialStatus, now)) }
                    contribsToInsert.forEach { add(SyncMetadataEntity(SyncMetadataEntity.key(SyncEntityType.GOAL_CONTRIBUTION, it.id), SyncEntityType.GOAL_CONTRIBUTION, it.id, targetOwner, initialStatus, now)) }
                    shopToInsert.forEach { add(SyncMetadataEntity(SyncMetadataEntity.key(SyncEntityType.SHOPPING_ITEM, it.id), SyncEntityType.SHOPPING_ITEM, it.id, targetOwner, initialStatus, now)) }
                }
                repo?.upsertSyncMetadataBatch(syncEntries)

                val restoredCurrency = CurrencyOption.entries.firstOrNull { it.code == snap.currencyCode } ?: CurrencyOption.IDR
                setThemePreference(snap.themePreference)
                setCurrencyOption(restoredCurrency)
                appPreferences.setNotificationsEnabled(snap.notificationsEnabled)

                if (!isOfflineMode && controlState.value.isDeviceOnline) {
                    syncPendingChanges(showSuccessMessage = false)
                }

                val modeLabel = if (mode == BackupRestoreMode.REPLACE) "Diganti penuh" else "Digabungkan tanpa duplikasi"
                controlState.update {
                    it.copy(
                        cloudStatusMessage = "Cadangan dipulihkan ($modeLabel): ${toInsertTxs.size} transaksi baru, $skippedTxs duplikat dilewati.",
                        cloudErrorMessage = null
                    )
                }
            }
        }
    }

    suspend fun deleteAccountAndDataSuspend(
        deleteCloudData: Boolean,
        deleteLocalOfflineData: Boolean
    ): Result<Unit> {
        return try {
            if (deleteCloudData && !isOfflineMode) {
                firestoreRepository.deleteAccountDocumentAndSubcollections().getOrThrow()
            }
            if (deleteLocalOfflineData) {
                recentlySyncedTxOverrides.value = emptyMap()
                localRepository?.clearAllLocalDataIncludingAssetsAndLogs()
                localRepository?.deleteLocalProfile("local")
                localRepository?.deleteLocalProfile(currentUserId)
                appPreferences.clearLocalProfileSettingsOnly()
                controlState.update { it.copy(defaultWalletId = null) }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun createInitialDemoBundle(today: Long): FinanceDataBundle {
        return FinanceDataBundle(
            transactions = SampleFinanceData.createDemoTransactions(today),
            budgets = SampleFinanceData.demoBudgets,
            debts = SampleFinanceData.createDemoDebts(today),
            debtPayments = SampleFinanceData.createDemoDebtPayments(today),
            goals = SampleFinanceData.createDemoGoals(today),
            goalContributions = SampleFinanceData.createDemoGoalContributions(today),
            shoppingItems = SampleFinanceData.createDemoShoppingItems(today),
            categories = SampleFinanceData.defaultCategories,
            assets = SampleFinanceData.createDemoAssets(today),
            resetLogs = emptyList(),
            wallets = SampleFinanceData.demoWallets(today),
            walletTransfers = SampleFinanceData.createDemoWalletTransfers(today)
        )
    }

    class Factory(
        private val firestoreRepository: CloudFinanceGateway,
        private val appPreferences: AppPreferences,
        private val currentUserId: String,
        private val currentUserDisplayName: String,
        private val currentUserEmail: String?,
        private val localRepository: FinanceRepository? = null,
        private val isOfflineMode: Boolean = false,
        private val initialOnlineState: Boolean = true,
        private val saveSafetyBackup: ((rawJson: String, prefix: String) -> Result<String>)? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(
                firestoreRepository = firestoreRepository,
                appPreferences = appPreferences,
                currentUserId = currentUserId,
                currentUserDisplayName = currentUserDisplayName,
                currentUserEmail = currentUserEmail,
                localRepository = localRepository,
                isOfflineMode = isOfflineMode,
                initialOnlineState = initialOnlineState,
                saveSafetyBackup = saveSafetyBackup
            ) as T
        }
    }
}
