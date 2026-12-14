package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.calculation.DateUtils
import com.example.calculation.RuleAnalysisCalculator
import com.example.calculation.RupiahFormatter
import com.example.data.local.AppPreferences
import com.example.model.Category
import com.example.model.DashboardSummary
import com.example.model.DateRange
import com.example.model.DebtKind
import com.example.model.DebtSummaryItem
import com.example.model.NotificationDigestFrequency
import com.example.model.RecurringDueProposal
import com.example.model.RuleAnalysisReport
import com.example.model.SpendingAlertSeverity
import com.example.model.SpendingNotificationAlert
import com.example.model.TimeFilter
import com.example.model.Transaction
import com.example.model.TransactionNature
import com.example.model.TransactionType
import com.example.model.UserProfileState
import java.util.Locale
import kotlin.math.roundToInt

object SpendingNotificationManager {

    const val CHANNEL_ID = "teman_budgetin_alerts"
    const val DIGEST_NOTIFICATION_ID = 7101
    const val EXTRA_TARGET_ROUTE = "target_route"
    private val indoLocale = Locale("in", "ID")

    fun hasNotificationPermission(context: Context): Boolean {
        val managerEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!managerEnabled) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isAndroid13OrAbove(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun buildNotificationSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Ringkasan Anggaran & Pengingat",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Ringkasan batas anggaran, perubahan pola nonpokok, dan jatuh tempo catatan keuangan."
        }
        manager.createNotificationChannel(channel)
    }

    fun evaluateSpendingAlerts(
        summary: DashboardSummary,
        allTransactions: List<Transaction>,
        categories: List<Category>,
        debts: List<DebtSummaryItem>,
        dueRecurring: List<RecurringDueProposal>,
        profile: UserProfileState,
        filter: TimeFilter,
        customRange: DateRange,
        referenceDay: Long,
        ruleReport: RuleAnalysisReport? = null
    ): List<SpendingNotificationAlert> {
        val categoryMap = categories.associateBy { it.id }
        val alerts = mutableListOf<SpendingNotificationAlert>()

        // 1. Peringatan Anggaran >= 80% / >= 100%
        if (profile.budgetAlertEnabled) {
            val (monthStart, monthEnd) = DateUtils.monthBounds(referenceDay)
            val monthLabel = DateUtils.formatMonthYear(referenceDay)
            summary.budgetSummaries
                .filter { it.usageRatio >= 0.80f }
                .forEach { b ->
                    val pct = (b.usageRatio * 100f).roundToInt()
                    val catTxIds = allTransactions
                        .filter { tx ->
                            tx.type == TransactionType.EXPENSE &&
                                tx.effectiveNature(categoryMap) == TransactionNature.STANDARD &&
                                tx.categoryId == b.budget.categoryId &&
                                tx.dateEpochDay in monthStart..monthEnd
                        }
                        .sortedByDescending { it.dateEpochDay }
                        .map { it.id }

                    val isExceeded = b.usageRatio >= 1.0f
                    alerts.add(
                        SpendingNotificationAlert(
                            id = "alert_budget_${b.budget.categoryId}",
                            title = if (isExceeded) {
                                "Anggaran ${b.categoryName} Melebihi Batas"
                            } else {
                                "Anggaran ${b.categoryName} Mencapai $pct%"
                            },
                            message = if (isExceeded) {
                                "Tercatat ${RupiahFormatter.format(b.spentRupiah)} dari batas ${RupiahFormatter.format(b.budget.limitRupiah)} (selisih ${RupiahFormatter.format(-b.remainingRupiah)})."
                            } else {
                                "Terpakai ${RupiahFormatter.format(b.spentRupiah)} dari ${RupiahFormatter.format(b.budget.limitRupiah)}, tersisa ${RupiahFormatter.format(b.remainingRupiah)}."
                            },
                            topicLabel = "Anggaran",
                            periodLabel = monthLabel,
                            amountOrDeltaLabel = "$pct% (${RupiahFormatter.format(b.spentRupiah)})",
                            severity = if (isExceeded) SpendingAlertSeverity.HIGH else SpendingAlertSeverity.WARNING,
                            sourceTransactionIds = catTxIds,
                            targetCategoryId = b.budget.categoryId
                        )
                    )
                }
        }

        // 2. Batas nominal total pengeluaran opsional pengguna
        if (profile.spendingAlertThresholdRupiah > 0L &&
            summary.totalExpense > profile.spendingAlertThresholdRupiah
        ) {
            val diff = summary.totalExpense - profile.spendingAlertThresholdRupiah
            val sourceIds = summary.filteredTransactions
                .filter {
                    it.type == TransactionType.EXPENSE &&
                        it.effectiveNature(categoryMap) == TransactionNature.STANDARD
                }
                .map { it.id }
            alerts.add(
                SpendingNotificationAlert(
                    id = "alert_spending_threshold",
                    title = "Total Pengeluaran Melewati Batas Pengingat",
                    message = "Pengeluaran tercatat ${RupiahFormatter.format(summary.totalExpense)} melewati batas yang Anda tentukan (${RupiahFormatter.format(profile.spendingAlertThresholdRupiah)}, +${RupiahFormatter.format(diff)}).",
                    topicLabel = "Batas Pengeluaran",
                    periodLabel = summary.periodLabel,
                    amountOrDeltaLabel = "+${RupiahFormatter.format(diff)}",
                    severity = SpendingAlertSeverity.HIGH,
                    sourceTransactionIds = sourceIds
                )
            )
        }

        // 3. Pola Pengeluaran Nonpokok (Netral, berbasis data)
        if (profile.nonEssentialSurgeAlertEnabled) {
            val report = ruleReport ?: RuleAnalysisCalculator.analyze(
                transactions = allTransactions,
                categories = categories,
                budgets = emptyList(),
                debts = emptyList(),
                debtPayments = emptyList(),
                filter = filter,
                customRange = customRange,
                referenceDay = referenceDay
            )
            report.insights
                .firstOrNull { it.id == "rule_non_essential_increase" && !it.isInsufficientData }
                ?.let { insight ->
                    val diffText = insight.metrics.getOrNull(2)?.value ?: insight.metrics.firstOrNull()?.value.orEmpty()
                    alerts.add(
                        SpendingNotificationAlert(
                            id = "alert_non_essential_increase",
                            title = insight.title,
                            message = insight.reason,
                            topicLabel = "Pola Nonpokok",
                            periodLabel = insight.periodLabel,
                            amountOrDeltaLabel = diffText,
                            severity = SpendingAlertSeverity.WARNING,
                            sourceTransactionIds = insight.sourceTransactionIds
                        )
                    )
                }

            report.insights
                .firstOrNull { it.id == "rule_non_essential_frequency" && !it.isInsufficientData }
                ?.let { insight ->
                    val freqText = insight.metrics.getOrNull(1)?.value ?: insight.metrics.firstOrNull()?.value.orEmpty()
                    alerts.add(
                        SpendingNotificationAlert(
                            id = "alert_non_essential_frequency",
                            title = insight.title,
                            message = insight.reason,
                            topicLabel = "Frekuensi Nonpokok",
                            periodLabel = insight.periodLabel,
                            amountOrDeltaLabel = freqText,
                            severity = SpendingAlertSeverity.INFO,
                            sourceTransactionIds = insight.sourceTransactionIds
                        )
                    )
                }
        }

        // 4. Utang jatuh tempo terdekat / terlewat
        if (profile.dueDebtReminderEnabled) {
            val dueDebts = debts.filter { item ->
                !item.isPaidOff &&
                    item.debt.kind == DebtKind.DEBT &&
                    item.debt.dueDateEpochDay != null &&
                    item.debt.dueDateEpochDay <= referenceDay + 3L
            }
            if (dueDebts.isNotEmpty()) {
                val overdueCount = dueDebts.count { it.isOverdue }
                val totalRemaining = dueDebts.sumOf { it.remainingPrincipalRupiah }
                alerts.add(
                    SpendingNotificationAlert(
                        id = "alert_due_debts",
                        title = if (overdueCount > 0) {
                            "$overdueCount Cicilan Utang Terlewat Jatuh Tempo"
                        } else {
                            "${dueDebts.size} Cicilan Utang Mendekati Jatuh Tempo"
                        },
                        message = "Terdapat ${dueDebts.size} pos utang dengan sisa pokok ${RupiahFormatter.format(totalRemaining)} yang jatuh tempo dalam 3 hari atau sudah lewat.",
                        topicLabel = "Utang & Cicilan",
                        periodLabel = DateUtils.formatShortDate(referenceDay),
                        amountOrDeltaLabel = RupiahFormatter.format(totalRemaining),
                        severity = if (overdueCount > 0) SpendingAlertSeverity.HIGH else SpendingAlertSeverity.WARNING
                    )
                )
            }
        }

        // 5. Transaksi berulang jatuh tempo
        if (profile.recurringReminderEnabled && dueRecurring.isNotEmpty()) {
            val recurringTotal = dueRecurring.sumOf { it.templateTransaction.amountRupiah }
            alerts.add(
                SpendingNotificationAlert(
                    id = "alert_due_recurring",
                    title = "${dueRecurring.size} Jadwal Transaksi Berulang Siap Ditinjau",
                    message = "Ada ${dueRecurring.size} transaksi rutin (estimasi ${RupiahFormatter.format(recurringTotal)}) yang jatuh tempo. Catatan hanya disimpan bila Anda menyetujuinya.",
                    topicLabel = "Jadwal Berulang",
                    periodLabel = DateUtils.formatShortDate(referenceDay),
                    amountOrDeltaLabel = String.format(indoLocale, "%d jadwal", dueRecurring.size),
                    severity = SpendingAlertSeverity.INFO,
                    sourceTransactionIds = dueRecurring.map { it.templateTransaction.id }
                )
            )
        }

        return alerts.sortedByDescending { it.severity.ordinal }
    }

    fun shouldSendDigestNow(
        profile: UserProfileState,
        alerts: List<SpendingNotificationAlert>,
        lastSentEpochDay: Long,
        todayEpochDay: Long,
        hasOsPermission: Boolean
    ): Boolean {
        if (!profile.notificationsEnabled || !hasOsPermission) return false
        if (profile.notificationDigestFrequency == NotificationDigestFrequency.OFF) return false
        if (alerts.isEmpty()) return false
        if (lastSentEpochDay < 0L) return true
        val elapsedDays = todayEpochDay - lastSentEpochDay
        return elapsedDays >= profile.notificationDigestFrequency.minDaysBetweenDigests
    }

    fun maybeDispatchSpendingDigest(
        context: Context,
        alerts: List<SpendingNotificationAlert>,
        profile: UserProfileState,
        appPreferences: AppPreferences,
        referenceDay: Long = DateUtils.todayEpochDay()
    ): Boolean {
        val hasOsPermission = hasNotificationPermission(context)
        val lastSent = appPreferences.getLastDigestNotifiedEpochDay()
        if (!shouldSendDigestNow(profile, alerts, lastSent, referenceDay, hasOsPermission)) {
            return false
        }

        ensureNotificationChannel(context)
        val topAlert = alerts.first()
        val extraCount = (alerts.size - 1).coerceAtLeast(0)
        val summaryLine = if (extraCount > 0) {
            "${topAlert.message} (+$extraCount ringkasan lainnya)"
        } else {
            topAlert.message
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_ROUTE, "dasbor")
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            DIGEST_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val inboxStyle = NotificationCompat.InboxStyle()
            .setBigContentTitle("Ringkasan Keuangan Teman Budgetin")
        alerts.take(3).forEach { alert ->
            inboxStyle.addLine("${alert.topicLabel}: ${alert.title}")
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(topAlert.title)
            .setContentText(summaryLine)
            .setStyle(inboxStyle)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(DIGEST_NOTIFICATION_ID, notification)
            appPreferences.setLastDigestNotifiedEpochDay(referenceDay)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
