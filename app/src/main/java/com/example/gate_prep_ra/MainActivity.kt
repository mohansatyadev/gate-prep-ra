package com.example.gate_prep_ra

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.gate_prep_ra.ui.PrepApp
import com.example.gate_prep_ra.ui.theme.Gate_prep_raTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is always white, so status and navigation bar icons stay dark even in dark mode.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            Gate_prep_raTheme {
                PrepApp()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Save right away when leaving the app instead of waiting for the debounce.
        (application as PrepApplication).repository.flushAsync()
    }
}
