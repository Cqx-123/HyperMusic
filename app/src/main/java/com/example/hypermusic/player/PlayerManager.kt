package com.example.hypermusic.player

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.hypermusic.data.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PlayerState(
    val current: Track? = null,
    val isPlaying: Boolean = false,
)

class PlayerManager(context: Context) {
    private val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext).build()
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
            }
        })
    }

    fun play(track: Track) {
        if (_state.value.current?.id == track.id) {
            toggle()
            return
        }
        val url = track.previewURL
        if (url == null) {
            _state.update { it.copy(current = track, isPlaying = false) }
            return
        }
        _state.update { it.copy(current = track, isPlaying = true) }
        player.setMediaItem(MediaItem.fromUri(url))
        player.prepare()
        player.play()
    }

    fun toggle() {
        val next = !_state.value.isPlaying
        _state.update { it.copy(isPlaying = next) }
        if (next) player.play() else player.pause()
    }

    fun release() {
        player.release()
    }
}