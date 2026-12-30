package io.github.kiwiwhale.kiwimusic.card

import io.github.kiwiwhale.kiwi.discord.message.OutgoingMessage
import io.github.kiwiwhale.kiwi.discord.message.message

/**
 * A short answer as ordinary text. Help, queue and lyrics have their own cards.
 * The first line is the message, the rest is small print.
 */
object Notice {
    fun of(text: String, private: Boolean = false): OutgoingMessage = message {
        ephemeral = private
        content = layout(text)
    }

    fun layout(text: String): String {
        // "!!" marks a warning for the caller's sake; it is not shown.
        val lines = text.removePrefix("!!").lines()
        return (listOf(lines.first()) + lines.drop(1).filter { it.isNotBlank() }.map { "-# $it" }).joinToString("\n")
    }
}
