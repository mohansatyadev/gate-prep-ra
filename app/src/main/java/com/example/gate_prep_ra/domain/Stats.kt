package com.example.gate_prep_ra.domain

import com.example.gate_prep_ra.data.ProgressState
import com.example.gate_prep_ra.data.Subject
import com.example.gate_prep_ra.data.Syllabus
import com.example.gate_prep_ra.data.Topic
import kotlin.math.ceil

data class TopicProgress(
    val topic: Topic,
    val subject: Subject,
    val done: Int,
    val total: Int,
    /** Most recent day a subtopic in this topic was ticked. */
    val lastCovered: Long?,
    val revisions: List<Long>,
    val weak: Boolean,
    val attachmentCount: Int,
) {
    /** A topic counts as covered only when every subtopic is ticked. */
    val complete: Boolean get() = total > 0 && done == total
    val fraction: Float get() = if (total == 0) 0f else done.toFloat() / total
    val lastRevised: Long? get() = revisions.maxOrNull()
    val lastTouched: Long? get() = listOfNotNull(lastCovered, lastRevised).maxOrNull()
}

data class SubjectProgress(
    val subject: Subject,
    val topics: List<TopicProgress>,
    /** Approximate marks the user assigned to this subject, if any. */
    val marks: Double?,
) {
    val done: Int = topics.sumOf { it.done }
    val total: Int = topics.sumOf { it.total }
    val topicsComplete: Int = topics.count { it.complete }
    val fraction: Float = if (total == 0) 0f else done.toFloat() / total
}

sealed interface PaceStatus {
    data object Done : PaceStatus
    data object NoTarget : PaceStatus
    data object TargetPassed : PaceStatus
    /** Nothing covered in the last [Stats.WINDOW_DAYS] days. */
    data object Stalled : PaceStatus
    data class OnTrack(val daysEarly: Long) : PaceStatus
    data class Behind(val daysLate: Long) : PaceStatus
}

data class Pace(
    val remaining: Int,
    val target: Long?,
    val daysLeft: Long?,
    val neededPerDay: Double?,
    val coveredInWindow: Int,
    val revisionsInWindow: Int,
    val projectedFinish: Long?,
    val status: PaceStatus,
) {
    val perDay: Double get() = coveredInWindow.toDouble() / Stats.WINDOW_DAYS
}

data class DayActivity(val covered: Int = 0, val revisions: Int = 0) {
    val total: Int get() = covered + revisions
}

/**
 * Study activity per day, built from the current ticks and revisions.
 * A subtopic counts on the day it was (last) ticked; unticking removes it.
 */
data class Activity(
    val byDay: Map<Long, DayActivity>,
    /** Consecutive active days ending today, or yesterday if nothing is logged today yet. */
    val currentStreak: Int,
    val longestStreak: Int,
)

data class Overview(
    val today: Long,
    val subjects: List<SubjectProgress>,
    val activity: Activity,
    val examDaysLeft: Long?,
    /** Sum of marks of subjects that have marks set; null when none do. */
    val marksTotal: Double?,
    val marksCovered: Double?,
    val pace: Pace,
    val reviseNext: List<TopicProgress>,
    val weakTopics: List<TopicProgress>,
) {
    val topics: List<TopicProgress> = subjects.flatMap { it.topics }
    val done: Int = subjects.sumOf { it.done }
    val total: Int = subjects.sumOf { it.total }
    val topicsComplete: Int = topics.count { it.complete }
    val fraction: Float = if (total == 0) 0f else done.toFloat() / total

    private val topicIndex = topics.associateBy { it.topic.id }
    private val subjectIndex = subjects.associateBy { it.subject.id }

    fun topic(id: String): TopicProgress? = topicIndex[id]
    fun subject(id: String): SubjectProgress? = subjectIndex[id]
}

object Stats {
    const val WINDOW_DAYS = 7
    private const val REVISE_NEXT_LIMIT = 5

    fun compute(syllabus: Syllabus, state: ProgressState, today: Long): Overview {
        val attachmentCounts = state.attachments.groupingBy { it.topicId }.eachCount()

        val subjects = syllabus.subjects.map { subject ->
            val topics = subject.topics.map { topic ->
                val coveredDays = topic.subtopics.mapNotNull { state.covered[it.id] }
                val ts = state.topic(topic.id)
                TopicProgress(
                    topic = topic,
                    subject = subject,
                    done = coveredDays.size,
                    total = topic.subtopics.size,
                    lastCovered = coveredDays.maxOrNull(),
                    revisions = ts.revisions,
                    weak = ts.weak,
                    attachmentCount = attachmentCounts[topic.id] ?: 0,
                )
            }
            SubjectProgress(subject, topics, state.settings.weights[subject.id]?.takeIf { it > 0 })
        }

        val weighted = subjects.filter { it.marks != null }
        val marksTotal = weighted.sumOf { it.marks!! }.takeIf { weighted.isNotEmpty() }
        val marksCovered = weighted.sumOf { it.marks!! * it.fraction }.takeIf { weighted.isNotEmpty() }

        val allTopics = subjects.flatMap { it.topics }
        val windowStart = today - (WINDOW_DAYS - 1)
        val inWindow = { day: Long -> day in windowStart..today }
        val validIds = syllabus.topics.flatMapTo(HashSet()) { t -> t.subtopics.map { it.id } }
        val coveredInWindow = state.covered.count { (id, day) -> id in validIds && inWindow(day) }
        val revisionsInWindow = allTopics.sumOf { tp -> tp.revisions.count(inWindow) }
        val remaining = subjects.sumOf { it.total - it.done }

        val pace = pace(
            remaining = remaining,
            target = state.settings.targetDate ?: state.settings.examDate,
            today = today,
            coveredInWindow = coveredInWindow,
            revisionsInWindow = revisionsInWindow,
        )

        val reviseNext = allTopics
            .filter { it.complete }
            .sortedBy { it.lastTouched ?: Long.MIN_VALUE }
            .take(REVISE_NEXT_LIMIT)

        return Overview(
            today = today,
            subjects = subjects,
            activity = activity(state, validIds, allTopics, today),
            examDaysLeft = state.settings.examDate?.let { it - today },
            marksTotal = marksTotal,
            marksCovered = marksCovered,
            pace = pace,
            reviseNext = reviseNext,
            weakTopics = allTopics.filter { it.weak },
        )
    }

    private fun activity(
        state: ProgressState,
        validSubtopicIds: Set<String>,
        topics: List<TopicProgress>,
        today: Long,
    ): Activity {
        val covered = state.covered
            .filterKeys { it in validSubtopicIds }
            .values.groupingBy { it }.eachCount()
        val revisions = topics.flatMap { it.revisions }.groupingBy { it }.eachCount()
        val byDay = (covered.keys + revisions.keys)
            .filter { it <= today }
            .associateWith { DayActivity(covered[it] ?: 0, revisions[it] ?: 0) }

        val start = if (today in byDay) today else today - 1
        var current = 0
        while ((start - current) in byDay) current++

        var longest = 0
        var run = 0
        var previous: Long? = null
        for (day in byDay.keys.sorted()) {
            run = if (previous != null && day == previous + 1) run + 1 else 1
            longest = maxOf(longest, run)
            previous = day
        }
        return Activity(byDay, current, longest)
    }

    fun pace(
        remaining: Int,
        target: Long?,
        today: Long,
        coveredInWindow: Int,
        revisionsInWindow: Int = 0,
    ): Pace {
        val daysLeft = target?.let { it - today }
        val neededPerDay = if (daysLeft != null && daysLeft > 0) remaining.toDouble() / daysLeft else null
        val perDay = coveredInWindow.toDouble() / WINDOW_DAYS
        val projected = if (remaining > 0 && perDay > 0) today + ceil(remaining / perDay).toLong() else null

        val status = when {
            remaining == 0 -> PaceStatus.Done
            target == null -> PaceStatus.NoTarget
            daysLeft!! <= 0 -> PaceStatus.TargetPassed
            projected == null -> PaceStatus.Stalled
            projected <= target -> PaceStatus.OnTrack(daysEarly = target - projected)
            else -> PaceStatus.Behind(daysLate = projected - target)
        }
        return Pace(remaining, target, daysLeft, neededPerDay, coveredInWindow, revisionsInWindow, projected, status)
    }
}
