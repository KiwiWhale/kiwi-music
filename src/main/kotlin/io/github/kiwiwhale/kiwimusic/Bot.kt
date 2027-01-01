package io.github.kiwiwhale.kiwimusic

import kotlin.time.Duration.Companion.seconds
import io.github.kiwiwhale.kiwi.annotation.KiwiApplication
import io.github.kiwiwhale.kiwi.discord.bot.ActivityType
import io.github.kiwiwhale.kiwi.discord.entity.Intent
import io.github.kiwiwhale.kiwi.discord.entity.Permission
import io.github.kiwiwhale.kiwi.kiwi
import io.github.kiwiwhale.kiwimusic.presence.StatusUpdater

@KiwiApplication
class KiwiMusic

fun main() {
    // Pictures are drawn without a screen (and without a Dock icon on a Mac).
    System.setProperty("java.awt.headless", "true")
    kiwi<KiwiMusic> {
        // Needed to know which voice channel a member is in.
        intents += Intent.GUILD_VOICE_STATES
        // Privileged: turn on "Message Content Intent" in the Developer Portal, for the music channel.
        intents += Intent.MESSAGE_CONTENT
        intents += Intent.GUILD_MESSAGES
        // Long enough not to react to someone switching channels and back.
        aloneAfter = 1.5.seconds
        activity = StatusUpdater.WAITING
        activityType = ActivityType.CUSTOM
        // Joining voice goes through Lavalink, so kiwi cannot work these out for the invite link.
        invitePermissions += listOf(
            Permission.VIEW_CHANNEL, Permission.SEND_MESSAGES, Permission.EMBED_LINKS, Permission.ATTACH_FILES,
            Permission.READ_MESSAGE_HISTORY, Permission.CONNECT, Permission.SPEAK,
        )
    }
}
