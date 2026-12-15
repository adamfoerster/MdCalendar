package com.adamfoerster.mdcalendar.core.domain

import kotlinx.datetime.LocalDate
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
