package com.adamfoerster.mdcalendar.core.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import java.io.File
import javax.swing.JFileChooser
import javax.swing.UIManager
import javax.swing.filechooser.FileNameExtensionFilter

private fun chooser(mode: Int): JFileChooser {
    // The Windows look and feel gives the familiar Explorer-style dialog.
    runCatching { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()) }
    return JFileChooser().apply { fileSelectionMode = mode }
}

@Composable
actual fun rememberFolderPicker(onPicked: (PickedFolder) -> Unit): () -> Unit {
    val current = rememberUpdatedState(onPicked)
    return {
        val chooser = chooser(JFileChooser.DIRECTORIES_ONLY)
        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            val dir: File = chooser.selectedFile
            current.value(PickedFolder(dir.absolutePath, dir.name.ifBlank { dir.absolutePath }))
        }
    }
}

@Composable
actual fun rememberIcsPicker(onPicked: (String?) -> Unit): () -> Unit {
    val current = rememberUpdatedState(onPicked)
    return {
        val chooser = chooser(JFileChooser.FILES_ONLY).apply {
            fileFilter = FileNameExtensionFilter("iCalendar (*.ics)", "ics")
        }
        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            current.value(runCatching { chooser.selectedFile.readText(Charsets.UTF_8) }.getOrNull())
        }
    }
}
