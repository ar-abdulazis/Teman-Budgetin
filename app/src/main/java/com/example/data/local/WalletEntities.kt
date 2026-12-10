package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.Wallet
import com.example.model.WalletTransfer
import com.example.model.WalletType

object WalletAllocationStatus {
    const val ALLOCATED = "ALLOCATED"
    const val UNALLOCATED = "UNALLOCATED"
}

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey val id: String,
    val name: String,
    val walletType: String,
    val initialBalanceRupiah: Long,
    val initialBalanceDateEpochDay: Long,
    val ownerName: String,
    val note: String,
    val isArchived: Boolean,
    val isBuiltIn: Boolean,
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val lastActualBalanceRupiah: Long? = null,
    val lastReconciledEpochDay: Long? = null,
    val lastReconciledAtMillis: Long? = null
) {
    fun toDomain(): Wallet = Wallet(
        id = id,
        name = name,
        walletType = runCatching { WalletType.valueOf(walletType) }.getOrDefault(WalletType.CUSTOM),
        initialBalanceRupiah = initialBalanceRupiah,
        initialBalanceDateEpochDay = initialBalanceDateEpochDay,
        ownerName = ownerName,
        note = note,
        isArchived = isArchived,
        isBuiltIn = isBuiltIn,
        isDemoData = false,
        lastActualBalanceRupiah = lastActualBalanceRupiah,
        lastReconciledEpochDay = lastReconciledEpochDay,
        lastReconciledAtMillis = lastReconciledAtMillis
    )

    companion object {
        fun fromDomain(wallet: Wallet): WalletEntity = WalletEntity(
            id = wallet.id,
            name = wallet.name,
            walletType = wallet.walletType.name,
            initialBalanceRupiah = wallet.initialBalanceRupiah,
            initialBalanceDateEpochDay = wallet.initialBalanceDateEpochDay,
            ownerName = wallet.ownerName,
            note = wallet.note,
            isArchived = wallet.isArchived,
            isBuiltIn = wallet.isBuiltIn,
            lastActualBalanceRupiah = wallet.lastActualBalanceRupiah,
            lastReconciledEpochDay = wallet.lastReconciledEpochDay,
            lastReconciledAtMillis = wallet.lastReconciledAtMillis
        )
    }
}

@Entity(tableName = "wallet_transfers")
data class WalletTransferEntity(
    @PrimaryKey val id: String,
    val fromWalletId: String,
    val toWalletId: String,
    val amountRupiah: Long,
    val dateEpochDay: Long,
    val note: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0")
    val feeRupiah: Long = 0L,
    val feeTransactionId: String? = null,
    val linkedGoalId: String? = null
) {
    fun toDomain(): WalletTransfer = WalletTransfer(
        id = id,
        fromWalletId = fromWalletId,
        toWalletId = toWalletId,
        amountRupiah = amountRupiah,
        dateEpochDay = dateEpochDay,
        note = note,
        isDemoData = false,
        createdAtMillis = createdAtMillis,
        feeRupiah = feeRupiah,
        feeTransactionId = feeTransactionId,
        linkedGoalId = linkedGoalId
    )

    companion object {
        fun fromDomain(transfer: WalletTransfer): WalletTransferEntity = WalletTransferEntity(
            id = transfer.id,
            fromWalletId = transfer.fromWalletId,
            toWalletId = transfer.toWalletId,
            amountRupiah = transfer.amountRupiah,
            dateEpochDay = transfer.dateEpochDay,
            note = transfer.note,
            createdAtMillis = transfer.createdAtMillis,
            feeRupiah = transfer.feeRupiah,
            feeTransactionId = transfer.feeTransactionId,
            linkedGoalId = transfer.linkedGoalId
        )
    }
}
