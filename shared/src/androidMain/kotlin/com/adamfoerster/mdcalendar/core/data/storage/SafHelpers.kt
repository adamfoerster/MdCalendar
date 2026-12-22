package com.adamfoerster.mdcalendar.core.data.storage

import android.content.Context
import androidx.documentfile.provider.DocumentFile

/** Helpers de Uri/permissão usados pelo app. */
object SafHelpers {
    fun takePersistablePermission(context: Context, uri: android.net.Uri): Boolean =
        persistGrant { flags -> context.contentResolver.takePersistableUriPermission(uri, flags) }

    /**
     * Android accepts only READ and WRITE when persisting a grant; any other flag (including the persistable one,
     * which belongs in the picker intent) throws and the folder would be lost when the app closes.
     */
    internal fun persistGrant(take: (Int) -> Unit): Boolean = runCatching {
        take(
            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
    }.isSuccess

    fun treeLabel(context: Context, uri: android.net.Uri): String =
        runCatching {
            val doc = DocumentFile.fromTreeUri(context, uri)
            doc?.name ?: "pasta selecionada"
        }.getOrDefault("pasta selecionada")
}