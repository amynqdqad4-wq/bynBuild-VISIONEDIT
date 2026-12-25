package com.visionedit.pro

import org.junit.Assert.assertEquals
import org.junit.Test

class TimelineTest {
    private val clips = listOf(Clip("a", "video/mp4", 1000, 5000), Clip("b", "image/png", 0, 3000))

    @Test fun splitKeepsSourceRange() {
        val result = Timeline.split(clips, 0, 1500)
        assertEquals(3, result.size)
        assertEquals(2500L, result[0].endMs)
        assertEquals(2500L, result[1].startMs)
        assertEquals(5000L, result[1].endMs)
    }

    @Test fun trimAndInvalidEdits() {
        assertEquals(2000L, Timeline.trimStart(clips, 0, 1000)[0].startMs)
        assertEquals(clips, Timeline.split(clips, 0, 50))
        assertEquals(clips, Timeline.move(clips, 0, -1))
    }

    @Test fun moveAndDelete() {
        assertEquals("b", Timeline.move(clips, 1, 0)[0].uri)
        assertEquals(1, Timeline.delete(clips, 0).size)
    }
}
