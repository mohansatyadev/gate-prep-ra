package com.example.gate_prep_ra.data

import org.json.JSONArray
import org.json.JSONObject

/*
 * Everything the user records lives in one ProgressState, saved as progress.json.
 * Dates are stored as epoch days (LocalDate.toEpochDay()).
 */

enum class AttachmentKind { IMAGE, PDF }

data class Attachment(
    val id: String,
    val topicId: String,
    val kind: AttachmentKind,
    /** File name inside the app's attachments folder. */
    val fileName: String,
    val displayName: String,
    /** Epoch millis. */
    val addedAt: Long,
)

data class TopicState(
    /** Days the topic was revised, ascending, at most one entry per day. */
    val revisions: List<Long> = emptyList(),
    val weak: Boolean = false,
    val note: String = "",
)

data class PrepSettings(
    val examDate: Long? = null,
    /** Date to finish the syllabus by; pace falls back to the exam date when unset. */
    val targetDate: Long? = null,
    /** Approximate marks per subject id, used for the marks-weighted score. */
    val weights: Map<String, Double> = emptyMap(),
    /** Play a sound when a subtopic is ticked. */
    val tickSound: Boolean = true,
    /** Paper code being prepared for ("RA", "EE"); null until the user picks one. */
    val paper: String? = null,
)

data class ProgressState(
    /** Covered subtopic id -> day it was ticked. */
    val covered: Map<String, Long> = emptyMap(),
    val topics: Map<String, TopicState> = emptyMap(),
    val attachments: List<Attachment> = emptyList(),
    val settings: PrepSettings = PrepSettings(),
) {
    fun topic(id: String): TopicState = topics[id] ?: TopicState()
}

object ProgressJson {
    private const val VERSION = 1

    fun encode(s: ProgressState): String {
        val root = JSONObject()
        root.put("version", VERSION)
        root.put("covered", JSONObject().apply { s.covered.forEach { (id, day) -> put(id, day) } })
        root.put("topics", JSONObject().apply {
            s.topics.forEach { (id, t) ->
                if (t == TopicState()) return@forEach
                put(id, JSONObject().apply {
                    put("revisions", JSONArray(t.revisions))
                    put("weak", t.weak)
                    put("note", t.note)
                })
            }
        })
        root.put("attachments", JSONArray().apply {
            s.attachments.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("topicId", a.topicId)
                    put("kind", a.kind.name)
                    put("fileName", a.fileName)
                    put("displayName", a.displayName)
                    put("addedAt", a.addedAt)
                })
            }
        })
        root.put("settings", JSONObject().apply {
            s.settings.examDate?.let { put("examDate", it) }
            s.settings.targetDate?.let { put("targetDate", it) }
            put("weights", JSONObject().apply { s.settings.weights.forEach { (id, w) -> put(id, w) } })
            put("tickSound", s.settings.tickSound)
            s.settings.paper?.let { put("paper", it) }
        })
        return root.toString(2)
    }

    fun decode(text: String): ProgressState {
        val root = JSONObject(text)
        val covered = root.optJSONObject("covered")?.let { o ->
            o.keys().asSequence().associateWith { o.getLong(it) }
        }.orEmpty()
        val topics = root.optJSONObject("topics")?.let { o ->
            o.keys().asSequence().associateWith { id ->
                val t = o.getJSONObject(id)
                val revs = t.optJSONArray("revisions")
                TopicState(
                    revisions = revs?.let { a -> (0 until a.length()).map { a.getLong(it) } }.orEmpty().distinct().sorted(),
                    weak = t.optBoolean("weak"),
                    note = t.optString("note"),
                )
            }
        }.orEmpty()
        val attachments = root.optJSONArray("attachments")?.let { a ->
            (0 until a.length()).mapNotNull { i ->
                val o = a.getJSONObject(i)
                val kind = runCatching { AttachmentKind.valueOf(o.getString("kind")) }.getOrNull()
                    ?: return@mapNotNull null
                Attachment(
                    id = o.getString("id"),
                    topicId = o.getString("topicId"),
                    kind = kind,
                    fileName = o.getString("fileName"),
                    displayName = o.optString("displayName", o.getString("fileName")),
                    addedAt = o.optLong("addedAt"),
                )
            }
        }.orEmpty()
        // Data saved before EE was added has no paper: if it holds any progress, it was RA.
        val legacyPaper = "RA".takeIf { covered.isNotEmpty() || topics.isNotEmpty() || attachments.isNotEmpty() }
        val settings = root.optJSONObject("settings")?.let { o ->
            val weights = o.optJSONObject("weights")?.let { w ->
                w.keys().asSequence().associateWith { w.getDouble(it) }
            }.orEmpty()
            PrepSettings(
                examDate = if (o.has("examDate")) o.getLong("examDate") else null,
                targetDate = if (o.has("targetDate")) o.getLong("targetDate") else null,
                weights = weights,
                tickSound = o.optBoolean("tickSound", true),
                paper = if (o.has("paper")) o.getString("paper") else legacyPaper ?: "RA".takeIf { weights.isNotEmpty() },
            )
        } ?: PrepSettings(paper = legacyPaper)
        return ProgressState(covered, topics, attachments, settings)
    }
}
