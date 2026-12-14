package com.example.data.local

import android.content.Context
import com.example.model.CurrencyOption
import com.example.model.NotificationDigestFrequency
import com.example.model.ThemePreference

/**
 * Stores non-sensitive UI preferences, offline mode toggle, and display profile settings.
 * Passwords, password hashes, and auth credentials are NEVER stored here.
 */
class AppPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        "teman_budgetin_prefs",
        Context.MODE_PRIVATE
    )

    fun isDemoMode(): Boolean = prefs.getBoolean(KEY_DEMO_MODE, false)

    fun setDemoMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DEMO_MODE, enabled).apply()
    }

    fun isOfflineSessionActive(): Boolean = prefs.getBoolean(KEY_OFFLINE_SESSION_ACTIVE, false)

    fun setOfflineSessionActive(active: Boolean) {
        prefs.edit().putBoolean(KEY_OFFLINE_SESSION_ACTIVE, active).apply()
    }

    fun getThemePreference(): ThemePreference {
        val raw = prefs.getString(KEY_THEME_PREF, ThemePreference.SYSTEM.name)
        return runCatching { ThemePreference.valueOf(raw ?: ThemePreference.SYSTEM.name) }
            .getOrDefault(ThemePreference.SYSTEM)
    }

    fun setThemePreference(pref: ThemePreference) {
        prefs.edit().putString(KEY_THEME_PREF, pref.name).apply()
    }

    fun getCurrencyOption(): CurrencyOption {
        val raw = prefs.getString(KEY_CURRENCY_CODE, CurrencyOption.IDR.code)
        return CurrencyOption.entries.firstOrNull { it.code == raw } ?: CurrencyOption.IDR
    }

    fun setCurrencyOption(option: CurrencyOption) {
        prefs.edit().putString(KEY_CURRENCY_CODE, option.code).apply()
    }

    fun areNotificationsEnabled(): Boolean = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true)

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply()
    }

    fun isDueDebtReminderEnabled(): Boolean = prefs.getBoolean(KEY_DUE_DEBT_REMINDER, true)

    fun setDueDebtReminderEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DUE_DEBT_REMINDER, enabled).apply()
    }

    fun isRecurringReminderEnabled(): Boolean = prefs.getBoolean(KEY_RECURRING_REMINDER, true)

    fun setRecurringReminderEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_RECURRING_REMINDER, enabled).apply()
    }

    fun isOnboardingDismissed(): Boolean = prefs.getBoolean(KEY_ONBOARDING_DISMISSED, false)

    fun setOnboardingDismissed(dismissed: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DISMISSED, dismissed).apply()
    }

    fun getNotificationDigestFrequency(): NotificationDigestFrequency {
        val raw = prefs.getString(KEY_NOTIFICATION_DIGEST_FREQ, NotificationDigestFrequency.DAILY.name)
        return runCatching {
            NotificationDigestFrequency.valueOf(raw ?: NotificationDigestFrequency.DAILY.name)
        }.getOrDefault(NotificationDigestFrequency.DAILY)
    }

    fun setNotificationDigestFrequency(freq: NotificationDigestFrequency) {
        prefs.edit().putString(KEY_NOTIFICATION_DIGEST_FREQ, freq.name).apply()
    }

    fun getSpendingAlertThresholdRupiah(): Long =
        prefs.getLong(KEY_SPENDING_ALERT_THRESHOLD, 0L).coerceAtLeast(0L)

    fun setSpendingAlertThresholdRupiah(amountRupiah: Long) {
        prefs.edit().putLong(KEY_SPENDING_ALERT_THRESHOLD, amountRupiah.coerceAtLeast(0L)).apply()
    }

    fun isBudgetAlertEnabled(): Boolean = prefs.getBoolean(KEY_BUDGET_ALERT_ENABLED, true)

    fun setBudgetAlertEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BUDGET_ALERT_ENABLED, enabled).apply()
    }

    fun isNonEssentialSurgeAlertEnabled(): Boolean =
        prefs.getBoolean(KEY_NON_ESSENTIAL_ALERT_ENABLED, true)

    fun setNonEssentialSurgeAlertEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NON_ESSENTIAL_ALERT_ENABLED, enabled).apply()
    }

    fun getLastDigestNotifiedEpochDay(): Long = prefs.getLong(KEY_LAST_DIGEST_EPOCH_DAY, -1L)

    fun setLastDigestNotifiedEpochDay(epochDay: Long) {
        prefs.edit().putLong(KEY_LAST_DIGEST_EPOCH_DAY, epochDay).apply()
    }

    fun getLocalDisplayName(): String =
        prefs.getString(KEY_LOCAL_DISPLAY_NAME, "Profil Lokal") ?: "Profil Lokal"

    fun setLocalDisplayName(name: String) {
        prefs.edit().putString(KEY_LOCAL_DISPLAY_NAME, name.trim().ifBlank { "Profil Lokal" }.take(80)).apply()
    }

    fun getAvatarPhotoUri(): String? = prefs.getString(KEY_AVATAR_URI, null)

    fun setAvatarPhotoUri(uri: String?) {
        prefs.edit().apply {
            if (uri.isNullOrBlank()) remove(KEY_AVATAR_URI) else putString(KEY_AVATAR_URI, uri)
        }.apply()
    }

    fun getPendingEmailForLink(): String? = prefs.getString(KEY_PENDING_EMAIL_LINK, null)

    fun setPendingEmailForLink(email: String?) {
        prefs.edit().apply {
            if (email.isNullOrBlank()) remove(KEY_PENDING_EMAIL_LINK)
            else putString(KEY_PENDING_EMAIL_LINK, email.trim().lowercase())
        }.apply()
    }

    fun hasResolvedLocalMergeForUid(uid: String): Boolean {
        if (uid.isBlank()) return false
        val resolved = prefs.getStringSet(KEY_MERGED_DECIDED_UIDS, emptySet()) ?: emptySet()
        return uid in resolved
    }

    fun markLocalMergeResolvedForUid(uid: String) {
        if (uid.isBlank()) return
        val current = (prefs.getStringSet(KEY_MERGED_DECIDED_UIDS, emptySet()) ?: emptySet()).toMutableSet()
        current.add(uid)
        prefs.edit().putStringSet(KEY_MERGED_DECIDED_UIDS, current).apply()
    }

    fun getDefaultWalletId(): String? =
        prefs.getString(KEY_DEFAULT_WALLET_ID, null)?.takeIf { it.isNotBlank() }

    fun setDefaultWalletId(walletId: String?) {
        prefs.edit().apply {
            if (walletId.isNullOrBlank()) remove(KEY_DEFAULT_WALLET_ID)
            else putString(KEY_DEFAULT_WALLET_ID, walletId.trim())
        }.apply()
    }

    fun getLockedGoalAllocationIds(): Set<String> =
        (prefs.getStringSet(KEY_LOCKED_GOAL_ALLOCATIONS, emptySet()) ?: emptySet()).toSet()

    fun setGoalAllocationLocked(allocationId: String, locked: Boolean) {
        if (allocationId.isBlank()) return
        val current = (prefs.getStringSet(KEY_LOCKED_GOAL_ALLOCATIONS, emptySet()) ?: emptySet()).toMutableSet()
        if (locked) current.add(allocationId) else current.remove(allocationId)
        prefs.edit().putStringSet(KEY_LOCKED_GOAL_ALLOCATIONS, current).apply()
    }

    fun clearLocalProfileSettingsOnly() {
        prefs.edit()
            .remove(KEY_LOCAL_DISPLAY_NAME)
            .remove(KEY_AVATAR_URI)
            .remove(KEY_PENDING_EMAIL_LINK)
            .remove(KEY_DEFAULT_WALLET_ID)
            .putBoolean(KEY_OFFLINE_SESSION_ACTIVE, false)
            .apply()
    }

    companion object {
        private const val KEY_DEMO_MODE = "is_demo_mode"
        private const val KEY_OFFLINE_SESSION_ACTIVE = "offline_session_active"
        private const val KEY_THEME_PREF = "theme_preference"
        private const val KEY_CURRENCY_CODE = "currency_code"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_DUE_DEBT_REMINDER = "due_debt_reminder"
        private const val KEY_RECURRING_REMINDER = "recurring_reminder"
        private const val KEY_ONBOARDING_DISMISSED = "onboarding_dismissed"
        private const val KEY_NOTIFICATION_DIGEST_FREQ = "notification_digest_frequency"
        private const val KEY_SPENDING_ALERT_THRESHOLD = "spending_alert_threshold_rupiah"
        private const val KEY_BUDGET_ALERT_ENABLED = "budget_alert_enabled"
        private const val KEY_NON_ESSENTIAL_ALERT_ENABLED = "non_essential_alert_enabled"
        private const val KEY_LAST_DIGEST_EPOCH_DAY = "last_digest_notified_epoch_day"
        private const val KEY_LOCAL_DISPLAY_NAME = "local_display_name"
        private const val KEY_AVATAR_URI = "avatar_photo_uri"
        private const val KEY_PENDING_EMAIL_LINK = "pending_email_link"
        private const val KEY_MERGED_DECIDED_UIDS = "merged_decided_uids"
        private const val KEY_DEFAULT_WALLET_ID = "default_wallet_id"
        private const val KEY_LOCKED_GOAL_ALLOCATIONS = "locked_goal_allocation_ids"
    }
}
