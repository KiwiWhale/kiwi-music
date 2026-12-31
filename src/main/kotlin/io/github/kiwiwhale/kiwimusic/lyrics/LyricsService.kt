package io.github.kiwiwhale.kiwimusic.lyrics

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwimusic.config.MusicConfig
import io.github.kiwiwhale.kiwimusic.lyrics.provider.BetterLyrics
import io.github.kiwiwhale.kiwimusic.lyrics.provider.LrcLib
import io.github.kiwiwhale.kiwimusic.lyrics.provider.LyricsPlus
import io.github.kiwiwhale.kiwimusic.lyrics.provider.NetEase
import io.github.kiwiwhale.kiwimusic.lyrics.provider.SimpMusic
import io.github.kiwiwhale.kiwimusic.lyrics.provider.LyricsProvider
import io.github.kiwiwhale.kiwimusic.lyrics.provider.Unison
import kotlinx.coroutines.*

/** Asks each provider in turn, preferring timed lyrics, and remembers the answers. */
@Component
class LyricsService(config: MusicConfig) {
    // In order of preference. The first timed answer wins.
    private val providers: List<LyricsProvider> = listOfNotNull(
        LrcLib(),
        Unison(),
        SimpMusic().takeIf { config.simpMusic },
        BetterLyrics(config.betterLyricsUrl, config.betterLyricsKey).takeIf { config.betterLyrics },
        config.lyricsPlusUrl.takeIf { it.isNotBlank() }?.let(::LyricsPlus),
        NetEase().takeIf { config.netEase },
    )

    private val cache = object : LinkedHashMap<SongQuery, Lyrics?>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<SongQuery, Lyrics?>) = size > 300
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun find(query: SongQuery): Lyrics? {
        synchronized(cache) { if (query in cache) return cache[query] }
        var plainOnly: Lyrics? = null
        var failed = false
        // Everyone is asked at once; the answers are still taken in order of preference.
        val asked = providers.map { provider -> scope.async { ask(provider, query) } }
        try {
            for (answer in asked) {
                val (found, broke) = answer.await()
                failed = failed || broke
                if (found == null) continue
                if (found.synced) {
                    report(query, found)
                    return remember(query, found)
                }
                if (plainOnly == null) plainOnly = found
            }
        } finally {
            asked.forEach { it.cancel() }
        }
        report(query, plainOnly)
        // A miss caused by an outage is not remembered.
        return if (failed) plainOnly else remember(query, plainOnly)
    }

    /** The lyrics, and whether the provider failed rather than had none. */
    private suspend fun ask(provider: LyricsProvider, query: SongQuery): Pair<Lyrics?, Boolean> = try {
        provider.find(query) to false
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        System.err.println("${provider::class.simpleName}: ${e.message}")
        null to true
    }

    private fun report(query: SongQuery, lyrics: Lyrics?) {
        val result = lyrics?.let { it.source + if (it.synced) "" else " (시간 정보 없음)" } ?: "못 찾음"
        println("[가사] ${query.artist} - ${query.title} -> $result")
    }

    private fun remember(query: SongQuery, lyrics: Lyrics?): Lyrics? {
        synchronized(cache) { cache[query] = lyrics }
        return lyrics
    }
}
