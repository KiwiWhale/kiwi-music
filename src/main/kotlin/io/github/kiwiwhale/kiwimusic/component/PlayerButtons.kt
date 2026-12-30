package io.github.kiwiwhale.kiwimusic.component

import io.github.kiwiwhale.kiwimusic.card.AddedCard
import io.github.kiwiwhale.kiwimusic.card.Notice
import io.github.kiwiwhale.kiwimusic.card.QueueCard
import io.github.kiwiwhale.kiwimusic.card.LyricsCard
import io.github.kiwiwhale.kiwimusic.card.InfoCards
import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.annotation.Button
import io.github.kiwiwhale.kiwi.discord.annotation.Modal
import io.github.kiwiwhale.kiwi.discord.bot.DiscordBot
import io.github.kiwiwhale.kiwi.discord.context.ComponentContext
import io.github.kiwiwhale.kiwi.discord.context.ModalContext
import io.github.kiwiwhale.kiwimusic.player.PlayService
import io.github.kiwiwhale.kiwimusic.player.PlayerControls
import io.github.kiwiwhale.kiwimusic.player.PlayerManager

@Component
class PlayerButtons(
    private val controls: PlayerControls,
    private val players: PlayerManager,
    private val playService: PlayService,
    private val bot: DiscordBot,
) {
    @Button("music:pause") suspend fun pause(context: ComponentContext) = controls.togglePause(context)
    @Button("music:skip") suspend fun skip(context: ComponentContext) = controls.skip(context)
    @Button("music:stop") suspend fun stop(context: ComponentContext) = controls.stop(context)
    @Button("music:shuffle") suspend fun shuffle(context: ComponentContext) = controls.shuffle(context)
    @Button("music:loop") suspend fun loop(context: ComponentContext) = controls.cycleLoop(context)
    @Button("music:restart") suspend fun restart(context: ComponentContext) = controls.restart(context)

    // A form has to be the first answer, so nothing slow comes before it.
    @Button("music:volume")
    suspend fun volume(context: ComponentContext) {
        val now = context.guildId?.let(players::session)?.player?.volume ?: 100
        context.showModal("music:volume", "볼륨 조절") {
            short("volume", "볼륨 (0~150)", value = now.toString(), maxLength = 3)
        }
    }

    @Modal("music:volume")
    suspend fun volumeSent(context: ModalContext, volume: String) = controls.setVolume(context, volume)

    @Button("music:add")
    suspend fun add(context: ComponentContext) {
        context.showModal("music:add", "곡 추가") {
            short("query", "곡 제목이나 링크", maxLength = 200)
        }
    }

    @Modal("music:add")
    suspend fun addSent(context: ModalContext, query: String) {
        context.defer(ephemeral = true)
        val answer = playService.play(context.guildId!!, context.user.id, context.channelId!!, query)
        context.reply(AddedCard.of(answer, context.user.id, private = true))
    }
    @Button("music:help") suspend fun help(context: ComponentContext) = context.reply(InfoCards.help())

    @Button("music:queue:{page}")
    suspend fun queue(context: ComponentContext, page: Int) {
        val player = context.guildId?.let(players::session)?.player
        val current = player?.current
            ?: return context.reply(Notice.of("!!대기열이 비어 있어요", private = true))
        val view = QueueCard.page(current, player.upcoming, page)
        // Turn the page of our own private list; from the player, open a new one.
        if (context.message?.isEphemeral == true) context.update(view) else context.reply(view)
    }

    @Button("music:lyrics:{page}")
    suspend fun lyrics(context: ComponentContext, page: Int) {
        val session = context.guildId?.let(players::session)
        val track = session?.track
        val lyrics = session?.lyrics
        if (track == null || lyrics == null) return context.reply(Notice.of("!!표시할 가사가 없어요", private = true))
        val view = LyricsCard.page(track, lyrics, page)
        if (context.message?.isEphemeral == true) context.update(view) else context.reply(view)
    }
}
