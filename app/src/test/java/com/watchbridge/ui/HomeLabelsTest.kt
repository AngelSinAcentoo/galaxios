package com.watchbridge.ui

import com.watchbridge.ui.screens.callLabel
import com.watchbridge.ui.screens.mediaDetail
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeLabelsTest {
    private val format = { number: String -> "<$number>" }

    @Test
    fun aNamedCallKeepsItsName() {
        assertEquals("Ana López", callLabel("Ana López", "+525500000000", format))
        // A name with digits that isn't the number stays a name
        assertEquals("Oficina 2", callLabel("Oficina 2", "+525500000000", format))
    }

    @Test
    fun aCallWithoutANameShowsTheNumberFormatted() {
        assertEquals("<+525500000000>", callLabel("", "+525500000000", format))
        // The phonebook copied the number into the name
        assertEquals("<+525500000000>", callLabel("+525500000000", "+525500000000", format))
        assertEquals("<+525500000000>", callLabel("525500000000", "+525500000000", format))
    }

    @Test
    fun mediaSaysWhenNothingPlays() {
        assertEquals("Not playing", mediaDetail("", "", "Music", isPlaying = false))
        assertEquals("Paused", mediaDetail("Song", "Artist", "Music", isPlaying = false))
        assertEquals("Artist", mediaDetail("Song", "Artist", "Music", isPlaying = true))
        assertEquals("Music", mediaDetail("Song", "", "Music", isPlaying = true))
    }
}
