package com.example.gate_prep_ra.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.gate_prep_ra.domain.SubjectProgress
import com.example.gate_prep_ra.domain.TopicProgress
import com.example.gate_prep_ra.ui.components.ProgressRing
import com.example.gate_prep_ra.ui.components.Tag
import com.example.gate_prep_ra.ui.components.formatNumber
import com.example.gate_prep_ra.ui.components.listPadding
import com.example.gate_prep_ra.ui.components.percent
import com.example.gate_prep_ra.ui.components.plural
import com.example.gate_prep_ra.ui.components.relativeDay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectScreen(
    sp: SubjectProgress,
    today: Long,
    onBack: () -> Unit,
    onOpenTopic: (String) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(sp.subject.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { inner ->
        LazyColumn(
            contentPadding = listPadding(inner),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(sp.fraction, size = 72.dp, stroke = 8.dp) {
                            Text(percent(sp.fraction), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${sp.subject.part}  ·  ${sp.subject.code}", style = MaterialTheme.typography.labelMedium)
                            Text("${sp.done} / ${sp.total} subtopics", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("${sp.topicsComplete} / ${sp.topics.size} topics fully covered", style = MaterialTheme.typography.bodyMedium)
                            sp.marks?.let { Text("≈ ${formatNumber(it)} marks", style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                }
            }
            items(sp.topics, key = { it.topic.id }) { tp ->
                TopicCard(tp, today, onClick = { onOpenTopic(tp.topic.id) })
            }
        }
    }
}

@Composable
private fun TopicCard(tp: TopicProgress, today: Long, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    tp.topic.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text("${tp.done}/${tp.total}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(
                progress = { tp.fraction },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            val tags = topicTags(tp, today)
            if (tags.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    tags.forEach { it() }
                }
            }
        }
    }
}

private fun topicTags(tp: TopicProgress, today: Long): List<@Composable () -> Unit> = buildList {
    if (tp.complete) add {
        Tag("Covered", container = MaterialTheme.colorScheme.primary, content = MaterialTheme.colorScheme.onPrimary)
    }
    if (tp.weak) add {
        Tag("Weak", container = MaterialTheme.colorScheme.errorContainer, content = MaterialTheme.colorScheme.onErrorContainer)
    }
    if (tp.revisions.isNotEmpty()) add {
        Tag("Revised ${tp.revisions.size}× · ${relativeDay(tp.lastRevised!!, today)}")
    }
    if (tp.attachmentCount > 0) add {
        Tag(plural(tp.attachmentCount, "file"))
    }
}
