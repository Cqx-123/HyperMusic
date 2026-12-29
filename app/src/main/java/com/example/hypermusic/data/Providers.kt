package com.example.hypermusic.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder

@Serializable
private data class ITunesResponse(
    val resultCount: Int = 0,
    val results: List<ITunesTrack> = emptyList(),
)

@Serializable
private data class ITunesTrack(
    val trackId: Long = 0,
    val trackName: String = "",
    val artistName: String = "",
    val collectionName: String = "",
    val artworkUrl100: String = "",
    val previewUrl: String? = null,
)

class ITunesProvider : MusicProvider {
    private val client = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun search(query: String, source: MusicSource): List<Track> =
        withContext(Dispatchers.IO) {
            val term = URLEncoder.encode(query.ifBlank { "周杰伦" }, "UTF-8")
            val url = "https://itunes.apple.com/search?term=$term&media=music&limit=25&country=CN"
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val body = resp.body?.string() ?: return@withContext emptyList()
                val parsed = json.decodeFromString<ITunesResponse>(body)
                parsed.results.map { t ->
                    Track(
                        id = "itunes:${t.trackId}",
                        title = t.trackName,
                        artist = t.artistName,
                        album = t.collectionName,
                        artworkURL = t.artworkUrl100.replace("100x100", "300x300"),
                        previewURL = t.previewUrl,
                        source = "itunes",
                    )
                }
            }
        }
}

class BackendProvider(
    private val baseUrl: String = "http://10.0.2.2:8000",
    private val token: String = "dev-token",
) : MusicProvider {
    private val client = OkHttpClient()
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun search(query: String, source: MusicSource): List<Track> =
        withContext(Dispatchers.IO) {
            val q = URLEncoder.encode(query, "UTF-8")
            val url = "$baseUrl/api/search?q=$q&source=${source.apiValue}"
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val body = resp.body?.string() ?: return@withContext emptyList()
                json.decodeFromString<List<Track>>(body)
            }
        }
}

class RoutingProvider(
    private val backend: BackendProvider = BackendProvider(),
    private val fallback: ITunesProvider = ITunesProvider(),
) : MusicProvider {
    override suspend fun search(query: String, source: MusicSource): List<Track> {
        if (source == MusicSource.ITUNES) return fallback.search(query, source)
        val backendResult = runCatching { backend.search(query, source) }.getOrDefault(emptyList())
        return if (backendResult.isNotEmpty()) backendResult else fallback.search(query, source)
    }
}