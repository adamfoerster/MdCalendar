package com.mdcalendar.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.mdcalendar.shared.model.CalendarEvent
import com.mdcalendar.shared.storage.AndroidCalendarRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

enum class ViewMode { MONTH, WEEK, DAY }

/** Estado central do app: eventos + modo de visualização + navegação de datas. */
class CalendarState(val repository: AndroidCalendarRepository) {
    val events = MutableStateFlow<List<CalendarEvent>>(emptyList())
    var viewMode by mutableStateOf(ViewMode.MONTH)
    var cursor by mutableStateOf(com.mdcalendar.shared.util.todayLocal())
    var selectedDay by mutableStateOf<kotlinx.datetime.LocalDate?>(null)
    var message by mutableStateOf<String?>(null)
    var editingEvent by mutableStateOf<com.mdcalendar.shared.model.CalendarEvent?>(null)

    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main)

    fun refresh() {
        scope.launch {
            events.value = repository.listEvents()
        }
    }

    fun showMessage(text: String) { message = text }

    companion object {
        fun create(context: Context): CalendarState = CalendarState(AndroidCalendarRepository(context))
    }
}

fun isOnboardingDone(context: Context): Boolean =
    context.getSharedPreferences("mdcalendar", Context.MODE_PRIVATE)
        .getBoolean("onboardingDone", false)

fun setOnboardingDone(context: Context) {
    context.getSharedPreferences("mdcalendar", Context.MODE_PRIVATE)
        .edit().putBoolean("onboardingDone", true).apply()
}

@Composable
fun App() {
    val context = LocalContext.current
    val state = remember { CalendarState.create(context) }
    var onboardingDone by remember { mutableStateOf(isOnboardingDone(context)) }

    if (!onboardingDone) {
        OnboardingScreen(
            repository = state.repository,
            onFinished = {
                setOnboardingDone(context)
                onboardingDone = true
                state.refresh()
            },
        )
        return
    }

    LaunchedEffect(Unit) { state.refresh() }

    MainScreen(state = state)
}