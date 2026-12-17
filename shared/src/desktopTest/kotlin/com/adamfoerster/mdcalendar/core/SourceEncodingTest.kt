package com.adamfoerster.mdcalendar.core

import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * AC32 (the file half): every Kotlin source and the top-level docs must be strictly valid UTF-8 (no Latin-1 byte, no
 * truncated sequence, no BOM surprise). The in-memory half is `EncodingTest` in commonTest. Gradle runs this with the
 * working directory set to the `shared` module.
 */
class SourceEncodingTest {
    private val moduleDir: File = File(".").absoluteFile.normalize()

    /** Null when [bytes] is strictly valid UTF-8, else the reason. */
    private fun problem(bytes: ByteArray): String? = try {
        Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
        null
    } catch (e: CharacterCodingException) {
        e.toString()
    }

    @Test
    fun the_checker_rejects_latin_1_and_truncated_sequences_and_accepts_utf_8() {
        assertEquals(null, problem("Descrição, ¿qué? — ok".toByteArray(Charsets.UTF_8)))
        assertNotNull(problem("Descrição".toByteArray(Charsets.ISO_8859_1)), "Latin-1 bytes are not UTF-8")
        assertNotNull(problem(byteArrayOf(0x41, 0xC3.toByte())), "a lead byte with no continuation")
        assertNotNull(problem(byteArrayOf(0xC3.toByte(), 0x28)), "a bad continuation byte")
        assertNotNull(problem(byteArrayOf(0xFF.toByte())), "0xFF never occurs in UTF-8")
    }

    @Test
    fun every_kotlin_source_and_the_top_level_docs_are_valid_utf_8() {
        val src = File(moduleDir, "src")
        assertTrue(src.isDirectory, "run from the shared module: ${moduleDir.path}")
        val kotlin = src.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
        val docs = listOf("CHANGELOG.md", "README.md", "CLAUDE.md").map { File(moduleDir.parentFile, it) }
        docs.forEach { assertTrue(it.isFile, "${it.path} exists") }
        assertTrue(kotlin.size > 80, "the walk found the sources (${kotlin.size})")
        val bad = (kotlin + docs).mapNotNull { f -> problem(f.readBytes())?.let { "${f.path}: $it" } }
        assertEquals(emptyList(), bad, "not valid UTF-8")
    }
}
