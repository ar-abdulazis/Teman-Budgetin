package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.calculation.DateUtils
import com.example.calculation.TransactionValidator
import com.example.data.SampleFinanceData
import com.example.data.local.AppPreferences
import com.example.data.local.FinanceRepository
import com.example.data.local.SyncEntityType
import com.example.data.local.SyncMetadataEntity
import com.example.data.local.TemanBudgetinDatabase
import com.example.data.remote.CloudFinanceGateway
import com.example.data.remote.FirestoreFinanceRepository
import com.example.model.BudgetItem
import com.example.model.DebtItem
import com.example.model.DebtPayment
import com.example.model.FamilyGroup
import com.example.model.FamilyInvitation
import com.example.model.GoalContribution
import com.example.model.GoalItem
import com.example.model.SharedFamilyRecord
import com.example.model.ShoppingItem
import com.example.model.SyncStateStatus
import com.example.model.Transaction
import com.example.model.TransactionType
import com.example.ui.screens.AddTransactionScreen
import com.example.ui.screens.DasborScreen
import com.example.ui.screens.TransaksiScreen
import com.example.ui.theme.TemanBudgetinTheme
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.IOException
import java.time.Duration

private class FakeCloudFinanceGateway : CloudFinanceGateway {
    val transactionsFlow = MutableStateFlow<List<Transaction>>(emptyList())
    val upsertTransactionCalls = mutableListOf<Transaction>()
    var upsertTransactionError: Throwable? = null
    var echoUpsertToSnapshot: Boolean = true

    override fun observeUserProfile(uid: String): Flow<FirestoreFinanceRepository.CloudUserProfileData?> =
        flowOf(null)

    override suspend fun ensureUserProfile(displayName: String?, email: String?): Result<Unit> =
        Result.success(Unit)

    override suspend fun updateUserProfilePreferences(
        displayName: String,
        email: String?,
        currencyCode: String,
        notificationsEnabled: Boolean
    ): Result<Unit> = Result.success(Unit)

    override suspend fun deleteAccountDocumentAndSubcollections(): Result<Unit> =
        Result.success(Unit)

    override fun observeTransactions(uid: String): Flow<List<Transaction>> = transactionsFlow
    override fun observeBudgets(uid: String): Flow<List<BudgetItem>> = flowOf(emptyList())
    override fun observeDebts(uid: String): Flow<List<DebtItem>> = flowOf(emptyList())
    override fun observeDebtPayments(uid: String): Flow<List<DebtPayment>> = flowOf(emptyList())
    override fun observeGoals(uid: String): Flow<List<GoalItem>> = flowOf(emptyList())
    override fun observeGoalContributions(uid: String): Flow<List<GoalContribution>> = flowOf(emptyList())
    override fun observeShoppingItems(uid: String): Flow<List<ShoppingItem>> = flowOf(emptyList())

    override suspend fun upsertTransaction(transaction: Transaction): Result<Unit> {
        val err = upsertTransactionError
        if (err != null) {
            return Result.failure(err)
        }
        upsertTransactionCalls.add(transaction)
        if (echoUpsertToSnapshot) {
            transactionsFlow.update { current ->
                val filtered = current.filterNot { it.id == transaction.id }
                listOf(transaction) + filtered
            }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteTransaction(transactionId: String): Result<Unit> {
        transactionsFlow.update { list -> list.filterNot { it.id == transactionId } }
        return Result.success(Unit)
    }

    override suspend fun deleteTransactionsByIds(transactionIds: List<String>): Result<Unit> {
        val set = transactionIds.toSet()
        transactionsFlow.update { list -> list.filterNot { it.id in set } }
        return Result.success(Unit)
    }

    override suspend fun upsertTransactionsBatch(transactions: List<Transaction>): Result<Unit> {
        val err = upsertTransactionError
        if (err != null) return Result.failure(err)
        upsertTransactionCalls.addAll(transactions)
        if (echoUpsertToSnapshot) {
            transactionsFlow.update { current ->
                val ids = transactions.map { it.id }.toSet()
                transactions + current.filterNot { it.id in ids }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun upsertBudget(budget: BudgetItem): Result<Unit> = Result.success(Unit)
    override suspend fun deleteBudget(budgetId: String): Result<Unit> = Result.success(Unit)
    override suspend fun upsertDebt(debt: DebtItem): Result<Unit> = Result.success(Unit)
    override suspend fun upsertDebtPayment(payment: DebtPayment): Result<Unit> = Result.success(Unit)
    override suspend fun deleteDebt(debtId: String): Result<Unit> = Result.success(Unit)
    override suspend fun upsertGoal(goal: GoalItem): Result<Unit> = Result.success(Unit)
    override suspend fun upsertGoalContribution(contribution: GoalContribution): Result<Unit> = Result.success(Unit)
    override suspend fun deleteGoal(goalId: String): Result<Unit> = Result.success(Unit)
    override suspend fun upsertShoppingItem(item: ShoppingItem): Result<Unit> = Result.success(Unit)
    override suspend fun deleteShoppingItem(itemId: String): Result<Unit> = Result.success(Unit)
    override suspend fun clearAllUserData(): Result<Unit> {
        transactionsFlow.value = emptyList()
        return Result.success(Unit)
    }

    override fun observeFamilies(uid: String): Flow<List<FamilyGroup>> = flowOf(emptyList())
    override fun observeIncomingInvitations(uid: String, email: String?): Flow<List<FamilyInvitation>> = flowOf(emptyList())
    override fun observeSentInvitations(uid: String): Flow<List<FamilyInvitation>> = flowOf(emptyList())
    override fun observeSharedRecords(familyId: String, uid: String): Flow<List<SharedFamilyRecord>> = flowOf(emptyList())
    override suspend fun createFamily(name: String, ownerDisplayName: String): Result<String> = Result.success("fam_1")
    override suspend fun sendFamilyInvitation(family: FamilyGroup, inviteeEmail: String, inviterDisplayName: String): Result<Unit> = Result.success(Unit)
    override suspend fun acceptInvitation(invitation: FamilyInvitation, memberDisplayName: String): Result<Unit> = Result.success(Unit)
    override suspend fun declineInvitation(invitationId: String): Result<Unit> = Result.success(Unit)
    override suspend fun revokeMemberAccess(family: FamilyGroup, targetUid: String, relatedInvitationId: String?, sharedRecordIds: List<String>): Result<Unit> = Result.success(Unit)
    override suspend fun revokePendingInvitation(invitationId: String): Result<Unit> = Result.success(Unit)
    override suspend fun leaveFamily(family: FamilyGroup, sharedRecordIds: List<String>): Result<Unit> = Result.success(Unit)
    override suspend fun shareTransactionToFamily(family: FamilyGroup, transaction: Transaction, categoryName: String, ownerDisplayName: String): Result<Unit> = Result.success(Unit)
    override suspend fun deleteSharedRecord(familyId: String, recordId: String): Result<Unit> = Result.success(Unit)
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IncomeFlowAndSyncTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: TemanBudgetinDatabase
    private lateinit var localRepository: FinanceRepository
    private lateinit var appPreferences: AppPreferences
    private lateinit var fakeCloud: FakeCloudFinanceGateway
    private lateinit var collectScope: CoroutineScope
    private lateinit var viewModelStore: ViewModelStore

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("teman_budgetin_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        database = Room.inMemoryDatabaseBuilder(context, TemanBudgetinDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        localRepository = FinanceRepository(database)
        appPreferences = AppPreferences(context)
        appPreferences.setDemoMode(false)
        fakeCloud = FakeCloudFinanceGateway()
        collectScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        viewModelStore = ViewModelStore()
    }

    @After
    fun tearDown() {
        collectScope.cancel()
        viewModelStore.clear()
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
        Thread.sleep(50)
        database.close()
    }

    private fun createViewModel(
        initialOnlineState: Boolean = true,
        isOfflineMode: Boolean = false
    ): MainViewModel {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainViewModel(
                    firestoreRepository = fakeCloud,
                    appPreferences = appPreferences,
                    currentUserId = "uid_test_family",
                    currentUserDisplayName = "Budi Keluarga",
                    currentUserEmail = "budi@example.com",
                    localRepository = localRepository,
                    isOfflineMode = isOfflineMode,
                    initialOnlineState = initialOnlineState
                ) as T
            }
        }
        val vm = ViewModelProvider(viewModelStore, factory)["vm_${System.nanoTime()}", MainViewModel::class.java]
        collectScope.launch { vm.uiState.collect {} }
        return vm
    }

    private fun waitForCondition(
        timeoutMillis: Long = 5_000L,
        pumpCompose: Boolean = false,
        predicate: () -> Boolean
    ) {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
            if (pumpCompose) composeRule.waitForIdle()
            if (predicate()) return
            Thread.sleep(15)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
        if (pumpCompose) composeRule.waitForIdle()
        assertTrue("Condition timed out after ${timeoutMillis}ms", predicate())
    }

    private fun waitForLoaded(vm: MainViewModel, pumpCompose: Boolean = false) {
        waitForCondition(timeoutMillis = 5_000L, pumpCompose = pumpCompose) {
            !vm.uiState.value.isLoading &&
                vm.uiState.value.wallets.isNotEmpty() &&
                vm.uiState.value.categories.isNotEmpty()
        }
    }

    @Test
    fun scenario1_addIncomeFromDashboard_online_requiresExplicitWallet_savesAndSyncsOnce() {
        val vm = createViewModel(initialOnlineState = true)
        var openedType by mutableStateOf<TransactionType?>(null)
        var closedForm by mutableStateOf(false)

        composeRule.setContent {
            val state = vm.uiState.collectAsStateWithLifecycle().value
            TemanBudgetinTheme(darkTheme = false) {
                if (openedType == null) {
                    DasborScreen(
                        uiState = state,
                        isDarkTheme = false,
                        onToggleTheme = {},
                        onRefresh = {},
                        onToggleDemoMode = {},
                        onSelectFilter = {},
                        onApplyCustomRange = { _, _ -> },
                        onAddTransactionClick = { type -> openedType = type },
                        onApproveRecurring = {},
                        onSkipRecurring = {},
                        onSeeAllBudgets = {},
                        onSeeAllGoals = {},
                        onOpenDebts = {},
                        onOpenShopping = {},
                        onOpenAnalysis = {},
                        onOpenTransaction = {}
                    )
                } else {
                    AddTransactionScreen(
                        initialType = openedType!!,
                        existingTransaction = null,
                        isDemoMode = state.isDemoMode,
                        isOfflineMode = state.isOfflineMode,
                        isDeviceOnline = state.isDeviceOnline,
                        categories = state.categories,
                        accounts = state.accounts,
                        wallets = state.wallets,
                        defaultWalletId = state.defaultWalletId,
                        debts = state.debtSummaries.map { it.debt },
                        onBack = { closedForm = true },
                        onSaveTransaction = { existingId, type, amount, categoryId, accountId, dateEpochDay, note, isRecurring, freq, linkedDebtId, createDebtFromLoan, loanPartyName, loanDueDateEpochDay, loanPriority, clientTransactionId ->
                            vm.saveTransaction(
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
                        }
                    )
                }
            }
        }

        waitForLoaded(vm, pumpCompose = true)

        // Open Add Income from Dashboard LazyColumn
        composeRule.onNodeWithTag("dasbor_screen_list")
            .performScrollToNode(hasTestTag("btn_add_income"))
        composeRule.onNodeWithTag("btn_add_income").performClick()
        waitForCondition(pumpCompose = true) { openedType == TransactionType.INCOME }

        // Enter nominal without selecting wallet -> must show wallet error and refuse silent fallback
        composeRule.onNodeWithTag("input_amount_rupiah").performTextInput("1500000")
        composeRule.onNodeWithTag("category_chip_cat_salary").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_save_transaction").performScrollTo().performClick()

        composeRule.onNodeWithTag("tx_wallet_error").performScrollTo().assertIsDisplayed()
        assertTrue(vm.uiState.value.transactions.isEmpty())
        assertFalse(closedForm)

        // Now explicitly select Rekening Keluarga wallet (acc_bank), add note, and save
        composeRule.onNodeWithTag("account_option_acc_bank").performScrollTo().performClick()
        composeRule.onNodeWithTag("input_note").performScrollTo().performTextInput("Gaji Bulanan")
        composeRule.onNodeWithTag("btn_save_transaction").performScrollTo().performClick()

        waitForCondition(pumpCompose = true) {
            closedForm &&
                vm.uiState.value.transactions.size == 1 &&
                vm.uiState.value.syncStatusItems.any { it.status == SyncStateStatus.SYNCED }
        }

        val savedTx = vm.uiState.value.transactions.single()
        assertEquals(TransactionType.INCOME, savedTx.type)
        assertEquals(1_500_000L, savedTx.amountRupiah)
        assertEquals("cat_salary", savedTx.categoryId)
        assertEquals("acc_bank", savedTx.accountId)
        assertTrue(savedTx.isWalletAllocated)
        assertEquals("Gaji Bulanan", savedTx.note)

        val bankBalance = vm.uiState.value.walletBalances.first { it.wallet.id == "acc_bank" }
        assertEquals(1_500_000L, bankBalance.currentBalanceRupiah)
        assertEquals(1_500_000L, vm.uiState.value.dashboardSummary.totalIncome)
        assertEquals(1, fakeCloud.upsertTransactionCalls.size)
        assertEquals(savedTx.id, fakeCloud.upsertTransactionCalls.single().id)
    }

    @Test
    fun scenario2_addIncomeFromTransaksi_online_usesSamePipelineAndUpdatesDashboardAndWallet() {
        val vm = createViewModel(initialOnlineState = true)
        var openedType by mutableStateOf<TransactionType?>(null)
        var showForm by mutableStateOf(false)

        composeRule.setContent {
            val state = vm.uiState.collectAsStateWithLifecycle().value
            TemanBudgetinTheme(darkTheme = false) {
                if (!showForm) {
                    TransaksiScreen(
                        uiState = state,
                        onSearchQueryChange = {},
                        onTypeFilterChange = { vm.selectTransactionTypeFilter(it) },
                        onAddTransactionClick = { type ->
                            openedType = type
                            showForm = true
                        },
                        onEditTransactionClick = {},
                        onDeleteTransaction = {},
                        onApproveRecurring = {},
                        onSkipRecurring = {},
                        onOpenAnalysis = {}
                    )
                } else {
                    AddTransactionScreen(
                        initialType = openedType!!,
                        existingTransaction = null,
                        isDemoMode = state.isDemoMode,
                        isOfflineMode = state.isOfflineMode,
                        isDeviceOnline = state.isDeviceOnline,
                        categories = state.categories,
                        accounts = state.accounts,
                        wallets = state.wallets,
                        defaultWalletId = state.defaultWalletId,
                        debts = state.debtSummaries.map { it.debt },
                        onBack = { showForm = false },
                        onSaveTransaction = { existingId, type, amount, categoryId, accountId, dateEpochDay, note, isRecurring, freq, linkedDebtId, createDebtFromLoan, loanPartyName, loanDueDateEpochDay, loanPriority, clientTransactionId ->
                            vm.saveTransaction(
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
                        }
                    )
                }
            }
        }

        waitForLoaded(vm, pumpCompose = true)

        // Tap direct Pemasukan CTA on Transaksi screen
        composeRule.onNodeWithTag("btn_transaksi_add_income").performClick()
        waitForCondition(pumpCompose = true) { showForm && openedType == TransactionType.INCOME }

        composeRule.onNodeWithTag("input_amount_rupiah").performTextInput("750000")
        composeRule.onNodeWithTag("category_chip_cat_bonus").performScrollTo().performClick()
        composeRule.onNodeWithTag("account_option_acc_ewallet").performScrollTo().performClick()
        composeRule.onNodeWithTag("input_note").performScrollTo().performTextInput("Bonus Proyek")
        composeRule.onNodeWithTag("btn_save_transaction").performScrollTo().performClick()

        waitForCondition(pumpCompose = true) {
            !showForm &&
                vm.uiState.value.transactions.size == 1 &&
                vm.uiState.value.syncStatusItems.any { it.status == SyncStateStatus.SYNCED }
        }

        val savedTx = vm.uiState.value.transactions.single()
        assertEquals(TransactionType.INCOME, savedTx.type)
        assertEquals(750_000L, savedTx.amountRupiah)
        assertEquals("cat_bonus", savedTx.categoryId)
        assertEquals("acc_ewallet", savedTx.accountId)
        assertTrue(savedTx.isWalletAllocated)

        // Confirm it renders in TransaksiScreen list and updates Dashboard summary & Wallet balance
        composeRule.onNodeWithTag("transaksi_screen_list")
            .performScrollToNode(hasTestTag("tx_item_${savedTx.id}"))
        composeRule.onNodeWithTag("tx_item_${savedTx.id}").assertIsDisplayed()
        assertEquals(750_000L, vm.uiState.value.walletBalances.first { it.wallet.id == "acc_ewallet" }.currentBalanceRupiah)
        assertEquals(750_000L, vm.uiState.value.dashboardSummary.totalIncome)
        assertEquals(1, fakeCloud.upsertTransactionCalls.size)

        // Also check room persistence directly
        runBlocking {
            val roomTx = localRepository.localTransactions.first().single()
            assertEquals(savedTx.id, roomTx.id)
            assertEquals("cat_bonus", roomTx.categoryId)
            assertEquals("acc_ewallet", roomTx.accountId)
        }
    }

    @Test
    fun scenario3_addIncomeOffline_queuesPendingSync_thenReconnectSyncsIdempotently() {
        val vm = createViewModel(initialOnlineState = false)
        waitForLoaded(vm)

        val today = DateUtils.todayEpochDay()
        val ok = vm.saveTransaction(
            existingId = null,
            type = TransactionType.INCOME,
            amountRupiah = 500_000L,
            categoryId = "cat_side",
            accountId = "acc_cash",
            dateEpochDay = today,
            note = "Penjualan Kue Offline",
            isRecurring = false,
            recurrenceFrequency = null,
            clientTransactionId = "tx_offline_01"
        )
        assertTrue(ok)

        waitForCondition {
            vm.uiState.value.transactions.any { it.id == "tx_offline_01" } &&
                vm.uiState.value.syncStatusItems.any {
                    it.entityId == "tx_offline_01" && it.status == SyncStateStatus.PENDING_SYNC
                }
        }

        // Still offline: zero cloud writes, balance already reflects local record once
        assertEquals(0, fakeCloud.upsertTransactionCalls.size)
        assertEquals(500_000L, vm.uiState.value.walletBalances.first { it.wallet.id == "acc_cash" }.currentBalanceRupiah)
        assertEquals(SyncStateStatus.PENDING_SYNC, vm.uiState.value.userProfile.syncStatus)

        // Device reconnects -> automatic sync triggers
        vm.updateDeviceOnlineStatus(true)
        waitForCondition {
            vm.uiState.value.syncStatusItems.any {
                it.entityId == "tx_offline_01" && it.status == SyncStateStatus.SYNCED
            }
        }

        assertEquals(1, fakeCloud.upsertTransactionCalls.size)
        assertEquals("tx_offline_01", fakeCloud.upsertTransactionCalls.single().id)
        assertEquals(1, vm.uiState.value.transactions.count { it.id == "tx_offline_01" })
        // Wallet balance stays 1x (+500_000L), never double counted
        assertEquals(500_000L, vm.uiState.value.walletBalances.first { it.wallet.id == "acc_cash" }.currentBalanceRupiah)
    }

    @Test
    fun scenario4_syncFailure_preservesLocalRecordAndMarksFailed_thenRetrySucceedsWithoutDuplicate() {
        val vm = createViewModel(initialOnlineState = true)
        waitForLoaded(vm)

        fakeCloud.upsertTransactionError = IOException("Koneksi timeout")
        val today = DateUtils.todayEpochDay()
        val saved = vm.saveTransaction(
            existingId = null,
            type = TransactionType.INCOME,
            amountRupiah = 1_200_000L,
            categoryId = "cat_salary",
            accountId = "acc_bank",
            dateEpochDay = today,
            note = "Gaji saat sinyal buruk",
            isRecurring = false,
            recurrenceFrequency = null,
            clientTransactionId = "tx_fail_01"
        )
        assertTrue(saved)

        waitForCondition {
            vm.uiState.value.syncStatusItems.any {
                it.entityId == "tx_fail_01" && it.status == SyncStateStatus.FAILED
            }
        }

        val failedItem = vm.uiState.value.syncStatusItems.first { it.entityId == "tx_fail_01" }
        assertEquals(SyncStateStatus.FAILED, failedItem.status)
        assertTrue(failedItem.canRetry)
        assertNotNull(failedItem.failureReason)
        assertEquals(1_200_000L, vm.uiState.value.walletBalances.first { it.wallet.id == "acc_bank" }.currentBalanceRupiah)

        // Simulate cloud snapshot emission without tx_fail_01 -> local FAILED record must NOT vanish
        fakeCloud.transactionsFlow.value = emptyList()
        waitForCondition {
            vm.uiState.value.transactions.any { it.id == "tx_fail_01" }
        }

        // Restore network & retry
        fakeCloud.upsertTransactionError = null
        vm.retrySyncItem(SyncMetadataEntity.key(SyncEntityType.TRANSACTION, "tx_fail_01"))

        waitForCondition {
            vm.uiState.value.syncStatusItems.any {
                it.entityId == "tx_fail_01" && it.status == SyncStateStatus.SYNCED
            }
        }

        assertEquals(1, fakeCloud.upsertTransactionCalls.size)
        assertEquals("tx_fail_01", fakeCloud.upsertTransactionCalls.single().id)
        assertEquals(1, vm.uiState.value.transactions.count { it.id == "tx_fail_01" })
        assertEquals(1_200_000L, vm.uiState.value.walletBalances.first { it.wallet.id == "acc_bank" }.currentBalanceRupiah)
    }

    @Test
    fun scenario5_doubleTapAndSnapshotLag_noDuplicateBalanceOrFlicker_andDefaultWalletWorks() {
        // Test snapshot-lag (echoUpsertToSnapshot = false) + default wallet + double-tap idempotency
        fakeCloud.echoUpsertToSnapshot = false
        val vm = createViewModel(initialOnlineState = true)
        waitForLoaded(vm)

        // Configure default wallet
        vm.setDefaultWallet("acc_ewallet")
        waitForCondition { vm.uiState.value.defaultWalletId == "acc_ewallet" }
        assertEquals("acc_ewallet", appPreferences.getDefaultWalletId())

        var saveCallbacks = 0
        composeRule.setContent {
            val state = vm.uiState.collectAsStateWithLifecycle().value
            TemanBudgetinTheme(darkTheme = false) {
                AddTransactionScreen(
                    initialType = TransactionType.INCOME,
                    existingTransaction = null,
                    isDemoMode = state.isDemoMode,
                    isOfflineMode = state.isOfflineMode,
                    isDeviceOnline = state.isDeviceOnline,
                    categories = state.categories,
                    accounts = state.accounts,
                    wallets = state.wallets,
                    defaultWalletId = state.defaultWalletId,
                    debts = emptyList(),
                    onBack = {},
                    onSaveTransaction = { existingId, type, amount, categoryId, accountId, dateEpochDay, note, isRecurring, freq, linkedDebtId, createDebtFromLoan, loanPartyName, loanDueDateEpochDay, loanPriority, clientTransactionId ->
                        saveCallbacks++
                        vm.saveTransaction(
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
                    }
                )
            }
        }

        // Default wallet acc_ewallet is pre-selected, so saving with nominal & category succeeds without error
        composeRule.onNodeWithTag("input_amount_rupiah").performTextInput("900000")
        composeRule.onNodeWithTag("category_chip_cat_salary").performScrollTo().performClick()
        // Double-tap Simpan
        composeRule.onNodeWithTag("btn_save_transaction").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_save_transaction").performClick()

        waitForCondition(pumpCompose = true) {
            vm.uiState.value.transactions.size == 1 &&
                vm.uiState.value.syncStatusItems.any { it.status == SyncStateStatus.SYNCED }
        }

        // Even with double tap and echoUpsertToSnapshot == false, transaction stays visible with SYNCED & 1x balance
        assertEquals(1, saveCallbacks)
        assertEquals(1, vm.uiState.value.transactions.size)
        val tx = vm.uiState.value.transactions.single()
        assertEquals("acc_ewallet", tx.accountId)
        assertEquals(900_000L, tx.amountRupiah)
        assertEquals(900_000L, vm.uiState.value.walletBalances.first { it.wallet.id == "acc_ewallet" }.currentBalanceRupiah)

        // Direct idempotent retry with same clientTransactionId overwrites same doc, never duplicates
        val retried = vm.saveTransaction(
            existingId = null,
            type = TransactionType.INCOME,
            amountRupiah = 900_000L,
            categoryId = "cat_salary",
            accountId = "acc_ewallet",
            dateEpochDay = tx.dateEpochDay,
            note = tx.note,
            isRecurring = false,
            recurrenceFrequency = null,
            clientTransactionId = tx.id
        )
        assertTrue(retried)
        waitForCondition(pumpCompose = true) {
            vm.uiState.value.transactions.size == 1
        }
        assertEquals(900_000L, vm.uiState.value.walletBalances.first { it.wallet.id == "acc_ewallet" }.currentBalanceRupiah)

        // Archiving default wallet clears defaultWalletId safely
        vm.toggleArchiveWallet("acc_ewallet", archive = true)
        waitForCondition(pumpCompose = true) { vm.uiState.value.defaultWalletId == null }
        assertNull(appPreferences.getDefaultWalletId())
    }

    @Test
    fun scenario6_and_7_validationRejectsMismatchedCategory_and_legacyUnallocatedRemainsUntouched() {
        val vm = createViewModel(initialOnlineState = true)
        waitForLoaded(vm)

        // Seed a legacy unallocated transaction directly into Room
        val today = DateUtils.todayEpochDay()
        val legacyTx = Transaction(
            id = "tx_legacy_v4",
            type = TransactionType.INCOME,
            amountRupiah = 350_000L,
            categoryId = "cat_salary",
            accountId = "",
            dateEpochDay = today - 5L,
            note = "Pemasukan lama sebelum fitur dompet",
            isWalletAllocated = false
        )
        runBlocking {
            localRepository.upsertTransaction(legacyTx)
            fakeCloud.transactionsFlow.value = listOf(legacyTx)
        }

        waitForCondition {
            vm.uiState.value.unallocatedTransactions.any { it.id == "tx_legacy_v4" }
        }

        // Validator & ViewModel reject INCOME saved with an EXPENSE category or "unallocated" wallet
        val mismatchResult = vm.saveTransaction(
            existingId = null,
            type = TransactionType.INCOME,
            amountRupiah = 200_000L,
            categoryId = "cat_groceries",
            accountId = "acc_cash",
            dateEpochDay = today,
            note = "Salah kategori",
            isRecurring = false,
            recurrenceFrequency = null
        )
        assertFalse(mismatchResult)

        val unallocatedTargetResult = vm.saveTransaction(
            existingId = null,
            type = TransactionType.INCOME,
            amountRupiah = 200_000L,
            categoryId = "cat_salary",
            accountId = "unallocated",
            dateEpochDay = today,
            note = "Tanpa dompet",
            isRecurring = false,
            recurrenceFrequency = null
        )
        assertFalse(unallocatedTargetResult)

        // Save valid new income to Tunai
        val validSave = vm.saveTransaction(
            existingId = null,
            type = TransactionType.INCOME,
            amountRupiah = 600_000L,
            categoryId = "cat_gift_income",
            accountId = "acc_cash",
            dateEpochDay = today,
            note = "Hadiah keluarga",
            isRecurring = false,
            recurrenceFrequency = null,
            clientTransactionId = "tx_new_cash_01"
        )
        assertTrue(validSave)

        waitForCondition {
            vm.uiState.value.transactions.any { it.id == "tx_new_cash_01" }
        }

        // Legacy transaction remains untouched & unallocated; only new tx affects acc_cash wallet
        val stillLegacy = vm.uiState.value.unallocatedTransactions.single { it.id == "tx_legacy_v4" }
        assertFalse(stillLegacy.isWalletAllocated)
        assertEquals("", stillLegacy.accountId)
        assertEquals(350_000L, stillLegacy.amountRupiah)
        assertEquals(600_000L, vm.uiState.value.walletBalances.first { it.wallet.id == "acc_cash" }.currentBalanceRupiah)
        assertEquals(950_000L, vm.uiState.value.dashboardSummary.totalIncome)

        // Direct unit check on TransactionValidator.validateComplete
        val validCheck = TransactionValidator.validateComplete(
            rawDigits = "250000",
            dateEpochDay = today,
            selectedCategory = SampleFinanceData.defaultCategories.first { it.id == "cat_salary" },
            expectedType = TransactionType.INCOME,
            accountId = "acc_bank",
            validAccountIds = setOf("acc_cash", "acc_bank", "acc_ewallet"),
            todayEpochDay = today
        )
        assertTrue(validCheck.isValid)
    }

    @Test
    fun addTransactionScreen_retainsUserCategoryAndWalletSelectionAcrossReemissionsAndSameTypeTap() {
        val categoriesState = MutableStateFlow(SampleFinanceData.defaultCategories)
        val walletsState = MutableStateFlow(SampleFinanceData.defaultBuiltInWallets())
        var savedAccount = ""
        var savedCategory = ""

        composeRule.setContent {
            val cats = categoriesState.collectAsStateWithLifecycle().value
            val wallets = walletsState.collectAsStateWithLifecycle().value
            TemanBudgetinTheme(darkTheme = false) {
                AddTransactionScreen(
                    initialType = TransactionType.INCOME,
                    existingTransaction = null,
                    isDemoMode = false,
                    categories = cats,
                    accounts = SampleFinanceData.localAccounts,
                    wallets = wallets,
                    defaultWalletId = null,
                    onBack = {},
                    onSaveTransaction = { _, _, _, categoryId, accountId, _, _, _, _, _, _, _, _, _, _ ->
                        savedCategory = categoryId
                        savedAccount = accountId
                        true
                    }
                )
            }
        }

        composeRule.onNodeWithTag("input_amount_rupiah").performTextInput("400000")
        composeRule.onNodeWithTag("category_chip_cat_bonus").performScrollTo().performClick()
        composeRule.onNodeWithTag("account_option_acc_bank").performScrollTo().performClick()

        // Tap already-selected INCOME chip and trigger new Flow list emissions -> selections must stay!
        composeRule.onNodeWithTag("tx_type_income").performScrollTo().performClick()
        categoriesState.value = SampleFinanceData.defaultCategories.toList()
        walletsState.value = SampleFinanceData.defaultBuiltInWallets().toList()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("btn_save_transaction").performScrollTo().performClick()
        assertEquals("cat_bonus", savedCategory)
        assertEquals("acc_bank", savedAccount)
    }
}
