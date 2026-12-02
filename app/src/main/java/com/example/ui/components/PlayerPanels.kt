package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.LudoEngine
import com.example.game.PlayerColor
import com.example.game.TokenState
import com.example.ui.theme.NightBorder
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NightSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PlayerPanelsPair(
    leftPlayer: PlayerColor,
    rightPlayer: PlayerColor,
    tokens: List<TokenState>,
    currentPlayer: PlayerColor,
    playerNames: List<String>,
    onTestVoice: (PlayerColor) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PlayerStatusCard(
            player = leftPlayer,
            displayName = playerNames.getOrElse(leftPlayer.index) { leftPlayer.defaultName },
            finishedCount = LudoEngine.finishedCount(tokens, leftPlayer),
            isCurrentTurn = currentPlayer == leftPlayer,
            onTestVoice = { onTestVoice(leftPlayer) },
            modifier = Modifier.weight(1f)
        )
        PlayerStatusCard(
            player = rightPlayer,
            displayName = playerNames.getOrElse(rightPlayer.index) { rightPlayer.defaultName },
            finishedCount = LudoEngine.finishedCount(tokens, rightPlayer),
            isCurrentTurn = currentPlayer == rightPlayer,
            onTestVoice = { onTestVoice(rightPlayer) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun PlayerStatusCard(
    player: PlayerColor,
    displayName: String,
    finishedCount: Int,
    isCurrentTurn: Boolean,
    onTestVoice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (isCurrentTurn) player.softColor else NightSurface,
        animationSpec = tween(220),
        label = "panelBg_${player.name}"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isCurrentTurn) player.primaryColor else NightBorder,
        animationSpec = tween(220),
        label = "panelBorder_${player.name}"
    )

    Surface(
        modifier = modifier.testTag("player_panel_${player.name.lowercase()}"),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (isCurrentTurn) 2.dp else 1.dp, borderColor),
        tonalElevation = if (isCurrentTurn) 6.dp else 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(player.primaryColor)
                            .border(1.5.dp, Color.White, CircleShape)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onTestVoice)
                        .testTag("quick_voice_${player.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(NightSurfaceElevated)
                            .border(1.dp, NightBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = "Test ${displayName} voice",
                            tint = player.primaryColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                // 4 Finished home pip indicators
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(4) { idx ->
                        val done = idx < finishedCount
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(
                                    if (done) player.primaryColor else NightSurfaceElevated
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (done) Color.White else NightBorder,
                                    shape = CircleShape
                                )
                        )
                    }
                }

                if (isCurrentTurn) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = player.primaryColor
                    ) {
                        Text(
                            text = "TURN",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (player == PlayerColor.YELLOW || player == PlayerColor.GREEN) {
                                Color(0xFF0A101A)
                            } else {
                                Color.White
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Text(
                        text = "$finishedCount/4",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}
