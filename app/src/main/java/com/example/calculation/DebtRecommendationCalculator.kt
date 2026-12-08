package com.example.calculation

import com.example.model.Category
import com.example.model.DebtKind
import com.example.model.DebtPaymentRecommendationItem
import com.example.model.DebtPriority
import com.example.model.DebtRecommendationReport
import com.example.model.DebtSummaryItem
import com.example.model.Transaction
import com.example.model.TransactionNature
import com.example.model.TransactionType
import java.util.Locale

object DebtRecommendationCalculator {

    private val essentialCategoryIds = setOf(
        "cat_groceries",
        "cat_bills",
        "cat_transport",
        "cat_education",
        "cat_health"
    )

    private val indoLocale = Locale("in", "ID")

    fun buildRecommendations(
        debtSummaries: List<DebtSummaryItem>,
        transactions: List<Transaction>,
        categories: List<Category>,
        referenceDay: Long
    ): DebtRecommendationReport {
        val categoryMap = categories.associateBy { it.id }
        val (monthStart, monthEnd) = DateUtils.monthBounds(referenceDay)
        val monthTxs = transactions.filter { it.dateEpochDay in monthStart..monthEnd }

        val monthlyIncome = monthTxs
            .filter {
                it.type == TransactionType.INCOME &&
                    it.effectiveNature(categoryMap) == TransactionNature.STANDARD
            }
            .sumOf { it.amountRupiah }

        val monthlyEssentials = monthTxs
            .filter {
                it.type == TransactionType.EXPENSE &&
                    it.effectiveNature(categoryMap) == TransactionNature.STANDARD &&
                    (it.categoryId in essentialCategoryIds ||
                        categoryMap[it.categoryId]?.name?.lowercase()?.let { n ->
                            n.contains("belanja") || n.contains("tagihan") ||
                                n.contains("listrik") || n.contains("pendidikan") ||
                                n.contains("kesehatan") || n.contains("transport")
                        } == true)
            }
            .sumOf { it.amountRupiah }

        val availableCash = (monthlyIncome - monthlyEssentials).coerceAtLeast(0L)

        val activeDebts = debtSummaries.filter {
            it.debt.kind == DebtKind.DEBT && !it.isPaidOff && it.remainingPrincipalRupiah > 0L
        }

        if (activeDebts.isEmpty()) {
            return DebtRecommendationReport(
                availableCashAfterEssentialsRupiah = availableCash,
                monthlyIncomeReferenceRupiah = monthlyIncome,
                monthlyEssentialExpenseRupiah = monthlyEssentials,
                recommendations = emptyList(),
                disclaimer = "Saran urutan pembayaran dihitung otomatis dari catatan lokal/cloud Anda dan bukan merupakan nasihat keuangan atau hukum profesional."
            )
        }

        val scored = activeDebts.map { item ->
            val debt = item.debt
            val reasons = mutableListOf<String>()
            var score = 0.0

            // 1. User priority weight
            score += when (debt.priority) {
                DebtPriority.HIGH -> {
                    reasons.add("Prioritas pengguna disetel: Prioritas")
                    32.0
                }
                DebtPriority.MEDIUM -> {
                    reasons.add("Prioritas pengguna disetel: Sedang")
                    16.0
                }
                DebtPriority.LOW -> {
                    reasons.add("Prioritas pengguna disetel: Santai")
                    4.0
                }
            }

            // 2. Due date & overdue urgency
            val dueDay = debt.dueDateEpochDay
            if (dueDay != null) {
                val daysLeft = dueDay - referenceDay
                when {
                    daysLeft < 0L -> {
                        score += 48.0 + minOf((-daysLeft).toDouble(), 30.0)
                        reasons.add("Sudah melewati jatuh tempo (${-daysLeft} hari lalu)")
                    }
                    daysLeft <= 7L -> {
                        score += 36.0 - daysLeft.toDouble()
                        reasons.add("Jatuh tempo sangat dekat ($daysLeft hari lagi)")
                    }
                    daysLeft <= 30L -> {
                        score += 22.0 - (daysLeft.toDouble() * 0.4)
                        reasons.add("Jatuh tempo dalam $daysLeft hari")
                    }
                    else -> {
                        score += 6.0
                        reasons.add("Jatuh tempo ${DateUtils.formatShortDate(dueDay)}")
                    }
                }
            } else {
                reasons.add("Belum ada tanggal jatuh tempo tetap")
            }

            // 3. Monthly interest & late penalty
            val interest = debt.monthlyInterestPercent
            if (interest != null && interest > 0.0) {
                score += minOf(interest * 8.0, 30.0)
                reasons.add("Bunga tercatat ${String.format(indoLocale, "%.2f", interest)}%/bln")
            }
            val penalty = debt.latePenaltyRupiah
            if (penalty != null && penalty > 0L) {
                score += 12.0
                reasons.add("Ada potensi denda keterlambatan ${RupiahFormatter.format(penalty)}")
            }

            // 4. Minimum payment vs remaining cash after essentials
            val minPay = debt.minimumPaymentRupiah
            if (minPay != null && minPay > 0L) {
                score += 10.0
                if (availableCash >= minPay) {
                    reasons.add("Pembayaran minimum ${RupiahFormatter.format(minPay)} terjangkau dari sisa kas bulan ini")
                } else {
                    reasons.add("Pembayaran minimum ${RupiahFormatter.format(minPay)} perlu penyesuaian pos non-pokok")
                }
            }

            Triple(item, score, reasons)
        }.sortedWith(
            compareByDescending<Triple<DebtSummaryItem, Double, List<String>>> { it.second }
                .thenBy { it.first.debt.dueDateEpochDay ?: Long.MAX_VALUE }
                .thenByDescending { it.first.remainingPrincipalRupiah }
        )

        var remainingPool = availableCash
        val recommendations = scored.mapIndexed { index, (item, score, reasons) ->
            val minNeeded = item.debt.minimumPaymentRupiah?.takeIf { it > 0L }
                ?: minOf(item.remainingPrincipalRupiah, availableCash)
            val targetAllocation = minOf(item.remainingPrincipalRupiah, minNeeded)
            val allocated = if (remainingPool > 0L) {
                minOf(remainingPool, targetAllocation).also { remainingPool -= it }
            } else {
                0L
            }
            DebtPaymentRecommendationItem(
                summary = item,
                rank = index + 1,
                score = score,
                suggestedAllocationRupiah = allocated,
                reasons = reasons
            )
        }

        return DebtRecommendationReport(
            availableCashAfterEssentialsRupiah = availableCash,
            monthlyIncomeReferenceRupiah = monthlyIncome,
            monthlyEssentialExpenseRupiah = monthlyEssentials,
            recommendations = recommendations,
            disclaimer = "Urutan di atas adalah saran berbasis aturan dari data tercatat (jatuh tempo, bunga/denda bila diisi, pembayaran minimum, prioritas Anda, dan sisa uang setelah kebutuhan penting). Ini bukan nasihat keuangan profesional; keputusan akhir tetap di tangan keluarga Anda."
        )
    }
}
