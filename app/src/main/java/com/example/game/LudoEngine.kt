package com.example.game

import kotlin.random.Random

fun interface DiceRoller {
    fun roll(): Int
}

object RandomDiceRoller : DiceRoller {
    override fun roll(): Int = Random.nextInt(1, 7)
}

data class MoveResult(
    val updatedTokens: List<TokenState>,
    val movedTokenId: Int,
    val fromStep: Int,
    val toStep: Int,
    val capturedTokens: List<TokenState>,
    val reachedHome: Boolean,
    val winner: PlayerColor?,
    val extraTurnGranted: Boolean,
    val nextPlayer: PlayerColor,
    val voiceEvent: VoiceEvent?,
    val activityMessage: String
)

object LudoEngine {

    fun createInitialTokens(): List<TokenState> {
        return PlayerColor.entries.flatMap { color ->
            (0 until 4).map { localIdx ->
                TokenState(
                    id = color.index * 4 + localIdx,
                    owner = color,
                    localIndex = localIdx,
                    step = -1
                )
            }
        }
    }

    fun canMoveToken(token: TokenState, diceValue: Int): Boolean {
        if (diceValue !in 1..6) return false
        if (token.step == LudoBoardGeometry.MAX_STEP) return false
        if (token.step == -1) return diceValue == 6
        return token.step + diceValue <= LudoBoardGeometry.MAX_STEP
    }

    fun getMovableTokenIds(
        tokens: List<TokenState>,
        player: PlayerColor,
        diceValue: Int
    ): Set<Int> {
        return tokens
            .filter { it.owner == player && canMoveToken(it, diceValue) }
            .map { it.id }
            .toSet()
    }

    fun finishedCount(tokens: List<TokenState>, player: PlayerColor): Int {
        return tokens.count { it.owner == player && it.isFinished }
    }

    fun applyMove(
        tokens: List<TokenState>,
        tokenId: Int,
        currentPlayer: PlayerColor,
        diceValue: Int,
        playerNames: List<String>
    ): MoveResult {
        val targetToken = tokens.firstOrNull { it.id == tokenId }
            ?: throw IllegalArgumentException("Invalid tokenId: $tokenId")
        require(targetToken.owner == currentPlayer) {
            "Token $tokenId belongs to ${targetToken.owner}, not $currentPlayer"
        }
        require(canMoveToken(targetToken, diceValue)) {
            "Token $tokenId at step ${targetToken.step} cannot move with dice $diceValue"
        }

        val fromStep = targetToken.step
        val toStep = if (fromStep == -1) 0 else fromStep + diceValue
        val playerName = playerNames.getOrElse(currentPlayer.index) { currentPlayer.defaultName }

        // Check captures on main outer track (steps 0..50) when not landing on a safe square
        val capturedTokens = mutableListOf<TokenState>()
        val landingGlobalIdx = LudoBoardGeometry.getGlobalTrackIndex(currentPlayer, toStep)
        val isSafeCell = landingGlobalIdx != null && landingGlobalIdx in LudoBoardGeometry.SAFE_TRACK_INDICES

        val updatedTokens = tokens.map { token ->
            when {
                token.id == tokenId -> token.copy(step = toStep)
                landingGlobalIdx != null &&
                    !isSafeCell &&
                    token.owner != currentPlayer &&
                    token.step in 0..50 &&
                    LudoBoardGeometry.getGlobalTrackIndex(token.owner, token.step) == landingGlobalIdx -> {
                    capturedTokens.add(token)
                    token.copy(step = -1)
                }
                else -> token
            }
        }

        val reachedHome = toStep == LudoBoardGeometry.MAX_STEP
        val hasWon = updatedTokens.count { it.owner == currentPlayer && it.isFinished } == 4
        val winner = if (hasWon) currentPlayer else null
        val extraTurn = winner == null && diceValue == 6
        val nextPlayer = if (extraTurn || winner != null) currentPlayer else currentPlayer.nextClockwise()

        val voiceEvent = when {
            winner != null -> VoiceEvent.WON_GAME
            capturedTokens.isNotEmpty() -> VoiceEvent.CAPTURED_OPPONENT
            reachedHome -> VoiceEvent.REACHED_HOME
            else -> null
        }

        val activityMessage = buildString {
            when {
                winner != null -> append("$playerName finished all 4 tokens and WON the game!")
                capturedTokens.isNotEmpty() -> {
                    val victimNames = capturedTokens
                        .map { victim -> playerNames.getOrElse(victim.owner.index) { victim.owner.defaultName } }
                        .distinct()
                        .joinToString(" & ")
                    append("$playerName captured $victimNames!")
                    if (extraTurn) append(" Bonus roll for 6!")
                }
                reachedHome -> {
                    append("$playerName's token reached Home!")
                    if (extraTurn) append(" Roll again for 6!")
                }
                fromStep == -1 -> append("$playerName deployed a token! Extra turn for 6!")
                extraTurn -> append("$playerName moved $diceValue & gets an extra turn!")
                else -> append("$playerName moved $diceValue.")
            }
        }

        return MoveResult(
            updatedTokens = updatedTokens,
            movedTokenId = tokenId,
            fromStep = fromStep,
            toStep = toStep,
            capturedTokens = capturedTokens,
            reachedHome = reachedHome,
            winner = winner,
            extraTurnGranted = extraTurn,
            nextPlayer = nextPlayer,
            voiceEvent = voiceEvent,
            activityMessage = activityMessage
        )
    }
}
