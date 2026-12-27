package net.wingress.mobivious.player

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

/** Pan is a fraction of the enlarged picture, independent of the current player size. */
internal data class VideoZoom(val scale: Float = 1f, val pan: Offset = Offset.Zero) {
    fun translation(viewport: Size, ratio: Float): Offset {
        val picture = fitted(viewport, ratio)
        return bounded(Offset(pan.x * picture.width, pan.y * picture.height), picture, viewport)
    }

    fun transform(viewport: Size, ratio: Float, focus: Offset, factor: Float, delta: Offset): VideoZoom {
        if (viewport.isEmpty() || !factor.isFinite() || factor <= 0f) return this
        val next = VideoZoom((scale * factor).coerceIn(1f, 8f))
        if (next.scale == 1f) return next
        val picture = next.fitted(viewport, ratio)
        val anchor = focus - Offset(viewport.width / 2, viewport.height / 2)
        val target = anchor + (translation(viewport, ratio) - anchor) * (next.scale / scale) + delta
        val offset = bounded(target, picture, viewport)
        return next.copy(pan = Offset(offset.x / picture.width, offset.y / picture.height))
    }

    private fun fitted(viewport: Size, ratio: Float) = Size(
        minOf(viewport.width, viewport.height * ratio) * scale,
        minOf(viewport.height, viewport.width / ratio) * scale,
    )

    private fun bounded(offset: Offset, picture: Size, viewport: Size): Offset {
        val x = maxOf(0f, (picture.width - viewport.width) / 2)
        val y = maxOf(0f, (picture.height - viewport.height) / 2)
        return Offset(offset.x.coerceIn(-x, x), offset.y.coerceIn(-y, y))
    }
}

/** Geometry is bound to one media item; decoder dimensions already include rotation. */
data class VideoGeometry(val mediaId: String = "", val width: Int = 0, val height: Int = 0, val pixelRatio: Float = 1f) {
    val ratio: Float? get() = (width.toDouble() * pixelRatio / height).toFloat()
        .takeIf { width > 0 && height > 0 && pixelRatio.isFinite() && pixelRatio > 0 && it.isFinite() && it > 0 }
    val layoutRatio: Float get() = ratio ?: 16f / 9f
    val pipRatio: Float get() = layoutRatio.coerceIn(1f / 2.39f, 2.39f)
    val pipFraction: Pair<Int, Int> get() = when {
        pipRatio <= 1f / 2.39f -> 100 to 239
        pipRatio >= 2.39f -> 239 to 100
        else -> kotlin.math.round(pipRatio * 100000).toInt().coerceIn(41842, 239000) to 100000
    }
    fun embeddedHeight(width: Float, availableHeight: Float, comments: Boolean, resizeProgress: Float = 0f): Float {
        val natural = width.coerceAtLeast(0f) / layoutRatio
        val compact = minOf(natural, availableHeight.coerceAtLeast(0f) * .4f)
        if (comments) return compact
        val expanded = minOf(natural, availableHeight.coerceAtLeast(0f) * .7f)
        val progress = resizeProgress.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
        return expanded + (compact - expanded) * progress
    }
    val orientation: Int get() = ratio?.let {
        when { it < .99f -> 1; it > 1.01f -> -1; else -> 0 }
    } ?: 0
}
