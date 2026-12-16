package com.adamfoerster.mdcalendar.core.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** "Hoje" injetável: ViewModels nunca chamam `Clock.System` diretamente (testes fixam a data). */
fun interface Today {
    operator fun invoke(): LocalDate
}

object SystemToday : Today {
    override fun invoke(): LocalDate =
        kotlin.time.Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
}

/** A hora do dia injetável (para a linha "agora"); ViewModels nunca chamam `Clock.System` diretamente. */
fun interface CurrentTime {
    operator fun invoke(): LocalTime
}

object SystemCurrentTime : CurrentTime {
    override fun invoke(): LocalTime =
        kotlin.time.Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).time
}
