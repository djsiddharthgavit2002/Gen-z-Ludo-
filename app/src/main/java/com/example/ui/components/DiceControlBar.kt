package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.PlayerColor
import com.example.ui.theme.NightBorder
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NightSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DiceControlBar(
    currentPlayer: PlayerColor,
    currentPlayerName: String,
    diceValue: Int,
    displayDiceValue: Int,
    isDiceRolling: Boolean,
    hasRolled: Boolean,
    isTokenAnimating: Boolean,
    voiceEnabled: Boolean,
    activityMessage: String,
    activeVoiceLabel: String?,
    onToggleVoice: () -> Unit,
    onRollDice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canRoll = !hasRolled && !isDiceRolling && !isTokenAnimating
    val diceRotation by animateFloatAsState(
        targetValue = if (isDiceRolling) 360f else 0f,
        animationSpec = spring(stiffness = 280f, dampingRatio = 0.55f),
        label = "diceRotation"
    )
    val diceScale by animateFloatAsState(
        targetValue = if (isDiceRolling) 1.12f else 1f,
        animationSpec = spring(stiffness = 380f, dampingRatio = 0.6f),
        label = "diceScale"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = NightSurface,
        border = BorderStroke(1.5.dp, currentPlayer.primaryColor.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Activity message + voice playing pill + quick mute
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = activityMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("activity_message_text")
                )
                if (activeVoiceLabel != null && voiceEnabled) {
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NightSurfaceElevated,
                        border = BorderStroke(1.dp, NightBorder)
                    ) {
                        Text(
                            text = activeVoiceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                androidx.compose.material3.IconButton(
                    onClick = onToggleVoice,
                    modifier = Modifier.testTag("voice_quick_toggle")
                ) {
                    Icon(
                        imageVector = if (voiceEnabled) androidx.compose.material.icons.Icons.Rounded.VolumeUp else androidx.compose.material.icons.Icons.Rounded.VolumeOff,
                        contentDescription = if (voiceEnabled) "Mute voices" else "Enable voices",
                        tint = if (voiceEnabled) PlayerColor.GREEN.primaryColor else TextSecondary
                    )
                }
            }

            // Dice visual + Large Manual Roll Dice Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                DiceFaceCard(
                    faceValue = if (hasRolled && diceValue in 1..6) diceValue else displayDiceValue,
                    accentColor = currentPlayer.primaryColor,
                    modifier = Modifier
                        .size(64.dp)
                        .scale(diceScale)
                        .rotate(diceRotation)
                        .testTag("dice_face")
                )

                Button(
                    onClick = onRollDice,
                    enabled = canRoll,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = currentPlayer.primaryColor,
                        contentColor = if (currentPlayer == PlayerColor.YELLOW || currentPlayer == PlayerColor.GREEN) {
                            Color(0xFF0A101A)
                        } else {
                            Color.White
                        },
                        disabledContainerColor = NightSurfaceElevated,
                        disabledContentColor = TextSecondary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("roll_dice_button")
                ) {
                    Icon(
                        imageVector = if (hasRolled) Icons.Rounded.TouchApp else Icons.Rounded.Casino,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            isDiceRolling -> "Rolling..."
                            isTokenAnimating -> "Moving..."
                            hasRolled -> "Tap a Highlighted Token"
                            else -> "Roll Dice ($currentPlayerName)"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun DiceFaceCard(
    faceValue: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .shadow(8.dp, RoundedCornerShape(16.dp))
            .background(Color(0xFFFDFEFF), RoundedCornerShape(16.dp))
            .border(3.dp, accentColor, RoundedCornerShape(16.dp))
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(44.dp)) {
            val w = size.width
            val h = size.height
            val r = w * 0.115f
            val pipColor = Color(0xFF12182B)

            val tl = Offset(w * 0.22f, h * 0.22f)
            val tr = Offset(w * 0.78f, h * 0.22f)
            val ml = Offset(w * 0.22f, h * 0.50f)
            val center = Offset(w * 0.50f, h * 0.50f)
            val mr = Offset(w * 0.78f, h * 0.50f)
            val bl = Offset(w * 0.22f, h * 0.78f)
            val br = Offset(w * 0.78f, h * 0.78f)

            val pips = when (faceValue.coerceIn(1, 6)) {
                1 -> listOf(center)
                2 -> listOf(tl, br)
                3 -> listOf(tl, center, br)
                4 -> listOf(tl, tr, bl, br)
                5 -> listOf(tl, tr, center, bl, br)
                else -> listOf(tl, tr, ml, mr, bl, br)
            }
            pips.forEach { pt ->
                drawCircle(color = pipColor, radius = r, center = pt)
            }
        }
    }
}
