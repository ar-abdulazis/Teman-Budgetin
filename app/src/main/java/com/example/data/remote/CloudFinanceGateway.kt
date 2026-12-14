package com.example.data.remote

import com.example.model.BudgetItem
import com.example.model.DebtItem
import com.example.model.DebtPayment
import com.example.model.FamilyGroup
import com.example.model.FamilyInvitation
import com.example.model.GoalContribution
import com.example.model.GoalItem
import com.example.model.SharedFamilyRecord
import com.example.model.ShoppingItem
import com.example.model.Transaction
import kotlinx.coroutines.flow.Flow

interface CloudFinanceGateway {
    fun observeUserProfile(uid: String): Flow<FirestoreFinanceRepository.CloudUserProfileData?>
    suspend fun ensureUserProfile(displayName: String?, email: String?): Result<Unit>
    suspend fun updateUserProfilePreferences(
        displayName: String,
        email: String?,
        currencyCode: String,
        notificationsEnabled: Boolean
    ): Result<Unit>
    suspend fun deleteAccountDocumentAndSubcollections(): Result<Unit>

    fun observeTransactions(uid: String): Flow<List<Transaction>>
    fun observeBudgets(uid: String): Flow<List<BudgetItem>>
    fun observeDebts(uid: String): Flow<List<DebtItem>>
    fun observeDebtPayments(uid: String): Flow<List<DebtPayment>>
    fun observeGoals(uid: String): Flow<List<GoalItem>>
    fun observeGoalContributions(uid: String): Flow<List<GoalContribution>>
    fun observeShoppingItems(uid: String): Flow<List<ShoppingItem>>

    suspend fun upsertTransaction(transaction: Transaction): Result<Unit>
    suspend fun deleteTransaction(transactionId: String): Result<Unit>
    suspend fun deleteTransactionsByIds(transactionIds: List<String>): Result<Unit>
    suspend fun upsertTransactionsBatch(transactions: List<Transaction>): Result<Unit>

    suspend fun upsertBudget(budget: BudgetItem): Result<Unit>
    suspend fun deleteBudget(budgetId: String): Result<Unit>
    suspend fun upsertDebt(debt: DebtItem): Result<Unit>
    suspend fun upsertDebtPayment(payment: DebtPayment): Result<Unit>
    suspend fun deleteDebt(debtId: String): Result<Unit>
    suspend fun upsertGoal(goal: GoalItem): Result<Unit>
    suspend fun upsertGoalContribution(contribution: GoalContribution): Result<Unit>
    suspend fun deleteGoal(goalId: String): Result<Unit>
    suspend fun upsertShoppingItem(item: ShoppingItem): Result<Unit>
    suspend fun deleteShoppingItem(itemId: String): Result<Unit>
    suspend fun clearAllUserData(): Result<Unit>

    fun observeFamilies(uid: String): Flow<List<FamilyGroup>>
    fun observeIncomingInvitations(uid: String, email: String?): Flow<List<FamilyInvitation>>
    fun observeSentInvitations(uid: String): Flow<List<FamilyInvitation>>
    fun observeSharedRecords(familyId: String, uid: String): Flow<List<SharedFamilyRecord>>
    suspend fun createFamily(name: String, ownerDisplayName: String): Result<String>
    suspend fun sendFamilyInvitation(
        family: FamilyGroup,
        inviteeEmail: String,
        inviterDisplayName: String
    ): Result<Unit>
    suspend fun acceptInvitation(invitation: FamilyInvitation, memberDisplayName: String): Result<Unit>
    suspend fun declineInvitation(invitationId: String): Result<Unit>
    suspend fun revokeMemberAccess(
        family: FamilyGroup,
        targetUid: String,
        relatedInvitationId: String?,
        sharedRecordIds: List<String>
    ): Result<Unit>
    suspend fun revokePendingInvitation(invitationId: String): Result<Unit>
    suspend fun leaveFamily(family: FamilyGroup, sharedRecordIds: List<String>): Result<Unit>
    suspend fun shareTransactionToFamily(
        family: FamilyGroup,
        transaction: Transaction,
        categoryName: String,
        ownerDisplayName: String
    ): Result<Unit>
    suspend fun deleteSharedRecord(familyId: String, recordId: String): Result<Unit>
}
