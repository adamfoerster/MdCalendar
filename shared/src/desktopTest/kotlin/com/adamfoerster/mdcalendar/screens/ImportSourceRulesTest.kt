package com.adamfoerster.mdcalendar.screens

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Source-level rules of the 1.6.0 plan that no pixel can prove (Gradle runs this with the working directory set to `shared`).
 * AC17 (the calendar feature no longer imports `.ics` or the data layer: G8), AC31 (tokens only, no ellipsis, no FQN) and the removal of the old import path.
 */
class ImportSourceRulesTest {
    private val main = File("src/commonMain/kotlin/com/adamfoerster/mdcalendar")

    private fun read(path: String): String {
        val f = File(main, path)
        assertTrue(f.isFile, "${f.path} exists")
        return f.readText(Charsets.UTF_8)
    }

    @Test
    fun the_calendar_feature_no_longer_knows_the_ics_parser_or_the_import_action() {
        val calendar = File(main, "feature/calendar").walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        assertTrue(calendar.size > 5, "the calendar feature sources were found")
        for (f in calendar) {
            val text = f.readText(Charsets.UTF_8)
            assertTrue("IcsParser" !in text, "${f.name} must not use IcsParser (G8)")
            assertTrue("ImportIcs" !in text, "${f.name} must not hold the old ImportIcs action")
            assertTrue("AllAlreadyExist" !in text, "${f.name} must not hold the old AllAlreadyExist event")
            assertTrue("Imported(" !in text, "${f.name} must not hold the old Imported event")
        }
    }

    @Test
    fun the_import_screens_use_tokens_only_and_never_ellipsize() {
        val dir = File(main, "feature/importics")
        assertTrue(dir.isDirectory, "feature/importics exists")
        val views = dir.walkTopDown().filter { it.isFile && it.extension == "kt" && it.name.endsWith("Views.kt") }.toList()
        assertTrue(views.isNotEmpty(), "ImportViews.kt exists")
        for (f in views) {
            val t = f.readText(Charsets.UTF_8)
            assertTrue("TextOverflow.Ellipsis" !in t, "${f.name}: no ellipsis")
            assertTrue("maxLines" !in t, "${f.name}: no maxLines")
            assertTrue("softWrap = false" !in t, "${f.name}: no softWrap = false")
            assertTrue(!Regex("""Color\(0x""", RegexOption.IGNORE_CASE).containsMatchIn(t), "${f.name}: no raw hex colours")
            assertTrue(!Regex("""\b\d+(\.\d+)?\.(dp|sp)\b""").containsMatchIn(t), "${f.name}: no raw dp/sp, use tokens")
        }
    }

    @Test
    fun the_viewmodel_never_reads_strings_or_the_clock() {
        val t = read("feature/importics/ImportViewModel.kt")
        assertTrue("Strings" !in t && "LocalStrings" !in t, "no Strings in the ViewModel")
        assertTrue("Clock.System" !in t, "no Clock.System in the ViewModel")
    }

    @Test
    fun the_parser_has_no_fully_qualified_time_zone_name() {
        val t = read("core/data/markdown/IcsParser.kt")
        assertTrue("kotlinx.datetime.TimeZone.UTC" !in t.lines().filter { !it.trim().startsWith("import ") }.joinToString("\n"), "import TimeZone instead of spelling it out")
    }

    @Test
    fun no_feature_imports_another_feature() {
        val features = File(main, "feature").listFiles { f -> f.isDirectory }!!.map { it.name }
        assertTrue("importics" in features && "calendar" in features, "features found: $features")
        for (own in features) File(main, "feature/$own").walkTopDown().filter { it.isFile && it.extension == "kt" }.forEach { f ->
            for (other in features - own) {
                val bad = f.readLines(Charsets.UTF_8).filter { it.trim().startsWith("import ") && "mdcalendar.feature.$other." in it }
                assertTrue(bad.isEmpty(), "${f.name} (feature $own) imports feature $other: $bad")
            }
        }
    }

    @Test
    fun the_footer_and_snackbar_insets_live_in_core_presentation() {
        val dir = File(main, "core/presentation")
        val text = dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.joinToString("\n") { it.readText(Charsets.UTF_8) }
        assertTrue("fun eventFooterBottomPadding" in text && "fun eventSnackbarBottom" in text, "both helpers are in core/presentation")
        val calendar = File(main, "feature/calendar").walkTopDown().filter { it.isFile && it.extension == "kt" }.joinToString("\n") { it.readText(Charsets.UTF_8) }
        assertTrue("fun eventFooterBottomPadding" !in calendar && "fun eventSnackbarBottom" !in calendar, "and no longer in the calendar feature")
    }
}
