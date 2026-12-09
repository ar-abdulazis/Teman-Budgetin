package com.example.model

enum class TransactionType(val label: String) {
    INCOME("Pemasukan"),
    EXPENSE("Pengeluaran")
}

enum class TimeFilter(val label: String) {
    WEEKLY("Mingguan"),
    MONTHLY("Bulanan"),
    YEARLY("Tahunan"),
    CUSTOM("Rentang Khusus")
}

enum class ThemePreference(val label: String) {
    SYSTEM("Ikuti Perangkat"),
    LIGHT("Terang"),
    DARK("Gelap")
}

enum class RecurrenceFrequency(val label: String) {
    WEEKLY("Mingguan"),
    MONTHLY("Bulanan"),
    YEARLY("Tahunan")
}

enum class DebtKind(val label: String) {
    DEBT("Utang"),
    RECEABLE("Piutang")
}

enum class DebtPriority(val label: String, val weight: Int) {
    HIGH("Prioritas", 3),
    MEDIUM("Sedang", 2),
    LOW("Santai", 1)
}

enum class DebtSortOrder(val label: String) {
    DEFAULT("Bawaan (Jatuh Tempo)"),
    AMOUNT_DESC("Terbesar ke Terkecil"),
    AMOUNT_ASC("Terkecil ke Terbesar")
}

enum class CategoryIncomeRole(val label: String) {
    REGULAR_INCOME("Pendapatan Biasa"),
    LOAN_RECEIPT("Penerimaan Pinjaman (Menambah Utang)")
}

enum class TransactionNature(val label: String) {
    STANDARD("Transaksi Biasa"),
    LOAN_RECEIPT("Penerimaan Pinjaman"),
    DEBT_PAYMENT("Pembayaran Utang/Piutang"),
    GOAL_TRANSFER("Setoran Transfer Target")
}

enum class TransactionResetScope(val label: String) {
    DAY("Hari Ini"),
    WEEK("Minggu Ini"),
    MONTH("Bulan Ini"),
    YEAR("Tahun Ini"),
    ALL("Semua Transaksi")
}

enum class ShoppingPeriod(val label: String) {
    DAILY("Harian"),
    WEEKLY("Mingguan"),
    MONTHLY("Bulanan")
}

enum class WalletType(val label: String) {
    CASH("Tunai"),
    FAMILY_ACCOUNT("Rekening Keluarga"),
    DIGITAL_WALLET("Dompet Digital"),
    CUSTOM("Dompet Khusus")
}

enum class TrendChartSeriesMode(val label: String) {
    INCOME("Pemasukan"),
    EXPENSE("Pengeluaran"),
    BALANCE("Saldo")
}

data class Account(
    val id: String,
    val name: String,
    val typeLabel: String,
    val initialBalanceRupiah: Long,
    val isDemoData: Boolean = false
)

data class Wallet(
    val id: String,
    val name: String,
    val walletType: WalletType,
    val initialBalanceRupiah: Long,
    val initialBalanceDateEpochDay: Long,
    val ownerName: String = "",
    val note: String = "",
    val isArchived: Boolean = false,
    val isBuiltIn: Boolean = false,
    val isDemoData: Boolean = false
) {
    fun toAccount(): Account = Account(
        id = id,
        name = name,
        typeLabel = walletType.label,
        initialBalanceRupiah = initialBalanceRupiah,
        isDemoData = isDemoData
    )
}

data class WalletTransfer(
    val id: String,
    val fromWalletId: String,
    val toWalletId: String,
    val amountRupiah: Long,
    val dateEpochDay: Long,
    val note: String = "",
    val isDemoData: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class WalletHistoryEntry(
    val id: String,
    val dateEpochDay: Long,
    val title: String,
    val subtitle: String,
    val deltaRupiah: Long,
    val balanceAfterRupiah: Long?,
    val isTransfer: Boolean,
    val isBeforeInitialDate: Boolean = false,
    val sourceTransactionId: String? = null,
    val sourceTransferId: String? = null
)

data class WalletBalanceItem(
    val wallet: Wallet,
    val currentBalanceRupiah: Long,
    val totalIncomeRupiah: Long,
    val totalExpenseRupiah: Long,
    val totalTransferInRupiah: Long,
    val totalTransferOutRupiah: Long,
    val transactionCount: Int,
    val transferCount: Int,
    val preInitialTransactionCount: Int = 0,
    val historyEntries: List<WalletHistoryEntry> = emptyList()
)

data class UnallocatedSummary(
    val count: Int = 0,
    val totalIncomeRupiah: Long = 0L,
    val totalExpenseRupiah: Long = 0L
) {
    val totalAbsoluteNominalRupiah: Long get() = totalIncomeRupiah + totalExpenseRupiah
    val hasUnallocated: Boolean get() = count > 0
}

data class Category(
    val id: String,
    val name: String,
    val type: TransactionType,
    val colorHex: Long,
    val iconKey: String,
    val isArchived: Boolean = false,
    val isBuiltIn: Boolean = true,
    val incomeRole: CategoryIncomeRole = CategoryIncomeRole.REGULAR_INCOME
)

data class Transaction(
    val id: String,
    val type: TransactionType,
    val amountRupiah: Long,
    val categoryId: String,
    val accountId: String,
    val dateEpochDay: Long,
    val note: String,
    val isRecurring: Boolean = false,
    val recurrenceFrequency: RecurrenceFrequency? = null,
    val nextDueEpochDay: Long? = null,
    val isDemoData: Boolean = false,
    val nature: TransactionNature = TransactionNature.STANDARD,
    val linkedDebtId: String? = null,
    val linkedGoalId: String? = null,
    val isWalletAllocated: Boolean = true
) {
    fun effectiveNature(categoryMap: Map<String, Category> = emptyMap()): TransactionNature {
        if (nature != TransactionNature.STANDARD) return nature
        val cat = categoryMap[categoryId]
        return when {
            categoryId == "cat_loan_receipt" || cat?.incomeRole == CategoryIncomeRole.LOAN_RECEIPT ->
                TransactionNature.LOAN_RECEIPT
            categoryId == "cat_debt_payment" -> TransactionNature.DEBT_PAYMENT
            categoryId == "cat_goal_transfer" -> TransactionNature.GOAL_TRANSFER
            else -> TransactionNature.STANDARD
        }
    }
}

data class BudgetItem(
    val id: String,
    val categoryId: String,
    val limitRupiah: Long,
    val isDemoData: Boolean = false
)

data class DebtItem(
    val id: String,
    val kind: DebtKind,
    val partyName: String,
    val initialPrincipalRupiah: Long,
    val dueDateEpochDay: Long?,
    val scheduleLabel: String,
    val note: String,
    val isDemoData: Boolean = false,
    val priority: DebtPriority = DebtPriority.MEDIUM,
    val monthlyInterestPercent: Double? = null,
    val latePenaltyRupiah: Long? = null,
    val minimumPaymentRupiah: Long? = null
)

data class DebtPayment(
    val id: String,
    val debtId: String,
    val amountRupiah: Long,
    val paidDateEpochDay: Long,
    val note: String,
    val isDemoData: Boolean = false
)

data class DebtSummaryItem(
    val debt: DebtItem,
    val paidRupiah: Long,
    val remainingPrincipalRupiah: Long,
    val paymentCount: Int,
    val payments: List<DebtPayment>,
    val isPaidOff: Boolean,
    val isOverdue: Boolean
)

data class GoalItem(
    val id: String,
    val title: String,
    val categoryLabel: String,
    val targetRupiah: Long,
    val targetDateEpochDay: Long?,
    val isDemoData: Boolean = false
)

data class GoalContribution(
    val id: String,
    val goalId: String,
    val amountRupiah: Long,
    val dateEpochDay: Long,
    val note: String,
    val isDemoData: Boolean = false
)

data class GoalSummaryItem(
    val goal: GoalItem,
    val collectedRupiah: Long,
    val remainingRupiah: Long,
    val progressRatio: Float,
    val monthlyEstimateRupiah: Long?,
    val contributionCount: Int
)

data class ShoppingItem(
    val id: String,
    val name: String,
    val quantityLabel: String,
    val estimatedPriceRupiah: Long,
    val categoryId: String,
    val period: ShoppingPeriod,
    val isPurchased: Boolean,
    val convertedTransactionId: String? = null,
    val isDemoData: Boolean = false,
    val createdAtEpochDay: Long = 0L
)

data class AssetItem(
    val id: String,
    val name: String,
    val categoryLabel: String,
    val ownerName: String,
    val purchaseDateEpochDay: Long?,
    val purchasePriceRupiah: Long,
    val currentEstimatedValueRupiah: Long,
    val note: String,
    val isDemoData: Boolean = false
)

data class ResetTransactionPreview(
    val scope: TransactionResetScope,
    val periodLabel: String,
    val transactionCount: Int,
    val totalNominalRupiah: Long,
    val matchingTransactions: List<Transaction>
)

data class ResetLogItem(
    val id: String,
    val scope: TransactionResetScope,
    val periodLabel: String,
    val deletedCount: Int,
    val totalAmountRupiah: Long,
    val snapshotJson: String,
    val wasUndone: Boolean,
    val isDemoLog: Boolean,
    val createdAtMillis: Long
)

data class DebtPaymentRecommendationItem(
    val summary: DebtSummaryItem,
    val rank: Int,
    val score: Double,
    val suggestedAllocationRupiah: Long,
    val reasons: List<String>
)

data class DebtRecommendationReport(
    val availableCashAfterEssentialsRupiah: Long,
    val monthlyIncomeReferenceRupiah: Long,
    val monthlyEssentialExpenseRupiah: Long,
    val recommendations: List<DebtPaymentRecommendationItem>,
    val disclaimer: String
)

data class DateRange(
    val startEpochDay: Long,
    val endEpochDay: Long
)

data class CategoryExpenseSlice(
    val categoryId: String,
    val categoryName: String,
    val amountRupiah: Long,
    val percentage: Float,
    val colorHex: Long
)

data class TrendPoint(
    val label: String,
    val incomeRupiah: Long,
    val expenseRupiah: Long,
    val balanceRupiah: Long = 0L
) {
    val cashFlowRupiah: Long get() = incomeRupiah - expenseRupiah
}

data class BudgetSummaryItem(
    val budget: BudgetItem,
    val categoryName: String,
    val spentRupiah: Long,
    val remainingRupiah: Long,
    val usageRatio: Float,
    val colorHex: Long
)

data class AccountBalanceItem(
    val account: Account,
    val currentBalanceRupiah: Long
)

data class RecurringDueProposal(
    val templateTransaction: Transaction,
    val dueEpochDay: Long,
    val categoryName: String,
    val accountName: String
)

data class DashboardSummary(
    val totalIncome: Long,
    val totalExpense: Long,
    val netCashFlow: Long,
    val expenseSlices: List<CategoryExpenseSlice>,
    val trendPoints: List<TrendPoint>,
    val budgetSummaries: List<BudgetSummaryItem>,
    val totalBudgetLimit: Long,
    val totalBudgetSpent: Long,
    val goalSummaries: List<GoalSummaryItem>,
    val debtSummaries: List<DebtSummaryItem>,
    val totalRemainingDebt: Long,
    val totalShoppingEstimated: Long,
    val pendingConvertShoppingCount: Int,
    val filteredTransactions: List<Transaction>,
    val periodLabel: String,
    val hasAnyDataInPeriod: Boolean,
    val totalLoanReceipts: Long = 0L,
    val totalGoalTransfers: Long = 0L,
    val totalDebtPrincipalPaid: Long = 0L
)

enum class AnalysisLabel(val label: String) {
    RECORDED("Tercatat"),
    ESTIMATE("Estimasi"),
    SUGGESTION("Saran")
}

data class AnalysisMetricItem(
    val label: String,
    val value: String,
    val badge: AnalysisLabel
)

data class RuleAnalysisInsight(
    val id: String,
    val title: String,
    val badge: AnalysisLabel,
    val periodLabel: String,
    val metrics: List<AnalysisMetricItem>,
    val calculationMethod: String,
    val reason: String,
    val limitationNote: String?,
    val sourceTransactionIds: List<String>,
    val isInsufficientData: Boolean = false
)

data class RuleAnalysisReport(
    val periodLabel: String,
    val comparisonPeriodLabel: String,
    val isPeriodComparable: Boolean,
    val periodLimitationSummary: String?,
    val insights: List<RuleAnalysisInsight>
)

enum class FamilyInvitationStatus(val label: String) {
    PENDING("Menunggu Persetujuan"),
    ACCEPTED("Diterima"),
    DECLINED("Ditolak"),
    REVOKED("Dicabut")
}

data class FamilyMemberSummary(
    val uid: String,
    val displayName: String
)

data class FamilyGroup(
    val id: String,
    val ownerId: String,
    val name: String,
    val memberUids: List<String>,
    val members: List<FamilyMemberSummary>
)

data class FamilyInvitation(
    val id: String,
    val familyId: String,
    val familyName: String,
    val inviterUid: String,
    val inviterName: String,
    val inviteeEmail: String,
    val inviteeUid: String?,
    val status: FamilyInvitationStatus
)

data class SharedFamilyRecord(
    val id: String,
    val familyId: String,
    val ownerId: String,
    val ownerName: String,
    val sourceTransactionId: String?,
    val type: TransactionType,
    val amountRupiah: Long,
    val categoryName: String,
    val dateEpochDay: Long,
    val note: String,
    val memberUids: List<String>
)

data class ReportTransactionRow(
    val id: String,
    val dateEpochDay: Long,
    val dateLabel: String,
    val type: TransactionType,
    val typeLabel: String,
    val categoryName: String,
    val accountName: String,
    val amountRupiah: Long,
    val note: String
)

data class FinancialReport(
    val filter: TimeFilter,
    val periodLabel: String,
    val startEpochDay: Long,
    val endEpochDay: Long,
    val isDemoData: Boolean,
    val sourceLabel: String,
    val generatedDateLabel: String,
    val totalIncome: Long,
    val totalExpense: Long,
    val netCashFlow: Long,
    val transactionCount: Int,
    val expenseBreakdowns: List<CategoryExpenseSlice>,
    val incomeBreakdowns: List<CategoryExpenseSlice>,
    val trendPoints: List<TrendPoint>,
    val budgetSummaries: List<BudgetSummaryItem>,
    val rows: List<ReportTransactionRow>
)

