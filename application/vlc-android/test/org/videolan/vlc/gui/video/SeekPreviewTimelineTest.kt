package org.videolan.vlc.gui.video

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
class SeekPreviewTimelineTest {

    @Test
    fun bucketForGroupsTimesIntoOneSecondSlots() {
        assertEquals(0L, SeekPreviewTimeline.bucketFor(0))
        assertEquals(0L, SeekPreviewTimeline.bucketFor(999))
        assertEquals(1L, SeekPreviewTimeline.bucketFor(1_000))
        assertEquals(12L, SeekPreviewTimeline.bucketFor(12_999))
    }

    @Test
    fun bucketForClampsNegativeTimes() {
        assertEquals(0L, SeekPreviewTimeline.bucketFor(-1))
        assertEquals(0L, SeekPreviewTimeline.bucketFor(-60_000))
    }

    @Test
    fun fractionForHandlesUnknownLength() {
        assertEquals(0f, SeekPreviewTimeline.fractionFor(500, 0), 0f)
        assertEquals(0f, SeekPreviewTimeline.fractionFor(500, -1), 0f)
    }

    @Test
    fun fractionForIsTheThumbPosition() {
        assertEquals(0f, SeekPreviewTimeline.fractionFor(0, 1_000), 0f)
        assertEquals(0.5f, SeekPreviewTimeline.fractionFor(500, 1_000), 0f)
        assertEquals(1f, SeekPreviewTimeline.fractionFor(1_000, 1_000), 0f)
    }

    @Test
    fun fractionForStaysWithinTheBar() {
        assertEquals(0f, SeekPreviewTimeline.fractionFor(-10, 1_000), 0f)
        assertEquals(1f, SeekPreviewTimeline.fractionFor(2_000, 1_000), 0f)
    }

    @Test
    fun translationCentresThePreviewOnTheThumb() {
        assertEquals(350f, SeekPreviewTimeline.translationXFor(450f, 200, 1_000), 0f)
    }

    @Test
    fun translationKeepsThePreviewInsideTheScreen() {
        // Thumb near the left edge: the card cannot start before x = 0.
        assertEquals(0f, SeekPreviewTimeline.translationXFor(20f, 200, 1_000), 0f)
        // Thumb near the right edge: the card cannot end past the container.
        assertEquals(800f, SeekPreviewTimeline.translationXFor(990f, 200, 1_000), 0f)
    }

    @Test
    fun translationHandlesPreviewWiderThanTheScreen() {
        assertEquals(0f, SeekPreviewTimeline.translationXFor(100f, 500, 400), 0f)
    }
}
