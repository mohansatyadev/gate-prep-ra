package com.example.gate_prep_ra

import com.example.gate_prep_ra.data.PrepSettings
import com.example.gate_prep_ra.data.ProgressJson
import com.example.gate_prep_ra.data.ProgressState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressJsonTest {

    @Test
    fun tickSoundDefaultsToOnForDataSavedBeforeTheSetting() {
        val old = """{"version":1,"covered":{"la-1":20000},"settings":{"weights":{}}}"""
        val state = ProgressJson.decode(old)
        assertTrue(state.settings.tickSound)
        assertEquals(20000L, state.covered["la-1"])
    }

    @Test
    fun tickSoundOffSurvivesSaveAndLoad() {
        val state = ProgressState(settings = PrepSettings(tickSound = false))
        assertFalse(ProgressJson.decode(ProgressJson.encode(state)).settings.tickSound)
    }
}
