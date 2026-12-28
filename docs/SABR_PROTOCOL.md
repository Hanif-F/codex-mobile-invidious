# Native SABR protocol probe

[Implementation plan](SABR_PLAN.md) · [Instance access](API.md#instance-access-gates)

The JVM probe exercises the internal Kotlin client in `player/sabr/`.
The player shares discovery and the client with the probe. The host
decoder harness remains test-only. The client reads indexed on-demand MP4 and WebM tracks.

## Wire definitions and compatibility

The reference is LuanRT's `googlevideo` **5.2.0** (MIT), pinned by the
sibling Invidious checkout at `c66f78dd` in `package-lock.json` under
`node_modules/googlevideo`. Its npm tarball integrity is
`sha512-Hwm8+wSyBs3JDgq2m4x7LHRs0muhKTUKKN+0C/hwQ2YaOnzy91IHjfGY43uED2uhT6sIlkABDNkZ5JyNi7svWQ==`.
The package exports generated protobuf encoders through `googlevideo/protos`
and UMP framing through `googlevideo/ump`. The sibling's
`scripts/bundle-sabr-libs.js` bundles these into its browser assets.

The Android implementation uses an independently written wire subset and
the existing Okio buffers used by OkHttp. It ships no generated files,
JavaScript, additional protobuf runtime or generator. To recheck the field
numbers, build the reference in a clean sibling checkout with the pinned
lockfile. From that checkout run

```sh
npm ci
node scripts/bundle-sabr-libs.js
node --input-type=module <<'JS'
import { protos, ump } from './assets/js/sabr/googlevideo/googlevideo.bundle.min.js'
console.log(protos.UMPPartId, protos.SabrContextWritePolicy, ump.UmpReader.toString())
for (const name of [
  'VideoPlaybackAbrRequest', 'ClientAbrState', 'FormatId', 'BufferedRange',
  'StreamerContext', 'ClientInfo', 'MediaHeader', 'NextRequestPolicy',
  'SabrContext', 'SabrContextUpdate', 'SabrContextSendingPolicy',
  'SabrRedirect', 'StreamProtectionStatus'
]) console.log(name, protos[name].encode.toString())
JS
```

For each protobuf key, the field number is the key shifted right by
three bits. The low three bits identify the wire type. On upgrades compare
the encoders and UMP IDs against `SabrWire.kt`, `SabrRequest.kt` and
`UmpReader.kt`, update the subset manually, then rerun both checks below.
Use the sibling's `assets/js/sabr_scheme_plugin.js` and
`assets/js/sabr_mp4_index.js` for request state and segment numbering.

## Scope and limits

The client submits protobuf POSTs only to the selected instance's
`/proxy/videoplayback`. It validates the Google Video target, rebuilds
the reserved proxy parameters and disables HTTP redirects. The instance
access interceptor attaches credentials separately. The caller must cancel
its coroutine when the occurrence or account changes. Cancellation closes
the OkHttp call. A mutex serializes requests, and ownership and response
validation precede state updates.

An initialization supplies the movie header and a flat version 0 or 1
`sidx`. Each load uses the matching one-based sequence, segment start,
format triple, current playback rate and caller-provided buffered ranges.
The probe releases each segment after decoding and retains no buffered
ranges on seek. It verifies segment length against the index. The client
drains interleaved responses so trailing errors and policies are observed.
It bounds a response to 16,384 parts and 64 MiB of payload, the retained
segment to 16 MiB and each parsed control message to 64 KiB.

Playback cookies and context updates are session-local. The client honors
backoff up to 10 seconds and allows at most four POSTs per load including
redirects and backoff retries. It leaves readahead scheduling to the
Media3 chunk scheduler. Protection errors and reload signals terminate
the load. A reload sets `SabrFailure.reloadRequired` for the owner.
The player permits one compatible renewal per resolution. It does
not run an attestation flow.

## Reproduce the checks

For offline fixtures, unset `SABR_INSTANCE` and `SABR_VIDEO_ID`. From
`android/` run

```sh
./gradlew :app:testDebugUnitTest --rerun --tests 'net.wingress.mobivious.player.sabr.*' --console=plain
```

The tests frame local MP4 fragments with synthetic UMP headers and control
messages, following the sibling's `tests/frontend/shaka.test.cjs`.
To regenerate the silent black video from `android/` run

```sh
ffmpeg -f lavfi -i 'color=size=32x32:rate=2:duration=2' -c:v libx264 -threads 1 -g 2 -bf 0 \
  -movflags +frag_keyframe+empty_moov+default_base_moof+global_sidx -y app/src/test/resources/sabr-color.mp4
```

Encoder versions can change byte offsets. Check the box boundaries and
update the fixture ranges and fragment sizes in both media tests if needed.
The two one-second fragments should start at 0 and 1,000 ms.

For a live run, install `ffprobe` with AAC and H.264 decoding support on
the host. Export both [discovery variables](SABR_PLAN.md#run-the-discovery-probe)
for an authorized instance with proxying enabled, metadata-only playback
and a public VOD offering itags 140 and 134. From `android/` run

```sh
./gradlew :app:testDebugUnitTest --rerun --tests 'net.wingress.mobivious.player.sabr.SabrMediaTest.liveMedia' --console=plain
```

The probe checks for `sabr=1` and UMP responses. It requests audio first,
then video, decoding the first segment and the segment containing the
three-quarter point independently for each track. Each temporary file
contains only initialization and the requested segment. The probe counts
decoded samples or frames with `ffprobe -show_frames` and checks the
first and last presentation times against the index within 250 ms. Inspect
the test XML for sanitized counts and timestamps. This demonstrates host
decoding, leaving device playback and synchronization for Phase 3.

## Fixed playback on Android

The device fixture uses MockWebServer 4.12.0 on loopback. Copy the JVM
color fixture into `app/src/androidTest/assets/` and generate the second
asset from `android/` when regenerating these tests.

```sh
ffmpeg -f lavfi -i 'anullsrc=r=44100:cl=stereo:d=2' -c:a aac \
  -movflags +frag_keyframe+empty_moov+default_base_moof+global_sidx \
  -frag_duration 1000000 -y app/src/androidTest/assets/sabr-silence.mp4
```

Check the box offsets in `SabrFixture.kt` after regeneration. The live
journey needs a guest-accessible instance and the video used above. With
a local server, forward its port to a disposable test device using
`adb reverse`. From the repository root run

```sh
scripts/test-android.sh --device-only \
  -Pandroid.testInstrumentationRunnerArguments.class=net.wingress.mobivious.SabrPlaybackSmokeTest \
  -Pandroid.testInstrumentationRunnerArguments.sabrInstance="$SABR_INSTANCE" \
  -Pandroid.testInstrumentationRunnerArguments.sabrVideoId="$SABR_VIDEO_ID"
```

The live case needs a seekable video at least 17 seconds long. It compares
frame presentation timestamps with the audio-backed playback clock and
requires a median absolute offset below 180 ms in each window. Omitting
the arguments skips that case. The additional network cases have their own arguments below.
Use a test profile because instrumentation switches the server and resets
guest preferences.

## WebM index prototype

The `SabrWebm.kt` reader assumes Cues precede media clusters.
It uses the Segment payload as the origin of cluster positions and converts
cue times with the declared scale. The last byte range remains open. The
host probe decoded a real VP9 track on the same metadata-only instance.
To reproduce it, use the discovery environment above with a video that
offers VP9 and AAC 140. From `android/` run

```sh
./gradlew :app:testDebugUnitTest --rerun --tests 'net.wingress.mobivious.player.sabr.SabrMediaTest.webmMedia' --console=plain
```

The resolver uses Media3 decoder capabilities to filter renditions.
The DASH timeline stays in memory. Video representations are grouped by
codec, and audio groups carry the language, role and stable-volume label.
Representation IDs are local to a session because a single source itag
can represent different languages.

## Adaptive and live checks

Pass `sabrLiveId` as an instrumentation argument for a public broadcast.
The live test checks a dynamic Media3 window, advancing video presentation
timestamps and a seek back to the default live position. The live branch
accepts HLS first and DASH second. Each playlist and segment is checked
and routed through the instance proxy. On-demand videos use the indexed
SABR path even when their player response includes an HLS URL.

Use `sabrLongId` for a metadata-only video with alternate audio and at
least two minutes of content. The extended test selects a dub, injects
expiry during loading at or beyond 90 seconds, plays past 110 seconds and
checks the selection after seeking back. A protection response terminates
playback. The client does not attempt attestation or bypass restrictions.

The loopback renewal case uses two generated 120-second tracks. Keep the
video at 320×180 because the 32×32 clip stalled before rendering its first
frame on the Android 16 emulator. From
`android/` generate them with

```sh
ffmpeg -f lavfi -i 'color=size=320x180:rate=5:duration=120' -c:v libx264 -threads 1 -g 25 -bf 0 -movflags +frag_keyframe+empty_moov+default_base_moof+global_sidx -y app/src/androidTest/assets/sabr-long-color.mp4
ffmpeg -f lavfi -i 'anullsrc=r=44100:cl=stereo:d=120' -c:a aac -movflags +frag_keyframe+empty_moov+default_base_moof+global_sidx -frag_duration 5000000 -y app/src/androidTest/assets/sabr-long-silence.mp4
```

The fixture offers two audio languages and emits a renewal signal once
the requested segment reaches 90 seconds. The device test plays beyond
110 seconds and seeks back while retaining the alternate audio selection.

The local timeline supplies missing VOD duration before the queue validates
clip bounds or resume time. An independent clip preview resolves its own
session and inherits selected track policy. SABR WebVTT sidecars emit an
empty event at the end of the final cue to account for the Media3 1.9.3
progressive-sidecar duration inference, including seeks into that cue
while paused. Existing standard and live caption loading use their
original parsers.

The loopback DASH manifest drops expired fragments from its 30-second window
while preserving segment numbers. The test pauses behind live, waits for the
window to move, resumes and taps Go Live. The signed-in SponsorBlock journey
requires the fixture bearer token on proxy requests. Device checks also cover unsupported and
unavailable discovery, explicit Retry, clip notification bounds, SponsorBlock,
history, resume, PiP, and selected language and caption retention across
expiry during a seek.


## Playback modes

The local `playback.mode` profile setting defaults to Automatic, including
profiles upgraded from older Android releases. The shared resolver gives
standard playback priority in Automatic, attempts proxied SABR first in
Prefer SABR, and suppresses discovery in Companion only. It attempts the
eligible alternate path only for an unsupported or unavailable resolution.
HTTP 401, 403, 407, 429 and 451, instance verification, upstream
playability restrictions and UMP protection failures terminate the
resolution. Retry starts a fresh attempt with the current mode.
