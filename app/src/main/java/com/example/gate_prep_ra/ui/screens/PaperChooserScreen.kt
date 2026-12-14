package com.example.gate_prep_ra.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gate_prep_ra.data.Syllabus
import com.example.gate_prep_ra.ui.components.CardShape
import com.example.gate_prep_ra.ui.components.ScreenPadding
import com.example.gate_prep_ra.ui.components.SectionLabel
import com.example.gate_prep_ra.ui.components.plural

/** First-launch question: which GATE paper the user is preparing for. */
@Composable
fun PaperChooserScreen(papers: List<Syllabus>, onChoose: (String) -> Unit) {
    var selected by rememberSaveable { mutableStateOf<String?>(null) }

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = ScreenPadding),
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
                Spacer(Modifier.height(40.dp))
                SectionLabel(papers.firstOrNull()?.exam ?: "GATE")
                Spacer(Modifier.height(8.dp))
                Text("Which paper are you preparing for?", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Your syllabus checklist, pace and marks are set up for this paper. " +
                        "You can switch later in Settings.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(28.dp))
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    papers.forEach { paper ->
                        PaperOption(paper, selected == paper.code) { selected = paper.code }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
            Button(
                onClick = { selected?.let(onChoose) },
                enabled = selected != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .height(52.dp),
            ) {
                Text("Start tracking", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun PaperOption(paper: Syllabus, selected: Boolean, onSelect: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = CardShape,
        color = if (selected) scheme.primaryContainer.copy(alpha = 0.45f) else scheme.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) scheme.primary else scheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) scheme.primary else scheme.primaryContainer,
                contentColor = if (selected) scheme.onPrimary else scheme.onPrimaryContainer,
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(paper.code, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(paper.paperName, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(
                    // Non-breaking spaces keep "176 subtopics" together when the line wraps.
                    listOf(
                        plural(paper.subjects.size, "subject"),
                        plural(paper.topics.size, "topic"),
                        plural(paper.subtopicCount, "subtopic"),
                    ).joinToString(" · ") { it.replace(' ', '\u00A0') },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            RadioButton(selected = selected, onClick = null)
        }
    }
}
