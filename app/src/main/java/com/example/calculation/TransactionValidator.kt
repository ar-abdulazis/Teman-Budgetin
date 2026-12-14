package com.example.calculation

import com.example.model.Category
import com.example.model.TransactionType

data class TransactionValidationResult(
    val amountError: String? = null,
    val dateError: String? = null,
    val categoryError: String? = null,
    val walletError: String? = null
) {
    val isValid: Boolean
        get() = amountError == null && dateError == null && categoryError == null && walletError == null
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

    fun validateCategory(
        selectedCategory: Category?,
        expectedType: TransactionType
    ): String? {
        if (selectedCategory == null) {
            return "Pilih kategori ${expectedType.label.lowercase()} terlebih dahulu."
        }
        if (selectedCategory.type != expectedType) {
            return "Kategori tidak sesuai dengan jenis transaksi ${expectedType.label.lowercase()}."
        }
        return null
    }

    fun validateWallet(
        accountId: String,
        validAccountIds: Set<String>
    ): String? {
        val clean = accountId.trim()
        if (clean.isEmpty() || clean == "unallocated") {
            return "Pilih dompet tujuan terlebih dahulu."
        }
        if (validAccountIds.isNotEmpty() && clean !in validAccountIds) {
            return "Dompet yang dipilih tidak ditemukan atau sudah tidak tersedia."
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

    fun validateComplete(
        rawDigits: String,
        dateEpochDay: Long,
        selectedCategory: Category?,
        expectedType: TransactionType,
        accountId: String,
        validAccountIds: Set<String>,
        todayEpochDay: Long = DateUtils.todayEpochDay()
    ): TransactionValidationResult {
        return TransactionValidationResult(
            amountError = validateAmount(rawDigits),
            dateError = validateDate(dateEpochDay, todayEpochDay),
            categoryError = validateCategory(selectedCategory, expectedType),
            walletError = validateWallet(accountId, validAccountIds)
        )
    }
}

