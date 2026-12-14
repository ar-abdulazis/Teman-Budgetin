package com.example.calculation

import com.example.model.Account
import com.example.model.AccountBalanceItem
import com.example.model.BudgetItem
import com.example.model.BudgetSummaryItem
import com.example.model.Category
import com.example.model.CategoryClassification
import com.example.model.CategoryExpenseSlice
import com.example.model.DashboardFilterCriteria
import com.example.model.DashboardSummary
import com.example.model.DateRange
import com.example.model.DebtItem
import com.example.model.DebtKind
import com.example.model.DebtPayment
import com.example.model.DebtSortOrder
import com.example.model.DebtSummaryItem
import com.example.model.EssentialBreakdownSummary
import com.example.model.EssentialFilter
import com.example.model.GoalAllocation
import com.example.model.GoalContribution
import com.example.model.GoalItem
import com.example.model.GoalSummaryItem
import com.example.model.GoalUsage
import com.example.model.GoalWalletBreakdown
import com.example.model.InvestmentAccount
import com.example.model.InvestmentAccountSummary
import com.example.model.InvestmentTransaction
import com.example.model.InvestmentTransactionKind
import com.example.model.InvestmentValuation
import com.example.model.RecurringDueProposal
import com.example.model.ShoppingItem
import com.example.model.TimeFilter
import com.example.model.Transaction
import com.example.model.TransactionNature
import com.example.model.TransactionType
import com.example.model.TrendPoint
import com.example.model.UnallocatedSummary
import com.example.model.Wallet
import com.example.model.WalletBalanceItem
import com.example.model.WalletHistoryEntry
import com.example.model.WalletTransfer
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

    const val UNCATEGORIZED_CATEGORY_FILTER_ID = "uncategorized"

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

    fun isUncategorizedTransaction(
        tx: Transaction,
        categoryMap: Map<String, Category>
    ): Boolean = tx.categoryId.isBlank() ||
        tx.categoryId == UNCATEGORIZED_CATEGORY_FILTER_ID ||
        categoryMap[tx.categoryId] == null

    fun filterTransactionsWithCriteria(
        transactions: List<Transaction>,
        categories: List<Category>,
        criteria: DashboardFilterCriteria,
        referenceDay: Long
    ): List<Transaction> {
        val categoryMap = categories.associateBy { it.id }
        val (start, end) = resolvePeriodBounds(criteria.timeFilter, criteria.customRange, referenceDay)
        val normalizedQuery = criteria.searchQuery.trim().lowercase()
        val walletFilter = criteria.walletId?.takeIf { it.isNotBlank() }

        return transactions
            .filter { tx ->
                if (tx.dateEpochDay !in start..end) return@filter false
                if (walletFilter != null && tx.accountId != walletFilter) return@filter false
                if (criteria.transactionType != null && tx.type != criteria.transactionType) return@filter false

                if (criteria.categoryIds.isNotEmpty()) {
                    val matchesUncategorized = UNCATEGORIZED_CATEGORY_FILTER_ID in criteria.categoryIds &&
                        isUncategorizedTransaction(tx, categoryMap)
                    val matchesCategory = tx.categoryId in criteria.categoryIds
                    if (!matchesCategory && !matchesUncategorized) return@filter false
                }

                when (criteria.essentialFilter) {
                    EssentialFilter.ALL -> Unit
                    EssentialFilter.ESSENTIAL -> {
                        if (tx.type != TransactionType.EXPENSE ||
                            tx.effectiveNature(categoryMap) != TransactionNature.STANDARD ||
                            categoryMap[tx.categoryId]?.classification != CategoryClassification.ESSENTIAL
                        ) return@filter false
                    }
                    EssentialFilter.NON_ESSENTIAL -> {
                        if (tx.type != TransactionType.EXPENSE ||
                            tx.effectiveNature(categoryMap) != TransactionNature.STANDARD ||
                            categoryMap[tx.categoryId]?.classification != CategoryClassification.NON_ESSENTIAL
                        ) return@filter false
                    }
                    EssentialFilter.UNSPECIFIED -> {
                        val cat = categoryMap[tx.categoryId]
                        if (tx.type != TransactionType.EXPENSE ||
                            tx.effectiveNature(categoryMap) != TransactionNature.STANDARD ||
                            (cat != null && cat.classification != CategoryClassification.UNSPECIFIED)
                        ) return@filter false
                    }
                }

                if (normalizedQuery.isNotBlank()) {
                    val catName = categoryMap[tx.categoryId]?.name ?: "Belum dikategorikan"
                    val matchesNote = tx.note.lowercase().contains(normalizedQuery)
                    val matchesCat = catName.lowercase().contains(normalizedQuery)
                    if (!matchesNote && !matchesCat) return@filter false
                }

                true
            }
            .sortedByDescending { it.dateEpochDay }
    }

    fun calculateEssentialBreakdown(
        transactions: List<Transaction>,
        categories: List<Category>
    ): EssentialBreakdownSummary {
        val categoryMap = categories.associateBy { it.id }
        var essentialSum = 0L
        var nonEssentialSum = 0L
        var unspecifiedSum = 0L
        var uncategorizedSum = 0L
        var essentialCount = 0
        var nonEssentialCount = 0
        var unspecifiedCount = 0
        var uncategorizedCount = 0

        transactions.forEach { tx ->
            if (tx.type != TransactionType.EXPENSE ||
                tx.effectiveNature(categoryMap) != TransactionNature.STANDARD
            ) return@forEach

            val cat = categoryMap[tx.categoryId]
            when {
                isUncategorizedTransaction(tx, categoryMap) || cat == null -> {
                    uncategorizedSum += tx.amountRupiah
                    uncategorizedCount++
                }
                cat.classification == CategoryClassification.ESSENTIAL -> {
                    essentialSum += tx.amountRupiah
                    essentialCount++
                }
                cat.classification == CategoryClassification.NON_ESSENTIAL -> {
                    nonEssentialSum += tx.amountRupiah
                    nonEssentialCount++
                }
                else -> {
                    unspecifiedSum += tx.amountRupiah
                    unspecifiedCount++
                }
            }
        }

        return EssentialBreakdownSummary(
            essentialRupiah = essentialSum,
            nonEssentialRupiah = nonEssentialSum,
            unspecifiedCategoryRupiah = unspecifiedSum,
            uncategorizedExpenseRupiah = uncategorizedSum,
            essentialCount = essentialCount,
            nonEssentialCount = nonEssentialCount,
            unspecifiedCategoryCount = unspecifiedCount,
            uncategorizedCount = uncategorizedCount
        )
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
        referenceDay: Long,
        goalAllocations: List<GoalAllocation> = emptyList(),
        goalUsages: List<GoalUsage> = emptyList(),
        transfers: List<WalletTransfer> = emptyList(),
        wallets: List<Wallet> = emptyList(),
        filterCriteria: DashboardFilterCriteria? = null
    ): DashboardSummary {
        val categoryMap = categories.associateBy { it.id }
        val effectiveCriteria = filterCriteria ?: DashboardFilterCriteria(
            timeFilter = filter,
            customRange = customRange
        )
        val filtered = filterTransactionsWithCriteria(
            transactions = transactions,
            categories = categories,
            criteria = effectiveCriteria,
            referenceDay = referenceDay
        )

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
        val totalReceivableDisbursements = filtered
            .filter { it.effectiveNature(categoryMap) == TransactionNature.RECEIVABLE_DISBURSEMENT }
            .sumOf { it.amountRupiah }
        val totalReceivableInterest = filtered
            .filter { it.effectiveNature(categoryMap) == TransactionNature.RECEIVABLE_INTEREST }
            .sumOf { it.amountRupiah }
        val totalZakatPaid = filtered
            .filter { it.effectiveNature(categoryMap) == TransactionNature.ZAKAT_PAYMENT }
            .sumOf { it.amountRupiah }
        val totalReconciliationNet = filtered
            .filter { it.effectiveNature(categoryMap) == TransactionNature.RECONCILIATION_ADJUSTMENT }
            .sumOf { if (it.type == TransactionType.INCOME) it.amountRupiah else -it.amountRupiah }

        val expenseSlices = calculateExpenseSlices(filtered, categories)
        val essentialBreakdown = calculateEssentialBreakdown(filtered, categories)
        val trendPoints = calculateTrendPoints(
            filteredTransactions = filtered,
            filter = effectiveCriteria.timeFilter,
            customRange = effectiveCriteria.customRange,
            referenceDay = referenceDay,
            categories = categories
        )
        val budgetSourceTxs = if (effectiveCriteria.walletId.isNullOrBlank()) {
            transactions
        } else {
            transactions.filter { it.accountId == effectiveCriteria.walletId }
        }
        val filteredBudgets = if (effectiveCriteria.categoryIds.isEmpty()) {
            budgets
        } else {
            budgets.filter { it.categoryId in effectiveCriteria.categoryIds }
        }
        val budgetSummaries = calculateBudgetSummaries(
            allTransactions = budgetSourceTxs,
            categories = categories,
            budgets = filteredBudgets,
            referenceDay = referenceDay
        )
        val goalSummaries = calculateGoalSummaries(
            goals = goals,
            contributions = goalContributions,
            referenceDay = referenceDay,
            goalAllocations = goalAllocations,
            goalTransfers = transfers,
            goalUsages = goalUsages,
            wallets = wallets
        )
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
            periodLabel = formatPeriodLabel(
                effectiveCriteria.timeFilter,
                effectiveCriteria.customRange,
                referenceDay
            ),
            hasAnyDataInPeriod = filtered.isNotEmpty(),
            totalLoanReceipts = totalLoanReceipts,
            totalGoalTransfers = totalGoalTransfers,
            totalDebtPrincipalPaid = totalDebtPrincipalPaid,
            totalReceivableDisbursements = totalReceivableDisbursements,
            totalReceivableInterest = totalReceivableInterest,
            totalZakatPaid = totalZakatPaid,
            totalReconciliationAdjustmentNet = totalReconciliationNet,
            essentialBreakdown = essentialBreakdown,
            activeFilterCount = effectiveCriteria.activeExtraFilterCount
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
                    categoryId = catId.ifBlank { UNCATEGORIZED_CATEGORY_FILTER_ID },
                    categoryName = cat?.name ?: "Belum dikategorikan",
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
            val totalInterestOrFee = debtPayments.sumOf { it.interestOrFeeRupiah }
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
                isOverdue = isOverdue,
                totalInterestOrFeePaidRupiah = totalInterestOrFee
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
        referenceDay: Long,
        goalAllocations: List<GoalAllocation> = emptyList(),
        goalTransfers: List<WalletTransfer> = emptyList(),
        goalUsages: List<GoalUsage> = emptyList(),
        wallets: List<Wallet> = emptyList()
    ): List<GoalSummaryItem> {
        val contribByGoal = contributions.groupBy { it.goalId }
        val allocByGoal = goalAllocations.groupBy { it.goalId }
        val transferByGoal = goalTransfers.filter { !it.linkedGoalId.isNullOrBlank() }.groupBy { it.linkedGoalId!! }
        val usageByGoal = goalUsages.groupBy { it.goalId }
        val walletNameMap = wallets.associate { it.id to it.name }

        return goals.map { goal ->
            val goalContribs = contribByGoal[goal.id] ?: emptyList()
            val goalAllocs = allocByGoal[goal.id] ?: emptyList()
            val linkedTransfers = transferByGoal[goal.id] ?: emptyList()
            val usages = usageByGoal[goal.id] ?: emptyList()

            val virtualAllocated = goalAllocs.sumOf { it.amountRupiah }
            val legacyAndTransferSum = goalContribs.sumOf { it.amountRupiah } + linkedTransfers.sumOf { it.amountRupiah }
            val spentSum = usages.sumOf { it.amountRupiah }
            val netCollected = (virtualAllocated + legacyAndTransferSum - spentSum).coerceAtLeast(0L)

            val remaining = (goal.targetRupiah - netCollected).coerceAtLeast(0L)
            val ratio = if (goal.targetRupiah > 0L) {
                (netCollected.toFloat() / goal.targetRupiah.toFloat()).coerceIn(0f, 1f)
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

            val walletIds = buildSet {
                goalAllocs.forEach { add(it.walletId) }
                linkedTransfers.forEach { add(it.toWalletId) }
                usages.forEach { add(it.walletId) }
            }
            val walletBreakdowns = walletIds.map { wId ->
                GoalWalletBreakdown(
                    walletId = wId,
                    walletName = walletNameMap[wId] ?: "Dompet",
                    virtualAllocatedRupiah = goalAllocs.filter { it.walletId == wId }.sumOf { it.amountRupiah },
                    realTransferredRupiah = linkedTransfers.filter { it.toWalletId == wId }.sumOf { it.amountRupiah },
                    spentRupiah = usages.filter { it.walletId == wId }.sumOf { it.amountRupiah }
                )
            }

            GoalSummaryItem(
                goal = goal,
                collectedRupiah = netCollected,
                remainingRupiah = remaining,
                progressRatio = ratio,
                monthlyEstimateRupiah = monthlyEstimate,
                contributionCount = goalContribs.size + goalAllocs.size + linkedTransfers.size,
                virtualAllocatedRupiah = virtualAllocated,
                realTransferredRupiah = legacyAndTransferSum,
                spentFromGoalRupiah = spentSum,
                walletBreakdowns = walletBreakdowns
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

    fun calculateUnallocatedSummary(transactions: List<Transaction>): UnallocatedSummary {
        val unallocated = transactions.filter {
            !it.isWalletAllocated || it.accountId.isBlank() || it.accountId == "unallocated"
        }
        if (unallocated.isEmpty()) return UnallocatedSummary()
        return UnallocatedSummary(
            count = unallocated.size,
            totalIncomeRupiah = unallocated.filter { it.type == TransactionType.INCOME }.sumOf { it.amountRupiah },
            totalExpenseRupiah = unallocated.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountRupiah }
        )
    }

    fun calculateWalletBalances(
        wallets: List<Wallet>,
        transactions: List<Transaction>,
        transfers: List<WalletTransfer>,
        categories: List<Category> = emptyList(),
        goalAllocations: List<GoalAllocation> = emptyList(),
        investmentTransactions: List<InvestmentTransaction> = emptyList(),
        investmentAccounts: List<InvestmentAccount> = emptyList(),
        referenceDay: Long = DateUtils.todayEpochDay(),
        lockedGoalAllocationIds: Set<String> = emptySet(),
        pendingSyncOutgoingWalletCounts: Map<String, Int> = emptyMap(),
        syncConflictWalletIds: Set<String> = emptySet()
    ): List<WalletBalanceItem> {
        val walletNameMap = wallets.associate { it.id to it.name }
        val allCategories = categories + com.example.data.SampleFinanceData.systemTransferCategories
        val categoryNameMap = allCategories.associate { it.id to it.name }
        val investAccNameMap = investmentAccounts.associate { it.id to it.name }

        return wallets.map { wallet ->
            val allocatedTxs = transactions.filter {
                it.isWalletAllocated && it.accountId == wallet.id
            }
            val walletTransfers = transfers.filter {
                it.fromWalletId == wallet.id || it.toWalletId == wallet.id
            }
            val walletInvestTxs = investmentTransactions.filter {
                it.walletId == wallet.id
            }

            val effectiveTxs = allocatedTxs.filter { it.dateEpochDay >= wallet.initialBalanceDateEpochDay }
            val preInitialTxs = allocatedTxs.filter { it.dateEpochDay < wallet.initialBalanceDateEpochDay }
            val effectiveTransfers = walletTransfers.filter { it.dateEpochDay >= wallet.initialBalanceDateEpochDay }
            val effectiveInvestTxs = walletInvestTxs.filter { it.dateEpochDay >= wallet.initialBalanceDateEpochDay }

            var totalIncome = 0L
            var totalExpense = 0L
            effectiveTxs.forEach { tx ->
                if (tx.type == TransactionType.INCOME) totalIncome += tx.amountRupiah
                else totalExpense += tx.amountRupiah
            }

            var totalTransferIn = 0L
            var totalTransferOut = 0L
            effectiveTransfers.forEach { trf ->
                if (trf.toWalletId == wallet.id) totalTransferIn += trf.amountRupiah
                if (trf.fromWalletId == wallet.id) {
                    totalTransferOut += trf.amountRupiah
                    if (trf.feeTransactionId == null && trf.feeRupiah > 0L) {
                        totalExpense += trf.feeRupiah
                    }
                }
            }

            var totalInvestOut = 0L
            var totalInvestIn = 0L
            effectiveInvestTxs.forEach { itx ->
                when (itx.kind) {
                    InvestmentTransactionKind.DEPOSIT -> {
                        totalInvestOut += itx.amountRupiah
                        if (itx.feeTransactionId == null && itx.feeRupiah > 0L) {
                            totalExpense += itx.feeRupiah
                        }
                    }
                    InvestmentTransactionKind.WITHDRAWAL -> {
                        totalInvestIn += itx.amountRupiah
                    }
                }
            }

            data class RawEntry(
                val id: String,
                val dateEpochDay: Long,
                val sortOrder: Long,
                val title: String,
                val subtitle: String,
                val deltaRupiah: Long,
                val isTransfer: Boolean,
                val isBeforeInitialDate: Boolean,
                val sourceTransactionId: String? = null,
                val sourceTransferId: String? = null,
                val isInvestment: Boolean = false,
                val sourceInvestmentTxId: String? = null
            )

            val rawEntries = mutableListOf<RawEntry>()
            allocatedTxs.forEachIndexed { idx, tx ->
                val isBefore = tx.dateEpochDay < wallet.initialBalanceDateEpochDay
                val delta = if (tx.type == TransactionType.INCOME) tx.amountRupiah else -tx.amountRupiah
                val catName = categoryNameMap[tx.categoryId] ?: "Transaksi"
                rawEntries.add(
                    RawEntry(
                        id = "tx_${tx.id}",
                        dateEpochDay = tx.dateEpochDay,
                        sortOrder = idx.toLong(),
                        title = tx.note.ifBlank { catName },
                        subtitle = if (isBefore) "$catName • Sebelum tgl saldo awal" else catName,
                        deltaRupiah = delta,
                        isTransfer = false,
                        isBeforeInitialDate = isBefore,
                        sourceTransactionId = tx.id
                    )
                )
            }

            walletTransfers.forEach { trf ->
                val isBefore = trf.dateEpochDay < wallet.initialBalanceDateEpochDay
                val isInbound = trf.toWalletId == wallet.id
                val otherName = if (isInbound) {
                    walletNameMap[trf.fromWalletId] ?: "Dompet Lain"
                } else {
                    walletNameMap[trf.toWalletId] ?: "Dompet Lain"
                }
                val delta = if (isInbound) trf.amountRupiah else -trf.amountRupiah
                val feeNote = if (!isInbound && trf.feeRupiah > 0L) {
                    " • Biaya admin ${RupiahFormatter.format(trf.feeRupiah)} (tx terpisah)"
                } else ""
                val goalTag = if (!trf.linkedGoalId.isNullOrBlank()) " • Tujuan dana" else ""
                rawEntries.add(
                    RawEntry(
                        id = "trf_${trf.id}_${if (isInbound) "in" else "out"}",
                        dateEpochDay = trf.dateEpochDay,
                        sortOrder = trf.createdAtMillis,
                        title = if (isInbound) "Transfer masuk dari $otherName" else "Transfer keluar ke $otherName",
                        subtitle = (trf.note.ifBlank { "Transfer antar dompet" }) + goalTag + feeNote,
                        deltaRupiah = delta,
                        isTransfer = true,
                        isBeforeInitialDate = isBefore,
                        sourceTransferId = trf.id
                    )
                )
            }

            walletInvestTxs.forEach { itx ->
                val isBefore = itx.dateEpochDay < wallet.initialBalanceDateEpochDay
                val accName = investAccNameMap[itx.investmentAccountId] ?: "Akun Investasi"
                val isDeposit = itx.kind == InvestmentTransactionKind.DEPOSIT
                val delta = if (isDeposit) -itx.amountRupiah else itx.amountRupiah
                rawEntries.add(
                    RawEntry(
                        id = "inv_${itx.id}",
                        dateEpochDay = itx.dateEpochDay,
                        sortOrder = itx.createdAtMillis,
                        title = if (isDeposit) "Setoran ke $accName" else "Penarikan dari $accName",
                        subtitle = itx.note.ifBlank { "Mutasi investasi (bukan pengeluaran konsumsi)" },
                        deltaRupiah = delta,
                        isTransfer = true,
                        isBeforeInitialDate = isBefore,
                        isInvestment = true,
                        sourceInvestmentTxId = itx.id
                    )
                )
            }

            val chronological = rawEntries.sortedWith(
                compareBy<RawEntry> { it.dateEpochDay }.thenBy { it.isTransfer }.thenBy { it.sortOrder }
            )

            var runningBalance = wallet.initialBalanceRupiah
            val historyChronological = chronological.map { entry ->
                if (!entry.isBeforeInitialDate) {
                    runningBalance += entry.deltaRupiah
                }
                WalletHistoryEntry(
                    id = entry.id,
                    dateEpochDay = entry.dateEpochDay,
                    title = entry.title,
                    subtitle = entry.subtitle,
                    deltaRupiah = entry.deltaRupiah,
                    balanceAfterRupiah = if (entry.isBeforeInitialDate) null else runningBalance,
                    isTransfer = entry.isTransfer,
                    isBeforeInitialDate = entry.isBeforeInitialDate,
                    sourceTransactionId = entry.sourceTransactionId,
                    sourceTransferId = entry.sourceTransferId,
                    isInvestment = entry.isInvestment,
                    sourceInvestmentTxId = entry.sourceInvestmentTxId
                )
            }

            val currentBalance = wallet.initialBalanceRupiah +
                totalIncome -
                totalExpense +
                totalTransferIn -
                totalTransferOut +
                totalInvestIn -
                totalInvestOut

            val earmarkedGoals = goalAllocations
                .filter { it.walletId == wallet.id }
                .sumOf { it.amountRupiah }
                .coerceAtLeast(0L)
            val lockedGoals = goalAllocations
                .filter {
                    it.walletId == wallet.id &&
                        (it.isLockedFromSpending || it.id in lockedGoalAllocationIds)
                }
                .sumOf { it.amountRupiah }
                .coerceAtLeast(0L)
            val freeBalance = currentBalance - earmarkedGoals
            val spendableBalance = currentBalance - lockedGoals
            val discrepancy = wallet.lastActualBalanceRupiah?.let { it - currentBalance }
            val daysSinceCheck = wallet.lastReconciledEpochDay?.let { (referenceDay - it).coerceAtLeast(0L) }
            val needsReminder = !wallet.isArchived && (wallet.lastReconciledEpochDay == null || (daysSinceCheck != null && daysSinceCheck > 14L))

            WalletBalanceItem(
                wallet = wallet,
                currentBalanceRupiah = currentBalance,
                totalIncomeRupiah = totalIncome,
                totalExpenseRupiah = totalExpense,
                totalTransferInRupiah = totalTransferIn,
                totalTransferOutRupiah = totalTransferOut,
                transactionCount = allocatedTxs.size,
                transferCount = walletTransfers.size + walletInvestTxs.size,
                preInitialTransactionCount = preInitialTxs.size,
                historyEntries = historyChronological.asReversed(),
                earmarkedForGoalsRupiah = earmarkedGoals,
                availableUnallocatedBalanceRupiah = freeBalance,
                lockedForGoalsRupiah = lockedGoals,
                spendableBalanceRupiah = spendableBalance,
                needsBalanceReview = currentBalance < 0L,
                pendingSyncOutgoingCount = pendingSyncOutgoingWalletCounts[wallet.id] ?: 0,
                hasBalanceSyncConflict = wallet.id in syncConflictWalletIds,
                actualBalanceDiscrepancyRupiah = discrepancy,
                daysSinceLastCheck = daysSinceCheck,
                needsReconciliationReminder = needsReminder
            )
        }
    }

    fun enrichTrendPointsWithBalance(
        basePoints: List<TrendPoint>,
        allTransactions: List<Transaction>,
        wallets: List<Wallet>,
        transfers: List<WalletTransfer>,
        filter: TimeFilter,
        customRange: DateRange,
        referenceDay: Long,
        investmentTransactions: List<InvestmentTransaction> = emptyList(),
        walletIdFilter: String? = null
    ): List<TrendPoint> {
        if (basePoints.isEmpty()) return basePoints
        val activeWallets = wallets.filter { wallet ->
            !wallet.isArchived && (walletIdFilter.isNullOrBlank() || wallet.id == walletIdFilter)
        }
        val walletMap = activeWallets.associateBy { it.id }

        fun totalBalanceAtDay(targetDay: Long): Long {
            val baseInitial = activeWallets
                .filter { it.initialBalanceDateEpochDay <= targetDay }
                .sumOf { it.initialBalanceRupiah }
                .let { sum ->
                    if (sum == 0L && activeWallets.all { it.initialBalanceDateEpochDay > targetDay }) {
                        activeWallets.sumOf { it.initialBalanceRupiah }
                    } else sum
                }
            val txDelta = allTransactions
                .filter { tx ->
                    val wallet = walletMap[tx.accountId]
                    tx.isWalletAllocated &&
                        wallet != null &&
                        tx.dateEpochDay >= wallet.initialBalanceDateEpochDay &&
                        tx.dateEpochDay <= targetDay
                }
                .sumOf { if (it.type == TransactionType.INCOME) it.amountRupiah else -it.amountRupiah }

            val transferCrossDelta = transfers
                .filter { it.dateEpochDay <= targetDay }
                .sumOf { trf ->
                    val inActive = walletMap[trf.toWalletId]
                    val outActive = walletMap[trf.fromWalletId]
                    var d = 0L
                    if (inActive != null && trf.dateEpochDay >= inActive.initialBalanceDateEpochDay) d += trf.amountRupiah
                    if (outActive != null && trf.dateEpochDay >= outActive.initialBalanceDateEpochDay) d -= trf.amountRupiah
                    d
                }

            val investDelta = investmentTransactions
                .filter { itx ->
                    val wallet = walletMap[itx.walletId]
                    wallet != null &&
                        itx.dateEpochDay >= wallet.initialBalanceDateEpochDay &&
                        itx.dateEpochDay <= targetDay
                }
                .sumOf { itx ->
                    if (itx.kind == InvestmentTransactionKind.WITHDRAWAL) itx.amountRupiah else -itx.amountRupiah
                }

            return baseInitial + txDelta + transferCrossDelta + investDelta
        }

        val (start, end) = resolvePeriodBounds(filter, customRange, referenceDay)
        val spanDays = (end - start + 1L).coerceAtLeast(1L)

        val bucketEndDays: List<Long> = when {
            filter == TimeFilter.WEEKLY || (filter == TimeFilter.CUSTOM && spanDays <= 10L) -> {
                (start..end).toList()
            }
            filter == TimeFilter.MONTHLY || (filter == TimeFilter.CUSTOM && spanDays <= 45L) -> {
                val bucketCount = ((spanDays + 6L) / 7L).toInt().coerceIn(1, 6)
                (0 until bucketCount).map { idx ->
                    val bStart = start + idx * 7L
                    minOf(end, bStart + 6L)
                }
            }
            else -> {
                val yearStart = DateUtils.getYear(start)
                val monthStart = DateUtils.getMonthZeroBased(start)
                val yearEnd = DateUtils.getYear(end)
                val monthEnd = DateUtils.getMonthZeroBased(end)
                val days = mutableListOf<Long>()
                var curYear = yearStart
                var curMonth = monthStart
                while (curYear < yearEnd || (curYear == yearEnd && curMonth <= monthEnd)) {
                    val monthStartDay = DateUtils.epochDayForYearMonthDay(curYear, curMonth, 1)
                    val (_, monthEndDay) = DateUtils.monthBounds(monthStartDay)
                    days.add(minOf(end, monthEndDay))
                    curMonth++
                    if (curMonth > 11) {
                        curMonth = 0
                        curYear++
                    }
                    if (days.size >= basePoints.size) break
                }
                days
            }
        }

        return basePoints.mapIndexed { idx, pt ->
            val endDay = bucketEndDays.getOrElse(idx) { end }
            pt.copy(balanceRupiah = totalBalanceAtDay(endDay))
        }
    }

    fun calculateInvestmentSummaries(
        accounts: List<InvestmentAccount>,
        transactions: List<InvestmentTransaction>,
        valuations: List<InvestmentValuation>
    ): List<InvestmentAccountSummary> {
        val txByAcc = transactions.groupBy { it.investmentAccountId }
        val valByAcc = valuations.groupBy { it.investmentAccountId }

        return accounts.map { acc ->
            val accTxs = (txByAcc[acc.id] ?: emptyList()).sortedByDescending { it.dateEpochDay }
            val accVals = (valByAcc[acc.id] ?: emptyList()).sortedWith(
                compareByDescending<InvestmentValuation> { it.dateEpochDay }.thenByDescending { it.createdAtMillis }
            )
            val deposited = accTxs
                .filter { it.kind == InvestmentTransactionKind.DEPOSIT }
                .sumOf { it.amountRupiah }
            val withdrawn = accTxs
                .filter { it.kind == InvestmentTransactionKind.WITHDRAWAL }
                .sumOf { it.amountRupiah }
            val netPrincipal = (deposited - withdrawn).coerceAtLeast(0L)
            val totalFees = accTxs.sumOf { it.feeRupiah }
            val latestVal = accVals.firstOrNull()
            val unrealized = latestVal?.let { it.valuationRupiah - netPrincipal }

            InvestmentAccountSummary(
                account = acc,
                totalDepositedRupiah = deposited,
                totalWithdrawnRupiah = withdrawn,
                netPrincipalRupiah = netPrincipal,
                totalFeesRupiah = totalFees,
                currentValuationRupiah = latestVal?.valuationRupiah,
                lastValuationDateEpochDay = latestVal?.dateEpochDay,
                lastValuationSourceNote = latestVal?.sourceNote ?: "",
                unrealizedGainLossRupiah = unrealized,
                transactions = accTxs,
                valuations = accVals
            )
        }
    }
}
