package com.example.gate_prep_ra

import com.example.gate_prep_ra.data.PrepSettings
import com.example.gate_prep_ra.data.ProgressJson
import com.example.gate_prep_ra.data.ProgressState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressJsonTest {

    @Test
    fun tickSoundDefaultsToOnForDataSavedBeforeTheSetting() {
        val old = """{"version":1,"covered":{"la01":20000},"settings":{"weights":{}}}"""
        val state = ProgressJson.decode(old)
        assertTrue(state.settings.tickSound)
        assertEquals(20000L, state.covered["la01"])
    }

    @Test
    fun tickSoundOffSurvivesSaveAndLoad() {
        val state = ProgressState(settings = PrepSettings(tickSound = false))
        assertFalse(ProgressJson.decode(ProgressJson.encode(state)).settings.tickSound)
    }

    @Test
    fun dataSavedBeforePapersExistedIsTreatedAsRa() {
        val old = """{"version":1,"covered":{"la01":20000},"settings":{"weights":{}}}"""
        assertEquals("RA", ProgressJson.decode(old).settings.paper)
    }

    @Test
    fun freshDataHasNoPaperSoTheUserIsAsked() {
        assertNull(ProgressJson.decode(ProgressJson.encode(ProgressState())).settings.paper)
        assertNull(ProgressJson.decode("""{"version":1}""").settings.paper)
    }

    @Test
    fun chosenPaperSurvivesSaveAndLoad() {
        val state = ProgressState(covered = mapOf("la01" to 1L), settings = PrepSettings(paper = "EE"))
        assertEquals("EE", ProgressJson.decode(ProgressJson.encode(state)).settings.paper)
    }
}
