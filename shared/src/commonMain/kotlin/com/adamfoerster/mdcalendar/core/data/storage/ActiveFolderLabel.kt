package com.adamfoerster.mdcalendar.core.data.storage

/** The folder name to show: a stored [label] counts only while its folder ([folderUri]) is still the one in use. */
internal fun activeLabel(folderUri: String?, label: String?): String? = label.takeIf { folderUri != null }
