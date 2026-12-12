package com.reyaz.islamiccalendar.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.reyaz.islamiccalendar.utils.DEVELOPER_PHOTO_URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException

private const val CACHE_BYTES = 1024L * 1024L

/** Loads the developer's GitHub profile picture, so a new one shows without an app update. */
class DeveloperPhotoLoader(context: Context) {
    // Separate from the calendar's client, which logs whole response bodies in debug builds.
    private val client = OkHttpClient.Builder()
        .cache(Cache(File(context.cacheDir, "developer_photo"), CACHE_BYTES))
        .build()

    /** The last downloaded photo, however old, or null if there is none. */
    suspend fun cached(): Bitmap? = load(CacheControl.FORCE_CACHE)

    /** The current photo, or null if it can't be loaded. */
    suspend fun latest(): Bitmap? = load(CacheControl.Builder().build())

    private suspend fun load(cacheControl: CacheControl): Bitmap? = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(DEVELOPER_PHOTO_URL).cacheControl(cacheControl).build()
        try {
            client.newCall(request).execute().use { response ->
                val bytes = response.body?.bytes()
                if (response.isSuccessful && bytes != null) {
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                } else {
                    null
                }
            }
        } catch (_: IOException) {
            null
        }
    }
}
