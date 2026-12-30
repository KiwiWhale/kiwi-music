package io.github.kiwiwhale.kiwimusic.panel

import io.github.kiwiwhale.kiwi.discord.message.ButtonStyle
import io.github.kiwiwhale.kiwi.discord.message.OutgoingMessage
import io.github.kiwiwhale.kiwi.discord.message.message
import io.github.kiwiwhale.kiwimusic.util.Resources

/** What the music channel shows while nothing plays. */
object IdlePanel {
    fun view(): OutgoingMessage = message {
        file("banner.png", Resources.bytes("profile/banner.png"))
        container(accent = Theme.GREEN) {
            gallery("attachment://banner.png")
            text("## 오늘의 첫 곡을 기다려요\n음성 채널에 들어가서 **듣고 싶은 곡**을 여기에 적어 주세요.")
            row {
                button("music:add", "곡 추가", ButtonStyle.SUCCESS)
                button("music:help", "사용법", ButtonStyle.SECONDARY)
            }
        }
    }
}
