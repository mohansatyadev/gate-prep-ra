package com.example.gate_prep_ra.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gate_prep_ra.domain.Overview
import com.example.gate_prep_ra.domain.Pace
import com.example.gate_prep_ra.domain.PaceStatus
import com.example.gate_prep_ra.domain.Stats
import com.example.gate_prep_ra.domain.SubjectProgress
import com.example.gate_prep_ra.domain.TopicProgress
import com.example.gate_prep_ra.ui.components.ActivityHeatmap
import com.example.gate_prep_ra.ui.components.AppCard
import com.example.gate_prep_ra.ui.components.AppProgressBar
import com.example.gate_prep_ra.ui.components.AppTopBar
import com.example.gate_prep_ra.ui.components.HeroCard
import com.example.gate_prep_ra.ui.components.ProgressRing
import com.example.gate_prep_ra.ui.components.RowDivider
import com.example.gate_prep_ra.ui.components.SectionLabel
import com.example.gate_prep_ra.ui.components.StatBlock
import com.example.gate_prep_ra.ui.components.Tag
import com.example.gate_prep_ra.ui.components.Tone
import com.example.gate_prep_ra.ui.components.formatDay
import com.example.gate_prep_ra.ui.components.formatNumber
import com.example.gate_prep_ra.ui.components.listPadding
import com.example.gate_prep_ra.ui.components.percent
import com.example.gate_prep_ra.ui.components.plural
import com.example.gate_prep_ra.ui.components.relativeDay

@Composable
fun DashboardScreen(
    overview: Overview,
    title: String,
    subtitle: String,
    onOpenSubject: (String) -> Unit,
    onOpenTopic: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val listState = rememberLazyListState()
    Scaffold(
        topBar = {
            AppTopBar(title = title, subtitle = subtitle, scrolled = listState.canScrollBackward) {
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = "Settings")
                }
            }
        },
    ) { inner ->
        LazyColumn(
            state = listState,
            contentPadding = listPadding(inner),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "hero") { OverallHero(overview, onOpenSettings) }
            item(key = "pace") {
                PaceCard(overview.pace, started = overview.activity.byDay.isNotEmpty(), onOpenSettings = onOpenSettings)
            }
            item(key = "activity") {
                AppCard {
                    Column(Modifier.padding(20.dp)) {
                        Text("Activity", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))
                        ActivityHeatmap(overview.activity, overview.today)
                    }
                }
            }

            overview.subjects.groupBy { it.subject.part }.forEach { (part, subjects) ->
                item(key = "part-$part") { SectionLabel(part) }
                items(subjects, key = { it.subject.id }) { sp ->
                    SubjectCard(sp, onClick = { onOpenSubject(sp.subject.id) })
                }
            }

            item(key = "revise-title") { SectionLabel("Revise next") }
            item(key = "revise") {
                TopicList(
                    topics = overview.reviseNext,
                    today = overview.today,
                    empty = "Topics appear here once every subtopic in them is ticked, least recently studied first.",
                    onOpenTopic = onOpenTopic,
                )
            }

            if (overview.weakTopics.isNotEmpty()) {
                item(key = "weak-title") { SectionLabel("Weak topics") }
                item(key = "weak") {
                    TopicList(overview.weakTopics, overview.today, empty = "", onOpenTopic = onOpenTopic)
                }
            }
        }
    }
}

@Composable
private fun OverallHero(overview: Overview, onOpenSettings: () -> Unit) {
    HeroCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(
                fraction = overview.fraction,
                size = 104.dp,
                stroke = 10.dp,
                color = Color.White,
                track = Color.White.copy(alpha = 0.22f),
            ) {
                Text(percent(overview.fraction), style = MaterialTheme.typography.headlineSmall)
            }
            Spacer(Modifier.width(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Syllabus covered", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.92f))
                Text("${overview.done} / ${overview.total}", style = MaterialTheme.typography.headlineMedium)
                Text("subtopics", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.92f))
            }
        }

        HorizontalDivider(Modifier.padding(vertical = 16.dp), color = Color.White.copy(alpha = 0.18f))

        Row {
            StatBlock(
                value = "${overview.topicsComplete}/${overview.topics.size}",
                label = "Topics done",
                modifier = Modifier.weight(1f),
            )
            val days = overview.examDaysLeft
            StatBlock(
                value = when {
                    days == null -> "–"
                    days >= 0 -> days.toString()
                    else -> "–"
                },
                label = when {
                    days == null -> "Set exam date ›"
                    days >= 0 -> "Days to exam"
                    else -> "Exam passed · update ›"
                },
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = days == null || days < 0, onClick = onOpenSettings),
            )
            val total = overview.marksTotal
            val covered = overview.marksCovered
            StatBlock(
                value = if (total != null && covered != null && total > 0) percent((covered / total).toFloat()) else "–",
                label = if (total != null && covered != null && total > 0) {
                    "≈ ${formatNumber(covered)} of ${formatNumber(total)} marks"
                } else {
                    "Set marks ›"
                },
                modifier = Modifier
                    .weight(1.2f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = total == null, onClick = onOpenSettings),
            )
        }
    }
}

@Composable
private fun PaceCard(pace: Pace, started: Boolean, onOpenSettings: () -> Unit) {
    // Before anything is logged, "Stalled" would scold a brand-new user; frame it as a starting point.
    val notStarted = !started && pace.status == PaceStatus.Stalled
    AppCard {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pace", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                val (label, tone) = if (notStarted) "Not started" to Tone.Neutral else paceTag(pace.status)
                Tag(label, tone)
            }

            val needed = pace.neededPerDay
            if (needed != null && pace.status != PaceStatus.Done) {
                Row {
                    StatBlock(
                        value = "%.1f".format(needed),
                        label = "Needed per day",
                        modifier = Modifier.weight(1f),
                        valueColor = MaterialTheme.colorScheme.onSurface,
                    )
                    StatBlock(
                        value = if (notStarted) "–" else "%.1f".format(pace.perDay),
                        label = "Your pace (${Stats.WINDOW_DAYS} days)",
                        modifier = Modifier.weight(1f),
                        valueColor = when {
                            notStarted -> MaterialTheme.colorScheme.onSurfaceVariant
                            pace.perDay >= needed -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.tertiary
                        },
                    )
                }
            }

            Text(
                if (notStarted) {
                    "Finish by ${formatDay(pace.target!!)} at about ${"%.1f".format(pace.neededPerDay ?: 0.0)} " +
                        "subtopics a day. Tick subtopics as you study and your pace shows up here."
                } else {
                    paceMessage(pace)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (pace.status == PaceStatus.NoTarget) {
                FilledTonalButton(onClick = onOpenSettings) { Text("Set exam date") }
            }

            Text(
                "Last ${Stats.WINDOW_DAYS} days: ${plural(pace.coveredInWindow, "subtopic")} covered, " +
                    plural(pace.revisionsInWindow, "revision"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun paceTag(status: PaceStatus): Pair<String, Tone> = when (status) {
    PaceStatus.Done -> "Complete" to Tone.Positive
    PaceStatus.NoTarget -> "No date set" to Tone.Neutral
    PaceStatus.TargetPassed -> "Date passed" to Tone.Danger
    PaceStatus.Stalled -> "Stalled" to Tone.Warning
    is PaceStatus.OnTrack -> "On track" to Tone.Positive
    is PaceStatus.Behind -> "Behind" to Tone.Warning
}

private fun paceMessage(pace: Pace): String = when (val s = pace.status) {
    PaceStatus.Done -> "Every subtopic is covered. Keep revising."
    PaceStatus.NoTarget -> "Set your exam date to see how many subtopics a day you need."
    PaceStatus.TargetPassed ->
        "Your target date has passed with ${plural(pace.remaining, "subtopic")} left. Set a new date in Settings."
    PaceStatus.Stalled ->
        "Nothing covered in the last ${Stats.WINDOW_DAYS} days. ${plural(pace.remaining, "subtopic")} left " +
            "before ${formatDay(pace.target!!)}."
    is PaceStatus.OnTrack -> {
        val early = if (s.daysEarly > 0) ", ${plural(s.daysEarly, "day")} before your target" else ", right on your target"
        "At this pace you'll finish on ${formatDay(pace.projectedFinish!!)}$early."
    }
    is PaceStatus.Behind ->
        "At this pace you'll finish on ${formatDay(pace.projectedFinish!!)}, ${plural(s.daysLate, "day")} after your target."
}

@Composable
private fun SubjectCard(sp: SubjectProgress, onClick: () -> Unit) {
    AppCard(onClick = onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CodeBadge(sp.subject.code, complete = sp.total > 0 && sp.done == sp.total)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        sp.subject.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${sp.done}/${sp.total} subtopics  ·  ${sp.topicsComplete}/${sp.topics.size} topics" +
                            (sp.marks?.let { "  ·  ${formatNumber(it)} marks" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    percent(sp.fraction),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            AppProgressBar(sp.fraction, height = 6.dp)
        }
    }
}

@Composable
private fun CodeBadge(code: String, complete: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (complete) scheme.primary else scheme.primaryContainer,
        contentColor = if (complete) scheme.onPrimary else scheme.onPrimaryContainer,
        modifier = Modifier.size(44.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(code, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

/** A grouped list of topics in one card; tapping a row opens the topic. */
@Composable
private fun TopicList(topics: List<TopicProgress>, today: Long, empty: String, onOpenTopic: (String) -> Unit) {
    AppCard {
        if (topics.isEmpty()) {
            Text(
                empty,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp),
            )
        }
        topics.forEachIndexed { i, tp ->
            if (i > 0) RowDivider()
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onOpenTopic(tp.topic.id) }
                    .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(tp.topic.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    val touched = tp.lastTouched?.let { "studied ${relativeDay(it, today)}" } ?: "not started"
                    val revised = if (tp.revisions.isEmpty()) "not revised" else "revised ${tp.revisions.size}×"
                    Text(
                        "${tp.subject.name}  ·  $touched  ·  $revised",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (tp.weak) {
                    Spacer(Modifier.width(8.dp))
                    Tag("Weak", Tone.Warning)
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
