package io.github.kiwiwhale.kiwimusic.panel

import java.awt.*
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

/** What the picture at the top of the panel says. */
data class PlayerFrame(
    val title: String,
    val artist: String,
    val cover: BufferedImage?,
    val position: Long,
    /** Null for a live stream or an unknown length. */
    val length: Long?,
    val before: String,
    val now: String,
    val after: String,
    val paused: Boolean,
    val live: Boolean,
)

/** Draws the cover, song, lyrics and progress as one picture, so size and color are ours. */
object PlayerImage {
    // Shown across the whole panel, at a little over half this size.
    private const val CARD = 1000
    private const val HEIGHT = 672
    private const val LEFT = 48
    private const val RIGHT = CARD - 48
    private const val COVER = 224
    private const val BAR = 574

    private val background = Color(24, 27, 32)
    private val bright = Color(242, 243, 245)
    private val soft = Color(181, 186, 193)
    private val faint = Color(110, 114, 122)
    private val track = Color(70, 74, 82)

    // Fonts with Korean, in the order they are likely to be installed.
    private val family: String by lazy {
        val installed = GraphicsEnvironment.getLocalGraphicsEnvironment().availableFontFamilyNames.toSet()
        listOf("Apple SD Gothic Neo", "Noto Sans CJK KR", "NanumGothic", "Malgun Gothic")
            .firstOrNull { it in installed } ?: Font.SANS_SERIF
    }

    fun png(frame: PlayerFrame): ByteArray {
        val image = BufferedImage(CARD, HEIGHT, BufferedImage.TYPE_INT_RGB)
        val g = image.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        // The cover's own color at the top, fading into the dark.
        g.paint = GradientPaint(0f, 0f, tint(frame.cover), 0f, HEIGHT * 0.75f, background)
        g.fillRect(0, 0, CARD, HEIGHT)
        val accent = Color(if (frame.paused) Theme.PAUSED else Theme.GREEN)

        cover(g, frame.cover)
        val x = LEFT + COVER + 40
        line(g, frame.title, x, 138, 64, Font.BOLD, bright, RIGHT - x)
        line(g, frame.artist, x, 200, 42, Font.PLAIN, soft, RIGHT - x)
        if (frame.paused) line(g, "일시정지", x, 254, 32, Font.BOLD, accent, RIGHT - x)

        // A long line takes two rows; the lines around it stay where they are.
        line(g, frame.before, LEFT, 338, 36, Font.PLAIN, faint, RIGHT - LEFT)
        val rows = wrap(g, frame.now, font(frame.now, 56, Font.BOLD), RIGHT - LEFT)
        rows.forEachIndexed { i, row ->
            line(g, row, LEFT, (if (rows.size == 1) 432 else 405) + i * 66, 56, Font.BOLD, accent, RIGHT - LEFT)
        }
        line(g, frame.after, LEFT, 528, 36, Font.PLAIN, faint, RIGHT - LEFT)

        progress(g, frame, accent)
        g.dispose()
        return ByteArrayOutputStream().also { ImageIO.write(image, "png", it) }.toByteArray()
    }

    /** The average color of the cover, darkened so white text stays readable. */
    private fun tint(cover: BufferedImage?): Color {
        if (cover == null) return Color(44, 52, 40)
        var r = 0L
        var g = 0L
        var b = 0L
        var n = 0
        for (y in 0 until cover.height step maxOf(1, cover.height / 24)) {
            for (x in 0 until cover.width step maxOf(1, cover.width / 24)) {
                val rgb = cover.getRGB(x, y)
                r += rgb shr 16 and 255
                g += rgb shr 8 and 255
                b += rgb and 255
                n++
            }
        }
        val average = floatArrayOf(r.toFloat() / n, g.toFloat() / n, b.toFloat() / n)
        val scale = minOf(1f, 96f / maxOf(1f, average.max()))
        return Color((average[0] * scale).toInt(), (average[1] * scale).toInt(), (average[2] * scale).toInt())
    }

    /** The middle square of the artwork with rounded corners. */
    private fun cover(g: Graphics2D, cover: BufferedImage?) {
        val box = RoundRectangle2D.Double(LEFT.toDouble(), LEFT.toDouble(), COVER.toDouble(), COVER.toDouble(), 36.0, 36.0)
        g.color = track
        g.fill(box)
        if (cover == null) return
        val side = minOf(cover.width, cover.height)
        val sx = (cover.width - side) / 2
        val sy = (cover.height - side) / 2
        val clip = g.clip
        g.clip(box)
        g.drawImage(cover, LEFT, LEFT, LEFT + COVER, LEFT + COVER, sx, sy, sx + side, sy + side, null)
        g.clip = clip
    }

    private fun progress(g: Graphics2D, frame: PlayerFrame, accent: Color) {
        if (frame.live) {
            line(g, "LIVE", LEFT, 620, 44, Font.BOLD, accent, 240)
            return
        }
        val width = RIGHT - LEFT
        g.color = track
        g.fillRoundRect(LEFT, BAR, width, 18, 18, 18)
        val length = frame.length
        if (length != null) {
            val done = (frame.position.coerceIn(0, length) * width / length).toInt()
            g.color = accent
            g.fillRoundRect(LEFT, BAR, done, 18, 18, 18)
            g.color = bright
            // The knob stays inside the margins at both ends.
            g.fillOval(LEFT + (done - 18).coerceIn(0, width - 36), BAR - 9, 36, 36)
        }
        line(g, clock(minOf(frame.position, length ?: frame.position)), LEFT, 640, 34, Font.PLAIN, soft, 240)
        if (length != null) {
            val end = clock(length)
            g.font = font(end, 34, Font.PLAIN)
            line(g, end, RIGHT - g.fontMetrics.stringWidth(end), 640, 34, Font.PLAIN, soft, 240)
        }
    }

    private fun clock(ms: Long): String {
        val s = ms / 1000
        return if (s < 3600) "%d:%02d".format(s / 60, s % 60) else "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60)
    }

    private fun font(text: String, size: Int, style: Int): Font {
        val preferred = Font(family, style, size)
        // The logical font falls back further, for scripts the preferred one lacks.
        return if (preferred.canDisplayUpTo(text) == -1) preferred else Font(Font.SANS_SERIF, style, size)
    }

    /** Drops what no font here can draw, mostly emoji, which would show as boxes. */
    private fun drawable(text: String, font: Font): String {
        val out = StringBuilder()
        text.codePoints().forEach { if (font.canDisplay(it)) out.appendCodePoint(it) }
        return out.toString().trim()
    }

    private fun line(g: Graphics2D, text: String, x: Int, y: Int, size: Int, style: Int, color: Color, max: Int) {
        val font = font(text, size, style)
        var shown = drawable(text, font)
        g.font = font
        g.color = color
        if (g.fontMetrics.stringWidth(shown) > max) {
            while (shown.isNotEmpty() && g.fontMetrics.stringWidth("$shown…") > max) shown = shown.dropLast(1)
            shown = shown.trimEnd() + "…"
        }
        g.drawString(shown, x, y)
    }

    /** At most two rows, broken at a space where there is one. */
    private fun wrap(g: Graphics2D, text: String, font: Font, max: Int): List<String> {
        val metrics = g.getFontMetrics(font)
        if (metrics.stringWidth(text) <= max) return listOf(text)
        var cut = text.length
        while (cut > 1 && metrics.stringWidth(text.substring(0, cut)) > max) cut--
        val space = text.lastIndexOf(' ', cut)
        if (space > cut / 2) cut = space
        return listOf(text.substring(0, cut).trim(), text.substring(cut).trim())
    }
}
