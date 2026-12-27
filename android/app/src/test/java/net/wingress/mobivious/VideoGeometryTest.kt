package net.wingress.mobivious

import net.wingress.mobivious.player.VideoGeometry
import org.junit.Assert.*
import org.junit.Test
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import net.wingress.mobivious.player.VideoZoom

class VideoGeometryTest {
    @Test fun pinchKeepsFocusClampsPanAndResetsAtFit() {
        val viewport = Size(400f, 200f)
        val zoom = VideoZoom().transform(viewport, 2f, Offset(300f, 100f), 2f, Offset.Zero)
        assertEquals(Offset(-100f, 0f), zoom.translation(viewport, 2f))
        val moved = zoom.transform(viewport, 2f, Offset.Zero, 1f, Offset(600f, -300f))
        assertEquals(Offset(200f, -100f), moved.translation(viewport, 2f))
        val rotated = moved.translation(Size(200f, 400f), 2f)
        assertEquals(100f, rotated.x, .001f)
        assertEquals(0f, rotated.y, .001f)
        assertEquals(8f, moved.transform(viewport, 2f, Offset.Zero, 10f, Offset.Zero).scale, 0f)
        assertEquals(VideoZoom(), moved.transform(viewport, 2f, Offset.Zero, .1f, Offset.Zero))
    }

    @Test fun watchResizingInterpolatesFittedHeightsAndLeavesSmallerVideosAlone() {
        val portrait = VideoGeometry("portrait", 1080, 1920)
        assertEquals(490f, portrait.embeddedHeight(400f, 700f, false, 0f), .01f)
        assertEquals(385f, portrait.embeddedHeight(400f, 700f, false, .5f), .01f)
        assertEquals(280f, portrait.embeddedHeight(400f, 700f, false, 1f), .01f)
        assertEquals(340f, VideoGeometry("square", 500, 500).embeddedHeight(400f, 700f, false, .5f), .01f)
        for (geometry in listOf(VideoGeometry("wide", 1920, 1080), VideoGeometry(), VideoGeometry("invalid", 800, 0))) {
            for (progress in listOf(0f, .25f, .5f, 1f)) assertEquals(225f, geometry.embeddedHeight(400f, 700f, false, progress), .01f)
        }
        // A landscape video can still need resizing in a short window.
        assertEquals(165f, VideoGeometry("wide", 1920, 1080).embeddedHeight(400f, 300f, false, .5f), .01f)
    }
    @Test fun commentsOverrideResizingAndProgressStaysWithinBounds() {
        val portrait = VideoGeometry("portrait", 1080, 1920)
        for (progress in listOf(0f, .5f, 1f)) assertEquals(280f, portrait.embeddedHeight(400f, 700f, true, progress), .01f)
        assertEquals(490f, portrait.embeddedHeight(400f, 700f, false, -1f), .01f)
        assertEquals(280f, portrait.embeddedHeight(400f, 700f, false, 2f), .01f)
        assertEquals(490f, portrait.embeddedHeight(400f, 700f, false, Float.NaN), .01f)
        assertEquals(0f, portrait.embeddedHeight(400f, 0f, false, .5f), .01f)
    }
    @Test fun portraitVideosUseMoreWatchSpaceAndRespectCommentsCap() {
        val portrait = VideoGeometry("short", 1080, 1920)
        assertEquals(490f, portrait.embeddedHeight(400f, 700f, false), .01f)
        assertEquals(280f, portrait.embeddedHeight(400f, 700f, true), .01f)
        assertEquals(225f, VideoGeometry("wide", 1920, 1080).embeddedHeight(400f, 700f, false), .01f)
        assertEquals(1, portrait.orientation)
    }
    @Test fun squareAnamorphicUnknownAndInvalidDimensionsRemainUsable() {
        assertEquals(0, VideoGeometry("square", 800, 800).orientation)
        assertEquals(16f / 9f, VideoGeometry("anamorphic", 720, 576, 64f / 45f).layoutRatio, .001f)
        for (geometry in listOf(VideoGeometry(), VideoGeometry("zero", 800, 0), VideoGeometry("nan", 800, 800, Float.NaN))) {
            assertNull(geometry.ratio); assertEquals(16f / 9f, geometry.layoutRatio, .001f); assertEquals(0, geometry.orientation)
        }
        assertEquals(-1, VideoGeometry("wide", 2560, 1080).orientation)
    }
    @Test fun pipUsesTheActualRatioWithinPlatformLimits() {
        assertEquals(9f / 16f, VideoGeometry("short", 1080, 1920).pipRatio, .0001f)
        assertEquals(1f, VideoGeometry("square", 500, 500).pipRatio, .0001f)
        assertEquals(2.39f, VideoGeometry("extreme", 10000, 100).pipRatio, .0001f)
        assertEquals(1f / 2.39f, VideoGeometry("extreme", 100, 10000).pipRatio, .0001f)
        for (geometry in listOf(VideoGeometry("tall", 100, 10000), VideoGeometry("wide", 10000, 100), VideoGeometry("portrait", 9, 16), VideoGeometry("near-boundary", 41841, 100000))) {
            val (n, d) = geometry.pipFraction
            val ratio = n.toDouble() / d
            assertTrue(ratio >= 1.0 / 2.39 && ratio <= 2.39)
            assertEquals(geometry.pipRatio.toDouble(), ratio, .00001)
        }
    }
}
