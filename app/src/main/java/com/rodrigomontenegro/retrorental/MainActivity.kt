package com.rodrigomontenegro.retrorental

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.rodrigomontenegro.retrorental.ui.RetroRentalApp
import com.rodrigomontenegro.retrorental.ui.theme.RetroRentalTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RetroRentalTheme {
                RetroRentalApp()
            }
        }
    }
}
