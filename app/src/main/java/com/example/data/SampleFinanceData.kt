package com.example.data

import com.example.calculation.DateUtils
import com.example.model.Account
import com.example.model.AssetItem
import com.example.model.BudgetItem
import com.example.model.Category
import com.example.model.CategoryClassification
import com.example.model.CategoryIncomeRole
import com.example.model.DebtItem
import com.example.model.DebtKind
import com.example.model.DebtPayment
import com.example.model.DebtPriority
import com.example.model.GoalContribution
import com.example.model.GoalItem
import com.example.model.RecurrenceFrequency
import com.example.model.ShoppingItem
import com.example.model.ShoppingPeriod
import com.example.model.Transaction
import com.example.model.TransactionType
import com.example.model.Wallet
import com.example.model.WalletTransfer
import com.example.model.WalletType

object SampleFinanceData {

    val localAccounts: List<Account> = listOf(
        Account(
            id = "acc_cash",
            name = "Dompet Tunai",
            typeLabel = "Catatan Tunai Lokal",
            initialBalanceRupiah = 0L,
            isDemoData = false
        ),
        Account(
            id = "acc_bank",
            name = "Catatan Rekening Keluarga",
            typeLabel = "Catatan Manual (Tidak Terhubung Bank)",
            initialBalanceRupiah = 0L,
            isDemoData = false
        ),
        Account(
            id = "acc_ewallet",
            name = "Catatan Dompet Digital",
            typeLabel = "Catatan Manual Lokal",
            initialBalanceRupiah = 0L,
            isDemoData = false
        )
    )

    val demoAccounts: List<Account> = listOf(
        Account(
            id = "acc_cash",
            name = "Dompet Tunai (Demo)",
            typeLabel = "Data Contoh Lokal",
            initialBalanceRupiah = 850_000L,
            isDemoData = true
        ),
        Account(
            id = "acc_bank",
            name = "Rekening Keluarga (Demo)",
            typeLabel = "Data Contoh • Tidak Terhubung Bank",
            initialBalanceRupiah = 6_500_000L,
            isDemoData = true
        ),
        Account(
            id = "acc_ewallet",
            name = "Dompet Digital (Demo)",
            typeLabel = "Data Contoh Lokal",
            initialBalanceRupiah = 1_200_000L,
            isDemoData = true
        )
    )

    fun defaultBuiltInWallets(referenceDay: Long = DateUtils.todayEpochDay()): List<Wallet> = listOf(
        Wallet(
            id = "acc_cash",
            name = "Tunai",
            walletType = WalletType.CASH,
            initialBalanceRupiah = 0L,
            initialBalanceDateEpochDay = referenceDay,
            ownerName = "",
            note = "Dompet kas tunai harian",
            isArchived = false,
            isBuiltIn = true,
            isDemoData = false
        ),
        Wallet(
            id = "acc_bank",
            name = "Rekening Keluarga",
            walletType = WalletType.FAMILY_ACCOUNT,
            initialBalanceRupiah = 0L,
            initialBalanceDateEpochDay = referenceDay,
            ownerName = "Keluarga",
            note = "Rekening bersama keluarga (catatan manual)",
            isArchived = false,
            isBuiltIn = true,
            isDemoData = false
        ),
        Wallet(
            id = "acc_ewallet",
            name = "Dompet Digital",
            walletType = WalletType.DIGITAL_WALLET,
            initialBalanceRupiah = 0L,
            initialBalanceDateEpochDay = referenceDay,
            ownerName = "",
            note = "Saldo dompet digital (catatan manual)",
            isArchived = false,
            isBuiltIn = true,
            isDemoData = false
        )
    )

    fun demoWallets(referenceDay: Long = DateUtils.todayEpochDay()): List<Wallet> {
        val startDate = referenceDay - 120L
        return listOf(
            Wallet(
                id = "acc_cash",
                name = "Tunai",
                walletType = WalletType.CASH,
                initialBalanceRupiah = 850_000L,
                initialBalanceDateEpochDay = startDate,
                ownerName = "Pribadi",
                note = "Kas belanja harian & kebutuhan cepat (Demo)",
                isArchived = false,
                isBuiltIn = true,
                isDemoData = true
            ),
            Wallet(
                id = "acc_bank",
                name = "Rekening Keluarga",
                walletType = WalletType.FAMILY_ACCOUNT,
                initialBalanceRupiah = 6_500_000L,
                initialBalanceDateEpochDay = startDate,
                ownerName = "Keluarga",
                note = "Gaji bulanan, tagihan rumah, dan dana sekolah (Demo)",
                isArchived = false,
                isBuiltIn = true,
                isDemoData = true
            ),
            Wallet(
                id = "acc_ewallet",
                name = "Dompet Digital",
                walletType = WalletType.DIGITAL_WALLET,
                initialBalanceRupiah = 1_200_000L,
                initialBalanceDateEpochDay = startDate,
                ownerName = "Pribadi",
                note = "Pembayaran QRIS, transport, dan usaha sampingan (Demo)",
                isArchived = false,
                isBuiltIn = true,
                isDemoData = true
            ),
            Wallet(
                id = "wallet_demo_emergency",
                name = "Cadangan Darurat",
                walletType = WalletType.CUSTOM,
                initialBalanceRupiah = 4_000_000L,
                initialBalanceDateEpochDay = startDate,
                ownerName = "Bersama",
                note = "Dompet khusus penyisihan darurat (Demo)",
                isArchived = false,
                isBuiltIn = false,
                isDemoData = true
            )
        )
    }

    fun createDemoWalletTransfers(referenceDay: Long = DateUtils.todayEpochDay()): List<WalletTransfer> = listOf(
        WalletTransfer(
            id = "trf_demo_1",
            fromWalletId = "acc_bank",
            toWalletId = "acc_cash",
            amountRupiah = 500_000L,
            dateEpochDay = referenceDay - 4L,
            note = "Tarik tunai belanja mingguan (Demo)",
            isDemoData = true
        ),
        WalletTransfer(
            id = "trf_demo_2",
            fromWalletId = "acc_bank",
            toWalletId = "wallet_demo_emergency",
            amountRupiah = 750_000L,
            dateEpochDay = referenceDay - 2L,
            note = "Sisihkan ke dompet cadangan (Demo)",
            isDemoData = true
        )
    )

    val defaultCategories: List<Category> = listOf(
        Category("cat_groceries", "Belanja Harian", TransactionType.EXPENSE, 0xFF0D9488L, "shopping_cart", isBuiltIn = true, classification = CategoryClassification.ESSENTIAL),
        Category("cat_rice_staples", "Beras & Bahan Dapur", TransactionType.EXPENSE, 0xFF0F766EL, "shopping_cart", isBuiltIn = true, classification = CategoryClassification.ESSENTIAL),
        Category("cat_protein_food", "Lauk & Pangan", TransactionType.EXPENSE, 0xFF15803DL, "restaurant", isBuiltIn = true, classification = CategoryClassification.ESSENTIAL),
        Category("cat_bills", "Tagihan & Listrik", TransactionType.EXPENSE, 0xFFD97706L, "bolt", isBuiltIn = true, classification = CategoryClassification.ESSENTIAL),
        Category("cat_water_pdam", "Air & PDAM", TransactionType.EXPENSE, 0xFF0284C7L, "bolt", isBuiltIn = true, classification = CategoryClassification.ESSENTIAL),
        Category("cat_transport", "Transportasi", TransactionType.EXPENSE, 0xFF2563EBL, "directions_car", isBuiltIn = true, classification = CategoryClassification.ESSENTIAL),
        Category("cat_education", "Pendidikan Anak", TransactionType.EXPENSE, 0xFF7C3AEDL, "school", isBuiltIn = true, classification = CategoryClassification.ESSENTIAL),
        Category("cat_health", "Kesehatan", TransactionType.EXPENSE, 0xFFDC2626L, "medical_services", isBuiltIn = true, classification = CategoryClassification.ESSENTIAL),
        Category("cat_dining", "Makan di Luar", TransactionType.EXPENSE, 0xFFEA580CL, "restaurant", isBuiltIn = true, classification = CategoryClassification.NON_ESSENTIAL),
        Category("cat_snacks_fun", "Jajanan & Hiburan", TransactionType.EXPENSE, 0xFFD97706L, "local_cafe", isBuiltIn = true, classification = CategoryClassification.NON_ESSENTIAL),
        Category("cat_salary", "Gaji Utama", TransactionType.INCOME, 0xFF15803DL, "payments", isBuiltIn = true),
        Category("cat_side", "Usaha Sampingan", TransactionType.INCOME, 0xFF0F766EL, "storefront", isBuiltIn = true),
        Category("cat_bonus", "Tunjangan & Bonus", TransactionType.INCOME, 0xFF0284C7L, "card_giftcard", isBuiltIn = true),
        Category(
            id = "cat_gift_income",
            name = "Pemberian",
            type = TransactionType.INCOME,
            colorHex = 0xFF0EA5E9L,
            iconKey = "volunteer_activism",
            isBuiltIn = true,
            incomeRole = CategoryIncomeRole.REGULAR_INCOME
        ),
        Category(
            id = "cat_loan_receipt",
            name = "Penerimaan pinjaman",
            type = TransactionType.INCOME,
            colorHex = 0xFFD97706L,
            iconKey = "account_balance",
            isBuiltIn = true,
            incomeRole = CategoryIncomeRole.LOAN_RECEIPT
        )
    )

    val systemTransferCategories: List<Category> = listOf(
        Category("cat_debt_payment", "Pembayaran Utang", TransactionType.EXPENSE, 0xFFDC2626L, "credit_card", isBuiltIn = true),
        Category("cat_goal_transfer", "Setoran Target Dana", TransactionType.EXPENSE, 0xFF0D9488L, "savings", isBuiltIn = true),
        Category("cat_transfer_fee", "Biaya Transfer & Admin", TransactionType.EXPENSE, 0xFFD97706L, "receipt_long", isBuiltIn = true),
        Category("cat_receivable_disbursement", "Pemberian Piutang", TransactionType.EXPENSE, 0xFF0284C7L, "credit_card", isBuiltIn = true),
        Category("cat_receivable_interest", "Bunga / Biaya Piutang", TransactionType.INCOME, 0xFF15803DL, "payments", isBuiltIn = true),
        Category("cat_zakat_payment", "Pembayaran Zakat", TransactionType.EXPENSE, 0xFF0F766EL, "volunteer_activism", isBuiltIn = true),
        Category("cat_reconciliation", "Penyesuaian Rekonsiliasi", TransactionType.EXPENSE, 0xFF64748BL, "account_balance", isBuiltIn = true)
    )

    val sampleCategories: List<Category> get() = defaultCategories

    fun createDemoTransactions(referenceDay: Long = DateUtils.todayEpochDay()): List<Transaction> {
        val currentYear = DateUtils.getYear(referenceDay)
        val currentMonth = DateUtils.getMonthZeroBased(referenceDay)
        val currentDom = DateUtils.getDayOfMonth(referenceDay)

        fun dayInCurrentMonth(targetDom: Int): Long {
            val safeDom = minOf(targetDom, currentDom).coerceAtLeast(1)
            return DateUtils.epochDayForYearMonthDay(currentYear, currentMonth, safeDom)
        }

        fun dayInPastMonth(monthsAgo: Int, targetDom: Int): Long {
            var y = currentYear
            var m = currentMonth - monthsAgo
            while (m < 0) {
                m += 12
                y -= 1
            }
            return DateUtils.epochDayForYearMonthDay(y, m, targetDom.coerceIn(1, 28))
        }

        return listOf(
            Transaction("tx_demo_1", TransactionType.EXPENSE, 185_000L, "cat_groceries", "acc_cash", referenceDay, "Belanja sayur, beras, dan lauk mingguan (Demo)", isDemoData = true),
            Transaction("tx_demo_2", TransactionType.EXPENSE, 95_000L, "cat_transport", "acc_ewallet", referenceDay - 1L, "Isi BBM motor dan parkir (Demo)", isDemoData = true),
            Transaction("tx_demo_3", TransactionType.INCOME, 850_000L, "cat_side", "acc_ewallet", referenceDay - 2L, "Penjualan kue rumahan akhir pekan (Demo)", isDemoData = true),
            Transaction("tx_demo_4", TransactionType.EXPENSE, 140_000L, "cat_dining", "acc_ewallet", referenceDay - 3L, "Makan malam keluarga (Demo)", isDemoData = true),
            Transaction("tx_demo_5", TransactionType.EXPENSE, 210_000L, "cat_health", "acc_cash", referenceDay - 5L, "Vitamin anak dan obat flu (Demo)", isDemoData = true),
            Transaction(
                id = "tx_demo_recurring_due",
                type = TransactionType.EXPENSE,
                amountRupiah = 120_000L,
                categoryId = "cat_groceries",
                accountId = "acc_cash",
                dateEpochDay = referenceDay - 7L,
                note = "Air galon & gas dapur mingguan (Demo)",
                isRecurring = true,
                recurrenceFrequency = RecurrenceFrequency.WEEKLY,
                nextDueEpochDay = referenceDay,
                isDemoData = true
            ),
            Transaction("tx_demo_6", TransactionType.INCOME, 8_500_000L, "cat_salary", "acc_bank", dayInCurrentMonth(1), "Gaji bulanan keluarga (Demo)", isDemoData = true),
            Transaction(
                id = "tx_demo_7",
                type = TransactionType.EXPENSE,
                amountRupiah = 1_150_000L,
                categoryId = "cat_bills",
                accountId = "acc_bank",
                dateEpochDay = dayInCurrentMonth(2),
                note = "Listrik PLN, air PDAM, dan internet rumah (Demo)",
                isRecurring = true,
                recurrenceFrequency = RecurrenceFrequency.MONTHLY,
                nextDueEpochDay = DateUtils.nextRecurrenceEpochDay(dayInCurrentMonth(2), RecurrenceFrequency.MONTHLY),
                isDemoData = true
            ),
            Transaction("tx_demo_8", TransactionType.EXPENSE, 900_000L, "cat_education", "acc_bank", dayInCurrentMonth(3), "SPP sekolah dan buku paket (Demo)", isDemoData = true),
            Transaction("tx_demo_9", TransactionType.EXPENSE, 1_350_000L, "cat_groceries", "acc_bank", dayInCurrentMonth(4), "Stok kebutuhan dapur bulanan (Demo)", isDemoData = true),
            Transaction("tx_demo_10", TransactionType.EXPENSE, 340_000L, "cat_transport", "acc_ewallet", dayInCurrentMonth(5), "Kartu tol dan transportasi umum (Demo)", isDemoData = true),
            Transaction("tx_demo_11", TransactionType.INCOME, 8_500_000L, "cat_salary", "acc_bank", dayInPastMonth(1, 1), "Gaji bulan lalu (Demo)", isDemoData = true),
            Transaction("tx_demo_12", TransactionType.EXPENSE, 4_950_000L, "cat_groceries", "acc_bank", dayInPastMonth(1, 12), "Rekap pengeluaran bulan lalu (Demo)", isDemoData = true),
            Transaction("tx_demo_13", TransactionType.INCOME, 9_200_000L, "cat_salary", "acc_bank", dayInPastMonth(2, 1), "Gaji & tunjangan dua bulan lalu (Demo)", isDemoData = true),
            Transaction("tx_demo_14", TransactionType.EXPENSE, 5_400_000L, "cat_bills", "acc_bank", dayInPastMonth(2, 14), "Rekap tagihan & belanja dua bulan lalu (Demo)", isDemoData = true),
            Transaction("tx_demo_15", TransactionType.INCOME, 8_300_000L, "cat_salary", "acc_bank", dayInPastMonth(3, 1), "Gaji tiga bulan lalu (Demo)", isDemoData = true),
            Transaction("tx_demo_16", TransactionType.EXPENSE, 4_600_000L, "cat_groceries", "acc_bank", dayInPastMonth(3, 10), "Belanja & kebutuhan rumah tiga bulan lalu (Demo)", isDemoData = true)
        )
    }

    val demoBudgets: List<BudgetItem> = listOf(
        BudgetItem("bgt_demo_groceries", "cat_groceries", 2_000_000L, isDemoData = true),
        BudgetItem("bgt_demo_bills", "cat_bills", 1_300_000L, isDemoData = true),
        BudgetItem("bgt_demo_transport", "cat_transport", 700_000L, isDemoData = true),
        BudgetItem("bgt_demo_dining", "cat_dining", 500_000L, isDemoData = true)
    )

    fun createDemoGoals(referenceDay: Long = DateUtils.todayEpochDay()): List<GoalItem> = listOf(
        GoalItem("goal_demo_emergency", "Dana Darurat Keluarga", "Dana Darurat (Demo)", 30_000_000L, referenceDay + 365L, isDemoData = true),
        GoalItem("goal_demo_education", "Tabungan Pendidikan Anak", "Pendidikan (Demo)", 15_000_000L, referenceDay + 210L, isDemoData = true),
        GoalItem("goal_demo_ibadah", "Dana Ibadah & Keluarga", "Ibadah (Demo)", 25_000_000L, null, isDemoData = true)
    )

    fun createDemoGoalContributions(referenceDay: Long = DateUtils.todayEpochDay()): List<GoalContribution> = listOf(
        GoalContribution("gc_demo_1", "goal_demo_emergency", 18_500_000L, referenceDay - 15L, "Saldo terkumpul awal (Demo)", isDemoData = true),
        GoalContribution("gc_demo_2", "goal_demo_education", 7_200_000L, referenceDay - 10L, "Setoran pendidikan (Demo)", isDemoData = true),
        GoalContribution("gc_demo_3", "goal_demo_ibadah", 6_250_000L, referenceDay - 5L, "Tabungan ibadah (Demo)", isDemoData = true)
    )

    fun createDemoDebts(referenceDay: Long = DateUtils.todayEpochDay()): List<DebtItem> = listOf(
        DebtItem(
            id = "debt_demo_1",
            kind = DebtKind.DEBT,
            partyName = "Koperasi Keluarga (Demo)",
            initialPrincipalRupiah = 6_000_000L,
            dueDateEpochDay = referenceDay + 12L,
            scheduleLabel = "Cicilan bulanan setiap tgl 19",
            note = "Renovasi dapur rumah (Demo)",
            isDemoData = true,
            priority = DebtPriority.HIGH,
            monthlyInterestPercent = 1.2,
            latePenaltyRupiah = 50_000L,
            minimumPaymentRupiah = 500_000L
        ),
        DebtItem(
            id = "debt_demo_2",
            kind = DebtKind.DEBT,
            partyName = "Cicilan Laptop Kerja (Demo)",
            initialPrincipalRupiah = 4_500_000L,
            dueDateEpochDay = referenceDay + 25L,
            scheduleLabel = "Bulanan tanpa bunga",
            note = "Perangkat kerja keluarga (Demo)",
            isDemoData = true,
            priority = DebtPriority.MEDIUM,
            monthlyInterestPercent = 0.0,
            latePenaltyRupiah = 0L,
            minimumPaymentRupiah = 750_000L
        )
    )

    fun createDemoDebtPayments(referenceDay: Long = DateUtils.todayEpochDay()): List<DebtPayment> = listOf(
        DebtPayment("dp_demo_1", "debt_demo_1", 1_500_000L, referenceDay - 30L, "Angsuran ke-1 (Demo)", isDemoData = true),
        DebtPayment("dp_demo_2", "debt_demo_1", 1_500_000L, referenceDay - 2L, "Angsuran ke-2 (Demo)", isDemoData = true),
        DebtPayment("dp_demo_3", "debt_demo_2", 1_500_000L, referenceDay - 15L, "Cicilan bulan lalu (Demo)", isDemoData = true)
    )

    fun createDemoShoppingItems(referenceDay: Long = DateUtils.todayEpochDay()): List<ShoppingItem> = listOf(
        ShoppingItem("shop_demo_1", "Sayur & Buah Segar", "2 paket", 75_000L, "cat_groceries", ShoppingPeriod.DAILY, isPurchased = true, convertedTransactionId = null, isDemoData = true, createdAtEpochDay = referenceDay),
        ShoppingItem("shop_demo_2", "Telur Ayam Kampung", "1 kg", 38_000L, "cat_groceries", ShoppingPeriod.DAILY, isPurchased = false, convertedTransactionId = null, isDemoData = true, createdAtEpochDay = referenceDay),
        ShoppingItem("shop_demo_3", "Beras Premium", "5 kg", 78_000L, "cat_groceries", ShoppingPeriod.WEEKLY, isPurchased = true, convertedTransactionId = null, isDemoData = true, createdAtEpochDay = referenceDay - 2L),
        ShoppingItem("shop_demo_4", "Minyak Goreng & Gula", "2 liter", 56_000L, "cat_groceries", ShoppingPeriod.WEEKLY, isPurchased = false, convertedTransactionId = null, isDemoData = true, createdAtEpochDay = referenceDay - 3L),
        ShoppingItem("shop_demo_5", "Popok & Perlengkapan Anak", "2 pak", 210_000L, "cat_groceries", ShoppingPeriod.MONTHLY, isPurchased = false, convertedTransactionId = null, isDemoData = true, createdAtEpochDay = referenceDay - 5L)
    )

    val demoShoppingItems: List<ShoppingItem>
        get() = createDemoShoppingItems()

    fun createDemoAssets(referenceDay: Long = DateUtils.todayEpochDay()): List<AssetItem> = listOf(
        AssetItem(
            id = "asset_demo_1",
            name = "Motor Harian Keluarga (Demo)",
            categoryLabel = "Kendaraan",
            ownerName = "Bersama",
            purchaseDateEpochDay = referenceDay - 540L,
            purchasePriceRupiah = 19_500_000L,
            currentEstimatedValueRupiah = 14_000_000L,
            note = "Digunakan untuk antar sekolah & kerja (Demo)",
            isDemoData = true
        ),
        AssetItem(
            id = "asset_demo_2",
            name = "Tabungan Emas Keluarga (Demo)",
            categoryLabel = "Emas / Simpanan",
            ownerName = "Keluarga",
            purchaseDateEpochDay = referenceDay - 120L,
            purchasePriceRupiah = 5_200_000L,
            currentEstimatedValueRupiah = 5_900_000L,
            note = "Simpanan jangka panjang (Demo)",
            isDemoData = true
        )
    )
}
