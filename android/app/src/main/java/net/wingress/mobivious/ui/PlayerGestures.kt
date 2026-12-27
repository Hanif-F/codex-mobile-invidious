package net.wingress.mobivious.ui

import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.unit.toSize
import net.wingress.mobivious.player.VideoZoom
import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlin.math.abs

internal class VideoZoomSession {
    var zoom by mutableStateOf(VideoZoom())
}

internal enum class PlayerPresentation { CLOSED, MINI, WATCH, FULLSCREEN }
internal enum class PlayerDragAxis { VERTICAL, HORIZONTAL }

@Composable
internal fun rememberPlayerTouchExploration(): Boolean {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager }
    var exploring by remember(manager) { mutableStateOf(manager.isTouchExplorationEnabled) }
    DisposableEffect(manager) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { exploring = it }
        manager.addTouchExplorationStateChangeListener(listener)
        onDispose { manager.removeTouchExplorationStateChangeListener(listener) }
    }
    return exploring
}

/** Distances and velocity are expressed in dp and dp/second, independently of display density. */
internal object PlayerGestureRules {
    fun acceptsStart(mode: PlayerPresentation, y: Float, fullscreenTopEdge: Float): Boolean =
        mode != PlayerPresentation.FULLSCREEN || y >= fullscreenTopEdge

    fun axis(mode: PlayerPresentation, displacement: Offset): PlayerDragAxis? = when {
        abs(displacement.y) >= abs(displacement.x) -> when {
            mode == PlayerPresentation.MINI && displacement.y < 0 -> PlayerDragAxis.VERTICAL
            mode in listOf(PlayerPresentation.WATCH, PlayerPresentation.FULLSCREEN) && displacement.y > 0 -> PlayerDragAxis.VERTICAL
            else -> null
        }
        mode == PlayerPresentation.MINI -> PlayerDragAxis.HORIZONTAL
        else -> null
    }

    fun target(mode: PlayerPresentation, axis: PlayerDragAxis): PlayerPresentation = when {
        axis == PlayerDragAxis.HORIZONTAL -> PlayerPresentation.CLOSED
        mode == PlayerPresentation.WATCH -> PlayerPresentation.MINI
        else -> PlayerPresentation.WATCH
    }

    fun completes(mode: PlayerPresentation, axis: PlayerDragAxis, distance: Float, velocity: Float, width: Float): Boolean {
        if (mode == PlayerPresentation.FULLSCREEN) return axis == PlayerDragAxis.VERTICAL && distance >= 120f
        val direction = if (axis == PlayerDragAxis.HORIZONTAL) if (distance < 0) -1 else 1
            else if (mode == PlayerPresentation.MINI) -1 else 1
        val directedDistance = distance * direction
        val threshold = if (axis == PlayerDragAxis.HORIZONTAL) width * .35f else 64f
        return directedDistance >= threshold || directedDistance >= 24f && velocity * direction >= 1_000f
    }
}

internal interface PlayerDragHandler {
    fun start(axis: PlayerDragAxis)
    fun move(displacement: Offset)
    fun end(velocity: Offset)
    fun cancel(immediate: Boolean = false)
}

/** Immersive drags pan in either axis and never fall through to seek or minimize. */
internal suspend fun AwaitPointerEventScope.viewingGesture(down: PointerInputChange, pan: (Float, Float) -> Unit,
    claim: () -> Unit): PointerInputChange? {
    var previous = down.position
    var dragging = false
    while (true) {
        val event = awaitPointerEvent()
        if (event.changes.any { it.id != down.id && it.pressed }) return null
        val change = event.changes.firstOrNull { it.id == down.id } ?: return null
        if (change.isConsumed) return null
        if (!dragging && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
            dragging = true; claim()
        }
        if (dragging) {
            val delta = change.position - previous
            pan(-delta.x * 180 / size.width.coerceAtLeast(1), delta.y * 90 / size.height.coerceAtLeast(1))
            change.consume()
        }
        previous = change.position
        if (!change.pressed) {
            if (dragging || change.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis) return null
            change.consume(); return change
        }
    }
}

/** Returns an up only for a tap. A claimed drag never falls through to a tap or double-tap. */
internal suspend fun AwaitPointerEventScope.playerGesture(
    down: PointerInputChange,
    mode: PlayerPresentation,
    drag: PlayerDragHandler?,
    position: (Offset) -> Offset = { it },
    fullscreenTopEdge: Float = 0f,
    session: VideoZoomSession? = null,
    ratio: Float = 1f,
    claim: () -> Unit = {},
): PointerInputChange? {
    val start = position(down.position)
    // Leave the entire top-edge gesture unconsumed so Android can reveal its bars.
    if (!PlayerGestureRules.acceptsStart(mode, start.y, fullscreenTopEdge)) return null
    val velocity = VelocityTracker().apply { addPosition(down.uptimeMillis, start) }
    var axis: PlayerDragAxis? = null
    var finished = false
    var panning = false
    try {
        while (true) {
            val event = awaitPointerEvent()
            if (event.changes.any { it.id != down.id && it.pressed }) {
                if (session == null) return null
                if (axis != null) {
                    drag?.cancel(immediate = true)
                    finished = true
                }
                claim()
                var pinch = event
                while (true) {
                    if (pinch.changes.any { it.isConsumed }) return null
                    if (pinch.changes.count { it.pressed && it.previousPressed } >= 2) {
                        session.zoom = session.zoom.transform(size.toSize(), ratio,
                            pinch.calculateCentroid(useCurrent = false), pinch.calculateZoom(), pinch.calculatePan())
                    }
                    pinch.changes.forEach { it.consume() }
                    if (pinch.changes.none { it.pressed }) return null
                    pinch = awaitPointerEvent()
                }
            }
            val change = event.changes.firstOrNull { it.id == down.id } ?: return null
            if (change.isConsumed) return null
            val point = position(change.position)
            velocity.addPosition(change.uptimeMillis, point)
            val displacement = point - start
            if (session != null && session.zoom.scale > 1f &&
                (panning || displacement.getDistance() > viewConfiguration.touchSlop)) {
                if (!panning) claim()
                val delta = if (panning) change.positionChange() else displacement
                panning = true
                session.zoom = session.zoom.transform(size.toSize(), ratio, Offset.Zero, 1f, delta)
                change.consume()
                if (!change.pressed) return null
                continue
            }
            if (!change.pressed) {
                if (axis != null) {
                    change.consume()
                    drag?.move(displacement)
                    val speed = velocity.calculateVelocity()
                    drag?.end(Offset(speed.x, speed.y))
                    finished = true
                    return null
                }
                if (displacement.getDistance() > viewConfiguration.touchSlop ||
                    change.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis) return null
                change.consume()
                return change
            }
            if (axis == null && displacement.getDistance() > viewConfiguration.touchSlop) {
                if (drag == null) return null
                axis = PlayerGestureRules.axis(mode, displacement) ?: return null
                claim()
                drag.start(axis)
            }
            if (axis != null) {
                if (change.positionChange() != Offset.Zero) change.consume()
                drag?.move(displacement)
            }
        }
    } finally {
        if (axis != null && !finished) drag?.cancel()
    }
}
