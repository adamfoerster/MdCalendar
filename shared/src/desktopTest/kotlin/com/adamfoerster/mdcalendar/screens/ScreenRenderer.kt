package com.adamfoerster.mdcalendar.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.adamfoerster.mdcalendar.core.designsystem.MdCalendarTheme
import com.adamfoerster.mdcalendar.core.i18n.Lang
import com.adamfoerster.mdcalendar.core.i18n.LocalStrings
import com.adamfoerster.mdcalendar.core.i18n.stringsFor
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File

/** Renders [content] offscreen, writes `<name>.png` into `mdcalendar.screens.dir` and returns the pixels. */
fun renderPng(
    name: String,
    widthDp: Int,
    heightDp: Int,
    density: Float = 2f,
    lang: Lang = Lang.PT,
    content: @Composable () -> Unit,
): Bitmap {
    val scene = ImageComposeScene(
        width = (widthDp * density).toInt(),
        height = (heightDp * density).toInt(),
        density = Density(density),
    ) {
        CompositionLocalProvider(LocalStrings provides stringsFor(lang)) {
            MdCalendarTheme { content() }
        }
    }
    try {
        scene.render(0)
        val image: Image = scene.render(500_000_000L)
        val dir = File(requireNotNull(System.getProperty("mdcalendar.screens.dir")) { "mdcalendar.screens.dir not set" })
        dir.mkdirs()
        val data = requireNotNull(image.encodeToData(EncodedImageFormat.PNG)) { "PNG encoding failed" }
        File(dir, "$name.png").writeBytes(data.bytes)
        return Bitmap.makeFromImage(image)
    } finally {
        scene.close()
    }
}
