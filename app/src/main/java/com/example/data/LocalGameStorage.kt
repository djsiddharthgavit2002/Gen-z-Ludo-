package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.game.LudoEngine
import com.example.game.PlayerColor
import com.example.game.TokenState
import org.json.JSONArray
import org.json.JSONObject

data class LocalMatchSnapshot(
    val currentPlayerIndex: Int = 0,
    val diceValue: Int = 0,
    val hasRolled: Boolean = false,
    val winnerIndex: Int = -1,
    val turnCount: Int = 0,
    val tokenSteps: List<Int> = List(16) { -1 },
    val playerNames: List<String> = PlayerColor.entries.map { it.defaultName },
    val voiceEnabled: Boolean = true,
    val voiceVolume: Float = 0.85f
) {
    fun toTokenStates(): List<TokenState> {
        val base = LudoEngine.createInitialTokens()
        return base.mapIndexed { idx, token ->
            token.copy(step = tokenSteps.getOrElse(idx) { -1 }.coerceIn(-1, 56))
        }
    }
}

class LocalGameStorage(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun saveSnapshot(userId: String, snapshot: LocalMatchSnapshot) {
        val json = JSONObject().apply {
            put("currentPlayerIndex", snapshot.currentPlayerIndex)
            put("diceValue", snapshot.diceValue)
            put("hasRolled", snapshot.hasRolled)
            put("winnerIndex", snapshot.winnerIndex)
            put("turnCount", snapshot.turnCount)
            put("tokenSteps", JSONArray(snapshot.tokenSteps))
            put("playerNames", JSONArray(snapshot.playerNames))
            put("voiceEnabled", snapshot.voiceEnabled)
            put("voiceVolume", snapshot.voiceVolume.toDouble())
        }
        prefs.edit().putString(keyForUser(userId), json.toString()).apply()
    }

    fun loadSnapshot(userId: String): LocalMatchSnapshot? {
        val raw = prefs.getString(keyForUser(userId), null) ?: return null
        return try {
            val json = JSONObject(raw)
            val stepsArr = json.optJSONArray("tokenSteps")
            val tokenSteps = if (stepsArr != null && stepsArr.length() == 16) {
                List(16) { idx -> stepsArr.optInt(idx, -1).coerceIn(-1, 56) }
            } else {
                List(16) { -1 }
            }
            val namesArr = json.optJSONArray("playerNames")
            val defaults = PlayerColor.entries.map { it.defaultName }
            val playerNames = if (namesArr != null && namesArr.length() == 4) {
                List(4) { idx ->
                    namesArr.optString(idx, defaults[idx]).trim().take(20).ifBlank { defaults[idx] }
                }
            } else {
                defaults
            }
            LocalMatchSnapshot(
                currentPlayerIndex = json.optInt("currentPlayerIndex", 0).coerceIn(0, 3),
                diceValue = json.optInt("diceValue", 0).coerceIn(0, 6),
                hasRolled = json.optBoolean("hasRolled", false),
                winnerIndex = json.optInt("winnerIndex", -1).coerceIn(-1, 3),
                turnCount = json.optInt("turnCount", 0).coerceAtLeast(0),
                tokenSteps = tokenSteps,
                playerNames = playerNames,
                voiceEnabled = json.optBoolean("voiceEnabled", true),
                voiceVolume = json.optDouble("voiceVolume", 0.85).toFloat().coerceIn(0f, 1f)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun keyForUser(userId: String): String = "ludo_snapshot_$userId"

    private companion object {
        const val PREFS_NAME = "voice_ludo_local_state"
    }
}
