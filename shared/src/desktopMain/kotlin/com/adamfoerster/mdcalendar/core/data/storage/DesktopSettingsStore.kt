package com.adamfoerster.mdcalendar.core.data.storage

import com.adamfoerster.mdcalendar.core.domain.AppSettings
import java.io.File
import java.util.Properties

/**
 * Small preferences kept in one plain `.properties` file (per user, outside the Markdown folder).
 * It also holds which folder is active, so the repository and [AppSettings] share one file.
 */
class DesktopSettingsStore(private val file: File) : AppSettings {
    private val props = Properties().apply {
        if (file.isFile) runCatching { file.inputStream().use { load(it.reader(Charsets.UTF_8)) } }
    }

    @Synchronized
    fun get(key: String): String? = props.getProperty(key)

    @Synchronized
    fun put(key: String, value: String?) {
        if (value == null) props.remove(key) else props.setProperty(key, value)
        file.parentFile?.mkdirs()
        file.outputStream().use { props.store(it.writer(Charsets.UTF_8), null) }
    }

    override var onboardingDone: Boolean
        get() = get("onboardingDone") == "true"
        set(value) = put("onboardingDone", value.toString())

    override var languageTag: String?
        get() = get("languageTag")
        set(value) = put("languageTag", value)

    override var lastSeenVersion: String?
        get() = get("lastSeenVersion")
        set(value) = put("lastSeenVersion", value)

    var folderPath: String?
        get() = get("folderPath")
        set(value) = put("folderPath", value)

    var folderLabel: String?
        get() = get("folderLabel")
        set(value) = put("folderLabel", value)
}
