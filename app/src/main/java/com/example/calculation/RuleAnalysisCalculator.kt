package com.example.calculation

import com.example.model.AnalysisLabel
import com.example.model.AnalysisMetricItem
import com.example.model.BudgetItem
import com.example.model.Category
import com.example.model.CategoryClassification
import com.example.model.DateRange
import com.example.model.DebtItem
import com.example.model.DebtKind
import com.example.model.DebtPayment
import com.example.model.RuleAnalysisInsight
import com.example.model.RuleAnalysisReport
import com.example.model.TimeFilter
import com.example.model.Transaction
import com.example.model.TransactionNature
import com.example.model.TransactionType
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

object RuleAnalysisCalculator {

    private val indoLocale = Locale("in", "ID")

    private data class ComparisonPeriods(
        val currentStart: Long,
        val currentEnd: Long,
        val currentEffectiveEnd: Long,
        val previousStart: Long,
        val previousEnd: Long,
        val isComparable: Boolean,
        val limitationReason: String?
    )

    fun analyze(
        transactions: List<Transaction>,
        categories: List<Category>,
        budgets: List<BudgetItem>,
        debts: List<DebtItem>,
        debtPayments: List<DebtPayment>,
        filter: TimeFilter,
        customRange: DateRange,
        referenceDay: Long
    ): RuleAnalysisReport {
        val periods = resolveComparisonPeriods(filter, customRange, referenceDay)
        val curLabel = "${DateUtils.formatShortDate(periods.currentStart)} - ${DateUtils.formatShortDate(periods.currentEffectiveEnd)}"
        val prevLabel = "${DateUtils.formatShortDate(periods.previousStart)} - ${DateUtils.formatShortDate(periods.previousEnd)}"
        val comparisonPeriodCombined = "$curLabel vs $prevLabel"

        val currentPeriodTxs = transactions
            .filter { it.dateEpochDay in periods.currentStart..periods.currentEnd }
            .sortedByDescending { it.dateEpochDay }
        val currentComparableTxs = transactions
            .filter { it.dateEpochDay in periods.currentStart..periods.currentEffectiveEnd }
            .sortedByDescending { it.dateEpochDay }
        val previousComparableTxs = transactions
            .filter { it.dateEpochDay in periods.previousStart..periods.previousEnd }
            .sortedByDescending { it.dateEpochDay }

        val hasPreviousData = previousComparableTxs.isNotEmpty()
        val effectiveComparable = periods.isComparable && hasPreviousData

        val limitationParts = buildList {
            periods.limitationReason?.let { add(it) }
            if (currentPeriodTxs.isNotEmpty() && !hasPreviousData) {
                add("Periode pembanding ($prevLabel) belum memiliki transaksi tercatat sehingga perbandingan antarperiode belum sebanding.")
            }
            if (currentPeriodTxs.size < 2) {
                add("Jumlah transaksi pada periode aktif masih sedikit (${currentPeriodTxs.size} transaksi tercatat).")
            }
        }
        val overallLimitation = limitationParts.takeIf { it.isNotEmpty() }?.joinToString(" ")

        val categoryMap = categories.associateBy { it.id }
        val insights = mutableListOf<RuleAnalysisInsight>()

        // Rule 1: Peningkatan pengeluaran per kategori dibanding periode pembanding
        val curExpensesByCat = currentComparableTxs
            .filter {
                it.type == TransactionType.EXPENSE &&
                    it.effectiveNature(categoryMap) == TransactionNature.STANDARD
            }
            .groupBy { it.categoryId }
        val prevExpensesByCat = previousComparableTxs
            .filter {
                it.type == TransactionType.EXPENSE &&
                    it.effectiveNature(categoryMap) == TransactionNature.STANDARD
            }
            .groupBy { it.categoryId }

        data class CategoryIncreaseCandidate(
            val categoryId: String,
            val categoryName: String,
            val currentAmount: Long,
            val previousAmount: Long,
            val diffAmount: Long,
            val percentChange: Float?,
            val sourceIds: List<String>
        )

        val increaseCandidates = curExpensesByCat.mapNotNull { (catId, curList) ->
            val curSum = curList.sumOf { it.amountRupiah }
            val prevList = prevExpensesByCat[catId].orEmpty()
            val prevSum = prevList.sumOf { it.amountRupiah }
            val diff = curSum - prevSum
            val catName = categoryMap[catId]?.name ?: "Kategori"
            val combinedIds = (curList + prevList).sortedByDescending { it.dateEpochDay }.map { it.id }

            when {
                prevSum > 0L && diff >= 50_000L -> {
                    val pct = (diff.toFloat() / prevSum.toFloat()) * 100f
                    if (pct >= 15f) {
                        CategoryIncreaseCandidate(catId, catName, curSum, prevSum, diff, pct, combinedIds)
                    } else null
                }
                prevSum == 0L && hasPreviousData && curSum >= 100_000L -> {
                    CategoryIncreaseCandidate(catId, catName, curSum, 0L, curSum, null, combinedIds)
                }
                else -> null
            }
        }.sortedByDescending { it.diffAmount }.take(2)

        increaseCandidates.forEach { item ->
            val pctText = item.percentChange?.let {
                " (+${String.format(indoLocale, "%.1f", it)}%)"
            } ?: " (baru tercatat)"
            val reasonText = if (item.previousAmount > 0L) {
                "Berdasarkan transaksi yang tercatat, pengeluaran kategori ${item.categoryName} lebih tinggi ${RupiahFormatter.format(item.diffAmount)}$pctText dibanding periode pembanding. Anda dapat meninjau rincian transaksi terkait untuk mengevaluasi kebutuhan pos ini."
            } else {
                "Pengeluaran kategori ${item.categoryName} tercatat sebesar ${RupiahFormatter.format(item.currentAmount)} pada periode ini, sedangkan pada periode pembanding belum tercatat pengeluaran di kategori ini."
            }
            val itemLimitation = when {
                !effectiveComparable -> overallLimitation
                    ?: "Periode pembanding belum sepenuhnya sebanding, sehingga perubahan nominal perlu dibaca sebagai indikasi awal."
                item.previousAmount == 0L -> "Belum ada catatan pembanding pada kategori ini di periode sebelumnya, sehingga persentase kenaikan tidak dihitung."
                else -> null
            }

            insights.add(
                RuleAnalysisInsight(
                    id = "rule_cat_increase_${item.categoryId}",
                    title = "Kenaikan Pengeluaran: ${item.categoryName}",
                    badge = AnalysisLabel.SUGGESTION,
                    periodLabel = comparisonPeriodCombined,
                    metrics = listOf(
                        AnalysisMetricItem("Periode ini ($curLabel)", RupiahFormatter.format(item.currentAmount), AnalysisLabel.RECORDED),
                        AnalysisMetricItem("Pembanding ($prevLabel)", RupiahFormatter.format(item.previousAmount), AnalysisLabel.RECORDED),
                        AnalysisMetricItem("Selisih tercatat", "+${RupiahFormatter.format(item.diffAmount)}$pctText", AnalysisLabel.RECORDED)
                    ),
                    calculationMethod = "Menjumlahkan transaksi pengeluaran kategori ${item.categoryName} pada periode ini dan membandingkannya dengan rentang pembanding.",
                    reason = reasonText,
                    limitationNote = itemLimitation,
                    sourceTransactionIds = item.sourceIds
                )
            )
        }

        // Rule 2: Kategori mendekati atau melebihi batas anggaran bulan berjalan
        val (monthStart, monthEnd) = DateUtils.monthBounds(referenceDay)
        val monthPeriodLabel = "${DateUtils.formatShortDate(monthStart)} - ${DateUtils.formatShortDate(minOf(monthEnd, referenceDay))}"
        val budgetSummaries = FinanceCalculator.calculateBudgetSummaries(
            allTransactions = transactions,
            categories = categories,
            budgets = budgets,
            referenceDay = referenceDay
        )
        budgetSummaries
            .filter { it.usageRatio >= 0.80f }
            .take(2)
            .forEach { b ->
                val catMonthTxIds = transactions
                    .filter {
                        it.type == TransactionType.EXPENSE &&
                            it.effectiveNature(categoryMap) == TransactionNature.STANDARD &&
                            it.categoryId == b.budget.categoryId &&
                            it.dateEpochDay in monthStart..monthEnd
                    }
                    .sortedByDescending { it.dateEpochDay }
                    .map { it.id }

                val pctUsed = (b.usageRatio * 100f).roundToInt()
                val diffLabel = if (b.remainingRupiah < 0L) {
                    "Melebihi ${RupiahFormatter.format(-b.remainingRupiah)}"
                } else {
                    "Tersisa ${RupiahFormatter.format(b.remainingRupiah)}"
                }
                val budgetReason = if (b.remainingRupiah < 0L) {
                    "Pengeluaran tercatat kategori ${b.categoryName} sudah melampaui rencana anggaran sebesar ${RupiahFormatter.format(-b.remainingRupiah)} ($pctUsed%). Anda dapat memeriksa daftar transaksi sumber atau meninjau ulang batas anggaran sesuai kebutuhan rumah tangga."
                } else {
                    "Pengeluaran tercatat kategori ${b.categoryName} telah mencapai $pctUsed% dari rencana anggaran bulanan. Anda dapat memantau transaksi berikutnya pada kategori ini agar tetap sesuai rencana Anda."
                }
                val budgetLimitation = if (referenceDay < monthEnd) {
                    "Bulan ${DateUtils.formatMonthYear(referenceDay)} masih berjalan, sehingga total aktual masih dapat bertambah sebelum akhir bulan."
                } else null

                insights.add(
                    RuleAnalysisInsight(
                        id = "rule_budget_${b.budget.categoryId}",
                        title = if (b.remainingRupiah < 0L) {
                            "Anggaran Terlampaui: ${b.categoryName}"
                        } else {
                            "Anggaran Mendekati Batas: ${b.categoryName}"
                        },
                        badge = AnalysisLabel.SUGGESTION,
                        periodLabel = "Bulan berjalan ($monthPeriodLabel)",
                        metrics = listOf(
                            AnalysisMetricItem("Rencana anggaran", RupiahFormatter.format(b.budget.limitRupiah), AnalysisLabel.RECORDED),
                            AnalysisMetricItem("Aktual tercatat", RupiahFormatter.format(b.spentRupiah), AnalysisLabel.RECORDED),
                            AnalysisMetricItem("Status selisih", diffLabel, AnalysisLabel.RECORDED)
                        ),
                        calculationMethod = "Membandingkan akumulasi pengeluaran tercatat kategori ${b.categoryName} bulan ini terhadap batas rencana anggaran.",
                        reason = budgetReason,
                        limitationNote = budgetLimitation,
                        sourceTransactionIds = catMonthTxIds
                    )
                )
            }

        // Rule 3: Estimasi arus kas akhir periode (jika periode masih berjalan & data cukup)
        val totalPeriodSpanDays = (periods.currentEnd - periods.currentStart + 1L).coerceAtLeast(1L)
        val elapsedDays = (periods.currentEffectiveEnd - periods.currentStart + 1L).coerceAtLeast(1L)
        val remainingDays = (periods.currentEnd - periods.currentEffectiveEnd).coerceAtLeast(0L)
        val recordedIncome = currentComparableTxs
            .filter {
                it.type == TransactionType.INCOME &&
                    it.effectiveNature(categoryMap) == TransactionNature.STANDARD
            }
            .sumOf { it.amountRupiah }
        val recordedExpense = currentComparableTxs
            .filter {
                it.type == TransactionType.EXPENSE &&
                    it.effectiveNature(categoryMap) == TransactionNature.STANDARD
            }
            .sumOf { it.amountRupiah }
        val expenseTxCount = currentComparableTxs.count {
            it.type == TransactionType.EXPENSE &&
                it.effectiveNature(categoryMap) == TransactionNature.STANDARD
        }

        if (remainingDays > 0L && currentComparableTxs.isNotEmpty()) {
            if (elapsedDays >= 3L && expenseTxCount >= 2) {
                val dailyAvgExpense = recordedExpense / elapsedDays
                val estimatedTotalExpense = recordedExpense + (dailyAvgExpense * remainingDays)
                val estimatedCashFlow = recordedIncome - estimatedTotalExpense

                insights.add(
                    RuleAnalysisInsight(
                        id = "rule_cashflow_projection",
                        title = "Perkiraan Pengeluaran & Arus Kas Akhir Periode",
                        badge = AnalysisLabel.ESTIMATE,
                        periodLabel = "$curLabel (dari total $totalPeriodSpanDays hari)",
                        metrics = listOf(
                            AnalysisMetricItem("Pemasukan tercatat", RupiahFormatter.format(recordedIncome), AnalysisLabel.RECORDED),
                            AnalysisMetricItem("Pengeluaran tercatat ($elapsedDays hr)", RupiahFormatter.format(recordedExpense), AnalysisLabel.RECORDED),
                            AnalysisMetricItem("Rata-rata harian tercatat", "${RupiahFormatter.format(dailyAvgExpense)}/hr", AnalysisLabel.ESTIMATE),
                            AnalysisMetricItem("Perkiraan pengeluaran akhir", RupiahFormatter.format(estimatedTotalExpense), AnalysisLabel.ESTIMATE),
                            AnalysisMetricItem("Perkiraan selisih kas akhir", RupiahFormatter.format(estimatedCashFlow, includeSign = true), AnalysisLabel.ESTIMATE)
                        ),
                        calculationMethod = "Membagi total pengeluaran tercatat dengan $elapsedDays hari berjalan, lalu memproyeksikannya untuk $remainingDays hari tersisa.",
                        reason = "Dengan rata-rata pengeluaran tercatat ${RupiahFormatter.format(dailyAvgExpense)}/hari, perkiraan total pengeluaran hingga akhir periode adalah ${RupiahFormatter.format(estimatedTotalExpense)}. Informasi ini bersifat gambaran awal dan tidak memprediksi pemasukan atau keputusan belanja Anda ke depan.",
                        limitationNote = "Estimasi ini memakai rata-rata harian linear dari catatan yang sudah masuk. Tagihan besar yang belum jatuh tempo, pemasukan susulan, atau hari tanpa belanja dapat membuat realisasi akhir berbeda.",
                        sourceTransactionIds = currentComparableTxs.map { it.id }
                    )
                )
            } else {
                insights.add(
                    RuleAnalysisInsight(
                        id = "rule_cashflow_projection_insufficient",
                        title = "Estimasi Akhir Periode Belum Tersedia",
                        badge = AnalysisLabel.RECORDED,
                        periodLabel = curLabel,
                        metrics = listOf(
                            AnalysisMetricItem("Hari berjalan", "$elapsedDays dari $totalPeriodSpanDays hari", AnalysisLabel.RECORDED),
                            AnalysisMetricItem("Transaksi pengeluaran", "$expenseTxCount catatan", AnalysisLabel.RECORDED)
                        ),
                        calculationMethod = "Estimasi akhir periode mensyaratkan minimal 3 hari berjalan dan minimal 2 catatan pengeluaran.",
                        reason = "Data pengeluaran pada rentang ini belum cukup untuk menghitung rata-rata harian yang wajar.",
                        limitationNote = "Tambahkan lebih banyak catatan transaksi pada beberapa hari agar estimasi pengeluaran akhir periode dapat dihitung secara lebih representatif.",
                        sourceTransactionIds = currentComparableTxs.map { it.id },
                        isInsufficientData = true
                    )
                )
            }
        }

        // Rule 4: Pengeluaran tercatat melebihi pemasukan tercatat pada periode aktif
        if (currentPeriodTxs.isNotEmpty()) {
            val activeIncome = currentPeriodTxs
                .filter {
                    it.type == TransactionType.INCOME &&
                        it.effectiveNature(categoryMap) == TransactionNature.STANDARD
                }
                .sumOf { it.amountRupiah }
            val activeExpense = currentPeriodTxs
                .filter {
                    it.type == TransactionType.EXPENSE &&
                        it.effectiveNature(categoryMap) == TransactionNature.STANDARD
                }
                .sumOf { it.amountRupiah }
            if (activeExpense > activeIncome) {
                val deficit = activeExpense - activeIncome
                val fullPeriodText = "${DateUtils.formatShortDate(periods.currentStart)} - ${DateUtils.formatShortDate(periods.currentEnd)}"
                val deficitReason = if (activeIncome == 0L) {
                    "Selama rentang ini tercatat pengeluaran sebesar ${RupiahFormatter.format(activeExpense)} tanpa catatan pemasukan. Anda dapat mengecek apakah ada pemasukan yang belum dicatat atau meninjau daftar transaksi pengeluaran di periode ini."
                } else {
                    "Pengeluaran tercatat pada periode ini lebih besar ${RupiahFormatter.format(deficit)} dibanding pemasukan tercatat. Anda dapat meninjau rincian transaksi sumber untuk memastikan seluruh pencatatan sudah lengkap sesuai kondisi rumah tangga."
                }

                insights.add(
                    RuleAnalysisInsight(
                        id = "rule_cashflow_deficit",
                        title = if (activeIncome == 0L) {
                            "Belum Ada Pemasukan Tercatat di Periode Ini"
                        } else {
                            "Pengeluaran Melebihi Pemasukan Tercatat"
                        },
                        badge = AnalysisLabel.SUGGESTION,
                        periodLabel = fullPeriodText,
                        metrics = listOf(
                            AnalysisMetricItem("Pemasukan tercatat", RupiahFormatter.format(activeIncome), AnalysisLabel.RECORDED),
                            AnalysisMetricItem("Pengeluaran tercatat", RupiahFormatter.format(activeExpense), AnalysisLabel.RECORDED),
                            AnalysisMetricItem("Selisih arus kas", RupiahFormatter.format(-deficit), AnalysisLabel.RECORDED)
                        ),
                        calculationMethod = "Mengurangi total pemasukan tercatat dengan total pengeluaran tercatat pada rentang $fullPeriodText.",
                        reason = deficitReason,
                        limitationNote = if (remainingDays > 0L) {
                            "Periode ini masih berlangsung atau jadwal pemasukan rutin Anda mungkin berada di luar rentang tanggal terpilih."
                        } else {
                            "Perhitungan hanya mencakup transaksi yang dicatat pengguna pada rentang tanggal ini."
                        },
                        sourceTransactionIds = currentPeriodTxs.map { it.id }
                    )
                )
            }
        }

        // Rule 5: Konsentrasi pengeluaran tertinggi pada satu kategori
        val periodExpenses = currentPeriodTxs.filter {
            it.type == TransactionType.EXPENSE &&
                it.effectiveNature(categoryMap) == TransactionNature.STANDARD
        }
        val distinctExpenseCategories = periodExpenses.map { it.categoryId }.distinct().size
        val periodSlices = FinanceCalculator.calculateExpenseSlices(currentPeriodTxs, categories)
        val topSlice = periodSlices.firstOrNull()
        if (periodExpenses.size >= 3 && distinctExpenseCategories >= 2 && topSlice != null && topSlice.percentage >= 45f) {
            val topTxIds = periodExpenses
                .filter { it.categoryId == topSlice.categoryId }
                .map { it.id }
            val fullPeriodText = "${DateUtils.formatShortDate(periods.currentStart)} - ${DateUtils.formatShortDate(periods.currentEnd)}"
            val totalExp = periodExpenses.sumOf { it.amountRupiah }

            insights.add(
                RuleAnalysisInsight(
                    id = "rule_top_category_share",
                    title = "Porsi Terbesar: ${topSlice.categoryName}",
                    badge = AnalysisLabel.SUGGESTION,
                    periodLabel = fullPeriodText,
                    metrics = listOf(
                        AnalysisMetricItem("Pengeluaran ${topSlice.categoryName}", RupiahFormatter.format(topSlice.amountRupiah), AnalysisLabel.RECORDED),
                        AnalysisMetricItem("Total pengeluaran periode", RupiahFormatter.format(totalExp), AnalysisLabel.RECORDED),
                        AnalysisMetricItem("Porsi tercatat", "${String.format(indoLocale, "%.1f", topSlice.percentage)}%", AnalysisLabel.RECORDED)
                    ),
                    calculationMethod = "Menghitung rasio pengeluaran kategori ${topSlice.categoryName} terhadap total pengeluaran tercatat periode ini.",
                    reason = "Sebesar ${String.format(indoLocale, "%.1f", topSlice.percentage)}% dari pengeluaran tercatat periode ini berasal dari kategori ${topSlice.categoryName}. Penentuan apakah pos ini merupakan kebutuhan utama tetap sepenuhnya menjadi keputusan keluarga Anda.",
                    limitationNote = if (periodExpenses.size < 5) {
                        "Baru terdapat ${periodExpenses.size} transaksi pengeluaran di periode ini sehingga persentase kategori dapat cepat berubah saat catatan baru masuk."
                    } else null,
                    sourceTransactionIds = topTxIds
                )
            )
        }

        // Rule 5B: Pola pengeluaran nonpokok dibanding periode pembanding (netral & berbasis catatan)
        val curNonEssentialTxs = currentComparableTxs.filter {
            it.type == TransactionType.EXPENSE &&
                it.effectiveNature(categoryMap) == TransactionNature.STANDARD &&
                categoryMap[it.categoryId]?.classification == CategoryClassification.NON_ESSENTIAL
        }
        val prevNonEssentialTxs = previousComparableTxs.filter {
            it.type == TransactionType.EXPENSE &&
                it.effectiveNature(categoryMap) == TransactionNature.STANDARD &&
                categoryMap[it.categoryId]?.classification == CategoryClassification.NON_ESSENTIAL
        }
        val curNonEssentialSum = curNonEssentialTxs.sumOf { it.amountRupiah }
        val prevNonEssentialSum = prevNonEssentialTxs.sumOf { it.amountRupiah }

        if (curNonEssentialTxs.isNotEmpty()) {
            if (!hasPreviousData || prevNonEssentialSum <= 0L) {
                insights.add(
                    RuleAnalysisInsight(
                        id = "rule_non_essential_increase",
                        title = "Ringkasan Pengeluaran Nonpokok",
                        badge = AnalysisLabel.RECORDED,
                        periodLabel = comparisonPeriodCombined,
                        metrics = listOf(
                            AnalysisMetricItem(
                                "Nonpokok periode ini ($curLabel)",
                                "${RupiahFormatter.format(curNonEssentialSum)} (${curNonEssentialTxs.size}x)",
                                AnalysisLabel.RECORDED
                            ),
                            AnalysisMetricItem(
                                "Pembanding ($prevLabel)",
                                RupiahFormatter.format(prevNonEssentialSum),
                                AnalysisLabel.RECORDED
                            )
                        ),
                        calculationMethod = "Menjumlahkan transaksi pada kategori bertanda Nonpokok pada periode aktif ($curLabel).",
                        reason = "Data belum cukup pada periode pembanding untuk menghitung perubahan persentase pengeluaran nonpokok secara seimbang.",
                        limitationNote = "Perbandingan otomatis hanya dihitung apabila periode pembanding juga memiliki transaksi nonpokok tercatat.",
                        sourceTransactionIds = curNonEssentialTxs.map { it.id },
                        isInsufficientData = true
                    )
                )
            } else {
                val nonEssDiff = curNonEssentialSum - prevNonEssentialSum
                val nonEssPct = (nonEssDiff.toFloat() / prevNonEssentialSum.toFloat()) * 100f
                if (nonEssDiff >= 50_000L && nonEssPct >= 20f) {
                    val pctText = String.format(indoLocale, "%.1f", nonEssPct)
                    val combinedIds = (curNonEssentialTxs + prevNonEssentialTxs)
                        .sortedByDescending { it.dateEpochDay }
                        .map { it.id }
                    insights.add(
                        RuleAnalysisInsight(
                            id = "rule_non_essential_increase",
                            title = "Porsi Pengeluaran Nonpokok Naik $pctText%",
                            badge = AnalysisLabel.SUGGESTION,
                            periodLabel = comparisonPeriodCombined,
                            metrics = listOf(
                                AnalysisMetricItem(
                                    "Nonpokok periode ini ($curLabel)",
                                    RupiahFormatter.format(curNonEssentialSum),
                                    AnalysisLabel.RECORDED
                                ),
                                AnalysisMetricItem(
                                    "Pembanding ($prevLabel)",
                                    RupiahFormatter.format(prevNonEssentialSum),
                                    AnalysisLabel.RECORDED
                                ),
                                AnalysisMetricItem(
                                    "Selisih tercatat",
                                    "+${RupiahFormatter.format(nonEssDiff)} (+$pctText%)",
                                    AnalysisLabel.RECORDED
                                )
                            ),
                            calculationMethod = "Membandingkan total transaksi pada kategori Nonpokok di rentang $curLabel terhadap $prevLabel.",
                            reason = "Tercatat kenaikan pengeluaran nonpokok sebesar ${RupiahFormatter.format(nonEssDiff)} (+$pctText%) dibanding periode pembanding. Anda dapat meninjau kembali daftar transaksinya atau memindahkan dana cadangan bila diperlukan.",
                            limitationNote = if (!effectiveComparable) {
                                overallLimitation ?: "Rentang pembanding masih berjalan sehingga nilai akhir dapat berubah."
                            } else {
                                "Hanya menghitung transaksi dengan kategori bertanda Nonpokok; kategori berstatus Belum Ditandai tidak ikut terhitung di angka ini."
                            },
                            sourceTransactionIds = combinedIds,
                            isInsufficientData = false
                        )
                    )
                }
            }
        }

        // Rule 5C: Frekuensi pengeluaran nonpokok dalam periode aktif
        val activeNonEssentialTxs = periodExpenses.filter {
            categoryMap[it.categoryId]?.classification == CategoryClassification.NON_ESSENTIAL
        }
        if (activeNonEssentialTxs.size >= 3) {
            val activeNonEssentialSum = activeNonEssentialTxs.sumOf { it.amountRupiah }
            val fullPeriodText = "${DateUtils.formatShortDate(periods.currentStart)} - ${DateUtils.formatShortDate(periods.currentEnd)}"
            insights.add(
                RuleAnalysisInsight(
                    id = "rule_non_essential_frequency",
                    title = "Frekuensi Transaksi Nonpokok: ${activeNonEssentialTxs.size} Kali",
                    badge = AnalysisLabel.RECORDED,
                    periodLabel = fullPeriodText,
                    metrics = listOf(
                        AnalysisMetricItem("Jumlah transaksi nonpokok", "${activeNonEssentialTxs.size} transaksi", AnalysisLabel.RECORDED),
                        AnalysisMetricItem("Total nominal tercatat", RupiahFormatter.format(activeNonEssentialSum), AnalysisLabel.RECORDED)
                    ),
                    calculationMethod = "Menghitung frekuensi dan total nominal transaksi pada kategori Nonpokok selama rentang $fullPeriodText.",
                    reason = "Tercatat ${activeNonEssentialTxs.size} transaksi nonpokok dengan total ${RupiahFormatter.format(activeNonEssentialSum)} pada periode ini. Catatan ini membantu Anda melihat frekuensi transaksi kecil yang terkumpul.",
                    limitationNote = "Penilaian prioritas tetap menjadi keputusan Anda sesuai anggaran yang disiapkan.",
                    sourceTransactionIds = activeNonEssentialTxs.map { it.id },
                    isInsufficientData = false
                )
            )
        }

        // Rule 6: Pengeluaran berulang & kewajiban utang mendatang (14 hari ke depan)
        val upcomingRecurring = transactions.filter { tx ->
            tx.isRecurring &&
                tx.recurrenceFrequency != null &&
                tx.nextDueEpochDay != null &&
                tx.nextDueEpochDay <= referenceDay + 14L
        }.sortedBy { it.nextDueEpochDay }

        val debtSummaries = FinanceCalculator.calculateDebtSummaries(debts, debtPayments, referenceDay)
        val upcomingDebts = debtSummaries.filter { summary ->
            !summary.isPaidOff &&
                summary.debt.kind == DebtKind.DEBT &&
                summary.debt.dueDateEpochDay != null &&
                summary.debt.dueDateEpochDay <= referenceDay + 14L
        }

        if (upcomingRecurring.isNotEmpty() || upcomingDebts.isNotEmpty()) {
            val recurringSum = upcomingRecurring
                .filter { it.type == TransactionType.EXPENSE }
                .sumOf { it.amountRupiah }
            val debtRemainingSum = upcomingDebts.sumOf { it.remainingPrincipalRupiah }
            val horizonEnd = referenceDay + 14L
            val windowLabel = "${DateUtils.formatShortDate(referenceDay)} - ${DateUtils.formatShortDate(horizonEnd)}"

            val metrics = buildList {
                if (upcomingRecurring.isNotEmpty()) {
                    add(
                        AnalysisMetricItem(
                            "Transaksi berulang terdekat",
                            "${upcomingRecurring.size} jadwal (${RupiahFormatter.format(recurringSum)})",
                            AnalysisLabel.ESTIMATE
                        )
                    )
                }
                if (upcomingDebts.isNotEmpty()) {
                    add(
                        AnalysisMetricItem(
                            "Utang jatuh tempo/terlambat",
                            "${upcomingDebts.size} pos (sisa pokok ${RupiahFormatter.format(debtRemainingSum)})",
                            AnalysisLabel.RECORDED
                        )
                    )
                }
            }

            insights.add(
                RuleAnalysisInsight(
                    id = "rule_upcoming_obligations",
                    title = "Jadwal Berulang & Jatuh Tempo Terdekat",
                    badge = AnalysisLabel.SUGGESTION,
                    periodLabel = "14 hari ke depan ($windowLabel)",
                    metrics = metrics,
                    calculationMethod = "Mengumpulkan jadwal transaksi berulang dan utang aktif dengan tanggal jatuh tempo hingga 14 hari ke depan (termasuk yang sudah lewat).",
                    reason = "Ada pos terjadwal yang mendekati tanggal jatuh tempo berdasarkan catatan Anda. Anda dapat memeriksa jadwal tersebut terlebih dahulu dan menyetujui pencatatan bila sudah waktunya.",
                    limitationNote = "Nominal transaksi berulang memakai nilai acuan terakhir yang Anda simpan dan dapat berbeda dari tagihan aktual. Transaksi tidak dicatat otomatis tanpa persetujuan Anda.",
                    sourceTransactionIds = upcomingRecurring.map { it.id }
                )
            )
        }

        // Fallback jika transaksi belum cukup untuk analisis aturan
        if (insights.isEmpty() || currentPeriodTxs.isEmpty()) {
            val fullPeriodText = "${DateUtils.formatShortDate(periods.currentStart)} - ${DateUtils.formatShortDate(periods.currentEnd)}"
            insights.add(
                RuleAnalysisInsight(
                    id = "rule_insufficient_data",
                    title = "Data Belum Cukup untuk Analisis Lengkap",
                    badge = AnalysisLabel.RECORDED,
                    periodLabel = fullPeriodText,
                    metrics = listOf(
                        AnalysisMetricItem("Transaksi periode ini", "${currentPeriodTxs.size} catatan", AnalysisLabel.RECORDED),
                        AnalysisMetricItem("Transaksi pembanding", "${previousComparableTxs.size} catatan", AnalysisLabel.RECORDED)
                    ),
                    calculationMethod = "Memeriksa kelengkapan catatan pemasukan, pengeluaran, dan rentang pembanding sebelum menyusun saran.",
                    reason = "Analisis berbasis aturan membutuhkan minimal beberapa transaksi tercatat agar perubahan kategori, perbandingan anggaran, atau estimasi arus kas dapat dihitung secara akurat.",
                    limitationNote = "Periode ini belum memiliki cukup transaksi atau belum memiliki periode pembanding. Catat transaksi nyata Anda secara bertahap untuk membuka analisis yang lebih lengkap.",
                    sourceTransactionIds = currentPeriodTxs.map { it.id },
                    isInsufficientData = true
                )
            )
        }

        return RuleAnalysisReport(
            periodLabel = curLabel,
            comparisonPeriodLabel = prevLabel,
            isPeriodComparable = effectiveComparable,
            periodLimitationSummary = overallLimitation,
            insights = insights
        )
    }

    private fun resolveComparisonPeriods(
        filter: TimeFilter,
        customRange: DateRange,
        referenceDay: Long
    ): ComparisonPeriods {
        return when (filter) {
            TimeFilter.WEEKLY -> {
                val (curStart, curEnd) = DateUtils.weekBounds(referenceDay)
                val prevEnd = curStart - 1L
                val prevStart = prevEnd - 6L
                ComparisonPeriods(
                    currentStart = curStart,
                    currentEnd = curEnd,
                    currentEffectiveEnd = minOf(curEnd, referenceDay),
                    previousStart = prevStart,
                    previousEnd = prevEnd,
                    isComparable = true,
                    limitationReason = null
                )
            }

            TimeFilter.MONTHLY -> {
                val (curStart, curEnd) = DateUtils.monthBounds(referenceDay)
                val effectiveEnd = minOf(curEnd, referenceDay)
                val elapsedDays = (effectiveEnd - curStart + 1L).coerceAtLeast(1L)

                val year = DateUtils.getYear(referenceDay)
                val month = DateUtils.getMonthZeroBased(referenceDay)
                val prevCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                    set(year, month, 1, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                    add(Calendar.MONTH, -1)
                }
                val prevYear = prevCal.get(Calendar.YEAR)
                val prevMonth = prevCal.get(Calendar.MONTH)
                val prevMaxDay = prevCal.getActualMaximum(Calendar.DAY_OF_MONTH).toLong()
                val prevStart = DateUtils.epochDayForYearMonthDay(prevYear, prevMonth, 1)

                val matchedEndDay = minOf(elapsedDays, prevMaxDay)
                val prevEnd = prevStart + matchedEndDay - 1L

                val isOngoing = effectiveEnd < curEnd
                val dayCountDiffers = elapsedDays != matchedEndDay
                val tooShort = elapsedDays < 7L

                val limitation = buildList {
                    if (isOngoing) {
                        add("Bulan berjalan baru berlangsung $elapsedDays hari, sehingga pembandingan diselaraskan dengan $matchedEndDay hari pertama bulan lalu.")
                    }
                    if (dayCountDiffers) {
                        add("Jumlah hari tidak persis sama ($elapsedDays hari vs $matchedEndDay hari) karena panjang kalender bulan berbeda.")
                    }
                    if (tooShort) {
                        add("Rentang kurang dari 7 hari masih terlalu singkat untuk mewakili pola pengeluaran bulanan.")
                    }
                }.takeIf { it.isNotEmpty() }?.joinToString(" ")

                ComparisonPeriods(
                    currentStart = curStart,
                    currentEnd = curEnd,
                    currentEffectiveEnd = effectiveEnd,
                    previousStart = prevStart,
                    previousEnd = prevEnd,
                    isComparable = !dayCountDiffers && !tooShort,
                    limitationReason = limitation
                )
            }

            TimeFilter.YEARLY -> {
                val (curStart, curEnd) = DateUtils.yearBounds(referenceDay)
                val effectiveEnd = minOf(curEnd, referenceDay)
                val elapsedDays = (effectiveEnd - curStart + 1L).coerceAtLeast(1L)

                val prevYear = DateUtils.getYear(referenceDay) - 1
                val prevStart = DateUtils.epochDayForYearMonthDay(prevYear, Calendar.JANUARY, 1)
                val prevYearEnd = DateUtils.epochDayForYearMonthDay(prevYear, Calendar.DECEMBER, 31)
                val prevEnd = minOf(prevYearEnd, prevStart + elapsedDays - 1L)
                val prevSpan = (prevEnd - prevStart + 1L).coerceAtLeast(1L)

                val isOngoing = effectiveEnd < curEnd
                val limitation = buildList {
                    if (isOngoing) {
                        add("Tahun berjalan baru berlangsung $elapsedDays hari, dibandingkan dengan $prevSpan hari pertama tahun lalu.")
                    }
                    if (elapsedDays < 30L) {
                        add("Rentang kurang dari 30 hari belum cukup untuk menggambarkan pola tahunan.")
                    }
                }.takeIf { it.isNotEmpty() }?.joinToString(" ")

                ComparisonPeriods(
                    currentStart = curStart,
                    currentEnd = curEnd,
                    currentEffectiveEnd = effectiveEnd,
                    previousStart = prevStart,
                    previousEnd = prevEnd,
                    isComparable = elapsedDays >= 30L && elapsedDays == prevSpan,
                    limitationReason = limitation
                )
            }

            TimeFilter.CUSTOM -> {
                val curStart = minOf(customRange.startEpochDay, customRange.endEpochDay)
                val curEnd = maxOf(customRange.startEpochDay, customRange.endEpochDay)
                val effectiveEnd = minOf(curEnd, referenceDay)
                val spanDays = (effectiveEnd - curStart + 1L).coerceAtLeast(1L)
                val prevEnd = curStart - 1L
                val prevStart = prevEnd - spanDays + 1L

                val limitation = buildList {
                    if (spanDays < 3L) {
                        add("Rentang kustom hanya $spanDays hari sehingga fluktuasi harian mudah mendominasi perbandingan.")
                    }
                    if (curEnd > referenceDay) {
                        add("Rentang kustom mencakup tanggal setelah hari ini, sehingga pembandingan hanya dihitung hingga hari ini.")
                    }
                }.takeIf { it.isNotEmpty() }?.joinToString(" ")

                ComparisonPeriods(
                    currentStart = curStart,
                    currentEnd = curEnd,
                    currentEffectiveEnd = effectiveEnd,
                    previousStart = prevStart,
                    previousEnd = prevEnd,
                    isComparable = spanDays >= 3L,
                    limitationReason = limitation
                )
            }
        }
    }
}
