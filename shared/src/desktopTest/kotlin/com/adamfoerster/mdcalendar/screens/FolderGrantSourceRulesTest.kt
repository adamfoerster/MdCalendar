package com.adamfoerster.mdcalendar.screens

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Source-level rules of the 1.7.1 fix, for the Android code that desktop tests cannot execute
 * (Gradle runs this with the working directory set to `shared`).
 */
class FolderGrantSourceRulesTest {
    private val storage = File("src/androidMain/kotlin/com/adamfoerster/mdcalendar/core/data/storage")

    /** The file without comments, so a comment explaining the rule does not break it. */
    private fun code(name: String): String {
        val f = File(storage, name)
        assertTrue(f.isFile, "${f.path} exists")
        return f.readText(Charsets.UTF_8)
            .replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), "")
            .replace(Regex("""(?m)//.*$"""), "")
    }

    @Test
    fun the_persisted_folder_grant_never_asks_for_the_persistable_flag() {
        val t = code("SafHelpers.kt")
        assertTrue("takePersistableUriPermission" in t, "the grant is still persisted")
        assertTrue(
            "FLAG_GRANT_PERSISTABLE_URI_PERMISSION" !in t,
            "takePersistableUriPermission accepts only READ and WRITE; any other flag throws and the grant is lost",
        )
    }

    @Test
    fun the_android_repository_hides_the_label_of_a_folder_it_no_longer_uses() {
        val t = code("AndroidCalendarRepository.kt")
        assertTrue("activeLabel(treeUri, folderLabel)" in t, "activeFolderLabel() depends on the stored folder URI")
    }
}
