package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.graphics.toArgb
import com.example.ui.DemoHomeScreen
import com.example.ui.VentaApp
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.VentaEsportsTheme
import com.google.firebase.FirebaseApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(ObsidianBg.toArgb()),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(ObsidianBg.toArgb())
        )
        val firebaseReady = FirebaseApp.initializeApp(this) != null
        setContent {
            VentaEsportsTheme {
                if (firebaseReady) {
                    VentaApp()
                } else {
                    DemoHomeScreen()
                }
            }
        }
    }
}
