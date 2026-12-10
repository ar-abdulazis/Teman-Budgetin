package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.calculation.DateUtils
import com.example.model.DebtItem
import com.example.model.DebtKind
import com.example.model.DebtPayment
import com.example.model.GoalContribution
import com.example.model.GoalItem
import com.example.model.ShoppingItem
import com.example.model.ShoppingPeriod

@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val partyName: String,
    val initialPrincipalRupiah: Long,
    val dueDateEpochDay: Long?,
    val scheduleLabel: String,
    val note: String
) {
    fun toDomain(): DebtItem = DebtItem(
        id = id,
        kind = runCatching { DebtKind.valueOf(kind) }.getOrDefault(DebtKind.DEBT),
        partyName = partyName,
        initialPrincipalRupiah = initialPrincipalRupiah,
        dueDateEpochDay = dueDateEpochDay,
        scheduleLabel = scheduleLabel,
        note = note,
        isDemoData = false
    )

    companion object {
        fun fromDomain(item: DebtItem): DebtEntity = DebtEntity(
            id = item.id,
            kind = item.kind.name,
            partyName = item.partyName,
            initialPrincipalRupiah = item.initialPrincipalRupiah,
            dueDateEpochDay = item.dueDateEpochDay,
            scheduleLabel = item.scheduleLabel,
            note = item.note
        )
    }
}

@Entity(tableName = "debt_payments")
data class DebtPaymentEntity(
    @PrimaryKey val id: String,
    val debtId: String,
    val amountRupiah: Long,
    val paidDateEpochDay: Long,
    val note: String,
    @androidx.room.ColumnInfo(defaultValue = "0")
    val interestOrFeeRupiah: Long = 0L,
    val walletId: String? = null
) {
    fun toDomain(): DebtPayment = DebtPayment(
        id = id,
        debtId = debtId,
        amountRupiah = amountRupiah,
        paidDateEpochDay = paidDateEpochDay,
        note = note,
        isDemoData = false,
        interestOrFeeRupiah = interestOrFeeRupiah,
        walletId = walletId
    )

    companion object {
        fun fromDomain(item: DebtPayment): DebtPaymentEntity = DebtPaymentEntity(
            id = item.id,
            debtId = item.debtId,
            amountRupiah = item.amountRupiah,
            paidDateEpochDay = item.paidDateEpochDay,
            note = item.note,
            interestOrFeeRupiah = item.interestOrFeeRupiah,
            walletId = item.walletId
        )
    }
}

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val categoryLabel: String,
    val targetRupiah: Long,
    val targetDateEpochDay: Long?
) {
    fun toDomain(): GoalItem = GoalItem(
        id = id,
        title = title,
        categoryLabel = categoryLabel,
        targetRupiah = targetRupiah,
        targetDateEpochDay = targetDateEpochDay,
        isDemoData = false
    )

    companion object {
        fun fromDomain(item: GoalItem): GoalEntity = GoalEntity(
            id = item.id,
            title = item.title,
            categoryLabel = item.categoryLabel,
            targetRupiah = item.targetRupiah,
            targetDateEpochDay = item.targetDateEpochDay
        )
    }
}

@Entity(tableName = "goal_contributions")
data class GoalContributionEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val amountRupiah: Long,
    val dateEpochDay: Long,
    val note: String
) {
    fun toDomain(): GoalContribution = GoalContribution(
        id = id,
        goalId = goalId,
        amountRupiah = amountRupiah,
        dateEpochDay = dateEpochDay,
        note = note,
        isDemoData = false
    )

    companion object {
        fun fromDomain(item: GoalContribution): GoalContributionEntity = GoalContributionEntity(
            id = item.id,
            goalId = item.goalId,
            amountRupiah = item.amountRupiah,
            dateEpochDay = item.dateEpochDay,
            note = item.note
        )
    }
}

@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val quantityLabel: String,
    val estimatedPriceRupiah: Long,
    val categoryId: String,
    val period: String,
    val isPurchased: Boolean,
    val convertedTransactionId: String?,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): ShoppingItem = ShoppingItem(
        id = id,
        name = name,
        quantityLabel = quantityLabel,
        estimatedPriceRupiah = estimatedPriceRupiah,
        categoryId = categoryId,
        period = runCatching { ShoppingPeriod.valueOf(period) }.getOrDefault(ShoppingPeriod.DAILY),
        isPurchased = isPurchased,
        convertedTransactionId = convertedTransactionId,
        isDemoData = false,
        createdAtEpochDay = DateUtils.millisToEpochDay(createdAtMillis)
    )

    companion object {
        fun fromDomain(item: ShoppingItem): ShoppingItemEntity = ShoppingItemEntity(
            id = item.id,
            name = item.name,
            quantityLabel = item.quantityLabel,
            estimatedPriceRupiah = item.estimatedPriceRupiah,
            categoryId = item.categoryId,
            period = item.period.name,
            isPurchased = item.isPurchased,
            convertedTransactionId = item.convertedTransactionId
        )
    }
}
