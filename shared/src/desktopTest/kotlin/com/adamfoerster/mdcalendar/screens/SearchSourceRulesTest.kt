package com.adamfoerster.mdcalendar.screens

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Source-level rules of the 1.7.0 plan that no pixel can prove (Gradle runs this with the working directory set to `shared`).
 * AC21/22/27/28: tokens only, no ellipsis, no clock, no cross-feature import, no FQN, no repository in the ViewModel, placeholder removed.
 */
class SearchSourceRulesTest {
    private val main = File("src/commonMain/kotlin/com/adamfoerster/mdcalendar")
    private val dir = File(main, "feature/search")

    private fun sources(): List<File> {
        assertTrue(dir.isDirectory, "feature/search exists")
        return dir.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList().also {
            assertTrue(it.size >= 4, "EventSearch, SearchContract, SearchViewModel, SearchFormat, SearchViews are there: ${it.map { f -> f.name }}")
        }
    }

    private fun code(f: File) = f.readLines(Charsets.UTF_8).filter { !it.trim().startsWith("import ") && !it.trim().startsWith("package ") }

    @Test
    fun the_search_files_exist() {
        val names = sources().map { it.name }
        for (n in listOf("EventSearch.kt", "SearchContract.kt", "SearchViewModel.kt", "SearchFormat.kt", "SearchViews.kt")) {
            assertTrue(n in names, "$n exists: $names")
        }
    }

    @Test
    fun the_search_views_use_tokens_only_and_never_ellipsize_results() {
        val views = sources().filter { it.name.endsWith("Views.kt") }
        assertTrue(views.isNotEmpty(), "SearchViews.kt exists")
        for (f in sources()) {
            val t = f.readText(Charsets.UTF_8)
            assertTrue("TextOverflow.Ellipsis" !in t, "${f.name}: no ellipsis")
            assertTrue("maxLines = 1" !in t, "${f.name}: no maxLines = 1")
            assertTrue("softWrap = false" !in t, "${f.name}: no softWrap = false")
            assertTrue(!Regex("""Color\(0x""", RegexOption.IGNORE_CASE).containsMatchIn(t), "${f.name}: no raw hex colours")
            assertTrue(!Regex("""\b\d+(\.\d+)?\.(dp|sp)\b""").containsMatchIn(t), "${f.name}: no raw dp/sp, use tokens")
        }
    }

    @Test
    fun nothing_in_search_reads_the_clock_or_imports_another_feature() {
        for (f in sources()) {
            val t = f.readText(Charsets.UTF_8)
            assertTrue("Clock.System" !in t, "${f.name}: no Clock.System (inject Today / CurrentTime)")
            val bad = f.readLines(Charsets.UTF_8).filter {
                it.trim().startsWith("import ") && ("mdcalendar.feature.calendar." in it || "mdcalendar.feature.importics." in it || "mdcalendar.feature.onboarding." in it || "mdcalendar.feature.settings." in it)
            }
            assertTrue(bad.isEmpty(), "${f.name} imports another feature: $bad")
        }
    }

    @Test
    fun no_search_file_spells_out_a_project_package_where_an_import_works() {
        for (f in sources()) {
            val bad = code(f).filter { "com.adamfoerster." in it }
            assertTrue(bad.isEmpty(), "${f.name}: fully qualified names: $bad")
        }
    }

    @Test
    fun the_viewmodel_has_no_repository_no_strings_and_the_pure_logic_has_no_compose() {
        val vm = File(dir, "SearchViewModel.kt").readText(Charsets.UTF_8)
        assertTrue("Repository" !in vm && "CalendarRepository" !in vm, "Search reads no vault: it filters the events it is fed")
        assertTrue("Strings" !in vm && "LocalStrings" !in vm, "no Strings in the ViewModel")
        val pure = File(dir, "EventSearch.kt").readText(Charsets.UTF_8)
        assertTrue("androidx.compose" !in pure, "EventSearch is pure Kotlin")
        assertTrue("Strings" !in pure, "EventSearch knows no Strings")
    }

    @Test
    fun the_coming_soon_placeholder_and_its_strings_are_gone() {
        assertTrue(!File(main, "shell/SearchPlaceholder.kt").exists(), "SearchPlaceholder.kt is deleted")
        val strings = File(main, "core/i18n/Strings.kt").readText(Charsets.UTF_8)
        assertTrue("comingSoonTitle" !in strings && "searchComingSoonBody" !in strings, "the coming-soon strings are removed")
        assertTrue("searchTitle" !in strings, "the unused shell.searchTitle is removed")
        assertTrue("searchModalBodyHeight" !in File(main, "core/designsystem/MdDimens.kt").readText(Charsets.UTF_8), "the fixed 240dp modal body is gone")
    }

    @Test
    fun the_modal_frame_and_the_search_field_are_design_system_components() {
        val components = File(main, "core/designsystem/components")
        assertTrue(File(components, "MdSearchField.kt").isFile, "MdSearchField.kt")
        val modal = File(components, "MdModal.kt").readText(Charsets.UTF_8)
        assertTrue("fun MdModalFrame" in modal, "MdModalFrame is extracted from MdModal")
    }
}
