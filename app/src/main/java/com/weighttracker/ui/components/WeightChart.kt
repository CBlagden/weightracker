package com.weighttracker.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.axis.horizontal.rememberBottomAxis
import com.patrykandpatrick.vico.compose.axis.vertical.rememberStartAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.line.lineChart
import com.patrykandpatrick.vico.compose.chart.line.lineSpec
import com.patrykandpatrick.vico.compose.component.lineComponent
import com.patrykandpatrick.vico.compose.component.textComponent
import com.patrykandpatrick.vico.compose.dimensions.dimensionsOf
import com.patrykandpatrick.vico.core.axis.AxisPosition
import com.patrykandpatrick.vico.core.axis.formatter.AxisValueFormatter
import com.patrykandpatrick.vico.core.chart.values.AxisValuesOverrider
import com.patrykandpatrick.vico.core.entry.ChartEntryModelProducer
import com.patrykandpatrick.vico.core.entry.entryOf
import com.weighttracker.data.WeightEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WeightChart(
    entries: List<WeightEntry>,
    modifier: Modifier = Modifier
) {
    val chartColor = MaterialTheme.colorScheme.primary

    if (entries.isEmpty()) {
        return
    }

    val chartEntryModelProducer = remember(entries) {
        ChartEntryModelProducer(
            entries.mapIndexed { index, entry ->
                entryOf(index.toFloat(), entry.weight)
            }
        )
    }

    val dateFormatter = remember { SimpleDateFormat("M/d", Locale.getDefault()) }
    val timestamps = remember(entries) { entries.map { it.timestamp } }

    val bottomAxisValueFormatter = remember(timestamps) {
        AxisValueFormatter<AxisPosition.Horizontal.Bottom> { value, _ ->
            val index = value.toInt()
            if (index in timestamps.indices) {
                dateFormatter.format(Date(timestamps[index]))
            } else {
                ""
            }
        }
    }

    val minWeight = entries.minOfOrNull { it.weight } ?: 0f
    val maxWeight = entries.maxOfOrNull { it.weight } ?: 100f
    val padding = (maxWeight - minWeight) * 0.1f

    Chart(
        chart = lineChart(
            lines = listOf(
                lineSpec(
                    lineColor = chartColor,
                    lineBackgroundShader = null
                )
            ),
            axisValuesOverrider = AxisValuesOverrider.fixed(
                minY = (minWeight - padding).coerceAtLeast(0f),
                maxY = maxWeight + padding
            )
        ),
        chartModelProducer = chartEntryModelProducer,
        startAxis = rememberStartAxis(
            label = textComponent(
                color = MaterialTheme.colorScheme.onSurface,
                padding = dimensionsOf(end = 4.dp)
            ),
            tick = null,
            guideline = lineComponent(
                color = MaterialTheme.colorScheme.outlineVariant,
                thickness = 1.dp
            )
        ),
        bottomAxis = rememberBottomAxis(
            label = textComponent(
                color = MaterialTheme.colorScheme.onSurface,
                padding = dimensionsOf(top = 4.dp)
            ),
            tick = null,
            guideline = null,
            valueFormatter = bottomAxisValueFormatter
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
    )
}
