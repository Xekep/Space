package com.xekep.space.ui.space

import androidx.compose.ui.unit.IntSize
import com.xekep.space.sim.*
import com.xekep.space.audio.SoundCue
import org.junit.Assert.*
import org.junit.Test

class ReleaseGameplayTest {
    private fun system() = SpaceGameState().apply {
        resize(IntSize(780,1680))
        startSandbox(SandboxPresetKind.Empty, collisionsEnabled=true, collisionMode=SandboxCollisionMode.Debris)
        beginPlacement()
        setPlacement(draft!!.copy(evolving=false))
        placeBody()
        beginPlacement(true)
        assertEquals(PlanetMaterial.Ice,draft!!.material)
        assertTrue(placement!!.valid)
        placeBody()
    }

    @Test fun newOceanGrowsLifeAndCanRewindToIce() {
        val game=system()
        game.inspectPlanet()
        game.update(1.0/60)
        assertFalse(game.selectedBody!!.water!!.liquid)
        repeat(900) { game.update(1.0/60) }
        val planet=game.selectedBody!!
        assertTrue(planet.water!!.living)
        assertTrue(game.camera.center.y>planet.position.y)
        assertEquals(2,game.bodies.size)
        game.rewindTo(game.timeline.size-2)
        assertFalse(game.bodies.last().water!!.living)
        game.rewindTo(null)
        assertTrue(game.bodies.last().water!!.living)
        game.selectBody(planet.id)
        game.editSelected(planet.mass,planet.velocity,planet.radius,PlanetMaterial.Iron)
        assertNull(game.selectedBody!!.water)
    }

    @Test fun giantsBoilOceansAndDarknessFreezesThem() {
        val game=system()
        val sun=game.bodies.first()
        val orbit=game.bodies.last().position
        val regular=equilibriumCelsius(orbit,listOf(sun))
        assertTrue(regular in 1.0..45.0)
        assertTrue(equilibriumCelsius(orbit,listOf(sun,sun))>regular)
        val giant=equilibriumCelsius(orbit,listOf(sun.copy(stellarAge=.8)))
        val boiled=WaterClimate(regular,1.0).advance(giant,6.0)
        assertFalse(boiled.liquid)
        assertEquals(0.0,boiled.growth,0.0)
        val cold=boiled.advance(equilibriumCelsius(orbit,emptyList()),12.0)
        assertTrue(cold.celsius<0)
    }

    @Test fun fleetPaintRequiresAnEarnedGoalAndLeavesTheStatsAlone() {
        fun ship(goals:Set<ArcadeGoal>,paint:ArcadeGoal?): CelestialBody {
            val game=SpaceGameState(initialGoals=goals)
            game.resize(IntSize(780,1680))
            game.startArcade()
            game.fleetColour=paint?.name
            game.chooseSpawnKind(BodyKind.Ship)
            return game.previewBody(TouchPreview(Vec2.Zero,Vec2(100.0,0.0),0),.5)!!
        }
        val plain=ship(emptySet(),null)
        for (goal in ArcadeGoal.entries) {
            assertEquals(plain,ship(emptySet(),goal))
            assertEquals(plain.copy(color=goal.paint),ship(setOf(goal),goal))
        }
    }

    @Test fun nearMissTearsIceButSpareIronAndRespectsBodyBudget() {
        val planet=system().bodies.last()
        val hole=planet.copy(id=SimulationEngine.newBodyId(),kind=BodyKind.BlackHole,mass=16000.0,
            radius=10f,material=null,position=planet.position+Vec2(98.0,0.0))
        assertTrue(planet.tornBy(hole))
        assertFalse(planet.copy(material=PlanetMaterial.Iron).tornBy(hole))
        val step=StepResult(listOf(planet,hole),emptyList())
        val torn=disruptPlanets(step,MAX_SANDBOX_BODIES-6)
        assertEquals(6,torn.bodies.size)
        assertEquals(5,torn.bodies.count { it.isDebris })
        assertEquals(planet.mass+hole.mass,torn.bodies.sumOf { it.mass },1e-7)
        assertSame(step,disruptPlanets(step,MAX_SANDBOX_BODIES-2))
        val full=SimulationEngine.stepSandbox(step.bodies,.001,0.0,false)
        assertEquals(13,full.bodies.count { it.isDebris })
    }

    @Test fun newCuesFadeBothEndsAndStayWithinHeadroom() {
        for (sound in SoundCue.entries.take(4)) {
            val pcm=sound.samples()
            assertEquals(0,pcm.first().toInt())
            assertEquals(0,pcm.last().toInt())
            assertTrue(pcm.maxOf { kotlin.math.abs(it.toInt()) } in 8000..29000)
            assertArrayEquals(pcm,sound.samples())
        }
    }
}
