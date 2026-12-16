package com.xekep.space.sim

import kotlin.math.*

/** Game-scale equilibrium temperature. Irradiance adds before the fourth root. */
internal fun CelestialBody.temperateDistance(): Double {
    val standardMass = if (physicalScale) SolarBody.Sun.worldMass else 8000.0
    val orbit = if (physicalScale) AU_WORLD * solarOrbitScale else 620.0
    return orbit * sqrt(mass / standardMass) * (if (giant) 3.0 else 1.0)
}

internal fun equilibriumCelsius(point: Vec2, scene: List<CelestialBody>): Double {
    var flux = 0.0
    for (star in scene) {
        if (!star.isStar) continue
        val relative = star.temperateDistance() / (point-star.position).magnitude().coerceAtLeast(1e-9)
        flux += relative * relative
    }
    return (290.0 * sqrt(sqrt(flux)) - 273.0).coerceIn(-270.0, 3000.0)
}

data class WaterClimate(val celsius: Double, val growth: Double = 0.0) {
    init {
        require(celsius in -270.0..3000.0 && growth in 0.0..1.0)
    }
    val liquid get() = celsius in 0.0..100.0
    val fertile get() = celsius in 1.0..45.0
    val living get() = liquid && growth >= 1.0

    fun advance(target: Double, dt: Double): WaterClimate {
        val heat = celsius + (target-celsius) * -expm1(-dt / 1.5)
        val change = if (heat in 1.0..45.0) dt/12 else -dt/4
        return WaterClimate(heat.coerceIn(-270.0,3000.0), (growth+change).coerceIn(0.0,1.0))
    }
}

internal fun advanceClimate(step: StepResult, dt: Double): StepResult {
    if (dt <= 0 || step.bodies.none { it.material == PlanetMaterial.Ice && it.isPlanet }) return step
    val stars = step.bodies.filter { it.isStar }
    return step.copy(bodies = step.bodies.map { planet ->
        if (planet.material != PlanetMaterial.Ice || !planet.isPlanet) planet
        else {
            val target = equilibriumCelsius(planet.position, stars)
            val water = planet.water ?: WaterClimate(min(-18.0, target))
            planet.copy(water = water.advance(target, dt))
        }
    })
}
