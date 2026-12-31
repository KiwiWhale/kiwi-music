package io.github.kiwiwhale.kiwimusic.command

import io.github.kiwiwhale.kiwimusic.card.AddedCard
import io.github.kiwiwhale.kiwimusic.card.Notice
import io.github.kiwiwhale.kiwimusic.panel.PlayerPanel
import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.annotation.*
import io.github.kiwiwhale.kiwi.discord.context.Choice
import io.github.kiwiwhale.kiwi.discord.context.CommandContext
import io.github.kiwiwhale.kiwi.lavalink.Lavalink
import io.github.kiwiwhale.kiwi.lavalink.model.LoadResult
import io.github.kiwiwhale.kiwi.discord.message.OutgoingMessage
import io.github.kiwiwhale.kiwimusic.panel.PanelPublisher
import io.github.kiwiwhale.kiwimusic.player.find
import io.github.kiwiwhale.kiwimusic.player.PlayService
import io.github.kiwiwhale.kiwimusic.player.PlayerManager
import io.github.kiwiwhale.kiwimusic.player.VoiceAccess
import io.github.kiwiwhale.kiwimusic.util.Songs
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

@Component
class PlayCommands(
    private val lavalink: Lavalink,
    private val playService: PlayService,
    private val players: PlayerManager,
    private val voice: VoiceAccess,
    private val panels: PanelPublisher,
) {
    @GuildOnly
    @Command("play", "곡 제목이나 링크로 재생")
    suspend fun play(context: CommandContext, query: String): OutgoingMessage {
        context.defer()
        val answer = playService.play(context.guildId!!, context.user.id, context.channelId!!, query)
        return AddedCard.of(answer, context.user.id)
    }

    /** Suggestions while typing. The chosen value is the video's link. */
    @Autocomplete("play", "query")
    suspend fun suggest(input: String): List<Choice> {
        if (input.length < 2 || "://" in input) return emptyList()
        // Discord drops answers that take more than 3 seconds.
        val result = withTimeoutOrNull(2_000.milliseconds) { lavalink.find("ytsearch:$input") }
        return (result as? LoadResult.Search)?.tracks.orEmpty()
            .filter { track -> track.uri != null && track.uri!!.length <= 100 }
            .take(10)
            .map { Choice("${Songs.title(it)} · ${Songs.artist(it)}".take(100), it.uri!!) }
    }

    @GuildOnly
    @Command("now", "플레이어 다시 불러오기")
    suspend fun now(context: CommandContext): OutgoingMessage {
        val guildId = context.guildId!!
        val session = players.session(guildId)
        val track = session?.track ?: return Notice.of("!!재생 중인 곡이 없어요", private = true)
        session.textChannelId = context.channelId!!
        val position = session.position()
        panels.repost(guildId, session.textChannelId, PlayerPanel.view(session, track, position, PlayerPanel.lineAt(session, position)))
        return Notice.of("플레이어를 다시 불러왔어요", private = true)
    }

    @GuildOnly
    @Command("leave", "음성 채널에서 나가기")
    suspend fun leave(context: CommandContext): OutgoingMessage {
        val guildId = context.guildId!!
        if (voice.botChannel(guildId) == null) return Notice.of("!!음성 채널에 있지 않아요", private = true)
        if (!voice.sharesChannel(guildId, context.user.id)) return Notice.of("!!같은 음성 채널에 들어와 주세요", private = true)
        players.leave(guildId)
        return Notice.of("음성 채널에서 나갔어요")
    }
}
