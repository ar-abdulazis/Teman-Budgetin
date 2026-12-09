package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.calculation.RupiahFormatter
import com.example.model.DebtRecommendationReport
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.rememberPrefersReducedMotion

@Composable
fun DebtPaymentRecommendationCard(
    report: DebtRecommendationReport,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val prefersReducedMotion = rememberPrefersReducedMotion()
    var expanded by remember { mutableStateOf(true) }

    SoftNeumorphicCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("debt_recommendation_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(finColors.infoContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lightbulb,
                            contentDescription = null,
                            tint = finColors.info,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Saran Urutan Pembayaran",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Saran",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = finColors.info,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(finColors.infoContainer)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "Terpisah dari daftar utama • Berdasarkan jatuh tempo, bunga/denda, minimum, prioritas & sisa kas",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Tutup saran" else "Buka saran"
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = if (prefersReducedMotion) EnterTransition.None else fadeIn(tween(180)) + expandVertically(tween(180)),
                exit = if (prefersReducedMotion) ExitTransition.None else fadeOut(tween(140)) + shrinkVertically(tween(140))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SoftNeumorphicInset(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Sisa kas bulan ini setelah kebutuhan penting: ${RupiahFormatter.format(report.availableCashAfterEssentialsRupiah)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (report.availableCashAfterEssentialsRupiah > 0L) finColors.income else finColors.warning
                            )
                            Text(
                                text = "Pemasukan rutin ${RupiahFormatter.format(report.monthlyIncomeReferenceRupiah)} • Pengeluaran penting ${RupiahFormatter.format(report.monthlyEssentialExpenseRupiah)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (report.recommendations.isEmpty()) {
                        Text(
                            text = "Belum ada utang aktif yang perlu diurutkan pembayarannya.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        report.recommendations.forEach { rec ->
                            SoftNeumorphicInset(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("debt_rec_item_${rec.summary.debt.id}"),
                                cornerRadius = 12.dp,
                                contentPadding = PaddingValues(10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "#${rec.rank} • ${rec.summary.debt.partyName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "Sisa ${RupiahFormatter.format(rec.summary.remainingPrincipalRupiah)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = finColors.expense,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (rec.suggestedAllocationRupiah > 0L) {
                                        Text(
                                            text = "Estimasi alokasi dari sisa kas: ${RupiahFormatter.format(rec.suggestedAllocationRupiah)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = finColors.income,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    } else {
                                        Text(
                                            text = "Sisa kas bulan ini belum mencukupi alokasi tambahan; prioritaskan sesuai kondisi keluarga.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = finColors.warning
                                        )
                                    }
                                    rec.reasons.forEach { reason ->
                                        Text(
                                            text = "• $reason",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = report.disclaimer,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
