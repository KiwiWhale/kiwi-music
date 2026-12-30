package io.github.kiwiwhale.kiwimusic.profile

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.annotation.Subscribe
import io.github.kiwiwhale.kiwi.discord.client.DiscordClient
import io.github.kiwiwhale.kiwi.discord.event.Ready
import io.github.kiwiwhale.kiwi.store.Store
import io.github.kiwiwhale.kiwimusic.config.MusicConfig
import io.github.kiwiwhale.kiwimusic.util.Resources
import io.github.kiwiwhale.kiwimusic.util.quietly
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.*

/** "About me" on the bot's profile. Discord allows 400 characters. */
private val DESCRIPTION = """
    **Kiwi Music**

    `/play` 곡 재생
    `/channel setup` 전용 채널
    `/help` 사용법
""".trimIndent()

/** Raise this after changing the text or the images, so they are sent again. */
private const val VERSION = "4"

/** Gives the bot its description, avatar and banner once. MUSIC_APPLY_PROFILE=false turns it off. */
@Component
class ProfileSetup(private val client: DiscordClient, private val store: Store, private val config: MusicConfig) {
    @Subscribe
//    suspend fun onReady(event: Ready) {
    suspend fun onReady(event: Ready) {
        if (!config.applyProfile) return
        step("description") { client.editApplication(DESCRIPTION) }
        step("avatar") { client.editMe(avatar = Resources.bytes("profile/avatar.png")) }
        step("banner") {
            val image = Base64.getEncoder().encodeToString(Resources.bytes("profile/banner.png"))
            client.request("PATCH", "/users/@me", buildJsonObject { put("banner", "data:image/png;base64,$image") })
        }
    }

    /** Each part is remembered on its own, so one refusal does not repeat the others. */
    private suspend fun step(name: String, apply: suspend () -> Unit) {
        val key = "music.profile.$name"
        if (store[key] == VERSION) return
        quietly("Profile $name") {
            apply()
            store[key] = VERSION
        }
    }
}
