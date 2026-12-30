package io.github.kiwiwhale.kiwimusic.channel

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.store.Store

data class MusicChannel(val channelId: String, val panelId: String)

/** Which channel of each server is its music channel. Survives restarts. */
@Component
class MusicChannels(private val store: Store) {
    private fun key(guildId: String) = "music.channel.$guildId"

    fun get(guildId: String): MusicChannel? =
        store[key(guildId)]?.split(':')?.takeIf { it.size == 2 }?.let { MusicChannel(it[0], it[1]) }

    fun set(guildId: String, channel: MusicChannel) {
        store[key(guildId)] = "${channel.channelId}:${channel.panelId}"
    }

    fun remove(guildId: String) = store.remove(key(guildId))
}
