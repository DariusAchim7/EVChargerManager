package com.example.evchargermanager.util

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val clockFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

/** 34 -> "34 min", 102 -> "1 h 42 min". */
internal fun formatDuration(totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "$hours h $minutes min" else "$minutes min"
}

/** 9:50 -> "9:50 AM". */
internal fun formatClockTime(time: LocalTime): String = clockFormatter.format(time)
