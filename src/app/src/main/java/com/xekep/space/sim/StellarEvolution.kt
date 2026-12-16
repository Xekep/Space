package com.xekep.space.sim

import androidx.compose.ui.graphics.Color
import kotlin.math.*

enum class PlanetMaterial(val tint: Color, val strength: Double, val sizeScale: Double) {
    Rock(Color(0xFFEE9965), 1.0, 1.0),
    Ice(Color(0xFF8DDFFF), .62, 1.18),
    Iron(Color(0xFFB9AFCA), 1.65, .8),
    Gas(Color(0xFFF7CD84), .45, 1.65)
}

val CelestialBody.isStar get() = kind == BodyKind.Star || kind == BodyKind.Core
val CelestialBody.isPlanet get() = kind == BodyKind.Ambient && !isDebris && orbitalDetail == null
val CelestialBody.giant get() = (stellarAge ?: 0.0) >= .72
val CelestialBody.lifeSeconds get() = (90.0 * sqrt((if (physicalScale) 100000.0 else 8000.0) / mass)).coerceIn(30.0,180.0)

// The shell is split into opposite pairs with equal masses to preserve linear momentum.
// Slot limits reduce the number of pairs, never the total mass returned.
internal fun burst(body: CelestialBody, slots: Int, stellar: Boolean): StepResult {
    val pairs = min(if (stellar) 10 else 6, slots.coerceAtLeast(0)/2)
    if (pairs == 0 && !stellar) return StepResult(listOf(body),emptyList())
    val fraction = if (pairs == 0) 0.0 else if (stellar) .68 else .86
    val shell = body.mass * fraction
    val compact = stellar && body.mass >= (if (body.physicalScale) 200000.0 else 12000.0)
    val remnant = body.copy(mass=body.mass-shell, solar=null, stellarAge=null, galaxyParticle=false,
        radius=(body.radius * (if (stellar) .24 else cbrt(1-fraction))).toFloat().coerceAtLeast(1e-20f),
        kind=if (compact) BodyKind.BlackHole else if (stellar) BodyKind.Star else BodyKind.Ambient,
        color=if (compact) Color(0xFF9164E0) else if (stellar) Color(0xFFD9F3FF) else body.color,
        water=null, isDebris=!stellar, trail=listOf(body.position))
    val pieces=mutableListOf(remnant)
    if (pairs > 0) {
        val radius = (body.radius*cbrt(fraction/(pairs*2))*(if (stellar) .35 else .8)).toFloat().coerceAtLeast(1e-20f)
        val distance = max(body.radius*1.65, radius*2.5/sin(PI/(2*pairs)))
        val escape = sqrt(2*SimulationEngine.gravitationalConstant*body.mass / max(distance,body.gravitySoftening))
        val speed = (escape*(if (stellar) 1.65 else 1.2)).coerceAtLeast(if (body.physicalScale) .05 else 28.0)
            .coerceAtMost((4900.0-body.velocity.magnitude()).coerceAtLeast(0.0))
        repeat(pairs) { i ->
            val angle = PI*i/pairs + (body.id%37)*.13
            val direction=Vec2(cos(angle),sin(angle))
            for (sign in listOf(-1.0,1.0)) {
                val radial=direction*sign
                pieces+=CelestialBody(SimulationEngine.newBodyId(),body.position+radial*distance,
                    body.velocity+radial*(speed*(.82+.06*(i%4))),shell/(pairs*2),radius,
                    if (stellar) if (i%2==0) Color(0xFFFF9752) else Color(0xFFFFE9AE) else body.color,
                    physicalScale=body.physicalScale, isDebris=true, material=body.material,
                    explorationRegion=body.explorationRegion)
            }
        }
    }
    return StepResult(pieces,listOf(CollisionEvent(body.kind,body.kind,body.position,
        velocity=body.velocity,seed=body.id.toInt(),debrisImpact=true,collapseRadius=if (stellar) body.radius else 0f)))
}

/** Accelerated stellar clock in simulation seconds. Catalogue stars opt in individually. */
internal fun evolveStars(step: StepResult, dt: Double, reserved: Int = 0): StepResult {
    if (dt <= 0 || step.bodies.none { it.stellarAge != null }) return step
    var slots=MAX_SANDBOX_BODIES-step.bodies.size-reserved
    val result=ArrayList<CelestialBody>(step.bodies.size)
    val events=step.collisions.toMutableList()
    for (star in step.bodies) {
        val age=star.stellarAge
        if (age == null || !star.isStar) { result+=star; continue }
        val next=age+dt/star.lifeSeconds
        if (next >= 1.0) {
            val burst=burst(star,slots,true)
            slots-=burst.bodies.size-1
            result+=burst.bodies
            events+=burst.collisions
        } else {
            val expanding=age<.72 && next>=.72
            result+=star.copy(stellarAge=next,
                color=if (expanding) Color(0xFFFF7146) else star.color,
                radius=if (expanding) (star.radius*1.85f).coerceAtMost(10000f) else star.radius)
        }
    }
    return StepResult(result,events)
}
