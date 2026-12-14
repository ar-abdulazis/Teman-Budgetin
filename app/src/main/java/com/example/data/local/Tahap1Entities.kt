package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.AssetItem
import com.example.model.Category
import com.example.model.CategoryClassification
import com.example.model.CategoryIncomeRole
import com.example.model.DebtPriority
import com.example.model.ResetLogItem
import com.example.model.TransactionNature
import com.example.model.TransactionResetScope
import com.example.model.TransactionType

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,
    val colorHex: Long,
    val iconKey: String,
    val isArchived: Boolean,
    val isBuiltIn: Boolean,
    val incomeRole: String,
    @ColumnInfo(defaultValue = "UNSPECIFIED")
    val classification: String = CategoryClassification.UNSPECIFIED.name
) {
    fun toDomain(): Category = Category(
        id = id,
        name = name,
        type = runCatching { TransactionType.valueOf(type) }.getOrDefault(TransactionType.EXPENSE),
        colorHex = colorHex,
        iconKey = iconKey,
        isArchived = isArchived,
        isBuiltIn = isBuiltIn,
        incomeRole = runCatching { CategoryIncomeRole.valueOf(incomeRole) }
            .getOrDefault(CategoryIncomeRole.REGULAR_INCOME),
        classification = runCatching { CategoryClassification.valueOf(classification) }
            .getOrDefault(CategoryClassification.UNSPECIFIED)
    )

    companion object {
        fun fromDomain(item: Category): CategoryEntity = CategoryEntity(
            id = item.id,
            name = item.name,
            type = item.type.name,
            colorHex = item.colorHex,
            iconKey = item.iconKey,
            isArchived = item.isArchived,
            isBuiltIn = item.isBuiltIn,
            incomeRole = item.incomeRole.name,
            classification = item.classification.name
        )
    }
}

@Entity(tableName = "debt_metadata")
data class DebtMetadataEntity(
    @PrimaryKey val debtId: String,
    val priority: String,
    val monthlyInterestPercent: Double?,
    val latePenaltyRupiah: Long?,
    val minimumPaymentRupiah: Long?,
    val sourceWalletId: String? = null,
    val disbursementTxId: String? = null
) {
    fun toPriority(): DebtPriority = runCatching {
        DebtPriority.valueOf(priority)
    }.getOrDefault(DebtPriority.MEDIUM)
}

@Entity(tableName = "transaction_metadata")
data class TransactionMetadataEntity(
    @PrimaryKey val txId: String,
    val nature: String,
    val linkedDebtId: String?,
    val linkedGoalId: String?,
    val linkedTransferId: String? = null
) {
    fun toNature(): TransactionNature = runCatching {
        TransactionNature.valueOf(nature)
    }.getOrDefault(TransactionNature.STANDARD)
}

@Entity(tableName = "assets")
data class AssetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val categoryLabel: String,
    val ownerName: String,
    val purchaseDateEpochDay: Long?,
    val purchasePriceRupiah: Long,
    val currentEstimatedValueRupiah: Long,
    val note: String,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): AssetItem = AssetItem(
        id = id,
        name = name,
        categoryLabel = categoryLabel,
        ownerName = ownerName,
        purchaseDateEpochDay = purchaseDateEpochDay,
        purchasePriceRupiah = purchasePriceRupiah,
        currentEstimatedValueRupiah = currentEstimatedValueRupiah,
        note = note,
        isDemoData = false
    )

    companion object {
        fun fromDomain(item: AssetItem): AssetEntity = AssetEntity(
            id = item.id,
            name = item.name,
            categoryLabel = item.categoryLabel,
            ownerName = item.ownerName,
            purchaseDateEpochDay = item.purchaseDateEpochDay,
            purchasePriceRupiah = item.purchasePriceRupiah,
            currentEstimatedValueRupiah = item.currentEstimatedValueRupiah,
            note = item.note
        )
    }
}

@Entity(tableName = "reset_logs")
data class ResetLogEntity(
    @PrimaryKey val id: String,
    val scope: String,
    val periodLabel: String,
    val deletedCount: Int,
    val totalAmountRupiah: Long,
    val snapshotJson: String,
    val wasUndone: Boolean,
    val isDemoLog: Boolean,
    val createdAtMillis: Long
) {
    fun toDomain(): ResetLogItem = ResetLogItem(
        id = id,
        scope = runCatching { TransactionResetScope.valueOf(scope) }
            .getOrDefault(TransactionResetScope.ALL),
        periodLabel = periodLabel,
        deletedCount = deletedCount,
        totalAmountRupiah = totalAmountRupiah,
        snapshotJson = snapshotJson,
        wasUndone = wasUndone,
        isDemoLog = isDemoLog,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromDomain(item: ResetLogItem): ResetLogEntity = ResetLogEntity(
            id = item.id,
            scope = item.scope.name,
            periodLabel = item.periodLabel,
            deletedCount = item.deletedCount,
            totalAmountRupiah = item.totalAmountRupiah,
            snapshotJson = item.snapshotJson,
            wasUndone = item.wasUndone,
            isDemoLog = item.isDemoLog,
            createdAtMillis = item.createdAtMillis
        )
    }
}
