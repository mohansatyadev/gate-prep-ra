package com.example.gate_prep_ra.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.gate_prep_ra.ui.theme.Green700
import com.example.gate_prep_ra.ui.theme.Green900
import com.example.gate_prep_ra.ui.theme.SectionLabelStyle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

// ---- Formatting ---------------------------------------------------------------------------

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

// ---- Layout -------------------------------------------------------------------------------

val ScreenPadding = 20.dp
val CardShape = RoundedCornerShape(20.dp)
private val HeroShape = RoundedCornerShape(24.dp)

/** Scaffold padding plus breathing room around a scrolling list. */
@Composable
fun listPadding(inner: PaddingValues, horizontal: Dp = ScreenPadding): PaddingValues {
    val dir = LocalLayoutDirection.current
    return PaddingValues(
        start = inner.calculateStartPadding(dir) + horizontal,
        end = inner.calculateEndPadding(dir) + horizontal,
        top = inner.calculateTopPadding() + 4.dp,
        bottom = inner.calculateBottomPadding() + 40.dp,
    )
}

/** White top bar; a hairline appears under it once content scrolls beneath. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    scrolled: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column {
        TopAppBar(
            title = {
                Column {
                    Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (subtitle != null) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            },
            actions = actions,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
        HorizontalDivider(color = if (scrolled) MaterialTheme.colorScheme.outlineVariant else Color.Transparent)
    }
}

/** The standard surface: white with a hairline border, no shadow. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    if (onClick != null) {
        OutlinedCard(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = CardShape, colors = colors, border = border, content = content)
    } else {
        OutlinedCard(modifier = modifier.fillMaxWidth(), shape = CardShape, colors = colors, border = border, content = content)
    }
}

/** Green gradient card for the one headline number on a screen. Content defaults to white. */
@Composable
fun HeroCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = HeroShape, color = Green900, contentColor = Color.White, modifier = modifier.fillMaxWidth()) {
        Column(
            Modifier
                .background(Brush.linearGradient(listOf(Green700, Green900)))
                .padding(20.dp),
            content = content,
        )
    }
}

/** Small caps label above a group of cards. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = SectionLabelStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(top = 20.dp, bottom = 2.dp),
    )
}

/** Divider between rows inside one card, inset from the left edge. */
@Composable
fun RowDivider(inset: Dp = 16.dp) {
    HorizontalDivider(Modifier.padding(start = inset), color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
fun AppProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    track: Color = MaterialTheme.colorScheme.primaryContainer,
    height: Dp = 8.dp,
) {
    LinearProgressIndicator(
        progress = { fraction },
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        color = color,
        trackColor = track,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

@Composable
fun ProgressRing(
    fraction: Float,
    size: Dp,
    stroke: Dp,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    track: Color = MaterialTheme.colorScheme.primaryContainer,
    content: @Composable () -> Unit = {},
) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { fraction },
            modifier = Modifier.size(size),
            color = color,
            strokeWidth = stroke,
            trackColor = track,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
        )
        content()
    }
}

/** A big value over a small caption. Colours follow the surrounding content colour. */
@Composable
fun StatBlock(value: String, label: String, modifier: Modifier = Modifier, valueColor: Color = Color.Unspecified) {
    Column(modifier) {
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
        )
        CompositionLocalProvider(LocalContentColor provides LocalContentColor.current.copy(alpha = 0.9f)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

enum class Tone { Positive, Warning, Danger, Neutral }

@Composable
fun toneColors(tone: Tone): Pair<Color, Color> {
    val s = MaterialTheme.colorScheme
    return when (tone) {
        Tone.Positive -> s.primaryContainer to s.onPrimaryContainer
        Tone.Warning -> s.tertiaryContainer to s.onTertiaryContainer
        Tone.Danger -> s.errorContainer to s.onErrorContainer
        Tone.Neutral -> s.surfaceContainerHighest to s.onSurfaceVariant
    }
}

/** Compact status pill. */
@Composable
fun Tag(text: String, tone: Tone = Tone.Neutral, modifier: Modifier = Modifier) {
    val (container, content) = toneColors(tone)
    Surface(modifier = modifier, shape = RoundedCornerShape(50), color = container, contentColor = content) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}
