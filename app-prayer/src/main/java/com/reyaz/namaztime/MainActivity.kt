package com.reyaz.namaztime

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.reyaz.namaztime.ui.NamazApp
import com.reyaz.namaztime.ui.NamazTheme

// AppCompatActivity applies the in-app language chosen with AppCompatDelegate.
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            NamazTheme {
                NamazApp()
            }
        }
    }
}
