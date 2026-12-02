package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.audio.VoiceAudioManager
import com.example.data.LocalGameStorage
import com.example.data.LudoRepository
import com.example.game.DiceRoller
import com.example.game.PlayerColor
import com.example.ui.LudoGameScreen
import com.example.ui.LudoViewModel
import com.example.ui.theme.VoiceLudoTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app name matches Voice Ludo and audio resources map to 4 uploaded mp3s`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Voice Ludo", context.getString(R.string.app_name))

        val audioManager = VoiceAudioManager(context)
        assertEquals(R.raw.anime_ahh, audioManager.rawResForPlayer(PlayerColor.RED))
        assertEquals(R.raw.faaaa, audioManager.rawResForPlayer(PlayerColor.BLUE))
        assertEquals(R.raw.sheru_bhai, audioManager.rawResForPlayer(PlayerColor.GREEN))
        assertEquals(R.raw.raja_gujjar, audioManager.rawResForPlayer(PlayerColor.YELLOW))
    }

    @Test
    fun `manual dice roll highlights movable tokens and advances player after manual token click`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
        val vm = LudoViewModel(
            repository = LudoRepository(db),
            localStorage = LocalGameStorage(context),
            audioManager = VoiceAudioManager(context),
            currentUserId = "test_user_1",
            diceRoller = DiceRoller { 6 },
            animateTiming = false
        )

        composeTestRule.setContent {
            VoiceLudoTheme {
                LudoGameScreen(
                    viewModel = vm,
                    userEmail = "test@example.com",
                    onSignOut = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ludo_board").assertIsDisplayed()
        composeTestRule.onNodeWithTag("roll_dice_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Rolling a 6 enables Red tokens; player manually picks token 0
        assertEquals(setOf(0, 1, 2, 3), vm.uiState.value.movableTokenIds)
        composeTestRule.onNodeWithTag("token_red_0").performClick()
        composeTestRule.waitForIdle()

        // Token 0 deployed to step 0, and rolling a 6 granted Red an extra turn
        assertEquals(0, vm.uiState.value.tokens[0].step)
        assertEquals(PlayerColor.RED, vm.uiState.value.currentPlayer)
    }
}
