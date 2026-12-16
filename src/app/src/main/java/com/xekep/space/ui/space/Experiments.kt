package com.xekep.space.ui.space

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.xekep.space.R
import com.xekep.space.sim.*

enum class ExperimentKind(val title: Int,val help: Int) {
    Orbit(R.string.experiment_orbit,R.string.experiment_orbit_help),
    Collision(R.string.experiment_collision,R.string.experiment_collision_help),
    Capture(R.string.experiment_black_hole,R.string.experiment_black_hole_help),
}

data class ExperimentProgress(
    val kind: ExperimentKind,
    val targetId: Long,
    val partnerId: Long,
    val completed: Boolean = false,
) {
    // Only a physics step can resolve an impact. Deleting a body in the editor does not count.
    fun afterStep(before: List<CelestialBody>, after: List<CelestialBody>): ExperimentProgress {
        if (completed || kind == ExperimentKind.Orbit || before.size <= after.size && kind == ExperimentKind.Capture) return this
        if (after.any { it.id == targetId } && after.any { it.id == partnerId }) return this
        val target = before.firstOrNull { it.id == targetId } ?: return this
        val partner = before.firstOrNull { it.id == partnerId } ?: return this
        val remnant = after.firstOrNull { it.id == partnerId || it.id == targetId } ?: return this
        val resolved = when (kind) {
            ExperimentKind.Capture -> remnant.id == partnerId && remnant.kind == BodyKind.BlackHole &&
                remnant.mass >= partner.mass + target.mass
            ExperimentKind.Collision -> remnant.mass >= target.mass + partner.mass - .12 * minOf(target.mass, partner.mass)
            ExperimentKind.Orbit -> false
        }
        return if (resolved) copy(completed=true) else this
    }

    val message: Int get() = when (kind) {
        ExperimentKind.Collision -> if (completed) R.string.lab_collision_done else R.string.lab_collision
        ExperimentKind.Capture -> if (completed) R.string.lab_capture_done else R.string.lab_capture
        ExperimentKind.Orbit -> if (completed) R.string.lab_orbit_done else R.string.lab_orbit
    }
}

internal fun DrawScope.drawExperimentGuide(game: SpaceGameState, camera: SpaceCamera, viewport: IntSize) {
    val lab = game.sandbox?.experiment ?: return
    if (lab.completed || lab.kind != ExperimentKind.Orbit || game.controlledVehicleId != null) return
    val planet = game.bodies.firstOrNull { it.id == lab.targetId } ?: return
    val point = worldToScreen(planet.position, viewport, camera.center, camera.zoom)
    val radius = maxOf(17.dp.toPx(), bodyScreenRadius(planet, camera.zoom, density) + 7.dp.toPx())
    val color = Color(0xFF80FFDF)
    for (angle in 0..270 step 90) {
        drawArc(color, angle + 22f, 46f, false, point - Offset(radius, radius),
            androidx.compose.ui.geometry.Size(radius * 2, radius * 2), style=Stroke(1.5.dp.toPx()))
    }
}

internal fun experimentBodies(kind: ExperimentKind): List<CelestialBody> {
    fun body(point: Vec2,velocity: Vec2,mass: Double,color: Color,type: BodyKind=BodyKind.Ambient)=
        CelestialBody(SimulationEngine.newBodyId(),point,velocity,mass,SimulationEngine.radiusForMass(mass),color,type)
    if (kind == ExperimentKind.Collision) return listOf(
        body(Vec2(-170.0,0.0),Vec2(25.0,0.0),600.0,Color(0xFF8CD6FF)),
        body(Vec2(170.0,0.0),Vec2(-40.0,0.0),250.0,Color(0xFFFFA46B)))
    val center=body(Vec2.Zero,Vec2.Zero,if (kind == ExperimentKind.Capture) 4000.0 else 3000.0,
        Color(0xFFFFCE69),if (kind == ExperimentKind.Capture) BodyKind.BlackHole else BodyKind.Star)
    val point=Vec2(350.0,0.0)
    val planet=body(point,SimulationEngine.orbitVelocity(center,point,30.0),30.0,Color(0xFF8CD6FF))
    return if (kind == ExperimentKind.Orbit) listOf(center,planet) else listOf(center,planet,
        body(Vec2(-300.0,0.0),Vec2(25.0,3.0),4.0,Color(0xFFFFA46B)))
}

@Composable
internal fun ExperimentDialog(onDismiss: () -> Unit,onStart: (ExperimentKind) -> Unit) {
    AlertDialog(onDismissRequest=onDismiss,shape=panelCut(16.dp),titleContentColor=SandboxBlue,containerColor=Color(0xFF0B1425),
        modifier=Modifier.testTag("experiments-dialog"),title={ Text(stringResource(R.string.experiments)) },
        text={ Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            for (kind in ExperimentKind.entries) Surface(onClick={ onStart(kind) },
                modifier=Modifier.fillMaxWidth().testTag("experiment-${kind.name}"),
                shape=panelCut(),color=SandboxBlue.copy(alpha=.1f)) {
                Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(kind.title),color=SandboxBlue,style=MaterialTheme.typography.titleSmall)
                    Text(stringResource(kind.help),color=MaterialTheme.colorScheme.onSurface,style=MaterialTheme.typography.bodySmall)
                }
            }
        } },confirmButton={ TextButton(onClick=onDismiss) { Text(stringResource(R.string.close)) } })
}
