package net.wingress.mobivious.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import net.wingress.mobivious.data.*
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@Composable
internal fun DeArrowTitle(vm: AppViewModel, video: Video, style: TextStyle, modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE, fontWeight: FontWeight? = null, playbackOccurrence: String? = null,
    originalTitle: String = video.title, offline: Boolean = false, useDeArrow: Boolean = true, onHashtag: ((String) -> Unit)? = null) {
    val prefs by vm.preferences.collectAsStateWithLifecycle()
    val titles by vm.dearrowTitles.titles.collectAsStateWithLifecycle()
    val spoilers by vm.channelSpoilers.state.collectAsStateWithLifecycle()
    val navigation by vm.spoilerNavigation.collectAsStateWithLifecycle()
    LaunchedEffect(video, prefs.dearrowEnabled, video.id in titles, spoilers.ready, spoilers.revision, navigation) {
        if (!offline && useDeArrow) vm.ensureDeArrow(video.id)
        if (!offline) vm.channelSpoilers.ensure(listOf(video))
    }
    val replacement = if (prefs.dearrowEnabled && useDeArrow && !offline) titles[video.id]?.takeIf { it != originalTitle } else null
    var mode by remember(video.id, video.indexId, video.playlistIndex, vm.api.context(), navigation, spoilers.revision, originalTitle) { mutableStateOf(SpoilerTitleMode.HIDDEN) }
    var requesting by remember(video.id, vm.api.context(), navigation, spoilers.revision) { mutableStateOf(false) }
    val decision = spoilers.decision(video, cached = !offline)
    val selected = if (playbackOccurrence != null) spoilers.playback.takeIf { it.occurrence == playbackOccurrence }?.title ?: SpoilerTitleMode.HIDDEN else mode
    fun select(next: SpoilerTitleMode) { if (playbackOccurrence != null) vm.channelSpoilers.revealTitle(playbackOccurrence, next) else mode = next }
    LaunchedEffect(requesting, video.id in titles, prefs.dearrowEnabled, useDeArrow) {
        if (requesting && (video.id in titles || !prefs.dearrowEnabled || !useDeArrow)) {
            requesting = false; select(SpoilerTitleMode.HIDDEN.next(replacement != null))
        }
    }
    val text = if (!decision.title && selected == SpoilerTitleMode.ORIGINAL) originalTitle else
        spoilers.title(video, replacement, selected, originalTitle, cached = !offline)
    Row(verticalAlignment = Alignment.CenterVertically) {
        val color = MaterialTheme.colorScheme.primary
        val annotated = buildAnnotatedString {
            append(text)
            if (onHashtag != null && !offline && useDeArrow) TitleHashtags.find(text).forEach { hashtag ->
                addLink(LinkAnnotation.Clickable(hashtag.tag,
                    TextLinkStyles(SpanStyle(color = color, textDecoration = TextDecoration.Underline))) {
                    vm.api.context().server.toHttpUrlOrNull()?.newBuilder()
                        ?.addPathSegment("hashtag")?.addPathSegment(hashtag.tag)?.build()?.toString()?.let(onHashtag)
                }, hashtag.start, hashtag.end)
            }
        }
        Text(annotated, modifier.weight(1f), style = style,
            maxLines = maxLines, fontWeight = fontWeight, overflow = TextOverflow.Ellipsis)
        if (decision.title && !decision.pending || replacement != null && prefs.dearrowShowOriginal) AppInsetIconButton(enabled = !requesting, onClick = {
            if (decision.title && selected == SpoilerTitleMode.HIDDEN && prefs.dearrowEnabled && useDeArrow && !offline && video.id !in titles) {
                requesting = true; vm.ensureDeArrow(video.id)
            } else select(if (decision.title) selected.next(replacement != null) else if (selected == SpoilerTitleMode.ORIGINAL) SpoilerTitleMode.DEARROW else SpoilerTitleMode.ORIGINAL)
        }, modifier = Modifier.testTag("spoiler-title-reveal-${video.id}").semantics { stateDescription = if (decision.title && selected == SpoilerTitleMode.HIDDEN) "Hidden title" else if (selected == SpoilerTitleMode.ORIGINAL) "Original title" else "DeArrow title" }) {
            Icon(Icons.AutoMirrored.Filled.CompareArrows, if (requesting) "Loading title…" else if (decision.title) when (selected) {
                SpoilerTitleMode.HIDDEN -> "Reveal title"
                SpoilerTitleMode.DEARROW -> "Show original title"
                SpoilerTitleMode.ORIGINAL -> "Hide title"
            } else if (selected == SpoilerTitleMode.ORIGINAL) "Show DeArrow title" else "Show original title", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
internal fun DeArrowIdentitySettings(vm: AppViewModel) {
    val identity by vm.dearrowIdentity.collectAsStateWithLifecycle()
    val status by vm.dearrowIdentityError.collectAsStateWithLifecycle()
    val context = vm.api.context()
    var privateId by remember(context) { mutableStateOf("") }
    var confirmation by remember(context) { mutableStateOf<DeArrowIdentity?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun submit(expected: DeArrowIdentity, confirmed: Boolean) {
        val submitted = privateId
        busy = true; error = null; confirmation = null
        scope.launch {
            try { vm.importDeArrowIdentity(submitted, context, expected, confirmed); privateId = "" }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { error = e.message ?: "Could not save the DeArrow identity." }
            finally { busy = false }
        }
    }
    confirmation?.let { expected ->
        AlertDialog(onDismissRequest = { confirmation = null },
            title = { Text("Replace contribution identity?") },
            text = { Text("Your past contributions and votes stay associated with the previous identity.") },
            confirmButton = { TextButton({ submit(expected, true) }) { Text("Replace identity") } },
            dismissButton = { TextButton({ confirmation = null }) { Text("Cancel") } })
    }
    Text("Contribution identity", style = MaterialTheme.typography.titleSmall)
    if (status != null) Text(status!!, color = MaterialTheme.colorScheme.error)
    else if (identity == null) Text("Loading contribution settings…")
    else if (identity?.ready != true) Text("The instance administrator must configure DeArrow contribution storage.")
    else {
        Text(if (identity?.configured == true) "A private contribution identity is saved for this account." else "An identity will be created on your first contribution.", style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(privateId, { privateId = it; error = null }, label = { Text("DeArrow private user ID") }, singleLine = true,
            enabled = !busy, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth().testTag("dearrow-private-id"))
        Text("Optional: import your existing private ID to share its contribution identity. This is not a public ID or license key. Leave blank to keep it. Your instance stores it encrypted.", style = MaterialTheme.typography.bodySmall)
        if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
        Box { LibraryActionButton(if (busy) "Importing…" else "Import private user ID", prominent = true,
            enabled = !busy && DeArrowRules.validPrivateId(privateId), onClick = {
            identity?.let { if (it.configured) confirmation = it else submit(it, false) }
        }) }
    }
}

private val guidelines = listOf(
    "My title uses sentence capitalization." to "Capitalize the first word, proper nouns and acronyms.",
    "My title does not merely answer the original title’s question." to "Watch the video and describe its subject or story.",
    "My title avoids unnecessary spoilers and conclusions." to "Help viewers decide whether to watch without replacing the experience.",
    "My title does not fact-check, mock or critique the video or creator." to "Describe the video from its own perspective. This is not a comment section."
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DeArrowContributionSheet(vm: AppViewModel) {
    val state by vm.dearrowContribution.collectAsStateWithLifecycle()
    val identity by vm.dearrowIdentity.collectAsStateWithLifecycle()
    val playback by vm.playback.collectAsStateWithLifecycle()
    val uri = LocalUriHandler.current
    val ready = identity?.ready == true && !state.busy
    LibraryPanel("Suggest / vote on titles", vm::closeDeArrow, enabled = !state.busy,
        closeLabel = "Close DeArrow contributions") { body, top ->
            LazyColumn(body.testTag("dearrow-contributions-list"), contentPadding = PaddingValues(start = AppTokens.inset,
                end = AppTokens.inset, top = top + 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                state.status?.let { text -> item { Text(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) } }
                if (state.review) {
                    item { AppSection { Text(state.draft.trim(), style = MaterialTheme.typography.titleMedium)
                    guidelines.indices.forEach { index ->
                        val (title, detail) = guidelines[index]
                        Row(Modifier.fillMaxWidth().testTag("dearrow-guideline-$index").toggleable(
                            value = index in state.acknowledgements, enabled = ready, role = Role.Checkbox,
                            onValueChange = { vm.acknowledgeDeArrow(index, it) }).semantics(mergeDescendants = true) { contentDescription = title },
                            verticalAlignment = Alignment.Top) {
                            Checkbox(index in state.acknowledgements, onCheckedChange = null, enabled = ready)
                            Column(Modifier.weight(1f).padding(top = 12.dp)) { Text(title); Text(detail, style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                    run {
                        Text("Check all four guidelines to submit.")
                        Box { LibraryActionButton("Submit title", Modifier.fillMaxWidth(), enabled = ready && state.acknowledgements.size == 4, prominent = true) { vm.contributeDeArrow("submit") } }
                        TextButton(enabled = !state.busy, onClick = { vm.reviewDeArrow(false) }) { Text("Back to editing") }
                    }
                    } }
                } else {
                    item {
                        Text("Original title", style = MaterialTheme.typography.titleMedium)
                        val original = state.titles.firstOrNull { it.original }
                        DeArrowVoteRow(vm, playback.details?.video?.title.orEmpty(), original, true, ready && state.loaded)
                    }
                    item { AppSection {
                        OutlinedTextField(state.draft, vm::editDeArrowDraft, label = { Text("Your suggested title") }, enabled = !state.busy, singleLine = true,
                            isError = state.draft.isNotBlank() && !DeArrowRules.validTitle(state.draft), supportingText = { Text("1–110 characters") },
                            modifier = Modifier.fillMaxWidth().testTag("dearrow-draft"))
                        Box { LibraryActionButton("Review title", enabled = ready && DeArrowRules.validTitle(state.draft), prominent = true) { vm.reviewDeArrow(true) } }
                    } }
                    item { Text("Community titles", style = MaterialTheme.typography.titleMedium) }
                    val proposals = state.titles.filter { !it.original }
                    if (state.loaded && proposals.isEmpty()) item { Text("No community titles yet. Suggest the first one.") }
                    items(proposals, key = { it.uuid }) { item -> DeArrowVoteRow(vm, item.title.replace(">", ""), item, false, ready && state.loaded) }
                    item { Box { LibraryActionButton("Refresh submissions", enabled = !state.busy, onClick = vm::refreshDeArrow) } }
                }
                item {
                    TextButton(onClick = { uri.openUri("https://wiki.sponsor.ajay.app/w/DeArrow/Guidelines") }) { Text("DeArrow guidelines") }
                    Text("Your titles and votes are public contributions sent to DeArrow when you submit. No license key is required.", style = MaterialTheme.typography.bodySmall)
                }
            }
    }
}

@Composable
private fun DeArrowVoteRow(vm: AppViewModel, title: String, item: DeArrowSubmission?, original: Boolean, enabled: Boolean) {
    Column(Modifier.fillMaxWidth()) {
        Text(title)
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppInsetIconButton(enabled = enabled, onClick = { vm.contributeDeArrow("upvote", item, original) }) { Icon(Icons.Default.ThumbUp, "Upvote: $title") }
            AppInsetIconButton(enabled = enabled && DeArrowRules.canDownvote(item), onClick = { vm.contributeDeArrow("downvote", item, original) }) { Icon(Icons.Default.ThumbDown, "Downvote: $title") }
            if (item != null) Text("${item.votes} votes", style = MaterialTheme.typography.labelMedium)
        }
        if (item?.locked == true) Text("This title is locked.", style = MaterialTheme.typography.bodySmall)
        else if (original && item == null) Text("The original title has no submission to downvote yet.", style = MaterialTheme.typography.bodySmall)
    }
}
