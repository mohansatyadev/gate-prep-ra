package com.example.gate_prep_ra.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gate_prep_ra.domain.Activity
import com.example.gate_prep_ra.ui.theme.HeatLevels
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val GAP = 3.dp
private val DAY_LABEL_WIDTH = 14.dp
private val TARGET_CELL = 15.dp
private const val MIN_WEEKS = 8
private const val MAX_WEEKS = 53
private val CELL_SHAPE = RoundedCornerShape(3.dp)
private val DAY_LABELS = mapOf(0 to "M", 2 to "W", 4 to "F")
private val detailFormat = DateTimeFormatter.ofPattern("EEE d MMM")

/**
 * Calendar heatmap of study activity, one column per week (Monday first), ending this week.
 * Shows as many weeks as fit the width. Tap a day to see what was done.
 */
@Composable
fun ActivityHeatmap(activity: Activity, today: Long, modifier: Modifier = Modifier) {
    var selected by rememberSaveable { mutableStateOf<Long?>(null) }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val available = maxWidth - DAY_LABEL_WIDTH - GAP
        val weeks = ((available + GAP) / (TARGET_CELL + GAP)).toInt().coerceIn(MIN_WEEKS, MAX_WEEKS)
        val cell = (available - GAP * (weeks - 1)) / weeks

        val lastMonday = today - (LocalDate.ofEpochDay(today).dayOfWeek.value - 1)
        val firstDay = lastMonday - 7L * (weeks - 1)
        val months = monthLabels(firstDay, weeks)
        val activeDays = activity.byDay.keys.count { it in firstDay..today }

        Column(verticalArrangement = Arrangement.spacedBy(GAP)) {
            Row(Modifier.padding(bottom = 16.dp)) {
                StatBlock(
                    value = activity.currentStreak.toString(),
                    label = "day streak",
                    modifier = Modifier.weight(1f),
                    valueColor = MaterialTheme.colorScheme.primary,
                )
                StatBlock(
                    value = activity.longestStreak.toString(),
                    label = "best streak",
                    modifier = Modifier.weight(1f),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                )
                StatBlock(
                    value = activeDays.toString(),
                    label = "active days",
                    modifier = Modifier.weight(1f),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                )
            }

            Row(Modifier.padding(start = DAY_LABEL_WIDTH + GAP), horizontalArrangement = Arrangement.spacedBy(GAP)) {
                for (w in 0 until weeks) {
                    Box(Modifier.width(cell)) {
                        months[w]?.let {
                            Text(
                                it,
                                fontSize = 10.sp,
                                maxLines = 1,
                                softWrap = false,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.wrapContentWidth(Alignment.Start, unbounded = true),
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(GAP)) {
                Column(Modifier.width(DAY_LABEL_WIDTH), verticalArrangement = Arrangement.spacedBy(GAP)) {
                    for (d in 0 until 7) {
                        Box(Modifier.height(cell), contentAlignment = Alignment.CenterStart) {
                            DAY_LABELS[d]?.let {
                                Text(it, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                for (w in 0 until weeks) {
                    Column(verticalArrangement = Arrangement.spacedBy(GAP)) {
                        for (d in 0 until 7) {
                            val day = firstDay + 7L * w + d
                            if (day > today) {
                                Spacer(Modifier.size(cell))
                            } else {
                                val total = activity.byDay[day]?.total ?: 0
                                Box(
                                    Modifier
                                        .size(cell)
                                        .clip(CELL_SHAPE)
                                        .background(levelColor(level(total)))
                                        .then(
                                            when (day) {
                                                selected -> Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, CELL_SHAPE)
                                                today -> Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, CELL_SHAPE)
                                                else -> Modifier
                                            }
                                        )
                                        .clickable { selected = if (selected == day) null else day },
                                )
                            }
                        }
                    }
                }
            }

            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    selected?.let { day -> detailText(day, activity) } ?: "Tap a day for details",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                Legend()
            }
        }
    }
}

@Composable
private fun Legend() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Less", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(2.dp))
        for (l in 0..4) Box(Modifier.size(10.dp).clip(CELL_SHAPE).background(levelColor(l)))
        Spacer(Modifier.width(2.dp))
        Text("More", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** 0 = nothing; then 1–2, 3–5, 6–9 and 10+ subtopics or revisions in a day. */
private fun level(total: Int): Int = when {
    total <= 0 -> 0
    total <= 2 -> 1
    total <= 5 -> 2
    total <= 9 -> 3
    else -> 4
}

private fun levelColor(level: Int): Color = HeatLevels[level.coerceIn(0, HeatLevels.lastIndex)]

private fun detailText(day: Long, activity: Activity): String {
    val date = LocalDate.ofEpochDay(day).format(detailFormat)
    val a = activity.byDay[day] ?: return "$date: nothing logged"
    val parts = buildList {
        if (a.covered > 0) add(plural(a.covered, "subtopic") + " covered")
        if (a.revisions > 0) add(plural(a.revisions, "revision"))
    }
    return "$date: " + parts.joinToString(", ")
}

/** Month name above the first week of each month; drops the first label if the next is too close. */
private fun monthLabels(firstDay: Long, weeks: Int): Map<Int, String> {
    val labels = linkedMapOf<Int, String>()
    var previousMonth = -1
    for (w in 0 until weeks) {
        val date = LocalDate.ofEpochDay(firstDay + 7L * w)
        if (date.monthValue != previousMonth) {
            labels[w] = date.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
            previousMonth = date.monthValue
        }
    }
    val columns = labels.keys.toList()
    if (columns.size > 1 && columns[1] - columns[0] < 3) labels.remove(columns[0])
    return labels
}
