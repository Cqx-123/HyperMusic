package com.example.hypermusic.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.hypermusic.data.MusicProvider
import com.example.hypermusic.data.MusicSource
import com.example.hypermusic.data.RoutingProvider
import com.example.hypermusic.data.Track
import com.example.hypermusic.player.PlayerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MusicUiState(
    val tracks: List<Track> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
)

class MusicViewModel(app: Application) : AndroidViewModel(app) {
    private val provider: MusicProvider = RoutingProvider()
    val player = PlayerManager(app)

    private val _uiState = MutableStateFlow(MusicUiState())
    val uiState: StateFlow<MusicUiState> = _uiState.asStateFlow()

    fun search(query: String, source: MusicSource) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, notice = null) }
            try {
                val result = provider.search(query, source)
                val usedFallback = source != MusicSource.ITUNES &&
                    result.isNotEmpty() && result.all { it.source == "itunes" }
                _uiState.update {
                    it.copy(
                        tracks = result,
                        isLoading = false,
                        notice = if (usedFallback)
                            "QQ音乐/网易云需后端官方授权，当前用 iTunes 试听演示"
                        else null,
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}