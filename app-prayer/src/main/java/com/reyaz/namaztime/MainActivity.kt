package com.reyaz.namaztime

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import com.reyaz.namaztime.azaan.AzaanService
import com.reyaz.namaztime.ui.NamazApp
import com.reyaz.namaztime.ui.NamazTheme

// AppCompatActivity applies the in-app language chosen with AppCompatDelegate.
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) stopAzaan(intent)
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        stopAzaan(intent)
    }

    /** Opening the app from the azaan's notification ends the azaan. */
    private fun stopAzaan(intent: Intent?) {
        if (intent?.action == ACTION_STOP_AZAAN) AzaanService.stop(this)
    }

    companion object {
        const val ACTION_STOP_AZAAN = "com.reyaz.namaztime.OPEN_FROM_AZAAN"
    }
}
