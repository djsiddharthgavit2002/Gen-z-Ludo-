package com.example.audio

import android.content.Context
import android.media.MediaPlayer
import android.util.Log
import com.example.R
import com.example.game.PlayerColor

class VoiceAudioManager(context: Context) {
    private val appContext = context.applicationContext
    private var activePlayer: MediaPlayer? = null
    private val lock = Any()

    fun rawResForPlayer(player: PlayerColor): Int = when (player) {
        PlayerColor.RED -> R.raw.anime_ahh
        PlayerColor.BLUE -> R.raw.faaaa
        PlayerColor.GREEN -> R.raw.sheru_bhai
        PlayerColor.YELLOW -> R.raw.raja_gujjar
    }

    /**
     * Plays the assigned MP3 voice for [player], immediately stopping any currently playing
     * audio so clips never overlap.
     */
    fun playVoice(
        player: PlayerColor,
        voiceEnabled: Boolean,
        volume: Float,
        bypassMuteForTest: Boolean = false
    ) {
        if (!voiceEnabled && !bypassMuteForTest) return
        val clampedVol = volume.coerceIn(0f, 1f)
        val resId = rawResForPlayer(player)

        synchronized(lock) {
            stopAndReleaseLocked()
            try {
                val playerInstance = MediaPlayer.create(appContext, resId)
                if (playerInstance == null) {
                    Log.w(TAG, "MediaPlayer.create returned null for resId=$resId")
                    return
                }
                playerInstance.setVolume(clampedVol, clampedVol)
                playerInstance.setOnCompletionListener { mp ->
                    synchronized(lock) {
                        if (activePlayer === mp) {
                            activePlayer = null
                        }
                        try {
                            mp.release()
                        } catch (_: Exception) {
                        }
                    }
                }
                playerInstance.setOnErrorListener { mp, what, extra ->
                    Log.w(TAG, "MediaPlayer error what=$what extra=$extra")
                    synchronized(lock) {
                        if (activePlayer === mp) {
                            activePlayer = null
                        }
                        try {
                            mp.release()
                        } catch (_: Exception) {
                        }
                    }
                    true
                }
                activePlayer = playerInstance
                playerInstance.start()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to play voice clip for ${player.name}: ${e.message}", e)
                stopAndReleaseLocked()
            }
        }
    }

    fun updateActiveVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        synchronized(lock) {
            try {
                activePlayer?.setVolume(clamped, clamped)
            } catch (_: Exception) {
            }
        }
    }

    fun stop() {
        synchronized(lock) {
            stopAndReleaseLocked()
        }
    }

    private fun stopAndReleaseLocked() {
        val current = activePlayer
        activePlayer = null
        if (current != null) {
            try {
                if (current.isPlaying) {
                    current.stop()
                }
            } catch (_: Exception) {
            }
            try {
                current.release()
            } catch (_: Exception) {
            }
        }
    }

    private companion object {
        const val TAG = "VoiceAudioManager"
    }
}
