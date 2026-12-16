package com.xekep.space.ui.space

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.xekep.space.R
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
internal fun BattleStats(run: ArcadeSession) {
    val seconds = run.elapsed.toInt()
    val time = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
    HorizontalDivider()
    Text(stringResource(run.difficulty.labelId()), style=MaterialTheme.typography.titleSmall,
        color=MaterialTheme.colorScheme.secondary)
    val stats = listOf(
        R.string.score to run.score.roundToInt().toString(),
        R.string.battle_duration to time,
        R.string.battle_launches to run.launches.toString(),
        R.string.battle_intercepts to run.destroyed.toString(),
        R.string.hull to "${run.lives}/${run.difficulty.lives}",
    )
    Column(Modifier.testTag("battle-stats"),verticalArrangement=Arrangement.spacedBy(4.dp)) {
        for ((label, value) in stats) Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            Text(stringResource(label),Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium)
            Text(value,style=MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
internal fun ArcadeCompletionDialog(game: SpaceGameState) {
    val run=game.arcade ?: return
    AlertDialog(onDismissRequest=game::openMenu,modifier=Modifier.testTag("arcade-completion"),
        shape=panelCut(16.dp),titleContentColor=ArcadeAmber,containerColor=androidx.compose.ui.graphics.Color(0xFF0B1425),
        title={ Text(stringResource(com.xekep.space.R.string.arcade_complete)) },
        text={ Column(Modifier.heightIn(max=300.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text(stringResource(if (run.carrier?.defeated == true) com.xekep.space.R.string.carrier_victory else com.xekep.space.R.string.arcade_complete_help))
            Text(stringResource(com.xekep.space.R.string.run_sorties,run.salvageCollected,
                if (run.convoy?.status == ConvoyStatus.Delivered) 1 else 0))
            BattleStats(run)
        } },
        confirmButton={ TextButton(onClick=game::continueArcadeEndless,modifier=Modifier.testTag("continue-endless")) { Text(stringResource(com.xekep.space.R.string.continue_endless)) } },
        dismissButton={ TextButton(onClick=game::openMenu) { Text(stringResource(com.xekep.space.R.string.choose_mode)) } })
}

@Composable
internal fun ArcadeGoalsDialog(game: SpaceGameState, options: com.xekep.space.storage.GameOptions?, onDismiss: () -> Unit) {
    val selected=game.completedGoals.firstOrNull { it.name==game.fleetColour }
    fun equip(goal: ArcadeGoal?) {
        if (goal!=null && goal !in game.completedGoals) return
        game.fleetColour=goal?.name
        options?.let { it.fleetColour=goal?.name; it.save() }
    }
    AlertDialog(onDismissRequest=onDismiss,modifier=Modifier.testTag("arcade-goals"),
        shape=panelCut(16.dp),titleContentColor=ArcadeAmber,containerColor=androidx.compose.ui.graphics.Color(0xFF0B1425),
        title={ Text(stringResource(R.string.arcade_goals) + " · " + game.completedGoals.size + "/" + ArcadeGoal.entries.size) },
        text={ Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState())) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text(stringResource(R.string.fleet_colour),Modifier.weight(1f),style=MaterialTheme.typography.titleSmall)
                TextButton({ equip(null) },enabled=selected!=null,modifier=Modifier.testTag("paint-default")) {
                    Text(stringResource(R.string.factory_colour))
                }
            }
            for (goal in ArcadeGoal.entries) {
                val earned=goal in game.completedGoals
                val status=stringResource(if (earned) R.string.goal_completed else R.string.goal_open)
                HorizontalDivider(color=ArcadeAmber.copy(alpha=.16f))
                Row(Modifier.fillMaxWidth().padding(top=10.dp),verticalAlignment=Alignment.CenterVertically) {
                    androidx.compose.foundation.Canvas(Modifier.size(34.dp)) {
                        drawCircle(goal.paint.copy(alpha=.15f),size.width*.46f)
                        drawCircle(goal.paint,size.width*.27f)
                    }
                    Column(Modifier.weight(1f).padding(start=8.dp)) {
                        Text(stringResource(goal.label),Modifier.semantics { stateDescription=status },style=MaterialTheme.typography.titleSmall)
                        Text(stringResource(goal.description),style=MaterialTheme.typography.bodySmall)
                    }
                }
                TextButton({ equip(goal) },enabled=earned && selected!=goal,
                    modifier=Modifier.align(Alignment.End).testTag("paint-${goal.name}")) {
                    Text(stringResource(when {
                        !earned -> R.string.goal_open
                        selected==goal -> R.string.using_colour
                        else -> R.string.apply_colour
                    }),color=if (earned) goal.paint else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } },confirmButton={ TextButton(onClick=onDismiss,modifier=Modifier.testTag("goals-done")) {
            Text(stringResource(R.string.close))
        } })
}


@Composable
internal fun FleetRolesDialog(onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest=onDismiss,title={ Text(stringResource(com.xekep.space.R.string.fleet_roles)) },
        text={ Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(16.dp)) {
            for (label in listOf(com.xekep.space.R.string.salvage_help,com.xekep.space.R.string.carrier_help,com.xekep.space.R.string.role_interceptor,com.xekep.space.R.string.role_guardian,com.xekep.space.R.string.role_rocket,com.xekep.space.R.string.role_heavy)) Text(stringResource(label))
        } },confirmButton={ TextButton(onClick=onDismiss) { Text(stringResource(com.xekep.space.R.string.close)) } })
}

@Composable
internal fun PrivacyDialog(onDismiss: () -> Unit) {
    val context=LocalContext.current
    val language=context.resources.configuration.locales[0].language
    val policy=remember(language) { context.assets.open("privacy/"+(language.takeIf { it in listOf("ru","fr","de","zh") } ?: "en")+".txt").bufferedReader().use { it.readText() } }
    AlertDialog(onDismissRequest=onDismiss,modifier=Modifier.testTag("privacy-dialog"),title={ Text(stringResource(com.xekep.space.R.string.privacy_policy)) },
        text={ Text(policy,Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState())) },
        confirmButton={ TextButton(onClick=onDismiss) { Text(stringResource(com.xekep.space.R.string.close)) } })
}
