package com.example.calculation

import com.example.model.Account
import com.example.model.AccountBalanceItem
import com.example.model.BudgetItem
import com.example.model.BudgetSummaryItem
import com.example.model.Category
import com.example.model.CategoryExpenseSlice
import com.example.model.DashboardSummary
import com.example.model.DateRange
import com.example.model.DebtItem
import com.example.model.DebtKind
import com.example.model.DebtPayment
import com.example.model.DebtSortOrder
import com.example.model.DebtSummaryItem
import com.example.model.GoalContribution
import com.example.model.GoalItem
import com.example.model.GoalSummaryItem
import com.example.model.RecurringDueProposal
import com.example.model.ShoppingItem
import com.example.model.TimeFilter
import com.example.model.Transaction
import com.example.model.TransactionNature
import com.example.model.TransactionType
import com.example.model.TrendPoint
import kotlin.math.ceil

object FinanceCalculator {

    fun resolvePeriodBounds(
        filter: TimeFilter,
        customRange: DateRange,
        referenceDay: Long
    ): Pair<Long, Long> {
        return when (filter) {
            TimeFilter.WEEKLY -> DateUtils.weekBounds(referenceDay)
            TimeFilter.MONTHLY -> DateUtils.monthBounds(referenceDay)
            TimeFilter.YEARLY -> DateUtils.yearBounds(referenceDay)
            TimeFilter.CUSTOM -> {
                val start = minOf(customRange.startEpochDay, customRange.endEpochDay)
                val end = maxOf(customRange.startEpochDay, customRange.endEpochDay)
                start to end
            }
        }
    }

    fun formatPeriodLabel(
        filter: TimeFilter,
        customRange: DateRange,
        referenceDay: Long
    ): String {
        val (start, end) = resolvePeriodBounds(filter, customRange, referenceDay)
        return when (filter) {
            TimeFilter.WEEKLY -> "7 Hari Terakhir (${DateUtils.formatDayMonth(start)} - ${DateUtils.formatDayMonth(end)})"
            TimeFilter.MONTHLY -> DateUtils.formatMonthYear(referenceDay)
            TimeFilter.YEARLY -> "Tahun ${DateUtils.getYear(referenceDay)}"
            TimeFilter.CUSTOM -> "${DateUtils.formatShortDate(start)} - ${DateUtils.formatShortDate(end)}"
        }
    }

    fun filterTransactions(
        transactions: List<Transaction>,
        filter: TimeFilter,
        customRange: DateRange,
        referenceDay: Long
    ): List<Transaction> {
        val (start, end) = resolvePeriodBounds(filter, customRange, referenceDay)
        return transactions
            .filter { it.dateEpochDay in start..end }
            .sortedByDescending { it.dateEpochDay }
    }

    fun calculateDashboardSummary(
        transactions: List<Transaction>,
        categories: List<Category>,
        budgets: List<BudgetItem>,
        goals: List<GoalItem>,
        goalContributions: List<GoalContribution> = emptyList(),
        debts: List<DebtItem> = emptyList(),
        debtPayments: List<DebtPayment> = emptyList(),
        shoppingItems: List<ShoppingItem> = emptyList(),
        filter: TimeFilter,
        customRange: DateRange,
        referenceDay: Long
    ): DashboardSummary {
        val categoryMap = categories.associateBy { it.id }
        val filtered = filterTransactions(transactions, filter, customRange, referenceDay)

        val totalIncome = filtered
            .filter {
                it.type == TransactionType.INCOME &&
                    it.effectiveNature(categoryMap) == TransactionNature.STANDARD
            }
            .sumOf { it.amountRupiah }
        val totalExpense = filtered
            .filter {
                it.type == TransactionType.EXPENSE &&
                    it.effectiveNature(categoryMap) == TransactionNature.STANDARD
            }
            .sumOf { it.amountRupiah }
        val netCashFlow = totalIncome - totalExpense

        val totalLoanReceipts = filtered
            .filter { it.effectiveNature(categoryMap) == TransactionNature.LOAN_RECEIPT }
            .sumOf { it.amountRupiah }
        val totalGoalTransfers = filtered
            .filter { it.effectiveNature(categoryMap) == TransactionNature.GOAL_TRANSFER }
            .sumOf { it.amountRupiah }
        val totalDebtPrincipalPaid = filtered
            .filter {
                it.effectiveNature(categoryMap) == TransactionNature.DEBT_PAYMENT &&
                    it.type == TransactionType.EXPENSE
            }
            .sumOf { it.amountRupiah }

        val expenseSlices = calculateExpenseSlices(filtered, categories)
        val trendPoints = calculateTrendPoints(filtered, filter, customRange, referenceDay, categories)
        val budgetSummaries = calculateBudgetSummaries(transactions, categories, budgets, referenceDay)
        val goalSummaries = calculateGoalSummaries(goals, goalContributions, referenceDay)
        val debtSummaries = calculateDebtSummaries(debts, debtPayments, referenceDay)

        val totalBudgetLimit = budgetSummaries.sumOf { it.budget.limitRupiah }
        val totalBudgetSpent = budgetSummaries.sumOf { it.spentRupiah }
        val totalRemainingDebt = debtSummaries
            .filter { it.debt.kind == DebtKind.DEBT }
            .sumOf { it.remainingPrincipalRupiah }
        val totalShoppingEstimated = shoppingItems.sumOf { it.estimatedPriceRupiah }
        val pendingConvertCount = shoppingItems.count { it.isPurchased && it.convertedTransactionId == null }

        return DashboardSummary(
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            netCashFlow = netCashFlow,
            expenseSlices = expenseSlices,
            trendPoints = trendPoints,
            budgetSummaries = budgetSummaries,
            totalBudgetLimit = totalBudgetLimit,
            totalBudgetSpent = totalBudgetSpent,
            goalSummaries = goalSummaries,
            debtSummaries = debtSummaries,
            totalRemainingDebt = totalRemainingDebt,
            totalShoppingEstimated = totalShoppingEstimated,
            pendingConvertShoppingCount = pendingConvertCount,
            filteredTransactions = filtered,
            periodLabel = formatPeriodLabel(filter, customRange, referenceDay),
            hasAnyDataInPeriod = filtered.isNotEmpty(),
            totalLoanReceipts = totalLoanReceipts,
            totalGoalTransfers = totalGoalTransfers,
            totalDebtPrincipalPaid = totalDebtPrincipalPaid
        )
    }

    fun calculateExpenseSlices(
        transactions: List<Transaction>,
        categories: List<Category>
    ): List<CategoryExpenseSlice> {
        val categoryMap = categories.associateBy { it.id }
        val expenses = transactions.filter {
            it.type == TransactionType.EXPENSE &&
                it.effectiveNature(categoryMap) == TransactionNature.STANDARD
        }
        val totalExpense = expenses.sumOf { it.amountRupiah }
        if (totalExpense <= 0L) return emptyList()

        return expenses
            .groupBy { it.categoryId }
            .map { (catId, txs) ->
                val amount = txs.sumOf { it.amountRupiah }
                val cat = categoryMap[catId]
                CategoryExpenseSlice(
                    categoryId = catId,
                    categoryName = cat?.name ?: "Lainnya",
                    amountRupiah = amount,
                    percentage = (amount.toFloat() / totalExpense.toFloat()) * 100f,
                    colorHex = cat?.colorHex ?: 0xFF64748BL
                )
            }
            .sortedByDescending { it.amountRupiah }
    }

    fun calculateTrendPoints(
        filteredTransactions: List<Transaction>,
        filter: TimeFilter,
        customRange: DateRange,
        referenceDay: Long,
        categories: List<Category> = emptyList()
    ): List<TrendPoint> {
        val categoryMap = categories.associateBy { it.id }
        val (start, end) = resolvePeriodBounds(filter, customRange, referenceDay)
        val spanDays = (end - start + 1L).coerceAtLeast(1L)

        fun sumStandardIncome(txs: List<Transaction>): Long = txs
            .filter {
                it.type == TransactionType.INCOME &&
                    it.effectiveNature(categoryMap) == TransactionNature.STANDARD
            }
            .sumOf { it.amountRupiah }

        fun sumStandardExpense(txs: List<Transaction>): Long = txs
            .filter {
                it.type == TransactionType.EXPENSE &&
                    it.effectiveNature(categoryMap) == TransactionNature.STANDARD
            }
            .sumOf { it.amountRupiah }

        return when {
            filter == TimeFilter.WEEKLY || (filter == TimeFilter.CUSTOM && spanDays <= 10L) -> {
                (start..end).map { day ->
                    val dayTxs = filteredTransactions.filter { it.dateEpochDay == day }
                    val label = if (filter == TimeFilter.WEEKLY) {
                        DateUtils.formatDayOfWeekShort(day)
                    } else {
                        DateUtils.formatDayMonth(day)
                    }
                    TrendPoint(
                        label = label,
                        incomeRupiah = sumStandardIncome(dayTxs),
                        expenseRupiah = sumStandardExpense(dayTxs)
                    )
                }
            }

            filter == TimeFilter.MONTHLY || (filter == TimeFilter.CUSTOM && spanDays <= 45L) -> {
                val bucketCount = ((spanDays + 6L) / 7L).toInt().coerceIn(1, 6)
                (0 until bucketCount).map { idx ->
                    val bStart = start + idx * 7L
                    val bEnd = minOf(end, bStart + 6L)
                    val bucketTxs = filteredTransactions.filter { it.dateEpochDay in bStart..bEnd }
                    val label = "Mg ${idx + 1}"
                    TrendPoint(
                        label = label,
                        incomeRupiah = sumStandardIncome(bucketTxs),
                        expenseRupiah = sumStandardExpense(bucketTxs)
                    )
                }
            }

            else -> {
                val yearStart = DateUtils.getYear(start)
                val monthStart = DateUtils.getMonthZeroBased(start)
                val yearEnd = DateUtils.getYear(end)
                val monthEnd = DateUtils.getMonthZeroBased(end)

                val points = mutableListOf<TrendPoint>()
                var curYear = yearStart
                var curMonth = monthStart
                while (curYear < yearEnd || (curYear == yearEnd && curMonth <= monthEnd)) {
                    val monthTxs = filteredTransactions.filter {
                        DateUtils.getYear(it.dateEpochDay) == curYear &&
                            DateUtils.getMonthZeroBased(it.dateEpochDay) == curMonth
                    }
                    val label = if (yearStart != yearEnd) {
                        "${DateUtils.formatMonthShort(curMonth)} '${(curYear % 100)}"
                    } else {
                        DateUtils.formatMonthShort(curMonth)
                    }
                    points.add(
                        TrendPoint(
                            label = label,
                            incomeRupiah = sumStandardIncome(monthTxs),
                            expenseRupiah = sumStandardExpense(monthTxs)
                        )
                    )
                    curMonth++
                    if (curMonth > 11) {
                        curMonth = 0
                        curYear++
                    }
                    if (points.size >= 12) break
                }
                points
            }
        }
    }

    fun calculateBudgetSummaries(
        allTransactions: List<Transaction>,
        categories: List<Category>,
        budgets: List<BudgetItem>,
        referenceDay: Long
    ): List<BudgetSummaryItem> {
        val categoryMap = categories.associateBy { it.id }
        val (monthStart, monthEnd) = DateUtils.monthBounds(referenceDay)
        val monthExpenses = allTransactions.filter {
            it.type == TransactionType.EXPENSE &&
                it.effectiveNature(categoryMap) == TransactionNature.STANDARD &&
                it.dateEpochDay in monthStart..monthEnd
        }

        return budgets.map { budget ->
            val cat = categoryMap[budget.categoryId]
            val spent = monthExpenses
                .filter { it.categoryId == budget.categoryId }
                .sumOf { it.amountRupiah }
            val remaining = budget.limitRupiah - spent
            val ratio = if (budget.limitRupiah > 0L) {
                spent.toFloat() / budget.limitRupiah.toFloat()
            } else {
                0f
            }
            BudgetSummaryItem(
                budget = budget,
                categoryName = cat?.name ?: "Kategori",
                spentRupiah = spent,
                remainingRupiah = remaining,
                usageRatio = ratio,
                colorHex = cat?.colorHex ?: 0xFF0F766EL
            )
        }.sortedByDescending { it.usageRatio }
    }

    fun calculateDebtSummaries(
        debts: List<DebtItem>,
        payments: List<DebtPayment>,
        referenceDay: Long
    ): List<DebtSummaryItem> {
        val paymentsByDebt = payments.groupBy { it.debtId }
        return debts.map { debt ->
            val debtPayments = (paymentsByDebt[debt.id] ?: emptyList())
                .sortedByDescending { it.paidDateEpochDay }
            val paid = debtPayments.sumOf { it.amountRupiah }
            val remaining = (debt.initialPrincipalRupiah - paid).coerceAtLeast(0L)
            val isPaidOff = remaining == 0L
            val isOverdue = !isPaidOff && debt.dueDateEpochDay != null && debt.dueDateEpochDay < referenceDay
            DebtSummaryItem(
                debt = debt,
                paidRupiah = paid,
                remainingPrincipalRupiah = remaining,
                paymentCount = debtPayments.size,
                payments = debtPayments,
                isPaidOff = isPaidOff,
                isOverdue = isOverdue
            )
        }.sortedWith(compareBy<DebtSummaryItem> { it.isPaidOff }.thenBy { it.debt.dueDateEpochDay ?: Long.MAX_VALUE })
    }

    fun sortDebtSummaries(
        items: List<DebtSummaryItem>,
        sortOrder: DebtSortOrder
    ): List<DebtSummaryItem> {
        return when (sortOrder) {
            DebtSortOrder.DEFAULT -> items
            DebtSortOrder.AMOUNT_DESC -> items.sortedWith(
                compareByDescending<DebtSummaryItem> { it.remainingPrincipalRupiah }
                    .thenByDescending { it.debt.initialPrincipalRupiah }
            )
            DebtSortOrder.AMOUNT_ASC -> items.sortedWith(
                compareBy<DebtSummaryItem> { it.remainingPrincipalRupiah }
                    .thenBy { it.debt.initialPrincipalRupiah }
            )
        }
    }

    fun calculateGoalSummaries(
        goals: List<GoalItem>,
        contributions: List<GoalContribution>,
        referenceDay: Long
    ): List<GoalSummaryItem> {
        val contribByGoal = contributions.groupBy { it.goalId }
        return goals.map { goal ->
            val goalContribs = contribByGoal[goal.id] ?: emptyList()
            val collected = goalContribs.sumOf { it.amountRupiah }
            val remaining = (goal.targetRupiah - collected).coerceAtLeast(0L)
            val ratio = if (goal.targetRupiah > 0L) {
                (collected.toFloat() / goal.targetRupiah.toFloat()).coerceIn(0f, 1f)
            } else 0f

            val monthlyEstimate = if (goal.targetDateEpochDay != null && remaining > 0L) {
                val daysRemaining = (goal.targetDateEpochDay - referenceDay).coerceAtLeast(1L)
                val monthsRemaining = ceil(daysRemaining.toDouble() / 30.0).toLong().coerceAtLeast(1L)
                ceil(remaining.toDouble() / monthsRemaining.toDouble()).toLong()
            } else if (goal.targetDateEpochDay != null && remaining == 0L) {
                0L
            } else {
                null
            }

            GoalSummaryItem(
                goal = goal,
                collectedRupiah = collected,
                remainingRupiah = remaining,
                progressRatio = ratio,
                monthlyEstimateRupiah = monthlyEstimate,
                contributionCount = goalContribs.size
            )
        }
    }

    fun calculateAccountBalances(
        accounts: List<Account>,
        transactions: List<Transaction>
    ): List<AccountBalanceItem> {
        return accounts.map { account ->
            val accountTxs = transactions.filter { it.accountId == account.id }
            val delta = accountTxs.sumOf { tx ->
                if (tx.type == TransactionType.INCOME) tx.amountRupiah else -tx.amountRupiah
            }
            AccountBalanceItem(
                account = account,
                currentBalanceRupiah = account.initialBalanceRupiah + delta
            )
        }
    }

    fun findDueRecurringProposals(
        transactions: List<Transaction>,
        categories: List<Category>,
        accounts: List<Account>,
        todayEpochDay: Long
    ): List<RecurringDueProposal> {
        val categoryMap = categories.associateBy { it.id }
        val accountMap = accounts.associateBy { it.id }
        return transactions
            .filter { tx ->
                tx.isRecurring &&
                    tx.recurrenceFrequency != null &&
                    tx.nextDueEpochDay != null &&
                    tx.nextDueEpochDay <= todayEpochDay
            }
            .sortedBy { it.nextDueEpochDay }
            .map { tx ->
                RecurringDueProposal(
                    templateTransaction = tx,
                    dueEpochDay = tx.nextDueEpochDay!!,
                    categoryName = categoryMap[tx.categoryId]?.name ?: "Kategori",
                    accountName = accountMap[tx.accountId]?.name ?: "Akun"
                )
            }
    }
}
