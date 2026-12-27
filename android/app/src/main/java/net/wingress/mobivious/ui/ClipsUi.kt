package net.wingress.mobivious.ui

import net.wingress.mobivious.player.QueueRepeat
import net.wingress.mobivious.player.CodecAwareTrackSelector
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.*
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import coil.request.ImageRequest
import coil.size.Size as CoilSize
import kotlinx.coroutines.delay
import net.wingress.mobivious.data.*
import net.wingress.mobivious.player.sabr.*
import net.wingress.mobivious.R
import kotlin.math.abs
import kotlin.math.roundToLong

internal fun shareClip(context: Context, clip: Clip, title: String = clip.title, failure: () -> Unit) {
    runCatching { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, clip.permalink).putExtra(Intent.EXTRA_TITLE, title), "Share clip")) }.onFailure { failure() }
}
internal fun copyClip(context: Context, clip: Clip, vm: AppViewModel) {
    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Clip", clip.permalink))
    vm.message.value = "Clip link copied"
}
private fun clippedDate(clip: Clip): String = DisplayFormats.timestamp(clip.createdAt, dateOnly = true).takeIf(String::isNotBlank)?.let { "Clipped $it" }.orEmpty()

@Composable internal fun ClipCard(vm: AppViewModel, clip: Clip, play: () -> Unit) {
    val context = LocalContext.current
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val account by vm.account.collectAsStateWithLifecycle()
    val aiState by vm.aiFilter.state.collectAsStateWithLifecycle()
    val warning = vm.aiDecision(clip.video, AiPageGroup.OTHER, aiState).warning
    MediaListLayout(prefs.uiDensity == "compact", Modifier.fillMaxWidth().clickable(onClickLabel = "Open clip", onClick = play)
        .padding(horizontal = AppTokens.inset, vertical = 9.dp).testTag("clip-card-${clip.id}"),
        artwork = if (!prefs.thinMode || warning != null) ({ modifier -> BoxWithConstraints(modifier) {
          val imageHeight = if (warning == null) maxWidth * 9f / 16f else maxOf(maxWidth * 9f / 16f, 96.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale)
          Box(Modifier.fillMaxWidth().height(imageHeight).clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)) {
            ChannelSpoilerArtwork(vm, clip.video, Modifier.fillMaxSize(), play) { revealed ->
            if (warning != null && !revealed) AiThumbnail(warning, Modifier.fillMaxSize(), compact = true,
                bottomInset = with(androidx.compose.ui.platform.LocalDensity.current) { 12.sp.toDp() } + 16.dp)
            else InstanceImage(resolved(clip.server, clip.video.thumbnail), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            Row(Modifier.align(Alignment.BottomEnd).padding(5.dp)
                .padding(horizontal = 5.dp, vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                PlayerIcon(Icons.Default.ContentCut, null, size = 13.dp)
                Text(playerTime(clip.durationMs), color = Color.White, style = MaterialTheme.typography.labelSmall.copy(shadow = PlayerTextShadow))
            }
          }
        } }) else null) { modifier ->
        Row(modifier) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                DeArrowTitle(vm, clip.video, MaterialTheme.typography.titleSmall, maxLines = 2, originalTitle = clip.title, useDeArrow = false)
                Text("from ${clip.video.author.ifBlank { "Source video" }}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                VideoViewCountLine(clip.video, source = true)
                Text(listOf(clip.creator.takeIf(String::isNotBlank), clippedDate(clip).takeIf(String::isNotBlank),
                    playerTime(clip.durationMs).takeIf { prefs.thinMode }).filterNotNull().joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
            }
            OverflowMenu("Actions for clip ${maskedVideoTitle(vm, clip.video, clip.title)}", clip.id to account, Modifier.size(48.dp).testTag("clip-actions-${clip.id}")) { close ->
                ActionMenuItem("Share clip", Icons.Default.Share, onClick = { close(); shareClip(context, clip, vm.displayTitle(clip.video, clip.title)) { vm.message.value = "No app could share this clip." } })
                ActionMenuItem("Copy link", Icons.Default.ContentCopy, onClick = { close(); copyClip(context, clip, vm) })
                if (clip.owned(vm.api.context())) {
                    ActionMenuDivider()
                    ActionMenuItem("Delete clip", Icons.Default.Delete, destructive = true, onClick = { close(); vm.confirmDeleteClip(clip) })
                }
            }
        }
    }
}

@Composable internal fun ClipDetails(vm: AppViewModel, clip: Clip, close: () -> Unit, channel: (String) -> Unit) {
    val context = LocalContext.current
    val queue by vm.queue.collectAsStateWithLifecycle()
    val savedPrefs by vm.preferences.collectAsStateWithLifecycle()
    val prefs = queue.effective(savedPrefs)
    val details = queue.details?.takeIf { it.video.id == clip.video.id }
    val source = details?.video ?: clip.video
    WatchContent(Modifier.fillMaxWidth()) {
    Column(Modifier.fillMaxWidth().padding(20.dp).testTag("clip-details"), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape) {
                Icon(Icons.Default.ContentCut, null, Modifier.padding(9.dp).size(20.dp), MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Text("Clip", Modifier.weight(1f).padding(start = 12.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (clip.owned(vm.api.context())) AppInsetIconButton(onClick = { vm.confirmDeleteClip(clip) }, Modifier.testTag("clip-delete")) { Icon(Icons.Default.DeleteOutline, "Delete clip") }
            AppInsetIconButton(onClick = close) { Icon(Icons.Default.Close, "Close clip") }
        }
        if (clip.creator.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(36.dp)) {
                Box(contentAlignment = Alignment.Center) { Text(clip.creator.take(1).uppercase(), style = MaterialTheme.typography.titleMedium) }
            }
            Text(clip.creator, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.weight(1f))
            Text("Public", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            DeArrowTitle(vm, source, MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, originalTitle = clip.title, useDeArrow = false, playbackOccurrence = queue.currentKey)
            Text(listOf(clippedDate(clip), "${ClipRules.timestamp(clip.startMs)} – ${ClipRules.timestamp(clip.endMs)}").filter(String::isNotBlank).joinToString(" · "),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            LibraryActionButton("Share clip", Modifier.testTag("clip-share"), Icons.Default.Share, prominent = true) { shareClip(context, clip, vm.displayTitle(clip.video, clip.title)) { vm.message.value = "No app could share this clip." } }
            LibraryActionButton("Copy link", icon = Icons.Default.Link) { copyClip(context, clip, vm) }
            LibraryActionButton(if (queue.repeat == QueueRepeat.ONE) "Loop on" else "Loop off",
                Modifier.testTag("clip-loop").semantics { selected = queue.repeat == QueueRepeat.ONE }, Icons.Default.Repeat,
                prominent = queue.repeat == QueueRepeat.ONE) { vm.repeatQueue(if (queue.repeat == QueueRepeat.ONE) QueueRepeat.OFF else QueueRepeat.ONE) }
        }
        HorizontalDivider()
        Text("Watch full video", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Card(onClick = vm::watchFullClip, modifier = Modifier.fillMaxWidth().testTag("clip-full-video"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(128.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp))) {
                    ChannelSpoilerArtwork(vm, source, Modifier.fillMaxSize(), vm::watchFullClip) {
                    InstanceImage(resolved(clip.server, source.thumbnail), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                    DisplayFormats.duration(source.duration).takeIf(String::isNotBlank)?.let { Text(it, Modifier.align(Alignment.BottomEnd).padding(7.dp), color = Color.White, style = MaterialTheme.typography.labelSmall.copy(shadow = PlayerTextShadow)) }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    DeArrowTitle(vm, source, MaterialTheme.typography.titleSmall, maxLines = 2)
                    Text(source.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    VideoViewCountLine(source, source = true)
                    Text("Continue from this moment", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        if (ContentVisibility.validChannel(source.channelId)) CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.primary) {
            ChannelAuthor(clip.server, source.authorAvatar.ifBlank { clip.video.authorAvatar.takeIf { source.channelId == clip.video.channelId }.orEmpty() },
                source.author.ifBlank { "View channel" }, Avatars.show(prefs.thinMode, source.channelId), size = 32.dp,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 12.dp).testTag("clip-channel"),
                tag = "clip-channel-avatar", onClick = { channel(source.channelId) })
        }
    }
    }
}

@Composable internal fun ClipDialogs(vm: AppViewModel) {
    val resolution by vm.clipResolution.collectAsStateWithLifecycle()
    val deletion by vm.clipDelete.collectAsStateWithLifecycle()
    val busy by vm.clipDeleteBusy.collectAsStateWithLifecycle()
    val error by vm.clipDeleteError.collectAsStateWithLifecycle()
    val context = LocalContext.current
    if (resolution.link != null) AlertDialog(tonalElevation=3.dp,onDismissRequest = vm::dismissClipResolution,  icon = { Icon(Icons.Default.ContentCut, null) },
        title = { Text(if (resolution.foreign) "Clip from another instance" else if (resolution.loading) "Opening clip" else "Clip unavailable") },
        text = { if (resolution.loading) CircularProgressIndicator() else Text(if (resolution.foreign) "This clip belongs to ${resolution.link!!.server}. Open it there to watch it." else resolution.error.orEmpty()) },
        confirmButton = { if (!resolution.loading) TextButton(onClick = {
            if (resolution.foreign) { val url = resolution.link!!.url; vm.dismissClipResolution(); openExternalContent(context, url) { vm.message.value = "No app could open this clip." } }
            else vm.openClipLink(resolution.link!!)
        }) { Text(if (resolution.foreign) "Open in browser" else "Retry") } },
        dismissButton = { TextButton(onClick = vm::dismissClipResolution) { Text("Close") } })
    deletion?.let { clip -> LibraryConfirmation("Delete clip?", { vm.clipDelete.value = null }, vm::deleteClip,
        enabled = !busy, confirmLabel = if (busy) "Deleting…" else "Delete", confirmTag = "clip-delete-confirm") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("“${maskedVideoTitle(vm, clip.video, clip.title)}” will be removed from My Clips and its channel. Its shared link will stop working.")
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    } }
}

@Composable internal fun ClipEditor(vm: AppViewModel) {
    val editor by vm.clipEditor.collectAsStateWithLifecycle()
    if (!editor.open || editor.context != vm.api.context()) return
    val context = LocalContext.current
    val original=remember(editor.occurrence) {Triple(editor.title,editor.startText,editor.endText)}
    var discard by remember(editor.occurrence) {mutableStateOf(false)}
    fun close() {
        if(editor.busy) return
        if(editor.published==null && Triple(editor.title,editor.startText,editor.endText)!=original) discard=true
        else vm.closeClipEditor()
    }
    if(discard) AlertDialog(tonalElevation=3.dp,onDismissRequest={discard=false},title={Text("Discard this clip?")},
        confirmButton={TextButton(vm::closeClipEditor) {Text("Discard")}},
        dismissButton={TextButton({discard=false}) {Text("Keep editing")}},
        containerColor=MaterialTheme.colorScheme.surfaceContainerHigh)
    LibraryPanel(if (editor.published == null) "Create clip" else "Your clip is ready", ::close,
        enabled = !editor.busy, closeLabel = "Close clip editor", actions = {
            if (editor.published == null) LibraryActionButton(if (editor.busy) "Publishing…" else "Publish clip",
                Modifier.testTag("clip-publish"), enabled = !editor.busy && editor.validation == null, prominent = true, onClick = vm::publishClip)
        }) { modifier, top ->
        Column(modifier.testTag("clip-editor").verticalScroll(rememberScrollState())
            .padding(start = AppTokens.inset, end = AppTokens.inset, top = top, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            AppSection {

                        ClipPreview(vm, editor)
                        if (editor.published == null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(36.dp)) {
                                    Box(contentAlignment = Alignment.Center) { Text(editor.context?.account?.username.orEmpty().take(1).uppercase()) }
                                }
                                Text(editor.context?.account?.username.orEmpty(), Modifier.weight(1f).padding(start = 12.dp), style = MaterialTheme.typography.titleSmall)
                                Icon(Icons.Default.Public, null, Modifier.size(16.dp), MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Public", Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedTextField(editor.title, vm::clipTitle, label = { Text("Clip title") }, placeholder = { Text("Give this moment a name") },
                                modifier = Modifier.fillMaxWidth().testTag("clip-title"), enabled = !editor.busy, maxLines = 3,
                                isError = ClipRules.titleCount(editor.title.trim()) > 140,
                                supportingText = { Row(Modifier.fillMaxWidth()) { Text("Required"); Spacer(Modifier.weight(1f)); Text("${ClipRules.titleCount(editor.title)}/140") } })
                            val timeField: @Composable (Boolean, Modifier) -> Unit = { start, fieldModifier ->
                                OutlinedTextField(if (start) editor.startText else editor.endText, { vm.clipTimeText(it, start) },
                                    label = { Text(if (start) "Start" else "End") }, singleLine = true,
                                    modifier = fieldModifier.testTag(if (start) "clip-start" else "clip-end"), enabled = !editor.busy,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text), isError = !editor.validRange)
                            }
                            if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f) Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                timeField(true, Modifier.fillMaxWidth()); timeField(false, Modifier.fillMaxWidth())
                            } else Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                timeField(true, Modifier.weight(1f)); timeField(false, Modifier.weight(1f))
                            }
                            ClipFilmstrip(vm, editor, vm::clipTimes)
                            Text("Clips are public and can be 5–120 seconds long. The source video stays unchanged.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            editor.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("clip-publish-error")) }
                        } else {
                            val clip = editor.published!!
                            DeArrowTitle(vm, clip.video, MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, originalTitle = clip.title, useDeArrow = false)
                            Text("Saved to My Clips and ${clip.video.author}’s Clips tab.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(clip.permalink, style = MaterialTheme.typography.bodySmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LibraryActionButton("Share", icon = Icons.Default.Share, prominent = true) { shareClip(context, clip, vm.displayTitle(clip.video, clip.title)) { vm.message.value = "No app could share this clip." } }
                                LibraryActionButton("Copy link") { copyClip(context, clip, vm) }
                                LibraryActionButton("Watch clip", Modifier.testTag("clip-watch-published")) { vm.watchClip(clip) }
                            }
                        }
            TextButton(onClick = ::close, enabled = !editor.busy) { Text(if (editor.published == null) "Cancel" else "Done") }

            }
        }
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable private fun ClipPreview(vm: AppViewModel, editor: ClipEditorState) {
    val appearance = rememberCaptionAppearance(vm)
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val selector = remember(editor.occurrence) { CodecAwareTrackSelector(context) }
    val player = remember(editor.occurrence) { ExoPlayer.Builder(context).setTrackSelector(selector).setMediaSourceFactory(DefaultMediaSourceFactory(androidx.media3.datasource.okhttp.OkHttpDataSource.Factory(
            vm.access.client(okhttp3.OkHttpClient.Builder().followSslRedirects(false).build()) { editor.context ?: vm.api.context() })
        .setUserAgent("Mobivious/${net.wingress.mobivious.BuildConfig.VERSION_NAME}"))).build().apply {
            setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), true)
            setHandleAudioBecomingNoisy(true)
            repeatMode = Player.REPEAT_MODE_ONE
            setPlaybackSpeed(vm.playback.value.speed)
        } }
    var error by remember { mutableStateOf<String?>(null) }
    var playing by remember { mutableStateOf(false) }
    var retry by remember(player) { mutableIntStateOf(0) }
    val edits by vm.preferenceSaves.edits.collectAsStateWithLifecycle()
    val mode = remember(editor.context, editor.startMs, editor.endMs, retry, edits[PlaybackMode.SAVE_KEY]) {
        editor.context?.let { vm.store.playbackMode(it) }
    }
    val plan = remember(player, editor.details, editor.context, mode, retry) {
        val owner = editor.context
        if (owner == null || mode == null) null else editor.details?.let { PlaybackPlan(it, owner.server, mode) }
    }
    val unavailable = (plan?.immediate as? PlaybackResolution.Failure)?.message
    var previewEnabled by remember(plan) { mutableStateOf(plan?.immediate is PlaybackResolution.Standard) }
    DisposableEffect(player, lifecycle) {
        val listener = object : Player.Listener {
            override fun onPlayerError(e: PlaybackException) { player.pause(); error = InstanceAccess.failure(e)?.message ?: "Preview could not play. Check the connection and retry." }
            override fun onIsPlayingChanged(value: Boolean) { playing = value }
        }
        player.addListener(listener)
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) player.pause() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); player.removeListener(listener); player.release() }
    }
    LaunchedEffect(player, editor.startMs, editor.endMs, editor.validRange, plan) {
        player.pause(); player.clearMediaItems(); error = null; previewEnabled = plan?.immediate is PlaybackResolution.Standard
        if (!editor.validRange || unavailable != null || plan == null) return@LaunchedEffect
        delay(120)
        val details = editor.details ?: return@LaunchedEffect
        val owner = editor.context ?: return@LaunchedEffect
        val server = owner.server
        val currentText = vm.controller.value?.trackSelectionParameters
        val preferredCaption = PreferenceRules.caption(vm.preferences.value.captions, details.captions)
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, currentText?.disabledTrackTypes?.contains(C.TRACK_TYPE_TEXT) ?: (preferredCaption == null))
            .setPreferredTextLanguage(currentText?.preferredTextLanguages?.firstOrNull() ?: preferredCaption?.language).build()
        val local = vm.queue.value.effective(vm.preferences.value).local
        val resolution = plan.resolve {
            resolveSabr(context.applicationContext, vm.api, vm.access, owner, details) { vm.api.context() == owner }
        }
        if (resolution is PlaybackResolution.Failure) {
            previewEnabled = resolution.retryable
            error = resolution.message
            return@LaunchedEffect
        }
        if (vm.api.context() != owner) return@LaunchedEffect
        if (resolution is PlaybackResolution.Sabr) {
            val queue = vm.queue.value
            selector.configure(queue.videoSelection.copy(dash = true, sabr = true))
            selector.configureAudio(queue.audioSelection)
        }
        val item = resolution.configure(MediaItem.Builder(), local)
            .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setStartPositionMs(editor.startMs).setEndPositionMs(editor.endMs).build())
            .setSubtitleConfigurations(details.captions.map { track -> MediaItem.SubtitleConfiguration.Builder(resolved(server, track.url).toUri())
                .setMimeType(MimeTypes.TEXT_VTT).setLanguage(track.language).setLabel(track.label).build() }).build()
        resolution.install(player, item, 0); player.prepare(); previewEnabled = true
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            AndroidView(factory = { (LayoutInflater.from(it).inflate(R.layout.clip_preview, android.widget.FrameLayout(it), false) as PlayerView).apply {
                removeBlackUiBackgrounds()
                this.player = player; setShowNextButton(false); setShowPreviousButton(false)
            } }, update = { it.player = player; it.subtitleView?.applyCaptionAppearance(appearance) }, modifier = Modifier.fillMaxWidth().height(minOf(maxWidth * 9 / 16, 210.dp))
                .clip(RoundedCornerShape(12.dp)).testTag("clip-preview"))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Preview selected range", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(enabled = editor.validRange && !editor.busy && previewEnabled, onClick = {
                if (error != null) { retry++; return@TextButton }
                if (player.mediaItemCount == 0) return@TextButton
                focus.clearFocus(); keyboard?.hide()
                if (playing) player.pause() else { player.seekTo(0); player.play() }
            }, modifier = Modifier.testTag("clip-preview-toggle")) {
                Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, Modifier.size(18.dp)); Text(if (error != null && previewEnabled) "Retry" else if (playing) "Pause" else "Preview")
            }
        }
        (unavailable?.takeIf { editor.validRange } ?: error)?.let { Text(it, Modifier.testTag("clip-preview-error"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable private fun ClipFilmstrip(vm: AppViewModel, editor: ClipEditorState, change: (Long, Long) -> Unit) {
    val context = LocalContext.current
    val spoilers by vm.channelSpoilers.state.collectAsStateWithLifecycle()
    val decision = editor.details?.video?.let { spoilers.decision(it) } ?: SpoilerDecision()
    val hidden = decision.pending || decision.thumbnail && !(spoilers.playback.occurrence == editor.occurrence && spoilers.playback.thumbnail)
    val duration = (editor.details?.video?.duration ?: 0) * 1000
    if (duration < 5_000) return
    val window = minOf(180_000L, duration)
    var viewport by rememberSaveable(editor.occurrence) { mutableLongStateOf((editor.startMs - 30_000).coerceIn(0, duration - window)) }
    val current by rememberUpdatedState(editor)
    val currentViewport by rememberUpdatedState(viewport)
    LaunchedEffect(editor.startMs, editor.endMs) {
        if (editor.validRange && (editor.startMs < viewport || editor.endMs > viewport + window))
            viewport = ((editor.startMs + editor.endMs - window) / 2).coerceIn(0, duration - window)
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(ClipRules.timestamp(viewport), style = MaterialTheme.typography.labelSmall)
            Text(ClipRules.timestamp(viewport + window / 2), style = MaterialTheme.typography.labelSmall)
            Text(ClipRules.timestamp(viewport + window), style = MaterialTheme.typography.labelSmall)
        }
        Box(Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainer).testTag("clip-filmstrip")) {
            val primary = MaterialTheme.colorScheme.primary
            val startFraction = ((editor.startMs - viewport).toFloat() / window).coerceIn(0f, 1f)
            val endFraction = ((editor.endMs - viewport).toFloat() / window).coerceIn(0f, 1f)
            if (hidden) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(decision.thumbnailLabel) }
            else Row(Modifier.fillMaxSize()) { repeat(6) { n ->
                val time = viewport + window * (2 * n + 1) / 12
                val frame = StoryboardRules.frame(editor.frames, time)
                val request = frame?.let { ImageRequest.Builder(context).data(it.url).size(CoilSize.ORIGINAL).transformations(StoryboardCrop(it)).build() }
                InstanceImage(request ?: resolved(editor.context?.server.orEmpty(), editor.details?.video?.thumbnail.orEmpty()), null, imageLoader = vm.storyboardImages.loader,
                    modifier = Modifier.weight(1f).fillMaxHeight(), contentScale = ContentScale.Crop)
            } }
            Canvas(Modifier.fillMaxSize().semantics {
                contentDescription = "Clip range"
                stateDescription = "${editor.startText} to ${editor.endText}"
                customActions = listOf(
                    CustomAccessibilityAction("Start 0.1 seconds earlier") { if (!editor.busy && editor.validRange) { change((editor.startMs - 100).coerceAtLeast(maxOf(0, editor.endMs - 120_000)), editor.endMs); true } else false },
                    CustomAccessibilityAction("Start 0.1 seconds later") { if (!editor.busy && editor.validRange) { change((editor.startMs + 100).coerceAtMost(editor.endMs - 5_000), editor.endMs); true } else false },
                    CustomAccessibilityAction("End 0.1 seconds earlier") { if (!editor.busy && editor.validRange) { change(editor.startMs, (editor.endMs - 100).coerceAtLeast(editor.startMs + 5_000)); true } else false },
                    CustomAccessibilityAction("End 0.1 seconds later") { if (!editor.busy && editor.validRange) { change(editor.startMs, (editor.endMs + 100).coerceAtMost(minOf(duration, editor.startMs + 120_000))); true } else false })
            }.pointerInput(editor.occurrence, window) {
                var mode = 0; var delta = 0f; var start = 0L; var end = 0L; var origin = 0L
                detectDragGestures(onDragStart = { p ->
                    start = current.startMs; end = current.endMs; origin = currentViewport; delta = 0f
                    val s = size.width * (start - origin).toFloat() / window
                    val e = size.width * (end - origin).toFloat() / window
                    val hit = 24.dp.toPx()
                    mode = if (abs(p.x - s) <= hit && abs(p.x - s) <= abs(p.x - e)) 1 else if (abs(p.x - e) <= hit) 2 else if (p.x in s..e) 3 else 4
                }, onDrag = { event, amount ->
                    event.consume()
                    if (!current.busy && current.validRange) {
                        delta += amount.x
                        val shift = ((delta / size.width * window / 100).roundToLong()) * 100
                        when (mode) {
                            1 -> change((start + shift).coerceIn(maxOf(0, end - 120_000), end - 5_000), end)
                            2 -> change(start, (end + shift).coerceIn(start + 5_000, minOf(duration, start + 120_000)))
                            3 -> { val s = (start + shift).coerceIn(0, duration - (end - start)); change(s, s + end - start) }
                            4 -> viewport = (origin - shift).coerceIn(0, duration - window)
                        }
                    }
                })
            }) {
                val left = size.width * startFraction; val right = size.width * endFraction
                drawRect(Color.Black.copy(alpha = .58f), size = Size(left, size.height))
                drawRect(Color.Black.copy(alpha = .58f), topLeft = Offset(right, 0f), size = Size(size.width - right, size.height))
                drawRect(primary, topLeft = Offset(left, 2.dp.toPx()), size = Size((right - left).coerceAtLeast(0f), size.height - 4.dp.toPx()), style = Stroke(3.dp.toPx()))
                for (x in listOf(left, right)) {
                    drawLine(primary, Offset(x, 0f), Offset(x, size.height), 9.dp.toPx())
                    drawLine(Color.White, Offset(x, size.height * .32f), Offset(x, size.height * .68f), 2.dp.toPx())
                }
            }
        }
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(enabled = !editor.busy && editor.validRange, onClick = { change((editor.startMs - 100).coerceAtLeast(maxOf(0, editor.endMs - 120_000)), editor.endMs) },
                modifier = Modifier.testTag("clip-start-earlier")) { Text("Start −0.1s") }
            Text(String.format(java.util.Locale.ROOT, "%.1f seconds", (editor.endMs - editor.startMs) / 1000.0), style = MaterialTheme.typography.labelLarge)
            TextButton(enabled = !editor.busy && editor.validRange, onClick = { change(editor.startMs, (editor.endMs + 100).coerceAtMost(minOf(duration, editor.startMs + 120_000))) },
                modifier = Modifier.testTag("clip-end-later")) { Text("End +0.1s") }
        }
        if (duration > window) {
            Text("Browse the video", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Slider(value = viewport.toFloat(), onValueChange = { viewport = it.toLong() }, valueRange = 0f..(duration - window).toFloat(), enabled = !editor.busy,
                modifier = Modifier.semantics { contentDescription = "Filmstrip position in source video" })
        }
    }
}
