package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalFinanceColors

/**
 * Kartu soft neumorphism halus:
 * - Bayangan lembut bawah-kanan + cahaya tepi halus atas-kiri agar permukaan terasa timbul
 * - Tetap menjaga kontras latar & teks untuk kemudahan baca.
 */
@Composable
fun SoftNeumorphicCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    containerColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val finColors = LocalFinanceColors.current
    val surface = containerColor ?: finColors.elevatedSurface
    val shadowColor = finColors.shadowEdge
    val highlightColor = finColors.highlightEdge
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .drawBehind {
                val radiusPx = cornerRadius.toPx()
                val cr = CornerRadius(radiusPx, radiusPx)
                // Soft drop shadow (bottom-right)
                drawRoundRect(
                    color = shadowColor.copy(alpha = if (finColors.isDark) 0.55f else 0.35f),
                    topLeft = Offset(3.dp.toPx(), 4.dp.toPx()),
                    size = size,
                    cornerRadius = cr
                )
                // Soft highlight halo (top-left)
                drawRoundRect(
                    color = highlightColor.copy(alpha = if (finColors.isDark) 0.32f else 0.78f),
                    topLeft = Offset((-2).dp.toPx(), (-2).dp.toPx()),
                    size = size,
                    cornerRadius = cr
                )
            }
            .clip(shape)
            .background(surface)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        highlightColor.copy(alpha = if (finColors.isDark) 0.45f else 0.9f),
                        shadowColor.copy(alpha = if (finColors.isDark) 0.35f else 0.25f)
                    )
                ),
                shape = shape
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Kontainer cekung (recessed / inset) untuk panel filter, area catatan, dan blok ringkas.
 */
@Composable
fun SoftNeumorphicInset(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val finColors = LocalFinanceColors.current
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .clip(shape)
            .background(finColors.sunkenSurface)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        finColors.shadowEdge.copy(alpha = if (finColors.isDark) 0.65f else 0.45f),
                        finColors.highlightEdge.copy(alpha = if (finColors.isDark) 0.28f else 0.7f)
                    )
                ),
                shape = shape
            )
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun CategoryIconBadge(
    iconKey: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accentColor.copy(alpha = 0.14f))
            .border(
                width = 1.dp,
                color = accentColor.copy(alpha = 0.28f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(10.dp)
    ) {
        CategoryVectorIcon(
            iconKey = iconKey,
            tint = accentColor
        )
    }
}
