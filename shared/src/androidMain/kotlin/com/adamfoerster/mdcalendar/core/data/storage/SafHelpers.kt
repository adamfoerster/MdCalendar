package com.adamfoerster.mdcalendar.core.data.storage

import android.content.Context
import androidx.documentfile.provider.DocumentFile

/** Helpers de Uri/permissão usados pelo app. */
object SafHelpers {
    fun takePersistablePermission(context: Context, uri: android.net.Uri): Boolean {
        return runCatching {
            val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
            true
        }.getOrDefault(false)
    }

    fun treeLabel(context: Context, uri: android.net.Uri): String =
        runCatching {
            val doc = DocumentFile.fromTreeUri(context, uri)
            doc?.name ?: "pasta selecionada"
        }.getOrDefault("pasta selecionada")
}