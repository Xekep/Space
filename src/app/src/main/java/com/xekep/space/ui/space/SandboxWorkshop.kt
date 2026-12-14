package com.xekep.space.ui.space

import androidx.compose.ui.graphics.Color
import com.xekep.space.sim.*
import kotlin.math.*

internal enum class Creation { Star, Planet, Moon, Hole }

internal data class Placement(
    val type: Creation,
    val point: Vec2,
    val anchor: CelestialBody?,
    val orbit: Boolean,
    val reverse: Boolean = false,
    val material: PlanetMaterial = PlanetMaterial.Rock,
    val evolving: Boolean = true,
) {
    val parent get() = anchor?.takeIf { orbit && type != Creation.Hole && type != Creation.Star }
}

internal data class PlacementPreview(val body: CelestialBody, val state: SatellitePlacement) {
    val valid get() = state == SatellitePlacement.Clear
}

internal fun Placement.resolve(scene: List<CelestialBody>): PlacementPreview {
    val source=parent
    val solar = source?.physicalScale ?: scene.any { it.physicalScale }
    val star=type == Creation.Star
    val hole=type == Creation.Hole
    val moon=type == Creation.Moon
    val kind=when { star -> BodyKind.Star; hole -> BodyKind.BlackHole; else -> BodyKind.Ambient }
    val base = when {
        star -> if (solar) SolarBody.Sun.worldMass else 8000.0
        hole -> if (solar) SolarBody.Sun.worldMass*3 else 16000.0
        moon -> if (solar) SolarBody.Earth.worldMass*.012 else 3.0
        else -> if (solar) SolarBody.Earth.worldMass else 110.0
    }
    val mass=minOf(base, (source?.mass ?: Double.MAX_VALUE)*(if (moon) .012 else .02))
    val radius = when {
        hole -> (if (solar) .03 else 10.0)*cbrt(mass/12000)
        solar && star -> SolarBody.Sun.worldRadius*cbrt(mass/SolarBody.Sun.worldMass)
        solar -> SolarBody.Earth.worldRadius*cbrt(mass/SolarBody.Earth.worldMass)*material.sizeScale
        star -> 29.0
        else -> 13.0*cbrt(mass/110.0)*material.sizeScale
    }
    val initial=CelestialBody(-1,point,Vec2.Zero,mass,radius.toFloat().coerceAtLeast(1e-18f),
        when { star -> Color(0xFFFFC963); hole -> Color(0xFFCB9BFF); else -> material.tint },
        kind,physicalScale=solar,material=material.takeUnless { star || hole },stellarAge=if (star && evolving) 0.0 else null,
        orbitParentId=source?.id)
    if (source == null) {
        val overlap=scene.any { it.orbitalDetail == null && (point-it.position).magnitude() <= radius+it.radius }
        return PlacementPreview(initial,if (overlap) SatellitePlacement.Overlap else SatellitePlacement.Clear)
    }
    val satellite=assistedSatellite(source,initial,scene)
    val result=if (reverse) satellite.copy(velocity=source.velocity*2.0-satellite.velocity) else satellite
    val placement=if (result.velocity.magnitude()>5000.0 || result.mass<1e-30) SatellitePlacement.StrongTides
        else satellitePlacement(source,result,scene)
    return PlacementPreview(result,placement)
}

/** Immutable scenes share their unchanged data. Bound retained bodies as well as frame count. */
internal class SandboxTimeline {
    data class Frame(val scene: SandboxSession, val time: Double)
    private val frames=ArrayDeque<Frame>()
    private var time=0.0
    private var retained=0
    private var sinceFrame=0.0
    val size get()=frames.size
    fun clear() { frames.clear(); time=0.0; retained=0; sinceFrame=0.0 }
    fun record(scene: SandboxSession, elapsed: Double=0.0) {
        if (frames.isEmpty() || elapsed == 0.0 || sinceFrame >= .25-1e-8) {
            if (frames.lastOrNull()?.scene !== scene) {
                frames.addLast(Frame(scene,time))
                retained+=scene.bodies.size
                while (frames.size>120 || retained>24000) retained-=frames.removeFirst().scene.bodies.size
            }
            sinceFrame=0.0
        }
        sinceFrame+=elapsed
        time+=elapsed*scene.timeScale
    }
    fun frame(steps: Int)=frames[frames.size-steps]
    fun age(steps: Int)=time-frame(steps).time
    fun branch(steps: Int) {
        time=frame(steps).time
        repeat(steps) { retained-=frames.removeLast().scene.bodies.size }
        sinceFrame=0.0
    }
}
