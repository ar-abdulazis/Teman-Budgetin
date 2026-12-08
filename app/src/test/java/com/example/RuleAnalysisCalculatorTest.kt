package com.example

import com.example.calculation.DateUtils
import com.example.calculation.RuleAnalysisCalculator
import com.example.data.SampleFinanceData
import com.example.model.AnalysisLabel
import com.example.model.BudgetItem
import com.example.model.DateRange
import com.example.model.TimeFilter
import com.example.model.Transaction
import com.example.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleAnalysisCalculatorTest {

    @Test
    fun `detects category increase with period, recorded numbers, reason, and source transaction ids`() {
        val refDay = DateUtils.epochDayForYearMonthDay(2026, 11, 14) // Dec 14
        val transactions = listOf(
            // Current 7 days: Dec 8..14 -> groceries = 900.000
            Transaction("cur_1", TransactionType.EXPENSE, 500_000L, "cat_groceries", "acc_cash", refDay, "Belanja 1"),
            Transaction("cur_2", TransactionType.EXPENSE, 400_000L, "cat_groceries", "acc_cash", refDay - 2L, "Belanja 2"),
            // Previous 7 days: Dec 1..7 -> groceries = 400.000
            Transaction("prev_1", TransactionType.EXPENSE, 400_000L, "cat_groceries", "acc_cash", refDay - 8L, "Belanja lalu")
        )

        val report = RuleAnalysisCalculator.analyze(
            transactions = transactions,
            categories = SampleFinanceData.defaultCategories,
            budgets = emptyList(),
            debts = emptyList(),
            debtPayments = emptyList(),
            filter = TimeFilter.WEEKLY,
            customRange = DateRange(refDay - 6L, refDay),
            referenceDay = refDay
        )

        assertTrue(report.isPeriodComparable)
        val catInsight = report.insights.first { it.id == "rule_cat_increase_cat_groceries" }
        assertEquals(AnalysisLabel.SUGGESTION, catInsight.badge)
        assertTrue(catInsight.periodLabel.contains("vs"))
        assertTrue(catInsight.metrics.any { it.badge == AnalysisLabel.RECORDED && it.value.contains("900.000") })
        assertTrue(catInsight.metrics.any { it.badge == AnalysisLabel.RECORDED && it.value.contains("400.000") })
        assertEquals(setOf("cur_1", "cur_2", "prev_1"), catInsight.sourceTransactionIds.toSet())
    }

    @Test
    fun `computes cash flow estimate for ongoing month with Estimasi label and limitation`() {
        val refDay = DateUtils.epochDayForYearMonthDay(2026, 11, 10) // Dec 10 (10 days elapsed of 31)
        val transactions = listOf(
            Transaction("inc_1", TransactionType.INCOME, 8_000_000L, "cat_salary", "acc_bank", refDay - 9L, "Gaji"),
            Transaction("exp_1", TransactionType.EXPENSE, 1_000_000L, "cat_groceries", "acc_cash", refDay - 5L, "Belanja"),
            Transaction("exp_2", TransactionType.EXPENSE, 1_000_000L, "cat_bills", "acc_bank", refDay - 2L, "Listrik"),
            Transaction("prev_m", TransactionType.EXPENSE, 1_500_000L, "cat_groceries", "acc_cash", DateUtils.epochDayForYearMonthDay(2026, 10, 5), "Bulan lalu")
        )

        val report = RuleAnalysisCalculator.analyze(
            transactions = transactions,
            categories = SampleFinanceData.defaultCategories,
            budgets = listOf(BudgetItem("b1", "cat_groceries", 1_100_000L)),
            debts = emptyList(),
            debtPayments = emptyList(),
            filter = TimeFilter.MONTHLY,
            customRange = DateRange(refDay - 6L, refDay),
            referenceDay = refDay
        )

        val estimateInsight = report.insights.firstOrNull { it.id == "rule_cashflow_projection" }
        assertNotNull(estimateInsight)
        assertEquals(AnalysisLabel.ESTIMATE, estimateInsight!!.badge)
        assertTrue(estimateInsight.metrics.any { it.badge == AnalysisLabel.ESTIMATE })
        assertTrue(estimateInsight.metrics.any { it.badge == AnalysisLabel.RECORDED })
        assertNotNull(estimateInsight.limitationNote)
        assertTrue(estimateInsight.sourceTransactionIds.containsAll(listOf("inc_1", "exp_1", "exp_2")))

        val budgetInsight = report.insights.firstOrNull { it.id == "rule_budget_cat_groceries" }
        assertNotNull(budgetInsight)
        assertEquals(AnalysisLabel.SUGGESTION, budgetInsight!!.badge)
        assertEquals(listOf("exp_1"), budgetInsight.sourceTransactionIds)
    }

    @Test
    fun `explains limitations when data is empty or period is too short`() {
        val refDay = DateUtils.epochDayForYearMonthDay(2026, 11, 2) // Dec 2 (< 7 days)
        val reportEmpty = RuleAnalysisCalculator.analyze(
            transactions = emptyList(),
            categories = SampleFinanceData.defaultCategories,
            budgets = emptyList(),
            debts = emptyList(),
            debtPayments = emptyList(),
            filter = TimeFilter.MONTHLY,
            customRange = DateRange(refDay, refDay),
            referenceDay = refDay
        )

        assertFalse(reportEmpty.isPeriodComparable)
        assertNotNull(reportEmpty.periodLimitationSummary)
        val fallback = reportEmpty.insights.first()
        assertTrue(fallback.isInsufficientData)
        assertEquals(AnalysisLabel.RECORDED, fallback.badge)
        assertNotNull(fallback.limitationNote)
        assertTrue(fallback.sourceTransactionIds.isEmpty())
    }

    @Test
    fun `insights never make financial guarantees or investment recommendations`() {
        val refDay = DateUtils.epochDayForYearMonthDay(2026, 11, 15)
        val report = RuleAnalysisCalculator.analyze(
            transactions = SampleFinanceData.createDemoTransactions(refDay),
            categories = SampleFinanceData.defaultCategories,
            budgets = SampleFinanceData.demoBudgets,
            debts = SampleFinanceData.createDemoDebts(refDay),
            debtPayments = SampleFinanceData.createDemoDebtPayments(refDay),
            filter = TimeFilter.MONTHLY,
            customRange = DateRange(refDay - 6L, refDay),
            referenceDay = refDay
        )

        val forbidden = listOf("pasti stabil", "pasti naik", "akan meningkat", "dijamin hemat", "investasi", "beli saham", "reksa dana")
        report.insights.forEach { insight ->
            val combinedText = "${insight.title} ${insight.reason} ${insight.calculationMethod} ${insight.limitationNote.orEmpty()}".lowercase()
            forbidden.forEach { phrase ->
                assertFalse("Forbidden phrase '$phrase' found in ${insight.id}", combinedText.contains(phrase))
            }
        }
    }
}
