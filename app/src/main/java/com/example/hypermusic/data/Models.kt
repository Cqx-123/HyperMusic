package com.example.hypermusic.data

import kotlinx.serialization.Serializable

enum class MusicSource(val displayName: String, val apiValue: String) {
    QQ("QQ音乐", "qq"),
    NETEASE("网易云音乐", "netease"),
    ITUNES("iTunes 试听", "itunes")
}

@Serializable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val artworkURL: String? = null,
    val previewURL: String? = null,
    val source: String = "itunes",
) {
    val sourceLabel: String
        get() = when (source) {
            "qq" -> "QQ音乐"
            "netease" -> "网易云音乐"
            "itunes" -> "iTunes 试听"
            else -> source
        }
}

interface MusicProvider {
    suspend fun search(query: String, source: MusicSource): List<Track>
}