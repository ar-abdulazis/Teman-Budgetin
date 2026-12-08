package com.example.data.remote

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
    val currentUser = auth?.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun extractFriendlyFirestoreError(exception: Throwable, fallbackMessage: String): String {
    val causes = generateSequence(exception) { it.cause }
    val firestoreException = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    val rootMessage = firestoreException?.message ?: exception.message ?: ""

    if (rootMessage.contains("Quota exceeded", ignoreCase = true)) {
        return "Batas kuota harian Firestore tercapai. Silakan coba lagi besok."
    }

    return when (firestoreException?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Akses ditolak oleh aturan keamanan Firestore. Pastikan akun dan izin data sudah sesuai."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Koneksi ke Cloud Firestore sedang tidak tersedia. Periksa jaringan Anda."
        FirebaseFirestoreException.Code.UNAUTHENTICATED ->
            "Sesi masuk telah berakhir. Silakan masuk ulang dengan akun Google Anda."
        else -> fallbackMessage
    }
}
