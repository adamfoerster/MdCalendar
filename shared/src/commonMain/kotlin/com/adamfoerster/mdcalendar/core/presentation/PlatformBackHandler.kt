package com.adamfoerster.mdcalendar.core.presentation

import androidx.compose.runtime.Composable

/** Intercepts the system Back while [enabled]. Android: `BackHandler`; desktop has no system Back (Esc is handled by `MdModal`). */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)
