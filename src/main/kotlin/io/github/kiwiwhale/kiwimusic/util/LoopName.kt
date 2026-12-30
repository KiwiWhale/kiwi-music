package io.github.kiwiwhale.kiwimusic.util

fun loopName(mode: String) = when (mode) {
    "TRACK" -> "한 곡 반복"
    "QUEUE" -> "전체 반복"
    else -> "반복 끔"
}
