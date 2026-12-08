package com.example.viewmodel

import com.example.backup.BackupManager
import com.example.calculation.DateUtils
import com.example.calculation.RupiahFormatter
import com.example.data.local.SyncEntityType
import com.example.data.local.SyncMetadataEntity
import com.example.data.local.SyncRecordStatus
import com.example.model.AssetItem
import com.example.model.BudgetItem
import com.example.model.Category
import com.example.model.DebtItem
import com.example.model.DebtPayment
import com.example.model.GoalContribution
import com.example.model.GoalItem
import com.example.model.LocalDataMergeSummary
import com.example.model.ShoppingItem
import com.example.model.SyncConflictItem
import com.example.model.SyncEntityStatusItem
import com.example.model.SyncStateStatus
import com.example.model.Transaction
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import java.io.IOException

sealed class ConflictPayloadPair {
    abstract val conflictItem: SyncConflictItem

    data class TxPair(
        val local: Transaction,
        val cloud: Transaction,
        override val conflictItem: SyncConflictItem
    ) : ConflictPayloadPair()

    data class BudgetPair(
        val local: BudgetItem,
        val cloud: BudgetItem,
        override val conflictItem: SyncConflictItem
    ) : ConflictPayloadPair()

    data class DebtPair(
        val local: DebtItem,
        val cloud: DebtItem,
        override val conflictItem: SyncConflictItem
    ) : ConflictPayloadPair()

    data class GoalPair(
        val local: GoalItem,
        val cloud: GoalItem,
        override val conflictItem: SyncConflictItem
    ) : ConflictPayloadPair()

    data class ShoppingPair(
        val local: ShoppingItem,
        val cloud: ShoppingItem,
        override val conflictItem: SyncConflictItem
    ) : ConflictPayloadPair()
}

data class LocalDataSnapshot(
    val transactions: List<Transaction> = emptyList(),
    val budgets: List<BudgetItem> = emptyList(),
    val debts: List<DebtItem> = emptyList(),
    val debtPayments: List<DebtPayment> = emptyList(),
    val goals: List<GoalItem> = emptyList(),
    val goalContributions: List<GoalContribution> = emptyList(),
    val shoppingItems: List<ShoppingItem> = emptyList(),
    val assets: List<AssetItem> = emptyList()
)

object OfflineSyncHelper {

    fun isOwnedByLocalOrLegacy(
        entityType: String,
        entityId: String,
        syncMap: Map<String, SyncMetadataEntity>
    ): Boolean {
        val meta = syncMap[SyncMetadataEntity.key(entityType, entityId)] ?: return true
        return meta.ownerProfileId == "local" && meta.syncStatus == SyncRecordStatus.LOCAL_ONLY
    }

    fun computePendingLocalMergeSummary(
        localData: LocalDataSnapshot,
        syncMetadataList: List<SyncMetadataEntity>
    ): LocalDataMergeSummary {
        val syncMap = syncMetadataList.associateBy { it.entityKey }
        val localTxCount = localData.transactions.count {
            !it.isDemoData && isOwnedByLocalOrLegacy(SyncEntityType.TRANSACTION, it.id, syncMap)
        }
        val localBudgetCount = localData.budgets.count {
            !it.isDemoData && isOwnedByLocalOrLegacy(SyncEntityType.BUDGET, it.id, syncMap)
        }
        val localDebtCount = localData.debts.count {
            !it.isDemoData && isOwnedByLocalOrLegacy(SyncEntityType.DEBT, it.id, syncMap)
        }
        val localGoalCount = localData.goals.count {
            !it.isDemoData && isOwnedByLocalOrLegacy(SyncEntityType.GOAL, it.id, syncMap)
        }
        val localShopCount = localData.shoppingItems.count {
            !it.isDemoData && isOwnedByLocalOrLegacy(SyncEntityType.SHOPPING_ITEM, it.id, syncMap)
        }
        val localAssetCount = localData.assets.count { !it.isDemoData }
        return LocalDataMergeSummary(
            transactionCount = localTxCount,
            budgetCount = localBudgetCount,
            debtCount = localDebtCount,
            goalCount = localGoalCount,
            shoppingCount = localShopCount,
            assetCount = localAssetCount
        )
    }

    fun areTransactionsContentEqual(a: Transaction, b: Transaction): Boolean {
        return a.type == b.type &&
            a.amountRupiah == b.amountRupiah &&
            a.categoryId == b.categoryId &&
            a.accountId == b.accountId &&
            a.dateEpochDay == b.dateEpochDay &&
            a.note.trim() == b.note.trim() &&
            a.isRecurring == b.isRecurring
    }

    fun areBudgetsContentEqual(a: BudgetItem, b: BudgetItem): Boolean {
        return a.categoryId == b.categoryId && a.limitRupiah == b.limitRupiah
    }

    fun areDebtsContentEqual(a: DebtItem, b: DebtItem): Boolean {
        return a.kind == b.kind &&
            a.partyName.trim() == b.partyName.trim() &&
            a.initialPrincipalRupiah == b.initialPrincipalRupiah &&
            a.dueDateEpochDay == b.dueDateEpochDay &&
            a.scheduleLabel.trim() == b.scheduleLabel.trim()
    }

    fun areGoalsContentEqual(a: GoalItem, b: GoalItem): Boolean {
        return a.title.trim() == b.title.trim() &&
            a.targetRupiah == b.targetRupiah &&
            a.targetDateEpochDay == b.targetDateEpochDay
    }

    fun areShoppingContentEqual(a: ShoppingItem, b: ShoppingItem): Boolean {
        return a.name.trim() == b.name.trim() &&
            a.estimatedPriceRupiah == b.estimatedPriceRupiah &&
            a.isPurchased == b.isPurchased &&
            a.period == b.period
    }

    fun buildTransactionConflict(local: Transaction, cloud: Transaction): ConflictPayloadPair.TxPair {
        val localDesc = "${local.type.label} ${RupiahFormatter.format(local.amountRupiah)} • ${DateUtils.formatShortDate(local.dateEpochDay)} • ${local.note.ifBlank { "Tanpa catatan" }}"
        val cloudDesc = "${cloud.type.label} ${RupiahFormatter.format(cloud.amountRupiah)} • ${DateUtils.formatShortDate(cloud.dateEpochDay)} • ${cloud.note.ifBlank { "Tanpa catatan" }}"
        return ConflictPayloadPair.TxPair(
            local = local,
            cloud = cloud,
            conflictItem = SyncConflictItem(
                entityType = SyncEntityType.TRANSACTION,
                entityId = local.id,
                title = "Transaksi (${local.id.take(10)})",
                localSummary = localDesc,
                cloudSummary = cloudDesc,
                entityTypeLabel = "Transaksi"
            )
        )
    }

    fun buildBudgetConflict(local: BudgetItem, cloud: BudgetItem): ConflictPayloadPair.BudgetPair {
        return ConflictPayloadPair.BudgetPair(
            local = local,
            cloud = cloud,
            conflictItem = SyncConflictItem(
                entityType = SyncEntityType.BUDGET,
                entityId = local.id,
                title = "Anggaran Kategori ${local.categoryId}",
                localSummary = "Batas rencana lokal: ${RupiahFormatter.format(local.limitRupiah)}",
                cloudSummary = "Batas rencana online: ${RupiahFormatter.format(cloud.limitRupiah)}",
                entityTypeLabel = "Anggaran"
            )
        )
    }

    fun buildDebtConflict(local: DebtItem, cloud: DebtItem): ConflictPayloadPair.DebtPair {
        return ConflictPayloadPair.DebtPair(
            local = local,
            cloud = cloud,
            conflictItem = SyncConflictItem(
                entityType = SyncEntityType.DEBT,
                entityId = local.id,
                title = "${local.kind.label}: ${local.partyName}",
                localSummary = "Lokal: ${RupiahFormatter.format(local.initialPrincipalRupiah)} (${local.scheduleLabel})",
                cloudSummary = "Online: ${RupiahFormatter.format(cloud.initialPrincipalRupiah)} (${cloud.scheduleLabel})",
                entityTypeLabel = "Utang/Piutang"
            )
        )
    }

    fun buildGoalConflict(local: GoalItem, cloud: GoalItem): ConflictPayloadPair.GoalPair {
        return ConflictPayloadPair.GoalPair(
            local = local,
            cloud = cloud,
            conflictItem = SyncConflictItem(
                entityType = SyncEntityType.GOAL,
                entityId = local.id,
                title = "Target: ${local.title}",
                localSummary = "Sasaran lokal: ${RupiahFormatter.format(local.targetRupiah)}",
                cloudSummary = "Sasaran online: ${RupiahFormatter.format(cloud.targetRupiah)}",
                entityTypeLabel = "Target Dana"
            )
        )
    }

    fun buildShoppingConflict(local: ShoppingItem, cloud: ShoppingItem): ConflictPayloadPair.ShoppingPair {
        return ConflictPayloadPair.ShoppingPair(
            local = local,
            cloud = cloud,
            conflictItem = SyncConflictItem(
                entityType = SyncEntityType.SHOPPING_ITEM,
                entityId = local.id,
                title = "Belanja: ${local.name}",
                localSummary = "Lokal: ${RupiahFormatter.format(local.estimatedPriceRupiah)} • ${if (local.isPurchased) "Sudah dibeli" else "Belum dibeli"}",
                cloudSummary = "Online: ${RupiahFormatter.format(cloud.estimatedPriceRupiah)} • ${if (cloud.isPurchased) "Sudah dibeli" else "Belum dibeli"}",
                entityTypeLabel = "Daftar Belanja"
            )
        )
    }

    fun hasTransactionFingerprintMatch(tx: Transaction, existing: List<Transaction>): Boolean {
        val fp = BackupManager.transactionFingerprint(tx)
        return existing.any { it.id == tx.id || BackupManager.transactionFingerprint(it) == fp }
    }

    /**
     * Converts exceptions into safe, non-sensitive Indonesian explanations without exposing
     * tokens, credentials, UIDs, or internal filesystem paths.
     */
    fun sanitizeSyncFailureReason(error: Throwable?): String {
        if (error == null) return "Sinkronisasi tertunda. Periksa koneksi lalu coba lagi."
        val firestoreErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        val hasNetworkCause = generateSequence(error) { it.cause }
            .any { it is IOException || it is FirebaseNetworkException }
        if (hasNetworkCause) {
            return "Koneksi internet terputus saat mengirim perubahan ke server."
        }
        return when (firestoreErr?.code) {
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Layanan cloud sedang tidak terjangkau atau internet terputus."
            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "Sesi akun perlu masuk ulang agar perubahan dapat disinkronkan."
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Akses cloud ditolak oleh aturan kepemilikan data."
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "Waktu koneksi ke cloud habis. Coba sinkronkan ulang."
            FirebaseFirestoreException.Code.ABORTED,
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
                "Server sedang sibuk. Data aman di perangkat, silakan coba lagi."
            else -> "Gagal mengirim data ke server. Catatan tetap tersimpan aman di perangkat."
        }
    }

    /**
     * Determines honest overall sync state.
     * NEVER reports SYNCED if any item is pending, failed, or conflicted, or if offline/unverified.
     */
    fun resolveOverallSyncStatus(
        isDemoMode: Boolean,
        isOfflineMode: Boolean,
        isDeviceOnline: Boolean,
        hasCompletedInitialCloudCheck: Boolean,
        syncedCount: Int,
        pendingCount: Int,
        failedCount: Int,
        deviceOnlyCount: Int,
        conflictCount: Int
    ): SyncStateStatus {
        return when {
            isDemoMode -> SyncStateStatus.DEMO
            conflictCount > 0 -> SyncStateStatus.CONFLICT
            failedCount > 0 -> SyncStateStatus.FAILED
            pendingCount > 0 -> SyncStateStatus.PENDING_SYNC
            isOfflineMode -> SyncStateStatus.DEVICE_ONLY
            !isDeviceOnline || !hasCompletedInitialCloudCheck -> SyncStateStatus.UNCERTAIN
            syncedCount == 0 && deviceOnlyCount > 0 -> SyncStateStatus.DEVICE_ONLY
            else -> SyncStateStatus.SYNCED
        }
    }

    fun buildSyncStatusItems(
        transactions: List<Transaction>,
        budgets: List<BudgetItem>,
        debts: List<DebtItem>,
        debtPayments: List<DebtPayment>,
        goals: List<GoalItem>,
        goalContributions: List<GoalContribution>,
        shoppingItems: List<ShoppingItem>,
        assets: List<AssetItem>,
        categories: List<Category>,
        syncMetadataList: List<SyncMetadataEntity>,
        currentProfileId: String,
        isOfflineMode: Boolean,
        isDemoMode: Boolean,
        conflicts: Map<String, ConflictPayloadPair>,
        failureReasons: Map<String, String>
    ): List<SyncEntityStatusItem> {
        if (isDemoMode) return emptyList()
        val syncMap = syncMetadataList.associateBy { it.entityKey }
        val categoryNames = categories.associate { it.id to it.name }
        val items = mutableListOf<SyncEntityStatusItem>()

        fun resolveRecordStatus(
            entityType: String,
            entityId: String
        ): Triple<SyncStateStatus, SyncMetadataEntity?, String?> {
            val key = SyncMetadataEntity.key(entityType, entityId)
            val meta = syncMap[key]
            val failReason = failureReasons[key]
            val hasConflict = conflicts.containsKey(key) || meta?.syncStatus == SyncRecordStatus.CONFLICT
            val status = when {
                hasConflict -> SyncStateStatus.CONFLICT
                isOfflineMode -> SyncStateStatus.DEVICE_ONLY
                meta == null -> SyncStateStatus.DEVICE_ONLY
                meta.ownerProfileId != currentProfileId -> SyncStateStatus.DEVICE_ONLY
                meta.syncStatus == SyncRecordStatus.FAILED -> SyncStateStatus.FAILED
                meta.syncStatus == SyncRecordStatus.PENDING_DELETE ->
                    if (failReason != null) SyncStateStatus.FAILED else SyncStateStatus.PENDING_SYNC
                meta.syncStatus == SyncRecordStatus.PENDING_SYNC -> SyncStateStatus.PENDING_SYNC
                meta.syncStatus == SyncRecordStatus.LOCAL_ONLY -> SyncStateStatus.DEVICE_ONLY
                meta.syncStatus == SyncRecordStatus.SYNCED -> SyncStateStatus.SYNCED
                else -> SyncStateStatus.UNCERTAIN
            }
            val effectiveReason = when (status) {
                SyncStateStatus.FAILED -> failReason ?: "Gagal disinkronkan ke cloud. Ketuk Coba Lagi."
                SyncStateStatus.CONFLICT -> "Versi perangkat dan online berbeda. Perlu penyesuaian Anda."
                else -> null
            }
            return Triple(status, meta, effectiveReason)
        }

        transactions.filterNot { it.isDemoData }.forEach { tx ->
            val (status, meta, reason) = resolveRecordStatus(SyncEntityType.TRANSACTION, tx.id)
            val catName = categoryNames[tx.categoryId] ?: "Transaksi"
            items += SyncEntityStatusItem(
                entityKey = SyncMetadataEntity.key(SyncEntityType.TRANSACTION, tx.id),
                entityType = SyncEntityType.TRANSACTION,
                entityTypeLabel = "Transaksi",
                entityId = tx.id,
                title = "$catName • ${RupiahFormatter.format(tx.amountRupiah)}",
                subtitle = "${DateUtils.formatShortDate(tx.dateEpochDay)}${if (tx.note.isNotBlank()) " • ${tx.note}" else ""}",
                status = status,
                failureReason = reason,
                updatedAtMillis = meta?.updatedAtMillis ?: 0L,
                lastSyncedAtMillis = meta?.lastSyncedAtMillis,
                canRetry = !isOfflineMode && (status == SyncStateStatus.FAILED || status == SyncStateStatus.PENDING_SYNC)
            )
        }

        budgets.filterNot { it.isDemoData }.forEach { b ->
            val (status, meta, reason) = resolveRecordStatus(SyncEntityType.BUDGET, b.id)
            val catName = categoryNames[b.categoryId] ?: b.categoryId
            items += SyncEntityStatusItem(
                entityKey = SyncMetadataEntity.key(SyncEntityType.BUDGET, b.id),
                entityType = SyncEntityType.BUDGET,
                entityTypeLabel = "Anggaran",
                entityId = b.id,
                title = "Anggaran $catName",
                subtitle = "Batas ${RupiahFormatter.format(b.limitRupiah)}",
                status = status,
                failureReason = reason,
                updatedAtMillis = meta?.updatedAtMillis ?: 0L,
                lastSyncedAtMillis = meta?.lastSyncedAtMillis,
                canRetry = !isOfflineMode && (status == SyncStateStatus.FAILED || status == SyncStateStatus.PENDING_SYNC)
            )
        }

        debts.filterNot { it.isDemoData }.forEach { d ->
            val (status, meta, reason) = resolveRecordStatus(SyncEntityType.DEBT, d.id)
            items += SyncEntityStatusItem(
                entityKey = SyncMetadataEntity.key(SyncEntityType.DEBT, d.id),
                entityType = SyncEntityType.DEBT,
                entityTypeLabel = d.kind.label,
                entityId = d.id,
                title = d.partyName,
                subtitle = "Pokok ${RupiahFormatter.format(d.initialPrincipalRupiah)}",
                status = status,
                failureReason = reason,
                updatedAtMillis = meta?.updatedAtMillis ?: 0L,
                lastSyncedAtMillis = meta?.lastSyncedAtMillis,
                canRetry = !isOfflineMode && (status == SyncStateStatus.FAILED || status == SyncStateStatus.PENDING_SYNC)
            )
        }

        debtPayments.filterNot { it.isDemoData }.forEach { p ->
            val (status, meta, reason) = resolveRecordStatus(SyncEntityType.DEBT_PAYMENT, p.id)
            items += SyncEntityStatusItem(
                entityKey = SyncMetadataEntity.key(SyncEntityType.DEBT_PAYMENT, p.id),
                entityType = SyncEntityType.DEBT_PAYMENT,
                entityTypeLabel = "Pembayaran Utang",
                entityId = p.id,
                title = "Bayar ${RupiahFormatter.format(p.amountRupiah)}",
                subtitle = DateUtils.formatShortDate(p.paidDateEpochDay),
                status = status,
                failureReason = reason,
                updatedAtMillis = meta?.updatedAtMillis ?: 0L,
                lastSyncedAtMillis = meta?.lastSyncedAtMillis,
                canRetry = !isOfflineMode && (status == SyncStateStatus.FAILED || status == SyncStateStatus.PENDING_SYNC)
            )
        }

        goals.filterNot { it.isDemoData }.forEach { g ->
            val (status, meta, reason) = resolveRecordStatus(SyncEntityType.GOAL, g.id)
            items += SyncEntityStatusItem(
                entityKey = SyncMetadataEntity.key(SyncEntityType.GOAL, g.id),
                entityType = SyncEntityType.GOAL,
                entityTypeLabel = "Target Dana",
                entityId = g.id,
                title = g.title,
                subtitle = "Sasaran ${RupiahFormatter.format(g.targetRupiah)}",
                status = status,
                failureReason = reason,
                updatedAtMillis = meta?.updatedAtMillis ?: 0L,
                lastSyncedAtMillis = meta?.lastSyncedAtMillis,
                canRetry = !isOfflineMode && (status == SyncStateStatus.FAILED || status == SyncStateStatus.PENDING_SYNC)
            )
        }

        goalContributions.filterNot { it.isDemoData }.forEach { gc ->
            val (status, meta, reason) = resolveRecordStatus(SyncEntityType.GOAL_CONTRIBUTION, gc.id)
            items += SyncEntityStatusItem(
                entityKey = SyncMetadataEntity.key(SyncEntityType.GOAL_CONTRIBUTION, gc.id),
                entityType = SyncEntityType.GOAL_CONTRIBUTION,
                entityTypeLabel = "Setoran Target",
                entityId = gc.id,
                title = "Setor ${RupiahFormatter.format(gc.amountRupiah)}",
                subtitle = DateUtils.formatShortDate(gc.dateEpochDay),
                status = status,
                failureReason = reason,
                updatedAtMillis = meta?.updatedAtMillis ?: 0L,
                lastSyncedAtMillis = meta?.lastSyncedAtMillis,
                canRetry = !isOfflineMode && (status == SyncStateStatus.FAILED || status == SyncStateStatus.PENDING_SYNC)
            )
        }

        shoppingItems.filterNot { it.isDemoData }.forEach { s ->
            val (status, meta, reason) = resolveRecordStatus(SyncEntityType.SHOPPING_ITEM, s.id)
            items += SyncEntityStatusItem(
                entityKey = SyncMetadataEntity.key(SyncEntityType.SHOPPING_ITEM, s.id),
                entityType = SyncEntityType.SHOPPING_ITEM,
                entityTypeLabel = "Daftar Belanja",
                entityId = s.id,
                title = s.name,
                subtitle = "${s.quantityLabel} • ${RupiahFormatter.format(s.estimatedPriceRupiah)}",
                status = status,
                failureReason = reason,
                updatedAtMillis = meta?.updatedAtMillis ?: 0L,
                lastSyncedAtMillis = meta?.lastSyncedAtMillis,
                canRetry = !isOfflineMode && (status == SyncStateStatus.FAILED || status == SyncStateStatus.PENDING_SYNC)
            )
        }

        // Queued / failed deletions not visible in active lists
        if (!isOfflineMode) {
            syncMetadataList
                .filter { it.ownerProfileId == currentProfileId && it.syncStatus == SyncRecordStatus.PENDING_DELETE }
                .forEach { meta ->
                    val reason = failureReasons[meta.entityKey]
                    val status = if (reason != null) SyncStateStatus.FAILED else SyncStateStatus.PENDING_SYNC
                    items += SyncEntityStatusItem(
                        entityKey = meta.entityKey,
                        entityType = meta.entityType,
                        entityTypeLabel = "Penghapusan ${entityTypeHumanLabel(meta.entityType)}",
                        entityId = meta.entityId,
                        title = "Menghapus ${entityTypeHumanLabel(meta.entityType)}",
                        subtitle = "ID ${meta.entityId.take(10)}",
                        status = status,
                        failureReason = reason ?: "Menunggu penghapusan disinkronkan ke server.",
                        updatedAtMillis = meta.updatedAtMillis,
                        lastSyncedAtMillis = meta.lastSyncedAtMillis,
                        canRetry = true
                    )
                }
        }

        // Assets & custom categories are explicitly device-local only
        assets.filterNot { it.isDemoData }.forEach { asset ->
            items += SyncEntityStatusItem(
                entityKey = "ASSET:${asset.id}",
                entityType = "ASSET",
                entityTypeLabel = "Aset",
                entityId = asset.id,
                title = asset.name,
                subtitle = "Estimasi ${RupiahFormatter.format(asset.currentEstimatedValueRupiah)} • Disimpan lokal",
                status = SyncStateStatus.DEVICE_ONLY,
                canRetry = false
            )
        }

        val priorityOrder = mapOf(
            SyncStateStatus.CONFLICT to 0,
            SyncStateStatus.FAILED to 1,
            SyncStateStatus.PENDING_SYNC to 2,
            SyncStateStatus.UNCERTAIN to 3,
            SyncStateStatus.DEVICE_ONLY to 4,
            SyncStateStatus.SYNCED to 5,
            SyncStateStatus.DEMO to 6
        )
        return items.sortedWith(
            compareBy<SyncEntityStatusItem> { priorityOrder[it.status] ?: 99 }
                .thenByDescending { it.updatedAtMillis }
        )
    }

    private fun entityTypeHumanLabel(entityType: String): String = when (entityType) {
        SyncEntityType.TRANSACTION -> "Transaksi"
        SyncEntityType.BUDGET -> "Anggaran"
        SyncEntityType.DEBT -> "Utang/Piutang"
        SyncEntityType.DEBT_PAYMENT -> "Pembayaran Utang"
        SyncEntityType.GOAL -> "Target Dana"
        SyncEntityType.GOAL_CONTRIBUTION -> "Setoran Target"
        SyncEntityType.SHOPPING_ITEM -> "Daftar Belanja"
        else -> "Catatan"
    }
}
