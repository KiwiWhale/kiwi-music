package io.github.kiwiwhale.kiwimusic.util

import kotlinx.coroutines.CancellationException

/** Runs a call whose failure should not stop the music. */
suspend fun quietly(service: String = "Discord", block: suspend () -> Unit) {
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        System.err.println("$service: ${e.message ?: e.javaClass.simpleName}")
    }
}
