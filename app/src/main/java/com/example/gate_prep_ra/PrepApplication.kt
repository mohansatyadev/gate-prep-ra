package com.example.gate_prep_ra

import android.app.Application
import com.example.gate_prep_ra.data.PrepRepository
import com.example.gate_prep_ra.ui.SoundEffects
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class PrepApplication : Application() {
    /** Outlives screens, so saves started on the way out still finish. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val repository: PrepRepository by lazy { PrepRepository(this, appScope) }

    val sounds: SoundEffects by lazy { SoundEffects(this) }
}
