package com.adamfoerster.mdcalendar.core.presentation

import androidx.compose.runtime.Composable

/** A folder the user chose: [uri] is what the repository stores, [label] is what the UI shows. */
class PickedFolder(val uri: String, val label: String)

/** Returns a function that opens the platform's folder picker and reports the chosen folder (never called on cancel). */
@Composable
expect fun rememberFolderPicker(onPicked: (PickedFolder) -> Unit): () -> Unit

/** Returns a function that opens the platform's file picker for an `.ics` file and reports its text (null if it could not be read). */
@Composable
expect fun rememberIcsPicker(onPicked: (String?) -> Unit): () -> Unit
