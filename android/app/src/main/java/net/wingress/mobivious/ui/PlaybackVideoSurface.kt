package net.wingress.mobivious.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.ui.geometry.Offset
import net.wingress.mobivious.R
import android.widget.TextView
import android.graphics.Color as AndroidColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.ui.PlayerView
import androidx.media3.ui.AspectRatioFrameLayout
import net.wingress.mobivious.data.CaptionAppearance

internal val PlaybackState.videoEnabled: Boolean
    get() = C.TRACK_TYPE_VIDEO !in selection?.disabledTrackTypes.orEmpty()

internal fun PlaybackState.keepVideoScreenOn(visible: Boolean): Boolean =
    visible && videoEnabled && mediaId.isNotBlank() && details?.video?.id == mediaId &&
        playWhenReady && error == null &&
        (playerState == Player.STATE_READY || playerState == Player.STATE_BUFFERING)

/** Native captions and loading/error views follow the same unbacked-content policy. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun PlayerView.removeBlackUiBackgrounds() {
    setShutterBackgroundColor(AndroidColor.BLACK)
    subtitleView?.applyCaptionAppearance(CaptionAppearance())
    findViewById<TextView>(androidx.media3.ui.R.id.exo_error_message)?.apply {
        setBackgroundColor(AndroidColor.TRANSPARENT)
        setShadowLayer(3f, 0f, 1f, AndroidColor.BLACK)
    }
}

/** Every visible player uses the service's controller; changing layouts only changes its surface. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
internal fun PlaybackVideoSurface(
    playback: PlaybackState, controller: MediaController?, modifier: Modifier,
    appearance: CaptionAppearance = CaptionAppearance(), scale: Float = 1f, translation: Offset = Offset.Zero,
) {
    // PiP stays STARTED even though the activity is no longer RESUMED.
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val keepAwake = controller != null && playback.keepVideoScreenOn(lifecycleState.isAtLeast(Lifecycle.State.STARTED))
    AndroidView(
        factory = { context ->
            val view = LayoutInflater.from(context).inflate(R.layout.clip_preview, android.widget.FrameLayout(context), false) as PlayerView
            view.apply {
                // Allow the texture to fill letterbox bars. The outer player clips at its viewport.
                clipChildren = false
                (videoSurfaceView?.parent as ViewGroup).clipChildren = false
                removeBlackUiBackgrounds()
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
            }
        },
        update = {
            it.videoSurfaceView?.apply {
                // The TextureView sits on the black player background, below native captions.
                alpha = 1f - playback.pictureDim
                scaleX = scale
                scaleY = scale
                translationX = translation.x
                translationY = translation.y
            }
            it.player = controller
            it.subtitleView?.applyCaptionAppearance(appearance)
            it.keepScreenOn = keepAwake
        },
        onRelease = {
            it.keepScreenOn = false
            // PlayerView clears only its own surface, preserving a newly attached player view.
            it.player = null
        },
        modifier = modifier,
    )
}
