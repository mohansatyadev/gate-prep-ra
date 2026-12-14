package com.example.gate_prep_ra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.gate_prep_ra.ui.PrepApp
import com.example.gate_prep_ra.ui.theme.Gate_prep_raTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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
