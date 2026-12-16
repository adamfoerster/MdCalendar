package com.adamfoerster.mdcalendar.core.data.markdown

import com.adamfoerster.mdcalendar.core.domain.EventCategory

/** A note split into its YAML frontmatter lines (null when it has none) and the body lines after it. */
internal class SplitNote(val frontmatter: List<String>?, val body: List<String>)

internal object Frontmatter {
    private const val FENCE = "---"
    private val keyLine = Regex("""^([A-Za-z0-9_][A-Za-z0-9_\- ]*?)\s*:(.*)$""")

    fun split(content: String): SplitNote {
        val lines = content.removePrefix("﻿").split("\n").map { it.trimEnd('\r') }
        if (lines.firstOrNull()?.trimEnd() != FENCE) return SplitNote(null, lines)
        val close = (1 until lines.size).firstOrNull { lines[it].trimEnd() == FENCE }
            ?: return SplitNote(null, lines)
        return SplitNote(lines.subList(1, close), lines.subList(close + 1, lines.size))
    }

    /** Top-level key lines start a block; indented, `- ` and blank lines continue the previous one. */
    fun blocks(lines: List<String>): List<List<String>> {
        val out = mutableListOf<MutableList<String>>()
        for (line in lines) {
            val continues = out.isNotEmpty() && (line.isBlank() || line.first().isWhitespace() || line.startsWith("- "))
            if (continues) out.last() += line else out += mutableListOf(line)
        }
        return out
    }

    /** Lower-cased key of a block's first line, or null for comments and other lines. */
    fun keyOf(line: String): String? = keyLine.find(line)?.groupValues?.get(1)?.trim()?.lowercase()

    fun rawValue(line: String): String = keyLine.find(line)?.groupValues?.get(2).orEmpty().trim()

    fun unquote(raw: String): String {
        val v = raw.trim()
        if (v.length >= 2 && v.first() == '"' && v.last() == '"') {
            val sb = StringBuilder()
            var i = 1
            while (i < v.length - 1) {
                val c = v[i]
                if (c == '\\' && i + 1 < v.length - 1 && (v[i + 1] == '"' || v[i + 1] == '\\')) {
                    sb.append(v[i + 1]); i += 2
                } else { sb.append(c); i++ }
            }
            return sb.toString()
        }
        if (v.length >= 2 && v.first() == '\'' && v.last() == '\'') return v.substring(1, v.length - 1).replace("''", "'")
        return v
    }

    fun quote(value: String): String =
        "\"" + value.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ').replace("\\", "\\\\").replace("\"", "\\\"") + "\""
}

internal object CategoryKeys {
    fun key(c: EventCategory): String = c.name.lowercase()

    private val aliases = mapOf(
        "work" to EventCategory.WORK, "trabalho" to EventCategory.WORK, "trabajo" to EventCategory.WORK,
        "family" to EventCategory.FAMILY, "familia" to EventCategory.FAMILY, "família" to EventCategory.FAMILY,
        "study" to EventCategory.STUDY, "estudo" to EventCategory.STUDY, "estudio" to EventCategory.STUDY,
        "personal" to EventCategory.PERSONAL, "pessoal" to EventCategory.PERSONAL,
    )

    fun parse(value: String): EventCategory? = aliases[value.trim().lowercase()]
}
