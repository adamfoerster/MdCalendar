package com.adamfoerster.mdcalendar.core.presentation

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class DesktopFolderLabelTest {
    @Test
    fun `a folder inside home is labelled relative to home with slashes`() {
        assertEquals(
            "Documents/vault",
            homeRelativeLabel(File("C:/Users/A/Documents/vault"), home = File("C:/Users/A")),
        )
    }

    @Test
    fun `a folder outside home keeps its absolute path`() {
        val dir = File("D:/notas")
        assertEquals(dir.absolutePath, homeRelativeLabel(dir, home = File("C:/Users/A")))
        assertEquals("D:\\notas", homeRelativeLabel(dir, home = File("C:/Users/A")))
    }
}
