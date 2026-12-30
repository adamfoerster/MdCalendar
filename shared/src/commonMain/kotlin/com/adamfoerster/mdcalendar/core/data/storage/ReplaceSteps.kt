package com.adamfoerster.mdcalendar.core.data.storage

/** `name~n.md`: what a write uses while `name` is taken. */
internal fun numberedName(name: String, n: Int): String = "${name.removeSuffix(".md")}~$n.md"

internal fun isNumberedCopy(candidate: String, name: String): Boolean {
    val start = name.removeSuffix(".md") + "~"
    if (!candidate.startsWith(start) || !candidate.endsWith(".md")) return false
    val number = candidate.substring(start.length, candidate.length - ".md".length)
    return number.isNotEmpty() && number.all { it.isDigit() }
}

/** The single steps of a folder that cannot rename over an existing name (SAF). Each may throw. */
internal interface StepFolder<F> {
    fun find(name: String): F?
    /** A new empty file called exactly [name]. */
    fun create(name: String): F
    fun writeText(file: F, text: String)
    fun delete(file: F): Boolean
    /** Null when refused. */
    fun rename(file: F, name: String): F?
}

/**
 * Writes [text] as [name], or as `name~n.md` when it is taken. With [replace] the file called [name] goes, once the new
 * content is on disk, and the new one takes its name; if the rename is refused it stays as `name~n.md`.
 */
internal fun <F> StepFolder<F>.put(name: String, text: String, replace: Boolean): F {
    var free = name
    var i = 1
    while (find(free) != null) free = numberedName(name, i++)
    val old = if (replace) find(name) else null
    val created = create(free)
    try {
        writeText(created, text)
    } catch (e: Exception) {
        runCatching { delete(created) }
        throw e
    }
    if (old == null) return created
    // The new content is on disk: now the old one can go. If it will not, the new one goes instead, so nothing piles up.
    if (!runCatching { delete(old) }.getOrDefault(false)) {
        runCatching { delete(created) }
        error("Could not replace $name")
    }
    return runCatching { rename(created, name) }.getOrNull() ?: created
}
