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
import java.util.Base64

/** "About me" on the bot's profile. Discord allows 400 characters. */
private val DESCRIPTION = """
    **Kiwi Music**
    노래를 틀면 가사가 따라와요.

    음성 채널에 들어가 전용 채널에 제목이나 링크를 보내면 재생돼요.
    대기열, 반복, 셔플, 볼륨은 버튼으로 바꿀 수 있어요.
""".trimIndent()

/** Raise this after changing the text or the images, so they are sent again. */
private const val VERSION = "5"

/** Gives the bot its description, avatar and banner once. MUSIC_APPLY_PROFILE=false turns it off. */
@Component
class ProfileSetup(private val client: DiscordClient, private val store: Store, private val config: MusicConfig) {
    @Subscribe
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
