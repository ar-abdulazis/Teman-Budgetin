package com.example.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.calculation.RupiahFormatter
import com.example.model.FinancialReport
import com.example.model.TransactionType
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * Baseline CSV and PDF exporter.
 * Always available unconditionally to every user regardless of account registration method
 * (email, phone, or demo mode).
 */
object ReportExporter {

    fun suggestedFileName(report: FinancialReport, extension: String): String {
        val periodSlug = report.filter.name.lowercase(Locale.ROOT)
        val demoSuffix = if (report.isDemoData) "_demo" else ""
        return "teman_budgetin_laporan_${periodSlug}${demoSuffix}.${extension}"
    }

    fun generateCsvBytes(report: FinancialReport): ByteArray {
        val sb = StringBuilder()
        // UTF-8 BOM for proper Indonesian text & spreadsheet compatibility
        sb.append('\uFEFF')

        sb.appendLine(csvRow("Laporan Keuangan Teman Budgetin"))
        sb.appendLine(csvRow("Periode", "${report.filter.label}: ${report.periodLabel}"))
        sb.appendLine(csvRow("Tanggal Dibuat", report.generatedDateLabel))
        sb.appendLine(csvRow("Sumber Data", report.sourceLabel))
        sb.appendLine()

        sb.appendLine(csvRow("RINGKASAN ARUS KAS"))
        sb.appendLine(csvRow("Total Pemasukan (IDR)", report.totalIncome.toString(), RupiahFormatter.format(report.totalIncome)))
        sb.appendLine(csvRow("Total Pengeluaran (IDR)", report.totalExpense.toString(), RupiahFormatter.format(report.totalExpense)))
        sb.appendLine(csvRow("Arus Kas Bersih (IDR)", report.netCashFlow.toString(), RupiahFormatter.format(report.netCashFlow, includeSign = true)))
        sb.appendLine(csvRow("Jumlah Transaksi", report.transactionCount.toString()))
        sb.appendLine()

        sb.appendLine(csvRow("PENGELUARAN PER KATEGORI"))
        sb.appendLine(csvRow("Kategori", "Total (IDR)", "Persentase"))
        if (report.expenseBreakdowns.isEmpty()) {
            sb.appendLine(csvRow("Belum ada pengeluaran pada periode ini", "0", "0%"))
        } else {
            report.expenseBreakdowns.forEach { slice ->
                sb.appendLine(
                    csvRow(
                        slice.categoryName,
                        slice.amountRupiah.toString(),
                        String.format(Locale.US, "%.1f%%", slice.percentage)
                    )
                )
            }
        }
        sb.appendLine()

        sb.appendLine(csvRow("DAFTAR TRANSAKSI"))
        sb.appendLine(csvRow("Tanggal", "Jenis", "Kategori", "Akun", "Nominal (IDR)", "Catatan"))
        if (report.rows.isEmpty()) {
            sb.appendLine(csvRow("Tidak ada transaksi pada periode ini"))
        } else {
            report.rows.forEach { row ->
                val signedAmount = if (row.type == TransactionType.INCOME) row.amountRupiah else -row.amountRupiah
                sb.appendLine(
                    csvRow(
                        row.dateLabel,
                        row.typeLabel,
                        row.categoryName,
                        row.accountName,
                        signedAmount.toString(),
                        row.note
                    )
                )
            }
        }

        return sb.toString().toByteArray(StandardCharsets.UTF_8)
    }

    fun writePdfToStream(report: FinancialReport, outputStream: OutputStream) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentWidth = pageWidth - margin * 2

        val pdf = PdfDocument()
        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = margin + 12f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 118, 110)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = 10f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            textSize = 9.5f
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val incomePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 118, 110)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val expensePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(185, 28, 28)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(203, 213, 225)
            strokeWidth = 1f
        }
        val boxBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(241, 245, 249)
            style = Paint.Style.FILL
        }

        fun drawFooter(c: Canvas, num: Int) {
            c.drawLine(margin, pageHeight - 36f, pageWidth - margin, pageHeight - 36f, dividerPaint)
            c.drawText(
                "Teman Budgetin • ${report.sourceLabel} • Halaman $num",
                margin,
                pageHeight - 20f,
                subtitlePaint
            )
        }

        fun nextPage(headerContinuation: String? = null) {
            drawFooter(canvas, pageNumber)
            pdf.finishPage(page)
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            canvas = page.canvas
            y = margin + 12f
            if (headerContinuation != null) {
                canvas.drawText(headerContinuation, margin, y, sectionPaint)
                y += 18f
            }
        }

        // Page 1 Header
        canvas.drawText("Teman Budgetin — Laporan Keuangan", margin, y, titlePaint)
        y += 16f
        canvas.drawText(
            "Periode: ${report.filter.label} (${report.periodLabel})  •  Tanggal Cetak: ${report.generatedDateLabel}",
            margin,
            y,
            subtitlePaint
        )
        y += 13f
        canvas.drawText("Sumber Data: ${report.sourceLabel}", margin, y, subtitlePaint)
        y += 14f
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 14f

        // Summary Box
        canvas.drawRoundRect(margin, y, margin + contentWidth, y + 58f, 8f, 8f, boxBgPaint)
        val colW = contentWidth / 3f
        canvas.drawText("Pemasukan", margin + 10f, y + 18f, subtitlePaint)
        canvas.drawText(RupiahFormatter.format(report.totalIncome), margin + 10f, y + 36f, incomePaint)

        canvas.drawText("Pengeluaran", margin + colW + 10f, y + 18f, subtitlePaint)
        canvas.drawText(RupiahFormatter.format(report.totalExpense), margin + colW + 10f, y + 36f, expensePaint)

        canvas.drawText("Arus Kas Bersih", margin + colW * 2f + 10f, y + 18f, subtitlePaint)
        val netPaint = if (report.netCashFlow >= 0L) incomePaint else expensePaint
        canvas.drawText(
            RupiahFormatter.format(report.netCashFlow, includeSign = true),
            margin + colW * 2f + 10f,
            y + 36f,
            netPaint
        )
        canvas.drawText("${report.transactionCount} transaksi tercatat", margin + 10f, y + 51f, subtitlePaint)
        y += 76f

        // Expense Breakdown Table
        canvas.drawText("Pengeluaran per Kategori", margin, y, sectionPaint)
        y += 14f
        if (report.expenseBreakdowns.isEmpty()) {
            canvas.drawText("Belum ada data pengeluaran pada periode ini.", margin, y, bodyPaint)
            y += 18f
        } else {
            canvas.drawText("Kategori", margin, y, boldBodyPaint)
            canvas.drawText("Persentase", margin + 270f, y, boldBodyPaint)
            canvas.drawText("Total", margin + 370f, y, boldBodyPaint)
            y += 6f
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 13f

            report.expenseBreakdowns.forEach { slice ->
                if (y > pageHeight - 64f) nextPage("Pengeluaran per Kategori (Lanjutan)")
                canvas.drawText(truncate(slice.categoryName, 36), margin, y, bodyPaint)
                canvas.drawText(String.format(Locale.US, "%.1f%%", slice.percentage), margin + 270f, y, bodyPaint)
                canvas.drawText(RupiahFormatter.format(slice.amountRupiah), margin + 370f, y, bodyPaint)
                y += 15f
            }
        }
        y += 12f

        // Transaction List Table
        if (y > pageHeight - 90f) nextPage()
        canvas.drawText("Rincian Transaksi", margin, y, sectionPaint)
        y += 14f

        fun drawTxTableHeader() {
            canvas.drawText("Tanggal", margin, y, boldBodyPaint)
            canvas.drawText("Kategori", margin + 74f, y, boldBodyPaint)
            canvas.drawText("Akun", margin + 190f, y, boldBodyPaint)
            canvas.drawText("Catatan", margin + 275f, y, boldBodyPaint)
            canvas.drawText("Nominal", margin + 415f, y, boldBodyPaint)
            y += 6f
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
            y += 13f
        }

        if (report.rows.isEmpty()) {
            canvas.drawText("Tidak ada transaksi tercatat pada periode ini.", margin, y, bodyPaint)
            y += 16f
        } else {
            drawTxTableHeader()
            report.rows.forEach { row ->
                if (y > pageHeight - 54f) {
                    nextPage("Rincian Transaksi (Lanjutan)")
                    drawTxTableHeader()
                }
                val signedAmount = if (row.type == TransactionType.INCOME) row.amountRupiah else -row.amountRupiah
                val rowAmtPaint = if (row.type == TransactionType.INCOME) incomePaint.apply { textSize = 9.5f } else expensePaint.apply { textSize = 9.5f }
                canvas.drawText(truncate(row.dateLabel, 12), margin, y, bodyPaint)
                canvas.drawText(truncate(row.categoryName, 18), margin + 74f, y, bodyPaint)
                canvas.drawText(truncate(row.accountName, 13), margin + 190f, y, bodyPaint)
                canvas.drawText(truncate(row.note.ifBlank { "-" }, 22), margin + 275f, y, bodyPaint)
                canvas.drawText(RupiahFormatter.format(signedAmount, includeSign = true), margin + 415f, y, rowAmtPaint)
                y += 15f
            }
        }

        drawFooter(canvas, pageNumber)
        pdf.finishPage(page)

        try {
            pdf.writeTo(outputStream)
            outputStream.flush()
        } finally {
            pdf.close()
        }
    }

    private fun csvRow(vararg cells: String): String {
        return cells.joinToString(",") { escapeCsv(it) }
    }

    private fun escapeCsv(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuote) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }

    private fun truncate(text: String, maxChars: Int): String {
        return if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"
    }
}
