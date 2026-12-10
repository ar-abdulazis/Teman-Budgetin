@file:OptIn(ExperimentalLayoutApi::class)

package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calculation.RupiahFormatter
import com.example.model.CategoryExpenseSlice
import com.example.model.TrendPoint
import com.example.ui.theme.LocalFinanceColors
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.rememberPrefersReducedMotion
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpenseDonutChartCard(
    slices: List<CategoryExpenseSlice>,
    totalExpense: Long,
    periodLabel: String,
    isDemoMode: Boolean,
    isOfflineMode: Boolean = false,
    isDeviceOnline: Boolean = true,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    var selectedCategoryId by remember(slices) { mutableStateOf<String?>(null) }
    val selectedSlice = slices.firstOrNull { it.categoryId == selectedCategoryId }

    SoftNeumorphicCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("expense_donut_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = "Pengeluaran per Kategori",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = periodLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DataSourceModePill(
                    isDemoMode = isDemoMode,
                    isOfflineMode = isOfflineMode,
                    isDeviceOnline = isDeviceOnline
                )
            }

            if (slices.isEmpty() || totalExpense <= 0L) {
                SoftNeumorphicInset(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Text(
                        text = "Belum ada pengeluaran tercatat pada periode ini. Tambahkan transaksi pengeluaran atau ubah filter waktu.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                // Donut Canvas + Center Numerical Summary
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val donutSize = 186.dp
                    val strokeColorSurface = MaterialTheme.colorScheme.surface
                    Canvas(
                        modifier = Modifier
                            .size(donutSize)
                            .semantics {
                                contentDescription = "Grafik donat pengeluaran per kategori dengan total ${RupiahFormatter.format(totalExpense)}"
                            }
                            .testTag("donut_chart_canvas")
                    ) {
                        val ringWidth = 28.dp.toPx()
                        val gapAngle = if (slices.size > 1) 2.5f else 0f
                        val totalGap = gapAngle * slices.size
                        val availableSweep = (360f - totalGap).coerceAtLeast(180f)
                        var startAngle = -90f

                        slices.forEach { slice ->
                            val sweep = (slice.percentage / 100f) * availableSweep
                            val isSelected = selectedSlice == null || selectedSlice.categoryId == slice.categoryId
                            val baseColor = Color(slice.colorHex)
                            val drawColor = if (isSelected) baseColor else baseColor.copy(alpha = 0.28f)
                            val activeStroke = if (selectedSlice?.categoryId == slice.categoryId) ringWidth + 5.dp.toPx() else ringWidth

                            drawArc(
                                color = drawColor,
                                startAngle = startAngle,
                                sweepAngle = sweep.coerceAtLeast(1f),
                                useCenter = false,
                                topLeft = Offset(activeStroke / 2f, activeStroke / 2f),
                                size = Size(size.width - activeStroke, size.height - activeStroke),
                                style = Stroke(width = activeStroke, cap = StrokeCap.Butt)
                            )
                            startAngle += sweep + gapAngle
                        }

                        // Subtle inner ring accent
                        drawCircle(
                            color = strokeColorSurface.copy(alpha = 0.15f),
                            radius = (size.minDimension / 2f) - ringWidth - 4.dp.toPx()
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 42.dp)
                    ) {
                        Text(
                            text = selectedSlice?.categoryName ?: "Total Keluar",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = RupiahFormatter.formatCompact(selectedSlice?.amountRupiah ?: totalExpense),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (selectedSlice != null) {
                            Text(
                                text = String.format(Locale.US, "%.1f%%", selectedSlice.percentage),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (finColors.isDark) MaterialTheme.colorScheme.primary else Color(selectedSlice.colorHex),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Explicit Legend + Numbers (never relies on color alone)
                SoftNeumorphicInset(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        slices.forEachIndexed { index, slice ->
                            val isSelected = selectedCategoryId == slice.categoryId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) Color(slice.colorHex).copy(alpha = 0.12f)
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        selectedCategoryId = if (isSelected) null else slice.categoryId
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp)
                                    .testTag("donut_legend_item_${slice.categoryId}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(Color(slice.colorHex))
                                    )
                                    Text(
                                        text = "${index + 1}. ${slice.categoryName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = RupiahFormatter.format(slice.amountRupiah),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1f%%", slice.percentage),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.widthIn(min = 48.dp),
                                        textAlign = TextAlign.End
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IncomeExpenseLineChartCard(
    trendPoints: List<TrendPoint>,
    totalIncome: Long,
    totalExpense: Long,
    periodLabel: String,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val prefersReducedMotion = rememberPrefersReducedMotion()
    val textMeasurer = rememberTextMeasurer()
    var showDataTable by remember { mutableStateOf(false) }
    var selectedPointIndex by remember(trendPoints) {
        mutableIntStateOf((trendPoints.size - 1).coerceAtLeast(0))
    }

    SoftNeumorphicCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("income_expense_line_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Grafik Pemasukan & Pengeluaran",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = periodLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = { showDataTable = !showDataTable },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("toggle_line_table_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TableChart,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (showDataTable) "Tutup Tabel" else "Tabel Angka",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            // Explicit Legend with Shape + Color + Totals (responsive wrap on compact widths / high fontScale)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                if (maxWidth < 340.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LegendSeriesBadge(
                            label = "Pemasukan (Garis Utuh)",
                            amountText = RupiahFormatter.formatCompact(totalIncome),
                            color = finColors.income,
                            isDashed = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LegendSeriesBadge(
                            label = "Pengeluaran (Garis Putus)",
                            amountText = RupiahFormatter.formatCompact(totalExpense),
                            color = finColors.expense,
                            isDashed = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LegendSeriesBadge(
                            label = "Pemasukan (Garis Utuh)",
                            amountText = RupiahFormatter.formatCompact(totalIncome),
                            color = finColors.income,
                            isDashed = false,
                            modifier = Modifier.weight(1f)
                        )
                        LegendSeriesBadge(
                            label = "Pengeluaran (Garis Putus)",
                            amountText = RupiahFormatter.formatCompact(totalExpense),
                            color = finColors.expense,
                            isDashed = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            val hasNonZero = trendPoints.any { it.incomeRupiah > 0L || it.expenseRupiah > 0L }
            if (trendPoints.isEmpty() || !hasNonZero) {
                SoftNeumorphicInset(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Text(
                        text = "Belum ada pergerakan pemasukan atau pengeluaran pada rentang ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                val maxVal = trendPoints.maxOf { maxOf(it.incomeRupiah, it.expenseRupiah) }.coerceAtLeast(100_000L)
                val axisLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                val gridLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                val incomeColor = finColors.income
                val expenseColor = finColors.expense
                val pointSurfaceColor = MaterialTheme.colorScheme.surface

                val labelStyle = TextStyle(
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 10.sp,
                    color = axisLabelColor,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                )

                SoftNeumorphicInset(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .semantics {
                                    contentDescription = "Grafik garis pemasukan ${RupiahFormatter.format(totalIncome)} dan pengeluaran ${RupiahFormatter.format(totalExpense)}"
                                }
                                .testTag("line_chart_canvas")
                        ) {
                            val yLabelLayouts = listOf(0f, 0.5f, 1f).map { fraction ->
                                val valAtLine = (maxVal * fraction).toLong()
                                fraction to textMeasurer.measure(
                                    text = RupiahFormatter.formatCompact(valAtLine),
                                    style = labelStyle
                                )
                            }
                            val xLabelLayouts = trendPoints.map { pt ->
                                textMeasurer.measure(text = pt.label, style = labelStyle)
                            }
                            val maxYLabelWidth = yLabelLayouts.maxOfOrNull { it.second.size.width }?.toFloat() ?: 0f
                            val maxXLabelHeight = xLabelLayouts.maxOfOrNull { it.size.height }?.toFloat() ?: 0f

                            val leftPad = (maxYLabelWidth + 10.dp.toPx()).coerceAtLeast(52.dp.toPx())
                            val rightPad = 14.dp.toPx()
                            val topPad = 14.dp.toPx()
                            val bottomPad = (maxXLabelHeight + 12.dp.toPx()).coerceAtLeast(26.dp.toPx())

                            val plotWidth = (size.width - leftPad - rightPad).coerceAtLeast(40f)
                            val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(40f)

                            // Y-Axis Gridlines + Rupiah Labels (0%, 50%, 100%)
                            yLabelLayouts.forEach { (fraction, measured) ->
                                val y = topPad + plotHeight * (1f - fraction)
                                drawLine(
                                    color = gridLineColor,
                                    start = Offset(leftPad, y),
                                    end = Offset(leftPad + plotWidth, y),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                                )
                                drawText(
                                    textLayoutResult = measured,
                                    topLeft = Offset(
                                        x = (leftPad - measured.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                                        y = (y - measured.size.height / 2f).coerceIn(0f, topPad + plotHeight - measured.size.height / 2f)
                                    )
                                )
                            }

                            val count = trendPoints.size
                            val stepX = if (count > 1) plotWidth / (count - 1).toFloat() else 0f

                            fun xFor(idx: Int): Float {
                                return if (count == 1) leftPad + plotWidth / 2f else leftPad + idx * stepX
                            }

                            fun yFor(amount: Long): Float {
                                val ratio = (amount.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                                return topPad + plotHeight * (1f - ratio)
                            }

                            // Selected column guide line
                            val clampedSel = selectedPointIndex.coerceIn(0, count - 1)
                            val selX = xFor(clampedSel)
                            drawLine(
                                color = axisLabelColor.copy(alpha = 0.25f),
                                start = Offset(selX, topPad),
                                end = Offset(selX, topPad + plotHeight),
                                strokeWidth = 1.5.dp.toPx()
                            )

                            // Income Path (solid line)
                            val incomePath = Path()
                            val expensePath = Path()
                            trendPoints.forEachIndexed { idx, pt ->
                                val x = xFor(idx)
                                val yInc = yFor(pt.incomeRupiah)
                                val yExp = yFor(pt.expenseRupiah)
                                if (idx == 0) {
                                    incomePath.moveTo(x, yInc)
                                    expensePath.moveTo(x, yExp)
                                } else {
                                    incomePath.lineTo(x, yInc)
                                    expensePath.lineTo(x, yExp)
                                }
                            }

                            if (count > 1) {
                                drawPath(
                                    path = incomePath,
                                    color = incomeColor,
                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawPath(
                                    path = expensePath,
                                    color = expenseColor,
                                    style = Stroke(
                                        width = 3.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                                    )
                                )
                            }

                            // Draw Points & collision-free X-Axis Labels
                            var lastDrawnRightX = Float.NEGATIVE_INFINITY
                            val minXGapPx = 6.dp.toPx()
                            val lastLabelWidth = xLabelLayouts.lastOrNull()?.size?.width?.toFloat() ?: 0f
                            val lastLabelLeft = if (count > 0) {
                                (xFor(count - 1) - lastLabelWidth / 2f)
                                    .coerceIn(leftPad - 4f, (size.width - lastLabelWidth).coerceAtLeast(leftPad - 4f))
                            } else Float.POSITIVE_INFINITY

                            trendPoints.forEachIndexed { idx, _ ->
                                val x = xFor(idx)
                                val yInc = yFor(trendPoints[idx].incomeRupiah)
                                val yExp = yFor(trendPoints[idx].expenseRupiah)
                                val isSelected = idx == clampedSel

                                // Income point: solid filled circle
                                drawCircle(
                                    color = incomeColor,
                                    radius = if (isSelected) 6.dp.toPx() else 4.dp.toPx(),
                                    center = Offset(x, yInc)
                                )

                                // Expense point: ring marker (hollow center)
                                drawCircle(
                                    color = pointSurfaceColor,
                                    radius = if (isSelected) 6.dp.toPx() else 4.dp.toPx(),
                                    center = Offset(x, yExp)
                                )
                                drawCircle(
                                    color = expenseColor,
                                    radius = if (isSelected) 6.dp.toPx() else 4.dp.toPx(),
                                    center = Offset(x, yExp),
                                    style = Stroke(width = 2.5.dp.toPx())
                                )

                                val xMeasured = xLabelLayouts[idx]
                                val drawX = (x - xMeasured.size.width / 2f)
                                    .coerceIn(leftPad - 4f, (size.width - xMeasured.size.width).coerceAtLeast(leftPad - 4f))
                                val drawRight = drawX + xMeasured.size.width
                                val isLast = idx == count - 1
                                val fitsAfterPrev = drawX >= lastDrawnRightX + minXGapPx
                                val collidesWithLast = !isLast && (drawRight + minXGapPx > lastLabelLeft)
                                if (fitsAfterPrev && !collidesWithLast) {
                                    drawText(
                                        textLayoutResult = xMeasured,
                                        topLeft = Offset(
                                            x = drawX,
                                            y = topPad + plotHeight + 8.dp.toPx()
                                        )
                                    )
                                    lastDrawnRightX = drawRight
                                }
                            }
                        }

                        // Period Point Selector Chips (horizontally scrollable so many points remain readable & tappable)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            trendPoints.forEachIndexed { idx, pt ->
                                val isSelected = idx == selectedPointIndex.coerceIn(0, trendPoints.lastIndex)
                                Box(
                                    modifier = Modifier
                                        .widthIn(min = 56.dp)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surface
                                        )
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedPointIndex = idx }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = pt.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        val activePoint = trendPoints[selectedPointIndex.coerceIn(0, trendPoints.lastIndex)]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Titik ${activePoint.label}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Masuk: ${RupiahFormatter.format(activePoint.incomeRupiah)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = finColors.income,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Keluar: ${RupiahFormatter.format(activePoint.expenseRupiah)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = finColors.expense,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Numerical Data Table Toggle
                AnimatedVisibility(
                    visible = showDataTable,
                    enter = if (prefersReducedMotion) EnterTransition.None else fadeIn(tween(180)) + expandVertically(tween(180)),
                    exit = if (prefersReducedMotion) ExitTransition.None else fadeOut(tween(140)) + shrinkVertically(tween(140))
                ) {
                    SoftNeumorphicInset(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("line_chart_data_table"),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Periode",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(0.9f)
                                )
                                Text(
                                    text = "Masuk",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1.1f)
                                )
                                Text(
                                    text = "Keluar",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1.1f)
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            trendPoints.forEach { pt ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp)
                                ) {
                                    Text(
                                        text = pt.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                    Text(
                                        text = RupiahFormatter.format(pt.incomeRupiah),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = finColors.income,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1.1f)
                                    )
                                    Text(
                                        text = RupiahFormatter.format(pt.expenseRupiah),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = finColors.expense,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1.1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendSeriesBadge(
    label: String,
    amountText: String,
    color: Color,
    isDashed: Boolean,
    modifier: Modifier = Modifier
) {
    SoftNeumorphicInset(
        modifier = modifier,
        cornerRadius = 12.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Canvas(modifier = Modifier.size(width = 18.dp, height = 10.dp)) {
                    val midY = size.height / 2f
                    drawLine(
                        color = color,
                        start = Offset(0f, midY),
                        end = Offset(size.width, midY),
                        strokeWidth = 2.5.dp.toPx(),
                        pathEffect = if (isDashed) PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f) else null
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = amountText,
                style = MaterialTheme.typography.titleSmall,
                color = color,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SelectableTrendChartCard(
    trendPoints: List<TrendPoint>,
    totalIncome: Long,
    totalExpense: Long,
    currentWalletBalance: Long,
    unallocatedCount: Int,
    periodLabel: String,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val prefersReducedMotion = rememberPrefersReducedMotion()
    val textMeasurer = rememberTextMeasurer()
    var selectedMode by remember { mutableStateOf(com.example.model.TrendChartSeriesMode.INCOME) }
    var showDataTable by remember { mutableStateOf(false) }
    var selectedPointIndex by remember(trendPoints) {
        mutableIntStateOf((trendPoints.size - 1).coerceAtLeast(0))
    }

    val activeColor = when (selectedMode) {
        com.example.model.TrendChartSeriesMode.INCOME -> finColors.income
        com.example.model.TrendChartSeriesMode.EXPENSE -> finColors.expense
        com.example.model.TrendChartSeriesMode.BALANCE -> MaterialTheme.colorScheme.primary
    }
    val headlineAmount = when (selectedMode) {
        com.example.model.TrendChartSeriesMode.INCOME -> totalIncome
        com.example.model.TrendChartSeriesMode.EXPENSE -> totalExpense
        com.example.model.TrendChartSeriesMode.BALANCE -> currentWalletBalance
    }

    SoftNeumorphicCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("selectable_trend_chart_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tren Keuangan",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = periodLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = { showDataTable = !showDataTable },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("toggle_trend_table_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TableChart,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (showDataTable) "Tutup Tabel" else "Tabel",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            // Segmented Switcher: Pemasukan | Pengeluaran | Saldo
            SoftNeumorphicInset(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 12.dp,
                contentPadding = PaddingValues(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    com.example.model.TrendChartSeriesMode.entries.forEach { mode ->
                        val selected = selectedMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.surface
                                    else Color.Transparent
                                )
                                .border(
                                    width = if (selected) 1.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.outline else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedMode = mode }
                                .padding(vertical = 8.dp, horizontal = 6.dp)
                                .testTag("trend_mode_${mode.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = when (selectedMode) {
                            com.example.model.TrendChartSeriesMode.INCOME -> "Total Pemasukan Periode"
                            com.example.model.TrendChartSeriesMode.EXPENSE -> "Total Pengeluaran Periode"
                            com.example.model.TrendChartSeriesMode.BALANCE -> "Saldo Dompet Aktif"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = RupiahFormatter.format(headlineAmount),
                        style = com.example.ui.theme.TabularAmountLarge,
                        color = activeColor
                    )
                }
                if (selectedMode == com.example.model.TrendChartSeriesMode.BALANCE && unallocatedCount > 0) {
                    Text(
                        text = "Belum mencakup $unallocatedCount trx lama",
                        style = MaterialTheme.typography.labelSmall,
                        color = finColors.warning
                    )
                }
            }

            val seriesValues = remember(trendPoints, selectedMode) {
                trendPoints.map { pt ->
                    when (selectedMode) {
                        com.example.model.TrendChartSeriesMode.INCOME -> pt.incomeRupiah
                        com.example.model.TrendChartSeriesMode.EXPENSE -> pt.expenseRupiah
                        com.example.model.TrendChartSeriesMode.BALANCE -> pt.balanceRupiah
                    }
                }
            }
            val hasAnyPointValue = seriesValues.any { it != 0L }
            if (trendPoints.isEmpty() || (!hasAnyPointValue && selectedMode != com.example.model.TrendChartSeriesMode.BALANCE)) {
                SoftNeumorphicInset(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Text(
                        text = "Belum ada pergerakan ${selectedMode.label.lowercase()} pada rentang waktu ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                val minVal = minOf(0L, seriesValues.minOrNull() ?: 0L)
                val rawMax = seriesValues.maxOrNull() ?: 0L
                val maxVal = maxOf(rawMax, minVal + 100_000L)
                val range = (maxVal - minVal).coerceAtLeast(1L)

                val axisLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                val gridLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                val pointSurfaceColor = MaterialTheme.colorScheme.surface
                val labelStyle = TextStyle(
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 10.sp,
                    color = axisLabelColor,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum"
                )

                SoftNeumorphicInset(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .semantics {
                                    contentDescription = "Grafik tren ${selectedMode.label} untuk $periodLabel"
                                }
                                .testTag("selectable_trend_canvas")
                        ) {
                            val yLabelLayouts = listOf(0f, 0.5f, 1f).map { fraction ->
                                val valAtLine = minVal + (range * fraction).toLong()
                                fraction to textMeasurer.measure(
                                    text = RupiahFormatter.formatCompact(valAtLine),
                                    style = labelStyle
                                )
                            }
                            val xLabelLayouts = trendPoints.map { pt ->
                                textMeasurer.measure(text = pt.label, style = labelStyle)
                            }
                            val maxYLabelWidth = yLabelLayouts.maxOfOrNull { it.second.size.width }?.toFloat() ?: 0f
                            val maxXLabelHeight = xLabelLayouts.maxOfOrNull { it.size.height }?.toFloat() ?: 0f

                            val leftPad = (maxYLabelWidth + 10.dp.toPx()).coerceAtLeast(52.dp.toPx())
                            val rightPad = 14.dp.toPx()
                            val topPad = 14.dp.toPx()
                            val bottomPad = (maxXLabelHeight + 12.dp.toPx()).coerceAtLeast(26.dp.toPx())

                            val plotWidth = (size.width - leftPad - rightPad).coerceAtLeast(40f)
                            val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(40f)

                            yLabelLayouts.forEach { (fraction, measured) ->
                                val y = topPad + plotHeight * (1f - fraction)
                                drawLine(
                                    color = gridLineColor,
                                    start = Offset(leftPad, y),
                                    end = Offset(leftPad + plotWidth, y),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                                )
                                drawText(
                                    textLayoutResult = measured,
                                    topLeft = Offset(
                                        x = (leftPad - measured.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                                        y = (y - measured.size.height / 2f).coerceIn(0f, topPad + plotHeight - measured.size.height / 2f)
                                    )
                                )
                            }

                            val count = trendPoints.size
                            val stepX = if (count > 1) plotWidth / (count - 1).toFloat() else 0f
                            fun xFor(idx: Int): Float = if (count == 1) leftPad + plotWidth / 2f else leftPad + idx * stepX
                            fun yFor(value: Long): Float {
                                val ratio = ((value - minVal).toFloat() / range.toFloat()).coerceIn(0f, 1f)
                                return topPad + plotHeight * (1f - ratio)
                            }

                            val clampedSel = selectedPointIndex.coerceIn(0, count - 1)
                            val selX = xFor(clampedSel)
                            drawLine(
                                color = axisLabelColor.copy(alpha = 0.25f),
                                start = Offset(selX, topPad),
                                end = Offset(selX, topPad + plotHeight),
                                strokeWidth = 1.5.dp.toPx()
                            )

                            if (count > 1) {
                                val linePath = Path()
                                val areaPath = Path()
                                seriesValues.forEachIndexed { idx, v ->
                                    val x = xFor(idx)
                                    val y = yFor(v)
                                    if (idx == 0) {
                                        linePath.moveTo(x, y)
                                        areaPath.moveTo(x, topPad + plotHeight)
                                        areaPath.lineTo(x, y)
                                    } else {
                                        linePath.lineTo(x, y)
                                        areaPath.lineTo(x, y)
                                    }
                                    if (idx == count - 1) {
                                        areaPath.lineTo(x, topPad + plotHeight)
                                        areaPath.close()
                                    }
                                }
                                drawPath(
                                    path = areaPath,
                                    color = activeColor.copy(alpha = 0.12f)
                                )
                                drawPath(
                                    path = linePath,
                                    color = activeColor,
                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }

                            var lastDrawnRightX = Float.NEGATIVE_INFINITY
                            val minXGapPx = 6.dp.toPx()
                            val lastLabelWidth = xLabelLayouts.lastOrNull()?.size?.width?.toFloat() ?: 0f
                            val lastLabelLeft = if (count > 0) {
                                (xFor(count - 1) - lastLabelWidth / 2f)
                                    .coerceIn(leftPad - 4f, (size.width - lastLabelWidth).coerceAtLeast(leftPad - 4f))
                            } else Float.POSITIVE_INFINITY

                            trendPoints.forEachIndexed { idx, _ ->
                                val x = xFor(idx)
                                val y = yFor(seriesValues[idx])
                                val isSelected = idx == clampedSel
                                drawCircle(
                                    color = pointSurfaceColor,
                                    radius = if (isSelected) 6.5.dp.toPx() else 4.dp.toPx(),
                                    center = Offset(x, y)
                                )
                                drawCircle(
                                    color = activeColor,
                                    radius = if (isSelected) 5.dp.toPx() else 3.dp.toPx(),
                                    center = Offset(x, y)
                                )

                                val xMeasured = xLabelLayouts[idx]
                                val drawX = (x - xMeasured.size.width / 2f)
                                    .coerceIn(leftPad - 4f, (size.width - xMeasured.size.width).coerceAtLeast(leftPad - 4f))
                                val drawRight = drawX + xMeasured.size.width
                                val isLast = idx == count - 1
                                val fitsAfterPrev = drawX >= lastDrawnRightX + minXGapPx
                                val collidesWithLast = !isLast && (drawRight + minXGapPx > lastLabelLeft)
                                if (fitsAfterPrev && !collidesWithLast) {
                                    drawText(
                                        textLayoutResult = xMeasured,
                                        topLeft = Offset(
                                            x = drawX,
                                            y = topPad + plotHeight + 8.dp.toPx()
                                        )
                                    )
                                    lastDrawnRightX = drawRight
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            trendPoints.forEachIndexed { idx, pt ->
                                val isSelected = idx == selectedPointIndex.coerceIn(0, trendPoints.lastIndex)
                                Box(
                                    modifier = Modifier
                                        .widthIn(min = 52.dp)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) activeColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface)
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) activeColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedPointIndex = idx }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = pt.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }

                        val activePoint = trendPoints[selectedPointIndex.coerceIn(0, trendPoints.lastIndex)]
                        val activeValue = seriesValues[selectedPointIndex.coerceIn(0, seriesValues.lastIndex)]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selectedMode.label} • ${activePoint.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = RupiahFormatter.format(activeValue),
                                style = com.example.ui.theme.TabularAmountSmall,
                                color = activeColor
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showDataTable,
                    enter = if (prefersReducedMotion) EnterTransition.None else fadeIn(tween(180)) + expandVertically(tween(180)),
                    exit = if (prefersReducedMotion) ExitTransition.None else fadeOut(tween(140)) + shrinkVertically(tween(140))
                ) {
                    SoftNeumorphicInset(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("trend_chart_data_table"),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text("Periode", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f))
                                Text("Masuk", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                                Text("Keluar", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                                Text("Saldo", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            trendPoints.forEach { pt ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                    Text(pt.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.8f))
                                    Text(RupiahFormatter.formatCompact(pt.incomeRupiah), style = MaterialTheme.typography.labelSmall, color = finColors.income, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                                    Text(RupiahFormatter.formatCompact(pt.expenseRupiah), style = MaterialTheme.typography.labelSmall, color = finColors.expense, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                                    Text(RupiahFormatter.formatCompact(pt.balanceRupiah), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BudgetComparisonBarChartCard(
    budgetSummaries: List<com.example.model.BudgetSummaryItem>,
    totalBudgetLimit: Long,
    totalBudgetSpent: Long,
    onSeeAllBudgets: () -> Unit,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    val items = remember(budgetSummaries) { budgetSummaries.take(5) }
    val globalMax = remember(items) {
        items.maxOfOrNull { maxOf(it.budget.limitRupiah, it.spentRupiah) }?.coerceAtLeast(1L) ?: 1L
    }

    SoftNeumorphicCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("budget_comparison_bar_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Anggaran vs Pengeluaran",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (totalBudgetLimit > 0L) {
                            "Rencana ${RupiahFormatter.formatCompact(totalBudgetLimit)} • Realisasi ${RupiahFormatter.formatCompact(totalBudgetSpent)}"
                        } else {
                            "Perbandingan rencana & aktual bulan berjalan"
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
                    Text("Kelola")
                }
            }

            if (items.isEmpty()) {
                SoftNeumorphicInset(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Belum ada anggaran kategori bulan ini. Atur batas anggaran untuk memantau realisasi pengeluaran.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.outline)
                        )
                        Text("Rencana", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text("Realisasi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(finColors.expense)
                        )
                        Text("Melebihi (>=100%)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                SoftNeumorphicInset(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items.forEach { item ->
                            val statusColor = when {
                                item.usageRatio >= 1f -> finColors.expense
                                item.usageRatio >= 0.8f -> finColors.warning
                                else -> MaterialTheme.colorScheme.primary
                            }
                            val plannedFraction = (item.budget.limitRupiah.toFloat() / globalMax.toFloat()).coerceIn(0.06f, 1f)
                            val spentFraction = (item.spentRupiah.toFloat() / globalMax.toFloat()).coerceIn(0f, 1f)

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = item.categoryName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${(item.usageRatio * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor
                                    )
                                }

                                // Grouped comparative bars: Rencana (top) + Realisasi (bottom)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(plannedFraction)
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(MaterialTheme.colorScheme.outline)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(spentFraction)
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(statusColor)
                                    )
                                }

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Aktual ${RupiahFormatter.formatCompact(item.spentRupiah)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor
                                    )
                                    Text(
                                        text = "Batas ${RupiahFormatter.formatCompact(item.budget.limitRupiah)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

