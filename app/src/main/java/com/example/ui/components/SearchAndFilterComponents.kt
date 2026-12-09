package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.calculation.DateUtils
import com.example.model.DateRange
import com.example.ui.theme.LocalFinanceColors

enum class ListDateFilter(val label: String) {
    ALL("Semua Tanggal"),
    TODAY("Hari Ini"),
    WEEK("Minggu Ini"),
    MONTH("Bulan Ini"),
    YEAR("Tahun Ini"),
    CUSTOM("Rentang")
}

fun matchesDateFilter(
    epochDay: Long?,
    filter: ListDateFilter,
    customRange: DateRange?,
    referenceDay: Long
): Boolean {
    if (filter == ListDateFilter.ALL) return true
    if (epochDay == null) return false
    return when (filter) {
        ListDateFilter.ALL -> true
        ListDateFilter.TODAY -> epochDay == referenceDay
        ListDateFilter.WEEK -> {
            val (s, e) = DateUtils.weekBounds(referenceDay)
            epochDay in s..e
        }
        ListDateFilter.MONTH -> {
            val (s, e) = DateUtils.monthBounds(referenceDay)
            epochDay in s..e
        }
        ListDateFilter.YEAR -> {
            val (s, e) = DateUtils.yearBounds(referenceDay)
            epochDay in s..e
        }
        ListDateFilter.CUSTOM -> {
            if (customRange == null) true
            else {
                val start = minOf(customRange.startEpochDay, customRange.endEpochDay)
                val end = maxOf(customRange.startEpochDay, customRange.endEpochDay)
                epochDay in start..end
            }
        }
    }
}

@Composable
fun SearchInputField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = "Cari"
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Outlined.Clear,
                        contentDescription = "Bersihkan pencarian"
                    )
                }
            }
        },
        placeholder = { Text(placeholder) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp)
    )
}

@Composable
fun DateFilterChipsRow(
    selectedFilter: ListDateFilter,
    customRange: DateRange?,
    availableFilters: List<ListDateFilter> = ListDateFilter.entries,
    onSelectFilter: (ListDateFilter) -> Unit,
    onOpenCustomRange: () -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val finColors = LocalFinanceColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        availableFilters.forEach { filter ->
            val selected = selectedFilter == filter
            val label = if (filter == ListDateFilter.CUSTOM && selected && customRange != null) {
                "${DateUtils.formatDayMonth(customRange.startEpochDay)} - ${DateUtils.formatDayMonth(customRange.endEpochDay)}"
            } else {
                filter.label
            }
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else finColors.sunkenSurface
                    )
                    .border(
                        width = 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        if (filter == ListDateFilter.CUSTOM) {
                            onOpenCustomRange()
                        } else {
                            onSelectFilter(filter)
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("${testTagPrefix}_${filter.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (filter == ListDateFilter.CUSTOM) {
                    Icon(
                        imageVector = Icons.Outlined.DateRange,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomDateRangePickerDialog(
    initialRange: DateRange,
    onDismiss: () -> Unit,
    onConfirm: (DateRange) -> Unit
) {
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = DateUtils.epochDayToUtcMillis(initialRange.startEpochDay),
        initialSelectedEndDateMillis = DateUtils.epochDayToUtcMillis(initialRange.endEpochDay)
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val startMillis = state.selectedStartDateMillis
                    val endMillis = state.selectedEndDateMillis
                    if (startMillis != null) {
                        val s = DateUtils.millisToEpochDay(startMillis)
                        val e = endMillis?.let { DateUtils.millisToEpochDay(it) } ?: s
                        onConfirm(DateRange(minOf(s, e), maxOf(s, e)))
                    }
                    onDismiss()
                },
                modifier = Modifier.testTag("confirm_list_date_range")
            ) {
                Text("Terapkan", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    ) {
        Column(modifier = Modifier.padding(top = 8.dp)) {
            Text(
                text = "Pilih Rentang Tanggal",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            BoxWithConstraints {
                val pickerHeight = minOf(380.dp, maxHeight * 0.72f).coerceAtLeast(260.dp)
                DateRangePicker(
                    state = state,
                    modifier = Modifier.height(pickerHeight)
                )
            }
        }
    }
}
