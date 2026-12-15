package com.mdcalendar.shared.util

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.hours

fun LocalDateTime.plusDays(n: Int): LocalDateTime =
    LocalDateTime(date.plus(n, DateTimeUnit.DAY), time)

fun LocalDateTime.plusHours(n: Int): LocalDateTime =
    (toInstant(TimeZone.UTC) + n.hours).toLocalDateTime(TimeZone.UTC)

fun LocalDate.plusDays(n: Int): LocalDate = plus(n, DateTimeUnit.DAY)
fun LocalDate.minusDays(n: Int): LocalDate = plus(-n, DateTimeUnit.DAY)
fun LocalDate.plusMonths(n: Int): LocalDate = plus(n, DateTimeUnit.MONTH)
fun LocalDate.minusMonths(n: Int): LocalDate = plus(-n, DateTimeUnit.MONTH)

fun todayLocal(): LocalDate =
    kotlin.time.Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
