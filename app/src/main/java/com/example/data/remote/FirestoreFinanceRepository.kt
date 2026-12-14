package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.model.BudgetItem
import com.example.model.DebtItem
import com.example.model.DebtKind
import com.example.model.DebtPayment
import com.example.model.FamilyGroup
import com.example.model.FamilyInvitation
import com.example.model.FamilyInvitationStatus
import com.example.model.FamilyMemberSummary
import com.example.model.GoalContribution
import com.example.model.GoalItem
import com.example.model.RecurrenceFrequency
import com.example.model.SharedFamilyRecord
import com.example.model.ShoppingItem
import com.example.model.ShoppingPeriod
import com.example.model.Transaction
import com.example.model.TransactionType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirestoreFinanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : CloudFinanceGateway {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Pengguna harus masuk dengan akun Google sebelum mengakses Cloud Firestore.")
        }
        return uid
    }

    private fun sanitizeId(raw: String, prefix: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return if (cleaned.isNotBlank() && cleaned.length <= 128) {
            cleaned
        } else {
            "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        }
    }

    private fun sanitizeMemberLabel(uid: String, rawName: String): String {
        val cleanName = rawName.replace("|", " ").trim().ifBlank { "Anggota" }.take(80)
        return "$uid|$cleanName"
    }

    private fun parseMemberLabels(memberUids: List<String>, rawLabels: List<String>): List<FamilyMemberSummary> {
        val labelMap = rawLabels.mapNotNull { entry ->
            val idx = entry.indexOf('|')
            if (idx > 0) {
                entry.substring(0, idx) to entry.substring(idx + 1).ifBlank { "Anggota" }
            } else {
                null
            }
        }.toMap()
        return memberUids.map { uid ->
            FamilyMemberSummary(
                uid = uid,
                displayName = labelMap[uid] ?: "Anggota (${uid.take(6)})"
            )
        }
    }

    private fun <T> Flow<T>.handleFirestoreStreamError(
        operationType: OperationType,
        path: String,
        expectedUid: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- User Profile ---

    data class CloudUserProfileData(
        val displayName: String,
        val email: String? = null,
        val username: String? = null,
        val currencyCode: String = "IDR",
        val notificationsEnabled: Boolean = true
    )

    override fun observeUserProfile(uid: String): Flow<CloudUserProfileData?> {
        if (uid.isBlank()) return emptyFlow()
        return flow {
            val currentUid = requireUserId()
            if (currentUid != uid) throw IllegalStateException("UID tidak sesuai sesi aktif.")
            val path = "users/$uid"
            emitAll(
                db.collection("users").document(uid)
                    .snapshots()
                    .map { snapshot ->
                        val data = snapshot.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: return@map null
                        CloudUserProfileData(
                            displayName = (data["displayName"] as? String)?.ifBlank { "Pengguna" } ?: "Pengguna",
                            email = data["email"] as? String,
                            username = data["username"] as? String,
                            currencyCode = (data["currencyCode"] as? String) ?: "IDR",
                            notificationsEnabled = (data["notificationsEnabled"] as? Boolean) ?: true
                        )
                    }
                    .handleFirestoreStreamError(OperationType.GET, path, uid)
            )
        }
    }

    override suspend fun ensureUserProfile(displayName: String?, email: String?): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val safeName = displayName?.trim()?.ifBlank { "Pengguna Teman Budgetin" }?.take(80)
                ?: "Pengguna Teman Budgetin"
            val safeEmail = email?.trim()?.lowercase()?.takeIf { it.length in 3..160 }
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    if (safeEmail != null) put("email", safeEmail)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val updates = buildMap<String, Any> {
                    put("displayName", safeName)
                    if (safeEmail != null) put("email", safeEmail)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateUserProfilePreferences(
        displayName: String,
        email: String?,
        currencyCode: String,
        notificationsEnabled: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val safeName = displayName.trim().ifBlank { "Pengguna Teman Budgetin" }.take(80)
            val safeEmail = email?.trim()?.lowercase()?.takeIf { it.length in 3..160 }
            val safeCurrency = if (currencyCode in setOf("IDR", "USD", "SGD", "MYR")) currencyCode else "IDR"
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    if (safeEmail != null) put("email", safeEmail)
                    put("currencyCode", safeCurrency)
                    put("notificationsEnabled", notificationsEnabled)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val updates = buildMap<String, Any> {
                    put("displayName", safeName)
                    if (safeEmail != null) put("email", safeEmail)
                    put("currencyCode", safeCurrency)
                    put("notificationsEnabled", notificationsEnabled)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteAccountDocumentAndSubcollections(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            clearAllUserData().getOrThrow()
            db.collection("users").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Private Per-UID Realtime Streams ---

    override fun observeTransactions(uid: String): Flow<List<Transaction>> {
        if (uid.isBlank()) return emptyFlow()
        return flow {
            val currentUid = requireUserId()
            if (currentUid != uid) throw IllegalStateException("UID tidak sesuai sesi aktif.")
            val path = "users/$uid/transactions"
            emitAll(
                db.collection("users").document(uid).collection("transactions")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.documents.mapNotNull { doc -> doc.toDomainTransaction() }
                            .sortedByDescending { it.dateEpochDay }
                    }
                    .handleFirestoreStreamError(OperationType.LIST, path, uid)
            )
        }
    }

    override fun observeBudgets(uid: String): Flow<List<BudgetItem>> {
        if (uid.isBlank()) return emptyFlow()
        return flow {
            val currentUid = requireUserId()
            if (currentUid != uid) throw IllegalStateException("UID tidak sesuai sesi aktif.")
            val path = "users/$uid/budgets"
            emitAll(
                db.collection("users").document(uid).collection("budgets")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.documents.mapNotNull { doc -> doc.toDomainBudget() }
                    }
                    .handleFirestoreStreamError(OperationType.LIST, path, uid)
            )
        }
    }

    override fun observeDebts(uid: String): Flow<List<DebtItem>> {
        if (uid.isBlank()) return emptyFlow()
        return flow {
            val currentUid = requireUserId()
            if (currentUid != uid) throw IllegalStateException("UID tidak sesuai sesi aktif.")
            val path = "users/$uid/debts"
            emitAll(
                db.collection("users").document(uid).collection("debts")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.documents.mapNotNull { doc -> doc.toDomainDebt() }
                    }
                    .handleFirestoreStreamError(OperationType.LIST, path, uid)
            )
        }
    }

    override fun observeDebtPayments(uid: String): Flow<List<DebtPayment>> {
        if (uid.isBlank()) return emptyFlow()
        return flow {
            val currentUid = requireUserId()
            if (currentUid != uid) throw IllegalStateException("UID tidak sesuai sesi aktif.")
            val path = "users/$uid/debt_payments"
            emitAll(
                db.collection("users").document(uid).collection("debt_payments")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.documents.mapNotNull { doc -> doc.toDomainDebtPayment() }
                            .sortedByDescending { it.paidDateEpochDay }
                    }
                    .handleFirestoreStreamError(OperationType.LIST, path, uid)
            )
        }
    }

    override fun observeGoals(uid: String): Flow<List<GoalItem>> {
        if (uid.isBlank()) return emptyFlow()
        return flow {
            val currentUid = requireUserId()
            if (currentUid != uid) throw IllegalStateException("UID tidak sesuai sesi aktif.")
            val path = "users/$uid/goals"
            emitAll(
                db.collection("users").document(uid).collection("goals")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.documents.mapNotNull { doc -> doc.toDomainGoal() }
                    }
                    .handleFirestoreStreamError(OperationType.LIST, path, uid)
            )
        }
    }

    override fun observeGoalContributions(uid: String): Flow<List<GoalContribution>> {
        if (uid.isBlank()) return emptyFlow()
        return flow {
            val currentUid = requireUserId()
            if (currentUid != uid) throw IllegalStateException("UID tidak sesuai sesi aktif.")
            val path = "users/$uid/goal_contributions"
            emitAll(
                db.collection("users").document(uid).collection("goal_contributions")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.documents.mapNotNull { doc -> doc.toDomainGoalContribution() }
                            .sortedByDescending { it.dateEpochDay }
                    }
                    .handleFirestoreStreamError(OperationType.LIST, path, uid)
            )
        }
    }

    override fun observeShoppingItems(uid: String): Flow<List<ShoppingItem>> {
        if (uid.isBlank()) return emptyFlow()
        return flow {
            val currentUid = requireUserId()
            if (currentUid != uid) throw IllegalStateException("UID tidak sesuai sesi aktif.")
            val path = "users/$uid/shopping_items"
            emitAll(
                db.collection("users").document(uid).collection("shopping_items")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.documents.mapNotNull { doc -> doc.toDomainShoppingItem() }
                    }
                    .handleFirestoreStreamError(OperationType.LIST, path, uid)
            )
        }
    }

    // --- Private Per-UID Mutations ---

    override suspend fun upsertTransaction(transaction: Transaction): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions"
        var opType = OperationType.CREATE
        return try {
            val uid = requireUserId()
            require(transaction.amountRupiah in 1L..1_000_000_000_000L) {
                "Nominal transaksi harus antara Rp1 dan Rp1 triliun."
            }
            require(transaction.dateEpochDay in 10957L..40000L) {
                "Tanggal transaksi di luar rentang yang didukung."
            }
            val safeCategory = transaction.categoryId.trim().take(64)
            require(safeCategory.isNotEmpty()) {
                "Kategori transaksi wajib dipilih."
            }
            val rawAccount = transaction.accountId.trim().take(64)
            if (transaction.isWalletAllocated) {
                require(rawAccount.isNotEmpty() && rawAccount != "unallocated") {
                    "Dompet tujuan transaksi wajib dipilih."
                }
            }
            val safeAccount = rawAccount.ifBlank { "unallocated" }
            val docId = sanitizeId(transaction.id, "tx")
            val docRef = db.collection("users").document(uid).collection("transactions").document(docId)
            docPath = docRef.path

            val safeNote = transaction.note.trim().take(240)
            val safeNextDue = transaction.nextDueEpochDay?.takeIf { it in 10957L..45000L }

            val existing = docRef.get().await()
            if (!existing.exists()) {
                opType = OperationType.CREATE
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("type", transaction.type.name)
                    put("amountRupiah", transaction.amountRupiah)
                    put("categoryId", safeCategory)
                    put("accountId", safeAccount)
                    put("dateEpochDay", transaction.dateEpochDay)
                    put("note", safeNote)
                    put("recurring", transaction.isRecurring)
                    if (transaction.isRecurring && transaction.recurrenceFrequency != null) {
                        put("recurrenceFrequency", transaction.recurrenceFrequency.name)
                    }
                    if (transaction.isRecurring && safeNextDue != null) {
                        put("nextDueEpochDay", safeNextDue)
                    }
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                opType = OperationType.UPDATE
                val updates = buildMap<String, Any> {
                    put("type", transaction.type.name)
                    put("amountRupiah", transaction.amountRupiah)
                    put("categoryId", safeCategory)
                    put("accountId", safeAccount)
                    put("dateEpochDay", transaction.dateEpochDay)
                    put("note", safeNote)
                    put("recurring", transaction.isRecurring)
                    if (transaction.isRecurring && transaction.recurrenceFrequency != null) {
                        put("recurrenceFrequency", transaction.recurrenceFrequency.name)
                    } else if (existing.contains("recurrenceFrequency")) {
                        put("recurrenceFrequency", FieldValue.delete())
                    }
                    if (transaction.isRecurring && safeNextDue != null) {
                        put("nextDueEpochDay", safeNextDue)
                    } else if (existing.contains("nextDueEpochDay")) {
                        put("nextDueEpochDay", FieldValue.delete())
                    }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, opType, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteTransaction(transactionId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions/$transactionId"
        return try {
            val uid = requireUserId()
            require(transactionId.isNotBlank()) { "ID transaksi kosong." }
            val docRef = db.collection("users").document(uid).collection("transactions").document(transactionId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteTransactionsByIds(transactionIds: List<String>): Result<Unit> {
        if (transactionIds.isEmpty()) return Result.success(Unit)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("transactions")
            docPath = colRef.path
            transactionIds.filter { it.isNotBlank() }.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { txId ->
                    batch.delete(colRef.document(txId))
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun upsertTransactionsBatch(transactions: List<Transaction>): Result<Unit> {
        if (transactions.isEmpty()) return Result.success(Unit)
        return try {
            for (tx in transactions) {
                val res = upsertTransaction(tx)
                if (res.isFailure) return res
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun upsertBudget(budget: BudgetItem): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/budgets"
        var opType = OperationType.CREATE
        return try {
            val uid = requireUserId()
            require(budget.limitRupiah in 1L..1_000_000_000_000L) {
                "Batas anggaran harus lebih dari Rp0."
            }
            val docId = sanitizeId(budget.id, "bgt")
            val docRef = db.collection("users").document(uid).collection("budgets").document(docId)
            docPath = docRef.path
            val safeCategory = budget.categoryId.trim().take(64).ifBlank { "cat_other" }
            val existing = docRef.get().await()
            if (!existing.exists()) {
                opType = OperationType.CREATE
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "categoryId" to safeCategory,
                        "limitRupiah" to budget.limitRupiah,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                opType = OperationType.UPDATE
                docRef.update(
                    mapOf(
                        "categoryId" to safeCategory,
                        "limitRupiah" to budget.limitRupiah,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, opType, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteBudget(budgetId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/budgets/$budgetId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("budgets").document(budgetId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun upsertDebt(debt: DebtItem): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/debts"
        var opType = OperationType.CREATE
        return try {
            val uid = requireUserId()
            require(debt.partyName.isNotBlank() && debt.initialPrincipalRupiah in 1L..1_000_000_000_000L)
            val docId = sanitizeId(debt.id, "debt")
            val docRef = db.collection("users").document(uid).collection("debts").document(docId)
            docPath = docRef.path
            val safeParty = debt.partyName.trim().take(100)
            val safeSchedule = debt.scheduleLabel.trim().ifBlank { "Jadwal fleksibel" }.take(100)
            val safeNote = debt.note.trim().take(240)
            val safeDue = debt.dueDateEpochDay?.takeIf { it in 10957L..45000L }

            val existing = docRef.get().await()
            if (!existing.exists()) {
                opType = OperationType.CREATE
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("kind", debt.kind.name)
                    put("partyName", safeParty)
                    put("initialPrincipalRupiah", debt.initialPrincipalRupiah)
                    if (safeDue != null) put("dueDateEpochDay", safeDue)
                    put("scheduleLabel", safeSchedule)
                    put("note", safeNote)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                opType = OperationType.UPDATE
                val updates = buildMap<String, Any> {
                    put("kind", debt.kind.name)
                    put("partyName", safeParty)
                    put("initialPrincipalRupiah", debt.initialPrincipalRupiah)
                    if (safeDue != null) {
                        put("dueDateEpochDay", safeDue)
                    } else if (existing.contains("dueDateEpochDay")) {
                        put("dueDateEpochDay", FieldValue.delete())
                    }
                    put("scheduleLabel", safeSchedule)
                    put("note", safeNote)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, opType, docPath)
            Result.failure(e)
        }
    }

    override suspend fun upsertDebtPayment(payment: DebtPayment): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/debt_payments"
        return try {
            val uid = requireUserId()
            require(payment.amountRupiah in 1L..1_000_000_000_000L)
            require(payment.paidDateEpochDay in 10957L..45000L)
            val docId = sanitizeId(payment.id, "dp")
            val docRef = db.collection("users").document(uid).collection("debt_payments").document(docId)
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "debtId" to payment.debtId.trim(),
                "amountRupiah" to payment.amountRupiah,
                "paidDateEpochDay" to payment.paidDateEpochDay,
                "note" to payment.note.trim().take(240),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteDebt(debtId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/debts/$debtId"
        return try {
            val uid = requireUserId()
            val debtRef = db.collection("users").document(uid).collection("debts").document(debtId)
            docPath = debtRef.path
            val paymentsSnap = db.collection("users").document(uid).collection("debt_payments")
                .whereEqualTo("debtId", debtId)
                .get()
                .await()
            val batch = db.batch()
            paymentsSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(debtRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun upsertGoal(goal: GoalItem): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/goals"
        var opType = OperationType.CREATE
        return try {
            val uid = requireUserId()
            require(goal.title.isNotBlank() && goal.targetRupiah in 1L..1_000_000_000_000L)
            val docId = sanitizeId(goal.id, "goal")
            val docRef = db.collection("users").document(uid).collection("goals").document(docId)
            docPath = docRef.path
            val safeTitle = goal.title.trim().take(100)
            val safeCategory = goal.categoryLabel.trim().ifBlank { "Tabungan Keluarga" }.take(60)
            val safeTargetDate = goal.targetDateEpochDay?.takeIf { it in 10957L..45000L }

            val existing = docRef.get().await()
            if (!existing.exists()) {
                opType = OperationType.CREATE
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("title", safeTitle)
                    put("categoryLabel", safeCategory)
                    put("targetRupiah", goal.targetRupiah)
                    if (safeTargetDate != null) put("targetDateEpochDay", safeTargetDate)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                opType = OperationType.UPDATE
                val updates = buildMap<String, Any> {
                    put("title", safeTitle)
                    put("categoryLabel", safeCategory)
                    put("targetRupiah", goal.targetRupiah)
                    if (safeTargetDate != null) {
                        put("targetDateEpochDay", safeTargetDate)
                    } else if (existing.contains("targetDateEpochDay")) {
                        put("targetDateEpochDay", FieldValue.delete())
                    }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, opType, docPath)
            Result.failure(e)
        }
    }

    override suspend fun upsertGoalContribution(contribution: GoalContribution): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/goal_contributions"
        return try {
            val uid = requireUserId()
            require(contribution.amountRupiah in 1L..1_000_000_000_000L)
            require(contribution.dateEpochDay in 10957L..45000L)
            val docId = sanitizeId(contribution.id, "gc")
            val docRef = db.collection("users").document(uid).collection("goal_contributions").document(docId)
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "goalId" to contribution.goalId.trim(),
                    "amountRupiah" to contribution.amountRupiah,
                    "dateEpochDay" to contribution.dateEpochDay,
                    "note" to contribution.note.trim().take(240),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteGoal(goalId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/goals/$goalId"
        return try {
            val uid = requireUserId()
            val goalRef = db.collection("users").document(uid).collection("goals").document(goalId)
            docPath = goalRef.path
            val contribSnap = db.collection("users").document(uid).collection("goal_contributions")
                .whereEqualTo("goalId", goalId)
                .get()
                .await()
            val batch = db.batch()
            contribSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(goalRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun upsertShoppingItem(item: ShoppingItem): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/shopping_items"
        var opType = OperationType.CREATE
        return try {
            val uid = requireUserId()
            require(item.name.isNotBlank() && item.estimatedPriceRupiah in 1L..1_000_000_000_000L)
            val docId = sanitizeId(item.id, "shop")
            val docRef = db.collection("users").document(uid).collection("shopping_items").document(docId)
            docPath = docRef.path

            val safeName = item.name.trim().take(100)
            val safeQty = item.quantityLabel.trim().ifBlank { "1 unit" }.take(50)
            val safeCat = item.categoryId.trim().take(64).ifBlank { "cat_groceries" }
            val safeConvertedId = item.convertedTransactionId?.trim()?.take(128)?.takeIf { it.isNotBlank() }

            val existing = docRef.get().await()
            if (!existing.exists()) {
                opType = OperationType.CREATE
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("name", safeName)
                    put("quantityLabel", safeQty)
                    put("estimatedPriceRupiah", item.estimatedPriceRupiah)
                    put("categoryId", safeCat)
                    put("period", item.period.name)
                    put("purchased", item.isPurchased)
                    if (safeConvertedId != null) put("convertedTransactionId", safeConvertedId)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                opType = OperationType.UPDATE
                val updates = buildMap<String, Any> {
                    put("name", safeName)
                    put("quantityLabel", safeQty)
                    put("estimatedPriceRupiah", item.estimatedPriceRupiah)
                    put("categoryId", safeCat)
                    put("period", item.period.name)
                    put("purchased", item.isPurchased)
                    if (safeConvertedId != null) {
                        put("convertedTransactionId", safeConvertedId)
                    } else if (existing.contains("convertedTransactionId")) {
                        put("convertedTransactionId", FieldValue.delete())
                    }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, opType, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteShoppingItem(itemId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/shopping_items/$itemId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("shopping_items").document(itemId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun clearAllUserData(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userDoc = db.collection("users").document(uid)
            val subCollections = listOf(
                "debt_payments",
                "debts",
                "goal_contributions",
                "goals",
                "shopping_items",
                "budgets",
                "transactions"
            )
            for (sub in subCollections) {
                val snap = userDoc.collection(sub).get().await()
                if (!snap.isEmpty) {
                    snap.documents.chunked(400).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Shared Family Streams & Explicit Collaboration (Separated from Private Data) ---

    override fun observeFamilies(uid: String): Flow<List<FamilyGroup>> {
        if (uid.isBlank()) return emptyFlow()
        return flow {
            val currentUid = requireUserId()
            if (currentUid != uid) throw IllegalStateException("UID tidak sesuai sesi aktif.")
            val path = "families"
            emitAll(
                db.collection("families")
                    .whereArrayContains("memberUids", uid)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.documents.mapNotNull { doc -> doc.toDomainFamilyGroup() }
                    }
                    .handleFirestoreStreamError(OperationType.LIST, path, uid)
            )
        }
    }

    override fun observeIncomingInvitations(uid: String, email: String?): Flow<List<FamilyInvitation>> {
        val currentUser = auth.currentUser
        val normalizedEmail = email?.trim()?.lowercase()
        if (uid.isBlank() || normalizedEmail.isNullOrBlank() || currentUser?.isEmailVerified != true) {
            return flow { emit(emptyList()) }
        }
        return flow {
            val currentUid = requireUserId()
            if (currentUid != uid) throw IllegalStateException("UID tidak sesuai sesi aktif.")
            val path = "family_invitations"
            emitAll(
                db.collection("family_invitations")
                    .whereEqualTo("inviteeEmail", normalizedEmail)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.documents.mapNotNull { doc -> doc.toDomainFamilyInvitation() }
                    }
                    .handleFirestoreStreamError(OperationType.LIST, path, uid)
            )
        }
    }

    override fun observeSentInvitations(uid: String): Flow<List<FamilyInvitation>> {
        if (uid.isBlank()) return emptyFlow()
        return flow {
            val currentUid = requireUserId()
            if (currentUid != uid) throw IllegalStateException("UID tidak sesuai sesi aktif.")
            val path = "family_invitations"
            emitAll(
                db.collection("family_invitations")
                    .whereEqualTo("inviterUid", uid)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.documents.mapNotNull { doc -> doc.toDomainFamilyInvitation() }
                    }
                    .handleFirestoreStreamError(OperationType.LIST, path, uid)
            )
        }
    }

    override fun observeSharedRecords(familyId: String, uid: String): Flow<List<SharedFamilyRecord>> {
        if (familyId.isBlank() || uid.isBlank()) return flow { emit(emptyList()) }
        return flow {
            val currentUid = requireUserId()
            if (currentUid != uid) throw IllegalStateException("UID tidak sesuai sesi aktif.")
            val path = "families/$familyId/shared_records"
            emitAll(
                db.collection("families").document(familyId).collection("shared_records")
                    .whereArrayContains("memberUids", uid)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.documents.mapNotNull { doc -> doc.toDomainSharedFamilyRecord() }
                            .sortedByDescending { it.dateEpochDay }
                    }
                    .handleFirestoreStreamError(OperationType.LIST, path, uid)
            )
        }
    }

    override suspend fun createFamily(name: String, ownerDisplayName: String): Result<String> {
        var docPath = "families"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Nama ruang keluarga tidak boleh kosong." }
            val docRef = db.collection("families").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "ownerId" to uid,
                    "name" to cleanName,
                    "memberUids" to listOf(uid),
                    "memberLabels" to listOf(sanitizeMemberLabel(uid, ownerDisplayName)),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun sendFamilyInvitation(
        family: FamilyGroup,
        inviteeEmail: String,
        inviterDisplayName: String
    ): Result<Unit> {
        var docPath = "family_invitations"
        return try {
            val uid = requireUserId()
            require(family.ownerId == uid) { "Hanya pemilik grup keluarga yang dapat mengirim undangan." }
            val normalizedEmail = inviteeEmail.trim().lowercase()
            require(normalizedEmail.length in 3..160 && normalizedEmail.contains("@")) {
                "Masukkan alamat email Google yang valid."
            }
            val currentUserEmail = auth.currentUser?.email?.trim()?.lowercase()
            require(normalizedEmail != currentUserEmail) {
                "Anda tidak dapat mengundang email akun Anda sendiri."
            }
            val docRef = db.collection("family_invitations").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "familyId" to family.id,
                    "familyName" to family.name.take(80),
                    "inviterUid" to uid,
                    "inviterName" to inviterDisplayName.trim().ifBlank { "Pemilik Keluarga" }.take(80),
                    "inviteeEmail" to normalizedEmail,
                    "status" to FamilyInvitationStatus.PENDING.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun acceptInvitation(
        invitation: FamilyInvitation,
        memberDisplayName: String
    ): Result<Unit> {
        var docPath = "families/${invitation.familyId}"
        return try {
            val uid = requireUserId()
            val inviteRef = db.collection("family_invitations").document(invitation.id)
            val familyRef = db.collection("families").document(invitation.familyId)
            docPath = familyRef.path

            val batch = db.batch()
            batch.update(
                inviteRef,
                mapOf(
                    "status" to FamilyInvitationStatus.ACCEPTED.name,
                    "inviteeUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                familyRef,
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "memberLabels" to FieldValue.arrayUnion(sanitizeMemberLabel(uid, memberDisplayName)),
                    "lastAcceptedInviteId" to invitation.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun declineInvitation(invitationId: String): Result<Unit> {
        var docPath = "family_invitations/$invitationId"
        return try {
            val uid = requireUserId()
            val inviteRef = db.collection("family_invitations").document(invitationId)
            docPath = inviteRef.path
            inviteRef.update(
                mapOf(
                    "status" to FamilyInvitationStatus.DECLINED.name,
                    "inviteeUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun revokeMemberAccess(
        family: FamilyGroup,
        targetUid: String,
        relatedInvitationId: String?,
        sharedRecordIds: List<String>
    ): Result<Unit> {
        var docPath = "families/${family.id}"
        return try {
            val uid = requireUserId()
            require(family.ownerId == uid) { "Hanya pemilik keluarga yang dapat mencabut akses anggota." }
            require(targetUid != family.ownerId) { "Pemilik grup tidak dapat dicabut." }

            val remainingUids = family.memberUids.filterNot { it == targetUid }
            val remainingLabels = family.members
                .filterNot { it.uid == targetUid }
                .map { sanitizeMemberLabel(it.uid, it.displayName) }

            val familyRef = db.collection("families").document(family.id)
            docPath = familyRef.path
            val batch = db.batch()
            batch.update(
                familyRef,
                mapOf(
                    "memberUids" to remainingUids,
                    "memberLabels" to remainingLabels,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (!relatedInvitationId.isNullOrBlank()) {
                val inviteRef = db.collection("family_invitations").document(relatedInvitationId)
                batch.update(
                    inviteRef,
                    mapOf(
                        "status" to FamilyInvitationStatus.REVOKED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            sharedRecordIds.forEach { recId ->
                val recRef = familyRef.collection("shared_records").document(recId)
                batch.update(
                    recRef,
                    mapOf(
                        "memberUids" to remainingUids,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun revokePendingInvitation(invitationId: String): Result<Unit> {
        var docPath = "family_invitations/$invitationId"
        return try {
            requireUserId()
            val inviteRef = db.collection("family_invitations").document(invitationId)
            docPath = inviteRef.path
            inviteRef.update(
                mapOf(
                    "status" to FamilyInvitationStatus.REVOKED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun leaveFamily(
        family: FamilyGroup,
        sharedRecordIds: List<String>
    ): Result<Unit> {
        var docPath = "families/${family.id}"
        return try {
            val uid = requireUserId()
            require(uid != family.ownerId) { "Pemilik grup keluarga tidak dapat keluar dari grupnya sendiri." }
            val remainingUids = family.memberUids.filterNot { it == uid }
            val remainingLabels = family.members
                .filterNot { it.uid == uid }
                .map { sanitizeMemberLabel(it.uid, it.displayName) }

            val familyRef = db.collection("families").document(family.id)
            docPath = familyRef.path
            val batch = db.batch()
            batch.update(
                familyRef,
                mapOf(
                    "memberUids" to remainingUids,
                    "memberLabels" to remainingLabels,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            sharedRecordIds.forEach { recId ->
                val recRef = familyRef.collection("shared_records").document(recId)
                batch.update(
                    recRef,
                    mapOf(
                        "memberUids" to remainingUids,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Explicit opt-in share of a single selected transaction to an accepted family group.
     * Debts, assets, and private transactions are NEVER shared automatically.
     */
    override suspend fun shareTransactionToFamily(
        family: FamilyGroup,
        transaction: Transaction,
        categoryName: String,
        ownerDisplayName: String
    ): Result<Unit> {
        var docPath = "families/${family.id}/shared_records"
        return try {
            val uid = requireUserId()
            require(uid in family.memberUids) { "Anda bukan anggota aktif di grup keluarga ini." }
            require(transaction.amountRupiah in 1L..1_000_000_000_000L)
            require(transaction.dateEpochDay in 10957L..40000L)
            val docRef = db.collection("families").document(family.id)
                .collection("shared_records").document()
            docPath = docRef.path
            val safeSourceId = sanitizeId(transaction.id, "tx")
            val payload = mapOf(
                "familyId" to family.id,
                "ownerId" to uid,
                "ownerName" to ownerDisplayName.trim().ifBlank { "Anggota" }.take(80),
                "sourceTransactionId" to safeSourceId,
                "type" to transaction.type.name,
                "amountRupiah" to transaction.amountRupiah,
                "categoryName" to categoryName.trim().ifBlank { "Lainnya" }.take(64),
                "dateEpochDay" to transaction.dateEpochDay,
                "note" to transaction.note.trim().take(240),
                "memberUids" to family.memberUids,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteSharedRecord(familyId: String, recordId: String): Result<Unit> {
        var docPath = "families/$familyId/shared_records/$recordId"
        return try {
            requireUserId()
            val docRef = db.collection("families").document(familyId)
                .collection("shared_records").document(recordId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Safe Document Mapping ---

    private fun DocumentSnapshot.toDomainTransaction(): Transaction? {
        val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val typeRaw = data["type"] as? String ?: return null
        val type = TransactionType.entries.firstOrNull { it.name == typeRaw } ?: TransactionType.EXPENSE
        val amount = (data["amountRupiah"] as? Number)?.toLong() ?: return null
        val dateDay = (data["dateEpochDay"] as? Number)?.toLong() ?: return null
        val freqRaw = data["recurrenceFrequency"] as? String
        val freq = RecurrenceFrequency.entries.firstOrNull { it.name == freqRaw }
        return Transaction(
            id = id,
            type = type,
            amountRupiah = amount,
            categoryId = (data["categoryId"] as? String).orEmpty(),
            accountId = (data["accountId"] as? String).orEmpty(),
            dateEpochDay = dateDay,
            note = (data["note"] as? String).orEmpty(),
            isRecurring = (data["recurring"] as? Boolean) ?: false,
            recurrenceFrequency = freq,
            nextDueEpochDay = (data["nextDueEpochDay"] as? Number)?.toLong(),
            isDemoData = false,
            isWalletAllocated = ((data["accountId"] as? String).orEmpty().let {
                it.isNotBlank() && it != "unallocated"
            })
        )
    }

    private fun DocumentSnapshot.toDomainBudget(): BudgetItem? {
        val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val categoryId = data["categoryId"] as? String ?: return null
        val limit = (data["limitRupiah"] as? Number)?.toLong() ?: return null
        return BudgetItem(
            id = id,
            categoryId = categoryId,
            limitRupiah = limit,
            isDemoData = false
        )
    }

    private fun DocumentSnapshot.toDomainDebt(): DebtItem? {
        val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val kindRaw = data["kind"] as? String ?: return null
        val kind = DebtKind.entries.firstOrNull { it.name == kindRaw } ?: DebtKind.DEBT
        val partyName = data["partyName"] as? String ?: return null
        val principal = (data["initialPrincipalRupiah"] as? Number)?.toLong() ?: return null
        return DebtItem(
            id = id,
            kind = kind,
            partyName = partyName,
            initialPrincipalRupiah = principal,
            dueDateEpochDay = (data["dueDateEpochDay"] as? Number)?.toLong(),
            scheduleLabel = (data["scheduleLabel"] as? String).orEmpty(),
            note = (data["note"] as? String).orEmpty(),
            isDemoData = false
        )
    }

    private fun DocumentSnapshot.toDomainDebtPayment(): DebtPayment? {
        val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val debtId = data["debtId"] as? String ?: return null
        val amount = (data["amountRupiah"] as? Number)?.toLong() ?: return null
        val paidDay = (data["paidDateEpochDay"] as? Number)?.toLong() ?: return null
        return DebtPayment(
            id = id,
            debtId = debtId,
            amountRupiah = amount,
            paidDateEpochDay = paidDay,
            note = (data["note"] as? String).orEmpty(),
            isDemoData = false
        )
    }

    private fun DocumentSnapshot.toDomainGoal(): GoalItem? {
        val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val title = data["title"] as? String ?: return null
        val target = (data["targetRupiah"] as? Number)?.toLong() ?: return null
        return GoalItem(
            id = id,
            title = title,
            categoryLabel = (data["categoryLabel"] as? String).orEmpty(),
            targetRupiah = target,
            targetDateEpochDay = (data["targetDateEpochDay"] as? Number)?.toLong(),
            isDemoData = false
        )
    }

    private fun DocumentSnapshot.toDomainGoalContribution(): GoalContribution? {
        val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val goalId = data["goalId"] as? String ?: return null
        val amount = (data["amountRupiah"] as? Number)?.toLong() ?: return null
        val dateDay = (data["dateEpochDay"] as? Number)?.toLong() ?: return null
        return GoalContribution(
            id = id,
            goalId = goalId,
            amountRupiah = amount,
            dateEpochDay = dateDay,
            note = (data["note"] as? String).orEmpty(),
            isDemoData = false
        )
    }

    private fun DocumentSnapshot.toDomainShoppingItem(): ShoppingItem? {
        val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val name = data["name"] as? String ?: return null
        val estPrice = (data["estimatedPriceRupiah"] as? Number)?.toLong() ?: return null
        val periodRaw = data["period"] as? String
        val period = ShoppingPeriod.entries.firstOrNull { it.name == periodRaw } ?: ShoppingPeriod.DAILY
        return ShoppingItem(
            id = id,
            name = name,
            quantityLabel = (data["quantityLabel"] as? String).orEmpty(),
            estimatedPriceRupiah = estPrice,
            categoryId = (data["categoryId"] as? String).orEmpty(),
            period = period,
            isPurchased = (data["purchased"] as? Boolean) ?: false,
            convertedTransactionId = data["convertedTransactionId"] as? String,
            isDemoData = false
        )
    }

    private fun DocumentSnapshot.toDomainFamilyGroup(): FamilyGroup? {
        val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val ownerId = data["ownerId"] as? String ?: return null
        val name = data["name"] as? String ?: return null
        val uids = (data["memberUids"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()
        val rawLabels = (data["memberLabels"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()
        return FamilyGroup(
            id = id,
            ownerId = ownerId,
            name = name,
            memberUids = uids,
            members = parseMemberLabels(uids, rawLabels)
        )
    }

    private fun DocumentSnapshot.toDomainFamilyInvitation(): FamilyInvitation? {
        val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val familyId = data["familyId"] as? String ?: return null
        val familyName = data["familyName"] as? String ?: return null
        val inviterUid = data["inviterUid"] as? String ?: return null
        val inviterName = data["inviterName"] as? String ?: return null
        val inviteeEmail = data["inviteeEmail"] as? String ?: return null
        val statusRaw = data["status"] as? String
        val status = FamilyInvitationStatus.entries.firstOrNull { it.name == statusRaw }
            ?: FamilyInvitationStatus.PENDING
        return FamilyInvitation(
            id = id,
            familyId = familyId,
            familyName = familyName,
            inviterUid = inviterUid,
            inviterName = inviterName,
            inviteeEmail = inviteeEmail,
            inviteeUid = data["inviteeUid"] as? String,
            status = status
        )
    }

    private fun DocumentSnapshot.toDomainSharedFamilyRecord(): SharedFamilyRecord? {
        val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val familyId = data["familyId"] as? String ?: return null
        val ownerId = data["ownerId"] as? String ?: return null
        val ownerName = data["ownerName"] as? String ?: return null
        val typeRaw = data["type"] as? String
        val type = TransactionType.entries.firstOrNull { it.name == typeRaw } ?: TransactionType.EXPENSE
        val amount = (data["amountRupiah"] as? Number)?.toLong() ?: return null
        val dateDay = (data["dateEpochDay"] as? Number)?.toLong() ?: return null
        val memberUids = (data["memberUids"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()
        return SharedFamilyRecord(
            id = id,
            familyId = familyId,
            ownerId = ownerId,
            ownerName = ownerName,
            sourceTransactionId = data["sourceTransactionId"] as? String,
            type = type,
            amountRupiah = amount,
            categoryName = (data["categoryName"] as? String).orEmpty(),
            dateEpochDay = dateDay,
            note = (data["note"] as? String).orEmpty(),
            memberUids = memberUids
        )
    }
}
