package com.xekep.space.ui.space

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.IntSize
import androidx.test.platform.app.InstrumentationRegistry
import com.xekep.space.input.FlightControlMode
import com.xekep.space.sim.SandboxPresetKind
import com.xekep.space.ui.theme.SpaceTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.After
import java.util.UUID

class CommercialUiTest {
    @get:Rule val compose=createComposeRule()
    private val target=InstrumentationRegistry.getInstrumentation().targetContext
    private val name="commercial_ui_"+UUID.randomUUID()
    @After fun cleanup() { target.deleteSharedPreferences(name) }
    private fun scene(game: SpaceGameState) {
        compose.mainClock.autoAdvance=false
        compose.setContent {
            val host=LocalContext.current
            val context=androidx.compose.runtime.remember { object: ContextWrapper(host) {
                override fun getSharedPreferences(key: String,mode: Int): SharedPreferences=target.getSharedPreferences(name,mode)
            } }
            CompositionLocalProvider(LocalContext provides context) { SpaceTheme { SpaceSceneRoot(game) } }
        }
        compose.mainClock.advanceTimeBy(64)
    }
    @Test fun firstStartOffersPracticeAndSkipIsRemembered() {
        val game=SpaceGameState();scene(game)
        compose.onNodeWithTag("menu-primary").performClick();compose.mainClock.advanceTimeBy(48)
        compose.onNodeWithTag("welcome-practice").assertIsDisplayed()
        compose.onNodeWithTag("welcome-skip").performClick();compose.mainClock.advanceTimeBy(48)
        assertTrue(target.getSharedPreferences(name,0).getBoolean("learningOffered",false));assertTrue(game.hasSession);assertEquals(-1,game.tutorialStep);assertEquals(ArcadeDifficulty.Easy,game.arcade!!.difficulty)
        compose.runOnIdle { game.openMenu() };compose.mainClock.advanceTimeBy(48)
        compose.onNodeWithTag("menu-primary").performClick();compose.mainClock.advanceTimeBy(48)
        compose.onNodeWithTag("welcome-practice").assertDoesNotExist()
    }
    @Test fun firstStartPracticeIsSafeAndOptional() {
        val game=SpaceGameState();scene(game)
        compose.onNodeWithTag("menu-primary").performClick();compose.mainClock.advanceTimeBy(48)
        compose.onNodeWithTag("welcome-learn").performClick();compose.mainClock.advanceTimeBy(48)
        assertEquals(0,game.tutorialStep);assertTrue(game.arcade!!.practice)
        compose.runOnIdle { game.openMenu() };compose.mainClock.advanceTimeBy(48)
        compose.onNodeWithTag("menu-primary").performClick();compose.mainClock.advanceTimeBy(48)
        assertEquals(0,game.tutorialStep);assertNotNull(game.tutorialText)
        compose.runOnIdle { game.skipTutorial() };assertFalse(game.arcade!!.practice)
    }
    @Test fun menuHasOnlyArcadeAndSandboxAndKeepsDifficulty() {
        val game = SpaceGameState()
        scene(game)
        compose.mainClock.autoAdvance=true
        compose.onNodeWithTag("mode-Strategy").assertDoesNotExist()
        compose.onNodeWithTag("difficulty-Hard").performClick()
        compose.onNodeWithTag("mode-Sandbox").performClick()
        compose.onNodeWithTag("mode-Arcade").performClick()
        compose.onNodeWithTag("difficulty-Hard").assertIsSelected()
    }

    @Test fun sandboxExperimentsCanStartFromTheMenuAndReplay() {
        val game = SpaceGameState()
        scene(game)
        fun click(tag: String) {
            compose.onNodeWithTag(tag).performClick()
            compose.mainClock.advanceTimeBy(80)
        }
        click("mode-Sandbox")
        click("open-experiments")
        click("experiment-Orbit")
        val first = game.bodies
        compose.onNodeWithTag("experiment-status").assertIsDisplayed()
        click("experiment-replay")
        assertNotEquals(first.first().id,game.bodies.first().id)
        click("experiment-close")
        compose.onNodeWithTag("experiment-status").assertDoesNotExist()
        assertTrue(game.sandbox!!.paused)
    }

    @Test fun settingsPersistAcrossCloseAndKeepTheSelectedTab() {
        val game=SpaceGameState()
        scene(game)
        compose.mainClock.autoAdvance=true
        compose.onNodeWithTag("mode-Sandbox").performClick()
        compose.onNodeWithTag("open-settings").performClick()
        compose.onNodeWithTag("flight-control-Joystick").performScrollTo().performClick()
        compose.onNodeWithTag("tilt-sensitivity").assertDoesNotExist()
        compose.onNodeWithTag("graphics-Economy").performScrollTo().performClick()
        compose.onNodeWithTag("reduced-flashes-switch").performScrollTo().assertIsOff().performClick()
        compose.onNodeWithTag("close-menu-panel").performClick()
        compose.onNodeWithTag("mode-Sandbox").assertIsSelected()
        compose.onNodeWithTag("open-settings").performClick()
        compose.onNodeWithTag("graphics-Economy").assertIsSelected()
        compose.onNodeWithTag("reduced-flashes-switch").assertIsOn()
        compose.onNodeWithTag("flight-control-Joystick").assertIsSelected()
        assertTrue(target.getSharedPreferences(name,0).getBoolean("reducedFlashes",false))
    }
    @Test fun privacyAndQualityAreReachableInSettings() {
        val game=SpaceGameState();scene(game)
        compose.onNodeWithTag("open-settings").performClick();compose.mainClock.advanceTimeBy(500)
        compose.mainClock.autoAdvance=true
        compose.onNodeWithTag("graphics-Full").performScrollTo().performClick()
        assertEquals("Full",target.getSharedPreferences(name,0).getString("graphicsQuality",null))
        compose.onNodeWithTag("open-privacy").performScrollTo().performClick();compose.mainClock.advanceTimeBy(48)
        compose.onNodeWithTag("privacy-dialog").assertIsDisplayed()
    }
    @Test fun completionAndGoalsRemainReachableAndEndlessRequiresAChoice() {
        val game=SpaceGameState().apply { resize(IntSize(1080,2340));startArcade() }
        val saved=game.recoverySnapshot(0)!!.let { it.copy(arcade=it.arcade!!.copy(elapsed=560.0)) }
        game.restoreRecovery(saved);game.closeMenu();scene(game)
        compose.onNodeWithTag("arcade-completion").assertIsDisplayed()
        compose.onNodeWithTag("continue-endless").performClick();compose.mainClock.advanceTimeBy(48)
        assertTrue(game.arcade!!.endless);compose.onNodeWithTag("arcade-completion").assertDoesNotExist()
        compose.runOnIdle { game.openMenu() };compose.mainClock.advanceTimeBy(48)
        compose.onNodeWithTag("open-goals").performClick();compose.mainClock.advanceTimeBy(48)
        compose.onNodeWithTag("arcade-goals").assertIsDisplayed()
    }
    @Test fun flightPracticeCanBeLaunchedFromSettingsWithoutACombatRun() {
        val game=SpaceGameState();target.getSharedPreferences(name,0).edit().putString("flightControl",FlightControlMode.Joystick.name).commit();scene(game)
        compose.onNodeWithTag("open-settings").performClick();compose.mainClock.advanceTimeBy(500)
        compose.mainClock.autoAdvance=true
        compose.onNodeWithTag("flight-practice").performScrollTo().performClick();compose.mainClock.advanceTimeBy(64)
        assertTrue(game.flightPractice);assertNotNull(game.controlledVehicleId)
        compose.onNodeWithTag("flight-joystick").assertIsDisplayed()
        compose.onNodeWithTag("pitch-joystick").assertIsDisplayed()
    }

    @Test fun flightPracticeFromArcadeRequiresConfirmationForTheActiveWorld() {
        val game = SpaceGameState().apply { startSandbox(SandboxPresetKind.BinaryStars,"Existing world"); openMenu() }
        scene(game)
        compose.onNodeWithTag("mode-Arcade").performClick()
        compose.onNodeWithTag("open-settings").performClick(); compose.mainClock.advanceTimeBy(500)
        compose.mainClock.autoAdvance = true
        compose.onNodeWithTag("flight-practice").performScrollTo().performClick()
        assertEquals("Existing world",game.sandbox!!.name)
        assertFalse(game.flightPractice)
        compose.onNodeWithTag("confirm-action").assertIsDisplayed().performClick()
        assertTrue(game.flightPractice)
        assertEquals(1,game.bodies.size)
    }
}
