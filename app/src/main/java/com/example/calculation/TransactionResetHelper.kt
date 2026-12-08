package com.example.calculation

import com.example.model.RecurrenceFrequency
import com.example.model.ResetTransactionPreview
import com.example.model.Transaction
import com.example.model.TransactionNature
import com.example.model.TransactionResetScope
import com.example.model.TransactionType
import org.json.JSONArray
import org.json.JSONObject

object TransactionResetHelper {

    fun buildPreview(
        transactions: List<Transaction>,
        scope: TransactionResetScope,
        referenceDay: Long
    ): ResetTransactionPreview {
        val (bounds, periodLabel) = when (scope) {
            TransactionResetScope.DAY ->
                (referenceDay to referenceDay) to "Hari Ini (${DateUtils.formatShortDate(referenceDay)})"
            TransactionResetScope.WEEK -> {
                val b = DateUtils.weekBounds(referenceDay)
                b to "7 Hari Terakhir (${DateUtils.formatDayMonth(b.first)} - ${DateUtils.formatDayMonth(b.second)})"
            }
            TransactionResetScope.MONTH -> {
                val b = DateUtils.monthBounds(referenceDay)
                b to "Bulan ${DateUtils.formatMonthYear(referenceDay)}"
            }
            TransactionResetScope.YEAR -> {
                val b = DateUtils.yearBounds(referenceDay)
                b to "Tahun ${DateUtils.getYear(referenceDay)}"
            }
            TransactionResetScope.ALL ->
                null to "Semua Transaksi Tersimpan"
        }

        val matching = if (bounds == null) {
            transactions
        } else {
            transactions.filter { it.dateEpochDay in bounds.first..bounds.second }
        }.sortedByDescending { it.dateEpochDay }

        return ResetTransactionPreview(
            scope = scope,
            periodLabel = periodLabel,
            transactionCount = matching.size,
            totalNominalRupiah = matching.sumOf { it.amountRupiah },
            matchingTransactions = matching
        )
    }

    fun encodeTransactionsSnapshot(transactions: List<Transaction>): String {
        val array = JSONArray()
        transactions.forEach { tx ->
            val obj = JSONObject().apply {
                put("id", tx.id)
                put("type", tx.type.name)
                put("amountRupiah", tx.amountRupiah)
                put("categoryId", tx.categoryId)
                put("accountId", tx.accountId)
                put("dateEpochDay", tx.dateEpochDay)
                put("note", tx.note)
                put("isRecurring", tx.isRecurring)
                if (tx.recurrenceFrequency != null) put("recurrenceFrequency", tx.recurrenceFrequency.name)
                if (tx.nextDueEpochDay != null) put("nextDueEpochDay", tx.nextDueEpochDay)
                put("isDemoData", tx.isDemoData)
                put("nature", tx.nature.name)
                if (tx.linkedDebtId != null) put("linkedDebtId", tx.linkedDebtId)
                if (tx.linkedGoalId != null) put("linkedGoalId", tx.linkedGoalId)
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun decodeTransactionsSnapshot(json: String): List<Transaction> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val type = runCatching {
                        TransactionType.valueOf(obj.optString("type", TransactionType.EXPENSE.name))
                    }.getOrDefault(TransactionType.EXPENSE)
                    val freq = obj.optString("recurrenceFrequency", "")
                        .takeIf { it.isNotBlank() }
                        ?.let { runCatching { RecurrenceFrequency.valueOf(it) }.getOrNull() }
                    val nextDue = if (obj.has("nextDueEpochDay") && !obj.isNull("nextDueEpochDay")) {
                        obj.optLong("nextDueEpochDay")
                    } else null
                    val nature = runCatching {
                        TransactionNature.valueOf(obj.optString("nature", TransactionNature.STANDARD.name))
                    }.getOrDefault(TransactionNature.STANDARD)
                    val linkedDebtId = obj.optString("linkedDebtId", "").takeIf { it.isNotBlank() }
                    val linkedGoalId = obj.optString("linkedGoalId", "").takeIf { it.isNotBlank() }
                    val id = obj.optString("id", "").trim()
                    val amount = obj.optLong("amountRupiah", 0L)
                    if (id.isNotBlank() && amount > 0L) {
                        add(
                            Transaction(
                                id = id,
                                type = type,
                                amountRupiah = amount,
                                categoryId = obj.optString("categoryId", "cat_groceries"),
                                accountId = obj.optString("accountId", "acc_cash"),
                                dateEpochDay = obj.optLong("dateEpochDay", DateUtils.todayEpochDay()),
                                note = obj.optString("note", ""),
                                isRecurring = obj.optBoolean("isRecurring", false),
                                recurrenceFrequency = freq,
                                nextDueEpochDay = nextDue,
                                isDemoData = obj.optBoolean("isDemoData", false),
                                nature = nature,
                                linkedDebtId = linkedDebtId,
                                linkedGoalId = linkedGoalId
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}
