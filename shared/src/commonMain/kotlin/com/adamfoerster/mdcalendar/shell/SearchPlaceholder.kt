package com.adamfoerster.mdcalendar.shell

import com.adamfoerster.mdcalendar.core.presentation.FormFactor
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.adamfoerster.mdcalendar.core.designsystem.MdIcons
import com.adamfoerster.mdcalendar.core.designsystem.MdTheme
import com.adamfoerster.mdcalendar.core.designsystem.components.MdPlaceholder
import com.adamfoerster.mdcalendar.core.i18n.strings

/** Search is "coming soon": the phone Search tab page, or the body of the desktop search modal. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchPlaceholder(form: FormFactor) {
    val t = strings.shell
    val placeholder = @Composable {
        MdPlaceholder(title = t.comingSoonTitle, body = t.searchComingSoonBody, icon = MdIcons.Search)
    }
    if (form == FormFactor.PHONE) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(title = { Text(t.tabSearch, style = MdTheme.type.h4) })
            placeholder()
        }
    } else {
        placeholder()
    }
}
