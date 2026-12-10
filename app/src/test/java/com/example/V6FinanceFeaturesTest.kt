package com.example

import com.example.backup.BackupManager
import com.example.backup.BackupSnapshotData
import com.example.calculation.DateUtils
import com.example.calculation.FinanceCalculator
import com.example.calculation.ZakatCalculator
import com.example.data.SampleFinanceData
import com.example.model.DateRange
import com.example.model.DebtItem
import com.example.model.DebtKind
import com.example.model.DebtPayment
import com.example.model.GoalAllocation
import com.example.model.GoalItem
import com.example.model.GoalUsage
import com.example.model.InvestmentAccount
import com.example.model.InvestmentTransaction
import com.example.model.InvestmentTransactionKind
import com.example.model.InvestmentValuation
import com.example.model.TimeFilter
import com.example.model.Transaction
import com.example.model.TransactionNature
import com.example.model.TransactionType
import com.example.model.Wallet
import com.example.model.WalletReconciliationLog
import com.example.model.WalletTransfer
import com.example.model.WalletType
import com.example.model.ZakatConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V6FinanceFeaturesTest {

    @Test
    fun `wallet transfer with separate fee deducts amount plus fee once and excludes transfer principal from cashflow`() {
        val refDay = DateUtils.epochDayForYearMonthDay(2026, 6, 15)
        val wallets = listOf(
            Wallet(
                id = "w_bank",
                name = "Rekening Keluarga",
                walletType = WalletType.FAMILY_ACCOUNT,
                initialBalanceRupiah = 2_000_000L,
                initialBalanceDateEpochDay = refDay - 10L
            ),
            Wallet(
                id = "w_ewallet",
                name = "Dompet Digital",
                walletType = WalletType.DIGITAL_WALLET,
                initialBalanceRupiah = 100_000L,
                initialBalanceDateEpochDay = refDay - 10L
            )
        )

        val feeTx = Transaction(
            id = "tx_fee_1",
            type = TransactionType.EXPENSE,
            amountRupiah = 6_500L,
            categoryId = "cat_transfer_fee",
            accountId = "w_bank",
            dateEpochDay = refDay,
            note = "Biaya admin transfer",
            nature = TransactionNature.STANDARD,
            isWalletAllocated = true,
            linkedTransferId = "trf_1"
        )
        val transfer = WalletTransfer(
            id = "trf_1",
            fromWalletId = "w_bank",
            toWalletId = "w_ewallet",
            amountRupiah = 500_000L,
            dateEpochDay = refDay,
            note = "Isi saldo e-wallet",
            feeRupiah = 6_500L,
            feeTransactionId = feeTx.id
        )

        val balances = FinanceCalculator.calculateWalletBalances(
            wallets = wallets,
            transactions = listOf(feeTx),
            transfers = listOf(transfer),
            categories = SampleFinanceData.defaultCategories,
            referenceDay = refDay
        )

        val bank = balances.first { it.wallet.id == "w_bank" }
        val ewallet = balances.first { it.wallet.id == "w_ewallet" }

        // 2,000,000 - 500,000 transfer - 6,500 fee = 1,493,500 (zero double-subtraction)
        assertEquals(1_493_500L, bank.currentBalanceRupiah)
        assertEquals(6_500L, bank.totalExpenseRupiah)
        assertEquals(500_000L, bank.totalTransferOutRupiah)
        // Destination receives exact 500,000
        assertEquals(600_000L, ewallet.currentBalanceRupiah)

        val summary = FinanceCalculator.calculateDashboardSummary(
            transactions = listOf(feeTx),
            categories = SampleFinanceData.defaultCategories,
            budgets = emptyList(),
            goals = emptyList(),
            filter = TimeFilter.MONTHLY,
            customRange = DateRange(refDay, refDay),
            referenceDay = refDay
        )
        assertEquals(0L, summary.totalIncome)
        assertEquals(6_500L, summary.totalExpense)
    }

    @Test
    fun `receivable disbursement and repayment preserve cashflow without inflating income or expense`() {
        val refDay = DateUtils.epochDayForYearMonthDay(2026, 6, 15)
        val wallets = listOf(
            Wallet(
                id = "w_cash",
                name = "Tunai",
                walletType = WalletType.CASH,
                initialBalanceRupiah = 1_500_000L,
                initialBalanceDateEpochDay = refDay - 5L
            )
        )

        val receivable = DebtItem(
            id = "rec_1",
            kind = DebtKind.RECEABLE,
            partyName = "Pak Budi",
            initialPrincipalRupiah = 500_000L,
            dueDateEpochDay = refDay + 10L,
            scheduleLabel = "Sekali bayar",
            note = "Pinjaman teman",
            sourceWalletId = "w_cash",
            disbursementTransactionId = "tx_disb_1"
        )
        val disbursementTx = Transaction(
            id = "tx_disb_1",
            type = TransactionType.EXPENSE,
            amountRupiah = 500_000L,
            categoryId = "cat_receivable_disbursement",
            accountId = "w_cash",
            dateEpochDay = refDay - 2L,
            note = "Penyaluran piutang",
            nature = TransactionNature.RECEIVABLE_DISBURSEMENT,
            linkedDebtId = "rec_1",
            isWalletAllocated = true
        )
        val principalRepaymentTx = Transaction(
            id = "tx_repay_principal",
            type = TransactionType.INCOME,
            amountRupiah = 300_000L,
            categoryId = "cat_debt_payment",
            accountId = "w_cash",
            dateEpochDay = refDay,
            note = "Pokok cicilan piutang",
            nature = TransactionNature.DEBT_PAYMENT,
            linkedDebtId = "rec_1",
            isWalletAllocated = true
        )
        val interestTx = Transaction(
            id = "tx_repay_interest",
            type = TransactionType.INCOME,
            amountRupiah = 25_000L,
            categoryId = "cat_receivable_interest",
            accountId = "w_cash",
            dateEpochDay = refDay,
            note = "Bagi hasil piutang",
            nature = TransactionNature.RECEIVABLE_INTEREST,
            linkedDebtId = "rec_1",
            isWalletAllocated = true
        )
        val payment = DebtPayment(
            id = "dp_1",
            debtId = "rec_1",
            amountRupiah = 300_000L,
            paidDateEpochDay = refDay,
            note = "Bayar sebagian",
            interestOrFeeRupiah = 25_000L,
            walletId = "w_cash"
        )

        val txs = listOf(disbursementTx, principalRepaymentTx, interestTx)
        val summary = FinanceCalculator.calculateDashboardSummary(
            transactions = txs,
            categories = SampleFinanceData.defaultCategories,
            budgets = emptyList(),
            goals = emptyList(),
            debts = listOf(receivable),
            debtPayments = listOf(payment),
            filter = TimeFilter.MONTHLY,
            customRange = DateRange(refDay - 5L, refDay),
            referenceDay = refDay
        )

        // Principal lending and principal repayment do NOT inflate standard income/expense
        assertEquals(0L, summary.totalIncome)
        assertEquals(0L, summary.totalExpense)
        assertEquals(500_000L, summary.totalReceivableDisbursements)
        assertEquals(25_000L, summary.totalReceivableInterest)
        assertEquals(200_000L, summary.debtSummaries.first().remainingPrincipalRupiah)
        assertEquals(25_000L, summary.debtSummaries.first().totalInterestOrFeePaidRupiah)

        // Wallet balance accurately reflects -500k disbursement +300k principal +25k interest = 1,325,000
        val cash = FinanceCalculator.calculateWalletBalances(
            wallets = wallets,
            transactions = txs,
            transfers = emptyList(),
            categories = SampleFinanceData.defaultCategories,
            referenceDay = refDay
        ).first()
        assertEquals(1_325_000L, cash.currentBalanceRupiah)
    }

    @Test
    fun `goal virtual allocation earmarks balance without moving wallet cash while real transfer moves cash`() {
        val refDay = DateUtils.epochDayForYearMonthDay(2026, 6, 15)
        val wallets = listOf(
            Wallet(
                id = "w_bank",
                name = "Rekening Keluarga",
                walletType = WalletType.FAMILY_ACCOUNT,
                initialBalanceRupiah = 3_000_000L,
                initialBalanceDateEpochDay = refDay - 5L
            ),
            Wallet(
                id = "w_goal_vault",
                name = "Tabungan Tujuan",
                walletType = WalletType.CUSTOM,
                initialBalanceRupiah = 0L,
                initialBalanceDateEpochDay = refDay - 5L
            )
        )
        val goal = GoalItem(
            id = "g_edu",
            title = "Dana Sekolah",
            categoryLabel = "Pendidikan",
            targetRupiah = 2_000_000L,
            targetDateEpochDay = refDay + 60L
        )
        val virtualAlloc = GoalAllocation(
            id = "ga_1",
            goalId = "g_edu",
            walletId = "w_bank",
            amountRupiah = 600_000L,
            dateEpochDay = refDay,
            note = "Disisihkan di rekening"
        )
        val realTransfer = WalletTransfer(
            id = "trf_goal_1",
            fromWalletId = "w_bank",
            toWalletId = "w_goal_vault",
            amountRupiah = 400_000L,
            dateEpochDay = refDay,
            note = "Pindah ke tabungan khusus",
            linkedGoalId = "g_edu"
        )
        val usage = GoalUsage(
            id = "gu_1",
            goalId = "g_edu",
            walletId = "w_goal_vault",
            amountRupiah = 100_000L,
            dateEpochDay = refDay,
            note = "Bayar formulir"
        )

        val walletBalances = FinanceCalculator.calculateWalletBalances(
            wallets = wallets,
            transactions = emptyList(),
            transfers = listOf(realTransfer),
            categories = SampleFinanceData.defaultCategories,
            goalAllocations = listOf(virtualAlloc),
            referenceDay = refDay
        )

        val bank = walletBalances.first { it.wallet.id == "w_bank" }
        val vault = walletBalances.first { it.wallet.id == "w_goal_vault" }

        // Bank ledger balance is 3,000,000 - 400,000 real transfer = 2,600,000 (virtual allocation does NOT reduce ledger balance!)
        assertEquals(2_600_000L, bank.currentBalanceRupiah)
        assertEquals(600_000L, bank.earmarkedForGoalsRupiah)
        assertEquals(2_000_000L, bank.availableUnallocatedBalanceRupiah)
        assertEquals(400_000L, vault.currentBalanceRupiah)

        val goalSummaries = FinanceCalculator.calculateGoalSummaries(
            goals = listOf(goal),
            contributions = emptyList(),
            referenceDay = refDay,
            goalAllocations = listOf(virtualAlloc),
            goalTransfers = listOf(realTransfer),
            goalUsages = listOf(usage),
            wallets = wallets
        )
        val summary = goalSummaries.first()
        assertEquals(600_000L, summary.virtualAllocatedRupiah)
        assertEquals(400_000L, summary.realTransferredRupiah)
        assertEquals(100_000L, summary.spentFromGoalRupiah)
        assertEquals(900_000L, summary.collectedRupiah)
        assertEquals(2, summary.walletBreakdowns.size)
    }

    @Test
    fun `wallet reconciliation calculates discrepancy reminder and opt-in adjustment cleanly`() {
        val refDay = DateUtils.epochDayForYearMonthDay(2026, 6, 20)
        val staleWallet = Wallet(
            id = "w_cash",
            name = "Tunai",
            walletType = WalletType.CASH,
            initialBalanceRupiah = 500_000L,
            initialBalanceDateEpochDay = refDay - 30L,
            lastActualBalanceRupiah = 480_000L,
            lastReconciledEpochDay = refDay - 16L
        )
        val adjustmentTx = Transaction(
            id = "tx_rec_adj",
            type = TransactionType.EXPENSE,
            amountRupiah = 20_000L,
            categoryId = "cat_reconciliation",
            accountId = "w_cash",
            dateEpochDay = refDay,
            note = "Selisih uang kecil belum tercatat",
            nature = TransactionNature.RECONCILIATION_ADJUSTMENT,
            isWalletAllocated = true
        )

        val preAdjustmentItem = FinanceCalculator.calculateWalletBalances(
            wallets = listOf(staleWallet),
            transactions = emptyList(),
            transfers = emptyList(),
            referenceDay = refDay
        ).first()
        assertEquals(-20_000L, preAdjustmentItem.actualBalanceDiscrepancyRupiah)
        assertEquals(16L, preAdjustmentItem.daysSinceLastCheck)
        assertTrue(preAdjustmentItem.needsReconciliationReminder)

        val postAdjustmentItem = FinanceCalculator.calculateWalletBalances(
            wallets = listOf(staleWallet.copy(lastReconciledEpochDay = refDay)),
            transactions = listOf(adjustmentTx),
            transfers = emptyList(),
            referenceDay = refDay
        ).first()
        assertEquals(480_000L, postAdjustmentItem.currentBalanceRupiah)
        assertEquals(0L, postAdjustmentItem.actualBalanceDiscrepancyRupiah)
        assertFalse(postAdjustmentItem.needsReconciliationReminder)
    }

    @Test
    fun `zakat calculator stays disabled or zero until verified and separates estimate earmarked and paid`() {
        val refDay = DateUtils.epochDayForYearMonthDay(2026, 6, 15)
        val salaryTx = Transaction(
            id = "tx_sal_1",
            type = TransactionType.INCOME,
            amountRupiah = 10_000_000L,
            categoryId = "cat_salary",
            accountId = "acc_bank",
            dateEpochDay = refDay,
            note = "Gaji Juni",
            nature = TransactionNature.STANDARD
        )
        val paidZakatTx = Transaction(
            id = "tx_zak_1",
            type = TransactionType.EXPENSE,
            amountRupiah = 100_000L,
            categoryId = "cat_zakat_payment",
            accountId = "acc_bank",
            dateEpochDay = refDay,
            note = "Zakat bulan ini",
            nature = TransactionNature.ZAKAT_PAYMENT
        )
        val txs = listOf(salaryTx, paidZakatTx)

        // Unverified nisab: warning flagged, estimate stays 0
        val unverified = ZakatCalculator.calculate(
            config = ZakatConfig(
                isEnabled = true,
                nisabAnnualRupiah = 85_685_972L,
                nisabReferenceYear = 2026,
                isNisabVerified = false,
                virtualEarmarkedRupiah = 150_000L
            ),
            transactions = txs,
            categories = SampleFinanceData.defaultCategories,
            referenceDay = refDay
        )
        assertFalse(unverified.meetsNisab)
        assertEquals(0L, unverified.estimatedMonthlyZakatRupiah)
        assertTrue(unverified.needsNisabVerificationWarning)
        assertEquals(150_000L, unverified.virtualEarmarkedRupiah)
        assertEquals(100_000L, unverified.actualPaidThisMonthRupiah)

        // Verified current-year nisab: 2.5% of 10,000,000 = 250,000; remaining after 100,000 paid = 150,000
        val verified = ZakatCalculator.calculate(
            config = ZakatConfig(
                isEnabled = true,
                nisabAnnualRupiah = 85_685_972L,
                nisabReferenceYear = 2026,
                isNisabVerified = true,
                virtualEarmarkedRupiah = 150_000L
            ),
            transactions = txs,
            categories = SampleFinanceData.defaultCategories,
            referenceDay = refDay
        )
        assertTrue(verified.meetsNisab)
        assertFalse(verified.needsNisabVerificationWarning)
        assertEquals(250_000L, verified.estimatedMonthlyZakatRupiah)
        assertEquals(3_000_000L, verified.estimatedAnnualZakatRupiah)
        assertEquals(150_000L, verified.remainingEstimatedToPayMonthlyRupiah)
    }

    @Test
    fun `investment deposit changes wallet cash without inflating expense and manual valuation has zero cashflow effect`() {
        val refDay = DateUtils.epochDayForYearMonthDay(2026, 6, 15)
        val wallets = listOf(
            Wallet(
                id = "w_bank",
                name = "Rekening Keluarga",
                walletType = WalletType.FAMILY_ACCOUNT,
                initialBalanceRupiah = 5_000_000L,
                initialBalanceDateEpochDay = refDay - 10L
            )
        )
        val invAcc = InvestmentAccount(
            id = "inv_1",
            name = "Reksa Dana Pasar Uang",
            providerName = "Manajer Investasi",
            instrumentType = "Reksa Dana"
        )
        val deposit = InvestmentTransaction(
            id = "itx_1",
            investmentAccountId = "inv_1",
            walletId = "w_bank",
            kind = InvestmentTransactionKind.DEPOSIT,
            amountRupiah = 1_000_000L,
            feeRupiah = 0L,
            dateEpochDay = refDay - 2L,
            note = "Setoran awal"
        )
        val withdrawal = InvestmentTransaction(
            id = "itx_2",
            investmentAccountId = "inv_1",
            walletId = "w_bank",
            kind = InvestmentTransactionKind.WITHDRAWAL,
            amountRupiah = 250_000L,
            feeRupiah = 0L,
            dateEpochDay = refDay,
            note = "Pencairan sebagian"
        )
        val valuation = InvestmentValuation(
            id = "ival_1",
            investmentAccountId = "inv_1",
            valuationRupiah = 820_000L,
            dateEpochDay = refDay,
            sourceNote = "Nilai manual aplikasi investasi"
        )

        val walletBal = FinanceCalculator.calculateWalletBalances(
            wallets = wallets,
            transactions = emptyList(),
            transfers = emptyList(),
            investmentTransactions = listOf(deposit, withdrawal),
            investmentAccounts = listOf(invAcc),
            referenceDay = refDay
        ).first()
        // 5,000,000 - 1,000,000 + 250,000 = 4,250,000 (manual valuation Rp820k does NOT change wallet balance)
        assertEquals(4_250_000L, walletBal.currentBalanceRupiah)
        assertEquals(0L, walletBal.totalExpenseRupiah)

        val invSummary = FinanceCalculator.calculateInvestmentSummaries(
            accounts = listOf(invAcc),
            transactions = listOf(deposit, withdrawal),
            valuations = listOf(valuation)
        ).first()
        assertEquals(750_000L, invSummary.netPrincipalRupiah)
        assertEquals(820_000L, invSummary.currentValuationRupiah)
        assertEquals(70_000L, invSummary.unrealizedGainLossRupiah)
    }

    @Test
    fun `backup manager v2 preserves all v6 entities and remains backward compatible with schema v1`() {
        val snap = BackupSnapshotData(
            displayName = "Keluarga Harmoni",
            wallets = listOf(
                Wallet(
                    id = "w_1",
                    name = "Kas",
                    walletType = WalletType.CASH,
                    initialBalanceRupiah = 200_000L,
                    initialBalanceDateEpochDay = 20200L,
                    lastActualBalanceRupiah = 210_000L,
                    lastReconciledEpochDay = 20205L
                )
            ),
            walletTransfers = listOf(
                WalletTransfer(
                    id = "t_1",
                    fromWalletId = "w_1",
                    toWalletId = "w_2",
                    amountRupiah = 50_000L,
                    dateEpochDay = 20201L,
                    feeRupiah = 2_500L,
                    linkedGoalId = "g_1"
                )
            ),
            goalAllocations = listOf(
                GoalAllocation(id = "ga_1", goalId = "g_1", walletId = "w_1", amountRupiah = 75_000L, dateEpochDay = 20202L)
            ),
            goalUsages = listOf(
                GoalUsage(id = "gu_1", goalId = "g_1", walletId = "w_1", amountRupiah = 25_000L, dateEpochDay = 20203L)
            ),
            walletReconciliations = listOf(
                WalletReconciliationLog(
                    id = "wr_1",
                    walletId = "w_1",
                    ledgerBalanceRupiah = 200_000L,
                    actualBalanceRupiah = 210_000L,
                    discrepancyRupiah = 10_000L,
                    reason = "Selisih kas",
                    checkedDateEpochDay = 20205L
                )
            ),
            zakatConfig = ZakatConfig(
                isEnabled = true,
                nisabAnnualRupiah = 85_685_972L,
                nisabReferenceYear = 2026,
                isNisabVerified = true,
                virtualEarmarkedRupiah = 100_000L
            ),
            investmentAccounts = listOf(
                InvestmentAccount(id = "ia_1", name = "SBN Ritel", providerName = "Bank", instrumentType = "SBN")
            ),
            investmentTransactions = listOf(
                InvestmentTransaction(
                    id = "it_1",
                    investmentAccountId = "ia_1",
                    walletId = "w_1",
                    kind = InvestmentTransactionKind.DEPOSIT,
                    amountRupiah = 1_000_000L,
                    dateEpochDay = 20204L
                )
            ),
            investmentValuations = listOf(
                InvestmentValuation(id = "iv_1", investmentAccountId = "ia_1", valuationRupiah = 1_020_000L, dateEpochDay = 20205L)
            )
        )

        val v2Json = BackupManager.exportToJson(snap)
        val parsedV2 = BackupManager.parseFromJson(v2Json).getOrThrow()
        assertEquals(2, parsedV2.schemaVersion)
        assertEquals(210_000L, parsedV2.wallets.first().lastActualBalanceRupiah)
        assertEquals(2_500L, parsedV2.walletTransfers.first().feeRupiah)
        assertEquals("g_1", parsedV2.walletTransfers.first().linkedGoalId)
        assertEquals(75_000L, parsedV2.goalAllocations.first().amountRupiah)
        assertEquals(25_000L, parsedV2.goalUsages.first().amountRupiah)
        assertEquals(10_000L, parsedV2.walletReconciliations.first().discrepancyRupiah)
        assertNotNull(parsedV2.zakatConfig)
        assertTrue(parsedV2.zakatConfig!!.isNisabVerified)
        assertEquals(1, parsedV2.investmentAccounts.size)
        assertEquals(1, parsedV2.investmentTransactions.size)
        assertEquals(1, parsedV2.investmentValuations.size)

        // Legacy v1 JSON without v6 keys still parses cleanly
        val legacyV1 = """
            {
              "schemaVersion": 1,
              "profileSettings": { "displayName": "Pengguna Lama", "currencyCode": "IDR" },
              "transactions": [
                {
                  "id": "old_tx",
                  "type": "EXPENSE",
                  "amountRupiah": 50000,
                  "categoryId": "cat_groceries",
                  "accountId": "acc_cash",
                  "dateEpochDay": 20100,
                  "note": "Belanja v1"
                }
              ]
            }
        """.trimIndent()
        val parsedV1 = BackupManager.parseFromJson(legacyV1).getOrThrow()
        assertEquals(1, parsedV1.schemaVersion)
        assertEquals(1, parsedV1.transactions.size)
        assertTrue(parsedV1.goalAllocations.isEmpty())
        assertNull(parsedV1.zakatConfig)
    }
}
