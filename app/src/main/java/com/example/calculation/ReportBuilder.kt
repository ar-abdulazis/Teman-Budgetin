package com.example.calculation

import com.example.data.SampleFinanceData
import com.example.model.Account
import com.example.model.BudgetItem
import com.example.model.Category
import com.example.model.CategoryExpenseSlice
import com.example.model.DateRange
import com.example.model.FinancialReport
import com.example.model.ReportTransactionRow
import com.example.model.TimeFilter
import com.example.model.Transaction
import com.example.model.TransactionNature
import com.example.model.TransactionType

object ReportBuilder {

    fun buildReport(
        transactions: List<Transaction>,
        categories: List<Category>,
        accounts: List<Account>,
        budgets: List<BudgetItem>,
        filter: TimeFilter,
        customRange: DateRange,
        referenceDay: Long,
        isDemoMode: Boolean
    ): FinancialReport {
        val (startDay, endDay) = FinanceCalculator.resolvePeriodBounds(filter, customRange, referenceDay)
        val filtered = FinanceCalculator.filterTransactions(transactions, filter, customRange, referenceDay)
        val summary = FinanceCalculator.calculateDashboardSummary(
            transactions = transactions,
            categories = categories,
            budgets = budgets,
            goals = emptyList(),
            filter = filter,
            customRange = customRange,
            referenceDay = referenceDay
        )

        val allCatMap = (categories + SampleFinanceData.systemTransferCategories).associateBy { it.id }
        val accountMap = accounts.associateBy { it.id }
        val incomeBreakdowns = calculateIncomeSlices(filtered, categories)

        val rows = filtered.map { tx ->
            val nature = tx.effectiveNature(allCatMap)
            val typeLabel = when (nature) {
                TransactionNature.STANDARD -> tx.type.label
                TransactionNature.LOAN_RECEIPT -> "Penerimaan Pinjaman"
                TransactionNature.DEBT_PAYMENT -> "Pembayaran Utang/Piutang"
                TransactionNature.RECEIVABLE_DISBURSEMENT -> "Pemberian Piutang"
                TransactionNature.RECEIVABLE_INTEREST -> "Bunga / Biaya Piutang"
                TransactionNature.GOAL_TRANSFER -> "Setoran Transfer Target"
                TransactionNature.GOAL_SPEND -> "Penggunaan Dana Target"
                TransactionNature.ZAKAT_PAYMENT -> "Pembayaran Zakat"
                TransactionNature.INVESTMENT_DEPOSIT -> "Setoran Investasi"
                TransactionNature.RECONCILIATION_ADJUSTMENT -> "Penyesuaian Rekonsiliasi"
            }
            ReportTransactionRow(
                id = tx.id,
                dateEpochDay = tx.dateEpochDay,
                dateLabel = DateUtils.formatShortDate(tx.dateEpochDay),
                type = tx.type,
                typeLabel = typeLabel,
                categoryName = allCatMap[tx.categoryId]?.name ?: "Lainnya",
                accountName = accountMap[tx.accountId]?.name ?: "Akun",
                amountRupiah = tx.amountRupiah,
                note = tx.note
            )
        }

        val sourceLabel = if (isDemoMode) {
            "Data contoh (Mode Demo)"
        } else {
            "Catatan Keuangan Akun (Cloud Firestore)"
        }

        return FinancialReport(
            filter = filter,
            periodLabel = summary.periodLabel,
            startEpochDay = startDay,
            endEpochDay = endDay,
            isDemoData = isDemoMode,
            sourceLabel = sourceLabel,
            generatedDateLabel = DateUtils.formatShortDate(referenceDay),
            totalIncome = summary.totalIncome,
            totalExpense = summary.totalExpense,
            netCashFlow = summary.netCashFlow,
            transactionCount = rows.size,
            expenseBreakdowns = summary.expenseSlices,
            incomeBreakdowns = incomeBreakdowns,
            trendPoints = summary.trendPoints,
            budgetSummaries = summary.budgetSummaries,
            rows = rows
        )
    }

    private fun calculateIncomeSlices(
        transactions: List<Transaction>,
        categories: List<Category>
    ): List<CategoryExpenseSlice> {
        val categoryMap = categories.associateBy { it.id }
        val incomes = transactions.filter {
            it.type == TransactionType.INCOME &&
                it.effectiveNature(categoryMap) == TransactionNature.STANDARD
        }
        val totalIncome = incomes.sumOf { it.amountRupiah }
        if (totalIncome <= 0L) return emptyList()

        return incomes
            .groupBy { it.categoryId }
            .map { (catId, txs) ->
                val amount = txs.sumOf { it.amountRupiah }
                val cat = categoryMap[catId]
                CategoryExpenseSlice(
                    categoryId = catId,
                    categoryName = cat?.name ?: "Lainnya",
                    amountRupiah = amount,
                    percentage = (amount.toFloat() / totalIncome.toFloat()) * 100f,
                    colorHex = cat?.colorHex ?: 0xFF0F766EL
                )
            }
            .sortedByDescending { it.amountRupiah }
    }
}
