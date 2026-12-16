package com.xekep.space.ui.space

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xekep.space.R
import com.xekep.space.sim.BodyKind
import com.xekep.space.sim.ShipClass
import com.xekep.space.storage.GameOptions

@Composable
fun ArcadeSpawnControls(game: SpaceGameState, options: GameOptions, tiltAvailable: Boolean) {
    val guardian = game.arcade?.guardianUnlocked == true
    val entries = remember(guardian) {
        buildList {
            add(BodyKind.Ambient to ShipClass.Interceptor)
            add(BodyKind.Rocket to ShipClass.Interceptor)
            add(BodyKind.Ship to ShipClass.Interceptor)
            if (guardian) add(BodyKind.Ship to ShipClass.Guardian)
        }
    }
    Surface(Modifier.fillMaxWidth().blockWorldTouches().testTag("arcade-spawn-panel").retroFrame(ArcadeAmber),
        shape=panelCut(), color=HudInk) {
        Column(Modifier.padding(vertical=4.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=2.dp),
                verticalAlignment=Alignment.CenterVertically) {
                Text(stringResource(game.spawnLabelId()),Modifier.weight(1f).testTag("arcade-selected-spawn"),
                    style=MaterialTheme.typography.labelMedium,color=ArcadeAmber,maxLines=1,overflow=TextOverflow.Ellipsis)
                if (guardian) {
                    val total by remember(game) { derivedStateOf { game.spawnCountFor(BodyKind.Ship) } }
                    Text(stringResource(R.string.fleet_count,total,game.spawnLimitFor(BodyKind.Ship)),
                        Modifier.testTag("arcade-fleet-count"),style=MaterialTheme.typography.labelSmall,
                        color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                // Keep the launch targets stationary when the flight loop control appears.
                Box(Modifier.width(48.dp)) { FlightLoopButton(game) }
                Row(Modifier.weight(1f).selectableGroup()) {
                    for ((kind,shipClass) in entries) {
                        val count by remember(game,kind) { derivedStateOf { game.spawnCountFor(kind) } }
                        val maximum = game.spawnLimitFor(kind)
                        val isGuardian = shipClass == ShipClass.Guardian
                        val tag = if (isGuardian) "Guardian" else kind.name
                        val active = game.spawnKind == kind && (kind != BodyKind.Ship || game.arcadeShipClass == shipClass)
                        val name = stringResource(if (isGuardian) R.string.spawn_guardian else
                            if (kind == BodyKind.Ambient) R.string.spawn_body_short else kind.labelId())
                        val splitFleet = kind == BodyKind.Ship && guardian
                        val roleCount by remember(game,shipClass) {
                            derivedStateOf { game.bodies.count { it.kind == BodyKind.Ship && it.shipClass == shipClass } }
                        }
                        val countLabel = if (splitFleet) "$roleCount. " + stringResource(R.string.fleet_count,count,maximum)
                            else stringResource(R.string.object_count,count,maximum)
                        Surface(onClick={ if (kind == BodyKind.Ship) game.chooseArcadeShipClass(shipClass) else game.chooseSpawnKind(kind) },
                            modifier=Modifier.weight(1f).heightIn(min=52.dp).testTag("arcade-spawn-$tag")
                                .semantics { role=Role.RadioButton; selected=active; contentDescription="$name. $countLabel" },
                            shape=panelCut(8.dp),border=if (active) BorderStroke(1.dp,ArcadeAmber) else null,
                            color=if (active) ArcadeAmber.copy(alpha=.14f) else Color.Transparent) {
                            Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                                SpawnKindIcon(kind,Modifier.size(28.dp),shipClass)
                                Text(if (splitFleet) "$roleCount" else "$count/$maximum",Modifier.testTag("arcade-count-$tag"),
                                    style=MaterialTheme.typography.labelSmall,maxLines=1,
                                    color=if (count >= maximum) MaterialTheme.colorScheme.error else
                                        if (active) ArcadeAmber else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                MotionControlButton(game, options,tiltAvailable,"arcade-motion-control")
            }
        }
    }
}
