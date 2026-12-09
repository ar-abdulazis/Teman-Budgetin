package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.RecurrenceFrequency
import com.example.model.Transaction
import com.example.model.TransactionType

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: String,
    val amountRupiah: Long,
    val categoryId: String,
    val accountId: String,
    val dateEpochDay: Long,
    val note: String,
    val isRecurring: Boolean,
    val recurrenceFrequency: String?,
    val nextDueEpochDay: Long?,
    val createdAtMillis: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "UNALLOCATED")
    val walletAllocationStatus: String = WalletAllocationStatus.ALLOCATED
) {
    fun toDomain(): Transaction = Transaction(
        id = id,
        type = runCatching { TransactionType.valueOf(type) }.getOrDefault(TransactionType.EXPENSE),
        amountRupiah = amountRupiah,
        categoryId = categoryId,
        accountId = accountId,
        dateEpochDay = dateEpochDay,
        note = note,
        isRecurring = isRecurring,
        recurrenceFrequency = recurrenceFrequency?.let {
            runCatching { RecurrenceFrequency.valueOf(it) }.getOrNull()
        },
        nextDueEpochDay = nextDueEpochDay,
        isDemoData = false,
        isWalletAllocated = walletAllocationStatus == WalletAllocationStatus.ALLOCATED &&
            accountId.isNotBlank() &&
            accountId != "unallocated"
    )

    companion object {
        fun fromDomain(tx: Transaction): TransactionEntity = TransactionEntity(
            id = tx.id,
            type = tx.type.name,
            amountRupiah = tx.amountRupiah,
            categoryId = tx.categoryId,
            accountId = tx.accountId,
            dateEpochDay = tx.dateEpochDay,
            note = tx.note,
            isRecurring = tx.isRecurring,
            recurrenceFrequency = tx.recurrenceFrequency?.name,
            nextDueEpochDay = tx.nextDueEpochDay,
            walletAllocationStatus = if (tx.isWalletAllocated && tx.accountId.isNotBlank() && tx.accountId != "unallocated") {
                WalletAllocationStatus.ALLOCATED
            } else {
                WalletAllocationStatus.UNALLOCATED
            }
        )
    }
}
