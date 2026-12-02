package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BlueDark
import com.example.ui.theme.BluePrimary
import com.example.ui.theme.BlueSoft
import com.example.ui.theme.GreenDark
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.GreenSoft
import com.example.ui.theme.RedDark
import com.example.ui.theme.RedPrimary
import com.example.ui.theme.RedSoft
import com.example.ui.theme.YellowDark
import com.example.ui.theme.YellowPrimary
import com.example.ui.theme.YellowSoft

enum class PlayerColor(
    val index: Int,
    val defaultName: String,
    val voiceClipTitle: String,
    val primaryColor: Color,
    val darkColor: Color,
    val softColor: Color
) {
    RED(0, "Red", "anime-ahh.mp3", RedPrimary, RedDark, RedSoft),
    BLUE(1, "Blue", "faaaa.mp3", BluePrimary, BlueDark, BlueSoft),
    GREEN(2, "Green", "sheru-bhai.mp3", GreenPrimary, GreenDark, GreenSoft),
    YELLOW(3, "Yellow", "raja-gujjar.mp3", YellowPrimary, YellowDark, YellowSoft);

    fun nextClockwise(): PlayerColor = entries[(index + 1) % entries.size]

    companion object {
        fun fromIndex(index: Int): PlayerColor = entries.getOrElse(index) { RED }
    }
}

enum class VoiceEvent {
    DICE_ROLLED,
    ROLLED_SIX,
    CAPTURED_OPPONENT,
    REACHED_HOME,
    WON_GAME,
    TEST_VOICE
}

data class BoardCoord(val row: Int, val col: Int)

data class TokenState(
    val id: Int, // 0..15 (player.index * 4 + localIndex)
    val owner: PlayerColor,
    val localIndex: Int, // 0..3
    val step: Int // -1 = Home yard, 0..50 = Main 52-cell track, 51..55 = Home stretch, 56 = Finished
) {
    val isInHomeBase: Boolean get() = step == -1
    val isFinished: Boolean get() = step == 56
}

object LudoBoardGeometry {
    const val TRACK_LENGTH = 52
    const val MAX_STEP = 56 // 51..55 = 5 colored lane cells, 56 = finish triangle (6th cell)

    // Clockwise 52-cell track starting at Red's start square (row 6, col 1)
    val MAIN_TRACK: List<BoardCoord> = listOf(
        // Left arm top row -> right (0..4)
        BoardCoord(6, 1), // 0: Red Start (SAFE)
        BoardCoord(6, 2), // 1
        BoardCoord(6, 3), // 2
        BoardCoord(6, 4), // 3
        BoardCoord(6, 5), // 4
        // Top arm left col -> up (5..10)
        BoardCoord(5, 6), // 5
        BoardCoord(4, 6), // 6
        BoardCoord(3, 6), // 7
        BoardCoord(2, 6), // 8: Star Safe
        BoardCoord(1, 6), // 9
        BoardCoord(0, 6), // 10
        // Top turn (11..12)
        BoardCoord(0, 7), // 11: Blue home stretch entrance
        BoardCoord(0, 8), // 12
        // Top arm right col -> down (13..17)
        BoardCoord(1, 8), // 13: Blue Start (SAFE)
        BoardCoord(2, 8), // 14
        BoardCoord(3, 8), // 15
        BoardCoord(4, 8), // 16
        BoardCoord(5, 8), // 17
        // Right arm top row -> right (18..23)
        BoardCoord(6, 9), // 18
        BoardCoord(6, 10), // 19
        BoardCoord(6, 11), // 20
        BoardCoord(6, 12), // 21: Star Safe
        BoardCoord(6, 13), // 22
        BoardCoord(6, 14), // 23
        // Right turn (24..25)
        BoardCoord(7, 14), // 24: Green home stretch entrance
        BoardCoord(8, 14), // 25
        // Right arm bottom row -> left (26..30)
        BoardCoord(8, 13), // 26: Green Start (SAFE)
        BoardCoord(8, 12), // 27
        BoardCoord(8, 11), // 28
        BoardCoord(8, 10), // 29
        BoardCoord(8, 9), // 30
        // Bottom arm right col -> down (31..36)
        BoardCoord(9, 8), // 31
        BoardCoord(10, 8), // 32
        BoardCoord(11, 8), // 33
        BoardCoord(12, 8), // 34: Star Safe
        BoardCoord(13, 8), // 35
        BoardCoord(14, 8), // 36
        // Bottom turn (37..38)
        BoardCoord(14, 7), // 37: Yellow home stretch entrance
        BoardCoord(14, 6), // 38
        // Bottom arm left col -> up (39..43)
        BoardCoord(13, 6), // 39: Yellow Start (SAFE)
        BoardCoord(12, 6), // 40
        BoardCoord(11, 6), // 41
        BoardCoord(10, 6), // 42
        BoardCoord(9, 6), // 43
        // Left arm bottom row -> left (44..49)
        BoardCoord(8, 5), // 44
        BoardCoord(8, 4), // 45
        BoardCoord(8, 3), // 46
        BoardCoord(8, 2), // 47: Star Safe
        BoardCoord(8, 1), // 48
        BoardCoord(8, 0), // 49
        // Left turn (50..51)
        BoardCoord(7, 0), // 50: Red home stretch entrance
        BoardCoord(6, 0)  // 51
    )

    val START_TRACK_INDEX: Map<PlayerColor, Int> = mapOf(
        PlayerColor.RED to 0,
        PlayerColor.BLUE to 13,
        PlayerColor.GREEN to 26,
        PlayerColor.YELLOW to 39
    )

    val STAR_TRACK_INDICES: Set<Int> = setOf(8, 21, 34, 47)

    val SAFE_TRACK_INDICES: Set<Int> = setOf(0, 8, 13, 21, 26, 34, 39, 47)

    val HOME_STRETCH_CELLS: Map<PlayerColor, List<BoardCoord>> = mapOf(
        PlayerColor.RED to listOf(
            BoardCoord(7, 1), BoardCoord(7, 2), BoardCoord(7, 3), BoardCoord(7, 4), BoardCoord(7, 5)
        ),
        PlayerColor.BLUE to listOf(
            BoardCoord(1, 7), BoardCoord(2, 7), BoardCoord(3, 7), BoardCoord(4, 7), BoardCoord(5, 7)
        ),
        PlayerColor.GREEN to listOf(
            BoardCoord(7, 13), BoardCoord(7, 12), BoardCoord(7, 11), BoardCoord(7, 10), BoardCoord(7, 9)
        ),
        PlayerColor.YELLOW to listOf(
            BoardCoord(13, 7), BoardCoord(12, 7), BoardCoord(11, 7), BoardCoord(10, 7), BoardCoord(9, 7)
        )
    )

    // Center 3x3 finish triangle positions (grid coordinates in 0..15)
    val FINISH_ANCHORS: Map<PlayerColor, Pair<Float, Float>> = mapOf(
        PlayerColor.RED to Pair(6.65f, 7.5f),
        PlayerColor.BLUE to Pair(7.5f, 6.65f),
        PlayerColor.GREEN to Pair(8.35f, 7.5f),
        PlayerColor.YELLOW to Pair(7.5f, 8.35f)
    )

    // Base yard slot centers (in 0..15 grid coordinates) for each player's 4 tokens
    val HOME_YARD_CENTERS: Map<PlayerColor, List<Pair<Float, Float>>> = mapOf(
        PlayerColor.RED to listOf(
            Pair(2.0f, 2.0f), Pair(4.0f, 2.0f), Pair(2.0f, 4.0f), Pair(4.0f, 4.0f)
        ),
        PlayerColor.BLUE to listOf(
            Pair(11.0f, 2.0f), Pair(13.0f, 2.0f), Pair(11.0f, 4.0f), Pair(13.0f, 4.0f)
        ),
        PlayerColor.GREEN to listOf(
            Pair(11.0f, 11.0f), Pair(13.0f, 11.0f), Pair(11.0f, 13.0f), Pair(13.0f, 13.0f)
        ),
        PlayerColor.YELLOW to listOf(
            Pair(2.0f, 11.0f), Pair(4.0f, 11.0f), Pair(2.0f, 13.0f), Pair(4.0f, 13.0f)
        )
    )

    fun getGlobalTrackIndex(owner: PlayerColor, step: Int): Int? {
        if (step !in 0..50) return null
        val startIdx = START_TRACK_INDEX.getValue(owner)
        return (startIdx + step) % TRACK_LENGTH
    }

    /**
     * Returns the (x, y) center coordinate in 15x15 grid units (0f..15f), where x=col+0.5, y=row+0.5.
     */
    fun getGridCenter(owner: PlayerColor, localIndex: Int, step: Int): Pair<Float, Float> {
        return when {
            step == -1 -> HOME_YARD_CENTERS.getValue(owner)[localIndex]
            step in 0..50 -> {
                val globalIdx = getGlobalTrackIndex(owner, step)!!
                val coord = MAIN_TRACK[globalIdx]
                Pair(coord.col + 0.5f, coord.row + 0.5f)
            }
            step in 51..55 -> {
                val coord = HOME_STRETCH_CELLS.getValue(owner)[step - 51]
                Pair(coord.col + 0.5f, coord.row + 0.5f)
            }
            else -> FINISH_ANCHORS.getValue(owner)
        }
    }
}
