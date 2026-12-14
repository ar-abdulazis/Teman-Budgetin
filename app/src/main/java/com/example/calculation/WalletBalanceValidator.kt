package com.example.calculation

import com.example.model.InsufficientFundsDetails
import com.example.model.WalletBalanceBlockReason
import com.example.model.WalletBalanceItem

sealed interface OutgoingBalanceCheckResult {
    data object Allowed : OutgoingBalanceCheckResult
    data class InvalidAmount(val message: String) : OutgoingBalanceCheckResult
    data class WalletNotFound(val message: String) : OutgoingBalanceCheckResult
    data class Blocked(val details: InsufficientFundsDetails) : OutgoingBalanceCheckResult
}

object WalletBalanceValidator {

    fun validateOutgoing(
        walletId: String,
        principalRupiah: Long,
        feeRupiah: Long = 0L,
        actionTitle: String,
        walletBalances: List<WalletBalanceItem>,
        editingExistingDebitRupiah: Long = 0L,
        inFlightReservedRupiah: Long = 0L,
        excludedDestinationWalletId: String? = null,
        hasGlobalSyncConflict: Boolean = false
    ): OutgoingBalanceCheckResult {
        if (principalRupiah <= 0L) {
            return OutgoingBalanceCheckResult.InvalidAmount("Nominal transaksi harus lebih dari Rp 0.")
        }
        if (feeRupiah < 0L) {
            return OutgoingBalanceCheckResult.InvalidAmount("Biaya tambahan tidak boleh negatif.")
        }

        val totalRequired = runCatching { Math.addExact(principalRupiah, feeRupiah) }
            .getOrElse {
                return OutgoingBalanceCheckResult.InvalidAmount("Total nominal dan biaya terlalu besar.")
            }

        val targetItem = walletBalances.firstOrNull { it.wallet.id == walletId }
            ?: return OutgoingBalanceCheckResult.WalletNotFound("Dompet sumber tidak ditemukan atau belum dipilih.")

        val activeNonNegativeWallets = walletBalances.filter {
            !it.wallet.isArchived && it.currentBalanceRupiah >= 0L
        }
        val canTransferFunds = activeNonNegativeWallets.count { it.wallet.id != walletId } >= 1 &&
            walletBalances.count { !it.wallet.isArchived } >= 2

        val alternativeWallets = walletBalances.filter { candidate ->
            candidate.wallet.id != walletId &&
                candidate.wallet.id != excludedDestinationWalletId &&
                !candidate.wallet.isArchived &&
                candidate.currentBalanceRupiah >= 0L &&
                !candidate.hasBalanceSyncConflict &&
                candidate.spendableBalanceRupiah >= totalRequired
        }.sortedByDescending { it.spendableBalanceRupiah }

        // Block if unresolved sync conflict makes balance unverified
        if (hasGlobalSyncConflict || targetItem.hasBalanceSyncConflict) {
            return OutgoingBalanceCheckResult.Blocked(
                InsufficientFundsDetails(
                    walletId = targetItem.wallet.id,
                    walletName = targetItem.wallet.name,
                    availableBalanceRupiah = (targetItem.spendableBalanceRupiah - inFlightReservedRupiah)
                        .coerceAtLeast(0L),
                    principalAmountRupiah = principalRupiah,
                    feeAmountRupiah = feeRupiah,
                    totalRequiredRupiah = totalRequired,
                    shortfallRupiah = 0L,
                    actionTitle = actionTitle,
                    alternativeWallets = emptyList(),
                    canTransferFunds = false,
                    blockReason = WalletBalanceBlockReason.SYNC_CONFLICT_UNVERIFIED,
                    conflictMessage = "Ada konflik atau perbedaan sinkronisasi pada dompet ${targetItem.wallet.name}. Tinjau status sinkronisasi terlebih dahulu sebelum mencatat transaksi keluar agar saldo tidak berselisih."
                )
            )
        }

        val effectiveSpendable = (targetItem.spendableBalanceRupiah +
            editingExistingDebitRupiah.coerceAtLeast(0L) -
            inFlightReservedRupiah.coerceAtLeast(0L))

        // Legacy negative balance protection: disallow any new outgoing from a negative wallet
        if (targetItem.currentBalanceRupiah < 0L && effectiveSpendable < totalRequired) {
            val shownAvailable = effectiveSpendable
            val shortfall = (totalRequired - effectiveSpendable.coerceAtLeast(0L)).coerceAtLeast(1L)
            return OutgoingBalanceCheckResult.Blocked(
                InsufficientFundsDetails(
                    walletId = targetItem.wallet.id,
                    walletName = targetItem.wallet.name,
                    availableBalanceRupiah = shownAvailable,
                    principalAmountRupiah = principalRupiah,
                    feeAmountRupiah = feeRupiah,
                    totalRequiredRupiah = totalRequired,
                    shortfallRupiah = shortfall,
                    actionTitle = actionTitle,
                    alternativeWallets = alternativeWallets,
                    canTransferFunds = canTransferFunds,
                    blockReason = WalletBalanceBlockReason.LEGACY_NEGATIVE_BALANCE
                )
            )
        }

        if (targetItem.currentBalanceRupiah < 0L) {
            return OutgoingBalanceCheckResult.Blocked(
                InsufficientFundsDetails(
                    walletId = targetItem.wallet.id,
                    walletName = targetItem.wallet.name,
                    availableBalanceRupiah = targetItem.currentBalanceRupiah,
                    principalAmountRupiah = principalRupiah,
                    feeAmountRupiah = feeRupiah,
                    totalRequiredRupiah = totalRequired,
                    shortfallRupiah = (totalRequired - targetItem.currentBalanceRupiah).coerceAtLeast(1L),
                    actionTitle = actionTitle,
                    alternativeWallets = alternativeWallets,
                    canTransferFunds = canTransferFunds,
                    blockReason = WalletBalanceBlockReason.LEGACY_NEGATIVE_BALANCE
                )
            )
        }

        if (effectiveSpendable <= 0L || effectiveSpendable < totalRequired) {
            val safeAvailable = effectiveSpendable.coerceAtLeast(0L)
            val shortfall = (totalRequired - safeAvailable).coerceAtLeast(1L)
            return OutgoingBalanceCheckResult.Blocked(
                InsufficientFundsDetails(
                    walletId = targetItem.wallet.id,
                    walletName = targetItem.wallet.name,
                    availableBalanceRupiah = safeAvailable,
                    principalAmountRupiah = principalRupiah,
                    feeAmountRupiah = feeRupiah,
                    totalRequiredRupiah = totalRequired,
                    shortfallRupiah = shortfall,
                    actionTitle = actionTitle,
                    alternativeWallets = alternativeWallets,
                    canTransferFunds = canTransferFunds,
                    blockReason = WalletBalanceBlockReason.INSUFFICIENT_FUNDS
                )
            )
        }

        return OutgoingBalanceCheckResult.Allowed
    }
}
