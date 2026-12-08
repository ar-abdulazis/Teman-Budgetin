package com.example

import com.example.calculation.DateUtils
import com.example.calculation.DebtRecommendationCalculator
import com.example.calculation.FinanceCalculator
import com.example.calculation.TransactionResetHelper
import com.example.data.SampleFinanceData
import com.example.model.Account
import com.example.model.Category
import com.example.model.CategoryIncomeRole
import com.example.model.DateRange
import com.example.model.DebtItem
import com.example.model.DebtKind
import com.example.model.DebtPayment
import com.example.model.DebtPriority
import com.example.model.DebtSortOrder
import com.example.model.GoalContribution
import com.example.model.GoalItem
import com.example.model.TimeFilter
import com.example.model.Transaction
import com.example.model.TransactionNature
import com.example.model.TransactionResetScope
import com.example.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Tahap1FeatureTest {

    private val testAccounts = listOf(
        Account("acc_bank", "Rekening Bank", "Bank", 2_000_000L)
    )

    @Test
    fun `accounting rules separate goal transfers, debt payments, and loan receipts from standard income and expense`() {
        val today = DateUtils.epochDayForYearMonthDay(2026, 11, 10)
        val categories = SampleFinanceData.defaultCategories + SampleFinanceData.systemTransferCategories

        val transactions = listOf(
            Transaction(
                id = "tx_salary",
                type = TransactionType.INCOME,
                amountRupiah = 6_000_000L,
                categoryId = "cat_salary",
                accountId = "acc_bank",
                dateEpochDay = today,
                note = "Gaji bulanan",
                nature = TransactionNature.STANDARD
            ),
            Transaction(
                id = "tx_loan_receipt",
                type = TransactionType.INCOME,
                amountRupiah = 1_500_000L,
                categoryId = "cat_loan_receipt",
                accountId = "acc_bank",
                dateEpochDay = today,
                note = "Pinjaman teman",
                nature = TransactionNature.LOAN_RECEIPT,
                linkedDebtId = "debt_friend"
            ),
            Transaction(
                id = "tx_groceries",
                type = TransactionType.EXPENSE,
                amountRupiah = 800_000L,
                categoryId = "cat_groceries",
                accountId = "acc_bank",
                dateEpochDay = today,
                note = "Belanja mingguan",
                nature = TransactionNature.STANDARD
            ),
            Transaction(
                id = "tx_debt_pay",
                type = TransactionType.EXPENSE,
                amountRupiah = 500_000L,
                categoryId = "cat_debt_payment",
                accountId = "acc_bank",
                dateEpochDay = today,
                note = "Bayar cicilan",
                nature = TransactionNature.DEBT_PAYMENT,
                linkedDebtId = "debt_friend"
            ),
            Transaction(
                id = "tx_goal_transfer",
                type = TransactionType.EXPENSE,
                amountRupiah = 1_000_000L,
                categoryId = "cat_goal_transfer",
                accountId = "acc_bank",
                dateEpochDay = today,
                note = "Setoran dana darurat",
                nature = TransactionNature.GOAL_TRANSFER,
                linkedGoalId = "goal_emergency"
            )
        )

        val summary = FinanceCalculator.calculateDashboardSummary(
            transactions = transactions,
            categories = categories,
            budgets = emptyList(),
            goals = listOf(GoalItem("goal_emergency", "Dana Darurat", "Keluarga", 5_000_000L, null)),
            goalContributions = listOf(
                GoalContribution("gc_1", "goal_emergency", 1_000_000L, today, "Setoran")
            ),
            debts = listOf(
                DebtItem("debt_friend", DebtKind.DEBT, "Teman", 1_500_000L, today + 30L, "Sekali", "Pinjaman")
            ),
            debtPayments = listOf(
                DebtPayment("dp_1", "debt_friend", 500_000L, today, "Bayar")
            ),
            filter = TimeFilter.MONTHLY,
            customRange = DateRange(today, today),
            referenceDay = today
        )

        // Regular income excludes loan receipt; regular expense excludes debt payment & goal transfer
        assertEquals(6_000_000L, summary.totalIncome)
        assertEquals(800_000L, summary.totalExpense)
        assertEquals(5_200_000L, summary.netCashFlow)

        // Special flows are tracked separately
        assertEquals(1_500_000L, summary.totalLoanReceipts)
        assertEquals(1_000_000L, summary.totalGoalTransfers)
        assertEquals(500_000L, summary.totalDebtPrincipalPaid)

        // Real account balance reflects every cash inflow and outflow:
        // 2.0M + 6.0M + 1.5M - 0.8M - 0.5M - 1.0M = 7.2M
        val bankBalance = FinanceCalculator.calculateAccountBalances(testAccounts, transactions).first().currentBalanceRupiah
        assertEquals(7_200_000L, bankBalance)

        // Debt remaining & goal collected update consistently
        assertEquals(1_000_000L, summary.totalRemainingDebt)
        assertEquals(1_000_000L, summary.goalSummaries.first().collectedRupiah)
    }

    @Test
    fun `archived category still preserves historical transaction totals`() {
        val today = DateUtils.epochDayForYearMonthDay(2026, 11, 10)
        val archivedCategory = Category(
            id = "cat_old_hobby",
            name = "Hobi Lama",
            type = TransactionType.EXPENSE,
            colorHex = 0xFF0F766EL,
            iconKey = "local_cafe",
            isArchived = true,
            isBuiltIn = false,
            incomeRole = CategoryIncomeRole.REGULAR_INCOME
        )
        val categories = SampleFinanceData.defaultCategories + archivedCategory
        val tx = Transaction(
            id = "tx_old",
            type = TransactionType.EXPENSE,
            amountRupiah = 250_000L,
            categoryId = "cat_old_hobby",
            accountId = "acc_bank",
            dateEpochDay = today,
            note = "Kopi lama"
        )

        val summary = FinanceCalculator.calculateDashboardSummary(
            transactions = listOf(tx),
            categories = categories,
            budgets = emptyList(),
            goals = emptyList(),
            filter = TimeFilter.MONTHLY,
            customRange = DateRange(today, today),
            referenceDay = today
        )

        assertEquals(250_000L, summary.totalExpense)
        assertEquals("Hobi Lama", summary.expenseSlices.first().categoryName)
    }

    @Test
    fun `sortDebtSummaries sorts without mutating input list`() {
        val today = DateUtils.epochDayForYearMonthDay(2026, 11, 10)
        val debts = listOf(
            DebtItem("d1", DebtKind.DEBT, "A", 1_000_000L, today + 5, "Bulanan", ""),
            DebtItem("d2", DebtKind.DEBT, "B", 5_000_000L, today + 10, "Bulanan", ""),
            DebtItem("d3", DebtKind.DEBT, "C", 2_500_000L, today + 20, "Bulanan", "")
        )
        val summaries = FinanceCalculator.calculateDebtSummaries(debts, emptyList(), today)
        val originalOrderIds = summaries.map { it.debt.id }

        val desc = FinanceCalculator.sortDebtSummaries(summaries, DebtSortOrder.AMOUNT_DESC)
        val asc = FinanceCalculator.sortDebtSummaries(summaries, DebtSortOrder.AMOUNT_ASC)

        assertEquals(listOf("d2", "d3", "d1"), desc.map { it.debt.id })
        assertEquals(listOf("d1", "d3", "d2"), asc.map { it.debt.id })
        assertEquals(originalOrderIds, summaries.map { it.debt.id })
    }

    @Test
    fun `debt recommendation calculator ranks urgent priority debt above relaxed debt`() {
        val today = DateUtils.epochDayForYearMonthDay(2026, 11, 10)
        val urgentDebt = DebtItem(
            id = "d_urgent",
            kind = DebtKind.DEBT,
            partyName = "Kartu Kredit",
            initialPrincipalRupiah = 3_000_000L,
            dueDateEpochDay = today + 3L,
            scheduleLabel = "Bulanan",
            note = "",
            priority = DebtPriority.HIGH,
            monthlyInterestPercent = 2.5,
            latePenaltyRupiah = 100_000L,
            minimumPaymentRupiah = 500_000L
        )
        val relaxedDebt = DebtItem(
            id = "d_relaxed",
            kind = DebtKind.DEBT,
            partyName = "Saudara",
            initialPrincipalRupiah = 4_000_000L,
            dueDateEpochDay = today + 60L,
            scheduleLabel = "Fleksibel",
            note = "",
            priority = DebtPriority.LOW,
            monthlyInterestPercent = null,
            latePenaltyRupiah = null,
            minimumPaymentRupiah = 300_000L
        )
        val summaries = FinanceCalculator.calculateDebtSummaries(listOf(relaxedDebt, urgentDebt), emptyList(), today)
        val txs = listOf(
            Transaction("t_in", TransactionType.INCOME, 5_000_000L, "cat_salary", "acc_bank", today, "Gaji"),
            Transaction("t_need", TransactionType.EXPENSE, 2_000_000L, "cat_groceries", "acc_bank", today, "Belanja pokok")
        )

        val report = DebtRecommendationCalculator.buildRecommendations(
            debtSummaries = summaries,
            transactions = txs,
            categories = SampleFinanceData.defaultCategories,
            referenceDay = today
        )

        assertEquals(3_000_000L, report.availableCashAfterEssentialsRupiah)
        assertEquals("d_urgent", report.recommendations.first().summary.debt.id)
        assertEquals(1, report.recommendations.first().rank)
        assertEquals(500_000L, report.recommendations.first().suggestedAllocationRupiah)
        assertTrue(report.disclaimer.contains("bukan nasihat keuangan profesional"))
    }

    @Test
    fun `transaction reset helper builds accurate previews and snapshot roundtrip`() {
        val today = DateUtils.epochDayForYearMonthDay(2026, 11, 10)
        val txs = listOf(
            Transaction("tx1", TransactionType.EXPENSE, 50_000L, "cat_groceries", "acc_bank", today, "Hari ini"),
            Transaction("tx2", TransactionType.INCOME, 200_000L, "cat_gift_income", "acc_bank", today - 3L, "3 hari lalu"),
            Transaction("tx3", TransactionType.EXPENSE, 400_000L, "cat_bills", "acc_bank", today - 25L, "Bulan lalu")
        )

        val dayPreview = TransactionResetHelper.buildPreview(txs, TransactionResetScope.DAY, today)
        assertEquals(1, dayPreview.transactionCount)
        assertEquals(50_000L, dayPreview.totalNominalRupiah)

        val weekPreview = TransactionResetHelper.buildPreview(txs, TransactionResetScope.WEEK, today)
        assertEquals(2, weekPreview.transactionCount)
        assertEquals(250_000L, weekPreview.totalNominalRupiah)

        val allPreview = TransactionResetHelper.buildPreview(txs, TransactionResetScope.ALL, today)
        assertEquals(3, allPreview.transactionCount)
        assertEquals(650_000L, allPreview.totalNominalRupiah)

        val json = TransactionResetHelper.encodeTransactionsSnapshot(txs)
        val restored = TransactionResetHelper.decodeTransactionsSnapshot(json)
        assertEquals(txs.size, restored.size)
        assertEquals(txs.map { it.id }, restored.map { it.id })
        assertEquals(txs.map { it.amountRupiah }, restored.map { it.amountRupiah })
    }
}
