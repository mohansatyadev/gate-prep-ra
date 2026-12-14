package com.example.gate_prep_ra

import com.example.gate_prep_ra.data.PrepSettings
import com.example.gate_prep_ra.data.ProgressState
import com.example.gate_prep_ra.data.Subject
import com.example.gate_prep_ra.data.Subtopic
import com.example.gate_prep_ra.data.Syllabus
import com.example.gate_prep_ra.data.Topic
import com.example.gate_prep_ra.data.TopicState
import com.example.gate_prep_ra.domain.PaceStatus
import com.example.gate_prep_ra.domain.Stats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsTest {

    private val today = 20_000L

    private val syllabus = Syllabus(
        code = "T",
        paper = "Test",
        exam = "Test",
        subjects = listOf(
            Subject(
                "S1", "1", "Part A", "Maths",
                listOf(
                    Topic("t1", "S1", "Algebra", "", listOf(Subtopic("a", "A"), Subtopic("b", "B"))),
                    Topic("t2", "S1", "Calculus", "", listOf(Subtopic("c", "C"))),
                ),
            ),
            Subject(
                "S2", "2", "Part B", "Signals",
                listOf(Topic("t3", "S2", "Fourier", "", listOf(Subtopic("d", "D"), Subtopic("e", "E")))),
            ),
        ),
    )

    @Test
    fun topicIsCoveredOnlyWhenEverySubtopicIsTicked() {
        val partial = Stats.compute(syllabus, ProgressState(covered = mapOf("a" to today)), today)
        assertFalse(partial.topic("t1")!!.complete)
        assertEquals(1, partial.topic("t1")!!.done)

        val full = Stats.compute(syllabus, ProgressState(covered = mapOf("a" to today, "b" to today)), today)
        assertTrue(full.topic("t1")!!.complete)
        assertEquals(1, full.topicsComplete)
        assertEquals(2, full.done)
        assertEquals(5, full.total)
    }

    @Test
    fun marksWeightedScoreUsesOnlySubjectsWithMarks() {
        val state = ProgressState(
            covered = mapOf("a" to today, "b" to today, "c" to today, "d" to today),
            settings = PrepSettings(weights = mapOf("S1" to 30.0, "S2" to 10.0)),
        )
        val o = Stats.compute(syllabus, state, today)
        assertEquals(40.0, o.marksTotal!!, 1e-9)
        // S1 fully done (30) + S2 half done (5)
        assertEquals(35.0, o.marksCovered!!, 1e-9)

        val noMarks = Stats.compute(syllabus, state.copy(settings = PrepSettings()), today)
        assertNull(noMarks.marksTotal)
    }

    @Test
    fun paceIsOnTrackWhenRecentRateFinishesBeforeTarget() {
        // 14 covered in the last 7 days -> 2 a day; 10 left -> 5 days; target in 10 days.
        val pace = Stats.pace(remaining = 10, target = today + 10, today = today, coveredInWindow = 14)
        assertEquals(PaceStatus.OnTrack(daysEarly = 5), pace.status)
        assertEquals(1.0, pace.neededPerDay!!, 1e-9)
    }

    @Test
    fun paceIsBehindWhenRecentRateIsTooSlow() {
        // 7 in 7 days -> 1 a day; 20 left -> 20 days; target in 10 days.
        val pace = Stats.pace(remaining = 20, target = today + 10, today = today, coveredInWindow = 7)
        assertEquals(PaceStatus.Behind(daysLate = 10), pace.status)
    }

    @Test
    fun paceEdgeCases() {
        assertEquals(PaceStatus.Done, Stats.pace(0, today + 5, today, 0).status)
        assertEquals(PaceStatus.NoTarget, Stats.pace(5, null, today, 3).status)
        assertEquals(PaceStatus.TargetPassed, Stats.pace(5, today, today, 3).status)
        assertEquals(PaceStatus.Stalled, Stats.pace(5, today + 5, today, 0).status)
    }

    @Test
    fun onlyTheLastSevenDaysCountTowardsPace() {
        val state = ProgressState(
            covered = mapOf("a" to today, "b" to today - 6, "c" to today - 7),
            settings = PrepSettings(examDate = today + 30),
        )
        assertEquals(2, Stats.compute(syllabus, state, today).pace.coveredInWindow)
    }

    @Test
    fun activityCountsTicksAndRevisionsPerDayAndStreaks() {
        val state = ProgressState(
            covered = mapOf("a" to today, "b" to today, "c" to today - 1, "d" to today - 2, "e" to today - 5),
            topics = mapOf("t1" to TopicState(revisions = listOf(today - 3, today))),
        )
        val activity = Stats.compute(syllabus, state, today).activity
        assertEquals(2, activity.byDay[today]!!.covered)
        assertEquals(1, activity.byDay[today]!!.revisions)
        assertEquals(1, activity.byDay[today - 3]!!.revisions)
        assertNull(activity.byDay[today - 4])
        // today, -1, -2, -3 are active; -4 is not.
        assertEquals(4, activity.currentStreak)
        assertEquals(4, activity.longestStreak)
    }

    @Test
    fun streakStaysAliveUntilTheEndOfToday() {
        val yesterdayOnly = ProgressState(covered = mapOf("a" to today - 1, "b" to today - 2))
        assertEquals(2, Stats.compute(syllabus, yesterdayOnly, today).activity.currentStreak)

        val brokenStreak = ProgressState(covered = mapOf("a" to today - 2, "b" to today - 3))
        val activity = Stats.compute(syllabus, brokenStreak, today).activity
        assertEquals(0, activity.currentStreak)
        assertEquals(2, activity.longestStreak)
    }

    @Test
    fun reviseNextListsCoveredTopicsLeastRecentlyTouchedFirst() {
        val state = ProgressState(
            covered = mapOf("a" to today - 30, "b" to today - 30, "c" to today - 10, "d" to today, "e" to today),
            topics = mapOf("t1" to TopicState(revisions = listOf(today - 2))),
        )
        val order = Stats.compute(syllabus, state, today).reviseNext.map { it.topic.id }
        // t2 last touched 10 days ago, t1 revised 2 days ago, t3 covered today.
        assertEquals(listOf("t2", "t1", "t3"), order)
    }
}
