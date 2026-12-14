package com.example.data.local

import com.example.data.SampleFinanceData
import com.example.model.AssetItem
import com.example.model.BudgetItem
import com.example.model.Category
import com.example.model.DebtItem
import com.example.model.DebtPayment
import com.example.model.GoalAllocation
import com.example.model.GoalContribution
import com.example.model.GoalItem
import com.example.model.GoalUsage
import com.example.model.InvestmentAccount
import com.example.model.InvestmentTransaction
import com.example.model.InvestmentValuation
import com.example.model.ResetLogItem
import com.example.model.ShoppingItem
import com.example.model.Transaction
import com.example.model.Wallet
import com.example.model.WalletReconciliationLog
import com.example.model.WalletTransfer
import com.example.model.ZakatConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class FinanceRepository(
    private val transactionDao: TransactionDao,
    private val budgetDao: BudgetDao,
    private val debtDao: DebtDao,
    private val goalDao: GoalDao,
    private val shoppingDao: ShoppingDao,
    private val categoryDao: CategoryDao? = null,
    private val metadataDao: MetadataDao? = null,
    private val assetDao: AssetDao? = null,
    private val resetLogDao: ResetLogDao? = null,
    private val syncMetadataDao: SyncMetadataDao? = null,
    private val localProfileDao: LocalProfileDao? = null,
    private val walletDao: WalletDao? = null,
    private val walletTransferDao: WalletTransferDao? = null,
    private val goalAllocationDao: GoalAllocationDao? = null,
    private val goalUsageDao: GoalUsageDao? = null,
    private val walletReconciliationDao: WalletReconciliationDao? = null,
    private val zakatSettingsDao: ZakatSettingsDao? = null,
    private val investmentDao: InvestmentDao? = null
) {
    constructor(db: TemanBudgetinDatabase) : this(
        transactionDao = db.transactionDao(),
        budgetDao = db.budgetDao(),
        debtDao = db.debtDao(),
        goalDao = db.goalDao(),
        shoppingDao = db.shoppingDao(),
        categoryDao = db.categoryDao(),
        metadataDao = db.metadataDao(),
        assetDao = db.assetDao(),
        resetLogDao = db.resetLogDao(),
        syncMetadataDao = db.syncMetadataDao(),
        localProfileDao = db.localProfileDao(),
        walletDao = db.walletDao(),
        walletTransferDao = db.walletTransferDao(),
        goalAllocationDao = db.goalAllocationDao(),
        goalUsageDao = db.goalUsageDao(),
        walletReconciliationDao = db.walletReconciliationDao(),
        zakatSettingsDao = db.zakatSettingsDao(),
        investmentDao = db.investmentDao()
    )

    val localTransactions: Flow<List<Transaction>> =
        transactionDao.observeAllTransactions().map { entities -> entities.map { it.toDomain() } }

    val localBudgets: Flow<List<BudgetItem>> =
        budgetDao.observeAllBudgets().map { entities -> entities.map { it.toDomain() } }

    val localDebts: Flow<List<DebtItem>> =
        debtDao.observeAllDebts().map { entities -> entities.map { it.toDomain() } }

    val localDebtPayments: Flow<List<DebtPayment>> =
        debtDao.observeAllDebtPayments().map { entities -> entities.map { it.toDomain() } }

    val localGoals: Flow<List<GoalItem>> =
        goalDao.observeAllGoals().map { entities -> entities.map { it.toDomain() } }

    val localGoalContributions: Flow<List<GoalContribution>> =
        goalDao.observeAllContributions().map { entities -> entities.map { it.toDomain() } }

    val localShoppingItems: Flow<List<ShoppingItem>> =
        shoppingDao.observeAllShoppingItems().map { entities -> entities.map { it.toDomain() } }

    val localCategories: Flow<List<Category>> =
        categoryDao?.observeAllCategories()?.map { entities ->
            if (entities.isEmpty()) {
                SampleFinanceData.defaultCategories
            } else {
                val byId = entities.associateBy { it.id }
                val defaultsMerged = SampleFinanceData.defaultCategories.map { def ->
                    byId[def.id]?.toDomain() ?: def
                }
                val defaultIds = SampleFinanceData.defaultCategories.map { it.id }.toSet()
                val custom = entities
                    .filter { it.id !in defaultIds }
                    .map { it.toDomain() }
                defaultsMerged + custom
            }
        } ?: flowOf(SampleFinanceData.defaultCategories)

    val localDebtMetadataMap: Flow<Map<String, DebtMetadataEntity>> =
        metadataDao?.observeAllDebtMetadata()?.map { list ->
            list.associateBy { it.debtId }
        } ?: flowOf(emptyMap())

    val localTransactionMetadataMap: Flow<Map<String, TransactionMetadataEntity>> =
        metadataDao?.observeAllTransactionMetadata()?.map { list ->
            list.associateBy { it.txId }
        } ?: flowOf(emptyMap())

    val localAssets: Flow<List<AssetItem>> =
        assetDao?.observeAllAssets()?.map { entities -> entities.map { it.toDomain() } }
            ?: flowOf(emptyList())

    val localResetLogs: Flow<List<ResetLogItem>> =
        resetLogDao?.observeAllResetLogs()?.map { entities -> entities.map { it.toDomain() } }
            ?: flowOf(emptyList())

    val syncMetadataList: Flow<List<SyncMetadataEntity>> =
        syncMetadataDao?.observeAllSyncMetadata() ?: flowOf(emptyList())

    val localWallets: Flow<List<Wallet>> =
        walletDao?.observeAllWallets()?.map { entities ->
            if (entities.isEmpty()) {
                SampleFinanceData.defaultBuiltInWallets()
            } else {
                entities.map { it.toDomain() }
            }
        } ?: flowOf(SampleFinanceData.defaultBuiltInWallets())

    val localWalletTransfers: Flow<List<WalletTransfer>> =
        walletTransferDao?.observeAllTransfers()?.map { entities ->
            entities.map { it.toDomain() }
        } ?: flowOf(emptyList())

    val localGoalAllocations: Flow<List<GoalAllocation>> =
        goalAllocationDao?.observeAllGoalAllocations()?.map { entities ->
            entities.map { it.toDomain() }
        } ?: flowOf(emptyList())

    val localGoalUsages: Flow<List<GoalUsage>> =
        goalUsageDao?.observeAllGoalUsages()?.map { entities ->
            entities.map { it.toDomain() }
        } ?: flowOf(emptyList())

    val localWalletReconciliations: Flow<List<WalletReconciliationLog>> =
        walletReconciliationDao?.observeAllReconciliations()?.map { entities ->
            entities.map { it.toDomain() }
        } ?: flowOf(emptyList())

    val localZakatConfig: Flow<ZakatConfig> =
        zakatSettingsDao?.observeSettings()?.map { entity ->
            entity?.toDomain() ?: ZakatConfig()
        } ?: flowOf(ZakatConfig())

    val localInvestmentAccounts: Flow<List<InvestmentAccount>> =
        investmentDao?.observeAllAccounts()?.map { entities ->
            entities.map { it.toDomain() }
        } ?: flowOf(emptyList())

    val localInvestmentTransactions: Flow<List<InvestmentTransaction>> =
        investmentDao?.observeAllTransactions()?.map { entities ->
            entities.map { it.toDomain() }
        } ?: flowOf(emptyList())

    val localInvestmentValuations: Flow<List<InvestmentValuation>> =
        investmentDao?.observeAllValuations()?.map { entities ->
            entities.map { it.toDomain() }
        } ?: flowOf(emptyList())

    fun observeLocalProfile(profileId: String): Flow<LocalAccountProfileEntity?> =
        localProfileDao?.observeProfile(profileId) ?: flowOf(null)

    suspend fun upsertLocalProfile(profile: LocalAccountProfileEntity) {
        localProfileDao?.upsertProfile(profile)
    }

    suspend fun deleteLocalProfile(profileId: String) {
        localProfileDao?.deleteProfile(profileId)
    }

    suspend fun markSyncStatus(
        entityType: String,
        entityId: String,
        ownerProfileId: String,
        syncStatus: String,
        lastSyncedAtMillis: Long? = null
    ) {
        val now = System.currentTimeMillis()
        syncMetadataDao?.upsertSyncMetadata(
            SyncMetadataEntity(
                entityKey = SyncMetadataEntity.key(entityType, entityId),
                entityType = entityType,
                entityId = entityId,
                ownerProfileId = ownerProfileId,
                syncStatus = syncStatus,
                updatedAtMillis = now,
                lastSyncedAtMillis = lastSyncedAtMillis
            )
        )
    }

    suspend fun upsertSyncMetadataBatch(items: List<SyncMetadataEntity>) {
        if (items.isNotEmpty()) {
            syncMetadataDao?.upsertSyncMetadataList(items)
        }
    }

    suspend fun getAllSyncMetadataOnce(): List<SyncMetadataEntity> =
        syncMetadataDao?.getAllSyncMetadataOnce() ?: emptyList()

    suspend fun deleteSyncMetadataKey(entityType: String, entityId: String) {
        syncMetadataDao?.deleteByKey(SyncMetadataEntity.key(entityType, entityId))
    }

    suspend fun ensureDefaultCategoriesSeeded() {
        categoryDao?.insertMissingCategories(
            SampleFinanceData.defaultCategories.map { CategoryEntity.fromDomain(it) }
        )
    }

    suspend fun ensureDefaultWalletsSeeded(referenceDay: Long) {
        walletDao?.insertMissingWallets(
            SampleFinanceData.defaultBuiltInWallets(referenceDay).map { WalletEntity.fromDomain(it) }
        )
    }

    suspend fun upsertWallet(wallet: Wallet) {
        walletDao?.upsertWallet(WalletEntity.fromDomain(wallet))
    }

    suspend fun setWalletArchived(walletId: String, archived: Boolean) {
        walletDao?.updateArchivedState(walletId, archived, System.currentTimeMillis())
    }

    suspend fun upsertWalletTransfer(transfer: WalletTransfer) {
        walletTransferDao?.upsertTransfer(WalletTransferEntity.fromDomain(transfer))
    }

    suspend fun deleteWalletTransfer(transferId: String) {
        walletTransferDao?.deleteTransferById(transferId)
    }

    suspend fun allocateTransactionToWallet(txId: String, walletId: String) {
        transactionDao.updateWalletAllocation(txId, walletId, WalletAllocationStatus.ALLOCATED)
    }

    suspend fun allocateTransactionsBatchToWallet(txIds: List<String>, walletId: String) {
        if (txIds.isEmpty()) return
        txIds.chunked(400).forEach { chunk ->
            transactionDao.assignTransactionsToWallet(chunk, walletId, WalletAllocationStatus.ALLOCATED)
        }
    }

    suspend fun upsertCategory(category: Category) {
        categoryDao?.upsertCategory(CategoryEntity.fromDomain(category))
    }

    suspend fun deleteCategory(categoryId: String): Boolean {
        val builtInDefault = SampleFinanceData.defaultCategories.firstOrNull { it.id == categoryId }
        if (builtInDefault?.isDeletionProtected == true) return false
        val existing = categoryDao?.getCategoryByIdOnce(categoryId)?.toDomain()
        if (existing?.isDeletionProtected == true) return false
        categoryDao?.deleteCategoryById(categoryId)
        return true
    }

    suspend fun assignTransactionCategory(txId: String, categoryId: String) {
        if (txId.isBlank() || categoryId.isBlank()) return
        transactionDao.updateTransactionCategory(txId, categoryId)
    }

    suspend fun upsertTransactionMetadata(
        txId: String,
        nature: com.example.model.TransactionNature,
        linkedDebtId: String? = null,
        linkedGoalId: String? = null,
        linkedTransferId: String? = null
    ) {
        metadataDao?.upsertTransactionMetadata(
            TransactionMetadataEntity(
                txId = txId,
                nature = nature.name,
                linkedDebtId = linkedDebtId,
                linkedGoalId = linkedGoalId,
                linkedTransferId = linkedTransferId
            )
        )
    }

    suspend fun upsertTransactionMetadataBatch(items: List<TransactionMetadataEntity>) {
        if (items.isNotEmpty()) {
            metadataDao?.upsertTransactionMetadataList(items)
        }
    }

    suspend fun deleteTransactionMetadataByIds(txIds: List<String>) {
        if (txIds.isEmpty()) return
        txIds.chunked(400).forEach { chunk ->
            metadataDao?.deleteTransactionMetadataByIds(chunk)
        }
    }

    suspend fun upsertDebtMetadata(debt: DebtItem) {
        metadataDao?.upsertDebtMetadata(
            DebtMetadataEntity(
                debtId = debt.id,
                priority = debt.priority.name,
                monthlyInterestPercent = debt.monthlyInterestPercent,
                latePenaltyRupiah = debt.latePenaltyRupiah,
                minimumPaymentRupiah = debt.minimumPaymentRupiah,
                sourceWalletId = debt.sourceWalletId,
                disbursementTxId = debt.disbursementTransactionId
            )
        )
    }

    suspend fun deleteDebtMetadata(debtId: String) {
        metadataDao?.deleteDebtMetadata(debtId)
    }

    suspend fun upsertAsset(asset: AssetItem) {
        assetDao?.upsertAsset(AssetEntity.fromDomain(asset))
    }

    suspend fun deleteAsset(id: String) {
        assetDao?.deleteAssetById(id)
    }

    suspend fun insertResetLog(log: ResetLogItem) {
        resetLogDao?.insertResetLog(ResetLogEntity.fromDomain(log))
    }

    suspend fun markResetLogUndone(logId: String, undone: Boolean = true) {
        resetLogDao?.updateWasUndone(logId, undone)
    }

    suspend fun upsertTransaction(transaction: Transaction) {
        transactionDao.upsertTransaction(TransactionEntity.fromDomain(transaction))
    }

    suspend fun upsertTransactionsBatch(transactions: List<Transaction>) {
        if (transactions.isNotEmpty()) {
            transactionDao.upsertTransactions(transactions.map { TransactionEntity.fromDomain(it) })
        }
    }

    suspend fun deleteTransaction(id: String) {
        transactionDao.deleteTransactionById(id)
        metadataDao?.deleteTransactionMetadata(id)
        syncMetadataDao?.deleteByKey(SyncMetadataEntity.key(SyncEntityType.TRANSACTION, id))
    }

    suspend fun deleteTransactionsByIds(ids: List<String>) {
        if (ids.isEmpty()) return
        ids.chunked(400).forEach { chunk ->
            transactionDao.deleteTransactionsByIds(chunk)
            metadataDao?.deleteTransactionMetadataByIds(chunk)
            chunk.forEach { txId ->
                syncMetadataDao?.deleteByKey(SyncMetadataEntity.key(SyncEntityType.TRANSACTION, txId))
            }
        }
    }

    suspend fun upsertBudget(budget: BudgetItem) {
        budgetDao.upsertBudget(BudgetEntity.fromDomain(budget))
    }

    suspend fun deleteBudget(id: String) {
        budgetDao.deleteBudgetById(id)
        syncMetadataDao?.deleteByKey(SyncMetadataEntity.key(SyncEntityType.BUDGET, id))
    }

    suspend fun upsertDebt(debt: DebtItem) {
        debtDao.upsertDebt(DebtEntity.fromDomain(debt))
        upsertDebtMetadata(debt)
    }

    suspend fun deleteDebt(debtId: String) {
        debtDao.deletePaymentsForDebt(debtId)
        debtDao.deleteDebtById(debtId)
        metadataDao?.deleteDebtMetadata(debtId)
        syncMetadataDao?.deleteByKey(SyncMetadataEntity.key(SyncEntityType.DEBT, debtId))
    }

    suspend fun upsertDebtPayment(payment: DebtPayment) {
        debtDao.upsertDebtPayment(DebtPaymentEntity.fromDomain(payment))
    }

    suspend fun upsertGoal(goal: GoalItem) {
        goalDao.upsertGoal(GoalEntity.fromDomain(goal))
    }

    suspend fun deleteGoal(goalId: String) {
        goalDao.deleteContributionsForGoal(goalId)
        goalAllocationDao?.deleteAllocationsForGoal(goalId)
        goalUsageDao?.deleteUsagesForGoal(goalId)
        goalDao.deleteGoalById(goalId)
        syncMetadataDao?.deleteByKey(SyncMetadataEntity.key(SyncEntityType.GOAL, goalId))
    }

    suspend fun upsertGoalContribution(contribution: GoalContribution) {
        goalDao.upsertContribution(GoalContributionEntity.fromDomain(contribution))
    }

    suspend fun upsertGoalAllocation(allocation: GoalAllocation) {
        goalAllocationDao?.upsertGoalAllocation(GoalAllocationEntity.fromDomain(allocation))
    }

    suspend fun deleteGoalAllocation(id: String) {
        goalAllocationDao?.deleteGoalAllocationById(id)
    }

    suspend fun upsertGoalUsage(usage: GoalUsage) {
        goalUsageDao?.upsertGoalUsage(GoalUsageEntity.fromDomain(usage))
    }

    suspend fun deleteGoalUsage(id: String) {
        goalUsageDao?.deleteGoalUsageById(id)
    }

    suspend fun recordWalletReconciliation(
        walletId: String,
        actualBalanceRupiah: Long,
        checkedDateEpochDay: Long,
        log: WalletReconciliationLog
    ) {
        val now = System.currentTimeMillis()
        walletDao?.updateReconciliationStatus(
            walletId = walletId,
            actualBalanceRupiah = actualBalanceRupiah,
            checkedEpochDay = checkedDateEpochDay,
            checkedAtMillis = now
        )
        walletReconciliationDao?.upsertReconciliation(WalletReconciliationEntity.fromDomain(log))
    }

    suspend fun upsertWalletReconciliationLog(log: WalletReconciliationLog) {
        walletReconciliationDao?.upsertReconciliation(WalletReconciliationEntity.fromDomain(log))
    }

    suspend fun upsertZakatConfig(config: ZakatConfig) {
        zakatSettingsDao?.upsertSettings(ZakatSettingsEntity.fromDomain(config))
    }

    suspend fun upsertInvestmentAccount(account: InvestmentAccount) {
        investmentDao?.upsertAccount(InvestmentAccountEntity.fromDomain(account))
    }

    suspend fun deleteInvestmentAccount(accountId: String) {
        investmentDao?.deleteTransactionsForAccount(accountId)
        investmentDao?.deleteValuationsForAccount(accountId)
        investmentDao?.deleteAccountById(accountId)
    }

    suspend fun upsertInvestmentTransaction(tx: InvestmentTransaction) {
        investmentDao?.upsertTransaction(InvestmentTransactionEntity.fromDomain(tx))
    }

    suspend fun deleteInvestmentTransaction(txId: String) {
        investmentDao?.deleteTransactionById(txId)
    }

    suspend fun upsertInvestmentValuation(valuation: InvestmentValuation) {
        investmentDao?.upsertValuation(InvestmentValuationEntity.fromDomain(valuation))
    }

    suspend fun deleteInvestmentValuation(valuationId: String) {
        investmentDao?.deleteValuationById(valuationId)
    }

    suspend fun upsertShoppingItem(item: ShoppingItem) {
        shoppingDao.upsertShoppingItem(ShoppingItemEntity.fromDomain(item))
    }

    suspend fun deleteShoppingItem(id: String) {
        shoppingDao.deleteShoppingItemById(id)
        syncMetadataDao?.deleteByKey(SyncMetadataEntity.key(SyncEntityType.SHOPPING_ITEM, id))
    }

    suspend fun clearAllLocalData() {
        transactionDao.deleteAllTransactions()
        budgetDao.deleteAllBudgets()
        debtDao.deleteAllDebtPayments()
        debtDao.deleteAllDebts()
        goalDao.deleteAllContributions()
        goalDao.deleteAllGoals()
        shoppingDao.deleteAllShoppingItems()
        syncMetadataDao?.deleteAll()
    }

    suspend fun clearAllLocalDataIncludingAssetsAndLogs() {
        clearAllLocalData()
        metadataDao?.deleteAllTransactionMetadata()
        metadataDao?.deleteAllDebtMetadata()
        assetDao?.deleteAllAssets()
        resetLogDao?.deleteAllResetLogs()
        walletTransferDao?.deleteAllTransfers()
        goalAllocationDao?.deleteAllGoalAllocations()
        goalUsageDao?.deleteAllGoalUsages()
        walletReconciliationDao?.deleteAllReconciliations()
        zakatSettingsDao?.deleteAllSettings()
        investmentDao?.deleteAllTransactions()
        investmentDao?.deleteAllValuations()
        investmentDao?.deleteAllAccounts()
    }
}
