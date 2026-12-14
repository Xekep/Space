package com.xekep.space.ui.space

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.xekep.space.R
import com.xekep.space.sim.*
import kotlin.math.*
internal fun SideEventKind.labelId()=when(this) { SideEventKind.Supply -> R.string.event_supply; SideEventKind.Wreck -> R.string.event_wreck; SideEventKind.Rescue -> R.string.event_rescue }

@Composable
internal fun SideEventHud(game: SpaceGameState) {
    val event=game.arcade?.sideEvent?.takeIf { it.status == SideEventStatus.Active } ?: return
    val label=stringResource(event.kind.labelId())
    val help=stringResource(if (event.kind == SideEventKind.Rescue) R.string.event_rescue_help else R.string.event_collect_help)
    Surface(onClick=game::focusSideEvent,enabled=game.controlledVehicleId == null,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("side-event").blockWorldTouches()
        .semantics { contentDescription=help },shape=spaceShape(10.dp),color=MaterialTheme.colorScheme.surface.copy(alpha=.85f),contentColor=MaterialTheme.colorScheme.onSurface) {
        Row(Modifier.padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically) {
            Text("◇",color=MaterialTheme.colorScheme.secondary)
            Text(label,Modifier.weight(1f).padding(horizontal=8.dp),style=MaterialTheme.typography.labelMedium)
            Text("${ceil(event.remaining).toInt()}s",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.secondary)
        }
    }
}


internal fun DrawScope.drawSideEvent(game: SpaceGameState, camera: SpaceCamera, animateLoot: Boolean) {
    val run=game.arcade ?: return
    val event=run.sideEvent?.takeIf { it.status == SideEventStatus.Active }
    event?.let {
        drawWorldLoot(it.kind.lootModel(),it.position,game,camera,run.elapsed,animateLoot)
    }
}
