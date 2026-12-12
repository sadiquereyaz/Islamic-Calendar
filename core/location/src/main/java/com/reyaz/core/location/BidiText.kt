package com.reyaz.core.location

private val LEFT_TO_RIGHT_ISOLATE = Char(0x2066)
private val POP_DIRECTIONAL_ISOLATE = Char(0x2069)

/** Keeps [text] left to right inside right-to-left text, so "5:40 AM – 7:04 AM" or "28.6° N" stay in order. */
fun leftToRight(text: String): String = "$LEFT_TO_RIGHT_ISOLATE$text$POP_DIRECTIONAL_ISOLATE"
