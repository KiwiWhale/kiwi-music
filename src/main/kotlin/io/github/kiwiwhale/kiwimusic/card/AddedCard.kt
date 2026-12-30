package io.github.kiwiwhale.kiwimusic.card

import io.github.kiwiwhale.kiwi.discord.message.OutgoingMessage
import io.github.kiwiwhale.kiwi.discord.message.message
import io.github.kiwiwhale.kiwimusic.panel.Theme
import io.github.kiwiwhale.kiwimusic.player.Answer
import io.github.kiwiwhale.kiwimusic.util.Fit
import io.github.kiwiwhale.kiwimusic.util.Songs

/** The reply to a song request. Anything that went wrong stays a plain [Notice]. */
object AddedCard {
    fun of(answer: Answer, userId: String, private: Boolean = false): OutgoingMessage {
        val song = answer.added ?: return Notice.of(answer.text, private)
        val name = Songs.plain(Fit.cut(song.title, 60))
        val title = song.url?.let { "[$name](<$it>)" } ?: name
        val body = "-# ${song.status}\n### $title\n${Songs.plain(Fit.cut(song.artist, 40))} · ${song.length}"
        val requester = "-# 신청자 <@$userId>"
        return message {
            ephemeral = private
            container(accent = Theme.GREEN) {
                val art = song.artwork
                if (art != null) section(body, requester, thumbnail = art) else {
                    text(body)
                    text(requester)
                }
            }
        }
    }
}
