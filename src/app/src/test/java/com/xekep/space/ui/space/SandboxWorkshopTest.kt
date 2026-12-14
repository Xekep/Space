package com.xekep.space.ui.space

import androidx.compose.ui.unit.IntSize
import com.xekep.space.sim.*
import org.junit.Assert.*
import org.junit.Test
import kotlinx.coroutines.runBlocking

class SandboxWorkshopTest {
    private fun scene()=SpaceGameState().apply {
        resize(IntSize(780,1680))
        startSandbox(SandboxPresetKind.Empty,collisionsEnabled=true,collisionMode=SandboxCollisionMode.Debris)
        beginPlacement()
        placeBody()
    }

    @Test fun stableStarWaitsForExplicitEvolution() {
        val game=SpaceGameState()
        game.startSandbox(SandboxPresetKind.Empty,collisionsEnabled=true,collisionMode=SandboxCollisionMode.Debris)
        assertFalse(game.canRewind)
        assertEquals(0,game.undoCount)
        game.beginPlacement()
        game.setPlacement(game.draft!!.copy(evolving=false))
        game.placeBody()
        game.update(.05)
        assertNull(game.bodies.single().stellarAge)
        game.evolveSelected()
        game.update(.05)
        assertTrue(game.bodies.single().stellarAge!!>0.0)
    }

    @Test fun buildStarPlanetMoonAndReverseOrbit() {
        val game=scene()
        val sun=game.bodies.single()
        game.beginPlacement(true)
        val first=game.placement!!
        assertTrue(first.valid)
        val forward=first.body.velocity
        game.setPlacement(game.draft!!.copy(reverse=true))
        val planet=game.placement!!.body
        assertEquals(0.0,(forward+planet.velocity).magnitude(),1e-6)
        game.update(.5)
        assertEquals(sun,game.bodies.single())
        game.placeBody()
        assertEquals(planet.position,game.bodies.last().position)
        assertEquals(planet.velocity,game.bodies.last().velocity)
        assertEquals(sun.id,game.bodies.last().orbitParentId)
        val parent=game.selectedBody!!
        game.beginPlacement(true)
        assertEquals(Creation.Moon,game.draft!!.type)
        assertTrue(game.placement!!.valid)
        game.placeBody()
        val moon=game.bodies.last()
        assertEquals(parent.id,moon.orbitParentId)
        repeat(600) { game.update(1.0/60) }
        assertEquals(3,game.bodies.size)
        val distance=(game.bodies[2].position-game.bodies[1].position).magnitude()
        assertEquals((moon.position-parent.position).magnitude(),distance,distance*.15)
    }

    @Test fun overlappingPlacementIsBlockedAndCancelDoesNotSpawn() {
        val game=scene()
        game.beginPlacement(true)
        game.setPlacement(game.draft!!.copy(point=game.bodies.first().position))
        assertFalse(game.placement!!.valid)
        game.placeBody()
        assertEquals(1,game.bodies.size)
        game.setPlacement(null)
        assertNull(game.placement)
        game.update(.05)
        assertTrue(game.bodies.first().stellarAge!!>0)
    }

    @Test fun acceleratedStarExpandsThenExplodesAndDoesNotExplodeTwice() {
        val star=scene().bodies.first()
        val giant=evolveStars(StepResult(listOf(star),emptyList()),star.lifeSeconds*.74)
        assertTrue(giant.bodies.first().giant)
        assertTrue(giant.bodies.first().radius>star.radius)
        val burst=evolveStars(giant,star.lifeSeconds*.27)
        assertEquals(20,burst.bodies.count { it.isDebris })
        assertEquals(star.mass,burst.bodies.sumOf { it.mass },1e-6)
        assertTrue(burst.bodies.all { it.stellarAge==null })
        assertSame(burst,evolveStars(burst,200.0))
        val capped=evolveStars(giant,200.0,MAX_SANDBOX_BODIES-4)
        assertTrue(capped.bodies.size<=4)
        assertEquals(star.mass,capped.bodies.sumOf { it.mass },1e-6)
        val after=SimulationEngine.stepSandbox(burst.bodies,.1,0.0,true,collisionMode=SandboxCollisionMode.Debris)
        assertEquals(21,after.bodies.size)
        assertNotEquals(burst.bodies.last().position,after.bodies.last().position)
    }

    @Test fun editFragmentRewindAndBranch() {
        val game=scene()
        game.beginPlacement(true)
        game.placeBody()
        game.editSelected(75.0,Vec2(11.0,4.0),18f,PlanetMaterial.Ice)
        val planet=game.selectedBody!!
        assertEquals(18f,planet.radius)
        assertEquals(PlanetMaterial.Ice,planet.material)
        val before=game.bodies
        game.breakSelected()
        val fragments=game.bodies.filter { it.isDebris }
        assertEquals(13,fragments.size)
        assertEquals(75.0,fragments.sumOf { it.mass },1e-8)
        assertEquals(825.0,fragments.sumOf { it.mass*it.velocity.x },1e-6)
        assertEquals(300.0,fragments.sumOf { it.mass*it.velocity.y },1e-6)
        game.rewindTo(1)
        assertEquals(before,game.bodies)
        game.rewindTo(null)
        assertEquals(14,game.bodies.size)
        game.rewindTo(1)
        game.applyRewind()
        assertEquals(before,game.bodies)
        assertTrue(game.sandbox!!.paused)
        assertEquals(0,game.undoCount)
        game.undo()
        assertEquals(before,game.bodies)
    }

    @Test fun asynchronousStepsAreRewindableAndPausedWhilePlacing()=runBlocking {
        val game=scene()
        repeat(60) { game.updateSandboxAsync(.0167) }
        val present=game.bodies.first()
        assertTrue(game.timeline.size>=3)
        game.rewindTo(game.timeline.size)
        assertTrue(game.bodies.first().stellarAge!!<present.stellarAge!!)
        game.rewindTo(null)
        assertEquals(present,game.bodies.first())
        game.beginPlacement(true)
        game.updateSandboxAsync(.2)
        assertEquals(present,game.bodies.first())
        game.startSandbox(SandboxPresetKind.BinaryStars)
        assertFalse(game.canRewind)
        assertNull(game.draft)
    }

    @Test fun gravityFieldCancelsAtMidpointAndCompositionChangesImpactOutcome() {
        val star=scene().bodies.first()
        val other=star.copy(id=star.id+1,position=Vec2(200.0,0.0))
        assertEquals(0.0,fieldAt(Vec2(100.0,0.0),listOf(star,other)).magnitude(),1e-9)
        assertTrue(fieldAt(Vec2(300.0,0.0),listOf(star,other)).x<0)
        fun impact(material:PlanetMaterial): StepResult {
            val a=star.copy(mass=100.0,radius=12f,kind=BodyKind.Ambient,velocity=Vec2(44.0,0.0),material=material,stellarAge=null)
            val b=a.copy(id=SimulationEngine.newBodyId(),position=Vec2(22.0,0.0),velocity=Vec2(-44.0,0.0))
            return SimulationEngine.stepSandbox(listOf(a,b),.01,0.0,true,collisionMode=SandboxCollisionMode.Debris)
        }
        val ice=impact(PlanetMaterial.Ice)
        val iron=impact(PlanetMaterial.Iron)
        assertTrue(ice.bodies.count { it.isDebris }>iron.bodies.count { it.isDebris })
        assertEquals(200.0,ice.bodies.sumOf { it.mass },1e-6)
    }
}
