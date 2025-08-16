package com.example.rozvrhnotif.util

import com.example.rozvrhnotif.data.ScheduleEntry
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.max
import java.time.Duration

fun parseHmToMinutes(text: String): Int? {
    val parts = text.trim().split(":")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}

fun minutesToHm(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return String.format(Locale.getDefault(), "%02d:%02d", h, m)
}

/**
 * Vrátí zpoždění (ms) do další notifikace.
 * - Zajišťuje min. 5 s předstih (aby "0 min" nebylo přesně v tento okamžik).
 * - Pokud je notifikační čas pro dnešek již minulý (nebo <= teď + 5 s),
 *   přesune na další týden.
 */
fun nextNotificationDelayMillis(
    entry: ScheduleEntry,
    now: ZonedDateTime = ZonedDateTime.now(ZoneId.systemDefault())
): Long {
    val minLead = Duration.ofSeconds(5) // bezpečnostní minimum
    val classDow = DayOfWeek.of(entry.dayOfWeek)

    val today = now.toLocalDate()
    val base = LocalDateTime.of(
        today,
        java.time.LocalTime.of(entry.startMinutes / 60, entry.startMinutes % 60)
    )

    // nejbližší (dnešní nebo další) výskyt hodiny
    val nextClassDateTime = base.with(TemporalAdjusters.nextOrSame(classDow))
    // plánovaný čas notifikace (= začátek - notifyMinutes)
    val notifyAt = nextClassDateTime.minusMinutes(entry.notifyMinutesBefore.toLong())
    var candidate = notifyAt.atZone(now.zone)

    // pokud bychom stříleli "hned" (nebo už jsme to prošvihli), posuň na další týden
    val threshold = now.plus(minLead)
    while (!candidate.isAfter(threshold)) {
        candidate = candidate.plusWeeks(1)
    }

    val delayMillis = Duration.between(now, candidate).toMillis()
    // pro jistotu nikdy nevracej méně než minLead
    return max(minLead.toMillis(), delayMillis)
}

val DaysCz = listOf(
    "", "Pondělí", "Úterý", "Středa", "Čtvrtek", "Pátek", "Sobota", "Neděle"
)
