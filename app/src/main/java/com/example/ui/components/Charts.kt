package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HoneyPending
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LavenderInfo
import com.example.ui.theme.RoseGoldAccent
import com.example.ui.theme.SageProfit
import com.example.ui.theme.SoftRosePrimary
import com.example.ui.viewmodel.ChartPoint
import com.example.util.FormatUtils

@Composable
fun PinkBarChart(
    points: List<ChartPoint>,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxVal = (points.maxOfOrNull { it.value } ?: 0.0).coerceAtLeast(1.0)
    val hasData = points.any { it.value > 0.0 }

    Column(modifier = modifier.fillMaxWidth()) {
        if (!hasData) {
            Box(modifier = Modifier.fillMaxWidth().height(132.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Add income entries to visualize revenue",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Canvas(
                modifier = Modifier.fillMaxWidth().height(142.dp).padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                val count = points.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.50f).coerceAtMost(36.dp.toPx())
                listOf(0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
                    val y = size.height * (1f - frac)
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                }
                points.forEachIndexed { idx, pt ->
                    val ratio = (pt.value / maxVal).toFloat().coerceIn(0f, 1f)
                    val h = (size.height * ratio).coerceAtLeast(if (pt.value > 0) 6.dp.toPx() else 2.dp.toPx())
                    val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(SoftRosePrimary, RoseGoldAccent.copy(alpha = 0.7f))),
                        topLeft = Offset(left, size.height - h),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            points.forEach { pt ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(pt.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (hasData && pt.value > 0.0) {
                        Text(
                            FormatUtils.formatCurrencyCompact(pt.value, currencySymbol),
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftRosePrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PinkAreaChart(points: List<ChartPoint>, modifier: Modifier = Modifier) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxVal = (points.maxOfOrNull { it.value } ?: 0.0).coerceAtLeast(1.0)
    val hasData = points.any { it.value > 0.0 }

    Column(modifier = modifier.fillMaxWidth()) {
        if (!hasData) {
            Box(modifier = Modifier.fillMaxWidth().height(126.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Monthly revenue trend appears as income is recorded",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Canvas(
                modifier = Modifier.fillMaxWidth().height(132.dp).padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                listOf(0.25f, 0.5f, 0.75f).forEach { f ->
                    drawLine(gridColor, Offset(0f, size.height * f), Offset(size.width, size.height * f), 1.dp.toPx())
                }
                val coords = points.mapIndexed { idx, pt ->
                    val x = if (points.size <= 1) size.width / 2f else idx.toFloat() / (points.size - 1) * size.width
                    val y = size.height - ((pt.value / maxVal).toFloat().coerceIn(0f, 1f) * (size.height - 12.dp.toPx()))
                    Offset(x, y)
                }
                val fill = Path().apply {
                    moveTo(coords.first().x, size.height)
                    coords.forEach { lineTo(it.x, it.y) }
                    lineTo(coords.last().x, size.height)
                    close()
                }
                drawPath(fill, Brush.verticalGradient(listOf(SoftRosePrimary.copy(alpha = 0.30f), Color.Transparent)))
                val stroke = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    coords.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(stroke, SoftRosePrimary, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                coords.forEach { drawCircle(SoftRosePrimary, 4.dp.toPx(), it) }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            points.forEach {
                Text(it.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun PaymentAppBreakdownCard(
    breakdown: Map<String, Double>,
    currencySymbol: String
) {
    val palette = listOf(SoftRosePrimary, RoseGoldAccent, SageProfit, LavenderInfo, HoneyPending)
    val total = breakdown.values.sum().coerceAtLeast(1.0)
    val entries = breakdown.entries.sortedByDescending { it.value }

    if (entries.isEmpty()) {
        Text(
            "No online payments recorded yet. Gateway app attribution displays only when reported by your payment provider.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            entries.forEachIndexed { idx, (label, amount) ->
                val color = palette[idx % palette.size]
                val frac = (amount / total).toFloat().coerceIn(0.04f, 1f)
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Text(
                            FormatUtils.formatCurrency(amount, currencySymbol),
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(frac)
                                .height(7.dp)
                                .clip(RoundedCornerShape(50))
                                .background(color)
                        )
                    }
                }
            }
        }
    }
}
