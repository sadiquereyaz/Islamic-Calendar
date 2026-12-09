package com.reyaz.islamiccalendar.data.remote

import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import okhttp3.ResponseBody
import retrofit2.Converter
import retrofit2.Retrofit
import java.lang.reflect.Type

/**
 * Minimal Retrofit converter that decodes response bodies with kotlinx.serialization.
 *
 * Retrofit's own converter-kotlinx-serialization 3.0.0 needs Kotlin 2.1 and
 * kotlinx-serialization 1.8, newer than this project's Kotlin 2.0, so this small
 * factory uses the kotlinx-serialization-json already in the build. The app only
 * makes GET requests, so no request-body converter is needed.
 */
class KotlinxJsonConverterFactory(private val json: Json) : Converter.Factory() {
    override fun responseBodyConverter(
        type: Type,
        annotations: Array<out Annotation>,
        retrofit: Retrofit
    ): Converter<ResponseBody, *> {
        val deserializer = json.serializersModule.serializer(type)
        return Converter<ResponseBody, Any?> { body ->
            body.use { json.decodeFromString(deserializer, it.string()) }
        }
    }
}
