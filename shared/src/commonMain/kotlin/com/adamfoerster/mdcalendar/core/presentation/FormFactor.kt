package com.adamfoerster.mdcalendar.core.presentation

enum class FormFactor { PHONE, DESKTOP }

/** The layout comes from the window size, not the platform: a wide, tall window gets the sidebar layout. */
fun formFactorFor(widthDp: Int, heightDp: Int): FormFactor =
    if (widthDp >= 840 && heightDp >= 480) FormFactor.DESKTOP else FormFactor.PHONE
