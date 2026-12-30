package io.github.kiwiwhale.kiwimusic.player

import io.github.kiwiwhale.kiwi.lavalink.Lavalink
import io.github.kiwiwhale.kiwi.lavalink.model.LavalinkTrack
import io.github.kiwiwhale.kiwi.lavalink.model.LoadResult
import io.github.kiwiwhale.kiwimusic.util.Ranking
import io.github.kiwiwhale.kiwimusic.util.Songs

/** Loads a link or a search, with search results in order of how likely they are the original. */
suspend fun Lavalink.find(identifier: String): LoadResult {
    val result = load(identifier)
    val ordered = if (result is LoadResult.Search) {
        LoadResult.Search(Ranking.order(result.tracks, identifier.substringAfter(':')))
    } else result
    val outcome = if (ordered is LoadResult.Failed) "실패: ${ordered.message}" else ordered.first?.title ?: "결과 없음"
    println("[검색] $identifier -> $outcome")
    return ordered
}

/** A search result may lack its length; loading the video itself usually has it. */
suspend fun Lavalink.complete(track: LavalinkTrack): LavalinkTrack {
    val uri = track.uri
    if (uri == null || track.isStream || Songs.length(track) != null) return track
    val full = (load(uri) as? LoadResult.Single)?.track
    return full?.takeIf { Songs.length(it) != null } ?: track
}
