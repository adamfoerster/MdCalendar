package com.adamfoerster.mdcalendar.core.data.storage

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import com.adamfoerster.mdcalendar.core.domain.Today
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

/** A kill right after a row goes must not leave the cache showing the text from before the edit. */
@OptIn(ExperimentalCoroutinesApi::class)
class CacheOrderTest {

    @Test
    fun the_cache_of_an_edited_note_is_saved_before_its_row_goes() = runTest {
        val files = FakeVaultFiles().apply { put(notePath("ev-1", "dentist"), noteText("Dentist")) }
        val cache = MemoryCacheStore()
        val rows = MemoryOutboxStore()
        val cachedWhenRowWent = mutableListOf<Boolean>()
        val watched = object : OutboxStore by rows {
            override fun delete(name: String) {
                cachedWhenRowWent += cache.text.orEmpty().contains("Edited place")
                rows.delete(name)
            }
        }
        val repo = MarkdownCalendarRepository(
            files, cache, VaultOutbox(watched), Today { LocalDate(2026, 12, 29) }, backgroundScope, 1.seconds,
        )
        repo.saveEvent(repo.listEvents().single().copy(location = "Edited place"))
        after(1_000)
        assertEquals(listOf(true), cachedWhenRowWent)
    }
}
