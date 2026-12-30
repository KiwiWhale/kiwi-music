package io.github.kiwiwhale.kiwimusic.panel

import io.github.kiwiwhale.kiwi.annotation.Component
import io.github.kiwiwhale.kiwi.discord.annotation.Subscribe
import io.github.kiwiwhale.kiwi.discord.client.DiscordClient
import io.github.kiwiwhale.kiwimusic.util.quietly
import java.awt.BasicStroke
import java.awt.Color
import java.awt.RenderingHints
import java.awt.geom.Path2D
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.util.concurrent.ConcurrentHashMap
import javax.imageio.ImageIO

/** White player icons, uploaded once as the bot's own emoji. */
object Icons {
    val names = listOf("loop", "loop_one", "prev", "play", "pause", "next", "shuffle")
    private val uploaded = ConcurrentHashMap<String, String>()

    /** Null until uploaded; the button then shows a word instead. */
    fun of(name: String): String? = uploaded[name]

    fun remember(name: String, format: String) { uploaded[name] = format }

    fun emojiName(name: String) = "kiwi_$name"

    fun png(name: String): ByteArray {
        val image = BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB)
        val g = image.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)
        g.color = Color.WHITE
        g.stroke = BasicStroke(11f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        fun shape(vararg p: Int) {
            val path = Path2D.Double()
            path.moveTo(p[0].toDouble(), p[1].toDouble())
            for (i in 2 until p.size step 2) path.lineTo(p[i].toDouble(), p[i + 1].toDouble())
            path.closePath()
            g.fill(path)
        }
        when (name) {
            "play" -> shape(36, 20, 108, 64, 36, 108)
            "pause" -> { g.fillRoundRect(30, 20, 24, 88, 10, 10); g.fillRoundRect(74, 20, 24, 88, 10, 10) }
            "prev" -> { g.fillRoundRect(22, 26, 16, 76, 8, 8); shape(108, 26, 44, 64, 108, 102) }
            "next" -> { g.fillRoundRect(90, 26, 16, 76, 8, 8); shape(20, 26, 84, 64, 20, 102) }
            "loop", "loop_one" -> {
                g.drawArc(16, 34, 60, 60, 90, 180)
                g.drawArc(52, 34, 60, 60, 270, 180)
                g.drawLine(46, 34, 72, 34)
                g.drawLine(56, 94, 82, 94)
                shape(68, 16, 92, 34, 68, 52)
                shape(60, 76, 36, 94, 60, 112)
                if (name == "loop_one") { g.drawLine(66, 52, 66, 76); g.drawLine(66, 52, 58, 58) }
            }
            "shuffle" -> {
                g.drawPolyline(intArrayOf(18, 38, 80, 98), intArrayOf(38, 38, 92, 92), 4)
                g.drawPolyline(intArrayOf(18, 38, 80, 98), intArrayOf(92, 92, 38, 38), 4)
                shape(92, 20, 116, 38, 92, 56)
                shape(92, 74, 116, 92, 92, 110)
            }
        }
        g.dispose()
        return ByteArrayOutputStream().also { ImageIO.write(image, "png", it) }.toByteArray()
    }
}

@Component
class IconSetup(private val client: DiscordClient) {
    @Subscribe
//    suspend fun onReady(event: Ready) {
    suspend fun onReady() {
        quietly("Icons") {
            val existing = client.applicationEmojis().associateBy { it.name }
            for (name in Icons.names) {
                val emoji = existing[Icons.emojiName(name)]
                    ?: client.createApplicationEmoji(Icons.emojiName(name), Icons.png(name))
                Icons.remember(name, emoji.format)
            }
        }
    }
}
