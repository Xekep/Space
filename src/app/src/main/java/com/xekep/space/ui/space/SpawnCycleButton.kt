package com.xekep.space.ui.space

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.xekep.space.R
import com.xekep.space.sim.*

@Composable
fun SpawnCycleButton(game: SpaceGameState, modifier: Modifier = Modifier, tag: String) {
    val context = LocalContext.current
    val label=context.getString(R.string.cycle_spawn,context.getString(game.spawnKind.labelId()))
    val fontScale=LocalDensity.current.fontScale
    BoxWithConstraints(modifier) {
        val small = maxWidth < (134*fontScale).dp
        TextButton(onClick=game::cycleSpawnKind, shape=panelCut(8.dp),
            colors=ButtonDefaults.textButtonColors(containerColor=SandboxBlue.copy(alpha=.1f)),
            contentPadding=PaddingValues(horizontal=2.dp),
            modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag(tag).semantics { contentDescription=label }) {
            SpawnKindIcon(game.spawnKind, Modifier.size(28.dp))
            if (this@BoxWithConstraints.maxWidth >= (36+20*fontScale).dp) {
                Spacer(Modifier.width(4.dp))
                Text(if (small) "↻" else label,style=MaterialTheme.typography.labelMedium,maxLines=1,overflow=TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun LaunchObjectPicker(game: SpaceGameState, onPicked: () -> Unit) {
    val context = LocalContext.current
    Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Text(context.getString(R.string.launch_object) + " · " + context.getString(game.spawnKind.labelId()),
            style=MaterialTheme.typography.labelLarge,color=SandboxBlue)
        Row(Modifier.fillMaxWidth().selectableGroup(),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
            game.spawnKinds().forEach { kind ->
                val active = game.spawnKind == kind
                Surface(onClick={ game.chooseSpawnKind(kind); onPicked() },
                    modifier=Modifier.weight(1f).height(48.dp).testTag("quick-spawn-${kind.name}").semantics {
                        role=Role.RadioButton
                        selected=active
                        contentDescription=context.getString(kind.labelId())
                    },shape=panelCut(8.dp),color=SandboxBlue.copy(alpha=if (active) .16f else .05f),
                    border=if (active) BorderStroke(1.dp,SandboxBlue) else null) {
                    Box(contentAlignment=Alignment.Center) { SpawnKindIcon(kind,Modifier.size(32.dp)) }
                }
            }
        }
    }
}

@Composable
internal fun SpawnKindIcon(kind: BodyKind, modifier: Modifier = Modifier, shipClass: ShipClass = ShipClass.Interceptor) {
        PixelCanvas(modifier.clip(CircleShape)) {
            clipRect { scale(if (kind == BodyKind.Star || kind == BodyKind.BlackHole) .6f else 1f) {
            drawBody(CelestialBody(-1, Vec2.Zero, Vec2.Zero, 20.0, 8f,
                when (kind) { BodyKind.Rocket -> Color(0xFFFFB36B); BodyKind.Star -> Color(0xFFFFD166); BodyKind.BlackHole -> Color(0xFFCB9BFF); else -> if (shipClass == ShipClass.Guardian) Color(0xFF81E5C4) else Color(0xFF8BD3FF) }, kind,shipClass=shipClass),
                IntSize(size.width.toInt(), size.height.toInt()), Vec2.Zero,
                if (kind == BodyKind.Ship || kind == BodyKind.Rocket) 9.dp.toPx()/8f else 1f)
            } }
        }
}
