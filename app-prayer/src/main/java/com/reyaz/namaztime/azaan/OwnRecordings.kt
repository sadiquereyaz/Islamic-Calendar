package com.reyaz.namaztime.azaan

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/** Files larger than this are not azaans, and would fill the phone. */
private const val MAX_BYTES = 50L * 1024 * 1024

/** The user's recordings, copied into the app. They are left out of backups, which have little room. */
class OwnRecordings(private val context: Context) {
    private val folder = File(context.noBackupFilesDir, "azaans")

    fun fileOf(recording: OwnRecording) = File(folder, recording.id)

    /** Null when the file cannot be read or played. */
    suspend fun add(uri: Uri): OwnRecording? = withContext(Dispatchers.IO) {
        val recording = OwnRecording(UUID.randomUUID().toString(), titleOf(runCatching { nameOf(uri) }.getOrNull()))
        val file = fileOf(recording)
        val isPlayable = runCatching {
            folder.mkdirs()
            context.contentResolver.openInputStream(uri)!!.use { from -> file.outputStream().use { copy(from, it) } }
            plays(file)
        }.getOrDefault(false)
        if (isPlayable) recording else {
            file.delete()
            null
        }
    }

    suspend fun remove(recording: OwnRecording) = withContext(Dispatchers.IO) { fileOf(recording).delete() }

    private fun nameOf(uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }

    /** Opens it the way it will be played, as only that tells whether this phone can. */
    private fun plays(file: File): Boolean {
        val player = MediaPlayer()
        return try {
            player.setDataSource(file.path)
            player.prepare()
            player.duration > 0
        } finally {
            player.release()
        }
    }
}

private fun copy(from: java.io.InputStream, to: java.io.OutputStream) {
    val buffer = ByteArray(64 * 1024)
    var total = 0L
    while (true) {
        val read = from.read(buffer)
        if (read < 0) return
        total += read
        require(total <= MAX_BYTES)
        to.write(buffer, 0, read)
    }
}

/** A file's name without its ending, on one line. */
internal fun titleOf(fileName: String?): String {
    val line = fileName.orEmpty().map { if (it.isISOControl()) ' ' else it }.joinToString("").trim()
    return line.substringBeforeLast('.').ifBlank { line }.ifBlank { "Audio" }.take(80)
}
