package com.example.gate_prep_ra.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gate_prep_ra.domain.SubjectProgress
import com.example.gate_prep_ra.domain.TopicProgress
import com.example.gate_prep_ra.ui.components.AppCard
import com.example.gate_prep_ra.ui.components.AppProgressBar
import com.example.gate_prep_ra.ui.components.AppTopBar
import com.example.gate_prep_ra.ui.components.HeroCard
import com.example.gate_prep_ra.ui.components.ProgressRing
import com.example.gate_prep_ra.ui.components.SectionLabel
import com.example.gate_prep_ra.ui.components.Tag
import com.example.gate_prep_ra.ui.components.Tone
import com.example.gate_prep_ra.ui.components.formatNumber
import com.example.gate_prep_ra.ui.components.listPadding
import com.example.gate_prep_ra.ui.components.percent
import com.example.gate_prep_ra.ui.components.plural
import com.example.gate_prep_ra.ui.components.relativeDay

@Composable
fun SubjectScreen(
    sp: SubjectProgress,
    today: Long,
    onBack: () -> Unit,
    onOpenTopic: (String) -> Unit,
) {
    val listState = rememberLazyListState()
    Scaffold(
        topBar = {
            AppTopBar(
                title = sp.subject.name,
                subtitle = "${sp.subject.code}  ·  ${sp.subject.part}",
                onBack = onBack,
                scrolled = listState.canScrollBackward,
            )
        },
    ) { inner ->
        LazyColumn(
            state = listState,
            contentPadding = listPadding(inner),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "hero") {
                HeroCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(
                            sp.fraction,
                            size = 84.dp,
                            stroke = 9.dp,
                            color = Color.White,
                            track = Color.White.copy(alpha = 0.22f),
                        ) {
                            Text(percent(sp.fraction), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(20.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${sp.done} / ${sp.total} subtopics", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "${sp.topicsComplete} of ${sp.topics.size} topics fully covered",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.92f),
                            )
                            sp.marks?.let {
                                Text(
                                    "Worth about ${formatNumber(it)} marks",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.92f),
                                )
                            }
                        }
                    }
                }
            }
            item(key = "topics-title") { SectionLabel("Topics") }
            items(sp.topics, key = { it.topic.id }) { tp ->
                TopicCard(tp, today, onClick = { onOpenTopic(tp.topic.id) })
            }
        }
    }
}

@Composable
private fun TopicCard(tp: TopicProgress, today: Long, onClick: () -> Unit) {
    AppCard(onClick = onClick) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (tp.complete) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = "Covered",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(tp.topic.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(12.dp))
                Text(
                    "${tp.done}/${tp.total}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (tp.complete) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AppProgressBar(tp.fraction, height = 6.dp)
            val tags = buildList {
                if (tp.weak) add("Weak" to Tone.Warning)
                if (tp.revisions.isNotEmpty()) {
                    add("Revised ${tp.revisions.size}× · ${relativeDay(tp.lastRevised!!, today)}" to Tone.Positive)
                } else if (tp.complete) {
                    add("Not revised yet" to Tone.Neutral)
                }
                if (tp.attachmentCount > 0) add(plural(tp.attachmentCount, "file") to Tone.Neutral)
            }
            if (tags.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    tags.forEach { (text, tone) -> Tag(text, tone) }
                }
            }
        }
    }
}
