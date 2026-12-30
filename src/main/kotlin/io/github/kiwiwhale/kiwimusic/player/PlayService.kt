package io.github.kiwiwhale.kiwimusic.player

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.lavalink.Lavalink
import io.github.kiwiwhale.kiwi.lavalink.model.LoadResult
import io.github.kiwiwhale.kiwimusic.link.LinkResolver
import io.github.kiwiwhale.kiwimusic.util.LinkPolicy
import io.github.kiwiwhale.kiwimusic.util.Songs
import io.github.kiwiwhale.kiwimusic.util.TimeFormat
import kotlinx.coroutines.CancellationException

private const val QUEUE_LIMIT = 500

/** What to tell the user: a plain notice, or the song that was just added. */
data class Answer(val text: String, val added: Added? = null)

data class Added(
    val status: String,
    val title: String,
    val url: String?,
    val artist: String,
    val length: String,
    val artwork: String?,
)

/** Shared by /play and messages in the music channel. */
@Component
class PlayService(
    private val lavalink: Lavalink,
    private val players: PlayerManager,
    private val voice: VoiceAccess,
    private val links: LinkResolver,
) {
    suspend fun play(guildId: String, userId: String, textChannelId: String, query: String): Answer = try {
        request(guildId, userId, textChannelId, query)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        System.err.println("Play failed: ${e.message ?: e.javaClass.simpleName}")
        problem("음악 서버에 연결할 수 없어요", "잠시 뒤 다시 시도해 주세요.")
    }

    private suspend fun request(guildId: String, userId: String, textChannelId: String, query: String): Answer {
        val userChannel = voice.userChannel(guildId, userId) ?: return problem("음성 채널에 먼저 들어가 주세요")
        val botChannel = voice.botChannel(guildId)
        if (botChannel != null && botChannel != userChannel) return problem("다른 음성 채널에서 재생 중이에요")
        val identifier = if (LinkPolicy.isForeign(query)) {
            links.resolve(query.trim()) ?: return problem("링크에서 곡을 찾지 못했어요", "곡 제목으로 검색해 보세요.")
        } else {
            LinkPolicy.identifier(query) ?: return problem("지원하지 않는 링크예요")
        }

        val queued = players.session(guildId)?.player?.upcoming?.size ?: 0
        if (queued >= QUEUE_LIMIT) return problem("대기열이 가득 찼어요")
        val tracks = when (val result = lavalink.find(identifier)) {
            is LoadResult.Playlist -> result.tracks.take(minOf(100, QUEUE_LIMIT - queued))
            is LoadResult.Failed -> return problem("곡을 불러오지 못했어요", result.message.replace('\n', ' '))
            else -> listOfNotNull(result.first?.let { lavalink.complete(it) })
        }
        if (tracks.isEmpty()) return problem("검색 결과가 없어요", "제목과 가수를 함께 적어 보세요.")

        val player = lavalink.join(guildId, userChannel)
        val session = players.open(player, textChannelId)
        tracks.forEach { session.requesters[it.encoded] = userId }
        val starts = player.current == null
        val place = player.upcoming.size + 1
        player.playAll(tracks)
        val first = tracks[0]
        val status = when {
            tracks.size > 1 -> "${tracks.size}곡을 대기열에 추가"
            starts -> "바로 재생"
            else -> "대기열 ${place}번에 추가"
        }
        val added = Added(
            status = status,
            title = Songs.title(first),
            url = first.uri,
            artist = Songs.artist(first),
            length = if (first.isStream) "LIVE" else Songs.length(first)?.let(TimeFormat::time) ?: "-:--",
            artwork = first.artworkUrl,
        )
        return Answer(status, added)
    }

    private fun problem(title: String, hint: String = "") = Answer("!!$title\n$hint")
}
