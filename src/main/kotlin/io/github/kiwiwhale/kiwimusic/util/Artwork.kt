package io.github.kiwiwhale.kiwimusic.util

import io.github.kiwiwhale.kiwi.lavalink.model.LavalinkTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.image.BufferedImage
import java.net.URI
import javax.imageio.ImageIO
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/** The cover drawn into the player picture. */
object Artwork {
    private val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build()
    private val videoId = Regex("""[?&]v=([\w-]{11})""")

    /** The picture itself, or null if it cannot be had. */
    suspend fun load(url: String?): BufferedImage? {
        if (url == null || !url.startsWith("https://")) return null
        return try {
            withContext(Dispatchers.IO) {
                val request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(5)).build()
                val response = client.send(request, HttpResponse.BodyHandlers.ofInputStream())
                response.body().use { if (response.statusCode() == 200) ImageIO.read(it) else null }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    /** Not every video has the large picture; the track's own one is the fallback. */
    suspend fun large(track: LavalinkTrack): String? {
        val id = track.uri?.let { videoId.find(it) }?.groupValues?.get(1) ?: return track.artworkUrl
        val url = "https://i.ytimg.com/vi/$id/maxresdefault.jpg"
        return try {
            withContext(Dispatchers.IO) {
                val request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(4))
                    .method("HEAD", HttpRequest.BodyPublishers.noBody()).build()
                val status = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode()
                if (status == 200) url else track.artworkUrl
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            track.artworkUrl
        }
    }
}
