package com.example.ui

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.PlayerColor
import com.example.ui.components.CustomizePlayersDialog
import com.example.ui.components.DiceControlBar
import com.example.ui.components.GameRulesDialog
import com.example.ui.components.HistoryAndAccountDialog
import com.example.ui.components.LudoBoardView
import com.example.ui.components.PlayerPanelsPair
import com.example.ui.components.RestartConfirmationDialog
import com.example.ui.components.SoundSettingsDialog
import com.example.ui.components.WinnerCelebrationOverlay
import com.example.ui.theme.NightBg
import com.example.ui.theme.NightBorder
import com.example.ui.theme.NightSurface
import com.example.ui.theme.TextPrimary

@Composable
fun LudoGameScreen(
    viewModel: LudoViewModel,
    userEmail: String?,
    onSignOut: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val historyState by viewModel.matchHistory.collectAsStateWithLifecycle()

    var showSoundSettings by remember { mutableStateOf(false) }
    var showCustomizePlayers by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    var showRestartConfirm by remember { mutableStateOf(false) }
    var showAccountHistory by remember { mutableStateOf(false) }

    val context = LocalContext.current
    DisposableEffect(state.isFullscreen) {
        val window = (context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (state.isFullscreen) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        state.currentPlayer.softColor.copy(alpha = 0.72f),
                        NightBg
                    ),
                    radius = 1500f
                )
            )
            .then(
                if (state.isFullscreen) {
                    Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                } else {
                    Modifier
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                }
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TopGameHeader(
                isFullscreen = state.isFullscreen,
                onOpenSoundSettings = { showSoundSettings = true },
                onOpenCustomizePlayers = { showCustomizePlayers = true },
                onOpenRules = { showRules = true },
                onToggleFullscreen = { viewModel.toggleFullscreen() },
                onNewGameClicked = {
                    if (state.turnCount == 0 && !state.hasRolled && state.winner == null) {
                        viewModel.startNewGame()
                    } else {
                        showRestartConfirm = true
                    }
                },
                onOpenAccount = { showAccountHistory = true }
            )

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val isWide = maxWidth >= 680.dp && maxWidth > maxHeight
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            LudoBoardView(
                                tokens = state.tokens,
                                currentPlayer = state.currentPlayer,
                                movableTokenIds = state.movableTokenIds,
                                onTokenSelected = viewModel::selectToken,
                                modifier = Modifier.fillMaxHeight()
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.9f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
                        ) {
                            PlayerPanelsPair(
                                leftPlayer = PlayerColor.RED,
                                rightPlayer = PlayerColor.BLUE,
                                tokens = state.tokens,
                                currentPlayer = state.currentPlayer,
                                playerNames = state.playerNames,
                                onTestVoice = viewModel::testPlayerVoice
                            )
                            PlayerPanelsPair(
                                leftPlayer = PlayerColor.YELLOW,
                                rightPlayer = PlayerColor.GREEN,
                                tokens = state.tokens,
                                currentPlayer = state.currentPlayer,
                                playerNames = state.playerNames,
                                onTestVoice = viewModel::testPlayerVoice
                            )
                            DiceControlBar(
                                currentPlayer = state.currentPlayer,
                                currentPlayerName = state.playerNames.getOrElse(state.currentPlayer.index) { state.currentPlayer.defaultName },
                                diceValue = state.diceValue,
                                displayDiceValue = state.displayDiceValue,
                                isDiceRolling = state.isDiceRolling,
                                hasRolled = state.hasRolled,
                                isTokenAnimating = state.isTokenAnimating,
                                voiceEnabled = state.voiceEnabled,
                                activityMessage = state.activityMessages.firstOrNull() ?: "",
                                activeVoiceLabel = state.activeVoiceLabel,
                                onToggleVoice = { viewModel.setVoiceEnabled(!state.voiceEnabled) },
                                onRollDice = viewModel::rollDice
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 560.dp)
                            .align(Alignment.Center)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PlayerPanelsPair(
                            leftPlayer = PlayerColor.RED,
                            rightPlayer = PlayerColor.BLUE,
                            tokens = state.tokens,
                            currentPlayer = state.currentPlayer,
                            playerNames = state.playerNames,
                            onTestVoice = viewModel::testPlayerVoice
                        )

                        LudoBoardView(
                            tokens = state.tokens,
                            currentPlayer = state.currentPlayer,
                            movableTokenIds = state.movableTokenIds,
                            onTokenSelected = viewModel::selectToken,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 480.dp)
                        )

                        PlayerPanelsPair(
                            leftPlayer = PlayerColor.YELLOW,
                            rightPlayer = PlayerColor.GREEN,
                            tokens = state.tokens,
                            currentPlayer = state.currentPlayer,
                            playerNames = state.playerNames,
                            onTestVoice = viewModel::testPlayerVoice
                        )

                        DiceControlBar(
                            currentPlayer = state.currentPlayer,
                            currentPlayerName = state.playerNames.getOrElse(state.currentPlayer.index) { state.currentPlayer.defaultName },
                            diceValue = state.diceValue,
                            displayDiceValue = state.displayDiceValue,
                            isDiceRolling = state.isDiceRolling,
                            hasRolled = state.hasRolled,
                            isTokenAnimating = state.isTokenAnimating,
                            voiceEnabled = state.voiceEnabled,
                            activityMessage = state.activityMessages.firstOrNull() ?: "",
                            activeVoiceLabel = state.activeVoiceLabel,
                            onToggleVoice = { viewModel.setVoiceEnabled(!state.voiceEnabled) },
                            onRollDice = viewModel::rollDice
                        )

                        Spacer(Modifier.height(2.dp))
                    }
                }
            }
        }

        val winner = state.winner
        if (winner != null) {
            WinnerCelebrationOverlay(
                winner = winner,
                winnerName = state.playerNames.getOrElse(winner.index) { winner.defaultName },
                turnCount = state.turnCount,
                onPlayAgain = viewModel::startNewGame
            )
        }
    }

    if (showSoundSettings) {
        SoundSettingsDialog(
            voiceEnabled = state.voiceEnabled,
            voiceVolume = state.voiceVolume,
            playerNames = state.playerNames,
            onToggleVoice = viewModel::setVoiceEnabled,
            onVolumeChange = viewModel::setVoiceVolume,
            onTestVoice = viewModel::testPlayerVoice,
            onDismiss = { showSoundSettings = false }
        )
    }

    if (showCustomizePlayers) {
        CustomizePlayersDialog(
            currentNames = state.playerNames,
            onSave = viewModel::updatePlayerNames,
            onDismiss = { showCustomizePlayers = false }
        )
    }

    if (showRules) {
        GameRulesDialog(onDismiss = { showRules = false })
    }

    if (showRestartConfirm) {
        RestartConfirmationDialog(
            onConfirmRestart = viewModel::startNewGame,
            onDismiss = { showRestartConfirm = false }
        )
    }

    if (showAccountHistory) {
        HistoryAndAccountDialog(
            userEmail = userEmail,
            historyState = historyState,
            onDeleteRecord = viewModel::deleteMatchRecord,
            onSignOut = onSignOut,
            onDismiss = { showAccountHistory = false }
        )
    }
}

@Composable
private fun TopGameHeader(
    isFullscreen: Boolean,
    onOpenSoundSettings: () -> Unit,
    onOpenCustomizePlayers: () -> Unit,
    onOpenRules: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onNewGameClicked: () -> Unit,
    onOpenAccount: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = NightSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, NightBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Voice Ludo",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                modifier = Modifier.padding(start = 4.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                IconButton(
                    onClick = onOpenSoundSettings,
                    modifier = Modifier.testTag("open_sound_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Sound settings and test voices",
                        tint = TextPrimary
                    )
                }
                IconButton(
                    onClick = onOpenCustomizePlayers,
                    modifier = Modifier.testTag("open_players_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = "Customize player names",
                        tint = TextPrimary
                    )
                }
                IconButton(
                    onClick = onOpenRules,
                    modifier = Modifier.testTag("open_rules_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = "Game rules",
                        tint = TextPrimary
                    )
                }
                IconButton(
                    onClick = onToggleFullscreen,
                    modifier = Modifier.testTag("fullscreen_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        contentDescription = if (isFullscreen) "Exit full-screen" else "Full-screen mode",
                        tint = TextPrimary
                    )
                }
                IconButton(
                    onClick = onNewGameClicked,
                    modifier = Modifier.testTag("new_game_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "New game",
                        tint = PlayerColor.YELLOW.primaryColor
                    )
                }
                IconButton(
                    onClick = onOpenAccount,
                    modifier = Modifier.testTag("account_history_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = "Account and match history",
                        tint = PlayerColor.BLUE.primaryColor
                    )
                }
            }
        }
    }
}
