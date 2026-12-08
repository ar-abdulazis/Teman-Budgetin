package com.example.export

import com.example.calculation.RupiahFormatter
import com.example.model.FinancialReport
import com.example.model.TransactionType
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Dedicated Microsoft Excel (.xlsx) workbook generator implemented separately from
 * baseline CSV/PDF export and Google Sheets integration.
 */
object ExcelExporter {

    fun generateXlsxBytes(report: FinancialReport): ByteArray {
        val baos = ByteArrayOutputStream()
        writeXlsxToStream(report, baos)
        return baos.toByteArray()
    }

    fun writeXlsxToStream(report: FinancialReport, outputStream: OutputStream) {
        val summaryRows = buildSummaryRows(report)
        val transactionRows = buildTransactionRows(report)

        ZipOutputStream(outputStream).use { zip ->
            addZipEntry(zip, "[Content_Types].xml", contentTypesXml())
            addZipEntry(zip, "_rels/.rels", rootRelsXml())
            addZipEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
            addZipEntry(zip, "xl/workbook.xml", workbookXml())
            addZipEntry(zip, "xl/styles.xml", stylesXml())
            addZipEntry(zip, "xl/worksheets/sheet1.xml", worksheetXml(summaryRows))
            addZipEntry(zip, "xl/worksheets/sheet2.xml", worksheetXml(transactionRows))
        }
        outputStream.flush()
    }

    private sealed class XlsxCell {
        data class Text(val value: String, val bold: Boolean = false) : XlsxCell()
        data class NumberVal(val value: Long, val bold: Boolean = false) : XlsxCell()
    }

    private fun buildSummaryRows(report: FinancialReport): List<List<XlsxCell>> {
        val rows = mutableListOf<List<XlsxCell>>()
        rows.add(listOf(XlsxCell.Text("Teman Budgetin - Laporan Keuangan", bold = true)))
        rows.add(listOf(XlsxCell.Text("Periode", bold = true), XlsxCell.Text("${report.filter.label}: ${report.periodLabel}")))
        rows.add(listOf(XlsxCell.Text("Tanggal Dibuat", bold = true), XlsxCell.Text(report.generatedDateLabel)))
        rows.add(listOf(XlsxCell.Text("Sumber Data", bold = true), XlsxCell.Text(report.sourceLabel)))
        rows.add(emptyList())

        rows.add(listOf(XlsxCell.Text("Ringkasan Arus Kas", bold = true), XlsxCell.Text("Nominal (IDR)", bold = true), XlsxCell.Text("Format Rupiah", bold = true)))
        rows.add(listOf(XlsxCell.Text("Total Pemasukan"), XlsxCell.NumberVal(report.totalIncome), XlsxCell.Text(RupiahFormatter.format(report.totalIncome))))
        rows.add(listOf(XlsxCell.Text("Total Pengeluaran"), XlsxCell.NumberVal(report.totalExpense), XlsxCell.Text(RupiahFormatter.format(report.totalExpense))))
        rows.add(listOf(XlsxCell.Text("Arus Kas Bersih", bold = true), XlsxCell.NumberVal(report.netCashFlow, bold = true), XlsxCell.Text(RupiahFormatter.format(report.netCashFlow, includeSign = true), bold = true)))
        rows.add(emptyList())

        rows.add(listOf(XlsxCell.Text("Kategori Pengeluaran", bold = true), XlsxCell.Text("Total (IDR)", bold = true), XlsxCell.Text("Persentase", bold = true)))
        if (report.expenseBreakdowns.isEmpty()) {
            rows.add(listOf(XlsxCell.Text("Belum ada pengeluaran"), XlsxCell.NumberVal(0L), XlsxCell.Text("0%")))
        } else {
            report.expenseBreakdowns.forEach { slice ->
                rows.add(
                    listOf(
                        XlsxCell.Text(slice.categoryName),
                        XlsxCell.NumberVal(slice.amountRupiah),
                        XlsxCell.Text(String.format(Locale.US, "%.1f%%", slice.percentage))
                    )
                )
            }
        }
        return rows
    }

    private fun buildTransactionRows(report: FinancialReport): List<List<XlsxCell>> {
        val rows = mutableListOf<List<XlsxCell>>()
        rows.add(
            listOf(
                XlsxCell.Text("Tanggal", bold = true),
                XlsxCell.Text("Jenis", bold = true),
                XlsxCell.Text("Kategori", bold = true),
                XlsxCell.Text("Akun", bold = true),
                XlsxCell.Text("Nominal (IDR)", bold = true),
                XlsxCell.Text("Catatan", bold = true)
            )
        )
        report.rows.forEach { tx ->
            val signed = if (tx.type == TransactionType.INCOME) tx.amountRupiah else -tx.amountRupiah
            rows.add(
                listOf(
                    XlsxCell.Text(tx.dateLabel),
                    XlsxCell.Text(tx.typeLabel),
                    XlsxCell.Text(tx.categoryName),
                    XlsxCell.Text(tx.accountName),
                    XlsxCell.NumberVal(signed),
                    XlsxCell.Text(tx.note)
                )
            )
        }
        return rows
    }

    private fun worksheetXml(rows: List<List<XlsxCell>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sb.append("<sheetData>")
        rows.forEachIndexed { rowIdx, cells ->
            val rNum = rowIdx + 1
            if (cells.isEmpty()) {
                sb.append("""<row r="$rNum"/>""")
            } else {
                sb.append("""<row r="$rNum">""")
                cells.forEachIndexed { colIdx, cell ->
                    val ref = "${columnLetter(colIdx)}$rNum"
                    when (cell) {
                        is XlsxCell.Text -> {
                            val style = if (cell.bold) """ s="1"""" else ""
                            sb.append("""<c r="$ref" t="inlineStr"$style><is><t>${escapeXml(cell.value)}</t></is></c>""")
                        }
                        is XlsxCell.NumberVal -> {
                            val style = if (cell.bold) """ s="1"""" else ""
                            sb.append("""<c r="$ref"$style><v>${cell.value}</v></c>""")
                        }
                    }
                }
                sb.append("</row>")
            }
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun columnLetter(index: Int): String {
        var idx = index
        val sb = StringBuilder()
        while (idx >= 0) {
            sb.insert(0, ('A' + (idx % 26)))
            idx = (idx / 26) - 1
        }
        return sb.toString()
    }

    private fun escapeXml(input: String): String {
        return buildString(input.length) {
            for (ch in input) {
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&apos;")
                    else -> if (ch == '\t' || ch == '\n' || ch == '\r' || ch.code >= 0x20) append(ch)
                }
            }
        }
    }

    private fun addZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun contentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun workbookRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private fun workbookXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Ringkasan" sheetId="1" r:id="rId1"/>
    <sheet name="Transaksi" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>"""

    private fun stylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><name val="Calibri"/></font>
  </fonts>
  <fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills>
  <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0"/>
  </cellXfs>
</styleSheet>"""
}
