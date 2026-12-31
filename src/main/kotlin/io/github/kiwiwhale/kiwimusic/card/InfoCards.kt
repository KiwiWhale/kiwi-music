package io.github.kiwiwhale.kiwimusic.card

import io.github.kiwiwhale.kiwi.discord.message.ButtonStyle
import io.github.kiwiwhale.kiwi.discord.message.OutgoingMessage
import io.github.kiwiwhale.kiwi.discord.message.message
import io.github.kiwiwhale.kiwimusic.panel.Theme

object InfoCards {
    fun help(): OutgoingMessage = message {
        ephemeral = true
        container(accent = Theme.GREEN) {
            text("### 사용법\n음성 채널에 들어간 뒤 `/play`에 곡 제목이나 링크를 입력하세요.")
            separator()
            text("**재생**\n`/play` 곡 재생\n`/pause` 일시정지 · `/skip` 건너뛰기 · `/stop` 정지\n`/now` 플레이어 다시 불러오기 · `/leave` 나가기")
            text("**조절**\n`/volume` 볼륨 · `/loop` 반복 · `/seek` 위치 이동\n`/autoplay` 대기열이 끝나면 자동 재생")
            text("**대기열**\n`/queue list` 보기 · `/queue shuffle` 셔플\n`/queue move` 순서 변경 · `/queue remove` 삭제 · `/queue clear` 비우기")
            text("**가사**\n`/lyrics show` 전체 가사 · `/lyrics sync` 싱크 조절")
            separator()
            text("-# `/channel setup`으로 전용 채널을 만들면 제목만 입력해도 재생돼요.")
        }
    }

    fun about(servers: Int): OutgoingMessage = message {
        container(accent = Theme.GREEN) {
            text("### Kiwi Music\n재생 중인 곡의 가사를 함께 보여 주는 음악 봇이에요.")
            text("-# 서버 ${servers}곳에서 사용 중")
            row {
                button("music:help", "사용법", ButtonStyle.SECONDARY)
            }
        }
    }
}
