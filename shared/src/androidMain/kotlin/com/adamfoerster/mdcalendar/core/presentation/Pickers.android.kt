package com.adamfoerster.mdcalendar.core.presentation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.adamfoerster.mdcalendar.core.data.storage.SafHelpers

@Composable
actual fun rememberFolderPicker(onPicked: (PickedFolder) -> Unit): () -> Unit {
    val context = LocalContext.current
    val current = rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            SafHelpers.takePersistablePermission(context, uri)
            current.value(PickedFolder(uri.toString(), SafHelpers.treeLabel(context, uri)))
        }
    }
    return { launcher.launch(null) }
}

@Composable
actual fun rememberIcsPicker(onPicked: (String?) -> Unit): () -> Unit {
    val context = LocalContext.current
    val current = rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            current.value(text)
        }
    }
    return { launcher.launch(arrayOf("text/*")) }
}
