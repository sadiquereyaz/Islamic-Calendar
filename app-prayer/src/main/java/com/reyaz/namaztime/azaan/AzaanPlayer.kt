package com.reyaz.namaztime.azaan

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock

private const val STEP_MILLIS = 100L

/** The volume, from 0 to 1, after playing for [elapsed]. Squared, because ears hear loudness that way. */
internal fun fadeVolume(elapsed: Long, fade: Long): Float {
    if (fade <= 0 || elapsed >= fade) return 1f
    val part = elapsed.coerceAtLeast(0).toFloat() / fade
    return (part * part).coerceAtLeast(0.005f)
}

/**
 * Plays a recording once, rising slowly from near silence over [fadeMillis]. Anything that takes the
 * sound over, like a phone call, ends it. Use it on the main thread.
 */
class AzaanPlayer(
    private val context: Context,
    /** One of [AudioAttributes]' usages. It decides which of the phone's volumes applies. */
    private val usage: Int,
    private val fadeMillis: Long,
    private val onEnd: () -> Unit
) {
    private val attributes = AudioAttributes.Builder()
        .setUsage(usage)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val handler = Handler(Looper.getMainLooper())
    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) end()
    }
    private var focusRequest: AudioFocusRequest? = null
    private var player: MediaPlayer? = null
    private var startedAt = 0L

    private val rise = object : Runnable {
        override fun run() {
            val elapsed = SystemClock.elapsedRealtime() - startedAt
            val volume = fadeVolume(elapsed, fadeMillis)
            player?.setVolume(volume, volume)
            if (elapsed < fadeMillis) handler.postDelayed(this, STEP_MILLIS)
        }
    }

    /** False when the sound could not start, for one because a call is going on. */
    fun start(sound: ReminderSound): Boolean {
        stop()
        if (!requestFocus()) return false
        val created = runCatching {
            val session = audio.generateAudioSessionId()
            if (sound.own != null) {
                val file = Uri.fromFile(OwnRecordings(context).fileOf(sound.own))
                MediaPlayer.create(context, file, null, attributes, session)
            } else {
                sound.recording?.let { MediaPlayer.create(context, it, attributes, session) }
            }
        }.getOrNull()
        if (created == null) {
            abandonFocus()
            return false
        }
        player = created
        created.setWakeMode(context.applicationContext, PowerManager.PARTIAL_WAKE_LOCK)
        created.setOnCompletionListener { end() }
        created.setOnErrorListener { _, _, _ -> end(); true }
        startedAt = SystemClock.elapsedRealtime()
        rise.run()
        created.start()
        return true
    }

    /** Stops without calling [onEnd]. */
    fun stop() {
        handler.removeCallbacks(rise)
        val playing = player ?: return
        player = null
        playing.release()
        abandonFocus()
    }

    private fun end() {
        if (player == null) return
        stop()
        onEnd()
    }

    @Suppress("DEPRECATION")
    private fun requestFocus(): Boolean {
        val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attributes)
                .setOnAudioFocusChangeListener(focusListener, handler)
                .build()
            focusRequest = request
            audio.requestAudioFocus(request)
        } else {
            val stream = if (usage == AudioAttributes.USAGE_ALARM) AudioManager.STREAM_ALARM else AudioManager.STREAM_NOTIFICATION
            audio.requestAudioFocus(focusListener, stream, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        }
        return result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    @Suppress("DEPRECATION")
    private fun abandonFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let(audio::abandonAudioFocusRequest)
            focusRequest = null
        } else {
            audio.abandonAudioFocus(focusListener)
        }
    }
}
