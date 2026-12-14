package com.example.gate_prep_ra.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val dateFormat = DateTimeFormatter.ofPattern("d MMM yyyy")
private val shortDateFormat = DateTimeFormatter.ofPattern("d MMM")

fun formatDay(day: Long): String = LocalDate.ofEpochDay(day).format(dateFormat)

fun formatShortDay(day: Long): String = LocalDate.ofEpochDay(day).format(shortDateFormat)

fun relativeDay(day: Long, today: Long): String = when (val d = today - day) {
    0L -> "today"
    1L -> "yesterday"
    -1L -> "tomorrow"
    else -> if (d < 0) "in ${-d} days" else "$d days ago"
}

fun percent(fraction: Float): String = "${(fraction * 100).roundToInt()}%"

fun formatNumber(value: Double): String =
    if (value == value.roundToInt().toDouble()) value.roundToInt().toString()
    else "%.1f".format(value)

fun plural(count: Number, one: String, many: String = one + "s"): String =
    "$count ${if (count.toDouble() == 1.0) one else many}"

/** Scaffold padding plus some breathing room around a scrolling list. */
@Composable
fun listPadding(inner: PaddingValues, horizontal: Dp = 16.dp): PaddingValues {
    val dir = LocalLayoutDirection.current
    return PaddingValues(
        start = inner.calculateStartPadding(dir) + horizontal,
        end = inner.calculateEndPadding(dir) + horizontal,
        top = inner.calculateTopPadding() + 8.dp,
        bottom = inner.calculateBottomPadding() + 32.dp,
    )
}

@Composable
fun ProgressRing(
    fraction: Float,
    size: Dp,
    stroke: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { fraction },
            modifier = Modifier.size(size),
            strokeWidth = stroke,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
        )
        content()
    }
}

@Composable
fun Tag(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.secondaryContainer,
    content: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    Surface(modifier = modifier, shape = RoundedCornerShape(50), color = container, contentColor = content) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.padding(top = 12.dp, bottom = 4.dp),
    )
}
