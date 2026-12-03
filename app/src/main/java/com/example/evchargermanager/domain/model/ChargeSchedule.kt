package com.example.evchargermanager.domain.model

import java.time.DayOfWeek
import java.time.LocalTime

/** Programarea incarcarii: porneste la [startTime], in zilele din [days], daca e [enabled]. */
data class ChargeSchedule(
    val enabled: Boolean,
    val startTime: LocalTime,
    val days: Set<DayOfWeek>,
) {
    companion object {
        /** Programare oprita, cu ora si zilele propuse initial (luni - vineri, 11:00 PM). */
        val Default = ChargeSchedule(
            enabled = false,
            startTime = LocalTime.of(23, 0),
            days = setOf(
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY,
            ),
        )
    }
}
