package com.adamfoerster.mdcalendar.core.presentation

import androidx.compose.runtime.Composable

/** A folder the user chose: [uri] is what the repository stores, [label] is what the UI shows. */
class PickedFolder(val uri: String, val label: String)

/** Returns a function that opens the platform's folder picker and reports the chosen folder (never called on cancel). */
@Composable
expect fun rememberFolderPicker(onPicked: (PickedFolder) -> Unit): () -> Unit

/** An `.ics` file the user chose: its [name], its [sizeBytes] when the platform knows it, and its [text] (null if it could not be read). */
data class PickedIcs(val name: String, val sizeBytes: Long?, val text: String?)

/** Returns a function that opens the platform's file picker for an `.ics` file and reports it (never called on cancel). */
@Composable
expect fun rememberIcsPicker(onPicked: (PickedIcs) -> Unit): () -> Unit
