package com.reyaz.namaztime.azaan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.VolumeProvider
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.ContextCompat

private const val MAX_MILLIS = 15 * 60_000L

/** A screen that was already turning off as the azaan began does not count. */
private const val IGNORED_MILLIS = 1_500L

/**
 * Calls [onPressed] when the power key or a volume key is pressed while an azaan plays. Use it on the main thread.
 *
 * Android only says that the screen went off, not why. So the screen, if it is on, is kept from timing out
 * meanwhile, which leaves the power key as the reason. On a dark screen the power key first lights it.
 */
class AzaanKeys(private val context: Context, private val onPressed: () -> Unit) {
    private val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private var startedAt = 0L
    private var session: MediaSession? = null

    // It lets the screen dim, and never turns it on.
    @Suppress("DEPRECATION")
    private val screen = power.newWakeLock(PowerManager.SCREEN_DIM_WAKE_LOCK, "namaztime:azaan")
        .apply { setReferenceCounted(false) }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (session == null) return
            when (intent.action) {
                Intent.ACTION_SCREEN_ON -> screen.acquire(MAX_MILLIS)
                Intent.ACTION_SCREEN_OFF -> {
                    if (screen.isHeld) screen.release()
                    if (SystemClock.elapsedRealtime() - startedAt > IGNORED_MILLIS) onPressed()
                }
            }
        }
    }

    fun start() {
        stop()
        startedAt = SystemClock.elapsedRealtime()
        session = MediaSession(context, "azaan").apply {
            // The volume keys go to the app whose session is playing, on a dark screen too.
            setPlaybackToRemote(object : VolumeProvider(VOLUME_CONTROL_RELATIVE, 1, 1) {
                override fun onAdjustVolume(direction: Int) {
                    if (direction != 0) onPressed()
                }
            })
            // Without a callback, even an empty one, the volume keys are dropped.
            setCallback(object : MediaSession.Callback() {})
            setPlaybackState(
                PlaybackState.Builder().setState(PlaybackState.STATE_PLAYING, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f).build()
            )
            isActive = true
        }
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF).apply { addAction(Intent.ACTION_SCREEN_ON) }
        ContextCompat.registerReceiver(context, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        if (power.isInteractive) screen.acquire(MAX_MILLIS)
    }

    fun stop() {
        val playing = session ?: return
        session = null
        playing.release()
        context.unregisterReceiver(screenReceiver)
        if (screen.isHeld) screen.release()
    }
}
