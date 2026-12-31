package io.github.kiwiwhale.kiwimusic.lyrics

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwimusic.lyrics.provider.Http
import io.github.kiwiwhale.kiwimusic.util.SongClock
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.*

/** https://sponsor.ajay.app : which parts of a video viewers have marked as not music. */
@Component
class NonMusic {
    /** In milliseconds, in order. Empty when nothing is known. */
    suspend fun find(videoId: String): List<LongRange> = try {
        val url = Http.url("https://sponsor.ajay.app/api/skipSegments", "videoID" to videoId, "category" to "music_offtopic")
        read(Http.json(url, alsoMissing = setOf(400)))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        System.err.println("SponsorBlock: ${e.message}")
        emptyList()
    }

    fun read(response: JsonElement?): List<LongRange> {
        val ranges = (response as? JsonArray).orEmpty().mapNotNull { item ->
            val segment = (item as? JsonObject)?.get("segment") as? JsonArray ?: return@mapNotNull null
            val (from, to) = segment.map { (it as JsonPrimitive).doubleOrNull ?: return@mapNotNull null }
                .takeIf { it.size == 2 } ?: return@mapNotNull null
            (from * 1000).toLong()..(to * 1000).toLong()
        }.filter { it.last > it.first }.sortedBy { it.first }
        // Overlapping marks must not be counted twice.
        val merged = ArrayList<LongRange>()
        for (range in ranges) {
            val last = merged.lastOrNull()
            if (last != null && range.first <= last.last) merged[merged.lastIndex] = last.first..maxOf(last.last, range.last)
            else merged.add(range)
        }
        // A second or two is not worth moving the lyrics for.
        return if (SongClock.total(merged) < 2_000) emptyList() else merged
    }
}
