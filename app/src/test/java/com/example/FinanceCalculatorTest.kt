package com.example

import com.example.calculation.DateUtils
import com.example.calculation.FinanceCalculator
import com.example.calculation.RupiahFormatter
import com.example.calculation.TransactionValidator
import com.example.data.SampleFinanceData
import com.example.model.BudgetItem
import com.example.model.DateRange
import com.example.model.DebtItem
import com.example.model.DebtKind
import com.example.model.DebtPayment
import com.example.model.GoalContribution
import com.example.model.GoalItem
import com.example.model.RecurrenceFrequency
import com.example.model.TimeFilter
import com.example.model.Transaction
import com.example.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceCalculatorTest {

    @Test
    fun `rupiah formatter formats standard and compact amounts in Indonesian format`() {
        assertEquals("Rp 1.500.000", RupiahFormatter.format(1_500_000L))
        assertEquals("+Rp 250.000", RupiahFormatter.format(250_000L, includeSign = true))
        assertEquals("-Rp 75.000", RupiahFormatter.format(-75_000L))
        assertEquals("Rp 1,5 jt", RupiahFormatter.formatCompact(1_500_000L))
        assertEquals("Rp 500 rb", RupiahFormatter.formatCompact(500_000L))
    }

    @Test
    fun `transaction validator rejects invalid amounts and future dates`() {
        val today = DateUtils.epochDayForYearMonthDay(2026, 11, 7)

        val emptyAmt = TransactionValidator.validate("", today, today)
        assertFalse(emptyAmt.isValid)
        assertTrue(emptyAmt.amountError != null)

        val zeroAmt = TransactionValidator.validate("0", today, today)
        assertFalse(zeroAmt.isValid)

        val futureDate = TransactionValidator.validate("100000", today + 1L, today)
        assertFalse(futureDate.isValid)
        assertTrue(futureDate.dateError != null)

        val tooOldDate = TransactionValidator.validate(
            "100000",
            DateUtils.epochDayForYearMonthDay(1999, 11, 31),
            today
        )
        assertFalse(tooOldDate.isValid)

        val valid = TransactionValidator.validate("150000", today, today)
        assertTrue(valid.isValid)
        assertNull(valid.amountError)
        assertNull(valid.dateError)
    }

    @Test
    fun `calculateDashboardSummary computes income, expense, cash flow, and donut percentages`() {
        val refDay = DateUtils.epochDayForYearMonthDay(2026, 11, 7)
        val transactions = listOf(
            Transaction("1", TransactionType.INCOME, 5_000_000L, "cat_salary", "acc_bank", refDay, "Gaji"),
            Transaction("2", TransactionType.EXPENSE, 1_500_000L, "cat_groceries", "acc_cash", refDay, "Belanja"),
            Transaction("3", TransactionType.EXPENSE, 500_000L, "cat_transport", "acc_ewallet", refDay - 1L, "Transport")
        )

        val summary = FinanceCalculator.calculateDashboardSummary(
            transactions = transactions,
            categories = SampleFinanceData.defaultCategories,
            budgets = SampleFinanceData.demoBudgets,
            goals = SampleFinanceData.createDemoGoals(refDay),
            goalContributions = SampleFinanceData.createDemoGoalContributions(refDay),
            filter = TimeFilter.WEEKLY,
            customRange = DateRange(refDay - 6L, refDay),
            referenceDay = refDay
        )

        assertEquals(5_000_000L, summary.totalIncome)
        assertEquals(2_000_000L, summary.totalExpense)
        assertEquals(3_000_000L, summary.netCashFlow)
        assertEquals(2, summary.expenseSlices.size)
        assertEquals(75f, summary.expenseSlices[0].percentage, 0.01f)
        assertEquals(25f, summary.expenseSlices[1].percentage, 0.01f)
        assertEquals(7, summary.trendPoints.size)
    }

    @Test
    fun `custom range filter excludes transactions outside boundaries`() {
        val start = DateUtils.epochDayForYearMonthDay(2026, 11, 1)
        val end = DateUtils.epochDayForYearMonthDay(2026, 11, 5)
        val outside = DateUtils.epochDayForYearMonthDay(2026, 11, 10)

        val transactions = listOf(
            Transaction("1", TransactionType.EXPENSE, 100_000L, "cat_groceries", "acc_cash", start, "Masuk rentang"),
            Transaction("2", TransactionType.EXPENSE, 200_000L, "cat_groceries", "acc_cash", outside, "Luar rentang")
        )

        val summary = FinanceCalculator.calculateDashboardSummary(
            transactions = transactions,
            categories = SampleFinanceData.defaultCategories,
            budgets = emptyList(),
            goals = emptyList(),
            filter = TimeFilter.CUSTOM,
            customRange = DateRange(start, end),
            referenceDay = end
        )

        assertEquals(100_000L, summary.totalExpense)
        assertEquals(1, summary.filteredTransactions.size)
        assertTrue(summary.hasAnyDataInPeriod)
    }

    @Test
    fun `calculateBudgetSummaries compares plan vs actual spending for current month`() {
        val refDay = DateUtils.epochDayForYearMonthDay(2026, 11, 15)
        val prevMonthDay = DateUtils.epochDayForYearMonthDay(2026, 10, 15)
        val transactions = listOf(
            Transaction("t1", TransactionType.EXPENSE, 1_200_000L, "cat_groceries", "acc_cash", refDay, "Belanja"),
            Transaction("t2", TransactionType.EXPENSE, 650_000L, "cat_transport", "acc_ewallet", refDay, "Transport"),
            Transaction("t_prev", TransactionType.EXPENSE, 900_000L, "cat_groceries", "acc_cash", prevMonthDay, "Bulan lalu")
        )
        val budgets = listOf(
            BudgetItem("b1", "cat_groceries", 1_500_000L),
            BudgetItem("b2", "cat_transport", 500_000L)
        )

        val summaries = FinanceCalculator.calculateBudgetSummaries(
            allTransactions = transactions,
            categories = SampleFinanceData.defaultCategories,
            budgets = budgets,
            referenceDay = refDay
        )

        val transport = summaries.first { it.budget.categoryId == "cat_transport" }
        assertEquals(650_000L, transport.spentRupiah)
        assertEquals(-150_000L, transport.remainingRupiah)
        assertEquals(1.3f, transport.usageRatio, 0.01f)

        val groceries = summaries.first { it.budget.categoryId == "cat_groceries" }
        assertEquals(1_200_000L, groceries.spentRupiah)
        assertEquals(300_000L, groceries.remainingRupiah)
        assertEquals(0.8f, groceries.usageRatio, 0.01f)
    }

    @Test
    fun `calculateDebtSummaries derives remaining principal, paid off, and overdue flags`() {
        val refDay = DateUtils.epochDayForYearMonthDay(2026, 11, 15)
        val debts = listOf(
            DebtItem("d_active", DebtKind.DEBT, "Koperasi", 3_000_000L, refDay - 2L, "Bulanan", ""),
            DebtItem("d_paid", DebtKind.RECEABLE, "Budi", 1_000_000L, refDay - 5L, "Sekali bayar", "")
        )
        val payments = listOf(
            DebtPayment("p1", "d_active", 1_200_000L, refDay - 10L, "Cicilan 1"),
            DebtPayment("p2", "d_active", 500_000L, refDay - 1L, "Cicilan 2"),
            DebtPayment("p3", "d_paid", 1_000_000L, refDay - 3L, "Lunas")
        )

        val summaries = FinanceCalculator.calculateDebtSummaries(debts, payments, refDay)
        val active = summaries.first { it.debt.id == "d_active" }
        val paid = summaries.first { it.debt.id == "d_paid" }

        assertEquals(1_700_000L, active.paidRupiah)
        assertEquals(1_300_000L, active.remainingPrincipalRupiah)
        assertFalse(active.isPaidOff)
        assertTrue(active.isOverdue)
        assertEquals(2, active.paymentCount)

        assertEquals(1_000_000L, paid.paidRupiah)
        assertEquals(0L, paid.remainingPrincipalRupiah)
        assertTrue(paid.isPaidOff)
        assertFalse(paid.isOverdue)
    }

    @Test
    fun `calculateGoalSummaries sums contributions and handles optional target date`() {
        val refDay = DateUtils.epochDayForYearMonthDay(2026, 11, 15)
        val goals = listOf(
            GoalItem("g_dated", "Dana Pendidikan", "Pendidikan", 6_000_000L, refDay + 60L),
            GoalItem("g_open", "Dana Cadangan", "Tabungan", 5_000_000L, null)
        )
        val contribs = listOf(
            GoalContribution("c1", "g_dated", 1_500_000L, refDay - 5L, "Setoran 1"),
            GoalContribution("c2", "g_dated", 1_500_000L, refDay, "Setoran 2"),
            GoalContribution("c3", "g_open", 1_000_000L, refDay, "Saldo awal")
        )

        val summaries = FinanceCalculator.calculateGoalSummaries(goals, contribs, refDay)
        val dated = summaries.first { it.goal.id == "g_dated" }
        val open = summaries.first { it.goal.id == "g_open" }

        assertEquals(3_000_000L, dated.collectedRupiah)
        assertEquals(3_000_000L, dated.remainingRupiah)
        assertEquals(0.5f, dated.progressRatio, 0.01f)
        assertNotNull(dated.monthlyEstimateRupiah)
        assertEquals(1_500_000L, dated.monthlyEstimateRupiah)

        assertEquals(1_000_000L, open.collectedRupiah)
        assertEquals(4_000_000L, open.remainingRupiah)
        assertNull(open.monthlyEstimateRupiah)
    }

    @Test
    fun `recurring transactions surface due proposals without auto creating records`() {
        val today = DateUtils.epochDayForYearMonthDay(2026, 11, 7)
        val txList = listOf(
            Transaction(
                id = "rec_due",
                type = TransactionType.EXPENSE,
                amountRupiah = 250_000L,
                categoryId = "cat_bills",
                accountId = "acc_bank",
                dateEpochDay = today - 7L,
                note = "Internet",
                isRecurring = true,
                recurrenceFrequency = RecurrenceFrequency.WEEKLY,
                nextDueEpochDay = today
            ),
            Transaction(
                id = "rec_future",
                type = TransactionType.EXPENSE,
                amountRupiah = 500_000L,
                categoryId = "cat_bills",
                accountId = "acc_bank",
                dateEpochDay = today,
                note = "Listrik",
                isRecurring = true,
                recurrenceFrequency = RecurrenceFrequency.MONTHLY,
                nextDueEpochDay = today + 30L
            )
        )

        val proposals = FinanceCalculator.findDueRecurringProposals(
            transactions = txList,
            categories = SampleFinanceData.defaultCategories,
            accounts = SampleFinanceData.localAccounts,
            todayEpochDay = today
        )

        assertEquals(1, proposals.size)
        assertEquals("rec_due", proposals.first().templateTransaction.id)
        // Original transaction list remains untouched
        assertEquals(2, txList.size)
    }

    @Test
    fun `demo data is isolated from local manual accounts`() {
        assertTrue(SampleFinanceData.localAccounts.all { !it.isDemoData && it.initialBalanceRupiah == 0L })
        assertTrue(SampleFinanceData.demoAccounts.all { it.isDemoData })
        assertTrue(SampleFinanceData.createDemoTransactions().all { it.isDemoData })
        assertTrue(SampleFinanceData.createDemoDebts().all { it.isDemoData })
        assertTrue(SampleFinanceData.createDemoGoals().all { it.isDemoData })
        assertTrue(SampleFinanceData.demoShoppingItems.all { it.isDemoData })
    }
}
