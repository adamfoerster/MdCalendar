package com.adamfoerster.mdcalendar.core.presentation

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.adamfoerster.mdcalendar.core.data.storage.SafHelpers
import com.adamfoerster.mdcalendar.core.i18n.strings

@Composable
actual fun rememberFolderPicker(onPicked: (PickedFolder) -> Unit): () -> Unit {
    val context = LocalContext.current
    val current = rememberUpdatedState(onPicked)
    val notKept = rememberUpdatedState(strings.common.folderAccessNotKept)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            // A folder that would be lost at the next launch is not taken.
            if (SafHelpers.takePersistablePermission(context, uri)) {
                current.value(PickedFolder(uri.toString(), SafHelpers.treeLabel(context, uri)))
            } else {
                Toast.makeText(context, notKept.value, Toast.LENGTH_LONG).show()
            }
        }
    }
    return { launcher.launch(null) }
}

@Composable
actual fun rememberIcsPicker(onPicked: (PickedIcs) -> Unit): () -> Unit {
    val context = LocalContext.current
    val current = rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) current.value(readIcs(context, uri))
    }
    return { launcher.launch(arrayOf("text/calendar", "application/ics", "text/*")) }
}

/** The name and size the provider reports (every call guarded), and the text read as UTF-8. */
private fun readIcs(context: Context, uri: Uri): PickedIcs {
    var name: String? = null
    var size: Long? = null
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeColumn = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameColumn >= 0 && !cursor.isNull(nameColumn)) name = cursor.getString(nameColumn)
                if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) size = cursor.getLong(sizeColumn)
            }
        }
    }
    val text = runCatching {
        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
    }.getOrNull()
    val fallback = runCatching { uri.lastPathSegment?.substringAfterLast('/') }.getOrNull()
    return PickedIcs(name = name?.takeIf { it.isNotBlank() } ?: fallback.orEmpty(), sizeBytes = size, text = text)
}
