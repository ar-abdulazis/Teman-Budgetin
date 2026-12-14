package com.example.model

enum class AuthMethodType(val label: String) {
    GOOGLE("Google"),
    EMAIL_LINK("Tautan Email (Tanpa Password)"),
    USERNAME("Username & Password (Custom Token)"),
    OFFLINE_LOCAL("Profil Offline Lokal")
}

enum class SyncStateStatus(val label: String) {
    SYNCED("Tersinkron"),
    PENDING_SYNC("Menunggu sinkronisasi"),
    FAILED("Gagal disinkronkan"),
    DEVICE_ONLY("Hanya tersimpan di perangkat"),
    CONFLICT("Perlu penyesuaian"),
    UNCERTAIN("Belum dapat dipastikan"),
    DEMO("Mode Demo")
}

enum class SyncConflictAction {
    USE_LOCAL,
    USE_CLOUD,
    KEEP_BOTH
}

enum class BackupRestoreMode {
    MERGE,
    REPLACE
}

enum class CurrencyOption(val code: String, val symbol: String, val label: String) {
    IDR("IDR", "Rp", "Rupiah Indonesia (IDR / Rp)"),
    USD("USD", "$", "Dolar Amerika Serikat (USD / $)"),
    SGD("SGD", "S$", "Dolar Singapura (SGD / S$)"),
    MYR("MYR", "RM", "Ringgit Malaysia (MYR / RM)")
}

data class UserProfileState(
    val uid: String = "",
    val isOfflineProfile: Boolean = true,
    val displayName: String = "Pengguna Lokal",
    val username: String? = null,
    val email: String? = null,
    val isEmailVerified: Boolean = false,
    val photoUri: String? = null,
    val linkedMethods: List<AuthMethodType> = listOf(AuthMethodType.OFFLINE_LOCAL),
    val currency: CurrencyOption = CurrencyOption.IDR,
    val notificationsEnabled: Boolean = true,
    val dueDebtReminderEnabled: Boolean = true,
    val recurringReminderEnabled: Boolean = true,
    val notificationDigestFrequency: NotificationDigestFrequency = NotificationDigestFrequency.DAILY,
    val spendingAlertThresholdRupiah: Long = 0L,
    val budgetAlertEnabled: Boolean = true,
    val nonEssentialSurgeAlertEnabled: Boolean = true,
    val syncStatus: SyncStateStatus = SyncStateStatus.DEVICE_ONLY,
    val syncedCount: Int = 0,
    val pendingSyncCount: Int = 0,
    val failedCount: Int = 0,
    val deviceOnlyCount: Int = 0,
    val conflictCount: Int = 0,
    val lastSyncedAtMillis: Long? = null,
    val lastSafetyBackupLabel: String? = null
)

data class SyncEntityStatusItem(
    val entityKey: String,
    val entityType: String,
    val entityTypeLabel: String,
    val entityId: String,
    val title: String,
    val subtitle: String,
    val status: SyncStateStatus,
    val failureReason: String? = null,
    val updatedAtMillis: Long = 0L,
    val lastSyncedAtMillis: Long? = null,
    val canRetry: Boolean = false
)

data class LocalDataMergeSummary(
    val transactionCount: Int = 0,
    val budgetCount: Int = 0,
    val debtCount: Int = 0,
    val goalCount: Int = 0,
    val shoppingCount: Int = 0,
    val assetCount: Int = 0
) {
    val totalCount: Int
        get() = transactionCount + budgetCount + debtCount + goalCount + shoppingCount + assetCount
}

data class SyncConflictItem(
    val entityType: String,
    val entityId: String,
    val title: String,
    val localSummary: String,
    val cloudSummary: String,
    val entityTypeLabel: String = "Catatan"
)

data class BackupPayloadSummary(
    val schemaVersion: Int,
    val exportedAtMillis: Long,
    val displayName: String,
    val currencyCode: String,
    val transactionCount: Int,
    val budgetCount: Int,
    val debtCount: Int,
    val debtPaymentCount: Int,
    val goalCount: Int,
    val goalContributionCount: Int,
    val shoppingCount: Int,
    val categoryCount: Int,
    val assetCount: Int,
    val rawJson: String
) {
    val totalRecordCount: Int
        get() = transactionCount + budgetCount + debtCount + debtPaymentCount +
            goalCount + goalContributionCount + shoppingCount + assetCount
}
