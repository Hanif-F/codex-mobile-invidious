# Playback system

[Documentation index](README.md) · [Architecture](ARCHITECTURE.md)

## Service ownership and media session

`PlaybackService` is a foreground `MediaSessionService`. It creates one ExoPlayer
with a codec-aware selector, media/audio attributes, audio focus, becoming-noisy
handling and a partial wake lock. Its HTTP media source carries a Mobivious user
agent and an OkHttp data source that attaches valid account/verification headers
only to the selected instance. External redirects receive no credentials;
cross-protocol redirects are disabled. Clip previews use the same transport.
`QueueCoordinator` owns all loading and logical queue operations on the service
main scope. Compose connects with `MediaController` and does not own that player.

Access denials pause playback and bypass automatic buffer recovery. Verification
retains position, speed, captions and selected tracks; completing the check retries
the same occurrence automatically, retaining its playing/paused intent. Repeated
error callbacks cannot overwrite the intent captured before the access pause.
Initial video-metadata denials use the same recovery path. Closing/replacing playback
or changing account/instance discards its pending verification recovery.
Required-login recovery can retain the stopped queue when signing in
as the same identity (or upgrading a guest); changing identities closes the old
queue. Sign-in-only recovery retains explicit Retry. Background/PiP denials retain
the access issue until the app is foregrounded. Verification finishing while the
app is hidden prepares paused playback when Background playback is disabled.

`player/PlaybackQueue.kt` owns the runtime snapshot, occurrences, repeat and
merge/successor rules, plus occurrence-aware share URLs. `data/Models.kt` retains
plain source-page/library models and `data/ContentLinks.kt` parses incoming links.
The data layer does not import player or UI types. Recovery adds an internal
service snapshot flag; server API payloads are unchanged.

`QueueSessionPlayer` wraps ExoPlayer with a logical playlist while resolving only
the active item. Placeholder entries expose missing previous pages and future
source pages to system controls. The active real timeline is retained, including
live timing. `SessionTimeline` clears epoch window timing only on non-live
windows to satisfy Media3 session serialization. Unknown/overflowing durations
become `C.TIME_UNSET` rather than invalid microsecond values.

Trusted system or same-package controllers may connect. Custom app commands
require the same package. Queue commands validate server/account/generation and,
where applicable, queue token; selection also validates occurrence. SponsorBlock
commands use a separate media/token pair. Old controls cannot mutate a new session.

## Watch-page resizing

The watch player's resize budget is its current expanded height minus its compact
height. Each consumed dp changes height by one dp; unused scroll goes to the
metadata/recommendations list. The first 24dp scrolls the list, expansion is limited
to the top region, and ordinary Compose flings use the same accounting. There is
no animation timer or scroll-speed preference. Normalized occurrence-scoped
progress survives layout changes and activity restoration, including legacy
saved distances from the former 96dp scale. Drawers suspend resizing and use their
existing compact layout; minimizing does not discard progress.

## Opening online content

1. The view model sends Queue Start with video/source/index/explicit time/link
   overrides or clip metadata. The coordinator pauses the previous item and
   creates a new token and context-owned snapshot.
2. It reads guest defaults or server preferences and optionally resolves a playlist
   or mix source page. A source failure can leave a known requested video playable.
   A source-only launch requires an eligible source occurrence.
3. It fetches VideoDetails, checks clip bounds/upcoming state and resolves media
   URLs against the selected origin. Stream preference is HLS, then DASH, then
   progressive fallback. The playback mode determines when the shared resolver attempts
   instance-proxied SABR discovery. Clip preview uses the same policy. When no
   eligible path supplies playable media, playback displays the cause and Retry. A refused instance manifest offers a metadata retry.
   Hashtags in the expanded watch title open native hashtag results.
4. Effective preferences combine defaults, link overrides and carried modes.
   Captions are configured as VTT; metadata contains occurrence identity and
   history/progress/SponsorBlock ownership flags.
5. It chooses start position, installs media, configures supported track policy,
   prepares and applies playing intent. Optional DeArrow/AI/segment work can run
   independently. The queue snapshot feeds UI and system metadata.

**SABR playback**

The Playback mode setting applies to online resolution and is stored for the
active account or guest and instance on this device.

| Mode | Resolution behavior |
| --- | --- |
| Automatic (default) | For live streams, try HLS, then SABR discovery, then any remaining native streams. For on-demand video, try HLS, DASH, progressive, then SABR. |
| Prefer SABR | Discover SABR first, with native streams as fallback for an unsupported or unavailable path. |
| Companion only | HLS, DASH, then progressive. Do not send SABR discovery requests. |

An access or protection failure is terminal for that resolution. Explicit
Retry can resolve a new session after the problem is addressed. Downloads
still use the native catalog. The experimental path was verified on an
isolated instance before enabling Automatic by default.

The queue and clip preview resolve independently off the main thread. For on-demand video,
a local timeline derived from MP4 or WebM indexes lets Media3 schedule
and extract fragments. The available codec and quality choices depend on
the device decoders. For live broadcasts the resolver prefers an HLS
manifest, then DASH. Media3 loads these through the same instance and
maintains the live window. The
`sabr://` addresses identify local resources. Only the instance proxy receives
the SABR requests. Signed media URLs and session state stay out of media
metadata. A renewal must preserve initialization bytes, segment timing and
sizes. Explicit Retry starts a new resolution.

Start precedence includes explicit position/time, bounded-link start, then saved
resume as applicable. Saved resume within 20 seconds of the end restarts at zero.
An explicit time overrides resume. Live media retains its real live window.
Player settings → More → Refresh buffer stops/prepares the same item, seeks to the default live position
for live content, and otherwise keeps position. Retry refetches expired stream
metadata and retains the requested playing intent and supported selections.

After Media3 exhausts its load retries, eligible terminal streaming failures get
up to three automatic buffer refreshes, delayed by 1, 2 and 4 seconds. The service
uses the same stop/prepare operation as manual Refresh buffer, preserves playback
intent and selections, and publishes `recovering` so Compose shows buffering until
success or exhaustion. This does not refetch VideoDetails. Unsupported formats,
DRM/security/permission failures and offline downloads retain immediate errors.
Manual recovery or replacing/closing playback cancels pending work and resets the
budget; otherwise only 30 seconds of continuously advancing playback replenishes
it. READY and clearing an error alone cannot create an unlimited retry loop.
`MobiviousRecovery` log entries record codes, cause classes, available HTTP status/
load stage and outcomes without signed URLs, credentials or response bodies.

## Live controls and DVR

The time label shows a red **● LIVE** for broadcasts. When playback falls more
than three seconds behind Media3's default live position, the label changes to
the delay and **Go Live**. That position includes the stream's playback latency.
The statistics overlay measures distance from the end of the available window,
so its value can be larger. Compact controls can omit the delay visually while
keeping it in the accessibility description. Non-seekable streams and windows
without a usable target keep the live label.

**Go Live** cancels pending seeks, seeks to the default position and plays,
even from pause. Ordinary resume keeps the paused frame within the DVR window.
If it has expired, the player returns to the default position. A scrub target
is adjusted for movement of the window between the last drag and release and
clamped to the available interval.

## Darken video

Player settings → Darken video adjusts the picture by 0–90%. Reset returns to
0%. The standard video texture fades against black and the projection renderer
uses a black layer beneath subtitles. Captions, annotations and controls keep
their brightness. This setting leaves device brightness unchanged.

The value follows the queue occurrence across fullscreen, zoom, mini-player,
PiP and buffer refresh. Audio only hides and suspends it. Closing playback,
switching accounts or starting another occurrence clears it, even for the
same video. It is never written to preferences or synced to the instance.

## Playback statistics

Player settings → More → Playback statistics toggles an observational overlay.
The compact view shows decoded resolution, dropped/total frames, buffer ahead and
the last completed media-load speed. Details adds active quality/codecs/FPS/bitrate,
video ID and mode, viewport/density, loaded bytes, media-load/error/timeout/cancellation
counts, playback state, observed buffering and available live-edge distance, plus
buffer/speed graphs for the last 60 seconds. Header actions keep playback,
collapse/close and diagnostic copying accessible while the details scroll.

`PlaybackStatisticsCollector` observes the service's real ExoPlayer. Typed snapshots
flow through the application to Compose; no metadata requests, track changes or
player preparation are triggered by the overlay. Load counters exclude manifests,
captions and offline file reads. Bytes are cumulative load-task deltas and update
when Media3 reports the load, including errors; progressive playback may not report
its completed transfer until the end. Speed describes a completed load rather than
internet capacity. FPS/bitrate come from active formats, not a requested quality.
Missing values say Waiting for data or Unavailable. Offline network fields are
unavailable. Frames exclude skipped outputs, such as those skipped during seeks.

Enabled/expanded state survives queue advancement, fullscreen and Activity recreation
until disabled or the playback session is closed. Source changes, Retry and buffer
refresh reset measurements and reject obsolete load events. One-second sampling,
graphs and observed buffering suspend while the panel is hidden in mini-player,
PiP, background or settings. Network/frame event counters still belong to the
current source. Startup, seeking and paused buffering do not add observed stalls.

Copy diagnostics captures a fresh, versioned JSON snapshot with application/player
versions, metric display values with units and explicit availability reasons. The
serializer allows only diagnostic fields; signed URLs, local paths, credentials,
headers, exception messages and response bodies are excluded. Copy success is
announced accessibly; failure retains selectable JSON and the copy action retries it.
This feature requires no backend update or saved preference migration.

## Occurrences, source pages and successors

A queue entry has a unique occurrence key, video, optional source index, removed/
tail flags and optional clip/download/link playback. Source keys prefer playlist
occurrence IDs; locally inserted entries use UUIDs. The same video can appear
multiple times without collapsing positions. Removal marks an occurrence so the
currently playing item can finish while later selection skips it.

Play next inserts after the current entry. Add to queue appends a local tail.
If no live queue exists, insertion opens a paused explicit session. An implicit
standalone video does not show a queue panel merely because recommendations exist.
Explicit playlist/mix/manual queues do. Previous/next can fetch missing source
windows; page merges retain local inserts/removals and source ordering. Mix
continuations anchor new window identities and reject repeated/no-growth cursors.

Repeat Off/One/All is supported; All is unavailable for mixes. Automatic completion
of Repeat One restarts the occurrence. Finite Repeat All wraps to source start/end
as needed. Successors start automatically if `autoplay || continueAutoplay`.
Without an explicit queue, continuation to a recommendation additionally requires
`continueNext` and related videos. Unavailable/removed entries and disallowed
members-only items are ineligible. Automatic recommendations apply blocked/AI
filters; explicit user queues preserve deliberate library access.

Deleting an owned playlist occurrence calls the server with `indexId`, serializes
playlist writes and adjusts later source indexes. Removing a local queue entry
does not delete a server playlist. Queue state lives in the process/service, not
SQLite; process death is not a durable queue restore feature.

## Track selection

`StreamCatalog` combines supported Media3 tracks with unambiguous API stream
metadata. It excludes trick-play video tracks, displays resolution/fps/codec/
bitrate/size and groups audio into Original, Stable Volume, Dubbed and Other.
Repeated itags alone cannot establish audio identity; language/label/default/DRC
metadata disambiguate them. An explicit DASH dub role takes precedence over an
original label; original labels from either DASH or matched API metadata take
precedence over `audioIsDefault`. That upstream flag can identify a default dub,
independently of the user's `preferred_audio` setting. Without explicit identity,
the existing API default/main-role fallbacks remain in use.
The quality menu limits each height/fps group to at
most four representative choices without pruning the selection catalog.

`VideoSelection` belongs to one occurrence and records Auto, Preset or Manual.
Auto keeps Media3 adaptation; for DASH a supported preferred codec restricts the
adaptive family. Preset selects the best supported stream at/below the requested
height, then prefers codec within that height. Best/Worst choose extremes. If no
preferred family exists, supported alternatives remain available.

Manual choices use a `StreamKey` containing representation identity and format
properties instead of retaining stale TrackGroup objects. Reload restores keys
when available; missing manual video falls back to captured defaults. The selector
applies capability/codec decisions before the first DASH video segment request.
Text overrides are reapplied after tracks become ready; caption Off disables text.
Subtitle load failures are scoped to the current occurrence and track and shown
in the Captions menu with Retry captions; normal gaps between cues are not errors.
Standalone VTT tracks retain stable URL identities across refresh/retry.

`CaptionAppearance` is profile-local. The watch, fullscreen, mini-player, PiP,
offline player and clip preview use the same native SubtitleView style adapter.
Size scales with the player viewport. Embedded styles/font sizes cannot override
the selected appearance; default backgrounds stay transparent, while explicitly
chosen background/window colors and opacity are honored. Device-default font,
foreground and edge settings retain the previous Android caption treatment.
Online speed changes update the shared/guest default; offline speed changes do not.

`AudioSelection` captures `preferred_audio` per online occurrence. Original selects
regular original audio; Original (Stable Volume) selects its processed variant.
Languages select regular audio with exact tags first; only a general language can
fall back to regional tags. Matching candidates prefer highest bitrate, then
manifest order. Missing choices fall back to regular original audio; unknown
original identity preserves Media3's playable default. Legacy manifest language
tags (for example `in` for Indonesian) canonicalize before matching.

The selector applies audio policy before the first segment and the coordinator
reapplies it when tracks change. Manual choices retain logical audio identity,
language, processing, codec and bitrate across refresh/retry and UI reconnection;
a vanished track falls back to regular original audio. The Audio menu names and
checks the active track, including preference-selected and fallback tracks, and
offers only concrete tracks. Later saved defaults apply to the next occurrence.
Audio-only mode uses the same policy. Progressive embedded audio and downloaded tracks keep their
existing behavior; native playback does not use `/latest_version` audio selectors.

## Link playback and bounded ranges

Accepted links include YouTube/youtu.be/nocookie variants, the selected instance
and the two configured Wingress hostnames. Video aliases include watch/w/v/e/
shorts/embed/live, playlists and mixes. Channel handles/custom/user names resolve
through the instance. Posts, hashtags and clips have distinct targets. Credential-
bearing/untrusted origins are rejected for native navigation; supported external
rich links use Android intents. Android auto-verified link filters cover the two
declared Wingress hostnames. Separate HTTP/HTTPS filters register supported
content paths on all eight accepted YouTube hosts, including youtu.be short links
and nocookie embeds; homepage/search links are excluded. YouTube domains require
manual selection in Android's Open by default settings. Settings → Opening links
explains setup and opens that screen for the installed app variant. Apps that
explicitly target YouTube and browsers that retain navigation internally can
bypass Android's default selection.

Timestamps accept numeric seconds, decimal seconds, clock format, h/m/s/ms units
and supported query/fragment forms. YouTube playlist index is converted from one-
based; Invidious indexes stay zero-based. Link options include listen, speed,
local, autoplay, continue, continue_autoplay, loop, quality_dash, video_codec,
subtitles, region, comments, related_videos, extend_desc, save_player_pos,
annotations (or legacy iv_load_policy) and vr_mode.
Only listen/speed/local carry to successor occurrences. Saved preferences are
unchanged by link options.

Legacy `comments=reddit` link values normalize to `youtube`, preserving empty
slots and explicit disabled overrides. `/show/VL<playlistId>` opens the underlying
playlist through the existing source navigation; channel `/shows` links select
the advertised Shows tab. Native DASH `720p` remains supported.

Valid `end` is clamped to duration and enforced in the service. At the bound,
playback pauses without advancing, or loops to requested start when repeating.
Replaying restarts at start. Invalid end is ignored with explanatory UI state.
Sharing uses the current absolute time, source/index only for actual source
occurrences, optional end and effective share options. Rich timestamps pointing
to the current unbounded video seek the current occurrence instead of replacing it.

## Progress and history

First real playback, including a download, records an account history visit once
per transition when enabled. Full videos mark completion at 95% during playback
or when they end naturally. Live media, clips and links with an explicit end
cannot mark completion. Position is persisted on pause,
seek/removal transitions and every 15 seconds while playing. Online position is
in seconds; ending or reaching the final 15 seconds clears it. Local fallback is
saved before account progress upload. Ownership must still match the original
context. Removing history and clearing history have separate repository rules.

Clip playback does not write ordinary full-video history/progress. Download playback
also writes `DownloadRecord.positionMs`, independent of account resume preferences;
ending/last two seconds resets that download position. Signed-in downloads use the
active account/instance's history and resume settings, even for a different download
origin. Shared history/positions enter a durable per-profile journal before upload.
The newest position replaces older pending positions, including an explicit zero
to clear resume. Visits and completion carry separate revisions. Acknowledgements
remove only the revision actually uploaded. Playback cards show saved partial
progress or a full bar for explicit completion.

Instances that report completion without accepting explicit events receive a
history write at completion. Earlier instances receive the legacy visit write.

On opening a download, unsynced account progress wins; otherwise an enabled account
resume setting loads the server position, with local fallback. Initial preference/
position reads share a two-second budget. Late results cannot seek an already-started
player, and retry/reload preserves its explicit current position. Streamed playback
uses the same pending-progress precedence. Guests retain local behavior and never
upload their viewing after signing in.

Videos with the Music genre start from the beginning on a fresh open or queue
selection, including downloaded files. Explicit timestamps and the active
position on retry still apply. Music playback records watch history when enabled
and skips saved-position reads and new checkpoints.

An application-owned coordinator retries while the app or playback service is alive,
on connectivity/access recovery and next launch. Failure backoff grows from five
seconds to five minutes; new checkpoints do not reset it. Relaunch/reconnect refreshes
account settings before draining, including when no activity is queued yet. Confirmed
settings reach an already-playing download without reopening it. Disabled settings
discard their pending fields;
removing history cancels its pending mark, and clearing history cancels positions too.
Authentication/access failures pause sync without stopping file playback. No persistent
background scheduler is installed. History dates use the server's upload time.

Offline playback omits recommendations/chat/storyboards and network-based tools. A completed media pair
uses `MergingMediaSource(true,true)`; only completed captions are attached.

## Chapters, discussions and replay

`ChapterRules` parses manual description lines with `m:ss` or `h:mm:ss`, optional
bullets/separators and a nonempty title. It rejects invalid seconds/minutes,
overflowing values, duplicate start times and starts at/after duration, then sorts
by start. At least two valid chapters and a known non-live duration are required;
there is no requirement that the first start be zero. The active chapter is the
last start at/before position. The chapter panel seeks the current occurrence;
chapter navigation does not fetch automatic chapters or preview assets.

`SeekPreviewController` binds instance/account context, video, queue occurrence,
duration and optional clip start. Timeline dragging pauses video/audio and commits
one seek on release, restoring the original playing intent; cancellation does not
commit. Tap accumulation captures the selected 5/10/20/30-second step at batch
start and retains the 600 ms quiet interval. The shared `seek_seconds` preference
defaults to 10 and also controls accessibility, PiP and Media3 seek-back/forward
commands. Jumps use video seconds at every playback speed. Queue Settings updates
the service increments immediately; subsequent batches use the new value.
Media3 relative commands commit their calculated target through the same bounded
seek path, including explicit video end times and clip-relative timelines.
Both show previews over the existing video surface, below controls and gestures,
with opaque black letterboxing and aspect-ratio fit. Time/chapter/SponsorBlock
labels follow the requested target. The overlay disappears on commit/cancel.

Indexes load lazily through `StoryboardRepository`; player previews choose the
largest frame area, while the clip editor keeps its near-160px choice. Original
sheets use shared URL-keyed 32 MiB memory/64 MiB disk caches; crop changes reuse
the sheet. Invalid crop bounds never expose a whole sprite sheet. Cached frames
can change on every input, including while another image downloads. Tap-initiated
downloads start at least 250 monotonic milliseconds apart across bursts in the
same occurrence. The first is immediate, only the latest pending target is kept,
and ending the interaction cancels queued work. Dragging bypasses that timer.
Late responses cannot replace a newer target or another occurrence's image.

Clip preview selection adds the source clip start to the bounded relative target;
UI labels and actual seeking remain relative. No previews are requested for hidden
thumbnails until revealed, local downloads, audio-only/live/non-seekable playback,
miniplayer or PiP. Missing or failed images leave the paused video or the last
preview from that interaction visible. Lifecycle and competing actions cancel the
interaction using the existing playback restoration policy.
Activity recreation cancels pointer dragging while retaining a pending tap batch
in the ViewModel so its existing delayed seek can finish.

Video and community-post comments have separate `CommentsController` instances.
Each target retains a main feed, independent reply feeds, sort and scroll positions.
Opening loads on demand; closing preserves loaded rows. Target/context changes
and sort revisions reject late results, while load-more failures retain existing
rows. Comment IDs deduplicate page merges, and a repeated continuation ends that
feed. Replies and the main feed have independent loading/error state.

`ChatReplayController` is a UI-session component and never owns play/pause.
Binding includes video, occurrence and ApiContext. Presentation visibility gates
requests; reopening selects the current playback position. Effective message time
is playback time minus saved delay. Seeking switches to a cached segment or starts
a new one, and responses from the previous generation are discarded. Only one
request runs at a time, with at least 800 ms between starts and about 30 seconds
of lookahead. Repeated cursors stop with a retryable explanation; 404 marks replay
unavailable without stopping media.

Replay keeps at most 24 segments and 5,000 cached messages, plus up to 5,000
removal IDs; each segment has a 5,000-cursor pagination guard. Removed messages
are purged, and replacement IDs update existing rows. The displayed window holds
up to 120 messages, with independent Earlier messages/Follow playback behavior.
Timing reads/writes use their own revisions and errors so a late read cannot undo
a newly saved delay. [Settings](SETTINGS.md#chat-replay-settings) describes filters
and appearance; [UI](UI.md#accessibility-and-verification) describes panel visibility.

## Gestures, presentation and power

`PlayerPresentationState` animates Closed/Mini/Watch/Fullscreen without replacing
service ownership. A single main PlayerView is moved/sized by the presentation
host and preserves decoded geometry. At 1×, vertical drags change presentation.
Above 1×, drags pan even at a picture edge. A pinch cancels pending seeks
and presentation drags. Horizontal drags dismiss the mini player.
Controls, timeline and panels take priority. Touch exploration uses explicit
controls/accessibility actions. The fullscreen top edge stays available to Android.

`SeekAccumulator` adds 10,000 ms per tap and commits after 600 ms idle. Opposite
direction resets the delta; accumulation captures the initial playing intent and
temporarily pauses. Competing actions, occurrence/context changes, gestures, PiP
and lifecycle transitions cancel pending work with the appropriate intent restoration.
Seeking clamps to duration, link end or clip-relative bounds.

PlayerView keeps the screen on only while a started lifecycle has active visible
video intent without error/end; audio-only and hidden surfaces release screen
wake ownership. The service's partial wake lock serves background media work.

Regular video uses a Media3 TextureView. Zoom scales and translates that
texture within the player while preserving the service player and decoded
aspect ratio. Magnification (1×–8×) and pan as a fraction of the scaled image
belong to the queue token, account context and current item occurrence.
Rotation and fullscreen changes recompute the bounds. Mini player and PiP
temporarily display the fitted frame. Closing or changing items resets zoom.

PiP uses fitted decoded geometry clamped to Android's 1:2.39–2.39:1 bounds.
Automatic PiP requires the configured local preference and active watch playing
state. Explicit PiP uses the player command. Background disabled pauses outside
PiP; task removal stops a paused or background-disabled service. Destruction
closes the queue and releases controller/session/player resources.

## SponsorBlock integration

SponsorBlock runs in the service, evaluating at roughly 100 ms intervals. Valid
non-live seekable online videos fetch segments once per occurrence. Overlapping
Auto ranges merge to the furthest end; already-skipped Auto ranges offer manual
behavior on replay. Dismissal lasts within the range and resets after leaving it.
Markers/colors and brief skip confirmation are presentation state. Errors fetching
segments are non-fatal. Clips/downloads bypass segment work.

The clip editor uses a separate preview player with carefully scoped lifetime,
described in [Library](LIBRARY.md#clips).

## Channel title and artwork hiding

Watch and mini-player titles use the same occurrence-scoped explicit reveal cycle.
The service masks media metadata before assigning a new item and updates it when
rules, publication fallbacks or explicit reveals change. Hidden artwork is omitted
from media-session notifications. Metadata-only updates preserve play/pause,
position, queue and track choices. Actual video frames and autoplay remain available.
Offline downloads use locally stored publication dates. Clip filmstrip thumbnails
stay hidden while the current source artwork is hidden; clip-range controls remain
available. See [channel settings](SETTINGS.md#channel-title-and-thumbnail-settings).


## Archived annotations and projected video surfaces

`AnnotationsController` binds XML loading, dismissal and timing data to account,
instance and queue occurrence. The visible overlay uses source time: normal
service position plus a clip's source start. Link actions subtract that start
before seeking the current clip. The bounded SAX parser renders plain text and
supported shapes, skips invalid entries and never resolves XML entities.

The GLES surface consumes the existing service decoder's `SurfaceTexture` through
`MediaController.setVideoSurface`; it does not create another player or reload
streams when the viewing mode changes. Equirectangular UVs and the rotated 3×2
YouTube EAC atlas are sampled with a perspective camera. Decoder geometry stays
separate from the projected 16:9 watch/PiP geometry. Captions use the existing
native subtitle appearance on a sibling view above GL.

Lifecycle observers detach the video surface and pause GL on Stop, and unregister
motion sensors on Pause. Mini-player/PiP disable motion while retaining yaw/pitch.
Device motion uses relative changes in the back-facing camera direction from
Android's rotation-vector sensor; touch and accessible buttons add camera offsets.
The initial sensor sample establishes a baseline. Annotation suspension also runs
directly from Activity Pause so it does not depend on a background recomposition.
