package com.xekep.space.ui.space

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.xekep.space.R

private fun WaveCharacter.labelId() = when (this) {
    WaveCharacter.Approach -> R.string.wave_approach
    WaveCharacter.Swarm -> R.string.wave_swarm
    WaveCharacter.Siege -> R.string.wave_siege
    WaveCharacter.Pincer -> R.string.wave_pincer
    WaveCharacter.Recovery -> R.string.wave_recovery
    WaveCharacter.Escort -> R.string.wave_escort
    WaveCharacter.Giant -> R.string.challenge_giant
    WaveCharacter.Carrier -> R.string.carrier_name
}

internal fun waveForecast(wave: Int) = when (wave) {
    7, 13 -> R.string.salvage_forecast
    11 -> R.string.planet_arrived
    else -> waveCharacter(wave).labelId()
}

@Composable
internal fun ArcadeEncounterHud(game: SpaceGameState) {
    val run=game.arcade ?: return
    if (run.practice) return
    if (run.wave == 20 && run.carrier?.defeated == false) {
        TextButton(onClick=game::focusCarrier,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("find-carrier")) {
            Text(stringResource(R.string.carrier_status,run.carrierNodesRemaining,
                kotlin.math.ceil((run.carrierDeadline-run.carrier.elapsed).coerceAtLeast(0.0)).toInt()),
                textAlign=TextAlign.Center,style=MaterialTheme.typography.labelMedium,color=Color(0xFFFF8B70))
        }
        return
    }
    if (run.salvage?.status == SalvageStatus.Available) {
        TextButton(onClick=game::focusSalvage,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("find-salvage")) {
            Text(stringResource(R.string.salvage_status,kotlin.math.ceil(run.salvage.remaining).toInt()),
                textAlign=TextAlign.Center,style=MaterialTheme.typography.labelMedium,color=Color(0xFF9EF8FF))
        }
        return
    }
    if (!run.resting && run.character != WaveCharacter.Giant && !(run.character == WaveCharacter.Escort && run.convoy?.status == ConvoyStatus.Approaching)) {
        val label=if (run.planetId != null && run.wave == 11 && run.wavePhase.seconds < 3) R.string.planet_arrived else run.character.labelId()
        Text(stringResource(label),Modifier.fillMaxWidth().testTag("wave-character"),textAlign=TextAlign.Center,
            style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
    run.convoy?.let { convoy ->
        if (convoy.status == ConvoyStatus.Approaching) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center) {
            val focus=stringResource(R.string.find_convoy)
            TextButton(onClick=game::focusConvoy,modifier=Modifier.testTag("find-convoy").semantics { contentDescription=focus },
                contentPadding=PaddingValues(horizontal=12.dp,vertical=2.dp)) {
                Text(stringResource(R.string.convoy_hull,convoy.hull),style=MaterialTheme.typography.labelMedium,color=Color(0xFF82EAC8))
                Spacer(Modifier.width(8.dp))
                PixelCanvas(Modifier.size(16.dp)) {
                    val color=Color(0xFF82EAC8)
                    drawCircle(color,size.minDimension*.30f,style=Stroke(1.dp.toPx()))
                    drawCircle(color,size.minDimension*.08f)
                    drawLine(color,Offset(0f,size.height/2),Offset(size.width*.15f,size.height/2),1.dp.toPx())
                    drawLine(color,Offset(size.width*.85f,size.height/2),Offset(size.width,size.height/2),1.dp.toPx())
                }
            }
        } else if (convoy.elapsed < 4.0) Text(stringResource(if (convoy.status == ConvoyStatus.Delivered) R.string.convoy_delivered else R.string.convoy_lost),
            Modifier.fillMaxWidth().testTag("convoy-result"),textAlign=TextAlign.Center,
            style=MaterialTheme.typography.labelMedium,color=Color(0xFF82EAC8))
    }
}
