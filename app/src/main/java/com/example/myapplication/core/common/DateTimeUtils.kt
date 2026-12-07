package com.example.myapplication.core.common

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateTimeUtils {
    private val wibOffset: ZoneOffset = ZoneOffset.ofHours(7)
    private val localeId: Locale = Locale.forLanguageTag("id-ID")

    private val dateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", localeId)
    private val shortDateFormatter = DateTimeFormatter.ofPattern("dd MMM", localeId)
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", localeId)
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", localeId)
    private val apiDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun parseInstant(raw: String?): Instant? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        return runCatching { OffsetDateTime.parse(trimmed).toInstant() }
            .recoverCatching { Instant.parse(trimmed) }
            .recoverCatching { LocalDateTime.parse(trimmed).toInstant(ZoneOffset.UTC) }
            .getOrNull()
    }

    fun formatDateWib(raw: String?): String {
        val instant = parseInstant(raw) ?: return "-"
        return instant.atOffset(wibOffset).format(dateFormatter)
    }

    fun formatTimeWib(raw: String?): String {
        val instant = parseInstant(raw) ?: return "-"
        return instant.atOffset(wibOffset).format(timeFormatter)
    }

    fun formatDateTimeWib(raw: String?): String {
        val instant = parseInstant(raw) ?: return "-"
        return "${instant.atOffset(wibOffset).format(dateTimeFormatter)} WIB"
    }

    fun formatTrendBucketLabel(raw: String?, granularity: String): String {
        val instant = parseInstant(raw) ?: return "-"
        val wib = instant.atOffset(wibOffset)
        return when (granularity) {
            "Hour" -> wib.format(timeFormatter)
            "Month" -> wib.format(DateTimeFormatter.ofPattern("MMM yy", localeId))
            else -> wib.format(shortDateFormatter)
        }
    }

    fun formatRelativeTime(raw: String?): String {
        val instant = parseInstant(raw) ?: return "-"
        val now = Instant.now()
        val duration = Duration.between(instant, now)
        val minutes = duration.toMinutes()
        return when {
            minutes < 1 -> "Baru saja"
            minutes < 60 -> "$minutes menit lalu"
            duration.toHours() < 24 -> "${duration.toHours()} jam lalu"
            duration.toDays() < 7 -> "${duration.toDays()} hari lalu"
            else -> formatDateTimeWib(raw)
        }
    }

    fun todayWib(): LocalDate = Instant.now().atOffset(wibOffset).toLocalDate()

    fun defaultDateFrom(): LocalDate =
        todayWib().plusDays(1).minusDays(AppConstants.DEFAULT_LIST_RANGE_DAYS.toLong())

    fun formatApiDate(date: LocalDate): String = date.format(apiDateFormatter)

    fun parseApiDate(raw: String): LocalDate? =
        runCatching { LocalDate.parse(raw.trim(), apiDateFormatter) }.getOrNull()

    fun buildScheduleDateUtcIso(date: LocalDate, time: LocalTime = LocalTime.of(8, 0)): String {
        val wibDateTime = OffsetDateTime.of(date, time, wibOffset)
        return DateTimeFormatter.ISO_INSTANT.format(wibDateTime.toInstant())
    }
}