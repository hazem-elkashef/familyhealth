package com.hazem.familyhealth.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.hazem.familyhealth.R
import java.time.LocalDate

enum class PeriodPreset { ALL, MONTH, SIX_MONTHS, YEAR, CUSTOM }

/** Start / end (inclusive) of a preset; null means open-ended. */
fun PeriodPreset.range(customFrom: LocalDate?, customTo: LocalDate?): Pair<LocalDate?, LocalDate?> {
    val today = LocalDate.now()
    return when (this) {
        PeriodPreset.ALL -> null to null
        PeriodPreset.MONTH -> today.minusMonths(1) to today
        PeriodPreset.SIX_MONTHS -> today.minusMonths(6) to today
        PeriodPreset.YEAR -> today.minusYears(1) to today
        PeriodPreset.CUSTOM -> customFrom to customTo
    }
}

fun Pair<LocalDate?, LocalDate?>.contains(epochDay: Long): Boolean =
    (first == null || epochDay >= first!!.toEpochDay()) && (second == null || epochDay <= second!!.toEpochDay())

/** Time filter: All · Last month · 6 months · Year · Custom (with From / To dates). */
@Composable
fun PeriodFilter(
    preset: PeriodPreset,
    onPreset: (PeriodPreset) -> Unit,
    customFrom: LocalDate?,
    customTo: LocalDate?,
    onCustomFrom: (LocalDate) -> Unit,
    onCustomTo: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        PeriodPreset.ALL to R.string.period_all,
        PeriodPreset.MONTH to R.string.period_month,
        PeriodPreset.SIX_MONTHS to R.string.period_six_months,
        PeriodPreset.YEAR to R.string.period_year,
        PeriodPreset.CUSTOM to R.string.period_custom,
    )
    Column(modifier) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(options) { (p, label) ->
                FilterChip(
                    selected = preset == p,
                    onClick = { onPreset(p) },
                    label = { Text(stringResource(label)) },
                    leadingIcon = if (p == PeriodPreset.CUSTOM) { { Icon(Icons.Outlined.DateRange, contentDescription = null, modifier = Modifier.size(18.dp)) } } else null,
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                )
            }
        }
        if (preset == PeriodPreset.CUSTOM) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DateField(label = stringResource(R.string.period_from), date = customFrom, onDateChange = onCustomFrom, modifier = Modifier.weight(1f), compact = true)
                DateField(label = stringResource(R.string.period_to), date = customTo, onDateChange = onCustomTo, modifier = Modifier.weight(1f), compact = true)
            }
        }
    }
}
