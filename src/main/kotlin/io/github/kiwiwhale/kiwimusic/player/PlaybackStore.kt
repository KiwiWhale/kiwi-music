package io.github.kiwiwhale.kiwimusic.player

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.lavalink.model.LavalinkTrack
import io.github.kiwiwhale.kiwi.store.Store
import kotlinx.serialization.json.*

data class SavedTrack(val uri: String, val requester: String?)

/** What was playing in one server, enough to start it again after a restart. */
data class Snapshot(
    val voiceChannelId: String,
    val textChannelId: String,
    val positionMs: Long,
    val paused: Boolean,
    val volume: Int,
    val loop: String,
    val savedAt: Long,
    /** The current song first. */
    val tracks: List<SavedTrack>,
) {
    fun encode(): String = buildJsonObject {
        put("voice", voiceChannelId)
        put("text", textChannelId)
        put("position", positionMs)
        put("paused", paused)
        put("volume", volume)
        put("loop", loop)
        put("savedAt", savedAt)
        putJsonArray("tracks") {
            tracks.forEach { track ->
                addJsonObject {
                    put("uri", track.uri)
                    track.requester?.let { put("by", it) }
                }
            }
        }
    }.toString()

    companion object {
        /** Null for anything that cannot be read. */
        fun decode(text: String): Snapshot? = runCatching {
            val json = Json.parseToJsonElement(text) as JsonObject
            fun value(key: String) = (json.getValue(key) as JsonPrimitive).content
            Snapshot(
                value("voice"), value("text"), value("position").toLong(), value("paused").toBoolean(),
                value("volume").toInt(), value("loop"), value("savedAt").toLong(),
                (json.getValue("tracks") as JsonArray).map {
                    val track = it as JsonObject
                    SavedTrack((track.getValue("uri") as JsonPrimitive).content, (track["by"] as? JsonPrimitive)?.content)
                },
            )
        }.getOrNull()
    }
}

/** Everything about playback that outlives the process. */
@Component
class PlaybackStore(private val store: Store) {
    /** Set while shutting down: leaving voice then must not forget what was playing. */
    @Volatile
    var closing = false

    fun save(guildId: String, snapshot: Snapshot) {
        if (!closing) store["music.resume.$guildId"] = snapshot.encode()
    }

    fun snapshot(guildId: String): Snapshot? = store["music.resume.$guildId"]?.let(Snapshot::decode)

    fun forget(guildId: String) {
        if (!closing) store.remove("music.resume.$guildId")
    }

    fun autoplay(guildId: String): Boolean = store["music.autoplay.$guildId"] == "true"

    fun setAutoplay(guildId: String, enabled: Boolean) {
        if (enabled) store["music.autoplay.$guildId"] = true else store.remove("music.autoplay.$guildId")
    }

    fun offset(guildId: String, track: LavalinkTrack): Long = store[offsetKey(guildId, track)]?.toLongOrNull() ?: 0

    fun setOffset(guildId: String, track: LavalinkTrack, milliseconds: Long) {
        val key = offsetKey(guildId, track)
        if (milliseconds == 0L) store.remove(key) else store[key] = milliseconds
    }

    private fun offsetKey(guildId: String, track: LavalinkTrack) =
        "music.offset.$guildId.${track.uri ?: "${track.source}:${track.title}"}"
}
