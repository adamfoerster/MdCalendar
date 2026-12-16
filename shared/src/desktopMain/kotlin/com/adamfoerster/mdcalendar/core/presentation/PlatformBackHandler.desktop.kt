package com.adamfoerster.mdcalendar.core.presentation

import androidx.compose.runtime.Composable

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // No system Back on desktop; Esc closes the search modal inside MdModal.
}
