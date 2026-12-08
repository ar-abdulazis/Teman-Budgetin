package com.example.calculation

data class TransactionValidationResult(
    val amountError: String? = null,
    val dateError: String? = null
) {
    val isValid: Boolean get() = amountError == null && dateError == null
}

object TransactionValidator {

    const val MAX_AMOUNT_RUPIAH: Long = 100_000_000_000L // Rp 100 miliar

    fun validateAmount(rawDigits: String): String? {
        if (rawDigits.isBlank()) {
            return "Nominal wajib diisi."
        }
        val parsed = rawDigits.toLongOrNull()
            ?: return "Nominal tidak valid atau terlalu besar."
        if (parsed <= 0L) {
            return "Nominal harus lebih dari Rp 0."
        }
        if (parsed > MAX_AMOUNT_RUPIAH) {
            return "Nominal maksimal adalah ${RupiahFormatter.format(MAX_AMOUNT_RUPIAH)}."
        }
        return null
    }

    fun validateDate(
        epochDay: Long,
        todayEpochDay: Long = DateUtils.todayEpochDay()
    ): String? {
        if (epochDay < DateUtils.minAllowedEpochDay) {
            return "Tanggal transaksi minimal mulai 01 Jan 2000."
        }
        if (epochDay > todayEpochDay) {
            return "Tanggal transaksi tidak boleh melebihi hari ini (${DateUtils.formatShortDate(todayEpochDay)})."
        }
        return null
    }

    fun validate(
        rawDigits: String,
        dateEpochDay: Long,
        todayEpochDay: Long = DateUtils.todayEpochDay()
    ): TransactionValidationResult {
        return TransactionValidationResult(
            amountError = validateAmount(rawDigits),
            dateError = validateDate(dateEpochDay, todayEpochDay)
        )
    }
}
