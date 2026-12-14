package com.example.gate_prep_ra.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gate_prep_ra.data.AttachmentKind
import com.example.gate_prep_ra.ui.screens.DashboardScreen
import com.example.gate_prep_ra.ui.screens.ImageViewerScreen
import com.example.gate_prep_ra.ui.screens.PaperChooserScreen
import com.example.gate_prep_ra.ui.screens.SettingsScreen
import com.example.gate_prep_ra.ui.screens.SubjectScreen
import com.example.gate_prep_ra.ui.screens.TopicScreen

/** Screens, encoded as strings so the back stack survives rotation and process death. */
sealed interface Route {
    val key: String

    data object Dashboard : Route { override val key = "dashboard" }
    data object Settings : Route { override val key = "settings" }
    data class Subject(val id: String) : Route { override val key = "subject/$id" }
    data class Topic(val id: String) : Route { override val key = "topic/$id" }
    data class Viewer(val topicId: String, val attachmentId: String) : Route {
        override val key = "viewer/$topicId/$attachmentId"
    }

    companion object {
        fun fromKey(key: String): Route? {
            val parts = key.split('/')
            return when (parts[0]) {
                "dashboard" -> Dashboard
                "settings" -> Settings
                "subject" -> parts.getOrNull(1)?.let(::Subject)
                "topic" -> parts.getOrNull(1)?.let(::Topic)
                "viewer" -> if (parts.size == 3) Viewer(parts[1], parts[2]) else null
                else -> null
            }
        }
    }
}

private val BackStackSaver = listSaver<SnapshotStateList<Route>, String>(
    save = { stack -> stack.map { it.key } },
    restore = { keys ->
        keys.mapNotNull(Route::fromKey).ifEmpty { listOf(Route.Dashboard) }.toMutableStateList()
    },
)

@Composable
fun PrepApp(vm: AppViewModel = viewModel(factory = AppViewModel.Factory)) {
    val overview by vm.overview.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshToday() }
    LaunchedEffect(vm) {
        vm.messages.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    val backStack = rememberSaveable(saver = BackStackSaver) { mutableStateListOf<Route>(Route.Dashboard) }
    val stateHolder = rememberSaveableStateHolder()

    // First launch: ask which paper before showing anything else.
    if (state.settings.paper == null) {
        PaperChooserScreen(papers = vm.papers, onChoose = vm::setPaper)
        return
    }
    val syllabus = vm.syllabusFor(state)

    fun open(route: Route) {
        backStack.add(route)
    }

    fun back() {
        if (backStack.size > 1) {
            val popped = backStack.removeAt(backStack.lastIndex)
            if (backStack.none { it.key == popped.key }) stateHolder.removeState(popped.key)
        }
    }

    BackHandler(enabled = backStack.size > 1) { back() }

    val route = backStack.last()
    stateHolder.SaveableStateProvider(route.key) {
        when (route) {
            Route.Dashboard -> DashboardScreen(
                overview = overview,
                title = syllabus.exam,
                subtitle = syllabus.paper,
                onOpenSubject = { open(Route.Subject(it)) },
                onOpenTopic = { open(Route.Topic(it)) },
                onOpenSettings = { open(Route.Settings) },
            )

            Route.Settings -> SettingsScreen(
                settings = state.settings,
                subjects = syllabus.subjects,
                papers = vm.papers,
                vm = vm,
                onBack = ::back,
            )

            is Route.Subject -> {
                val sp = overview.subject(route.id)
                if (sp == null) LaunchedEffect(route) { back() }
                else SubjectScreen(
                    sp = sp,
                    today = overview.today,
                    onBack = ::back,
                    onOpenTopic = { open(Route.Topic(it)) },
                )
            }

            is Route.Topic -> {
                val tp = overview.topic(route.id)
                if (tp == null) LaunchedEffect(route) { back() }
                else TopicScreen(
                    tp = tp,
                    state = state,
                    today = overview.today,
                    vm = vm,
                    onBack = ::back,
                    onOpenImage = { open(Route.Viewer(route.id, it)) },
                )
            }

            is Route.Viewer -> ImageViewerScreen(
                images = state.attachments.filter { it.topicId == route.topicId && it.kind == AttachmentKind.IMAGE },
                startId = route.attachmentId,
                fileOf = vm::fileOf,
                onBack = ::back,
                onDelete = { vm.deleteAttachment(it.id) },
            )
        }
    }
}
