package io.github.kiwiwhale.kiwimusic.util

object Resources {
    fun bytes(path: String): ByteArray =
        checkNotNull(Resources::class.java.classLoader.getResourceAsStream(path)) { "Missing resource $path" }
            .use { it.readBytes() }
}
