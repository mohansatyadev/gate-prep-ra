package com.example.gate_prep_ra

import com.example.gate_prep_ra.data.Syllabus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Checks the bundled syllabus files, since progress is saved against their ids. */
class SyllabusAssetsTest {

    private val papers = Syllabus.ASSETS.map { Syllabus.parse(File("src/main/assets/$it").readText()) }

    private fun Syllabus.subtopicIds() = topics.flatMap { t -> t.subtopics.map { it.id } }

    @Test
    fun bothPapersLoadWithTheirCodes() {
        assertEquals(listOf("RA", "EE"), papers.map { it.code })
        papers.forEach { assertTrue("${it.code} has no subjects", it.subjects.isNotEmpty()) }
    }

    @Test
    fun idsAreUniqueWithinEachPaper() {
        papers.forEach { p ->
            val ids = p.subjects.map { it.id } + p.topics.map { it.id } + p.subtopicIds()
            assertEquals("duplicate ids in ${p.code}", ids.size, ids.toSet().size)
        }
    }

    @Test
    fun papersShareOnlyGeneralAptitude() {
        val (ra, ee) = papers
        val shared = ra.subtopicIds().toSet() intersect ee.subtopicIds().toSet()
        val gaIds = ra.subjects.single { it.id == "GA" }.topics.flatMap { t -> t.subtopics.map { it.id } }.toSet()
        assertEquals(gaIds, shared)
        assertEquals(ra.subjects.single { it.id == "GA" }, ee.subjects.single { it.id == "GA" })
    }
}
