package com.adamfoerster.mdcalendar.core.data.storage

/** The disposable cache of what was read from the vault, as one text. */
interface CacheStore {
    fun read(): String?
    fun write(text: String)
}

/** The private folder of the write queue, one entry per row. It is never dropped with the cache. */
interface OutboxStore {
    fun names(): List<String>
    fun read(name: String): String?
    fun write(name: String, text: String)
    fun delete(name: String)
}
