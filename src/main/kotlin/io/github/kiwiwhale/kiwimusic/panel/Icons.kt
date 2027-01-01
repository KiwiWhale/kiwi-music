package io.github.kiwiwhale.kiwimusic.panel

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.emoji.Emojis

/** The white player icons of `resources/emojis`, which kiwi uploads as the bot's own. */
object Icons {
    @Volatile
    internal var emojis: Emojis? = null

    /** Null until uploaded; the button then shows a word instead. */
    fun of(name: String): String? = emojis?.of("kiwi_$name")
}

@Component
class IconSetup(emojis: Emojis) {
    init {
        Icons.emojis = emojis
    }
}
