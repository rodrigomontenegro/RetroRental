package com.rodrigomontenegro.retrorental

import android.os.Bundle
import androidx.activity.viewModels
import com.rodrigomontenegro.retrorental.ui.RetroRentalViewModel
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.rodrigomontenegro.retrorental.ui.RetroRentalApp

class MainActivity : ComponentActivity() {
    private val model by viewModels<RetroRentalViewModel>()

    override fun onResume() {
        super.onResume()
        model.refreshEmulators()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RetroRentalApp(model)
        }
    }
}
