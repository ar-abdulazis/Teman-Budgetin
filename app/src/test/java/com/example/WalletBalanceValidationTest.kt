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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.foundation.layout.Box
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.calculation.DateUtils
import com.example.data.local.AppPreferences
import com.example.data.local.FinanceRepository
import com.example.data.local.SyncEntityType
import com.example.data.local.SyncMetadataEntity
import com.example.data.local.SyncRecordStatus
import com.example.data.local.TemanBudgetinDatabase
import com.example.data.remote.CloudFinanceGateway
import com.example.data.remote.FirestoreFinanceRepository
import com.example.model.BudgetItem
import com.example.model.DebtItem
import com.example.model.DebtKind
import com.example.model.DebtPayment
import com.example.model.DebtPriority
import com.example.model.FamilyGroup
import com.example.model.FamilyInvitation
import com.example.model.GoalContribution
import com.example.model.GoalItem
import com.example.model.InvestmentTransactionKind
import com.example.model.SharedFamilyRecord
import com.example.model.ShoppingItem
import com.example.model.SyncStateStatus
import com.example.model.Transaction
import com.example.model.TransactionType
import com.example.model.WalletBalanceBlockReason
import com.example.ui.components.InsufficientFundsDialog
import com.example.ui.screens.AddTransactionScreen
import com.example.ui.screens.DompetScreen
import com.example.ui.theme.TemanBudgetinTheme
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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

private class WalletTestCloudGateway : CloudFinanceGateway {
    val transactionsFlow = MutableStateFlow<List<Transaction>>(emptyList())
    val debtsFlow = MutableStateFlow<List<DebtItem>>(emptyList())
    val debtPaymentsFlow = MutableStateFlow<List<DebtPayment>>(emptyList())
    val goalsFlow = MutableStateFlow<List<GoalItem>>(emptyList())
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
    override fun observeDebts(uid: String): Flow<List<DebtItem>> = debtsFlow
    override fun observeDebtPayments(uid: String): Flow<List<DebtPayment>> = debtPaymentsFlow
    override fun observeGoals(uid: String): Flow<List<GoalItem>> = goalsFlow
    override fun observeGoalContributions(uid: String): Flow<List<GoalContribution>> = flowOf(emptyList())
    override fun observeShoppingItems(uid: String): Flow<List<ShoppingItem>> = flowOf(emptyList())

    override suspend fun upsertTransaction(transaction: Transaction): Result<Unit> {
        val err = upsertTransactionError
        if (err != null) return Result.failure(err)
        upsertTransactionCalls.add(transaction)
        if (echoUpsertToSnapshot) {
            transactionsFlow.update { current ->
                listOf(transaction) + current.filterNot { it.id == transaction.id }
            }
        }
        return Result.success(Unit)
    }

    override suspend fun deleteTransaction(transactionId: String): Result<Unit> {
        transactionsFlow.update { list -> list.filterNot { it.id == transactionId } }
        return Result.success(Unit)
    }

    override suspend fun deleteTransactionsByIds(transactionIds: List<String>): Result<Unit> {
        val ids = transactionIds.toSet()
        transactionsFlow.update { list -> list.filterNot { it.id in ids } }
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
    override suspend fun upsertDebt(debt: DebtItem): Result<Unit> {
        debtsFlow.update { list -> listOf(debt) + list.filterNot { it.id == debt.id } }
        return Result.success(Unit)
    }

    override suspend fun upsertDebtPayment(payment: DebtPayment): Result<Unit> {
        debtPaymentsFlow.update { list -> listOf(payment) + list.filterNot { it.id == payment.id } }
        return Result.success(Unit)
    }

    override suspend fun deleteDebt(debtId: String): Result<Unit> {
        debtsFlow.update { list -> list.filterNot { it.id == debtId } }
        return Result.success(Unit)
    }

    override suspend fun upsertGoal(goal: GoalItem): Result<Unit> {
        goalsFlow.update { list -> listOf(goal) + list.filterNot { it.id == goal.id } }
        return Result.success(Unit)
    }

    override suspend fun upsertGoalContribution(contribution: GoalContribution): Result<Unit> = Result.success(Unit)
    override suspend fun deleteGoal(goalId: String): Result<Unit> = Result.success(Unit)
    override suspend fun upsertShoppingItem(item: ShoppingItem): Result<Unit> = Result.success(Unit)
    override suspend fun deleteShoppingItem(itemId: String): Result<Unit> = Result.success(Unit)
    override suspend fun clearAllUserData(): Result<Unit> = Result.success(Unit)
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
class WalletBalanceValidationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: TemanBudgetinDatabase
    private lateinit var localRepository: FinanceRepository
    private lateinit var appPreferences: AppPreferences
    private lateinit var fakeCloud: WalletTestCloudGateway
    private lateinit var collectScope: CoroutineScope
    private lateinit var viewModelStore: ViewModelStore

    private val today = DateUtils.todayEpochDay()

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
        fakeCloud = WalletTestCloudGateway()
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
                    currentUserId = "uid_balance_test",
                    currentUserDisplayName = "Tester",
                    currentUserEmail = "tester@example.com",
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
        waitForCondition(pumpCompose = pumpCompose) {
            !vm.uiState.value.isLoading &&
                vm.uiState.value.wallets.isNotEmpty() &&
                vm.uiState.value.categories.isNotEmpty()
        }
    }

    private fun walletBalance(vm: MainViewModel, walletId: String): Long =
        vm.uiState.value.walletBalances.first { it.wallet.id == walletId }.currentBalanceRupiah

    private fun spendableBalance(vm: MainViewModel, walletId: String): Long =
        vm.uiState.value.walletBalances.first { it.wallet.id == walletId }.spendableBalanceRupiah

    @Test
    fun scenario1_zeroBalance_blocksExpense_andKeepsBalanceUnchanged() {
        val vm = createViewModel()
        waitForLoaded(vm)

        assertEquals(0L, walletBalance(vm, "acc_cash"))

        val saved = vm.saveTransaction(
            existingId = null,
            type = TransactionType.EXPENSE,
            amountRupiah = 25_000L,
            categoryId = "cat_groceries",
            accountId = "acc_cash",
            dateEpochDay = today,
            note = "Beli sayur",
            isRecurring = false,
            recurrenceFrequency = null,
            clientTransactionId = "tx_zero_block"
        )
        assertFalse(saved)
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))

        val prompt = vm.uiState.value.insufficientFundsPrompt
        assertNotNull(prompt)
        assertEquals("acc_cash", prompt!!.walletId)
        assertEquals(0L, prompt.availableBalanceRupiah)
        assertEquals(25_000L, prompt.totalRequiredRupiah)
        assertEquals(25_000L, prompt.shortfallRupiah)
        assertEquals(0, vm.uiState.value.transactions.size)
        assertEquals(0L, walletBalance(vm, "acc_cash"))
    }

    @Test
    fun scenario2_insufficientBalance_uiPrompt_chooseOtherWallet_and_transferNavigation_neverAutoTransfers() {
        val vm = createViewModel()
        waitForLoaded(vm)

        // Seed acc_cash = 50_000, acc_bank = 300_000
        assertTrue(
            vm.saveTransaction(
                existingId = null,
                type = TransactionType.INCOME,
                amountRupiah = 50_000L,
                categoryId = "cat_salary",
                accountId = "acc_cash",
                dateEpochDay = today,
                note = "Kas awal",
                isRecurring = false,
                recurrenceFrequency = null,
                clientTransactionId = "tx_inc_cash"
            )
        )
        assertTrue(
            vm.saveTransaction(
                existingId = null,
                type = TransactionType.INCOME,
                amountRupiah = 300_000L,
                categoryId = "cat_salary",
                accountId = "acc_bank",
                dateEpochDay = today,
                note = "Saldo bank",
                isRecurring = false,
                recurrenceFrequency = null,
                clientTransactionId = "tx_inc_bank"
            )
        )
        waitForCondition { walletBalance(vm, "acc_cash") == 50_000L && walletBalance(vm, "acc_bank") == 300_000L }

        var navigatedToTransferTarget by mutableStateOf<String?>(null)
        var screenClosed by mutableStateOf(false)

        composeRule.setContent {
            val state = vm.uiState.collectAsStateWithLifecycle().value
            TemanBudgetinTheme(darkTheme = false) {
                Box {
                    AddTransactionScreen(
                        initialType = TransactionType.EXPENSE,
                        existingTransaction = null,
                        isDemoMode = state.isDemoMode,
                        isOfflineMode = state.isOfflineMode,
                        isDeviceOnline = state.isDeviceOnline,
                        categories = state.categories,
                        accounts = state.accounts,
                        wallets = state.wallets,
                        walletBalances = state.walletBalances,
                        defaultWalletId = state.defaultWalletId,
                        selectedAlternativeWalletEvent = state.selectedAlternativeWalletEvent,
                        focusAmountInputNonce = state.focusAmountInputNonce,
                        onBack = { screenClosed = true },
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

                    if (navigatedToTransferTarget != null) {
                        DompetScreen(
                            uiState = state,
                            onBack = { navigatedToTransferTarget = null },
                            onSaveWallet = { _, _, _, _, _, _, _ -> false },
                            onToggleArchiveWallet = { _, _ -> },
                            onRecordTransfer = { fromId, toId, amt, dateDay, note, fee, goalId ->
                                vm.recordWalletTransfer(fromId, toId, amt, dateDay, note, fee, goalId)
                            },
                            onDeleteTransfer = {},
                            onAllocateLegacyTransaction = { _, _ -> },
                            onAllocateLegacyTransactionsBatch = { _, _ -> },
                            onDismissMessages = {},
                            initialTransferToWalletId = navigatedToTransferTarget,
                            onConsumeTransferPrefill = { vm.consumePendingWalletTransferToId() }
                        )
                    }

                    state.insufficientFundsPrompt?.let { details ->
                        InsufficientFundsDialog(
                            details = details,
                            onDismiss = { vm.dismissInsufficientFundsPrompt() },
                            onSelectAlternativeWallet = { vm.selectAlternativeWalletForForm(it) },
                            onTransferFunds = { targetId ->
                                vm.requestFundTransferToWallet(targetId)
                                navigatedToTransferTarget = targetId
                            },
                            onEditAmount = { vm.requestEditAmountFromInsufficientFunds() },
                            onOpenSyncCenter = {}
                        )
                    }
                }
            }
        }

        // Try expense 120_000 on acc_cash (shortfall 70_000)
        composeRule.onNodeWithTag("input_amount_rupiah").performTextInput("120000")
        composeRule.onNodeWithTag("account_option_acc_cash").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_save_transaction").performScrollTo().performClick()

        waitForCondition(pumpCompose = true) { vm.uiState.value.insufficientFundsPrompt != null }
        composeRule.onNodeWithTag("dialog_insufficient_funds").assertIsDisplayed()
        assertEquals(70_000L, vm.uiState.value.insufficientFundsPrompt!!.shortfallRupiah)
        assertTrue(vm.uiState.value.insufficientFundsPrompt!!.alternativeWallets.any { it.wallet.id == "acc_bank" })
        assertFalse(screenClosed)

        // Tap "Pindahkan dana" -> navigates to Dompet transfer dialog WITHOUT creating a transfer automatically
        composeRule.onNodeWithTag("btn_insufficient_transfer_funds").performScrollTo().performClick()
        waitForCondition(pumpCompose = true) { navigatedToTransferTarget == "acc_cash" }
        composeRule.onNodeWithTag("btn_confirm_wallet_transfer").assertIsDisplayed()
        assertEquals(0, vm.uiState.value.walletTransfers.size)

        // Back out without executing transfer; return to kept AddTransactionScreen
        navigatedToTransferTarget = null
        composeRule.waitForIdle()

        // Try saving 500_000 from acc_cash -> NO wallet has 500_000, so "Pilih dompet lain" must NOT be shown!
        val promptHigh = vm.saveTransaction(
            existingId = null,
            type = TransactionType.EXPENSE,
            amountRupiah = 500_000L,
            categoryId = "cat_groceries",
            accountId = "acc_cash",
            dateEpochDay = today,
            note = "Terlalu besar",
            isRecurring = false,
            recurrenceFrequency = null,
            clientTransactionId = "tx_too_high"
        )
        assertFalse(promptHigh)
        waitForCondition(pumpCompose = true) { vm.uiState.value.insufficientFundsPrompt?.totalRequiredRupiah == 500_000L }
        assertTrue(vm.uiState.value.insufficientFundsPrompt!!.alternativeWallets.isEmpty())
        composeRule.onNodeWithTag("btn_insufficient_choose_other_wallet").assertDoesNotExist()
        composeRule.onNodeWithTag("btn_insufficient_cancel").performClick()
        composeRule.waitForIdle()

        // Retry 120_000 and pick acc_bank via "Pilih dompet lain" -> preserves amount and saves to acc_bank!
        composeRule.onNodeWithTag("btn_save_transaction").performScrollTo().performClick()
        waitForCondition(pumpCompose = true) { vm.uiState.value.insufficientFundsPrompt != null }
        composeRule.onNodeWithTag("btn_insufficient_choose_other_wallet").performScrollTo().performClick()
        composeRule.onNodeWithTag("alternative_wallet_option_acc_bank").performScrollTo().performClick()
        waitForCondition(pumpCompose = true) {
            vm.uiState.value.insufficientFundsPrompt == null &&
                vm.uiState.value.selectedAlternativeWalletEvent?.second == "acc_bank"
        }
        composeRule.onNodeWithTag("btn_save_transaction").performScrollTo().performClick()

        waitForCondition(pumpCompose = true) { screenClosed && walletBalance(vm, "acc_bank") == 180_000L }
        assertEquals(50_000L, walletBalance(vm, "acc_cash"))
        assertEquals(180_000L, walletBalance(vm, "acc_bank"))
    }

    @Test
    fun scenario3_exactBalanceExpense_succeeds_andResultsInZero() {
        val vm = createViewModel()
        waitForLoaded(vm)

        assertTrue(
            vm.saveTransaction(
                existingId = null,
                type = TransactionType.INCOME,
                amountRupiah = 100_000L,
                categoryId = "cat_salary",
                accountId = "acc_cash",
                dateEpochDay = today,
                note = "Modal pas",
                isRecurring = false,
                recurrenceFrequency = null,
                clientTransactionId = "tx_exact_inc"
            )
        )
        waitForCondition { walletBalance(vm, "acc_cash") == 100_000L }

        val paid = vm.saveTransaction(
            existingId = null,
            type = TransactionType.EXPENSE,
            amountRupiah = 100_000L,
            categoryId = "cat_groceries",
            accountId = "acc_cash",
            dateEpochDay = today,
            note = "Bayar pas",
            isRecurring = false,
            recurrenceFrequency = null,
            clientTransactionId = "tx_exact_exp"
        )
        assertTrue(paid)
        waitForCondition { walletBalance(vm, "acc_cash") == 0L }
        assertNull(vm.uiState.value.insufficientFundsPrompt)
    }

    @Test
    fun scenario4_transferValidation_checksAmountPlusFee() {
        val vm = createViewModel()
        waitForLoaded(vm)

        assertTrue(
            vm.saveTransaction(
                existingId = null,
                type = TransactionType.INCOME,
                amountRupiah = 100_000L,
                categoryId = "cat_salary",
                accountId = "acc_bank",
                dateEpochDay = today,
                note = "Saldo bank",
                isRecurring = false,
                recurrenceFrequency = null,
                clientTransactionId = "tx_trf_seed"
            )
        )
        waitForCondition { walletBalance(vm, "acc_bank") == 100_000L }

        // 100_000 + fee 2_500 = 102_500 > 100_000 -> must block!
        val blocked = vm.recordWalletTransfer(
            fromWalletId = "acc_bank",
            toWalletId = "acc_ewallet",
            amountRupiah = 100_000L,
            dateEpochDay = today,
            note = "Top up penuh",
            feeRupiah = 2_500L
        )
        assertFalse(blocked)
        assertEquals(2_500L, vm.uiState.value.insufficientFundsPrompt?.shortfallRupiah)
        assertEquals(0, vm.uiState.value.walletTransfers.size)
        vm.dismissInsufficientFundsPrompt()

        // 97_500 + fee 2_500 = 100_000 -> allowed!
        val allowed = vm.recordWalletTransfer(
            fromWalletId = "acc_bank",
            toWalletId = "acc_ewallet",
            amountRupiah = 97_500L,
            dateEpochDay = today,
            note = "Top up pas biaya",
            feeRupiah = 2_500L
        )
        assertTrue(allowed)
        waitForCondition {
            walletBalance(vm, "acc_bank") == 0L &&
                walletBalance(vm, "acc_ewallet") == 97_500L
        }
    }

    @Test
    fun scenario5_debtPayment_and_investmentDeposit_blockedWhenPrincipalPlusFeeExceedsBalance() {
        val vm = createViewModel()
        waitForLoaded(vm)

        assertTrue(
            vm.saveTransaction(
                existingId = null,
                type = TransactionType.INCOME,
                amountRupiah = 100_000L,
                categoryId = "cat_salary",
                accountId = "acc_bank",
                dateEpochDay = today,
                note = "Saldo",
                isRecurring = false,
                recurrenceFrequency = null,
                clientTransactionId = "tx_s5_seed"
            )
        )
        waitForCondition { walletBalance(vm, "acc_bank") == 100_000L }

        // Create a debt (not deducting wallet on create)
        assertTrue(
            vm.saveDebt(
                existingId = null,
                kind = DebtKind.DEBT,
                partyName = "Koperasi",
                initialPrincipalRupiah = 500_000L,
                dueDateEpochDay = today + 30L,
                scheduleLabel = "Bulanan",
                note = "",
                priority = DebtPriority.HIGH,
                monthlyInterestPercent = null,
                latePenaltyRupiah = null,
                minimumPaymentRupiah = null,
                sourceWalletId = null,
                deductFromWalletOnCreate = false
            )
        )
        waitForCondition { vm.uiState.value.debtSummaries.size == 1 }
        val debtId = vm.uiState.value.debtSummaries.single().debt.id

        // Pay debt 95_000 + interest 10_000 = 105_000 > 100_000 -> blocked
        val debtBlocked = vm.recordDebtPayment(
            debtId = debtId,
            amountRupiah = 95_000L,
            paidDateEpochDay = today,
            note = "Cicilan",
            alsoRecordTransaction = true,
            accountId = "acc_bank",
            interestOrFeeRupiah = 10_000L
        )
        assertFalse(debtBlocked)
        assertEquals(5_000L, vm.uiState.value.insufficientFundsPrompt?.shortfallRupiah)
        vm.dismissInsufficientFundsPrompt()

        // Investment deposit 90_000 + fee 15_000 = 105_000 > 100_000 -> blocked
        assertTrue(vm.saveInvestmentAccount(null, "Reksadana Pasar Uang", "Bibit", "Reksadana", ""))
        waitForCondition { vm.uiState.value.investmentAccounts.size == 1 }
        val invId = vm.uiState.value.investmentAccounts.single().id

        val invBlocked = vm.recordInvestmentTransaction(
            investmentAccountId = invId,
            walletId = "acc_bank",
            kind = InvestmentTransactionKind.DEPOSIT,
            amountRupiah = 90_000L,
            feeRupiah = 15_000L,
            dateEpochDay = today,
            note = "Setor bulanan"
        )
        assertFalse(invBlocked)
        assertEquals(5_000L, vm.uiState.value.insufficientFundsPrompt?.shortfallRupiah)
        assertEquals(100_000L, walletBalance(vm, "acc_bank"))
    }

    @Test
    fun scenario6_incomingOperations_alwaysSucceed_withZeroStartingBalance() {
        val vm = createViewModel()
        waitForLoaded(vm)

        assertEquals(0L, walletBalance(vm, "acc_cash"))
        assertEquals(0L, walletBalance(vm, "acc_bank"))

        // 1. Income at balance 0 succeeds
        assertTrue(
            vm.saveTransaction(
                existingId = null,
                type = TransactionType.INCOME,
                amountRupiah = 150_000L,
                categoryId = "cat_salary",
                accountId = "acc_cash",
                dateEpochDay = today,
                note = "Honor",
                isRecurring = false,
                recurrenceFrequency = null,
                clientTransactionId = "tx_in_zero"
            )
        )

        // 2. Receivable repayment into acc_bank at balance 0 succeeds
        assertTrue(
            vm.saveDebt(
                existingId = null,
                kind = DebtKind.RECEABLE,
                partyName = "Andi",
                initialPrincipalRupiah = 200_000L,
                dueDateEpochDay = today + 14L,
                scheduleLabel = "Sekali bayar",
                note = "",
                priority = DebtPriority.MEDIUM,
                monthlyInterestPercent = null,
                latePenaltyRupiah = null,
                minimumPaymentRupiah = null,
                sourceWalletId = null,
                deductFromWalletOnCreate = false
            )
        )
        waitForCondition { vm.uiState.value.debtSummaries.size == 1 }
        val receivableId = vm.uiState.value.debtSummaries.single().debt.id

        assertTrue(
            vm.recordDebtPayment(
                debtId = receivableId,
                amountRupiah = 100_000L,
                paidDateEpochDay = today,
                note = "Cicilan piutang",
                alsoRecordTransaction = true,
                accountId = "acc_bank",
                interestOrFeeRupiah = 0L
            )
        )

        // 3. Investment withdrawal into acc_ewallet at balance 0 succeeds
        assertTrue(vm.saveInvestmentAccount(null, "Deposito", "Bank", "Deposito", ""))
        waitForCondition { vm.uiState.value.investmentAccounts.size == 1 }
        val invId = vm.uiState.value.investmentAccounts.single().id

        assertTrue(
            vm.recordInvestmentTransaction(
                investmentAccountId = invId,
                walletId = "acc_ewallet",
                kind = InvestmentTransactionKind.WITHDRAWAL,
                amountRupiah = 75_000L,
                feeRupiah = 0L,
                dateEpochDay = today,
                note = "Pencairan"
            )
        )

        waitForCondition {
            walletBalance(vm, "acc_cash") == 150_000L &&
                walletBalance(vm, "acc_bank") == 100_000L &&
                walletBalance(vm, "acc_ewallet") == 75_000L
        }
        assertNull(vm.uiState.value.insufficientFundsPrompt)
    }

    @Test
    fun scenario7_rapidDoubleTap_deductsOnce_andBlocksSecondSimultaneousOutgoing() {
        val vm = createViewModel()
        waitForLoaded(vm)

        assertTrue(
            vm.saveTransaction(
                existingId = null,
                type = TransactionType.INCOME,
                amountRupiah = 100_000L,
                categoryId = "cat_salary",
                accountId = "acc_cash",
                dateEpochDay = today,
                note = "Saldo awal",
                isRecurring = false,
                recurrenceFrequency = null,
                clientTransactionId = "tx_s7_seed"
            )
        )
        waitForCondition { walletBalance(vm, "acc_cash") == 100_000L }

        // Fire two rapid different outgoing expenses back-to-back before Room emits update
        val first = vm.saveTransaction(
            existingId = null,
            type = TransactionType.EXPENSE,
            amountRupiah = 80_000L,
            categoryId = "cat_groceries",
            accountId = "acc_cash",
            dateEpochDay = today,
            note = "Belanja 1",
            isRecurring = false,
            recurrenceFrequency = null,
            clientTransactionId = "tx_s7_exp1"
        )
        val second = vm.saveTransaction(
            existingId = null,
            type = TransactionType.EXPENSE,
            amountRupiah = 80_000L,
            categoryId = "cat_groceries",
            accountId = "acc_cash",
            dateEpochDay = today,
            note = "Belanja 2",
            isRecurring = false,
            recurrenceFrequency = null,
            clientTransactionId = "tx_s7_exp2"
        )

        assertTrue(first)
        assertFalse(second)
        waitForCondition { walletBalance(vm, "acc_cash") == 20_000L }
        assertEquals(20_000L, walletBalance(vm, "acc_cash"))
        assertEquals(1, vm.uiState.value.transactions.count { it.type == TransactionType.EXPENSE })
    }

    @Test
    fun scenario8_offlineAndSyncFailure_countsPendingLocally_andSyncConflictBlocksOutgoing() {
        val vm = createViewModel(initialOnlineState = true)
        waitForLoaded(vm)

        assertTrue(
            vm.saveTransaction(
                existingId = null,
                type = TransactionType.INCOME,
                amountRupiah = 100_000L,
                categoryId = "cat_salary",
                accountId = "acc_bank",
                dateEpochDay = today,
                note = "Saldo bank",
                isRecurring = false,
                recurrenceFrequency = null,
                clientTransactionId = "tx_s8_seed"
            )
        )
        waitForCondition { walletBalance(vm, "acc_bank") == 100_000L }

        // Simulate failed cloud sync when saving offline/timeout expense 70_000
        fakeCloud.upsertTransactionError = IOException("Offline timeout")
        val firstExp = vm.saveTransaction(
            existingId = null,
            type = TransactionType.EXPENSE,
            amountRupiah = 70_000L,
            categoryId = "cat_groceries",
            accountId = "acc_bank",
            dateEpochDay = today,
            note = "Pengeluaran saat sinyal mati",
            isRecurring = false,
            recurrenceFrequency = null,
            clientTransactionId = "tx_s8_exp_fail"
        )
        assertTrue(firstExp)

        waitForCondition {
            vm.uiState.value.syncStatusItems.any {
                it.entityId == "tx_s8_exp_fail" && it.status == SyncStateStatus.FAILED
            } && walletBalance(vm, "acc_bank") == 30_000L
        }

        // Second expense 50_000 must see only 30_000 remaining and be blocked!
        val secondExp = vm.saveTransaction(
            existingId = null,
            type = TransactionType.EXPENSE,
            amountRupiah = 50_000L,
            categoryId = "cat_groceries",
            accountId = "acc_bank",
            dateEpochDay = today,
            note = "Melebihi sisa offline",
            isRecurring = false,
            recurrenceFrequency = null,
            clientTransactionId = "tx_s8_exp_block"
        )
        assertFalse(secondExp)
        assertEquals(30_000L, vm.uiState.value.insufficientFundsPrompt?.availableBalanceRupiah)
        vm.dismissInsufficientFundsPrompt()

        // Seed an unresolved CONFLICT sync metadata entry for tx_s8_exp_fail and verify outgoing is blocked with SYNC_CONFLICT_UNVERIFIED
        runBlocking<Unit> {
            localRepository.markSyncStatus(
                entityType = SyncEntityType.TRANSACTION,
                entityId = "tx_s8_exp_fail",
                ownerProfileId = "uid_balance_test",
                syncStatus = SyncRecordStatus.CONFLICT
            )
        }
        waitForCondition {
            vm.uiState.value.walletBalances.first { it.wallet.id == "acc_bank" }.hasBalanceSyncConflict
        }

        val conflictBlocked = vm.saveTransaction(
            existingId = null,
            type = TransactionType.EXPENSE,
            amountRupiah = 10_000L,
            categoryId = "cat_groceries",
            accountId = "acc_bank",
            dateEpochDay = today,
            note = "Belanja saat konflik",
            isRecurring = false,
            recurrenceFrequency = null,
            clientTransactionId = "tx_s8_conflict_block"
        )
        assertFalse(conflictBlocked)
        assertEquals(
            WalletBalanceBlockReason.SYNC_CONFLICT_UNVERIFIED,
            vm.uiState.value.insufficientFundsPrompt?.blockReason
        )
    }

    @Test
    fun scenario9_legacyNegativeWallet_showsReviewBadge_preservesOldTx_blocksNewOutgoingUntilFunded() {
        runBlocking {
            localRepository.upsertTransaction(
                Transaction(
                    id = "tx_legacy_neg",
                    type = TransactionType.EXPENSE,
                    amountRupiah = 120_000L,
                    categoryId = "cat_groceries",
                    accountId = "acc_cash",
                    dateEpochDay = today,
                    note = "Catatan lama negatif",
                    isWalletAllocated = true
                )
            )
        }

        val vm = createViewModel(isOfflineMode = true)
        waitForLoaded(vm)

        val cashItem = vm.uiState.value.walletBalances.first { it.wallet.id == "acc_cash" }
        assertEquals(-120_000L, cashItem.currentBalanceRupiah)
        assertTrue(cashItem.needsBalanceReview)

        composeRule.setContent {
            val state = vm.uiState.collectAsStateWithLifecycle().value
            TemanBudgetinTheme(darkTheme = false) {
                DompetScreen(
                    uiState = state,
                    onBack = {},
                    onSaveWallet = { _, _, _, _, _, _, _ -> false },
                    onToggleArchiveWallet = { _, _ -> },
                    onRecordTransfer = { _, _, _, _, _, _, _ -> false },
                    onDeleteTransfer = {},
                    onAllocateLegacyTransaction = { _, _ -> },
                    onAllocateLegacyTransactionsBatch = { _, _ -> },
                    onDismissMessages = {}
                )
            }
        }

        composeRule.onNodeWithTag("dompet_screen_list")
            .performScrollToNode(hasTestTag("wallet_card_acc_cash"))
        composeRule.onNodeWithTag("wallet_review_badge_acc_cash", useUnmergedTree = true)
            .assertIsDisplayed()

        // New outgoing on legacy negative wallet is blocked with LEGACY_NEGATIVE_BALANCE
        val blocked = vm.saveTransaction(
            existingId = null,
            type = TransactionType.EXPENSE,
            amountRupiah = 10_000L,
            categoryId = "cat_groceries",
            accountId = "acc_cash",
            dateEpochDay = today,
            note = "Keluar baru",
            isRecurring = false,
            recurrenceFrequency = null,
            clientTransactionId = "tx_after_legacy"
        )
        assertFalse(blocked)
        assertEquals(
            WalletBalanceBlockReason.LEGACY_NEGATIVE_BALANCE,
            vm.uiState.value.insufficientFundsPrompt?.blockReason
        )
        // Legacy tx was untouched
        assertEquals(120_000L, vm.uiState.value.transactions.first { it.id == "tx_legacy_neg" }.amountRupiah)
    }

    @Test
    fun scenario10_virtualGoalAllocationDoesNotBlock_unlessExplicitlyLocked() {
        val vm = createViewModel(isOfflineMode = true)
        waitForLoaded(vm)

        assertTrue(
            vm.saveTransaction(
                existingId = null,
                type = TransactionType.INCOME,
                amountRupiah = 200_000L,
                categoryId = "cat_salary",
                accountId = "acc_bank",
                dateEpochDay = today,
                note = "Saldo",
                isRecurring = false,
                recurrenceFrequency = null,
                clientTransactionId = "tx_s10_inc"
            )
        )
        vm.saveGoal(null, "Dana Darurat", "Tabungan", 1_000_000L, 0L, null)
        waitForCondition { vm.uiState.value.goalSummaries.size == 1 && walletBalance(vm, "acc_bank") == 200_000L }
        val goalId = vm.uiState.value.goalSummaries.single().goal.id

        // Allocate 150_000 virtually to the goal (unlocked by default)
        assertTrue(vm.addGoalAllocation(goalId, "acc_bank", 150_000L, "Sisih virtual"))
        waitForCondition { vm.uiState.value.goalAllocations.size == 1 }
        val allocId = vm.uiState.value.goalAllocations.single().id

        // Spendable balance remains 200_000 while allocation is virtual/unlocked
        assertEquals(200_000L, spendableBalance(vm, "acc_bank"))

        // Lock the allocation -> spendable balance drops to 50_000!
        vm.toggleGoalAllocationLock(allocId, true)
        waitForCondition { spendableBalance(vm, "acc_bank") == 50_000L }

        val blocked = vm.saveTransaction(
            existingId = null,
            type = TransactionType.EXPENSE,
            amountRupiah = 100_000L,
            categoryId = "cat_groceries",
            accountId = "acc_bank",
            dateEpochDay = today,
            note = "Coba belanja melampaui saldo tidak terkunci",
            isRecurring = false,
            recurrenceFrequency = null,
            clientTransactionId = "tx_s10_locked_block"
        )
        assertFalse(blocked)
        assertEquals(50_000L, vm.uiState.value.insufficientFundsPrompt?.availableBalanceRupiah)
        vm.dismissInsufficientFundsPrompt()

        // Unlock -> spending 100_000 now succeeds!
        vm.toggleGoalAllocationLock(allocId, false)
        waitForCondition { spendableBalance(vm, "acc_bank") == 200_000L }
        val allowedAfterUnlock = vm.saveTransaction(
            existingId = null,
            type = TransactionType.EXPENSE,
            amountRupiah = 100_000L,
            categoryId = "cat_groceries",
            accountId = "acc_bank",
            dateEpochDay = today,
            note = "Belanja setelah buka kunci",
            isRecurring = false,
            recurrenceFrequency = null,
            clientTransactionId = "tx_s10_unlocked_ok"
        )
        assertTrue(allowedAfterUnlock)
        waitForCondition { walletBalance(vm, "acc_bank") == 100_000L }
    }
}
