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

/** The path relative to [home] with `/` separators, or the absolute path when [dir] is outside [home]. */
internal fun homeRelativeLabel(dir: File, home: File): String {
    val relative = runCatching { dir.relativeTo(home) }.getOrNull()
    val inside = relative != null && relative.path.isNotEmpty() && !relative.path.startsWith("..") && !relative.isAbsolute
    return if (inside) relative!!.path.replace(File.separatorChar, '/') else dir.absolutePath
}

@Composable
actual fun rememberFolderPicker(onPicked: (PickedFolder) -> Unit): () -> Unit {
    val current = rememberUpdatedState(onPicked)
    return {
        val chooser = chooser(JFileChooser.DIRECTORIES_ONLY)
        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            val dir: File = chooser.selectedFile
            current.value(
                PickedFolder(dir.absolutePath, homeRelativeLabel(dir, File(System.getProperty("user.home").orEmpty()))),
            )
        }
    }
}

@Composable
actual fun rememberIcsPicker(onPicked: (PickedIcs) -> Unit): () -> Unit {
    val current = rememberUpdatedState(onPicked)
    return {
        val chooser = chooser(JFileChooser.FILES_ONLY).apply {
            fileFilter = FileNameExtensionFilter("iCalendar (*.ics)", "ics")
        }
        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            val file: File = chooser.selectedFile
            current.value(
                PickedIcs(
                    name = file.name,
                    sizeBytes = runCatching { file.length() }.getOrNull(),
                    text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull(),
                ),
            )
        }
    }
}
