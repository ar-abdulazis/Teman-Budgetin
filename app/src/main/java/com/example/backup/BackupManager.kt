package com.example.backup

import android.content.Context
import com.example.calculation.DateUtils
import com.example.model.AssetItem
import com.example.model.BackupPayloadSummary
import com.example.model.BudgetItem
import com.example.model.Category
import com.example.model.CategoryIncomeRole
import com.example.model.CurrencyOption
import com.example.model.DebtItem
import com.example.model.DebtKind
import com.example.model.DebtPayment
import com.example.model.DebtPriority
import com.example.model.GoalContribution
import com.example.model.GoalItem
import com.example.model.RecurrenceFrequency
import com.example.model.ResetLogItem
import com.example.model.ShoppingItem
import com.example.model.ShoppingPeriod
import com.example.model.ThemePreference
import com.example.model.Transaction
import com.example.model.TransactionNature
import com.example.model.TransactionResetScope
import com.example.model.TransactionType
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class BackupSnapshotData(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val displayName: String = "Pengguna Teman Budgetin",
    val currencyCode: String = CurrencyOption.IDR.code,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val categories: List<Category> = emptyList(),
    val transactions: List<Transaction> = emptyList(),
    val budgets: List<BudgetItem> = emptyList(),
    val debts: List<DebtItem> = emptyList(),
    val debtPayments: List<DebtPayment> = emptyList(),
    val goals: List<GoalItem> = emptyList(),
    val goalContributions: List<GoalContribution> = emptyList(),
    val shoppingItems: List<ShoppingItem> = emptyList(),
    val assets: List<AssetItem> = emptyList(),
    val resetLogs: List<ResetLogItem> = emptyList()
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

object BackupManager {

    /**
     * Generates a JSON backup containing ONLY financial records & non-sensitive display settings.
     * Passwords, hashes, auth tokens, and credentials are NEVER included.
     */
    fun exportToJson(data: BackupSnapshotData): String {
        val root = JSONObject()
        root.put("schemaVersion", data.schemaVersion)
        root.put("appName", "Teman Budgetin")
        root.put("exportedAtMillis", data.exportedAtMillis)
        root.put("containsCredentials", false)

        val profileObj = JSONObject().apply {
            put("displayName", data.displayName.take(80))
            put("currencyCode", data.currencyCode)
            put("themePreference", data.themePreference.name)
            put("notificationsEnabled", data.notificationsEnabled)
        }
        root.put("profileSettings", profileObj)

        val categoriesArr = JSONArray()
        data.categories.forEach { c ->
            categoriesArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("type", c.type.name)
                    put("colorHex", c.colorHex)
                    put("iconKey", c.iconKey)
                    put("isArchived", c.isArchived)
                    put("isBuiltIn", c.isBuiltIn)
                    put("incomeRole", c.incomeRole.name)
                }
            )
        }
        root.put("categories", categoriesArr)

        val txArr = JSONArray()
        data.transactions.filterNot { it.isDemoData }.forEach { tx ->
            txArr.put(
                JSONObject().apply {
                    put("id", tx.id)
                    put("type", tx.type.name)
                    put("amountRupiah", tx.amountRupiah)
                    put("categoryId", tx.categoryId)
                    put("accountId", tx.accountId)
                    put("dateEpochDay", tx.dateEpochDay)
                    put("note", tx.note)
                    put("isRecurring", tx.isRecurring)
                    if (tx.recurrenceFrequency != null) put("recurrenceFrequency", tx.recurrenceFrequency.name)
                    if (tx.nextDueEpochDay != null) put("nextDueEpochDay", tx.nextDueEpochDay)
                    put("nature", tx.nature.name)
                    if (tx.linkedDebtId != null) put("linkedDebtId", tx.linkedDebtId)
                    if (tx.linkedGoalId != null) put("linkedGoalId", tx.linkedGoalId)
                }
            )
        }
        root.put("transactions", txArr)

        val budgetArr = JSONArray()
        data.budgets.filterNot { it.isDemoData }.forEach { b ->
            budgetArr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("categoryId", b.categoryId)
                    put("limitRupiah", b.limitRupiah)
                }
            )
        }
        root.put("budgets", budgetArr)

        val debtArr = JSONArray()
        data.debts.filterNot { it.isDemoData }.forEach { d ->
            debtArr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("kind", d.kind.name)
                    put("partyName", d.partyName)
                    put("initialPrincipalRupiah", d.initialPrincipalRupiah)
                    if (d.dueDateEpochDay != null) put("dueDateEpochDay", d.dueDateEpochDay)
                    put("scheduleLabel", d.scheduleLabel)
                    put("note", d.note)
                    put("priority", d.priority.name)
                    if (d.monthlyInterestPercent != null) put("monthlyInterestPercent", d.monthlyInterestPercent)
                    if (d.latePenaltyRupiah != null) put("latePenaltyRupiah", d.latePenaltyRupiah)
                    if (d.minimumPaymentRupiah != null) put("minimumPaymentRupiah", d.minimumPaymentRupiah)
                }
            )
        }
        root.put("debts", debtArr)

        val dpArr = JSONArray()
        data.debtPayments.filterNot { it.isDemoData }.forEach { p ->
            dpArr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("debtId", p.debtId)
                    put("amountRupiah", p.amountRupiah)
                    put("paidDateEpochDay", p.paidDateEpochDay)
                    put("note", p.note)
                }
            )
        }
        root.put("debtPayments", dpArr)

        val goalArr = JSONArray()
        data.goals.filterNot { it.isDemoData }.forEach { g ->
            goalArr.put(
                JSONObject().apply {
                    put("id", g.id)
                    put("title", g.title)
                    put("categoryLabel", g.categoryLabel)
                    put("targetRupiah", g.targetRupiah)
                    if (g.targetDateEpochDay != null) put("targetDateEpochDay", g.targetDateEpochDay)
                }
            )
        }
        root.put("goals", goalArr)

        val gcArr = JSONArray()
        data.goalContributions.filterNot { it.isDemoData }.forEach { c ->
            gcArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("goalId", c.goalId)
                    put("amountRupiah", c.amountRupiah)
                    put("dateEpochDay", c.dateEpochDay)
                    put("note", c.note)
                }
            )
        }
        root.put("goalContributions", gcArr)

        val shopArr = JSONArray()
        data.shoppingItems.filterNot { it.isDemoData }.forEach { s ->
            shopArr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("quantityLabel", s.quantityLabel)
                    put("estimatedPriceRupiah", s.estimatedPriceRupiah)
                    put("categoryId", s.categoryId)
                    put("period", s.period.name)
                    put("isPurchased", s.isPurchased)
                    if (s.convertedTransactionId != null) put("convertedTransactionId", s.convertedTransactionId)
                    put("createdAtEpochDay", s.createdAtEpochDay)
                }
            )
        }
        root.put("shoppingItems", shopArr)

        val assetArr = JSONArray()
        data.assets.filterNot { it.isDemoData }.forEach { a ->
            assetArr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("categoryLabel", a.categoryLabel)
                    put("ownerName", a.ownerName)
                    if (a.purchaseDateEpochDay != null) put("purchaseDateEpochDay", a.purchaseDateEpochDay)
                    put("purchasePriceRupiah", a.purchasePriceRupiah)
                    put("currentEstimatedValueRupiah", a.currentEstimatedValueRupiah)
                    put("note", a.note)
                }
            )
        }
        root.put("assets", assetArr)

        val logArr = JSONArray()
        data.resetLogs.filterNot { it.isDemoLog }.forEach { log ->
            logArr.put(
                JSONObject().apply {
                    put("id", log.id)
                    put("scope", log.scope.name)
                    put("periodLabel", log.periodLabel)
                    put("deletedCount", log.deletedCount)
                    put("totalAmountRupiah", log.totalAmountRupiah)
                    put("snapshotJson", log.snapshotJson)
                    put("wasUndone", log.wasUndone)
                    put("createdAtMillis", log.createdAtMillis)
                }
            )
        }
        root.put("resetLogs", logArr)

        return root.toString(2)
    }

    fun inspectBackup(rawJson: String): Result<BackupPayloadSummary> {
        return parseFromJson(rawJson).map { data ->
            BackupPayloadSummary(
                schemaVersion = data.schemaVersion,
                exportedAtMillis = data.exportedAtMillis,
                displayName = data.displayName,
                currencyCode = data.currencyCode,
                transactionCount = data.transactions.size,
                budgetCount = data.budgets.size,
                debtCount = data.debts.size,
                debtPaymentCount = data.debtPayments.size,
                goalCount = data.goals.size,
                goalContributionCount = data.goalContributions.size,
                shoppingCount = data.shoppingItems.size,
                categoryCount = data.categories.size,
                assetCount = data.assets.size,
                rawJson = rawJson
            )
        }
    }

    fun parseFromJson(rawJson: String): Result<BackupSnapshotData> {
        return runCatching {
            require(rawJson.isNotBlank()) { "Berkas cadangan kosong." }
            val root = JSONObject(rawJson)
            val schemaVersion = root.optInt("schemaVersion", 0)
            require(schemaVersion >= 1) { "Format berkas cadangan Teman Budgetin tidak dikenali." }

            val profileObj = root.optJSONObject("profileSettings")
            val displayName = profileObj?.optString("displayName", "Pengguna Teman Budgetin")
                ?.takeIf { it.isNotBlank() } ?: "Pengguna Teman Budgetin"
            val currencyCode = profileObj?.optString("currencyCode", CurrencyOption.IDR.code)
                ?: CurrencyOption.IDR.code
            val themePref = runCatching {
                ThemePreference.valueOf(
                    profileObj?.optString("themePreference", ThemePreference.SYSTEM.name)
                        ?: ThemePreference.SYSTEM.name
                )
            }.getOrDefault(ThemePreference.SYSTEM)
            val notificationsEnabled = profileObj?.optBoolean("notificationsEnabled", true) ?: true

            val categories = buildList {
                val arr = root.optJSONArray("categories") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val name = o.optString("name", "").trim()
                    if (id.isBlank() || name.isBlank()) continue
                    add(
                        Category(
                            id = id,
                            name = name,
                            type = runCatching { TransactionType.valueOf(o.optString("type")) }
                                .getOrDefault(TransactionType.EXPENSE),
                            colorHex = o.optLong("colorHex", 0xFF0F766EL),
                            iconKey = o.optString("iconKey", "receipt"),
                            isArchived = o.optBoolean("isArchived", false),
                            isBuiltIn = o.optBoolean("isBuiltIn", false),
                            incomeRole = runCatching {
                                CategoryIncomeRole.valueOf(o.optString("incomeRole"))
                            }.getOrDefault(CategoryIncomeRole.REGULAR_INCOME)
                        )
                    )
                }
            }

            val transactions = buildList {
                val arr = root.optJSONArray("transactions") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val amount = o.optLong("amountRupiah", 0L)
                    val dateDay = o.optLong("dateEpochDay", 0L)
                    if (id.isBlank() || amount <= 0L || dateDay <= 0L) continue
                    val freq = o.optString("recurrenceFrequency", "")
                        .takeIf { it.isNotBlank() }
                        ?.let { runCatching { RecurrenceFrequency.valueOf(it) }.getOrNull() }
                    val nextDue = if (o.has("nextDueEpochDay") && !o.isNull("nextDueEpochDay")) {
                        o.optLong("nextDueEpochDay")
                    } else null
                    add(
                        Transaction(
                            id = id,
                            type = runCatching { TransactionType.valueOf(o.optString("type")) }
                                .getOrDefault(TransactionType.EXPENSE),
                            amountRupiah = amount,
                            categoryId = o.optString("categoryId", "cat_other"),
                            accountId = o.optString("accountId", "acc_cash"),
                            dateEpochDay = dateDay,
                            note = o.optString("note", ""),
                            isRecurring = o.optBoolean("isRecurring", false),
                            recurrenceFrequency = freq,
                            nextDueEpochDay = nextDue,
                            isDemoData = false,
                            nature = runCatching { TransactionNature.valueOf(o.optString("nature")) }
                                .getOrDefault(TransactionNature.STANDARD),
                            linkedDebtId = o.optString("linkedDebtId", "").takeIf { it.isNotBlank() },
                            linkedGoalId = o.optString("linkedGoalId", "").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }

            val budgets = buildList {
                val arr = root.optJSONArray("budgets") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val catId = o.optString("categoryId", "").trim()
                    val limit = o.optLong("limitRupiah", 0L)
                    if (id.isBlank() || catId.isBlank() || limit <= 0L) continue
                    add(BudgetItem(id = id, categoryId = catId, limitRupiah = limit, isDemoData = false))
                }
            }

            val debts = buildList {
                val arr = root.optJSONArray("debts") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val party = o.optString("partyName", "").trim()
                    val principal = o.optLong("initialPrincipalRupiah", 0L)
                    if (id.isBlank() || party.isBlank() || principal <= 0L) continue
                    add(
                        DebtItem(
                            id = id,
                            kind = runCatching { DebtKind.valueOf(o.optString("kind")) }
                                .getOrDefault(DebtKind.DEBT),
                            partyName = party,
                            initialPrincipalRupiah = principal,
                            dueDateEpochDay = if (o.has("dueDateEpochDay") && !o.isNull("dueDateEpochDay")) o.optLong("dueDateEpochDay") else null,
                            scheduleLabel = o.optString("scheduleLabel", "Bulanan"),
                            note = o.optString("note", ""),
                            isDemoData = false,
                            priority = runCatching { DebtPriority.valueOf(o.optString("priority")) }
                                .getOrDefault(DebtPriority.MEDIUM),
                            monthlyInterestPercent = if (o.has("monthlyInterestPercent") && !o.isNull("monthlyInterestPercent")) o.optDouble("monthlyInterestPercent") else null,
                            latePenaltyRupiah = if (o.has("latePenaltyRupiah") && !o.isNull("latePenaltyRupiah")) o.optLong("latePenaltyRupiah") else null,
                            minimumPaymentRupiah = if (o.has("minimumPaymentRupiah") && !o.isNull("minimumPaymentRupiah")) o.optLong("minimumPaymentRupiah") else null
                        )
                    )
                }
            }

            val debtPayments = buildList {
                val arr = root.optJSONArray("debtPayments") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val debtId = o.optString("debtId", "").trim()
                    val amt = o.optLong("amountRupiah", 0L)
                    if (id.isBlank() || debtId.isBlank() || amt <= 0L) continue
                    add(
                        DebtPayment(
                            id = id,
                            debtId = debtId,
                            amountRupiah = amt,
                            paidDateEpochDay = o.optLong("paidDateEpochDay", DateUtils.todayEpochDay()),
                            note = o.optString("note", ""),
                            isDemoData = false
                        )
                    )
                }
            }

            val goals = buildList {
                val arr = root.optJSONArray("goals") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val title = o.optString("title", "").trim()
                    val target = o.optLong("targetRupiah", 0L)
                    if (id.isBlank() || title.isBlank() || target <= 0L) continue
                    add(
                        GoalItem(
                            id = id,
                            title = title,
                            categoryLabel = o.optString("categoryLabel", "Tabungan"),
                            targetRupiah = target,
                            targetDateEpochDay = if (o.has("targetDateEpochDay") && !o.isNull("targetDateEpochDay")) o.optLong("targetDateEpochDay") else null,
                            isDemoData = false
                        )
                    )
                }
            }

            val goalContributions = buildList {
                val arr = root.optJSONArray("goalContributions") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val goalId = o.optString("goalId", "").trim()
                    val amt = o.optLong("amountRupiah", 0L)
                    if (id.isBlank() || goalId.isBlank() || amt <= 0L) continue
                    add(
                        GoalContribution(
                            id = id,
                            goalId = goalId,
                            amountRupiah = amt,
                            dateEpochDay = o.optLong("dateEpochDay", DateUtils.todayEpochDay()),
                            note = o.optString("note", ""),
                            isDemoData = false
                        )
                    )
                }
            }

            val shoppingItems = buildList {
                val arr = root.optJSONArray("shoppingItems") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val name = o.optString("name", "").trim()
                    val price = o.optLong("estimatedPriceRupiah", 0L)
                    if (id.isBlank() || name.isBlank() || price <= 0L) continue
                    add(
                        ShoppingItem(
                            id = id,
                            name = name,
                            quantityLabel = o.optString("quantityLabel", "1 unit"),
                            estimatedPriceRupiah = price,
                            categoryId = o.optString("categoryId", "cat_groceries"),
                            period = runCatching { ShoppingPeriod.valueOf(o.optString("period")) }
                                .getOrDefault(ShoppingPeriod.DAILY),
                            isPurchased = o.optBoolean("isPurchased", false),
                            convertedTransactionId = o.optString("convertedTransactionId", "").takeIf { it.isNotBlank() },
                            isDemoData = false,
                            createdAtEpochDay = o.optLong("createdAtEpochDay", DateUtils.todayEpochDay())
                        )
                    )
                }
            }

            val assets = buildList {
                val arr = root.optJSONArray("assets") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val name = o.optString("name", "").trim()
                    if (id.isBlank() || name.isBlank()) continue
                    add(
                        AssetItem(
                            id = id,
                            name = name,
                            categoryLabel = o.optString("categoryLabel", "Aset Keluarga"),
                            ownerName = o.optString("ownerName", "Keluarga"),
                            purchaseDateEpochDay = if (o.has("purchaseDateEpochDay") && !o.isNull("purchaseDateEpochDay")) o.optLong("purchaseDateEpochDay") else null,
                            purchasePriceRupiah = o.optLong("purchasePriceRupiah", 0L),
                            currentEstimatedValueRupiah = o.optLong("currentEstimatedValueRupiah", 0L),
                            note = o.optString("note", ""),
                            isDemoData = false
                        )
                    )
                }
            }

            val resetLogs = buildList {
                val arr = root.optJSONArray("resetLogs") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    if (id.isBlank()) continue
                    add(
                        ResetLogItem(
                            id = id,
                            scope = runCatching { TransactionResetScope.valueOf(o.optString("scope")) }
                                .getOrDefault(TransactionResetScope.ALL),
                            periodLabel = o.optString("periodLabel", ""),
                            deletedCount = o.optInt("deletedCount", 0),
                            totalAmountRupiah = o.optLong("totalAmountRupiah", 0L),
                            snapshotJson = o.optString("snapshotJson", "[]"),
                            wasUndone = o.optBoolean("wasUndone", false),
                            isDemoLog = false,
                            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }

            BackupSnapshotData(
                schemaVersion = schemaVersion,
                exportedAtMillis = root.optLong("exportedAtMillis", System.currentTimeMillis()),
                displayName = displayName,
                currencyCode = currencyCode,
                themePreference = themePref,
                notificationsEnabled = notificationsEnabled,
                categories = categories,
                transactions = transactions,
                budgets = budgets,
                debts = debts,
                debtPayments = debtPayments,
                goals = goals,
                goalContributions = goalContributions,
                shoppingItems = shoppingItems,
                assets = assets,
                resetLogs = resetLogs
            )
        }
    }

    fun transactionFingerprint(tx: Transaction): String =
        listOf(
            tx.type.name,
            tx.amountRupiah.toString(),
            tx.categoryId.trim(),
            tx.accountId.trim(),
            tx.dateEpochDay.toString(),
            tx.note.trim().lowercase()
        ).joinToString("|")

    /**
     * Merges incoming backup transactions against existing ones without creating duplicates:
     * skips any transaction whose stable ID OR exact transaction fingerprint already exists.
     */
    fun deduplicateTransactionsForMerge(
        existing: List<Transaction>,
        incoming: List<Transaction>
    ): Pair<List<Transaction>, Int> {
        val existingIds = existing.map { it.id }.toMutableSet()
        val existingFingerprints = existing.map { transactionFingerprint(it) }.toMutableSet()
        val toInsert = mutableListOf<Transaction>()
        var skippedDuplicates = 0
        for (tx in incoming) {
            val fp = transactionFingerprint(tx)
            if (tx.id in existingIds || fp in existingFingerprints) {
                skippedDuplicates++
            } else {
                existingIds.add(tx.id)
                existingFingerprints.add(fp)
                toInsert.add(tx.copy(isDemoData = false))
            }
        }
        return toInsert to skippedDuplicates
    }

    /**
     * Automatically persists a credential-free local JSON safety copy in app-internal storage
     * (`filesDir/safety_backups/`) before any overwrite action such as conflict resolution
     * or full backup replacement.
     */
    fun saveInternalSafetyBackup(
        context: Context,
        rawJson: String,
        prefix: String = "pre_overwrite"
    ): Result<String> {
        return runCatching {
            require(rawJson.isNotBlank()) { "Isi cadangan kosong." }
            val dir = File(context.filesDir, "safety_backups")
            if (!dir.exists()) {
                check(dir.mkdirs()) { "Gagal membuat direktori cadangan aman." }
            }
            val safePrefix = prefix.replace(Regex("[^a-zA-Z0-9_]"), "_").take(32).ifBlank { "auto" }
            val fileName = "cadangan_${safePrefix}_${System.currentTimeMillis()}.json"
            val target = File(dir, fileName)
            target.writeText(rawJson, Charsets.UTF_8)

            // Keep the 20 most recent safety backups so internal storage remains bounded
            val existing = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
                ?.sortedByDescending { it.lastModified() }
                ?: emptyList()
            existing.drop(20).forEach { old -> old.delete() }

            "safety_backups/$fileName"
        }
    }

    fun listInternalSafetyBackups(context: Context): List<File> {
        val dir = File(context.filesDir, "safety_backups")
        if (!dir.exists()) return emptyList()
        return dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }
}
