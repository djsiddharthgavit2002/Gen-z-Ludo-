package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.MatchRecordDoc
import com.example.game.PlayerColor
import com.example.ui.UiState
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NightBg
import com.example.ui.theme.NightBorder
import com.example.ui.theme.NightSurface
import com.example.ui.theme.NightSurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun SoundSettingsDialog(
    voiceEnabled: Boolean,
    voiceVolume: Float,
    playerNames: List<String>,
    onToggleVoice: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onTestVoice: (PlayerColor) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            border = BorderStroke(1.5.dp, NightBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Voice & Sound Settings",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                // Voice ON/OFF switch
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NightSurfaceElevated,
                    border = BorderStroke(1.dp, NightBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (voiceEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                contentDescription = null,
                                tint = if (voiceEnabled) PlayerColor.GREEN.primaryColor else TextSecondary
                            )
                            Column {
                                Text("Funny Player Voices", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = if (voiceEnabled) "ON — plays on roll, 6, capture & win" else "MUTED",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = voiceEnabled,
                            onCheckedChange = onToggleVoice,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = PlayerColor.GREEN.primaryColor),
                            modifier = Modifier.testTag("sound_settings_voice_switch")
                        )
                    }
                }

                // Volume Slider
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Voice Volume", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("${(voiceVolume * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    Slider(
                        value = voiceVolume,
                        onValueChange = onVolumeChange,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = PlayerColor.BLUE.primaryColor,
                            activeTrackColor = PlayerColor.BLUE.primaryColor
                        ),
                        modifier = Modifier.testTag("sound_settings_volume_slider")
                    )
                }

                HorizontalDivider(color = NightBorder)

                Text(
                    text = "Test Player Voices",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )

                PlayerColor.entries.forEach { player ->
                    val name = playerNames.getOrElse(player.index) { player.defaultName }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NightSurfaceElevated,
                        border = BorderStroke(1.dp, player.primaryColor.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(player.primaryColor)
                                )
                                Column {
                                    Text(name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(player.voiceClipTitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                            }
                            Button(
                                onClick = { onTestVoice(player) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = player.primaryColor,
                                    contentColor = if (player == PlayerColor.YELLOW || player == PlayerColor.GREEN) Color(0xFF0A101A) else Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("test_voice_${player.name.lowercase()}")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Test Voice")
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Done")
                }
            }
        }
    }
}

@Composable
fun CustomizePlayersDialog(
    currentNames: List<String>,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val editableNames = remember(currentNames) {
        mutableStateListOf(
            currentNames.getOrElse(0) { PlayerColor.RED.defaultName },
            currentNames.getOrElse(1) { PlayerColor.BLUE.defaultName },
            currentNames.getOrElse(2) { PlayerColor.GREEN.defaultName },
            currentNames.getOrElse(3) { PlayerColor.YELLOW.defaultName }
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            border = BorderStroke(1.5.dp, NightBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Customize 4 Human Players", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(
                    "All 4 players play manually in clockwise order on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                PlayerColor.entries.forEachIndexed { idx, player ->
                    OutlinedTextField(
                        value = editableNames[idx],
                        onValueChange = { input ->
                            if (input.length <= 20) editableNames[idx] = input
                        },
                        singleLine = true,
                        label = { Text("${player.defaultName} Player (${player.voiceClipTitle})") },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(player.primaryColor)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_name_input_${player.name.lowercase()}")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            PlayerColor.entries.forEachIndexed { idx, p ->
                                editableNames[idx] = p.defaultName
                            }
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Reset")
                    }
                    Button(
                        onClick = {
                            onSave(editableNames.toList())
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_player_names_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Save Names")
                    }
                }
            }
        }
    }
}

@Composable
fun GameRulesDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            border = BorderStroke(1.5.dp, NightBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ludo Rules & Funny Voices", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                val rules = listOf(
                    "4 Human Players Only" to "Red, Blue, Green, and Yellow take manual turns in clockwise order. Zero AI or bots.",
                    "Rolling 6 to Exit Home" to "Roll a 6 to bring a pawn out of your Home Yard onto your colored Start square.",
                    "Extra Turn on 6" to "Rolling a 6 gives you a bonus roll after moving a token.",
                    "Manual Token Selection" to "Highlighted pawns are legal moves. Tap the exact pawn you want to advance.",
                    "Safe & Star Squares" to "All 4 colored Start cells and 4 Star cells are safe — pawns there cannot be captured.",
                    "Captures" to "Landing on an opponent's pawn on a non-safe cell sends it back to their Home Yard!",
                    "Exact Finish Roll" to "Travel 52 outer cells + 5 colored home-stretch cells, then land in the Center Finish with an exact dice roll. First player to finish all 4 pawns wins!",
                    "Funny Voices" to "Each player plays their custom MP3 voice on dice rolls, rolling 6, captures, reaching Home, and winning!"
                )

                rules.forEach { (title, desc) ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NightSurfaceElevated
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                            Spacer(Modifier.height(2.dp))
                            Text(desc, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Got It!")
                }
            }
        }
    }
}

@Composable
fun RestartConfirmationDialog(
    onConfirmRestart: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("Start New Game?", style = MaterialTheme.typography.titleLarge) },
        text = { Text("This will reset all 16 tokens back to their Home Yards and begin a fresh 4-player match.") },
        confirmButton = {
            Button(
                onClick = {
                    onConfirmRestart()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = PlayerColor.RED.primaryColor),
                modifier = Modifier.testTag("confirm_restart_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Restart")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun HistoryAndAccountDialog(
    userEmail: String?,
    historyState: UiState<List<MatchRecordDoc>>,
    onDeleteRecord: (String) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            border = BorderStroke(1.5.dp, NightBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Cloud Account & History", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NightSurfaceElevated,
                    border = BorderStroke(1.dp, NightBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Signed in with Google", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(userEmail ?: "Player", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onSignOut()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sign Out")
                        }
                    }
                }

                Text("Completed Matches", style = MaterialTheme.typography.titleMedium, color = TextPrimary)

                when (historyState) {
                    is UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        }
                    }
                    is UiState.Error -> {
                        Text(
                            text = historyState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PlayerColor.RED.primaryColor
                        )
                    }
                    is UiState.Success -> {
                        if (historyState.data.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = NightSurfaceElevated
                            ) {
                                Text(
                                    text = "No completed matches saved yet. Finish a 4-player game to record your first champion!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.heightIn(max = 240.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(historyState.data, key = { it.id }) { item ->
                                    val winColor = PlayerColor.fromIndex(item.winnerIndex.toInt())
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = NightSurfaceElevated,
                                        border = BorderStroke(1.dp, winColor.primaryColor.copy(alpha = 0.5f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.EmojiEvents,
                                                    contentDescription = null,
                                                    tint = winColor.primaryColor
                                                )
                                                Column {
                                                    Text(
                                                        text = "${item.winnerName} Won!",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = TextPrimary
                                                    )
                                                    Text(
                                                        text = "${item.turnCount} turns • ${item.playerNames.joinToString(", ")}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondary
                                                    )
                                                }
                                            }
                                            if (item.id.isNotBlank()) {
                                                IconButton(onClick = { onDeleteRecord(item.id) }) {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Delete match record",
                                                        tint = TextSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class ConfettiPiece(
    val xFraction: Float,
    val startYOffset: Float,
    val speed: Float,
    val swayAmp: Float,
    val sizeDp: Float,
    val rotationSpeed: Float,
    val color: Color
)

@Composable
fun WinnerCelebrationOverlay(
    winner: PlayerColor,
    winnerName: String,
    turnCount: Int,
    onPlayAgain: () -> Unit,
    modifier: Modifier = Modifier
) {
    val confettiPieces = remember {
        val palette = listOf(
            PlayerColor.RED.primaryColor,
            PlayerColor.BLUE.primaryColor,
            PlayerColor.GREEN.primaryColor,
            PlayerColor.YELLOW.primaryColor,
            Color.White
        )
        List(70) { idx ->
            ConfettiPiece(
                xFraction = Random.nextFloat(),
                startYOffset = Random.nextFloat(),
                speed = 0.55f + Random.nextFloat() * 0.9f,
                swayAmp = 18f + Random.nextFloat() * 35f,
                sizeDp = 7f + Random.nextFloat() * 9f,
                rotationSpeed = (Random.nextFloat() - 0.5f) * 360f,
                color = palette[idx % palette.size]
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "confetti")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confettiProgress"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(NightBg.copy(alpha = 0.78f))
            .testTag("winner_celebration_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            confettiPieces.forEach { piece ->
                val yNorm = (piece.startYOffset + progress * piece.speed) % 1.1f - 0.05f
                val xPx = piece.xFraction * size.width + sin(progress * 6.28f + piece.startYOffset * 10f) * piece.swayAmp
                val yPx = yNorm * size.height
                val piecePx = piece.sizeDp.dp.toPx()
                rotate(
                    degrees = progress * piece.rotationSpeed,
                    pivot = Offset(xPx, yPx)
                ) {
                    drawRect(
                        color = piece.color,
                        topLeft = Offset(xPx - piecePx / 2f, yPx - piecePx / 4f),
                        size = Size(piecePx, piecePx * 0.55f)
                    )
                }
            }
        }

        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = NightSurface),
            border = BorderStroke(3.dp, winner.primaryColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 20.dp),
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth()
                .widthIn(max = 400.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(winner.softColor)
                        .border(3.dp, winner.primaryColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = "Winner Trophy",
                        tint = GoldAccent,
                        modifier = Modifier.size(46.dp)
                    )
                }

                Text(
                    text = "$winnerName Wins!",
                    style = MaterialTheme.typography.displaySmall,
                    color = winner.primaryColor,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "All 4 ${winner.defaultName} pawns reached Home in $turnCount turns!",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )

                Button(
                    onClick = onPlayAgain,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = winner.primaryColor,
                        contentColor = if (winner == PlayerColor.YELLOW || winner == PlayerColor.GREEN) Color(0xFF0A101A) else Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("play_again_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Play Again", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
