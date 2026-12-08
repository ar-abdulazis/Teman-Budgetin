package com.example.data.remote

import android.content.Context
import android.util.Patterns
import com.example.data.local.AppPreferences
import com.example.model.AuthMethodType
import com.google.firebase.Firebase
import com.google.firebase.auth.ActionCodeSettings
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Policy & validation helper for Username/Password Custom Token Authentication.
 *
 * SECURITY NOTES:
 * - Firebase Auth does NOT natively verify custom usernames + passwords.
 * - Custom username auth requires a dedicated secure server (e.g., Cloud Run / Cloud Functions)
 *   that enforces rate-limiting, normalizes usernames case-insensitively, verifies scrypt/argon2/bcrypt
 *   password hashes, and returns a Firebase Custom Token for `auth.signInWithCustomToken(token)`.
 * - No passwords or password hashes are EVER saved in Room, Firestore, SharedPreferences, or logs.
 */
object UsernameAuthPolicy {

    /**
     * Explicitly false because no custom username-token backend server is deployed in this build.
     * The UI stays honest with "Menunggu konfigurasi server" and never fakes local login.
     */
    const val IS_USERNAME_BACKEND_CONFIGURED: Boolean = false

    const val BACKEND_REQUIREMENTS_SUMMARY: String =
        "Autentikasi username memerlukan backend aman (verifikasi password hash scrypt/argon2, " +
            "batas percobaan login / rate-limit, indeks username lowercase unik, dan penerbitan " +
            "Firebase Custom Token). Saat ini endpoint server belum terpasang."

    private val USERNAME_REGEX = Regex("^[a-z0-9._]{3,24}$")

    fun normalizeUsername(raw: String): String = raw.trim().lowercase()

    fun validateUsername(raw: String): String? {
        val normalized = normalizeUsername(raw)
        return when {
            normalized.isBlank() -> "Username wajib diisi."
            normalized.length < 3 -> "Username minimal 3 karakter."
            normalized.length > 24 -> "Username maksimal 24 karakter."
            !USERNAME_REGEX.matches(normalized) ->
                "Username hanya boleh huruf kecil, angka, titik (.), atau garis bawah (_)."
            normalized.contains("..") -> "Username tidak boleh mengandung dua titik berurutan."
            else -> null
        }
    }

    fun validatePassword(password: String): String? {
        return when {
            password.length < 8 -> "Password minimal 8 karakter."
            password.none { it.isDigit() } || password.none { it.isLetter() } ->
                "Password harus memadukan huruf dan angka."
            else -> null
        }
    }

    fun validateRecoveryEmail(rawEmail: String): String? {
        val trimmed = rawEmail.trim()
        return if (trimmed.isBlank()) {
            null // Handled as recovery-unavailable warning before registration completes
        } else if (!Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
            "Format email pemulihan tidak valid."
        } else {
            null
        }
    }
}

sealed class EmailLinkResult {
    data class Sent(val targetEmail: String) : EmailLinkResult()
    data class SignedIn(val email: String, val isEmailVerified: Boolean) : EmailLinkResult()
    data class Linked(val email: String) : EmailLinkResult()
    data class CollisionRequiresManualLinking(val message: String) : EmailLinkResult()
    data class Error(val message: String, val isExpiredOrUsed: Boolean = false) : EmailLinkResult()
}

sealed class AccountActionResult {
    data class Success(val message: String) : AccountActionResult()
    data class RequiresReauthentication(val message: String) : AccountActionResult()
    data class Collision(val message: String) : AccountActionResult()
    data class Error(val message: String) : AccountActionResult()
}

object EmailAndAccountAuthHelper {

    private const val EMAIL_LINK_CONTINUE_URL =
        "https://gen-lang-client-0206169814.firebaseapp.com/auth-link"

    fun inspectLinkedMethods(user: FirebaseUser?): List<AuthMethodType> {
        if (user == null) return listOf(AuthMethodType.OFFLINE_LOCAL)
        val providerIds = user.providerData.map { it.providerId }.toSet()
        val methods = buildList {
            if ("google.com" in providerIds) add(AuthMethodType.GOOGLE)
            if ("password" in providerIds || "emailLink" in providerIds) add(AuthMethodType.EMAIL_LINK)
            if (providerIds.none { it == "google.com" || it == "password" || it == "emailLink" || it == "firebase" }) {
                add(AuthMethodType.USERNAME)
            }
        }
        return methods.ifEmpty { listOf(AuthMethodType.GOOGLE) }
    }

    fun hasPasswordProvider(user: FirebaseUser?): Boolean {
        if (user == null) return false
        return user.providerData.any { it.providerId == EmailAuthProvider.PROVIDER_ID }
    }

    suspend fun sendSignInEmailLink(
        context: Context,
        rawEmail: String,
        appPreferences: AppPreferences
    ): EmailLinkResult {
        val email = rawEmail.trim().lowercase()
        if (email.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            return EmailLinkResult.Error("Masukkan alamat email yang valid.")
        }
        return try {
            val actionCodeSettings = ActionCodeSettings.newBuilder()
                .setUrl(EMAIL_LINK_CONTINUE_URL)
                .setHandleCodeInApp(true)
                .setAndroidPackageName(context.packageName, false, null)
                .build()
            Firebase.auth.sendSignInLinkToEmail(email, actionCodeSettings).await()
            appPreferences.setPendingEmailForLink(email)
            EmailLinkResult.Sent(email)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthException) {
            EmailLinkResult.Error(mapFirebaseAuthException(e, isEmailLinkContext = true))
        } catch (e: Exception) {
            EmailLinkResult.Error(
                e.localizedMessage ?: "Gagal mengirim tautan masuk ke email. Periksa koneksi internet Anda."
            )
        }
    }

    fun isSignInWithEmailLink(link: String?): Boolean {
        if (link.isNullOrBlank()) return false
        return runCatching { Firebase.auth.isSignInWithEmailLink(link.trim()) }.getOrDefault(false)
    }

    suspend fun completeEmailLinkSignInOrLink(
        rawEmail: String,
        emailLink: String,
        appPreferences: AppPreferences
    ): EmailLinkResult {
        val email = rawEmail.trim().lowercase()
        val cleanLink = emailLink.trim()
        if (email.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            return EmailLinkResult.Error("Masukkan email yang sama dengan tujuan pengiriman tautan.")
        }
        if (!isSignInWithEmailLink(cleanLink)) {
            return EmailLinkResult.Error("Tautan yang ditempel bukan tautan masuk email Teman Budgetin yang valid.")
        }

        val currentUser = Firebase.auth.currentUser
        return try {
            if (currentUser != null) {
                val existingEmail = currentUser.email?.trim()?.lowercase()
                if (existingEmail != null && existingEmail != email) {
                    return EmailLinkResult.CollisionRequiresManualLinking(
                        "Email tautan ($email) berbeda dengan email akun aktif ($existingEmail). " +
                            "Untuk mencegah akun duplikat atau tertukar, keluar terlebih dahulu atau gunakan email akun yang sama."
                    )
                }
                val credential = EmailAuthProvider.getCredentialWithLink(email, cleanLink)
                currentUser.linkWithCredential(credential).await()
                appPreferences.setPendingEmailForLink(null)
                EmailLinkResult.Linked(email)
            } else {
                val result = Firebase.auth.signInWithEmailLink(email, cleanLink).await()
                appPreferences.setPendingEmailForLink(null)
                appPreferences.setOfflineSessionActive(false)
                val user = result.user
                EmailLinkResult.SignedIn(
                    email = user?.email ?: email,
                    isEmailVerified = user?.isEmailVerified ?: false
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthUserCollisionException) {
            EmailLinkResult.CollisionRequiresManualLinking(
                "Email ini sudah terhubung dengan akun atau metode masuk lain. " +
                    "Masuk dengan metode yang sudah ada lalu hubungkan penyedia login dari halaman Profil agar data tidak terduplikasi."
            )
        } catch (e: FirebaseAuthException) {
            val code = e.errorCode
            val expiredOrUsed = code == "ERROR_EXPIRED_ACTION_CODE" || code == "ERROR_INVALID_ACTION_CODE"
            EmailLinkResult.Error(mapFirebaseAuthException(e, isEmailLinkContext = true), isExpiredOrUsed = expiredOrUsed)
        } catch (e: Exception) {
            EmailLinkResult.Error(e.localizedMessage ?: "Gagal memverifikasi tautan masuk email.")
        }
    }

    suspend fun updateDisplayName(user: FirebaseUser, newName: String): AccountActionResult {
        val clean = newName.trim().take(80)
        if (clean.isBlank()) return AccountActionResult.Error("Nama tampilan tidak boleh kosong.")
        return try {
            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(clean)
                .build()
            user.updateProfile(profileUpdates).await()
            AccountActionResult.Success("Nama tampilan diperbarui menjadi $clean.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AccountActionResult.Error(e.localizedMessage ?: "Gagal memperbarui nama tampilan.")
        }
    }

    suspend fun sendEmailVerification(user: FirebaseUser): AccountActionResult {
        if (user.email.isNullOrBlank()) {
            return AccountActionResult.Error("Akun ini belum memiliki alamat email.")
        }
        return try {
            user.sendEmailVerification().await()
            AccountActionResult.Success("Tautan verifikasi email dikirim ke ${user.email}.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AccountActionResult.Error(e.localizedMessage ?: "Gagal mengirim email verifikasi.")
        }
    }

    suspend fun sendPasswordResetEmail(user: FirebaseUser): AccountActionResult {
        val email = user.email?.trim()
        if (email.isNullOrBlank()) {
            return AccountActionResult.Error("Tidak ada email terdaftar untuk mengirim tautan reset password.")
        }
        if (!hasPasswordProvider(user)) {
            return AccountActionResult.Error(
                "Akun Anda menggunakan metode masuk tanpa password (Google / Tautan Email). " +
                    "Pengaturan kata sandi dikelola oleh penyedia login terkait."
            )
        }
        return try {
            Firebase.auth.sendPasswordResetEmail(email).await()
            AccountActionResult.Success("Tautan reset password dikirim ke $email.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AccountActionResult.Error(e.localizedMessage ?: "Gagal mengirim tautan reset password.")
        }
    }

    suspend fun updatePassword(user: FirebaseUser, newPassword: String): AccountActionResult {
        if (!hasPasswordProvider(user)) {
            return AccountActionResult.Error("Akun Anda tidak memakai login password.")
        }
        val validation = UsernameAuthPolicy.validatePassword(newPassword)
        if (validation != null) return AccountActionResult.Error(validation)
        return try {
            user.updatePassword(newPassword).await()
            AccountActionResult.Success("Password akun berhasil diperbarui.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            AccountActionResult.RequiresReauthentication(
                "Demi keamanan, silakan autentikasi ulang sesi Anda sebelum mengubah password."
            )
        } catch (e: Exception) {
            AccountActionResult.Error(e.localizedMessage ?: "Gagal memperbarui password.")
        }
    }

    suspend fun deleteAuthAccount(user: FirebaseUser): AccountActionResult {
        return try {
            user.delete().await()
            AccountActionResult.Success("Akun autentikasi berhasil dihapus.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            AccountActionResult.RequiresReauthentication(
                "Penghapusan akun memerlukan autentikasi ulang terbaru. Silakan verifikasi ulang dengan Google terlebih dahulu."
            )
        } catch (e: Exception) {
            AccountActionResult.Error(e.localizedMessage ?: "Gagal menghapus akun autentikasi.")
        }
    }

    private fun mapFirebaseAuthException(e: FirebaseAuthException, isEmailLinkContext: Boolean): String {
        return when (e.errorCode) {
            "ERROR_EXPIRED_ACTION_CODE" ->
                "Tautan masuk sudah kedaluwarsa. Minta tautan baru dan buka dalam waktu yang ditentukan."
            "ERROR_INVALID_ACTION_CODE" ->
                "Tautan masuk tidak valid atau sudah pernah dipakai. Silakan kirim ulang tautan baru."
            "ERROR_OPERATION_NOT_ALLOWED" -> if (isEmailLinkContext) {
                "Login Tautan Email belum diaktifkan di Firebase Console. Aktifkan 'Email/Password' dan 'Email link (passwordless sign-in)' pada proyek Firebase Anda."
            } else {
                "Metode autentikasi ini belum diaktifkan di server Firebase."
            }
            "ERROR_USER_DISABLED" -> "Akun ini dinonaktifkan oleh pengelola."
            "ERROR_INVALID_EMAIL" -> "Format alamat email tidak valid."
            "ERROR_TOO_MANY_REQUESTS" -> "Terlalu banyak percobaan. Tunggu beberapa menit sebelum mencoba lagi."
            else -> e.localizedMessage ?: "Autentikasi gagal. Periksa kembali koneksi dan data Anda."
        }
    }
}
