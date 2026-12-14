package com.example.gate_prep_ra.data

import android.content.Context
import org.json.JSONObject

data class Subtopic(val id: String, val name: String)

data class Topic(
    val id: String,
    val subjectId: String,
    val name: String,
    /** The syllabus line this topic was built from, shown for reference. */
    val syllabus: String,
    val subtopics: List<Subtopic>,
)

data class Subject(
    val id: String,
    val code: String,
    val part: String,
    val name: String,
    val topics: List<Topic>,
)

data class Syllabus(
    val paper: String,
    val exam: String,
    val subjects: List<Subject>,
) {
    val topics: List<Topic> = subjects.flatMap { it.topics }

    companion object {
        const val ASSET = "syllabus_ra.json"

        fun load(context: Context, asset: String = ASSET): Syllabus =
            context.assets.open(asset).bufferedReader().use { parse(it.readText()) }

        fun parse(text: String): Syllabus {
            val root = JSONObject(text)
            val subjects = root.getJSONArray("subjects")
            return Syllabus(
                paper = root.optString("paper"),
                exam = root.optString("exam"),
                subjects = (0 until subjects.length()).map { i ->
                    val s = subjects.getJSONObject(i)
                    val subjectId = s.getString("id")
                    val topics = s.getJSONArray("topics")
                    Subject(
                        id = subjectId,
                        code = s.getString("code"),
                        part = s.getString("part"),
                        name = s.getString("name"),
                        topics = (0 until topics.length()).map { j ->
                            val t = topics.getJSONObject(j)
                            val subs = t.getJSONArray("subtopics")
                            Topic(
                                id = t.getString("id"),
                                subjectId = subjectId,
                                name = t.getString("name"),
                                syllabus = t.optString("syllabus"),
                                subtopics = (0 until subs.length()).map { k ->
                                    val pair = subs.getJSONArray(k)
                                    Subtopic(id = pair.getString(0), name = pair.getString(1))
                                },
                            )
                        },
                    )
                },
            )
        }
    }
}
