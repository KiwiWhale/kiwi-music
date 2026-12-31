package io.github.kiwiwhale.kiwimusic.player

import io.github.kiwiwhale.kiwimusic.util.loopName
import io.github.kiwiwhale.kiwimusic.card.Notice
import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.context.InteractionContext
import io.github.kiwiwhale.kiwi.discord.music.LoopMode
import kotlin.time.Duration

/** Checks who may control the player, then answers privately. Used by commands and buttons. */
@Component
class PlayerControls(private val players: PlayerManager, private val voice: VoiceAccess) {
    suspend fun run(context: InteractionContext, action: suspend (Session) -> String) {
        val guildId = context.guildId ?: return
        val session = players.session(guildId)
        val answer = when {
            session?.player?.current == null -> "!!재생 중인 곡이 없어요"
            !voice.sharesChannel(guildId, context.user.id) -> "!!같은 음성 채널에 들어와 주세요"
            else -> action(session)
        }
        context.reply(Notice.of(answer, private = true))
    }

    suspend fun togglePause(context: InteractionContext) = run(context) {
        if (it.player.isPaused) resume(it) else pause(it)
    }

    suspend fun pause(session: Session): String {
        session.player.pause()
        return "일시정지했어요"
    }

    suspend fun resume(session: Session): String {
        session.player.resume()
        return "다시 재생해요"
    }

    suspend fun setVolume(context: InteractionContext, input: String) = run(context) {
        val value = input.trim().removeSuffix("%").toIntOrNull()
        if (value == null || value !in 0..150) "!!0~150 사이의 숫자를 입력해 주세요"
        else {
            it.player.setVolume(value)
            "볼륨 $value%"
        }
    }

    suspend fun restart(context: InteractionContext) = run(context) {
        it.player.seek(Duration.ZERO)
        it.jump(0)
        "처음부터 다시 재생해요"
    }

    suspend fun skip(context: InteractionContext) = run(context) {
        it.player.skip()
        "곡을 건너뛰었어요"
    }

    suspend fun stop(context: InteractionContext) = run(context) {
        it.stoppedByUser = true
        it.player.stop()
        "재생을 정지했어요\n대기열도 비웠어요."
    }

    suspend fun shuffle(context: InteractionContext) = run(context) {
        it.player.shuffle()
        "대기열을 셔플했어요"
    }

    suspend fun cycleLoop(context: InteractionContext) = run(context) {
        it.player.loop = LoopMode.entries[(it.player.loop.ordinal + 1) % LoopMode.entries.size]
        "${loopName(it.player.loop.name)}"
    }
}
