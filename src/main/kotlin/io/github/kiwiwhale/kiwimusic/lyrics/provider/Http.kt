package io.github.kiwiwhale.kiwimusic.lyrics.provider

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

class HttpStatusException(val status: Int, host: String) : IllegalStateException("HTTP $status from $host")

object Http {
    private val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()

    fun url(base: String, vararg query: Pair<String, Any?>): String =
        base + "?" + query.filter { it.second != null }.joinToString("&") { (k, v) ->
            "$k=" + URLEncoder.encode(v.toString(), Charsets.UTF_8)
        }

    /** Null on 404 (and on [alsoMissing]), throws on other failures. */
    suspend fun json(
        url: String,
        headers: Map<String, String> = emptyMap(),
        body: String? = null,
        alsoMissing: Set<Int> = emptySet(),
    ): JsonElement? = withContext(Dispatchers.IO) {
        val request = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(8))
            .header("User-Agent", "kiwi-music/0.1.0 (Discord music bot)")
        headers.forEach { (name, value) -> request.header(name, value) }
        if (body != null) request.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body))
        val response = client.send(request.build(), HttpResponse.BodyHandlers.ofString())
        when (response.statusCode()) {
            200 -> Json.parseToJsonElement(response.body())
            404, in alsoMissing -> null
            else -> throw HttpStatusException(response.statusCode(), URI.create(url).host)
        }
    }
}

fun JsonObject.str(key: String): String? =
    (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() }

fun JsonObject.num(key: String): Double? = (this[key] as? JsonPrimitive)?.doubleOrNull
