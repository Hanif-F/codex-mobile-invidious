# Native SABR playback implementation plan

[Documentation index](README.md) · [Current playback](PLAYBACK.md) · [Testing](TESTING.md#choosing-checks)

**Status — All five phases implemented and verified for supported paths.** See the [verification report](../VERIFICATION.md#phase-5-rollout-acceptance--27-december-2026). The JVM probe obtained a server-side adaptive bitrate (SABR) candidate through a local Invidious instance without Companion.
The [media probe](SABR_PROTOCOL.md) decoded AAC and H.264 before and after a seek on the host.

## Instructions for the implementing agent

1. Read [AGENTS.md](../AGENTS.md), the [development setup](DEVELOPMENT.md),
   [instance access rules](API.md#instance-access-gates) and the playback guide.
   Check both working trees and preserve unrelated changes. This plan was
   researched at Android `6c6f288` and sibling `../invidious` at `c66f78dd`.
   Recheck the references below if either checkout has moved.
2. Resume at the earliest incomplete phase. Use each phase's acceptance criteria
   to decide when to proceed. Keep the experimental path opt-in until Phase 5.
   Record evidence using the handoff template below. If live access or a device
   is unavailable, continue independent fixture work and mark the missing
   evidence pending. A synthetic response cannot establish live compatibility.
3. Keep the existing Media3 player, queue and service. Preserve HLS, DASH,
   progressive playback and offline downloads. Downloads remain dependent on
   the existing catalog. Keep WebView confined to verification.
4. Start with the existing instance contract. If it cannot support a required
   operation, document the failing request category, sanitized response and
   smallest proposed contract change before depending on a new endpoint.
   Never silently send requests directly to YouTube or Google Video.

## Source map

Android paths below are relative to
`android/app/src/main/java/net/wingress/mobivious/`.

| Read first | What to preserve or reuse |
| --- | --- |
| `data/InvidiousApi.kt`, `data/InstanceAccess.kt` | Scoped metadata reads, account identity, verification and redirect handling |
| `data/PlaybackStreams.kt` | Pure URL selection in HLS → DASH → progressive order. Keep a metadata-only result nullable. |
| `player/QueueCoordinator.kt`, `player/PlaybackService.kt` | Active occurrence, preparation, track policy, recovery and service lifetime |
| `player/DownloadPlayback.kt` | Example of installing a MediaSource. Leave offline playback independent. |
| `ui/ClipsUi.kt` | Clip preview owns a separate player and must share resolution policy. |

Read these files relative to `../invidious/`. The browser runs the protocol.
The proxy forwards traffic. Adding `quality=sabr` to an Android video API
request does not produce a Media3 manifest.

| Reference | What to trace |
| --- | --- |
| `docs/playback.md`, `src/invidious/jsonify/api_v1/video_json.cr`, `src/invidious/routes/api/manifest.cr` | Why metadata can omit streams and the DASH endpoint can refuse a request |
| `src/invidious/routes/proxy.cr`, `assets/js/sabr_helpers.js` | Proxy URL construction, header allowlist, redirects, body limits and disabled DASH proxy |
| `assets/js/sabr_player.js` | Follow `initInnertube`, `loadVideo` and `buildSabrManifest`. The default VISIONOS path and optional WEB path differ. |
| `assets/js/sabr_manifest_parser.js`, `sabr_mp4_index.js` and `sabr_webm_index.js` in the same directory | Format identity, initialization bytes, segment indexes and time mapping |
| `assets/js/sabr_scheme_plugin.js` | Request state, response parts, media routing and reload limits |
| `tests/frontend/shaka.test.cjs`, `scripts/bundle-sabr-libs.js` | Synthetic UMP writer and the googlevideo dependency used by the browser |

## Phase 1 — Prove session discovery

- [x] Reproduce a playable, public on-demand video with metadata but no
  native streams on an authorized instance without Companion. Check browser
  playback in SABR mode on the same instance and video. Record the actual mode
  because Shaka can fall back to DASH. Confirm proxying is enabled.
- [x] Build a debug or test probe using the existing scoped HTTP transport.
  Trace the default VISIONOS player request through the instance proxy.
  Identify required session initialization, client information, signature
  timestamp and URL processing. Verify which steps work natively. Do not
  assume the optional WEB flow is required or that VISIONOS always succeeds.
- [x] Model a short-lived session under `player/sabr/`. Retain the streaming
  URL, playback nonce, client context, ustreamer configuration, duration and
  format metadata in memory. Keep session data separate from the public queue
  snapshot, MediaItem metadata, logs, saved state and analytics.
- [x] Test valid, missing and malformed fields, timeouts, unsupported instances,
  disabled proxying, login and verification responses. Ensure credentials
  only reach the selected instance and never enter upstream header parameters.
  Cancel stale work when account, instance or active occurrence changes.

**Accept when** a real proxied response supplies a candidate SABR session
with usable audio and video format identities and index ranges. Record any
unresolved URL processing explicitly. If the browser succeeds but the probe
cannot establish a session, isolate the missing dependency before building
the Media3 adapter. Keep normal playback unchanged.

### Run the discovery probe

From `android/`, export `SABR_INSTANCE` (an authorized guest-accessible HTTPS
origin or loopback test server) and `SABR_VIDEO_ID` (a public eleven-character
video ID). Force the test task to run because Gradle may reuse fixture results.

```sh
./gradlew :app:testDebugUnitTest --rerun --tests 'net.wingress.mobivious.player.sabr.SabrProbeTest.liveDiscovery' --console=plain
```

Without both variables set, leave **both** unset for the synthetic case.
Only a real run can establish discovery. Inspect the sanitized test output for
duration, itags and unresolved URL parameters. The probe requests visitor data,
iframe player ID, signature timestamp and VISIONOS player data through the
instance. It adds the nonce and `alr`, leaves `n` and `s` processing unresolved
and never fetches media. A candidate does not prove the URL can deliver bytes.

## Phase 2 — Retrieve and validate media

- [x] Check the source, version and license of protobuf definitions and any
  proposed runtime. Pin compatible inputs and document regeneration. Start
  with a single AAC audio track, then add a fixed H.264 video track when
  available. Identify formats by itag, last-modified value and xtags.
- [x] Implement a cancellable session client. Encode `VideoPlaybackAbrRequest`
  with selected formats, initialization state, playback time, rate, actual
  buffered ranges and session context. Send through the same instance proxy.
- [x] Parse Universal Media Packager (UMP) responses incrementally. Bound
  allocations, associate media with its header ID, validate format and
  sequence, and emit complete media only. Apply playback cookies, context
  updates and next-request policy. Bound redirects and session reloads.
  Surface protection failures and terminal errors without retry loops.
- [x] Adapt the sibling synthetic fixture technique using generated local
  media. Cover split frames, interleaved tracks, truncation, invalid lengths,
  missing ends, redirects, context changes and cancellation. Validate the
  MP4 initialization and segment index against expected timestamps.

**Accept when** the Android probe retrieves initialization bytes and a real
audio segment through the proxy and a decoder produces audio samples.
Repeat for video and a later segment after a seek. Verify media came from
SABR, with no Companion or DASH fallback. Record sanitized format IDs,
sample counts and timestamps. HTTP success alone is insufficient.

## Phase 3 — Integrate fixed-quality playback with Media3

- [x] Introduce a suspendable resolver shared by playback consumers. Represent
  a standard stream, SABR session and actionable failure separately. Keep
  network work off the main thread and check queue ownership before installing
  results. Leave `VideoDetails.playbackStream` usable by existing callers.
- [x] Check the pinned Media3 APIs before choosing classes. Prototype
  `SabrMediaSource`, `SabrMediaPeriod` and a chunk source using Media3's
  existing extractors and loaders where possible. Map segment times to the
  player timeline. Serialize shared session updates across audio and video
  loads. Cancel in-flight requests and release buffers on seek or replacement.
- [x] Install the source through the existing coordinator behind a debug
  switch. Preserve occurrence metadata, captions, start position, bounded
  playback, speed, pause intent and track choices. Keep audio focus and
  media session ownership in PlaybackService.
- [x] Separate transient loads, expired sessions and access failures.
  Coordinate bounded renewal with existing buffer recovery and explicit Retry.
  Prevent nested retries and late responses reviving a previous occurrence.

**Accept when** a device plays synchronized audio and video, seeks both ways,
pauses, resumes, advances the queue and survives background/foreground
transitions. Verify replacement during load, expired-session recovery,
verification while paused and cancellation on instance change. Exercise
standard playback and downloads with the experimental switch off.

## Phase 4 — Extend playback coverage

- [x] Add adaptive selection, manual quality and supported codec filtering.
  Add WebM index handling, VP9 and AV1 with device capability checks.
- [x] Preserve original language, alternate audio, stable volume, audio-only
  playback and captions through seeks, track switches and renewal.
- [x] Share resolution with clip preview while keeping its session independent.
  Verify clip boundaries, SponsorBlock, history, saved position, PiP,
  notification controls and duplicate video occurrences.
- [x] Handle live discovery separately. Follow the sibling live HLS/DASH
  branch and preserve Media3 live windows. Keep upcoming and unavailable
  states actionable. Test long playback across a session renewal.

**Accept when** device evidence covers each supported path and recovery case.
Record unsupported combinations and verify their fallback. Distinguish
real live playback from fixture coverage and on-demand SABR.

## Phase 5 — Add preferences and roll out

Use the existing playback settings conventions. The following modes and
default are proposed Android behavior. Preserve existing server preferences
and avoid writing new server fields without a corresponding contract.

| Mode | Resolution order for eligible online video |
| --- | --- |
| Automatic (proposed default) | Existing streams first, then SABR if no usable URL exists |
| Prefer SABR | SABR first, then existing streams on an unsupported or unavailable SABR path |
| Companion only | Existing stream selection and Retry behavior, with no SABR probe |

- [x] Attempt each eligible path at most once per resolution. Keep explicit
  Retry available. Preserve existing manifest refusal handling. Never route
  around verification, login, content restrictions or disabled proxy policy.
  Preserve server notices and distinguish unsupported playback from access
  denial. Test both order and request counts.
- [x] Test preference persistence, upgrade defaults, account and instance
  isolation, unavailable proxy, Companion recovery and both paths failing.
  Verify the Companion-only switch restores prior behavior without restarting.
- [x] Update playback, API, settings, troubleshooting and verification docs
  with measured support and remaining limits. Refresh source and test catalogs.
  Keep the experimental default until the preceding acceptance checks pass.

**Accept when** mode selection works for the main player and clip preview,
existing playback regressions pass, and the verification report distinguishes
device, live-instance and pending coverage.

## Verification and handoff

Follow [Choosing checks](TESTING.md#choosing-checks) for each change. Start
with the existing metadata-only regression from `android/`, then add focused
`--tests` selectors for the new behavior.

```sh
./gradlew :app:testDebugUnitTest --tests 'net.wingress.mobivious.InvidiousCompatibilityTest.metadataOnlyVideoAndInvalidUrlsCannotBecomeMediaRequests' --console=plain
```

For device work, start with these existing regressions from the repository
root. Add explicit selectors for new SABR cases and affected consumers from
the [test catalog](reference/TEST_CATALOG.md). Preserve the missing-stream
regression by exercising an unavailable SABR path or Companion-only mode.

```sh
scripts/test-android.sh --device-only \
  -Pandroid.testInstrumentationRunnerArguments.class=net.wingress.mobivious.AppSmokeTest#missingNativeStreamsShowActionableErrorAndRetryWhenCompanionReturns,net.wingress.mobivious.BufferRecoverySmokeTest,net.wingress.mobivious.ClipsSmokeTest#clipBoundsSurviveBufferRefreshFullscreenMiniPlayerAndBackground
```

After final production edits run `./gradlew :app:testDebugUnitTest :app:lintDebug --console=plain`
from `android/` once. Retain incremental outputs. Run sibling checks if server
code or contracts change. Follow [documentation checks](TESTING.md#documentation-checks)
for inventory, fingerprints and links.

At each handoff, record the following in the work report. Mark a phase
complete only when its acceptance evidence is available.

- Phase and status, checkout revisions, changed files and decisions.
- Exact commands, results, device/API level and fixture or live environment.
- Observed transport, Companion availability and evidence of decoding.
- Failures, ignored cases, pending checks and the next concrete action.
- Redact private instance details, signed URLs, tokens, cookies and raw payloads.
