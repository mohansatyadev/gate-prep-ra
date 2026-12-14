package com.example.gate_prep_ra.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
import com.example.gate_prep_ra.ui.components.ProgressRing
import com.example.gate_prep_ra.ui.components.SectionTitle
import com.example.gate_prep_ra.ui.components.Tag
import com.example.gate_prep_ra.ui.components.formatDay
import com.example.gate_prep_ra.ui.components.formatNumber
import com.example.gate_prep_ra.ui.components.listPadding
import com.example.gate_prep_ra.ui.components.percent
import com.example.gate_prep_ra.ui.components.plural
import com.example.gate_prep_ra.ui.components.relativeDay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    overview: Overview,
    title: String,
    subtitle: String,
    onOpenSubject: (String) -> Unit,
    onOpenTopic: (String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(title, fontWeight = FontWeight.SemiBold)
                        Text(subtitle, style = MaterialTheme.typography.labelMedium)
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                },
            )
        },
    ) { inner ->
        LazyColumn(
            contentPadding = listPadding(inner),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { OverallCard(overview, onOpenSettings) }
            item { PaceCard(overview.pace, onOpenSettings) }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "Activity",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                        ActivityHeatmap(overview.activity, overview.today)
                    }
                }
            }

            overview.subjects.groupBy { it.subject.part }.forEach { (part, subjects) ->
                item(key = "part-$part") { SectionTitle(part) }
                items(subjects, key = { it.subject.id }) { sp ->
                    SubjectCard(sp, onClick = { onOpenSubject(sp.subject.id) })
                }
            }

            item(key = "revise-title") { SectionTitle("Revise next") }
            if (overview.reviseNext.isEmpty()) {
                item { Hint("Topics show up here once all their subtopics are ticked, oldest first.") }
            } else {
                items(overview.reviseNext, key = { "rev-" + it.topic.id }) { tp ->
                    TopicLine(tp, overview.today, onClick = { onOpenTopic(tp.topic.id) })
                }
            }

            if (overview.weakTopics.isNotEmpty()) {
                item(key = "weak-title") { SectionTitle("Weak topics") }
                items(overview.weakTopics, key = { "weak-" + it.topic.id }) { tp ->
                    TopicLine(tp, overview.today, onClick = { onOpenTopic(tp.topic.id) })
                }
            }
        }
    }
}

@Composable
private fun OverallCard(overview: Overview, onOpenSettings: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(fraction = overview.fraction, size = 96.dp, stroke = 10.dp) {
                    Text(
                        percent(overview.fraction),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.width(20.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "${overview.done} / ${overview.total} subtopics",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "${overview.topicsComplete} / ${overview.topics.size} topics fully covered",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    overview.examDaysLeft?.let { days ->
                        Text(
                            when {
                                days > 0 -> "Exam in ${plural(days, "day")}"
                                days == 0L -> "Exam is today. All the best!"
                                else -> "Exam date has passed"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            val total = overview.marksTotal
            val covered = overview.marksCovered
            if (total != null && covered != null && total > 0) {
                Text(
                    "Marks-weighted: ${percent((covered / total).toFloat())}  ·  " +
                        "≈ ${formatNumber(covered)} of ${formatNumber(total)} marks covered",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                TextButton(onClick = onOpenSettings, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                    Text("Set marks per subject to see marks covered")
                }
            }
        }
    }
}

@Composable
private fun PaceCard(pace: Pace, onOpenSettings: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Pace", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            val (headline, color) = paceHeadline(pace)
            Text(headline, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = color)

            if (pace.status != PaceStatus.Done && pace.target != null) {
                val needed = pace.neededPerDay
                if (needed != null) {
                    Text(
                        "${plural(pace.remaining, "subtopic")} left, ${plural(pace.daysLeft ?: 0, "day")} " +
                            "to ${formatDay(pace.target)}: need ${"%.1f".format(needed)} a day",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Text(
                "Last ${Stats.WINDOW_DAYS} days: ${plural(pace.coveredInWindow, "subtopic")} covered " +
                    "(${"%.1f".format(pace.perDay)} a day), ${plural(pace.revisionsInWindow, "revision")}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (pace.status == PaceStatus.NoTarget) {
                TextButton(onClick = onOpenSettings, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                    Text("Set your exam date")
                }
            }
        }
    }
}

@Composable
private fun paceHeadline(pace: Pace): Pair<String, Color> {
    val scheme = MaterialTheme.colorScheme
    return when (val s = pace.status) {
        PaceStatus.Done -> "Syllabus fully covered. Keep revising!" to scheme.primary
        PaceStatus.NoTarget -> "No exam date yet" to scheme.onSurface
        PaceStatus.TargetPassed -> "Target date has passed: ${plural(pace.remaining, "subtopic")} left" to scheme.error
        PaceStatus.Stalled -> "Nothing covered in the last ${Stats.WINDOW_DAYS} days" to scheme.error
        is PaceStatus.OnTrack -> {
            val early = if (s.daysEarly > 0) ", about ${plural(s.daysEarly, "day")} early" else ""
            "On track: at this pace you finish ${formatDay(pace.projectedFinish!!)}$early" to scheme.primary
        }
        is PaceStatus.Behind ->
            "Behind: at this pace you finish ${formatDay(pace.projectedFinish!!)}, " +
                "${plural(s.daysLate, "day")} late" to scheme.error
    }
}

@Composable
private fun SubjectCard(sp: SubjectProgress, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "${sp.subject.code}  ${sp.subject.name}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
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
                Text(percent(sp.fraction), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(
                progress = { sp.fraction },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
    }
}

@Composable
internal fun TopicLine(tp: TopicProgress, today: Long, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tp.topic.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                val touched = tp.lastTouched?.let { "last studied ${relativeDay(it, today)}" } ?: "not started"
                val revised = if (tp.revisions.isEmpty()) "not revised" else "revised ${tp.revisions.size}×"
                Text(
                    "${tp.subject.name}  ·  $touched  ·  $revised",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (tp.weak) {
                Spacer(Modifier.width(8.dp))
                Tag(
                    "Weak",
                    container = MaterialTheme.colorScheme.errorContainer,
                    content = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
