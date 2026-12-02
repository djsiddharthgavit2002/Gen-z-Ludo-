package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.game.LudoBoardGeometry
import com.example.game.PlayerColor
import com.example.game.TokenState
import com.example.ui.theme.BoardHomeInner
import com.example.ui.theme.BoardOuterFrame
import com.example.ui.theme.BoardSafeStar
import com.example.ui.theme.BoardTrackCell
import com.example.ui.theme.BoardTrackStroke
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NightBorder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun LudoBoardView(
    tokens: List<TokenState>,
    currentPlayer: PlayerColor,
    movableTokenIds: Set<Int>,
    onTokenSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "boardPulse")
    val pulseFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseFraction"
    )

    // Pre-group tokens that share the exact same board coordinate so stacked tokens offset neatly
    val clusterOffsets = remember(tokens) {
        val grouped = tokens.groupBy { token ->
            when {
                token.isInHomeBase -> "home_${token.owner.index}_${token.localIndex}"
                token.isFinished -> "finish_${token.owner.index}"
                else -> {
                    val pos = LudoBoardGeometry.getGridCenter(token.owner, token.localIndex, token.step)
                    "${(pos.first * 10).roundToInt()}_${(pos.second * 10).roundToInt()}"
                }
            }
        }
        val offsets = mutableMapOf<Int, Pair<Float, Float>>()
        grouped.values.forEach { group ->
            if (group.size <= 1) {
                group.forEach { offsets[it.id] = 0f to 0f }
            } else {
                val radius = 0.22f
                group.forEachIndexed { idx, t ->
                    val angle = (2.0 * PI * idx) / group.size
                    offsets[t.id] = (cos(angle) * radius).toFloat() to (sin(angle) * radius).toFloat()
                }
            }
        }
        offsets
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .shadow(16.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(BoardOuterFrame)
            .border(2.dp, NightBorder, RoundedCornerShape(22.dp))
            .padding(6.dp)
            .testTag("ludo_board")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(BoardTrackCell)
        ) {
            val boardWidthPx = constraints.maxWidth.toFloat()
            val cellSizePx = boardWidthPx / 15f
            val cellSizeDp = maxWidth / 15f

            Canvas(modifier = Modifier.fillMaxSize()) {
                val cell = size.width / 15f
                drawTrackGrid(cell)
                drawHomeStretchLanes(cell)
                drawSafeStarsAndStarts(cell)
                drawCornerHomeYards(cell, currentPlayer, pulseFraction)
                drawCenterFinishTriangles(cell)
            }

            // Render all 16 tokens on top of the board canvas
            val sortedTokens = remember(tokens, movableTokenIds) {
                // Draw non-movable tokens first, movable tokens on top so they are always tappable
                tokens.sortedBy { if (it.id in movableTokenIds) 1 else 0 }
            }

            sortedTokens.forEach { token ->
                val isMovable = token.id in movableTokenIds
                val baseCenter = LudoBoardGeometry.getGridCenter(token.owner, token.localIndex, token.step)
                val cluster = clusterOffsets[token.id] ?: (0f to 0f)

                val animX by animateFloatAsState(
                    targetValue = baseCenter.first + cluster.first,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.78f),
                    label = "tokenX_${token.id}"
                )
                val animY by animateFloatAsState(
                    targetValue = baseCenter.second + cluster.second,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.78f),
                    label = "tokenY_${token.id}"
                )

                val isClustered = (cluster.first != 0f || cluster.second != 0f) && !token.isInHomeBase
                val visualFraction = when {
                    token.isInHomeBase -> 0.88f
                    token.isFinished -> 0.62f
                    isClustered -> 0.68f
                    else -> 0.84f
                }

                // Touch box is generous (>= 48.dp for movable tokens when space allows, centered on pawn)
                val hitSizeDp = if (isMovable) maxOf(cellSizeDp * 1.6f, 44.dp) else cellSizeDp * 1.1f
                val pawnVisualSizeDp = cellSizeDp * visualFraction * (if (isMovable) 1.05f + 0.10f * pulseFraction else 1f)

                val centerXPx = animX * cellSizePx
                val centerYPx = animY * cellSizePx

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset {
                            val halfHitPx = with(this) { (hitSizeDp / 2).toPx() }
                            IntOffset(
                                x = (centerXPx - halfHitPx).roundToInt(),
                                y = (centerYPx - halfHitPx).roundToInt()
                            )
                        }
                        .size(hitSizeDp)
                        .clip(CircleShape)
                        .then(
                            if (isMovable) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = false, color = Color.White),
                                    onClick = { onTokenSelected(token.id) }
                                )
                            } else {
                                Modifier
                            }
                        )
                        .semantics {
                            contentDescription = "${token.owner.defaultName} token ${token.localIndex + 1}" +
                                if (isMovable) ", movable, tap to move" else ""
                        }
                        .testTag("token_${token.owner.name.lowercase()}_${token.localIndex}")
                ) {
                    Canvas(modifier = Modifier.size(pawnVisualSizeDp)) {
                        val r = size.minDimension / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)

                        if (isMovable) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.85f),
                                radius = r * (1.28f + 0.14f * pulseFraction),
                                center = center,
                                style = Stroke(width = size.minDimension * 0.13f)
                            )
                            drawCircle(
                                color = GoldAccent.copy(alpha = 0.45f),
                                radius = r * (1.16f + 0.08f * pulseFraction),
                                center = center
                            )
                        }

                        // Drop shadow
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.35f),
                            radius = r * 0.92f,
                            center = Offset(center.x, center.y + r * 0.14f)
                        )
                        // Outer white rim
                        drawCircle(
                            color = Color.White,
                            radius = r * 0.92f,
                            center = center
                        )
                        // Main dark rim
                        drawCircle(
                            color = token.owner.darkColor,
                            radius = r * 0.78f,
                            center = center
                        )
                        // Vivid inner pawn body
                        drawCircle(
                            color = token.owner.primaryColor,
                            radius = r * 0.64f,
                            center = Offset(center.x, center.y - r * 0.04f)
                        )
                        // Specular highlight
                        drawCircle(
                            color = Color.White.copy(alpha = 0.60f),
                            radius = r * 0.22f,
                            center = Offset(center.x - r * 0.20f, center.y - r * 0.22f)
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawTrackGrid(cell: Float) {
    for (row in 0 until 15) {
        for (col in 0 until 15) {
            val inCornerYard =
                (row < 6 && col < 6) ||
                    (row < 6 && col >= 9) ||
                    (row >= 9 && col < 6) ||
                    (row >= 9 && col >= 9)
            val inCenter = row in 6..8 && col in 6..8
            if (!inCornerYard && !inCenter) {
                val topLeft = Offset(col * cell, row * cell)
                drawRect(
                    color = BoardTrackCell,
                    topLeft = topLeft,
                    size = Size(cell, cell)
                )
                drawRect(
                    color = BoardTrackStroke,
                    topLeft = topLeft,
                    size = Size(cell, cell),
                    style = Stroke(width = 1.2f)
                )
            }
        }
    }
}

private fun DrawScope.drawHomeStretchLanes(cell: Float) {
    LudoBoardGeometry.HOME_STRETCH_CELLS.forEach { (color, coords) ->
        coords.forEach { coord ->
            val topLeft = Offset(coord.col * cell, coord.row * cell)
            drawRect(
                color = color.primaryColor.copy(alpha = 0.85f),
                topLeft = topLeft,
                size = Size(cell, cell)
            )
            drawRect(
                color = Color.White.copy(alpha = 0.75f),
                topLeft = topLeft,
                size = Size(cell, cell),
                style = Stroke(width = 1.4f)
            )
        }
    }
}

private fun DrawScope.drawSafeStarsAndStarts(cell: Float) {
    // Player Start Squares
    LudoBoardGeometry.START_TRACK_INDEX.forEach { (playerColor, trackIdx) ->
        val coord = LudoBoardGeometry.MAIN_TRACK[trackIdx]
        val topLeft = Offset(coord.col * cell, coord.row * cell)
        drawRect(
            color = playerColor.primaryColor,
            topLeft = topLeft,
            size = Size(cell, cell)
        )
        drawRect(
            color = Color.White.copy(alpha = 0.85f),
            topLeft = topLeft,
            size = Size(cell, cell),
            style = Stroke(width = 1.5f)
        )
        drawStarShape(
            center = Offset((coord.col + 0.5f) * cell, (coord.row + 0.5f) * cell),
            outerRadius = cell * 0.30f,
            color = Color.White.copy(alpha = 0.92f)
        )
    }

    // Neutral Star Safe Squares
    LudoBoardGeometry.STAR_TRACK_INDICES.forEach { trackIdx ->
        val coord = LudoBoardGeometry.MAIN_TRACK[trackIdx]
        val topLeft = Offset(coord.col * cell, coord.row * cell)
        drawRect(
            color = BoardSafeStar,
            topLeft = topLeft,
            size = Size(cell, cell)
        )
        drawRect(
            color = BoardTrackStroke,
            topLeft = topLeft,
            size = Size(cell, cell),
            style = Stroke(width = 1.2f)
        )
        drawStarShape(
            center = Offset((coord.col + 0.5f) * cell, (coord.row + 0.5f) * cell),
            outerRadius = cell * 0.31f,
            color = Color(0xFF7B8AB8)
        )
    }
}

private fun DrawScope.drawCornerHomeYards(
    cell: Float,
    currentPlayer: PlayerColor,
    pulseFraction: Float
) {
    val yardOrigin = mapOf(
        PlayerColor.RED to Pair(0f, 0f),
        PlayerColor.BLUE to Pair(9f, 0f),
        PlayerColor.GREEN to Pair(9f, 9f),
        PlayerColor.YELLOW to Pair(0f, 9f)
    )

    PlayerColor.entries.forEach { color ->
        val (originCol, originRow) = yardOrigin.getValue(color)
        val yardTopLeft = Offset(originCol * cell, originRow * cell)
        val yardSize = Size(6f * cell, 6f * cell)
        val isActive = color == currentPlayer

        drawRect(
            color = color.primaryColor,
            topLeft = yardTopLeft,
            size = yardSize
        )

        // Active player corner highlight ring
        if (isActive) {
            drawRect(
                color = Color.White.copy(alpha = 0.45f + 0.45f * pulseFraction),
                topLeft = yardTopLeft,
                size = yardSize,
                style = Stroke(width = cell * 0.18f)
            )
        }

        // Inner white card inside the 6x6 home area
        val inset = cell * 0.85f
        val innerTopLeft = Offset(yardTopLeft.x + inset, yardTopLeft.y + inset)
        val innerSize = Size(6f * cell - inset * 2, 6f * cell - inset * 2)
        drawRoundRect(
            color = BoardHomeInner,
            topLeft = innerTopLeft,
            size = innerSize,
            cornerRadius = CornerRadius(cell * 0.65f, cell * 0.65f)
        )

        // 4 circular token sockets
        LudoBoardGeometry.HOME_YARD_CENTERS.getValue(color).forEach { (gx, gy) ->
            val slotCenter = Offset(gx * cell, gy * cell)
            drawCircle(
                color = color.primaryColor.copy(alpha = 0.22f),
                radius = cell * 0.56f,
                center = slotCenter
            )
            drawCircle(
                color = color.primaryColor,
                radius = cell * 0.56f,
                center = slotCenter,
                style = Stroke(width = cell * 0.08f)
            )
        }
    }
}

private fun DrawScope.drawCenterFinishTriangles(cell: Float) {
    val left = 6f * cell
    val top = 6f * cell
    val right = 9f * cell
    val bottom = 9f * cell
    val center = Offset(7.5f * cell, 7.5f * cell)

    // Red triangle (Left)
    drawPath(
        path = Path().apply {
            moveTo(left, top)
            lineTo(center.x, center.y)
            lineTo(left, bottom)
            close()
        },
        color = PlayerColor.RED.primaryColor
    )
    // Blue triangle (Top)
    drawPath(
        path = Path().apply {
            moveTo(left, top)
            lineTo(right, top)
            lineTo(center.x, center.y)
            close()
        },
        color = PlayerColor.BLUE.primaryColor
    )
    // Green triangle (Right)
    drawPath(
        path = Path().apply {
            moveTo(right, top)
            lineTo(right, bottom)
            lineTo(center.x, center.y)
            close()
        },
        color = PlayerColor.GREEN.primaryColor
    )
    // Yellow triangle (Bottom)
    drawPath(
        path = Path().apply {
            moveTo(left, bottom)
            lineTo(center.x, center.y)
            lineTo(right, bottom)
            close()
        },
        color = PlayerColor.YELLOW.primaryColor
    )

    // Crisp borders & center crown medallion
    drawRect(
        color = Color.White,
        topLeft = Offset(left, top),
        size = Size(3f * cell, 3f * cell),
        style = Stroke(width = 2f)
    )
    drawLine(Color.White, Offset(left, top), Offset(right, bottom), strokeWidth = 2f)
    drawLine(Color.White, Offset(right, top), Offset(left, bottom), strokeWidth = 2f)

    drawCircle(
        color = Color.White,
        radius = cell * 0.42f,
        center = center
    )
    drawStarShape(
        center = center,
        outerRadius = cell * 0.28f,
        color = GoldAccent
    )
}

private fun DrawScope.drawStarShape(
    center: Offset,
    outerRadius: Float,
    color: Color
) {
    val innerRadius = outerRadius * 0.45f
    val path = Path()
    for (i in 0 until 10) {
        val radius = if (i % 2 == 0) outerRadius else innerRadius
        val angle = -PI / 2.0 + (i * PI / 5.0)
        val x = center.x + (radius * cos(angle)).toFloat()
        val y = center.y + (radius * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}
