package com.example.gate_prep_ra.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.gate_prep_ra.R

/**
 * Short feedback sounds. Uses the system "sonification" volume, so the sound follows the
 * phone's system volume and stays quiet in silent or vibrate mode.
 */
class SoundEffects(context: Context) {

    private val pool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    @Volatile private var ready = false

    private val subtopicDone: Int

    init {
        pool.setOnLoadCompleteListener { _, _, status -> ready = status == 0 }
        subtopicDone = pool.load(context.applicationContext, R.raw.subtopic_done, 1)
    }

    /** Swoosh for ticking a subtopic. Skipped silently if the sound hasn't loaded yet. */
    fun playSubtopicDone() {
        if (ready) pool.play(subtopicDone, 1f, 1f, 1, 0, 1f)
    }
}
