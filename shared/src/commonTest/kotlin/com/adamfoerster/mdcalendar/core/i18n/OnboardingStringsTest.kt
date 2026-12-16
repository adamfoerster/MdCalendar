package com.adamfoerster.mdcalendar.core.i18n

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OnboardingStringsTest {
    private fun tree(lang: Lang) = stringsFor(lang).onboarding.fileTreeExample

    @Test
    fun `the file tree example shows the real flat layout in every language`() {
        val expected = mapOf(
            Lang.EN to listOf("parents-meeting", "dentist"),
            Lang.PT to listOf("reuniao-de-pais", "dentista"),
            Lang.ES to listOf("reunion-de-padres", "dentista"),
        )
        for ((lang, slugs) in expected) {
            val t = tree(lang)
            slugs.forEach { assertTrue(t.contains("_${it}__ev-"), "$lang: missing slug $it in $t") }
            assertTrue(t.contains("2026-12-15_"), "$lang: first date")
            assertTrue(t.contains("├─") && t.contains("└─"), "$lang: tree glyphs")
            assertTrue(t.lines().all { it.isBlank() || it.endsWith(".md") || it.endsWith("/") }, "$lang: lines")
        }
    }

    @Test
    fun `step label fills current and total`() {
        assertEquals("Passo 1 de 2", stringsFor(Lang.PT).onboarding.stepOf.fill("current" to "1", "total" to "2"))
    }
}
