/*
 * Copyright (C) 2026 Daniel Collingwood
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.github.danzuep.usfmbible.reading.detail

import io.github.danzuep.usfmbible.core.Highlight
import io.github.danzuep.usfmbible.core.VerseIndex
import io.github.danzuep.usfmbible.reading.VerseDetailViewData
import kotlin.test.Test
import kotlin.test.assertEquals

class VerseDetailPagerAdapterTest {
    private fun verseDetail(
        downloadedTranslationCount: Int = 1,
        note: String = "",
        footnotes: List<String> = emptyList(),
        crossReferences: List<String> = emptyList()
    ) = VerseDetailViewData(
        verseIndex = VerseIndex(0, 0, 0), verseTextItems = emptyList(),
        bookmarked = false, highlightColor = Highlight.COLOR_NONE, note = note,
        footnotes = footnotes, crossReferences = crossReferences,
        downloadedTranslationCount = downloadedTranslationCount
    )

    @Test
    fun `test_visibleVersePages_with_a_single_translation_and_no_paratext`() {
        assertEquals(
            listOf(VerseDetailPagerAdapter.PAGE_NOTE),
            visibleVersePages(verseDetail(downloadedTranslationCount = 1))
        )
    }

    @Test
    fun `test_visibleVersePages_with_parallel_translations_and_paratext`() {
        assertEquals(
            listOf(VerseDetailPagerAdapter.PAGE_NOTE, VerseDetailPagerAdapter.PAGE_VERSES, VerseDetailPagerAdapter.PAGE_PARATEXT),
            visibleVersePages(verseDetail(downloadedTranslationCount = 2, footnotes = listOf("a note")))
        )
    }

    @Test
    fun `test_defaultVersePage_selects_paratext_when_note_is_empty`() {
        assertEquals(
            VerseDetailPagerAdapter.PAGE_PARATEXT,
            defaultVersePage(verseDetail(crossReferences = listOf("1:1 Gen 1:1")))
        )
    }

    @Test
    fun `test_defaultVersePage_selects_notes_when_note_is_not_empty`() {
        assertEquals(
            VerseDetailPagerAdapter.PAGE_NOTE,
            defaultVersePage(verseDetail(note = "just a note", footnotes = listOf("a note")))
        )
    }

    @Test
    fun `test_defaultVersePage_selects_notes_when_there_is_no_paratext`() {
        assertEquals(VerseDetailPagerAdapter.PAGE_NOTE, defaultVersePage(verseDetail()))
    }
}
