package com.example.calculation

import com.example.model.Category
import com.example.model.Transaction
import com.example.model.TransactionNature
import com.example.model.TransactionType
import com.example.model.ZakatConfig
import com.example.model.ZakatSummary

object ZakatCalculator {

    private const val RATE_BASIS_POINTS = 25L // 2.5% = 25 / 1000

    fun calculate(
        config: ZakatConfig,
        transactions: List<Transaction>,
        categories: List<Category>,
        referenceDay: Long
    ): ZakatSummary {
        val categoryMap = categories.associateBy { it.id }
        val (monthStart, monthEnd) = DateUtils.monthBounds(referenceDay)
        val (yearStart, yearEnd) = DateUtils.yearBounds(referenceDay)

        val salaryIds = config.salaryCategoryIds.ifEmpty { listOf("cat_salary") }.toSet()

        val monthlySalaryIncome = transactions
            .filter { tx ->
                tx.type == TransactionType.INCOME &&
                    tx.effectiveNature(categoryMap) == TransactionNature.STANDARD &&
                    tx.categoryId in salaryIds &&
                    tx.dateEpochDay in monthStart..monthEnd
            }
            .sumOf { it.amountRupiah }

        val annualizedSalary = monthlySalaryIncome * 12L
        val monthlyNisab = if (config.nisabAnnualRupiah > 0L) {
            config.nisabAnnualRupiah / 12L
        } else 0L

        val hasVerifiedNisab = config.isNisabVerified && config.nisabAnnualRupiah > 0L
        val meetsNisab = config.isEnabled && hasVerifiedNisab && annualizedSalary >= config.nisabAnnualRupiah

        val estimatedMonthly = if (meetsNisab) {
            (monthlySalaryIncome * RATE_BASIS_POINTS) / 1000L
        } else 0L

        val estimatedAnnual = if (meetsNisab) {
            (annualizedSalary * RATE_BASIS_POINTS) / 1000L
        } else 0L

        val actualPaidMonth = transactions
            .filter { tx ->
                tx.type == TransactionType.EXPENSE &&
                    tx.effectiveNature(categoryMap) == TransactionNature.ZAKAT_PAYMENT &&
                    tx.dateEpochDay in monthStart..monthEnd
            }
            .sumOf { it.amountRupiah }

        val actualPaidYear = transactions
            .filter { tx ->
                tx.type == TransactionType.EXPENSE &&
                    tx.effectiveNature(categoryMap) == TransactionNature.ZAKAT_PAYMENT &&
                    tx.dateEpochDay in yearStart..yearEnd
            }
            .sumOf { it.amountRupiah }

        val remainingMonthly = (estimatedMonthly - actualPaidMonth).coerceAtLeast(0L)

        val needsWarning = config.isEnabled && (
            !config.isNisabVerified ||
                config.nisabAnnualRupiah <= 0L ||
                config.nisabReferenceYear < DateUtils.getYear(referenceDay)
            )

        val selectedNames = salaryIds.mapNotNull { categoryMap[it]?.name }.ifEmpty { listOf("Gaji Utama") }
        val methodDesc = buildString {
            append("Tarif 2,5% dari pemasukan kategori ")
            append(selectedNames.joinToString(", "))
            append(" (disetahunkan x12) apabila mencapai nisab tahunan acuan.")
            append(" Hanya penghasilan gaji standar yang dihitung; transfer internal, pinjaman, dan piutang dikecualikan.")
        }

        val disclaimer = "Estimasi ini hanyalah alat bantu pencatatan dan perencanaan keuangan keluarga, bukan fatwa, ketetapan hukum agama, atau perhitungan resmi amil zakat. Verifikasi nilai nisab sesuai sumber resmi sebelum menunaikan zakat."

        return ZakatSummary(
            config = config,
            monthlySalaryIncomeRupiah = monthlySalaryIncome,
            annualizedSalaryIncomeRupiah = annualizedSalary,
            monthlyNisabThresholdRupiah = monthlyNisab,
            meetsNisab = meetsNisab,
            estimatedMonthlyZakatRupiah = estimatedMonthly,
            estimatedAnnualZakatRupiah = estimatedAnnual,
            virtualEarmarkedRupiah = config.virtualEarmarkedRupiah.coerceAtLeast(0L),
            actualPaidThisMonthRupiah = actualPaidMonth,
            actualPaidThisYearRupiah = actualPaidYear,
            remainingEstimatedToPayMonthlyRupiah = remainingMonthly,
            needsNisabVerificationWarning = needsWarning,
            methodDescription = methodDesc,
            disclaimer = disclaimer
        )
    }
}
