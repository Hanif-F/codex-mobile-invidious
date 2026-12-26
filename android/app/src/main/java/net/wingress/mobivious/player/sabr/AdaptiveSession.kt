package net.wingress.mobivious.player.sabr

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import net.wingress.mobivious.data.ApiContext
import net.wingress.mobivious.data.InstanceAccess

internal class IndexedTrack(val format: SabrFormat, val index: SegmentIndex, val id: Int = format.itag) {
    // Only include whole indexed segments retained in the player's forward buffer.
    fun buffered(positionMs: Long, endMs: Long): BufferedRange? {
        val first = index.segments.firstOrNull { it.startMs >= positionMs } ?: return null
        val last = index.segments.lastOrNull { it.endMs <= endMs } ?: return null
        if (last.sequence < first.sequence) return null
        return BufferedRange(format, first.startMs, last.endMs - first.startMs, first.sequence..last.sequence)
    }

    fun compatible(other: IndexedTrack) = id == other.id && format.itag == other.format.itag &&
        format.lastModified == other.format.lastModified && format.xtags == other.format.xtags &&
        index.init.contentEquals(other.index.init) && index.segments.size == other.index.segments.size &&
        index.segments.indices.all { i ->
            val segment = index.segments[i]
            val next = other.index.segments[i]
            segment.startMs == next.startMs && segment.endMs == next.endMs && segment.size == next.size
        }
}

internal class IndexedTracks(val tracks: List<IndexedTrack>, val client: SabrClient)

internal suspend fun SabrSession.initialize(app: android.content.Context, context: ApiContext, access: InstanceAccess, current: () -> Boolean): IndexedTracks {
    val selected = formats.renditions { deviceSupports(app, it) }
    val client = SabrClient(this, selected.first(), selected.first { !it.audio }, context, access, current)
    val tracks = selected.mapIndexedNotNull { i, track ->
        try {
            IndexedTrack(track, client.initialize(track), i + 1)
        } catch (_: InvalidIndex) {
            null // Isolate malformed codec variants without swallowing access or renewal errors.
        }
    }
    valid(tracks.any { it.format.audio } && tracks.any { !it.format.audio })
    return IndexedTracks(tracks, client)
}

// A single renewal budget covers initialization and both chunk loaders. Replacing this object
// on explicit Retry starts a fresh budget. Never splice a different encode into a running period.
internal class AdaptiveSession(private val discover: suspend () -> IndexedTracks) {
    private val mutex = Mutex()
    private var active: IndexedTracks? = null
    private var renewed = false
    private val delivered = mutableMapOf<Int, IntRange>()

    private suspend fun <T> request(load: suspend (IndexedTracks) -> T): T = mutex.withLock {
        try {
            load(active ?: discover().also { active = it })
        } catch (e: SabrFailure) {
            if (!e.reloadRequired || renewed) throw e
            renewed = true
            val replacement = discover()
            active?.tracks?.let { previous ->
                valid(previous.size == replacement.tracks.size)
                previous.forEachIndexed { i, track -> valid(track.compatible(replacement.tracks[i])) }
            }
            active = replacement
            load(replacement)
        }
    }

    suspend fun prepare() = request { it.tracks }

    suspend fun load(id: Int, sequence: Int, speed: Float, positionMs: Long, endMs: Long, selected: Set<Int>) =
        request { session ->
            val track = session.tracks.first { it.id == id }
            val segment = track.index.segments.getOrNull(sequence - 1) ?: throw SabrFailure("Invalid segment")
            if (net.wingress.mobivious.BuildConfig.DEBUG && SabrMediaSource.expireForTest?.invoke(segment.startMs) == true)
                throw SabrFailure("Injected expiry", reloadRequired = true)
            // A renderer can still report the previous representation during a switch.
            // Conservatively discard its range and never report a segment loaded for another encode.
            delivered.keys.removeAll { previous ->
                session.tracks.any { it.id == previous && it.id != id && it.format.audio == track.format.audio }
            }
            val ranges = session.tracks.filter { it.id in selected }
                .mapNotNull { rendition ->
                    val loaded = delivered[rendition.id] ?: return@mapNotNull null
                    rendition.buffered(positionMs, endMs)?.takeIf {
                        it.sequences.first in loaded && it.sequences.last in loaded
                    }
                }
                .filterNot { it.format === track.format && sequence in it.sequences }
            session.client.load(track.format, segment, speed, ranges).also {
                val previous = delivered[id]
                val start = if (previous != null && previous.last + 1 == sequence) previous.first else sequence
                delivered[id] = start..sequence
            }
        }
}
