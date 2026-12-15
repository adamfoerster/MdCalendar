package com.adamfoerster.mdcalendar.core.data.storage

import android.content.Context
import com.adamfoerster.mdcalendar.core.domain.AppSettings

/** [AppSettings] sobre SharedPreferences (mesmo arquivo "mdcalendar" que a versão 0.1.0 já usava). */
class SharedPrefsAppSettings(context: Context) : AppSettings {
    private val prefs = context.applicationContext.getSharedPreferences("mdcalendar", Context.MODE_PRIVATE)

    override var onboardingDone: Boolean
        get() = prefs.getBoolean("onboardingDone", false)
        set(value) = prefs.edit().putBoolean("onboardingDone", value).apply()

    override var languageTag: String?
        get() = prefs.getString("languageTag", null)
        set(value) = prefs.edit().putString("languageTag", value).apply()

    override var lastSeenVersion: String?
        get() = prefs.getString("lastSeenVersion", null)
        set(value) = prefs.edit().putString("lastSeenVersion", value).apply()
}
