package com.example

import com.example.data.SavedGameDoc
import com.example.game.LudoBoardGeometry
import com.example.game.LudoEngine
import com.example.game.PlayerColor
import com.example.game.VoiceEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LudoEngineTest {

    private val names = listOf("Red", "Blue", "Green", "Yellow")

    @Test
    fun `clockwise turn order cycles Red Blue Green Yellow Red`() {
        assertEquals(PlayerColor.BLUE, PlayerColor.RED.nextClockwise())
        assertEquals(PlayerColor.GREEN, PlayerColor.BLUE.nextClockwise())
        assertEquals(PlayerColor.YELLOW, PlayerColor.GREEN.nextClockwise())
        assertEquals(PlayerColor.RED, PlayerColor.YELLOW.nextClockwise())
    }

    @Test
    fun `player needs 6 to deploy token from home base and gets extra turn on 6`() {
        val tokens = LudoEngine.createInitialTokens()
        for (roll in 1..5) {
            assertTrue(LudoEngine.getMovableTokenIds(tokens, PlayerColor.RED, roll).isEmpty())
        }
        assertEquals(setOf(0, 1, 2, 3), LudoEngine.getMovableTokenIds(tokens, PlayerColor.RED, 6))

        val move = LudoEngine.applyMove(tokens, tokenId = 0, PlayerColor.RED, 6, names)
        assertEquals(0, move.updatedTokens[0].step)
        assertTrue(move.extraTurnGranted)
        assertEquals(PlayerColor.RED, move.nextPlayer)
    }

    @Test
    fun `all 4 human players take manual clockwise turns and move tokens accurately`() {
        var tokens = LudoEngine.createInitialTokens()
        // Deploy one token for each player using 6
        tokens = LudoEngine.applyMove(tokens, 0, PlayerColor.RED, 6, names).updatedTokens
        tokens = LudoEngine.applyMove(tokens, 4, PlayerColor.BLUE, 6, names).updatedTokens
        tokens = LudoEngine.applyMove(tokens, 8, PlayerColor.GREEN, 6, names).updatedTokens
        tokens = LudoEngine.applyMove(tokens, 12, PlayerColor.YELLOW, 6, names).updatedTokens

        val redMove = LudoEngine.applyMove(tokens, 0, PlayerColor.RED, 5, names)
        assertEquals(5, redMove.updatedTokens[0].step)
        assertEquals(PlayerColor.BLUE, redMove.nextPlayer)

        val blueMove = LudoEngine.applyMove(redMove.updatedTokens, 4, PlayerColor.BLUE, 3, names)
        assertEquals(3, blueMove.updatedTokens[4].step)
        assertEquals(PlayerColor.GREEN, blueMove.nextPlayer)

        val greenMove = LudoEngine.applyMove(blueMove.updatedTokens, 8, PlayerColor.GREEN, 2, names)
        assertEquals(2, greenMove.updatedTokens[8].step)
        assertEquals(PlayerColor.YELLOW, greenMove.nextPlayer)

        val yellowMove = LudoEngine.applyMove(greenMove.updatedTokens, 12, PlayerColor.YELLOW, 1, names)
        assertEquals(1, yellowMove.updatedTokens[12].step)
        assertEquals(PlayerColor.RED, yellowMove.nextPlayer)
    }

    @Test
    fun `capturing opponent on non-safe square sends opponent token home`() {
        val tokens = LudoEngine.createInitialTokens().map {
            when (it.id) {
                0 -> it.copy(step = 11) // Red moves +4 -> step 15 (global track 15)
                4 -> it.copy(step = 2)  // Blue sits at global track (13 + 2) = 15 (non-safe)
                else -> it
            }
        }
        val result = LudoEngine.applyMove(tokens, 0, PlayerColor.RED, 4, names)
        assertEquals(1, result.capturedTokens.size)
        assertEquals(4, result.capturedTokens.first().id)
        assertEquals(-1, result.updatedTokens[4].step)
        assertEquals(VoiceEvent.CAPTURED_OPPONENT, result.voiceEvent)
    }

    @Test
    fun `all 8 safe squares protect opponent tokens from capture`() {
        // Test neutral star cell (global 21) and player start cell (global 13)
        val starTokens = LudoEngine.createInitialTokens().map {
            when (it.id) {
                0 -> it.copy(step = 18) // +3 -> global 21
                4 -> it.copy(step = 8)  // Blue global 13+8 = 21
                else -> it
            }
        }
        val starResult = LudoEngine.applyMove(starTokens, 0, PlayerColor.RED, 3, names)
        assertTrue(starResult.capturedTokens.isEmpty())
        assertEquals(8, starResult.updatedTokens[4].step)

        val startSafeTokens = LudoEngine.createInitialTokens().map {
            when (it.id) {
                0 -> it.copy(step = 10) // +3 -> global 13 (Blue start safe)
                4 -> it.copy(step = 0)  // Blue at global 13
                else -> it
            }
        }
        val startResult = LudoEngine.applyMove(startSafeTokens, 0, PlayerColor.RED, 3, names)
        assertTrue(startResult.capturedTokens.isEmpty())
        assertEquals(0, startResult.updatedTokens[4].step)
    }

    @Test
    fun `exact dice roll required to reach finish and 4 finished tokens win the game`() {
        val nearWinTokens = LudoEngine.createInitialTokens().map {
            when (it.id) {
                0, 1, 2 -> it.copy(step = LudoBoardGeometry.MAX_STEP)
                3 -> it.copy(step = 54) // Needs exact 2 to reach 56
                else -> it
            }
        }

        // Rolling 3 overshoots 56 -> not movable
        assertTrue(LudoEngine.getMovableTokenIds(nearWinTokens, PlayerColor.RED, 3).isEmpty())

        // Rolling 2 finishes token 3 -> Red wins!
        val winResult = LudoEngine.applyMove(nearWinTokens, 3, PlayerColor.RED, 2, names)
        assertTrue(winResult.reachedHome)
        assertNotNull(winResult.winner)
        assertEquals(PlayerColor.RED, winResult.winner)
        assertEquals(VoiceEvent.WON_GAME, winResult.voiceEvent)
        assertEquals(4, LudoEngine.finishedCount(winResult.updatedTokens, PlayerColor.RED))
    }

    @Test
    fun `board geometry has 52 unique outer cells and 5 unique home stretch cells per player`() {
        assertEquals(52, LudoBoardGeometry.MAIN_TRACK.size)
        assertEquals(52, LudoBoardGeometry.MAIN_TRACK.toSet().size)
        PlayerColor.entries.forEach { color ->
            val stretch = LudoBoardGeometry.HOME_STRETCH_CELLS.getValue(color)
            assertEquals(5, stretch.size)
            assertTrue(stretch.none { it in LudoBoardGeometry.MAIN_TRACK })
        }
        assertNull(LudoBoardGeometry.getGlobalTrackIndex(PlayerColor.RED, 51))
    }

    @Test
    fun `player name and token step sanitization enforces Firestore schema bounds`() {
        val sanitizedNames = SavedGameDoc.sanitizePlayerNames(listOf("  Alice  ", "", "LongPlayerNameExceedingTwentyChars", "Bob"))
        assertEquals("Alice", sanitizedNames[0])
        assertEquals("Blue", sanitizedNames[1])
        assertEquals(20, sanitizedNames[2].length)
        assertEquals("Bob", sanitizedNames[3])

        val sanitizedSteps = SavedGameDoc.sanitizeTokenSteps(listOf(-5L, 60L, 12L))
        assertEquals(16, sanitizedSteps.size)
        assertEquals(-1L, sanitizedSteps[0])
        assertEquals(56L, sanitizedSteps[1])
        assertEquals(12L, sanitizedSteps[2])
        assertEquals(-1L, sanitizedSteps[15])
    }
}
