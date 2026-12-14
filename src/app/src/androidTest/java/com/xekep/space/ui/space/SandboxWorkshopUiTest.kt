package com.xekep.space.ui.space

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.xekep.space.sim.*
import com.xekep.space.storage.SandboxStorage
import com.xekep.space.ui.theme.SpaceTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class SandboxWorkshopUiTest {
    @get:Rule val compose=createComposeRule()
    private fun show(): SpaceGameState {
        compose.mainClock.autoAdvance=false
        val game=SpaceGameState().apply { startSandbox(SandboxPresetKind.Empty); toggleSandboxPause() }
        compose.setContent { SpaceTheme { SpaceSceneRoot(game) } }
        return game
    }
    private fun click(tag: String) {
        compose.mainClock.advanceTimeBy(80)
        compose.onNodeWithTag(tag).assertIsDisplayed().performClick()
        compose.mainClock.advanceTimeBy(80)
    }
    private fun setNumber(tag: String, value: String) {
        compose.onNodeWithTag(tag).performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetText) {
            it(androidx.compose.ui.text.AnnotatedString(value))
        }
        compose.mainClock.advanceTimeBy(80)
    }

    @Test fun workshopOrbitEditFragmentAndRewind() {
        val game=show()
        click("create-object")
        click("create-Star")
        click("apply-workshop")
        click("create-object")
        click("create-Planet")
        click("material-Ice")
        click("orbit-direction")
        compose.onNodeWithTag("space-scene").performTouchInput { click(Offset(width*.23f,height*.49f)) }
        val expected=compose.runOnIdle { game.placement!!.body }
        click("apply-workshop")
        compose.runOnIdle {
            assertEquals(2,game.bodies.size)
            assertEquals(expected.position,game.selectedBody!!.position)
            assertEquals(expected.velocity,game.selectedBody!!.velocity)
            assertEquals(PlanetMaterial.Ice,game.selectedBody!!.material)
        }
        click("edit-body")
        setNumber("body-radius","14.0")
        setNumber("body-mass","80")
        compose.onNodeWithTag("material-Iron").performScrollTo().performClick()
        click("apply-body-edit")
        val saved=compose.runOnIdle {
            assertEquals(14f,game.selectedBody!!.radius)
            assertEquals(80.0,game.selectedBody!!.mass,0.0)
            assertEquals(PlanetMaterial.Iron,game.selectedBody!!.material)
            game.snapshot(1)!!
        }
        val storage=SandboxStorage(InstrumentationRegistry.getInstrumentation().targetContext)
        val loaded=storage.decode(storage.encode(saved))
        assertEquals(saved.bodies.map { it.material },loaded.bodies.map { it.material })
        assertEquals(saved.bodies.map { it.stellarAge },loaded.bodies.map { it.stellarAge })
        click("edit-body")
        compose.onNodeWithTag("body-burst").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(13,game.bodies.count { it.isDebris }) }
        click("rewind")
        click("apply-workshop")
        compose.runOnIdle {
            assertEquals(saved.bodies,game.bodies)
            assertTrue(game.sandbox!!.paused)
        }
    }

    @Test fun gravityOverlayAndCancellingPlacementLeaveWorldUntouched() {
        val game=show()
        click("create-object")
        click("stellar-clock")
        click("apply-workshop")
        compose.runOnIdle { assertNull(game.selectedBody!!.stellarAge) }
        click("evolve-star")
        click("gravity-field")
        compose.onNodeWithTag("gravity-field").assertIsSelected()
        click("create-object")
        click("cancel-workshop")
        compose.runOnIdle {
            assertTrue(game.bodies.single().isStar)
            game.selectBody(game.bodies.first().id)
        }
        click("supernova")
        compose.runOnIdle { assertEquals(20,game.bodies.count { it.isDebris }) }
        click("rewind")
        click("cancel-workshop")
        compose.runOnIdle { assertEquals(21,game.bodies.size) }
    }
}
