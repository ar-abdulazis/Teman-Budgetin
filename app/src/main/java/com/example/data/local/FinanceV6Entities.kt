package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.GoalAllocation
import com.example.model.GoalUsage
import com.example.model.InvestmentAccount
import com.example.model.InvestmentTransaction
import com.example.model.InvestmentTransactionKind
import com.example.model.InvestmentValuation
import com.example.model.WalletReconciliationLog
import com.example.model.ZakatConfig
import org.json.JSONArray

@Entity(tableName = "goal_allocations")
data class GoalAllocationEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val walletId: String,
    val amountRupiah: Long,
    val dateEpochDay: Long,
    val note: String,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): GoalAllocation = GoalAllocation(
        id = id,
        goalId = goalId,
        walletId = walletId,
        amountRupiah = amountRupiah,
        dateEpochDay = dateEpochDay,
        note = note,
        isDemoData = false,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromDomain(item: GoalAllocation): GoalAllocationEntity = GoalAllocationEntity(
            id = item.id,
            goalId = item.goalId,
            walletId = item.walletId,
            amountRupiah = item.amountRupiah,
            dateEpochDay = item.dateEpochDay,
            note = item.note,
            createdAtMillis = item.createdAtMillis
        )
    }
}

@Entity(tableName = "goal_usages")
data class GoalUsageEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val walletId: String,
    val amountRupiah: Long,
    val dateEpochDay: Long,
    val note: String,
    val linkedTransactionId: String?,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): GoalUsage = GoalUsage(
        id = id,
        goalId = goalId,
        walletId = walletId,
        amountRupiah = amountRupiah,
        dateEpochDay = dateEpochDay,
        note = note,
        linkedTransactionId = linkedTransactionId,
        isDemoData = false,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromDomain(item: GoalUsage): GoalUsageEntity = GoalUsageEntity(
            id = item.id,
            goalId = item.goalId,
            walletId = item.walletId,
            amountRupiah = item.amountRupiah,
            dateEpochDay = item.dateEpochDay,
            note = item.note,
            linkedTransactionId = item.linkedTransactionId,
            createdAtMillis = item.createdAtMillis
        )
    }
}

@Entity(tableName = "wallet_reconciliations")
data class WalletReconciliationEntity(
    @PrimaryKey val id: String,
    val walletId: String,
    val ledgerBalanceRupiah: Long,
    val actualBalanceRupiah: Long,
    val discrepancyRupiah: Long,
    val reason: String,
    val adjustmentTransactionId: String?,
    val checkedDateEpochDay: Long,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): WalletReconciliationLog = WalletReconciliationLog(
        id = id,
        walletId = walletId,
        ledgerBalanceRupiah = ledgerBalanceRupiah,
        actualBalanceRupiah = actualBalanceRupiah,
        discrepancyRupiah = discrepancyRupiah,
        reason = reason,
        adjustmentTransactionId = adjustmentTransactionId,
        checkedDateEpochDay = checkedDateEpochDay,
        createdAtMillis = createdAtMillis,
        isDemoData = false
    )

    companion object {
        fun fromDomain(item: WalletReconciliationLog): WalletReconciliationEntity = WalletReconciliationEntity(
            id = item.id,
            walletId = item.walletId,
            ledgerBalanceRupiah = item.ledgerBalanceRupiah,
            actualBalanceRupiah = item.actualBalanceRupiah,
            discrepancyRupiah = item.discrepancyRupiah,
            reason = item.reason,
            adjustmentTransactionId = item.adjustmentTransactionId,
            checkedDateEpochDay = item.checkedDateEpochDay,
            createdAtMillis = item.createdAtMillis
        )
    }
}

@Entity(tableName = "zakat_settings")
data class ZakatSettingsEntity(
    @PrimaryKey val id: String = SINGLETON_ID,
    val isEnabled: Boolean,
    val nisabAnnualRupiah: Long,
    val nisabReferenceYear: Int,
    val nisabSourceLabel: String,
    val nisabSourceUrl: String,
    val nisabUpdatedEpochDay: Long?,
    val isNisabVerified: Boolean,
    val salaryCategoryIdsJson: String,
    val virtualEarmarkedRupiah: Long,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): ZakatConfig {
        val catIds = runCatching {
            val arr = JSONArray(salaryCategoryIdsJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i, "").trim()
                    if (v.isNotBlank()) add(v)
                }
            }
        }.getOrDefault(listOf("cat_salary")).ifEmpty { listOf("cat_salary") }

        return ZakatConfig(
            isEnabled = isEnabled,
            nisabAnnualRupiah = nisabAnnualRupiah,
            nisabReferenceYear = nisabReferenceYear,
            nisabSourceLabel = nisabSourceLabel,
            nisabSourceUrl = nisabSourceUrl,
            nisabUpdatedEpochDay = nisabUpdatedEpochDay,
            isNisabVerified = isNisabVerified,
            salaryCategoryIds = catIds,
            virtualEarmarkedRupiah = virtualEarmarkedRupiah,
            updatedAtMillis = updatedAtMillis
        )
    }

    companion object {
        const val SINGLETON_ID = "default_zakat_settings"

        fun fromDomain(config: ZakatConfig): ZakatSettingsEntity = ZakatSettingsEntity(
            id = SINGLETON_ID,
            isEnabled = config.isEnabled,
            nisabAnnualRupiah = config.nisabAnnualRupiah,
            nisabReferenceYear = config.nisabReferenceYear,
            nisabSourceLabel = config.nisabSourceLabel,
            nisabSourceUrl = config.nisabSourceUrl,
            nisabUpdatedEpochDay = config.nisabUpdatedEpochDay,
            isNisabVerified = config.isNisabVerified,
            salaryCategoryIdsJson = JSONArray(config.salaryCategoryIds.ifEmpty { listOf("cat_salary") }).toString(),
            virtualEarmarkedRupiah = config.virtualEarmarkedRupiah,
            updatedAtMillis = System.currentTimeMillis()
        )
    }
}

@Entity(tableName = "investment_accounts")
data class InvestmentAccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val providerName: String,
    val instrumentType: String,
    val note: String,
    val isArchived: Boolean,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): InvestmentAccount = InvestmentAccount(
        id = id,
        name = name,
        providerName = providerName,
        instrumentType = instrumentType,
        note = note,
        isArchived = isArchived,
        isDemoData = false,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromDomain(item: InvestmentAccount): InvestmentAccountEntity = InvestmentAccountEntity(
            id = item.id,
            name = item.name,
            providerName = item.providerName,
            instrumentType = item.instrumentType,
            note = item.note,
            isArchived = item.isArchived,
            createdAtMillis = item.createdAtMillis
        )
    }
}

@Entity(tableName = "investment_transactions")
data class InvestmentTransactionEntity(
    @PrimaryKey val id: String,
    val investmentAccountId: String,
    val walletId: String,
    val kind: String,
    val amountRupiah: Long,
    val feeRupiah: Long,
    val feeTransactionId: String?,
    val dateEpochDay: Long,
    val note: String,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): InvestmentTransaction = InvestmentTransaction(
        id = id,
        investmentAccountId = investmentAccountId,
        walletId = walletId,
        kind = runCatching { InvestmentTransactionKind.valueOf(kind) }
            .getOrDefault(InvestmentTransactionKind.DEPOSIT),
        amountRupiah = amountRupiah,
        feeRupiah = feeRupiah,
        feeTransactionId = feeTransactionId,
        dateEpochDay = dateEpochDay,
        note = note,
        isDemoData = false,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromDomain(item: InvestmentTransaction): InvestmentTransactionEntity = InvestmentTransactionEntity(
            id = item.id,
            investmentAccountId = item.investmentAccountId,
            walletId = item.walletId,
            kind = item.kind.name,
            amountRupiah = item.amountRupiah,
            feeRupiah = item.feeRupiah,
            feeTransactionId = item.feeTransactionId,
            dateEpochDay = item.dateEpochDay,
            note = item.note,
            createdAtMillis = item.createdAtMillis
        )
    }
}

@Entity(tableName = "investment_valuations")
data class InvestmentValuationEntity(
    @PrimaryKey val id: String,
    val investmentAccountId: String,
    val valuationRupiah: Long,
    val dateEpochDay: Long,
    val sourceNote: String,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): InvestmentValuation = InvestmentValuation(
        id = id,
        investmentAccountId = investmentAccountId,
        valuationRupiah = valuationRupiah,
        dateEpochDay = dateEpochDay,
        sourceNote = sourceNote,
        isDemoData = false,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromDomain(item: InvestmentValuation): InvestmentValuationEntity = InvestmentValuationEntity(
            id = item.id,
            investmentAccountId = item.investmentAccountId,
            valuationRupiah = item.valuationRupiah,
            dateEpochDay = item.dateEpochDay,
            sourceNote = item.sourceNote,
            createdAtMillis = item.createdAtMillis
        )
    }
}
