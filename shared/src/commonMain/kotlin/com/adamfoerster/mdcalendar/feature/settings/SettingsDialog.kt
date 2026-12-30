package com.adamfoerster.mdcalendar.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.core.i18n.fill
import com.adamfoerster.mdcalendar.core.i18n.strings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDialog(
    folderLabel: String?,
    languageOverride: Lang?,
    version: String,
    onPickFolder: () -> Unit,
    onUseDefaultFolder: () -> Unit,
    onSetLanguage: (Lang?) -> Unit,
    onOpenReleaseNotes: () -> Unit,
    onDismiss: () -> Unit,
    /** Changes not yet written to the folder. */
    waiting: Int = 0,
) {
    val t = strings.settings
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t.title) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(t.folderHeading, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(t.folderBody.fill("folder" to (folderLabel ?: t.defaultFolderName)), modifier = Modifier.padding(top = 4.dp))
                if (waiting > 0) {
                    val progress = strings.progress
                    Text(if (waiting == 1) progress.waitingOne else progress.waitingN.fill("n" to waiting))
                }
                Row {
                    TextButton(onClick = onPickFolder) { Text(t.chooseFolder) }
                    TextButton(onClick = onUseDefaultFolder) { Text(t.useDefault) }
                }
                Spacer(Modifier.height(12.dp))
                Text(t.language, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                FlowRow(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    FilterChip(
                        selected = languageOverride == null,
                        onClick = { onSetLanguage(null) },
                        label = { Text(t.languageAuto) },
                        modifier = Modifier.padding(end = 6.dp),
                    )
                    Lang.entries.forEach { lang ->
                        FilterChip(
                            selected = languageOverride == lang,
                            onClick = { onSetLanguage(lang) },
                            label = { Text(lang.displayName) },
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(t.version.fill("version" to version), color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onOpenReleaseNotes) { Text(t.releaseNotes) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(strings.common.close) } },
    )
}
