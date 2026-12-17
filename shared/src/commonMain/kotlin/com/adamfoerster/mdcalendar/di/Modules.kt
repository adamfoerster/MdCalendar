package com.adamfoerster.mdcalendar.di

import com.adamfoerster.mdcalendar.core.domain.CurrentTime
import com.adamfoerster.mdcalendar.core.domain.SystemCurrentTime
import com.adamfoerster.mdcalendar.core.domain.SystemToday
import com.adamfoerster.mdcalendar.core.domain.Today
import com.adamfoerster.mdcalendar.feature.calendar.CalendarViewModel
import com.adamfoerster.mdcalendar.feature.importics.ImportViewModel
import com.adamfoerster.mdcalendar.feature.onboarding.OnboardingViewModel
import com.adamfoerster.mdcalendar.feature.search.SearchViewModel
import com.adamfoerster.mdcalendar.shell.AppViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Everything that doesn't depend on the platform. Platform bindings (repository, settings, locale) live in `platformModule`. */
val sharedModule: Module = module {
    single<Today> { SystemToday }
    single<CurrentTime> { SystemCurrentTime }
    viewModel { CalendarViewModel(repository = get(), today = get(), currentTime = get()) }
    viewModel { ImportViewModel(repository = get()) }
    viewModel { OnboardingViewModel(repository = get()) }
    viewModel { SearchViewModel(today = get(), currentTime = get()) }
    viewModel { AppViewModel(settings = get(), systemLanguageTag = get<SystemLanguage>()::tag) }
}

/** O idioma do sistema, como tag BCP-47. Implementado por plataforma. */
fun interface SystemLanguage {
    fun tag(): String?
}
