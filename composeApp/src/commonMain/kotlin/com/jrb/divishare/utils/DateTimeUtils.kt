package com.jrb.divishare.utils

import com.jrb.divishare.domain.model.Month
import com.jrb.divishare.platform.deviceLanguageTag
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.atTime
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime


@OptIn(ExperimentalTime::class)
fun endOfTodayMillis(timeZone: TimeZone = TimeZone.currentSystemDefault()): Long {
    val now = Clock.System.now()
    val today = now.toLocalDateTime(timeZone).date
    val tomorrowStart = today.plus(1, DateTimeUnit.DAY).atStartOfDayIn(timeZone)
    return tomorrowStart.toEpochMilliseconds() - 1
}

private val SpanishMonths = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")
private val EnglishMonths = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/** "28 dic 2026", in the language of the app; [withYear] false leaves the year out of the dates of this year. */
@OptIn(ExperimentalTime::class)
fun formatMillisDateOnly(millis: Long, withYear: Boolean = true, languageTag: String = deviceLanguageTag()): String {
    val zone = TimeZone.currentSystemDefault()
    val date = Instant.fromEpochMilliseconds(millis).toLocalDateTime(zone).date
    val months = if (languageTag.lowercase().startsWith("es")) SpanishMonths else EnglishMonths
    val day = "${date.day} ${months[date.month.number - 1]}"
    val isThisYear = date.year == Clock.System.now().toLocalDateTime(zone).year
    return if (withYear || !isThisYear) "$day ${date.year}" else day
}

/** "dic 2026" */
fun formatMonth(month: Month, languageTag: String = deviceLanguageTag()): String =
    "${(if (languageTag.lowercase().startsWith("es")) SpanishMonths else EnglishMonths)[month.number - 1]} ${month.year}"

/** "3 ene, 14:05" */
@OptIn(ExperimentalTime::class)
fun formatMillisWithTime(millis: Long): String = "${formatMillisDateOnly(millis, withYear = false)}, ${formatMillisTime(millis)}"

/** "14:05" */
@OptIn(ExperimentalTime::class)
fun formatMillisTime(millis: Long): String {
    val time = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.currentSystemDefault())
    return "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
}

@OptIn(ExperimentalTime::class)
fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

// The date dialog gives "dd/MM/yyyy"; the server stores ISO "yyyy-MM-dd"
fun displayDateToIso(display: String): String? {
    val parts = display.split("/")
    if (parts.size != 3 || parts[2].length != 4) return null
    return "${parts[2]}-${parts[1]}-${parts[0]}"
}

fun isoDateToDisplay(iso: String?): String {
    val parts = iso?.split("-") ?: return ""
    if (parts.size != 3) return ""
    return "${parts[2]}/${parts[1]}/${parts[0]}"
}

/** "2026-12-28", which every spreadsheet understands as a date. */
@OptIn(ExperimentalTime::class)
fun isoDate(millis: Long): String = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()

@OptIn(ExperimentalTime::class)
fun dayOf(millis: Long): LocalDate = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.currentSystemDefault()).date

/** [day] at the time it is now, so that what is written down later goes on top of its day. */
@OptIn(ExperimentalTime::class)
fun atThisTime(day: LocalDate, now: Long = nowMillis()): Long {
    val zone = TimeZone.currentSystemDefault()
    return day.atTime(Instant.fromEpochMilliseconds(now).toLocalDateTime(zone).time).toInstant(zone).toEpochMilliseconds()
}
