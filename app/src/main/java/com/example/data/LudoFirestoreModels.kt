package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class SavedGameDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val currentPlayerIndex: Long = 0L,
    val diceValue: Long = 0L,
    val hasRolled: Boolean = false,
    val winnerIndex: Long = -1L,
    val turnCount: Long = 0L,
    val tokenSteps: List<Long> = List(16) { -1L },
    val playerNames: List<String> = listOf("Red", "Blue", "Green", "Yellow"),
    val voiceEnabled: Boolean = true,
    val voiceVolume: Double = 0.85,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "currentPlayerIndex" to currentPlayerIndex.coerceIn(0L, 3L),
        "diceValue" to diceValue.coerceIn(0L, 6L),
        "hasRolled" to hasRolled,
        "winnerIndex" to winnerIndex.coerceIn(-1L, 3L),
        "turnCount" to turnCount.coerceIn(0L, 1_000_000L),
        "tokenSteps" to sanitizeTokenSteps(tokenSteps),
        "playerNames" to sanitizePlayerNames(playerNames),
        "voiceEnabled" to voiceEnabled,
        "voiceVolume" to voiceVolume.coerceIn(0.0, 1.0),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "currentPlayerIndex" to currentPlayerIndex.coerceIn(0L, 3L),
        "diceValue" to diceValue.coerceIn(0L, 6L),
        "hasRolled" to hasRolled,
        "winnerIndex" to winnerIndex.coerceIn(-1L, 3L),
        "turnCount" to turnCount.coerceIn(0L, 1_000_000L),
        "tokenSteps" to sanitizeTokenSteps(tokenSteps),
        "playerNames" to sanitizePlayerNames(playerNames),
        "voiceEnabled" to voiceEnabled,
        "voiceVolume" to voiceVolume.coerceIn(0.0, 1.0),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    companion object {
        private val defaults = listOf("Red", "Blue", "Green", "Yellow")

        fun sanitizePlayerNames(names: List<String>): List<String> {
            return (0 until 4).map { idx ->
                names.getOrNull(idx)?.trim()?.take(20)?.ifBlank { defaults[idx] } ?: defaults[idx]
            }
        }

        fun sanitizeTokenSteps(steps: List<Long>): List<Long> {
            return (0 until 16).map { idx ->
                (steps.getOrNull(idx) ?: -1L).coerceIn(-1L, 56L)
            }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class MatchRecordDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val winnerIndex: Long = 0L,
    val winnerName: String = "Red",
    val winnerColor: String = "RED",
    val playerNames: List<String> = listOf("Red", "Blue", "Green", "Yellow"),
    val turnCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "winnerIndex" to winnerIndex.coerceIn(0L, 3L),
        "winnerName" to winnerName.trim().take(24).ifBlank { "Player" },
        "winnerColor" to if (winnerColor in VALID_COLORS) winnerColor else "RED",
        "playerNames" to SavedGameDoc.sanitizePlayerNames(playerNames),
        "turnCount" to turnCount.coerceIn(0L, 1_000_000L),
        "createdAt" to FieldValue.serverTimestamp()
    )

    companion object {
        private val VALID_COLORS = setOf("RED", "BLUE", "GREEN", "YELLOW")
    }
}
