package com.reyaz.islamiccalendar.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class AlAdhanResponse<T>(
    val code: Int? = null,
    val data: T? = null,
    val status: String? = null
)
