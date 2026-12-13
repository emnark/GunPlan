package com.gunplan.app.ui.util

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object DateTimeUtils {

    private val isoFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    private val turkishMonths = listOf(
        "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
        "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
    )

    private val turkishDaysFull = listOf(
        "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar"
    )

    private val turkishDaysShort = listOf(
        "Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz"
    )

    fun todayIso(): String = LocalDate.now().format(isoFormatter)

    fun parseDate(iso: String): LocalDate = try {
        LocalDate.parse(iso, isoFormatter)
    } catch (_: Exception) {
        LocalDate.now()
    }

    fun formatIso(date: LocalDate): String = date.format(isoFormatter)

    fun formatTurkishDateFull(date: LocalDate): String {
        val month = turkishMonths[date.monthValue - 1]
        val dayName = turkishDaysFull[date.dayOfWeek.value - 1]
        return "${date.dayOfMonth} $month $dayName"
    }

    fun formatTurkishDateWithYear(date: LocalDate): String {
        val month = turkishMonths[date.monthValue - 1]
        return "${date.dayOfMonth} $month ${date.year}"
    }

    fun dayNameFull(dayOfWeek: Int): String =
        turkishDaysFull.getOrElse(dayOfWeek - 1) { "Pazartesi" }

    fun dayNameShort(dayOfWeek: Int): String =
        turkishDaysShort.getOrElse(dayOfWeek - 1) { "Pzt" }

    fun formatMinute(minuteOfDay: Int): String {
        val clamped = minuteOfDay.coerceIn(0, 1439)
        val h = clamped / 60
        val m = clamped % 60
        return "%02d:%02d".format(h, m)
    }

    fun formatDuration(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return when {
            h > 0 && m > 0 -> "$h sa $m dk"
            h > 0 -> "$h saat"
            else -> "$m dk"
        }
    }

    fun toEpochMillis(dateIso: String, minuteOfDay: Int): Long {
        val date = parseDate(dateIso)
        val clamped = minuteOfDay.coerceIn(0, 1439)
        val ldt = LocalDateTime.of(date, LocalTime.of(clamped / 60, clamped % 60))
        return ldt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    fun nextOccurrenceMillis(dayOfWeek: Int, minuteOfDay: Int, now: LocalDateTime = LocalDateTime.now()): Long {
        val clamped = minuteOfDay.coerceIn(0, 1439)
        val targetTime = LocalTime.of(clamped / 60, clamped % 60)
        val targetDow = DayOfWeek.of(dayOfWeek.coerceIn(1, 7))
        var candidateDate = now.toLocalDate()
        var daysUntil = (targetDow.value - candidateDate.dayOfWeek.value + 7) % 7
        var candidate = LocalDateTime.of(candidateDate.plusDays(daysUntil.toLong()), targetTime)
        if (!candidate.isAfter(now)) {
            candidate = candidate.plusWeeks(1)
        }
        return candidate.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    fun dateIsoForDayOfCurrentWeek(dayOfWeek: Int, reference: LocalDate = LocalDate.now()): String {
        val monday = reference.minusDays((reference.dayOfWeek.value - 1).toLong())
        val target = monday.plusDays((dayOfWeek.coerceIn(1, 7) - 1).toLong())
        return formatIso(target)
    }

    fun greetingForHour(hour: Int = LocalTime.now().hour): String = when (hour) {
        in 5..11 -> "Günaydın"
        in 12..17 -> "İyi günler"
        in 18..22 -> "İyi akşamlar"
        else -> "İyi geceler"
    }

    data class CountdownInfo(
        val badgeTitle: String,
        val badgeSubtitle: String,
        val detailLabel: String,
        val isPast: Boolean,
        val isUrgent: Boolean,
        val diffMillis: Long
    )

    fun computeCountdown(dateIso: String, minuteOfDay: Int): CountdownInfo {
        val now = LocalDateTime.now()
        val date = parseDate(dateIso)
        val clamped = minuteOfDay.coerceIn(0, 1439)
        val target = LocalDateTime.of(date, LocalTime.of(clamped / 60, clamped % 60))
        val duration = Duration.between(now, target)
        val diffMillis = duration.toMillis()

        if (diffMillis < 0) {
            val pastDays = ChronoUnit.DAYS.between(date, now.toLocalDate())
            val pastHours = (-duration.toHours()).coerceAtLeast(1)
            val label = when {
                pastDays == 0L -> "$pastHours sa önce"
                pastDays == 1L -> "Dün geçti"
                else -> "$pastDays gün önce"
            }
            return CountdownInfo(
                badgeTitle = "GEÇTİ",
                badgeSubtitle = label,
                detailLabel = label,
                isPast = true,
                isUrgent = false,
                diffMillis = diffMillis
            )
        }

        val today = now.toLocalDate()
        val calendarDays = ChronoUnit.DAYS.between(today, date)
        val totalHours = duration.toHours()
        val totalMinutes = duration.toMinutes()

        return when {
            totalMinutes < 60 -> CountdownInfo(
                badgeTitle = "${totalMinutes.coerceAtLeast(1)}",
                badgeSubtitle = "DK KALDI",
                detailLabel = "${totalMinutes.coerceAtLeast(1)} dakika kaldı",
                isPast = false,
                isUrgent = true,
                diffMillis = diffMillis
            )
            calendarDays == 0L -> CountdownInfo(
                badgeTitle = "$totalHours",
                badgeSubtitle = "SAAT",
                detailLabel = "Bugün • $totalHours sa ${totalMinutes % 60} dk kaldı",
                isPast = false,
                isUrgent = true,
                diffMillis = diffMillis
            )
            calendarDays == 1L -> CountdownInfo(
                badgeTitle = "YARIN",
                badgeSubtitle = formatMinute(clamped),
                detailLabel = "Yarın saat ${formatMinute(clamped)}",
                isPast = false,
                isUrgent = true,
                diffMillis = diffMillis
            )
            else -> CountdownInfo(
                badgeTitle = "$calendarDays",
                badgeSubtitle = "GÜN",
                detailLabel = "$calendarDays gün kaldı",
                isPast = false,
                isUrgent = calendarDays <= 3,
                diffMillis = diffMillis
            )
        }
    }
}
