package com.reyaz.islamiccalendar.di

import com.reyaz.islamiccalendar.BuildConfig
import com.reyaz.islamiccalendar.data.remote.DeveloperPhotoLoader
import com.reyaz.islamiccalendar.data.remote.KotlinxJsonConverterFactory
import com.reyaz.islamiccalendar.data.remote.api.AlAdhanApiService
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

/**
 * AlAdhan sends far more fields than the app uses; ignoreUnknownKeys lets the DTOs
 * declare only what is read, and the parser skips the rest.
 */
private val alAdhanJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

fun createRetrofitInstance(): Retrofit {
    val clientBuilder = OkHttpClient.Builder()
    if (BuildConfig.DEBUG) {
        clientBuilder.addInterceptor(
            HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY }
        )
    }

    val client = clientBuilder
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    return Retrofit.Builder()
        .baseUrl("https://api.aladhan.com/v1/")
        .client(client)
        .addConverterFactory(KotlinxJsonConverterFactory(alAdhanJson))
        .build()
}

val remoteModule = module {
    single { createRetrofitInstance() }
    single { get<Retrofit>().create(AlAdhanApiService::class.java) }
    single { DeveloperPhotoLoader(androidContext()) }
}