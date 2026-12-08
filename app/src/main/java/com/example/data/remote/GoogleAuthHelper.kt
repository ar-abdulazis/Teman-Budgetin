package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val auth = Firebase.auth
    trySend(auth.currentUser)
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    auth.addAuthStateListener(listener)
    awaitClose { auth.removeAuthStateListener(listener) }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    if (clientId.isBlank()) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(context, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Konfigurasi Google Sign-In belum tersedia (default_web_client_id tidak ditemukan).")
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onAuthError("Konteks tampilan tidak mendukung proses masuk Google.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Jenis kredensial yang diterima tidak sesuai.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Gagal masuk dengan akun Google.")
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

suspend fun linkGoogleToCurrentUser(
    context: Context,
    credentialManager: CredentialManager
): AccountActionResult {
    val currentUser = Firebase.auth.currentUser
        ?: return AccountActionResult.Error("Tidak ada akun aktif yang dapat ditautkan.")
    val clientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
        ?: return AccountActionResult.Error("Konfigurasi Google Sign-In belum tersedia.")
    val activity = context.findActivity()
        ?: return AccountActionResult.Error("Konteks layar tidak mendukung proses penautan Google.")

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    return try {
        val cred = credentialManager.getCredential(activity, request).credential
        if (cred !is CustomCredential || cred.type != TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            return AccountActionResult.Error("Kredensial Google tidak valid.")
        }
        val tokenCred = GoogleIdTokenCredential.createFrom(cred.data)
        val googleEmail = tokenCred.id.trim().lowercase()
        val currentEmail = currentUser.email?.trim()?.lowercase()
        if (!currentEmail.isNullOrBlank() && googleEmail.isNotBlank() && currentEmail != googleEmail) {
            return AccountActionResult.Collision(
                "Email Google ($googleEmail) berbeda dengan email akun saat ini ($currentEmail). " +
                    "Penghubungan dihentikan untuk mencegah pencampuran atau duplikasi akun."
            )
        }
        currentUser.linkWithCredential(GoogleAuthProvider.getCredential(tokenCred.idToken, null)).await()
        AccountActionResult.Success("Akun Google berhasil dihubungkan.")
    } catch (_: GetCredentialCancellationException) {
        AccountActionResult.Error("Penautan Google dibatalkan.")
    } catch (_: com.google.firebase.auth.FirebaseAuthUserCollisionException) {
        AccountActionResult.Collision(
            "Akun Google ini sudah terdaftar sebagai akun terpisah. Masuk langsung menggunakan Google atau gunakan email lain untuk menghindari duplikasi."
        )
    } catch (e: Exception) {
        AccountActionResult.Error(e.localizedMessage ?: "Gagal menghubungkan akun Google.")
    }
}

suspend fun reauthenticateWithGoogle(
    context: Context,
    credentialManager: CredentialManager
): AccountActionResult {
    val currentUser = Firebase.auth.currentUser
        ?: return AccountActionResult.Error("Tidak ada sesi akun aktif.")
    val clientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
        ?: return AccountActionResult.Error("Konfigurasi Google Sign-In belum tersedia.")
    val activity = context.findActivity()
        ?: return AccountActionResult.Error("Konteks layar tidak mendukung autentikasi ulang.")

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    return try {
        val cred = credentialManager.getCredential(activity, request).credential
        if (cred !is CustomCredential || cred.type != TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            return AccountActionResult.Error("Kredensial Google tidak valid.")
        }
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        currentUser.reauthenticate(GoogleAuthProvider.getCredential(token, null)).await()
        AccountActionResult.Success("Autentikasi ulang berhasil.")
    } catch (_: GetCredentialCancellationException) {
        AccountActionResult.Error("Autentikasi ulang dibatalkan.")
    } catch (e: Exception) {
        AccountActionResult.Error(e.localizedMessage ?: "Gagal melakukan autentikasi ulang.")
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
