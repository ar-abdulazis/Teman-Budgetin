package com.example.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.OutputStream

object FileShareHelper {

    fun writeToDocumentUri(
        context: Context,
        uri: Uri,
        writer: (OutputStream) -> Unit
    ): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            writer(stream)
        } ?: error("Tidak dapat membuka lokasi tujuan penyimpanan berkas.")
    }

    fun shareExportedFile(
        context: Context,
        fileName: String,
        mimeType: String,
        chooserTitle: String,
        writer: (OutputStream) -> Unit
    ): Result<Unit> = runCatching {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, fileName)
        file.outputStream().use { stream ->
            writer(stream)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
    }
}
