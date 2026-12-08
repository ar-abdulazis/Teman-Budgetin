package com.example.export

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import com.example.calculation.RupiahFormatter
import com.example.model.FinancialReport
import com.example.model.TransactionType
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class GoogleSheetExportResult(
    val spreadsheetId: String,
    val spreadsheetUrl: String,
    val title: String
)

sealed class SheetsAuthorizationStep {
    data class Authorized(val accessToken: String) : SheetsAuthorizationStep()
    data class NeedsUserConsent(val intentSender: IntentSender) : SheetsAuthorizationStep()
    data class Failed(val message: String) : SheetsAuthorizationStep()
}

/**
 * Separate Google Sheets integration using Google Identity AuthorizationClient
 * with explicit user consent for spreadsheets and drive.file scopes.
 */
object GoogleSheetsExporter {

    private val SHEETS_SCOPES = listOf(
        Scope("https://www.googleapis.com/auth/spreadsheets"),
        Scope("https://www.googleapis.com/auth/drive.file")
    )

    suspend fun requestAuthorization(activity: Activity): SheetsAuthorizationStep {
        return try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(SHEETS_SCOPES)
                .build()
            val result = Identity.getAuthorizationClient(activity)
                .authorize(request)
                .await()
            val pendingIntent = result.pendingIntent
            val token = result.accessToken
            when {
                result.hasResolution() && pendingIntent != null -> {
                    SheetsAuthorizationStep.NeedsUserConsent(pendingIntent.intentSender)
                }
                !token.isNullOrBlank() -> {
                    SheetsAuthorizationStep.Authorized(token)
                }
                else -> {
                    SheetsAuthorizationStep.Failed("Token otorisasi Google Sheets tidak diterima.")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SheetsAuthorizationStep.Failed(
                e.localizedMessage ?: "Gagal meminta izin akses Google Sheets."
            )
        }
    }

    fun extractTokenFromConsentResult(context: Context, resultCode: Int, data: Intent?): Result<String> {
        if (resultCode != Activity.RESULT_OK) {
            return Result.failure(IllegalStateException("Izin Google Sheets dibatalkan oleh pengguna."))
        }
        return runCatching {
            val authResult = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            authResult.accessToken?.takeIf { it.isNotBlank() }
                ?: error("Akses Google Sheets belum disetujui.")
        }
    }

    suspend fun exportReportToGoogleSheets(
        accessToken: String,
        report: FinancialReport
    ): Result<GoogleSheetExportResult> = withContext(Dispatchers.IO) {
        try {
            val title = "Teman Budgetin - ${report.filter.label} (${report.periodLabel})"
            val createBody = JSONObject().apply {
                put("properties", JSONObject().apply {
                    put("title", title)
                })
                put(
                    "sheets",
                    JSONArray().apply {
                        put(JSONObject().put("properties", JSONObject().put("title", "Ringkasan")))
                        put(JSONObject().put("properties", JSONObject().put("title", "Transaksi")))
                    }
                )
            }

            val createdJson = postJson(
                urlStr = "https://sheets.googleapis.com/v4/spreadsheets",
                accessToken = accessToken,
                body = createBody
            )
            val spreadsheetId = createdJson.getString("spreadsheetId")
            val spreadsheetUrl = createdJson.optString(
                "spreadsheetUrl",
                "https://docs.google.com/spreadsheets/d/$spreadsheetId"
            )

            val summaryValues = JSONArray().apply {
                put(JSONArray(listOf("Laporan Keuangan Teman Budgetin")))
                put(JSONArray(listOf("Periode", "${report.filter.label}: ${report.periodLabel}")))
                put(JSONArray(listOf("Tanggal Dibuat", report.generatedDateLabel)))
                put(JSONArray(listOf("Sumber Data", report.sourceLabel)))
                put(JSONArray(emptyList<String>()))
                put(JSONArray(listOf("Ringkasan", "Nominal (IDR)", "Format Rupiah")))
                put(JSONArray(listOf("Total Pemasukan", report.totalIncome, RupiahFormatter.format(report.totalIncome))))
                put(JSONArray(listOf("Total Pengeluaran", report.totalExpense, RupiahFormatter.format(report.totalExpense))))
                put(JSONArray(listOf("Arus Kas Bersih", report.netCashFlow, RupiahFormatter.format(report.netCashFlow, includeSign = true))))
                put(JSONArray(emptyList<String>()))
                put(JSONArray(listOf("Kategori Pengeluaran", "Total (IDR)", "Persentase")))
                if (report.expenseBreakdowns.isEmpty()) {
                    put(JSONArray(listOf("Belum ada pengeluaran", 0L, "0%")))
                } else {
                    report.expenseBreakdowns.forEach { slice ->
                        put(
                            JSONArray(
                                listOf(
                                    slice.categoryName,
                                    slice.amountRupiah,
                                    String.format(Locale.US, "%.1f%%", slice.percentage)
                                )
                            )
                        )
                    }
                }
            }

            val txValues = JSONArray().apply {
                put(JSONArray(listOf("Tanggal", "Jenis", "Kategori", "Akun", "Nominal (IDR)", "Catatan")))
                if (report.rows.isEmpty()) {
                    put(JSONArray(listOf("Belum ada transaksi pada periode ini", "", "", "", 0L, "")))
                } else {
                    report.rows.forEach { row ->
                        val signed = if (row.type == TransactionType.INCOME) row.amountRupiah else -row.amountRupiah
                        put(
                            JSONArray(
                                listOf(
                                    row.dateLabel,
                                    row.typeLabel,
                                    row.categoryName,
                                    row.accountName,
                                    signed,
                                    row.note
                                )
                            )
                        )
                    }
                }
            }

            val batchUpdateBody = JSONObject().apply {
                put("valueInputOption", "USER_ENTERED")
                put(
                    "data",
                    JSONArray().apply {
                        put(
                            JSONObject().apply {
                                put("range", "Ringkasan!A1")
                                put("values", summaryValues)
                            }
                        )
                        put(
                            JSONObject().apply {
                                put("range", "Transaksi!A1")
                                put("values", txValues)
                            }
                        )
                    }
                )
            }

            postJson(
                urlStr = "https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values:batchUpdate",
                accessToken = accessToken,
                body = batchUpdateBody
            )

            Result.success(
                GoogleSheetExportResult(
                    spreadsheetId = spreadsheetId,
                    spreadsheetUrl = spreadsheetUrl,
                    title = title
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun postJson(
        urlStr: String,
        accessToken: String,
        body: JSONObject
    ): JSONObject {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 20_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        return try {
            conn.outputStream.use { os ->
                os.write(body.toString().toByteArray(Charsets.UTF_8))
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                if (code == 401 || code == 403) {
                    error("Izin Google Sheets belum aktif atau kedaluwarsa (HTTP $code). Silakan hubungkan ulang.")
                }
                error("Gagal mengirim data ke Google Sheets (HTTP $code): ${responseText.take(180)}")
            }
            JSONObject(responseText)
        } finally {
            conn.disconnect()
        }
    }
}
