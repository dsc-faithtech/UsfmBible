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

package io.github.danzuep.usfmbible.reading.verse

import android.text.Spanned
import android.text.style.ImageSpan
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.danzuep.usfmbible.core.Bookmark
import io.github.danzuep.usfmbible.core.RUBY_MARK
import io.github.danzuep.usfmbible.core.RUBY_SEPARATOR
import io.github.danzuep.usfmbible.core.Verse
import io.github.danzuep.usfmbible.core.VerseIndex
import io.github.danzuep.usfmbible.reading.VerseUpdate
import io.github.danzuep.usfmbible.tests.BaseUnitTest
import org.junit.runner.RunWith
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class ParagraphItemTest : BaseUnitTest() {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private val verses = (0..3).map { Verse(VerseIndex(57, 0, it), Verse.Text("T", "Verse $it"), emptyList()) }

    private fun paragraph(bookmarks: List<Bookmark> = emptyList()) =
            verses.toParagraphItems(context, bookmarks, emptyList(), emptyList()).single() as ParagraphItem

    private fun bookmarkCount(item: ParagraphItem): Int {
        val text = item.textForDisplay() as Spanned
        return text.getSpans(0, text.length, LabelWithIconSpan::class.java).size
    }

    private fun noteCount(item: ParagraphItem): Int {
        val text = item.textForDisplay() as Spanned
        return text.getSpans(0, text.length, ImageSpan::class.java).size
    }

    @Test
    fun `verse_starts_identify_the_rendered_segment_within_a_paragraph`() {
        val item = paragraph()
        val text = item.textForDisplay().toString()
        val offset = item.verseStart(verses[2].verseIndex)!!
        assertEquals(verses[2], item.verseAt(offset))
        assertTrue(text.substring(offset).contains("Verse 2"))
        assertEquals(null, item.verseStart(VerseIndex(57, 0, 9)))
        assertEquals(null, item.verseEnd(VerseIndex(57, 0, 9)))
        assertTrue(item.verseEnd(verses[2].verseIndex)!! > offset)
    }

    @Test
    fun `following_a_verse_scrolls_only_enough_to_reveal_its_full_extent`() {
        assertEquals(0, verseRevealScroll(30, 50, 20, 200))
        assertEquals(-10, verseRevealScroll(10, 30, 20, 200))
        assertEquals(0, verseRevealScroll(150, 200, 20, 200))
        assertEquals(10, verseRevealScroll(190, 210, 20, 200))
        assertEquals(20, verseRevealScroll(150, 220, 20, 200))
    }

    @Test
    fun `a_verse_taller_than_the_viewport_is_pinned_to_the_top_without_repeated_scrolling`() {
        assertEquals(80, verseRevealScroll(100, 400, 20, 150))
        assertEquals(0, verseRevealScroll(20, 320, 20, 150))
        assertEquals(-30, verseRevealScroll(-10, 290, 20, 150))
    }

    @Test
    fun `the_last_verse_of_a_book_aligns_the_content_end_with_the_viewport`() {
        assertEquals(30, verseRevealScroll(170, 190, 20, 200, contentBottom = 230))
        assertEquals(0, verseRevealScroll(140, 160, 20, 200, contentBottom = 200))
        assertEquals(80, verseRevealScroll(100, 400, 20, 150, contentBottom = 500))
    }

    @Test
    fun `reader_bottom_inset_includes_clipped_window_area_and_overlays`() {
        assertEquals(64, readerBottomInset(88, 616, 640))
        assertEquals(64, readerBottomInset(88, 616, 640, overlayInset = 32))
        assertEquals(96, readerBottomInset(88, 616, 640, overlayInset = 96))
        assertEquals(0, readerBottomInset(88, 616, 704))
    }

    @Test
    fun `test_bookmark_is_added_and_removed_live`() {
        val item = paragraph()
        assertEquals(0, bookmarkCount(item))

        item.update(VerseUpdate(VerseIndex(57, 0, 2), VerseUpdate.BOOKMARK_ADDED))
        assertEquals(1, bookmarkCount(item))

        item.update(VerseUpdate(VerseIndex(57, 0, 2), VerseUpdate.BOOKMARK_REMOVED))
        assertEquals(0, bookmarkCount(item))
    }

    @Test
    fun `test_bookmark_renders_for_saved_state_when_chapter_is_loaded`() {
        assertEquals(1, bookmarkCount(paragraph(listOf(Bookmark(VerseIndex(57, 0, 2), 0L)))))
    }

    @Test
    fun `test_note_icon_is_an_end_of_verse_image_span_but_the_bookmark_is_not`() {
        val item = paragraph(listOf(Bookmark(VerseIndex(57, 0, 2), 0L)))
        assertEquals(0, noteCount(item))
        item.update(VerseUpdate(VerseIndex(57, 0, 2), VerseUpdate.NOTE_ADDED))
        assertEquals(1, noteCount(item))
    }

    @Test
    fun `test_ruby_is_drawn_above_its_base_only_when_enabled`() {
        val rubyVerses = listOf(Verse(VerseIndex(57, 0, 0), Verse.Text("T", "A ${RUBY_MARK}神${RUBY_SEPARATOR}かみ${RUBY_MARK} B"), emptyList()))
        val item = rubyVerses.toParagraphItems(context, emptyList(), emptyList(), emptyList()).single() as ParagraphItem

        val on = item.textForDisplay(rubyOn = true) as Spanned
        assertEquals(1, on.getSpans(0, on.length, RubySpan::class.java).size)
        assertTrue(on.endsWith("A 神 B"))

        val off = item.textForDisplay(rubyOn = false) as Spanned
        assertEquals(0, off.getSpans(0, off.length, RubySpan::class.java).size)
        assertTrue(off.endsWith("A 神 B"))
    }
}
