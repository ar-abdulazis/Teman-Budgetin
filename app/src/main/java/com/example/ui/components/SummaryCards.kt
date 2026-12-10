package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.calculation.DateUtils
import com.example.calculation.RupiahFormatter
import com.example.model.BudgetSummaryItem
import com.example.model.Category
import com.example.model.DebtSummaryItem
import com.example.model.GoalSummaryItem
import com.example.model.Transaction
import com.example.model.TransactionType
import com.example.model.UnallocatedSummary
import com.example.model.WalletBalanceItem
import com.example.model.WalletType
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.TabularAmountDisplay
import com.example.ui.theme.TabularAmountLarge
import com.example.ui.theme.TabularAmountMedium
import com.example.ui.theme.TabularAmountSmall
import java.util.Locale

@Composable
fun CashFlowSummaryCard(
    totalIncome: Long,
    totalExpense: Long,
    netCashFlow: Long,
    periodLabel: String,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val isSurplus = netCashFlow >= 0L
    val flowColor = if (isSurplus) finColors.income else finColors.expense
    val flowBg = if (isSurplus) finColors.incomeContainer else finColors.expenseContainer
    val flowStatusText = if (isSurplus) "Surplus Arus Kas" else "Defisit Arus Kas"

    SoftNeumorphicCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cash_flow_summary_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Saldo Periode (Arus Kas)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = periodLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(flowBg)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isSurplus) Icons.AutoMirrored.Outlined.TrendingUp else Icons.AutoMirrored.Outlined.TrendingDown,
                        contentDescription = flowStatusText,
                        tint = flowColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = flowStatusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = flowColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = RupiahFormatter.format(netCashFlow, includeSign = true),
                style = TabularAmountLarge,
                color = flowColor,
                modifier = Modifier.testTag("net_cash_flow_amount")
            )

            LedgerRuleDivider(accentColor = MaterialTheme.colorScheme.outline)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SoftNeumorphicInset(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("income_summary_tile"),
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(finColors.incomeContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowDownward,
                                    contentDescription = "Pemasukan",
                                    tint = finColors.income,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = "Pemasukan",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = RupiahFormatter.format(totalIncome),
                            style = MaterialTheme.typography.titleMedium,
                            color = finColors.income,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                SoftNeumorphicInset(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("expense_summary_tile"),
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(finColors.expenseContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowUpward,
                                    contentDescription = "Pengeluaran",
                                    tint = finColors.expense,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = "Pengeluaran",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = RupiahFormatter.format(totalExpense),
                            style = MaterialTheme.typography.titleMedium,
                            color = finColors.expense,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuickAddTransactionButtons(
    onAddIncome: () -> Unit,
    onAddExpense: () -> Unit,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val buttonContentColor = MaterialTheme.colorScheme.onPrimary

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onAddIncome,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = finColors.income,
                contentColor = buttonContentColor
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .testTag("btn_add_income")
        ) {
            Icon(
                imageVector = Icons.Outlined.ArrowDownward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Tambah Pemasukan",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 6.dp)
            )
        }

        Button(
            onClick = onAddExpense,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = finColors.expense,
                contentColor = MaterialTheme.colorScheme.onError
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .testTag("btn_add_expense")
        ) {
            Icon(
                imageVector = Icons.Outlined.ArrowUpward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Tambah Pengeluaran",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}

@Composable
fun BudgetSummaryDashboardCard(
    budgetSummaries: List<BudgetSummaryItem>,
    totalBudgetLimit: Long,
    totalBudgetSpent: Long,
    onSeeAllBudgets: () -> Unit,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val overallRatio = if (totalBudgetLimit > 0L) {
        (totalBudgetSpent.toFloat() / totalBudgetLimit.toFloat()).coerceIn(0f, 1f)
    } else 0f

    SoftNeumorphicCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_budget_summary_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ringkasan Anggaran Bulan Ini",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (totalBudgetLimit > 0L) {
                            "Rencana ${RupiahFormatter.format(totalBudgetLimit)} • Aktual ${RupiahFormatter.format(totalBudgetSpent)}"
                        } else {
                            "Belum ada rencana anggaran tercatat"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onSeeAllBudgets,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("see_all_budgets_btn")
                ) {
                    Text("Lihat Semua")
                }
            }

            if (budgetSummaries.isEmpty()) {
                SoftNeumorphicInset(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Belum ada batas anggaran kategori. Atur anggaran di tab Anggaran.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LinearProgressIndicator(
                    progress = { overallRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                    color = when {
                        overallRatio >= 1f -> finColors.expense
                        overallRatio >= 0.8f -> finColors.warning
                        else -> MaterialTheme.colorScheme.primary
                    },
                    trackColor = finColors.sunkenSurface,
                    strokeCap = StrokeCap.Round
                )

                budgetSummaries.take(3).forEach { item ->
                    val statusColor = when {
                        item.usageRatio >= 1f -> finColors.expense
                        item.usageRatio >= 0.8f -> finColors.warning
                        else -> finColors.income
                    }
                    val statusIcon = when {
                        item.usageRatio >= 0.8f -> Icons.Outlined.WarningAmber
                        else -> Icons.Outlined.CheckCircle
                    }
                    SoftNeumorphicInset(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = statusIcon,
                                        contentDescription = null,
                                        tint = statusColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = item.categoryName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "${(item.usageRatio * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor
                                )
                            }
                            LinearProgressIndicator(
                                progress = { item.usageRatio.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = Color(item.colorHex),
                                trackColor = MaterialTheme.colorScheme.surface,
                                strokeCap = StrokeCap.Round
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Aktual: ${RupiahFormatter.format(item.spentRupiah)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (item.remainingRupiah >= 0L) {
                                        "Sisa: ${RupiahFormatter.format(item.remainingRupiah)}"
                                    } else {
                                        "Lewat: ${RupiahFormatter.format(-item.remainingRupiah)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = statusColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GoalsSummaryDashboardCard(
    goals: List<GoalSummaryItem>,
    isDemoMode: Boolean,
    onSeeAllGoals: () -> Unit,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current

    SoftNeumorphicCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_goals_summary_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ringkasan Target Dana",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isDemoMode) {
                            "Progres tabungan tujuan keluarga (Data contoh demo)"
                        } else {
                            "Dihitung dari setoran target dana tersimpan"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onSeeAllGoals,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("see_all_goals_btn")
                ) {
                    Text("Lihat Semua")
                }
            }

            if (goals.isEmpty()) {
                SoftNeumorphicInset(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Belum ada target dana tercatat. Buat target dana di tab Tujuan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                goals.take(3).forEach { item ->
                    SoftNeumorphicInset(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Flag,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = item.goal.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = String.format(Locale.US, "%.0f%%", item.progressRatio * 100f),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            LinearProgressIndicator(
                                progress = { item.progressRatio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surface,
                                strokeCap = StrokeCap.Round
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${RupiahFormatter.format(item.collectedRupiah)} / ${RupiahFormatter.format(item.goal.targetRupiah)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = item.goal.targetDateEpochDay?.let {
                                        "Target: ${DateUtils.formatShortDate(it)}"
                                    } ?: "Tanpa tanggal",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = finColors.info
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DebtAndShoppingDashboardCard(
    debtSummaries: List<DebtSummaryItem>,
    totalRemainingDebt: Long,
    shoppingItemCount: Int,
    pendingConvertShoppingCount: Int,
    onOpenDebts: () -> Unit,
    onOpenShopping: () -> Unit,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current

    SoftNeumorphicCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_debt_shopping_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Utang & Daftar Belanja",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SoftNeumorphicCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shortcut_debt_card"),
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(12.dp),
                    containerColor = finColors.sunkenSurface,
                    onClick = onOpenDebts
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CreditCard,
                                contentDescription = null,
                                tint = finColors.expense,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Utang",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (debtSummaries.isEmpty()) {
                            Text(
                                text = "Belum ada catatan",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = RupiahFormatter.formatCompact(totalRemainingDebt),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (totalRemainingDebt > 0L) finColors.expense else finColors.income
                            )
                            Text(
                                text = "${debtSummaries.count { !it.isPaidOff }} aktif",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                SoftNeumorphicCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shortcut_shopping_card"),
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(12.dp),
                    containerColor = finColors.sunkenSurface,
                    onClick = onOpenShopping
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ShoppingBag,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Daftar Belanja",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (shoppingItemCount == 0) {
                            Text(
                                text = "Daftar kosong",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "$shoppingItemCount barang",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (pendingConvertShoppingCount > 0) {
                                    "$pendingConvertShoppingCount siap dicatat"
                                } else {
                                    "Ketuk untuk kelola"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (pendingConvertShoppingCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FintechTotalBalanceCard(
    totalActiveWalletBalance: Long,
    activeWalletCount: Int,
    unallocatedSummary: UnallocatedSummary,
    totalIncome: Long,
    totalExpense: Long,
    netCashFlow: Long,
    periodLabel: String,
    onOpenWallets: () -> Unit,
    onReviewUnallocated: () -> Unit,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val flowColor = if (netCashFlow >= 0L) finColors.income else finColors.expense

    SoftNeumorphicCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("fintech_total_balance_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Total Saldo Dompet",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$activeWalletCount dompet aktif • $periodLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onOpenWallets,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("btn_balance_card_wallets")
                ) {
                    Text("Dompet")
                }
            }

            Text(
                text = RupiahFormatter.format(totalActiveWalletBalance),
                style = TabularAmountDisplay,
                color = if (totalActiveWalletBalance >= 0L) MaterialTheme.colorScheme.onSurface else finColors.expense,
                modifier = Modifier.testTag("fintech_total_balance_amount")
            )

            if (unallocatedSummary.hasUnallocated) {
                Surface(
                    onClick = onReviewUnallocated,
                    shape = RoundedCornerShape(12.dp),
                    color = finColors.warningContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dasbor_unallocated_notice")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = finColors.warning,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Saldo belum lengkap: ${unallocatedSummary.count} transaksi lama (${RupiahFormatter.formatCompact(unallocatedSummary.totalAbsoluteNominalRupiah)}) belum dialokasikan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Tinjau",
                            style = MaterialTheme.typography.labelMedium,
                            color = finColors.warning,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SoftNeumorphicInset(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("income_summary_tile"),
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Masuk", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = RupiahFormatter.formatCompact(totalIncome),
                            style = TabularAmountSmall,
                            color = finColors.income,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                SoftNeumorphicInset(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("expense_summary_tile"),
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Keluar", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = RupiahFormatter.formatCompact(totalExpense),
                            style = TabularAmountSmall,
                            color = finColors.expense,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                SoftNeumorphicInset(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("net_flow_summary_tile"),
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Arus Bersih", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = RupiahFormatter.formatCompact(netCashFlow),
                            style = TabularAmountSmall,
                            color = flowColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WalletCardsCarouselSection(
    walletBalances: List<WalletBalanceItem>,
    onWalletClick: (String) -> Unit,
    onManageWallets: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeWallets = walletBalances.filter { !it.wallet.isArchived }
    val finColors = LocalFinanceColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("wallet_carousel_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Dompet Anda",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            TextButton(
                onClick = onManageWallets,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("btn_manage_wallets")
            ) {
                Text("Kelola Dompet")
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(activeWallets.size, key = { idx -> activeWallets[idx].wallet.id }) { idx ->
                val item = activeWallets[idx]
                val wallet = item.wallet
                val accent = when (wallet.walletType) {
                    WalletType.CASH -> finColors.income
                    WalletType.FAMILY_ACCOUNT -> MaterialTheme.colorScheme.secondary
                    WalletType.DIGITAL_WALLET -> finColors.info
                    WalletType.CUSTOM -> MaterialTheme.colorScheme.primary
                }
                SoftNeumorphicCard(
                    modifier = Modifier
                        .width(184.dp)
                        .testTag("dasbor_wallet_card_${wallet.id}"),
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { onWalletClick(wallet.id) }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = wallet.walletType.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (wallet.ownerName.isNotBlank()) {
                                Text(
                                    text = wallet.ownerName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                        Text(
                            text = wallet.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = RupiahFormatter.format(item.currentBalanceRupiah),
                            style = TabularAmountMedium,
                            color = if (item.currentBalanceRupiah >= 0L) MaterialTheme.colorScheme.onSurface else finColors.expense,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ConciseActionSummaryCard(
    debtSummaries: List<DebtSummaryItem>,
    totalRemainingDebt: Long,
    goalSummaries: List<GoalSummaryItem>,
    shoppingCount: Int,
    pendingConvertShoppingCount: Int,
    recentTransactions: List<Transaction>,
    categoryMap: Map<String, Category>,
    onOpenDebts: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenShopping: () -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenTransaction: (Transaction) -> Unit,
    nearLimitBudgets: List<BudgetSummaryItem> = emptyList(),
    onSeeAllBudgets: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val activeDebts = debtSummaries.filter { !it.isPaidOff }
    val overdueCount = activeDebts.count { it.isOverdue }

    SoftNeumorphicCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("concise_action_summary_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Ringkasan & Tindak Lanjut",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SoftNeumorphicCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shortcut_debt_card"),
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(10.dp),
                    containerColor = finColors.sunkenSurface,
                    onClick = onOpenDebts
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Utang", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (activeDebts.isEmpty()) "Lunas" else RupiahFormatter.formatCompact(totalRemainingDebt),
                            style = TabularAmountSmall,
                            color = if (overdueCount > 0) finColors.expense else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (overdueCount > 0) "$overdueCount jatuh tempo" else "${activeDebts.size} aktif",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (overdueCount > 0) finColors.expense else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                SoftNeumorphicCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shortcut_goals_card"),
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(10.dp),
                    containerColor = finColors.sunkenSurface,
                    onClick = onOpenGoals
                ) {
                    val avgPct = if (goalSummaries.isEmpty()) 0 else {
                        ((goalSummaries.map { it.progressRatio }.average()) * 100).toInt()
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Target Dana", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${goalSummaries.size} tujuan",
                            style = TabularAmountSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (goalSummaries.isEmpty()) "Atur target" else "Rata-rata $avgPct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                SoftNeumorphicCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shortcut_shopping_card"),
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(10.dp),
                    containerColor = finColors.sunkenSurface,
                    onClick = onOpenShopping
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Belanja", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "$shoppingCount item",
                            style = TabularAmountSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (pendingConvertShoppingCount > 0) "$pendingConvertShoppingCount siap catat" else "Lihat daftar",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (pendingConvertShoppingCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (nearLimitBudgets.isNotEmpty()) {
                val topBudget = nearLimitBudgets.maxBy { it.usageRatio }
                val topPct = (topBudget.usageRatio * 100).toInt()
                val budgetColor = if (topBudget.usageRatio >= 1f) finColors.expense else finColors.warning
                Surface(
                    onClick = onSeeAllBudgets,
                    shape = RoundedCornerShape(12.dp),
                    color = if (topBudget.usageRatio >= 1f) finColors.expenseContainer else finColors.warningContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("near_limit_budget_alert")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = budgetColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (nearLimitBudgets.size == 1) {
                                    "Anggaran hampir habis: ${topBudget.categoryName} ($topPct%)"
                                } else {
                                    "${nearLimitBudgets.size} anggaran >=80% (tertinggi ${topBudget.categoryName} $topPct%)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Cek",
                            style = MaterialTheme.typography.labelMedium,
                            color = budgetColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (recentTransactions.isNotEmpty()) {
                LedgerRuleDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Transaksi Terbaru",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = onOpenTransactions,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Semua")
                    }
                }

                recentTransactions.take(3).forEach { tx ->
                    val cat = categoryMap[tx.categoryId]
                    val isIncome = tx.type == TransactionType.INCOME
                    val amountColor = if (isIncome) finColors.income else finColors.expense
                    SoftNeumorphicCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        containerColor = finColors.sunkenSurface,
                        onClick = { onOpenTransaction(tx) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = tx.note.ifBlank { cat?.name ?: "Transaksi" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${DateUtils.formatShortDate(tx.dateEpochDay)} • ${cat?.name ?: "Kategori"}${if (!tx.isWalletAllocated) " • Belum dialokasikan" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = RupiahFormatter.format(if (isIncome) tx.amountRupiah else -tx.amountRupiah, includeSign = true),
                                style = TabularAmountSmall,
                                color = amountColor
                            )
                        }
                    }
                }
            }
        }
    }
}

