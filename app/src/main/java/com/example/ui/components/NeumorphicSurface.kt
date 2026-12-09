package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalFinanceColors

/**
 * Kartu arsip buku kas modern:
 * - Permukaan kertas arsip / slate malam dengan ruang kosong nyaman dan batas garis tipis yang tegas.
 * - Bayangan hangat ringan tanpa efek mengkilap berlebihan agar angka dan label tetap jelas.
 */
@Composable
fun SoftNeumorphicCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    containerColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val finColors = LocalFinanceColors.current
    val surface = containerColor ?: finColors.elevatedSurface
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = if (finColors.isDark) 0.78f else 0.85f)
    val shadowColor = finColors.shadowEdge
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .drawBehind {
                val radiusPx = cornerRadius.toPx()
                val cr = CornerRadius(radiusPx, radiusPx)
                drawRoundRect(
                    color = shadowColor.copy(alpha = if (finColors.isDark) 0.36f else 0.22f),
                    topLeft = Offset(0f, 2.dp.toPx()),
                    size = size,
                    cornerRadius = cr
                )
            }
            .clip(shape)
            .background(surface)
            .border(
                width = 1.dp,
                color = borderColor,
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
 * Kontainer cekung (recessed / inset) bergaya kolom catatan arsip untuk filter, catatan, dan ringkasan kecil.
 */
@Composable
fun SoftNeumorphicInset(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val finColors = LocalFinanceColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = if (finColors.isDark) 0.6f else 0.7f)

    Box(
        modifier = modifier
            .clip(shape)
            .background(finColors.sunkenSurface)
            .border(
                width = 1.dp,
                color = borderColor,
                shape = shape
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Ornamen garis ganda ala buku kas retro — murni dekoratif dan terpisah dari teks, angka, atau grafik.
 */
@Composable
fun LedgerRuleDivider(
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.outline
) {
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(
            thickness = 1.5.dp,
            color = accentColor.copy(alpha = 0.45f)
        )
        Spacer(modifier = Modifier.height(2.dp))
        HorizontalDivider(
            thickness = 0.75.dp,
            color = accentColor.copy(alpha = 0.28f)
        )
    }
}

/**
 * Label stempel/arsip kecil (hanya aksen dekoratif di tepi header kartu, tidak di belakang teks utama).
 */
@Composable
fun ArchiveStampBadge(
    label: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(accentColor.copy(alpha = 0.1f))
            .border(
                width = 1.dp,
                color = accentColor.copy(alpha = 0.35f),
                shape = RoundedCornerShape(6.dp)
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accentColor)
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = accentColor
        )
    }
}

@Composable
fun CategoryIconBadge(
    iconKey: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accentColor.copy(alpha = 0.11f))
            .border(
                width = 1.dp,
                color = accentColor.copy(alpha = 0.28f),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(9.dp)
    ) {
        CategoryVectorIcon(
            iconKey = iconKey,
            tint = accentColor
        )
    }
}
