package com.example

import com.example.calculation.DateUtils
import com.example.calculation.ReportBuilder
import com.example.data.SampleFinanceData
import com.example.export.ExcelExporter
import com.example.export.ReportExporter
import com.example.model.DateRange
import com.example.model.TimeFilter
import com.example.model.Transaction
import com.example.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream

class ReportExportTest {

    private fun sampleTransactions(refDay: Long): List<Transaction> {
        val lastMonth = DateUtils.epochDayForYearMonthDay(2026, 10, 15)
        val lastYear = DateUtils.epochDayForYearMonthDay(2025, 11, 10)
        return listOf(
            Transaction(
                id = "tx_inc_1",
                type = TransactionType.INCOME,
                amountRupiah = 6_500_000L,
                categoryId = "cat_salary",
                accountId = "acc_bank",
                dateEpochDay = refDay,
                note = "Gaji bulanan, bonus \"Q4\""
            ),
            Transaction(
                id = "tx_exp_1",
                type = TransactionType.EXPENSE,
                amountRupiah = 1_250_000L,
                categoryId = "cat_groceries",
                accountId = "acc_cash",
                dateEpochDay = refDay - 2L,
                note = "Belanja pasar & sayur"
            ),
            Transaction(
                id = "tx_exp_last_month",
                type = TransactionType.EXPENSE,
                amountRupiah = 700_000L,
                categoryId = "cat_transport",
                accountId = "acc_ewallet",
                dateEpochDay = lastMonth,
                note = "BBM bulan lalu"
            ),
            Transaction(
                id = "tx_exp_last_year",
                type = TransactionType.EXPENSE,
                amountRupiah = 300_000L,
                categoryId = "cat_bills",
                accountId = "acc_bank",
                dateEpochDay = lastYear,
                note = "Tagihan tahun lalu"
            )
        )
    }

    @Test
    fun `report builder computes weekly monthly yearly and custom ranges accurately`() {
        val refDay = DateUtils.epochDayForYearMonthDay(2026, 11, 10)
        val txs = sampleTransactions(refDay)

        val weekly = ReportBuilder.buildReport(
            transactions = txs,
            categories = SampleFinanceData.defaultCategories,
            accounts = SampleFinanceData.localAccounts,
            budgets = emptyList(),
            filter = TimeFilter.WEEKLY,
            customRange = DateRange(refDay - 6L, refDay),
            referenceDay = refDay,
            isDemoMode = false
        )
        assertEquals(6_500_000L, weekly.totalIncome)
        assertEquals(1_250_000L, weekly.totalExpense)
        assertEquals(5_250_000L, weekly.netCashFlow)
        assertEquals(2, weekly.transactionCount)
        assertEquals("Catatan Keuangan Akun (Cloud Firestore)", weekly.sourceLabel)

        val yearly = ReportBuilder.buildReport(
            transactions = txs,
            categories = SampleFinanceData.defaultCategories,
            accounts = SampleFinanceData.localAccounts,
            budgets = emptyList(),
            filter = TimeFilter.YEARLY,
            customRange = DateRange(refDay - 6L, refDay),
            referenceDay = refDay,
            isDemoMode = true
        )
        assertEquals(6_500_000L, yearly.totalIncome)
        assertEquals(1_950_000L, yearly.totalExpense)
        assertEquals(4_550_000L, yearly.netCashFlow)
        assertEquals(3, yearly.transactionCount)
        assertEquals("Data contoh (Mode Demo)", yearly.sourceLabel)

        val customStart = DateUtils.epochDayForYearMonthDay(2026, 10, 1)
        val customEnd = DateUtils.epochDayForYearMonthDay(2026, 10, 31)
        val custom = ReportBuilder.buildReport(
            transactions = txs,
            categories = SampleFinanceData.defaultCategories,
            accounts = SampleFinanceData.localAccounts,
            budgets = emptyList(),
            filter = TimeFilter.CUSTOM,
            customRange = DateRange(customStart, customEnd),
            referenceDay = refDay,
            isDemoMode = false
        )
        assertEquals(0L, custom.totalIncome)
        assertEquals(700_000L, custom.totalExpense)
        assertEquals(-700_000L, custom.netCashFlow)
        assertEquals(1, custom.transactionCount)
    }

    @Test
    fun `csv exporter produces utf8 bom, accurate totals, and escapes quotes and commas`() {
        val refDay = DateUtils.epochDayForYearMonthDay(2026, 11, 10)
        val report = ReportBuilder.buildReport(
            transactions = sampleTransactions(refDay),
            categories = SampleFinanceData.defaultCategories,
            accounts = SampleFinanceData.localAccounts,
            budgets = emptyList(),
            filter = TimeFilter.MONTHLY,
            customRange = DateRange(refDay - 6L, refDay),
            referenceDay = refDay,
            isDemoMode = false
        )

        val bytes = ReportExporter.generateCsvBytes(report)
        // UTF-8 BOM: EF BB BF
        assertEquals(0xEF.toByte(), bytes[0])
        assertEquals(0xBB.toByte(), bytes[1])
        assertEquals(0xBF.toByte(), bytes[2])

        val csv = String(bytes, StandardCharsets.UTF_8)
        assertTrue(csv.contains("Laporan Keuangan Teman Budgetin"))
        assertTrue(csv.contains("Total Pemasukan (IDR),6500000"))
        assertTrue(csv.contains("Total Pengeluaran (IDR),1250000"))
        assertTrue(csv.contains("Arus Kas Bersih (IDR),5250000"))
        assertTrue(csv.contains("\"Gaji bulanan, bonus \"\"Q4\"\"\""))
        assertEquals("teman_budgetin_laporan_monthly.csv", ReportExporter.suggestedFileName(report, "csv"))
        assertEquals("teman_budgetin_laporan_monthly.pdf", ReportExporter.suggestedFileName(report, "pdf"))
    }

    @Test
    fun `excel exporter produces valid openxml zip package with Ringkasan and Transaksi sheets`() {
        val refDay = DateUtils.epochDayForYearMonthDay(2026, 11, 10)
        val report = ReportBuilder.buildReport(
            transactions = sampleTransactions(refDay),
            categories = SampleFinanceData.defaultCategories,
            accounts = SampleFinanceData.localAccounts,
            budgets = emptyList(),
            filter = TimeFilter.MONTHLY,
            customRange = DateRange(refDay - 6L, refDay),
            referenceDay = refDay,
            isDemoMode = false
        )

        val xlsxBytes = ExcelExporter.generateXlsxBytes(report)
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(xlsxBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = String(zis.readBytes(), StandardCharsets.UTF_8)
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("_rels/.rels"))
        assertTrue(entries.containsKey("xl/_rels/workbook.xml.rels"))
        assertTrue(entries.containsKey("xl/workbook.xml"))
        assertTrue(entries.containsKey("xl/styles.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet2.xml"))

        val workbook = entries.getValue("xl/workbook.xml")
        assertTrue(workbook.contains("name=\"Ringkasan\""))
        assertTrue(workbook.contains("name=\"Transaksi\""))

        val sheet1 = entries.getValue("xl/worksheets/sheet1.xml")
        assertTrue(sheet1.contains("6500000"))
        assertTrue(sheet1.contains("1250000"))
        assertTrue(sheet1.contains("5250000"))

        val sheet2 = entries.getValue("xl/worksheets/sheet2.xml")
        // '&' in "Belanja pasar & sayur" must be XML-escaped
        assertTrue(sheet2.contains("Belanja pasar &amp; sayur"))
        // '"' in "Gaji bulanan, bonus \"Q4\"" must be XML-escaped
        assertTrue(sheet2.contains("Gaji bulanan, bonus &quot;Q4&quot;"))
    }
}
