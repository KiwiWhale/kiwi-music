package io.github.kiwiwhale.kiwimusic.command

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.annotation.Command
import io.github.kiwiwhale.kiwi.discord.annotation.GuildOnly
import io.github.kiwiwhale.kiwi.discord.context.CommandContext
import io.github.kiwiwhale.kiwi.discord.message.Markdown
import io.github.kiwiwhale.kiwi.discord.message.OutgoingMessage
import io.github.kiwiwhale.kiwi.discord.message.message
import io.github.kiwiwhale.kiwimusic.card.Notice
import io.github.kiwiwhale.kiwimusic.card.QueueCard
import io.github.kiwiwhale.kiwimusic.player.PlayerControls
import io.github.kiwiwhale.kiwimusic.player.PlayerManager

@Component
class QueueCommands(private val players: PlayerManager, private val controls: PlayerControls) {
    @GuildOnly @Command("queue list", "대기열 보기")
    fun list(context: CommandContext): OutgoingMessage {
        val player = players.session(context.guildId!!)?.player
        val current = player?.current ?: return Notice.of("!!대기열이 비어 있어요", private = true)
        return message(QueueCard.page(current, player.upcoming, 0))
    }

    @GuildOnly @Command("queue remove", "대기열에서 곡 삭제")
    suspend fun remove(context: CommandContext, number: Int) = controls.run(context) {
        it.player.remove(number - 1)?.let { track -> "대기열에서 삭제했어요\n${Markdown.escape(track.title)}" } ?: "!!해당 번호의 곡이 없어요"
    }

    @GuildOnly @Command("queue move", "대기열 순서 변경")
    suspend fun move(context: CommandContext, from: Int, to: Int) = controls.run(context) {
        if (it.player.move(from - 1, to - 1)) "${from}번 곡을 ${to}번으로 옮겼어요" else "!!해당 번호의 곡이 없어요"
    }

    @GuildOnly @Command("queue shuffle", "대기열 셔플")
    suspend fun shuffle(context: CommandContext) = controls.shuffle(context)

    @GuildOnly @Command("queue clear", "현재 곡을 제외하고 대기열 비우기")
    suspend fun clear(context: CommandContext) = controls.run(context) {
        while (it.player.remove(0) != null) {
            // 대기열 제거
        }
        "대기열을 비웠어요"
    }
}
