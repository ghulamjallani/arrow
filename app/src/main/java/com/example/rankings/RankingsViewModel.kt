package com.example.rankings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.network.WifiMonitor
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface RankingsUiState {
    data object Loading : RankingsUiState
    data class Success(val entries: List<RankingEntry>) : RankingsUiState
    data class Error(val message: String) : RankingsUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class RankingsViewModel(
    private val rankingRepository: RankingRepository,
    private val wifiMonitor: WifiMonitor,
    private val currentUserId: String
) : ViewModel() {

    val isWifiConnected: StateFlow<Boolean> = wifiMonitor.isWifiConnected

    private val _selectedTier = MutableStateFlow<RankTier?>(null)
    val selectedTier: StateFlow<RankTier?> = _selectedTier.asStateFlow()

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    /**
     * Strictly gated by BOTH active Wi-Fi connection AND authenticated user UID.
     * Never queries Firestore when Wi-Fi is off or user is unauthenticated.
     */
    val uiState: StateFlow<RankingsUiState> = combine(isWifiConnected, _selectedTier) { wifi, tier ->
        wifi to tier
    }.flatMapLatest { (wifi, tier) ->
        if (!wifi || currentUserId.isBlank()) {
            flowOf<RankingsUiState>(RankingsUiState.Success(emptyList()))
        } else {
            rankingRepository.observeRankings(tier)
                .map<List<RankingEntry>, RankingsUiState> { RankingsUiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    emit(RankingsUiState.Error(root.message ?: "Failed to load rankings."))
                }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = RankingsUiState.Loading
    )

    fun selectTier(tier: RankTier?) {
        _selectedTier.value = tier
    }

    fun refreshWifi(): Boolean = wifiMonitor.refresh()

    fun syncMyStats(
        highestLevel: Int,
        levelsCompleted: Int,
        totalStars: Int,
        bestTimeSeconds: Int,
        totalTimeSeconds: Int
    ) {
        if (!wifiMonitor.refresh()) {
            _syncMessage.value = "Connect to Wi-Fi to sync your rank."
            return
        }
        if (_isSyncing.value) return
        _isSyncing.value = true
        viewModelScope.launch {
            val result = rankingRepository.syncPlayerScore(
                highestLevel = highestLevel,
                levelsCompleted = levelsCompleted,
                totalStars = totalStars,
                bestTimeSeconds = bestTimeSeconds,
                totalTimeSeconds = totalTimeSeconds
            )
            _isSyncing.value = false
            _syncMessage.value = if (result.isSuccess) {
                "Your rank is synced!"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Could not sync rank right now."
            }
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    class Factory(
        private val rankingRepository: RankingRepository,
        private val wifiMonitor: WifiMonitor,
        private val currentUserId: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RankingsViewModel(rankingRepository, wifiMonitor, currentUserId) as T
        }
    }
}
