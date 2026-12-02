package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.VoiceAudioManager
import com.example.data.LocalGameStorage
import com.example.data.LocalMatchSnapshot
import com.example.data.LudoRepository
import com.example.data.MatchRecordDoc
import com.example.data.SavedGameDoc
import com.example.game.DiceRoller
import com.example.game.LudoEngine
import com.example.game.PlayerColor
import com.example.game.RandomDiceRoller
import com.example.game.TokenState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class LudoUiState(
    val tokens: List<TokenState> = LudoEngine.createInitialTokens(),
    val currentPlayer: PlayerColor = PlayerColor.RED,
    val diceValue: Int = 0,
    val displayDiceValue: Int = 1,
    val isDiceRolling: Boolean = false,
    val isTokenAnimating: Boolean = false,
    val hasRolled: Boolean = false,
    val movableTokenIds: Set<Int> = emptySet(),
    val winner: PlayerColor? = null,
    val turnCount: Int = 0,
    val playerNames: List<String> = PlayerColor.entries.map { it.defaultName },
    val voiceEnabled: Boolean = true,
    val voiceVolume: Float = 0.85f,
    val isFullscreen: Boolean = false,
    val activityMessages: List<String> = listOf("Red rolls first! Tap Roll Dice to start."),
    val activeVoiceLabel: String? = null,
    val cloudSyncError: String? = null
)

class LudoViewModel(
    private val repository: LudoRepository,
    private val localStorage: LocalGameStorage,
    private val audioManager: VoiceAudioManager,
    private val currentUserId: String,
    private val diceRoller: DiceRoller = RandomDiceRoller,
    private val animateTiming: Boolean = true
) : ViewModel() {

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<LudoUiState> = _uiState.asStateFlow()

    val matchHistory: StateFlow<UiState<List<MatchRecordDoc>>> =
        repository.observeMatchHistory(currentUserId)
            .map<List<MatchRecordDoc>, UiState<List<MatchRecordDoc>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.message ?: "Failed to load match history"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    init {
        syncFromCloudIfNeeded()
    }

    private fun loadInitialState(): LudoUiState {
        val local = localStorage.loadSnapshot(currentUserId) ?: return LudoUiState()
        val tokens = local.toTokenStates()
        val current = PlayerColor.fromIndex(local.currentPlayerIndex)
        val winner = if (local.winnerIndex in 0..3) PlayerColor.fromIndex(local.winnerIndex) else null
        val movable = if (local.hasRolled && local.diceValue in 1..6 && winner == null) {
            LudoEngine.getMovableTokenIds(tokens, current, local.diceValue)
        } else {
            emptySet()
        }
        val activeName = local.playerNames.getOrElse(current.index) { current.defaultName }
        val initialMessage = when {
            winner != null -> "${local.playerNames.getOrElse(winner.index) { winner.defaultName }} won the saved match!"
            movable.isNotEmpty() -> "$activeName rolled ${local.diceValue}. Select a highlighted token."
            else -> "Resumed match — $activeName's turn to roll!"
        }
        return LudoUiState(
            tokens = tokens,
            currentPlayer = current,
            diceValue = local.diceValue,
            displayDiceValue = if (local.diceValue in 1..6) local.diceValue else 1,
            hasRolled = local.hasRolled && movable.isNotEmpty(),
            movableTokenIds = movable,
            winner = winner,
            turnCount = local.turnCount,
            playerNames = local.playerNames,
            voiceEnabled = local.voiceEnabled,
            voiceVolume = local.voiceVolume,
            activityMessages = listOf(initialMessage)
        )
    }

    private fun syncFromCloudIfNeeded() {
        viewModelScope.launch {
            val result = repository.loadSavedGameOnce(currentUserId)
            result.onSuccess { doc ->
                val current = _uiState.value
                // Hydrate from cloud if local device has a fresh unstarted board and cloud has progress
                if (doc != null && current.turnCount == 0 && doc.turnCount > 0) {
                    val sanitizedNames = SavedGameDoc.sanitizePlayerNames(doc.playerNames)
                    val steps = SavedGameDoc.sanitizeTokenSteps(doc.tokenSteps).map { it.toInt() }
                    val localSnap = LocalMatchSnapshot(
                        currentPlayerIndex = doc.currentPlayerIndex.toInt().coerceIn(0, 3),
                        diceValue = doc.diceValue.toInt().coerceIn(0, 6),
                        hasRolled = doc.hasRolled,
                        winnerIndex = doc.winnerIndex.toInt().coerceIn(-1, 3),
                        turnCount = doc.turnCount.toInt().coerceAtLeast(0),
                        tokenSteps = steps,
                        playerNames = sanitizedNames,
                        voiceEnabled = doc.voiceEnabled,
                        voiceVolume = doc.voiceVolume.toFloat().coerceIn(0f, 1f)
                    )
                    localStorage.saveSnapshot(currentUserId, localSnap)
                    val restoredTokens = localSnap.toTokenStates()
                    val player = PlayerColor.fromIndex(localSnap.currentPlayerIndex)
                    val winner = if (localSnap.winnerIndex in 0..3) PlayerColor.fromIndex(localSnap.winnerIndex) else null
                    val movable = if (localSnap.hasRolled && localSnap.diceValue in 1..6 && winner == null) {
                        LudoEngine.getMovableTokenIds(restoredTokens, player, localSnap.diceValue)
                    } else {
                        emptySet()
                    }
                    _uiState.update {
                        it.copy(
                            tokens = restoredTokens,
                            currentPlayer = player,
                            diceValue = localSnap.diceValue,
                            displayDiceValue = if (localSnap.diceValue in 1..6) localSnap.diceValue else 1,
                            hasRolled = localSnap.hasRolled && movable.isNotEmpty(),
                            movableTokenIds = movable,
                            winner = winner,
                            turnCount = localSnap.turnCount,
                            playerNames = sanitizedNames,
                            voiceEnabled = localSnap.voiceEnabled,
                            voiceVolume = localSnap.voiceVolume,
                            activityMessages = listOf("Cloud save synced — ${sanitizedNames[player.index]}'s turn!")
                        )
                    }
                }
            }
        }
    }

    fun rollDice() {
        val snapshot = _uiState.value
        if (snapshot.hasRolled || snapshot.isDiceRolling || snapshot.isTokenAnimating || snapshot.winner != null) {
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isDiceRolling = true) }

            if (animateTiming) {
                repeat(6) { tick ->
                    _uiState.update { it.copy(displayDiceValue = ((tick * 2 + 1) % 6) + 1) }
                    delay(55L)
                }
            }

            val rolled = diceRoller.roll().coerceIn(1, 6)
            val current = _uiState.value
            val activePlayer = current.currentPlayer
            val activeName = current.playerNames.getOrElse(activePlayer.index) { activePlayer.defaultName }

            // Play the player's funny voice on dice roll (and especially on 6)
            triggerVoice(activePlayer, current.voiceEnabled, current.voiceVolume)

            val movable = LudoEngine.getMovableTokenIds(current.tokens, activePlayer, rolled)

            if (movable.isEmpty()) {
                val passMessage = "$activeName rolled $rolled — no legal moves! Passing turn."
                _uiState.update {
                    it.copy(
                        isDiceRolling = false,
                        diceValue = rolled,
                        displayDiceValue = rolled,
                        hasRolled = true,
                        movableTokenIds = emptySet(),
                        activityMessages = (listOf(passMessage) + it.activityMessages).take(6)
                    )
                }
                if (animateTiming) delay(850L)

                val next = activePlayer.nextClockwise()
                val nextName = _uiState.value.playerNames.getOrElse(next.index) { next.defaultName }
                _uiState.update {
                    it.copy(
                        currentPlayer = next,
                        diceValue = 0,
                        hasRolled = false,
                        turnCount = it.turnCount + 1,
                        activityMessages = (listOf("$nextName's turn to roll!") + it.activityMessages).take(6)
                    )
                }
                persistCurrentState()
            } else {
                val rollMsg = if (rolled == 6) {
                    "$activeName rolled a 6! Pick a highlighted token (Extra turn!)."
                } else {
                    "$activeName rolled $rolled! Select a highlighted token to move."
                }
                _uiState.update {
                    it.copy(
                        isDiceRolling = false,
                        diceValue = rolled,
                        displayDiceValue = rolled,
                        hasRolled = true,
                        movableTokenIds = movable,
                        activityMessages = (listOf(rollMsg) + it.activityMessages).take(6)
                    )
                }
                persistCurrentState()
            }
        }
    }

    fun selectToken(tokenId: Int) {
        val current = _uiState.value
        if (!current.hasRolled || current.isDiceRolling || current.isTokenAnimating || current.winner != null) {
            return
        }
        if (tokenId !in current.movableTokenIds) return

        val movingPlayer = current.currentPlayer
        val dice = current.diceValue
        val result = LudoEngine.applyMove(
            tokens = current.tokens,
            tokenId = tokenId,
            currentPlayer = movingPlayer,
            diceValue = dice,
            playerNames = current.playerNames
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isTokenAnimating = true, movableTokenIds = emptySet()) }

            if (animateTiming && result.fromStep >= 0) {
                for (step in (result.fromStep + 1)..result.toStep) {
                    _uiState.update { state ->
                        state.copy(
                            tokens = state.tokens.map { t ->
                                if (t.id == tokenId) t.copy(step = step) else t
                            }
                        )
                    }
                    delay(85L)
                }
            }

            if (result.voiceEvent != null) {
                triggerVoice(movingPlayer, current.voiceEnabled, current.voiceVolume)
            }

            _uiState.update { state ->
                state.copy(
                    tokens = result.updatedTokens,
                    currentPlayer = result.nextPlayer,
                    diceValue = 0,
                    hasRolled = false,
                    isTokenAnimating = false,
                    movableTokenIds = emptySet(),
                    winner = result.winner,
                    turnCount = state.turnCount + 1,
                    activityMessages = (listOf(result.activityMessage) + state.activityMessages).take(6)
                )
            }

            persistCurrentState()

            if (result.winner != null) {
                val winnerName = _uiState.value.playerNames.getOrElse(result.winner.index) { result.winner.defaultName }
                repository.recordCompletedMatch(
                    userId = currentUserId,
                    record = MatchRecordDoc(
                        userId = currentUserId,
                        winnerIndex = result.winner.index.toLong(),
                        winnerName = winnerName,
                        winnerColor = result.winner.name,
                        playerNames = _uiState.value.playerNames,
                        turnCount = _uiState.value.turnCount.toLong()
                    )
                )
            }
        }
    }

    fun startNewGame() {
        audioManager.stop()
        _uiState.update { state ->
            val redName = state.playerNames.getOrElse(0) { PlayerColor.RED.defaultName }
            state.copy(
                tokens = LudoEngine.createInitialTokens(),
                currentPlayer = PlayerColor.RED,
                diceValue = 0,
                displayDiceValue = 1,
                isDiceRolling = false,
                isTokenAnimating = false,
                hasRolled = false,
                movableTokenIds = emptySet(),
                winner = null,
                turnCount = 0,
                activeVoiceLabel = null,
                activityMessages = listOf("New game started! $redName rolls first.")
            )
        }
        persistCurrentState()
    }

    fun updatePlayerNames(names: List<String>) {
        val sanitized = SavedGameDoc.sanitizePlayerNames(names)
        _uiState.update { state ->
            state.copy(
                playerNames = sanitized,
                activityMessages = (listOf("Updated player names!") + state.activityMessages).take(6)
            )
        }
        persistCurrentState()
    }

    fun setVoiceEnabled(enabled: Boolean) {
        if (!enabled) {
            audioManager.stop()
        }
        _uiState.update { it.copy(voiceEnabled = enabled, activeVoiceLabel = if (enabled) it.activeVoiceLabel else null) }
        persistCurrentState()
    }

    fun setVoiceVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        audioManager.updateActiveVolume(clamped)
        _uiState.update { it.copy(voiceVolume = clamped) }
        persistCurrentState()
    }

    fun testPlayerVoice(player: PlayerColor) {
        val state = _uiState.value
        val name = state.playerNames.getOrElse(player.index) { player.defaultName }
        audioManager.playVoice(
            player = player,
            voiceEnabled = state.voiceEnabled,
            volume = state.voiceVolume,
            bypassMuteForTest = true
        )
        _uiState.update {
            it.copy(activeVoiceLabel = "$name • ${player.voiceClipTitle}")
        }
    }

    fun toggleFullscreen() {
        _uiState.update { it.copy(isFullscreen = !it.isFullscreen) }
    }

    fun deleteMatchRecord(matchId: String) {
        viewModelScope.launch {
            repository.deleteMatchRecord(currentUserId, matchId)
        }
    }

    fun dismissCloudError() {
        _uiState.update { it.copy(cloudSyncError = null) }
    }

    private fun triggerVoice(player: PlayerColor, enabled: Boolean, volume: Float) {
        if (!enabled) return
        val name = _uiState.value.playerNames.getOrElse(player.index) { player.defaultName }
        audioManager.playVoice(player, enabled, volume)
        _uiState.update { it.copy(activeVoiceLabel = "$name • ${player.voiceClipTitle}") }
    }

    private fun persistCurrentState() {
        val state = _uiState.value
        val localSnap = LocalMatchSnapshot(
            currentPlayerIndex = state.currentPlayer.index,
            diceValue = state.diceValue,
            hasRolled = state.hasRolled,
            winnerIndex = state.winner?.index ?: -1,
            turnCount = state.turnCount,
            tokenSteps = state.tokens.sortedBy { it.id }.map { it.step },
            playerNames = state.playerNames,
            voiceEnabled = state.voiceEnabled,
            voiceVolume = state.voiceVolume
        )
        localStorage.saveSnapshot(currentUserId, localSnap)

        viewModelScope.launch {
            val doc = SavedGameDoc(
                userId = currentUserId,
                currentPlayerIndex = localSnap.currentPlayerIndex.toLong(),
                diceValue = localSnap.diceValue.toLong(),
                hasRolled = localSnap.hasRolled,
                winnerIndex = localSnap.winnerIndex.toLong(),
                turnCount = localSnap.turnCount.toLong(),
                tokenSteps = localSnap.tokenSteps.map { it.toLong() },
                playerNames = localSnap.playerNames,
                voiceEnabled = localSnap.voiceEnabled,
                voiceVolume = localSnap.voiceVolume.toDouble()
            )
            repository.saveGameState(currentUserId, doc).onFailure { err ->
                _uiState.update { it.copy(cloudSyncError = err.localizedMessage) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.stop()
    }
}
