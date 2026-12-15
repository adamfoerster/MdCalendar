package com.adamfoerster.mdcalendar.core.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.core.releasenotes.LocalizedText
import com.adamfoerster.mdcalendar.core.releasenotes.ReleaseNotes

/** "What's new" for [version]; shows the newest notes when that version has none. */
@Composable
fun ReleaseNotesDialog(version: String, lang: Lang, onDismiss: () -> Unit) {
    val note = ReleaseNotes.forVersion(version) ?: ReleaseNotes.all.first()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${ReleaseNotes.title.get(lang)} — ${ReleaseNotes.subtitle.get(lang)} ${note.version}") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Section(ReleaseNotes.featuresLabel, note.features, lang)
                if (note.features.isNotEmpty() && note.fixes.isNotEmpty()) Spacer(Modifier.height(12.dp))
                Section(ReleaseNotes.fixesLabel, note.fixes, lang)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(ReleaseNotes.gotIt.get(lang)) } },
    )
}

@Composable
private fun Section(label: LocalizedText, items: List<LocalizedText>, lang: Lang) {
    if (items.isEmpty()) return
    Text(label.get(lang), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    items.forEach { Text("• ${it.get(lang)}", modifier = Modifier.padding(top = 4.dp)) }
}
