package com.xekep.space.ui.space

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.xekep.space.R
import com.xekep.space.sim.*
import java.util.Locale
import kotlin.math.*

private val blue=Color(0xFF9DD8FF)
private val green=Color(0xFF8DEAD0)

@Composable
internal fun WorkshopBar(game: SpaceGameState) {
    val largeText=LocalDensity.current.fontScale>1.2f
    val rewindLabel=stringResource(R.string.rewind)
    val anchor=game.selectedBody?.let { !it.isVehicle && !it.isDebris && it.orbitalDetail==null } == true
    Surface(Modifier.fillMaxWidth().blockWorldTouches(),shape=panelCut(),color=HudInk) {
        Row(Modifier.padding(horizontal=5.dp),verticalAlignment=Alignment.CenterVertically) {
            TextButton({ game.beginPlacement(anchor) },Modifier.weight(1.3f).testTag("create-object"),
                shape=panelCut(8.dp),contentPadding=PaddingValues(4.dp),
                colors=ButtonDefaults.textButtonColors(containerColor=blue,contentColor=Color(0xFF071728))) {
                Text("+ " + stringResource(if (anchor) R.string.orbit_helper else R.string.create_body),
                    textAlign=TextAlign.Center, fontWeight=FontWeight.Bold,style=if (largeText) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge)
            }
            TextButton({ game.fieldVisible=!game.fieldVisible },
                Modifier.weight(1f).testTag("gravity-field").semantics { selected=game.fieldVisible },
                shape=panelCut(8.dp),colors=ButtonDefaults.textButtonColors(
                    containerColor=if (game.fieldVisible) green.copy(alpha=.12f) else Color.Transparent),
                contentPadding=PaddingValues(2.dp)) {
                Canvas(Modifier.size(17.dp)) {
                    val c=if (game.fieldVisible) green else blue
                    drawCircle(c,size.width*.47f,style=Stroke(1.dp.toPx()))
                    drawCircle(c,size.width*.28f,style=Stroke(1.dp.toPx()))
                    drawCircle(c,size.width*.09f)
                }
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.gravity_map),color=if (game.fieldVisible) green else blue)
            }
            TextButton({ game.rewindTo(1) }, Modifier.weight(if (largeText) .60f else 1.18f).testTag("rewind")
                .semantics { if (largeText) contentDescription=rewindLabel },
                enabled=game.canRewind,contentPadding=PaddingValues(2.dp)) {
                if (largeText) Text("↶",style=MaterialTheme.typography.titleLarge)
                else Text("↶ " + rewindLabel,textAlign=TextAlign.Center,style=MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
internal fun StellarControls(game: SpaceGameState) {
    val star=game.selectedBody ?: return
    val age=star.stellarAge
    if (game.bodies.size==1 && game.sandbox?.preset==SandboxPresetKind.Empty) {
        Text(stringResource(R.string.ice_help), Modifier.padding(horizontal=12.dp),
            style=MaterialTheme.typography.bodySmall,color=green)
    }
    Row(Modifier.fillMaxWidth().padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically) {
        if (age==null) TextButton(game::evolveSelected, Modifier.weight(1f).testTag("evolve-star")) {
            Text(stringResource(R.string.start_evolution))
        } else Text(stringResource(if (star.giant) R.string.giant_phase else R.string.star_phase,
            ceil((1-age)*star.lifeSeconds).toInt()),Modifier.weight(1f),
            style=MaterialTheme.typography.labelMedium, color=if (star.giant) Color(0xFFFF9668) else blue)
        TextButton(game::breakSelected,Modifier.testTag("supernova"),enabled=game.bodies.size<=MAX_SANDBOX_BODIES-2) {
            Text(stringResource(R.string.supernova),color=Color(0xFFFFBA89))
        }
    }
}

@Composable
internal fun BoxScope.WorkshopPanel(game: SpaceGameState) {
    val draft=game.draft
    val rewind=game.rewindSteps
    val cancel={ if (draft!=null) game.setPlacement(null) else game.rewindTo(null) }
    BackHandler(onBack=cancel)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide=maxWidth>maxHeight*1.25f && maxWidth>=560.dp
        val panel=if (wide) Modifier.align(Alignment.BottomEnd).width(minOf(360.dp,maxWidth*.45f)).heightIn(max=maxHeight-54.dp)
            else Modifier.align(Alignment.BottomCenter).fillMaxWidth().heightIn(max=maxHeight*.50f)
        Surface(panel.blockWorldTouches().testTag("workshop"),shape=panelCut(14.dp),color=Color(0xF5091628),contentColor=Color.White) {
            Column(Modifier.padding(horizontal=12.dp,vertical=6.dp)) {
                Column(Modifier.weight(1f,fill=false).verticalScroll(rememberScrollState()),
                    verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    if (draft != null) PlacementControls(game,draft)
                    if (rewind != null) {
                        val time=game.timeline.age(rewind)
                        Text(if (time<1e-8) stringResource(R.string.previous_edit) else stringResource(R.string.rewind_time, "%.3g".format(Locale.ROOT,time)),
                            Modifier.padding(vertical=6.dp), style=MaterialTheme.typography.titleMedium)
                        val n=game.timeline.size
                        if (n>1) SpaceSlider((n-rewind).toFloat(),{ game.rewindTo(n-it.roundToInt()) },
                            Modifier.testTag("rewind-slider"),valueRange=0f..(n-1).toFloat())
                    }
                }
                if (draft!=null && LocalDensity.current.fontScale>1.2f) PlacementHint(game,draft)
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    TextButton(cancel,Modifier.weight(1.22f).testTag("cancel-workshop"),contentPadding=PaddingValues(2.dp)) {
                        Text(stringResource(R.string.cancel),style=MaterialTheme.typography.labelMedium)
                    }
                    Button({ if (draft!=null) game.placeBody() else game.applyRewind() },
                        Modifier.weight(1.6f).testTag("apply-workshop"),shape=panelCut(8.dp),
                        enabled=rewind!=null || (game.placement?.valid==true && game.bodies.size<MAX_SANDBOX_BODIES),
                        contentPadding=PaddingValues(6.dp)) {
                        Text(stringResource(if (draft!=null) R.string.place_body else R.string.restore))
                    }
                }
            }
        }
    }
}

@Composable
private fun PlacementControls(game: SpaceGameState,draft: Placement) {
    val preview=game.placement ?: return
    val body=preview.body
    ChoiceRows(Creation.entries) { type ->
        val chosen=draft.type==type
        val tint=when (type) {
            Creation.Star -> Color(0xFFFFBD60)
            Creation.Planet -> Color(0xFF81CAFF)
            Creation.Moon -> Color(0xFFCDCDDA)
            Creation.Hole -> Color(0xFFD9ACFF)
        }
        Column(Modifier.weight(1f).fillMaxHeight().testTag("create-${type.name}")
            .selectable(chosen,role=Role.RadioButton) { game.setPlacement(draft.copy(type=type)) }
            .background(if(chosen) tint.copy(alpha=.15f) else Color.Transparent,spaceShape(10.dp))
            .padding(vertical=6.dp),horizontalAlignment=Alignment.CenterHorizontally) {
            Canvas(Modifier.size(24.dp)) {
                val r=size.width*.32f
                when(type) {
                    Creation.Star -> { drawCircle(tint.copy(alpha=.24f),r*1.5f); drawCircle(tint,r); drawCircle(Color.White,r*.65f) }
                    Creation.Planet -> { drawCircle(tint,r); drawLine(Color.White,center+Offset(-r*1.45f,r*.5f),center+Offset(r*1.45f,-r*.5f),2.dp.toPx()) }
                    Creation.Moon -> { drawCircle(tint,r*.76f); drawCircle(Color(0xFF5B6276),r*.25f,center+Offset(-r*.2f,-r*.2f)) }
                    Creation.Hole -> { drawCircle(Color.Black,r); drawCircle(tint,r,style=Stroke(2.dp.toPx())) }
                }
            }
            Text(stringResource(when(type) {
                Creation.Star -> R.string.spawn_star
                Creation.Planet -> R.string.galaxy_planet
                Creation.Moon -> R.string.galaxy_moon
                Creation.Hole -> R.string.spawn_black_hole
            }),textAlign=TextAlign.Center,color=if(chosen) tint else Color.White,style=MaterialTheme.typography.labelMedium)
        }
    }
    if (body.isStar) {
        Row(Modifier.fillMaxWidth().testTag("stellar-clock")
            .toggleable(draft.evolving,role=Role.Switch) { game.setPlacement(draft.copy(evolving=it)) },
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) {
            Text(stringResource(R.string.start_evolution),style=MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.width(12.dp))
            Switch(draft.evolving, onCheckedChange=null)
        }
    }
    if (body.isPlanet) {
        MaterialRow(draft.material) { game.setPlacement(draft.copy(material=it)) }
        if (draft.anchor!=null) Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
            TextButton({ game.setPlacement(draft.copy(orbit=!draft.orbit)) }, Modifier.weight(1f).testTag("toggle-orbit"),
                contentPadding=PaddingValues(2.dp)) {
                Text(stringResource(if(draft.orbit) R.string.orbit_helper else R.string.free_placement))
            }
            if (draft.orbit) TextButton({ game.setPlacement(draft.copy(reverse=!draft.reverse)) },
                Modifier.weight(1.4f).testTag("orbit-direction"),contentPadding=PaddingValues(2.dp)) {
                Text(stringResource(if (draft.reverse) R.string.ccw else R.string.cw))
            }
        }
    }
    if (LocalDensity.current.fontScale<=1.2f) PlacementHint(game,draft)
}

@Composable
private fun PlacementHint(game: SpaceGameState,draft: Placement) {
    val preview=game.placement ?: return
    val body=preview.body
    val error=when {
        game.bodies.size>=MAX_SANDBOX_BODIES -> R.string.world_full
        preview.state==SatellitePlacement.Overlap -> R.string.satellite_farther
        !preview.valid -> R.string.satellite_unstable
        else -> null
    }
    val parent=draft.parent
    val tidalRisk=body.isPlanet && game.bodies.any { body.tornBy(it) } ||
        body.kind==BodyKind.BlackHole && game.bodies.any { it.tornBy(body) }
    val hint=when {
        error!=null -> stringResource(error)
        tidalRisk -> stringResource(R.string.tidal_risk)
        body.material==PlanetMaterial.Ice -> {
            val c=equilibriumCelsius(body.position,game.bodies)
            val label=when {
                c in 1.0..45.0 -> R.string.life_possible
                parent?.isStar!=true -> R.string.position_hint
                c<1 -> R.string.too_cold
                else -> R.string.too_hot
            }
            stringResource(R.string.ice_target,c.roundToInt(),stringResource(label))
        }
        parent!=null -> stringResource(R.string.orbit_plan,stringResource(parent.labelId()),
            "%.3g".format(Locale.ROOT,(body.position-parent.position).magnitude()),
            "%.3g".format(Locale.ROOT,(body.velocity-parent.velocity).magnitude()))
        body.stellarAge!=null -> stringResource(R.string.star_preview,body.lifeSeconds.roundToInt())
        else -> stringResource(R.string.position_hint)
    }
    if (LocalDensity.current.fontScale<=1.2f && error==null && !tidalRisk && parent?.isStar==true && body.material==PlanetMaterial.Ice) {
        Text(stringResource(R.string.wet_goal),Modifier.fillMaxWidth(),color=Color.White,
            style=MaterialTheme.typography.labelSmall,textAlign=TextAlign.Center)
    }
    Text(hint,Modifier.fillMaxWidth().padding(vertical=4.dp).testTag("placement-hint"),
        color=if(error!=null || tidalRisk) Color(0xFFFF957D) else green,textAlign=TextAlign.Center,style=MaterialTheme.typography.bodySmall)
}

@Composable
internal fun MaterialRow(current: PlanetMaterial?,onPick: (PlanetMaterial)->Unit) {
    ChoiceRows(PlanetMaterial.entries) { m ->
        val active=m==current
        Column(Modifier.weight(1f).fillMaxHeight().heightIn(min=46.dp).testTag("material-${m.name}")
            .selectable(active,role=Role.RadioButton) { onPick(m) },
            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
            Text(stringResource(when(m) {
                PlanetMaterial.Rock -> R.string.material_rock
                PlanetMaterial.Ice -> R.string.material_ice
                PlanetMaterial.Iron -> R.string.material_iron
                PlanetMaterial.Gas -> R.string.material_gas
            }),color=if(active) m.tint else Color.LightGray,textAlign=TextAlign.Center,style=MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(4.dp))
            Box(Modifier.width(32.dp).height(3.dp).background(m.tint.copy(alpha=if(active) 1f else .23f)))
        }
    }
}

@Composable
private fun <T> ChoiceRows(entries: List<T>, item: @Composable RowScope.(T)->Unit) {
    val columns=if (LocalDensity.current.fontScale>1.2f) 2 else 4
    Column {
        for (group in entries.chunked(columns)) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                for (entry in group) item(entry)
            }
        }
    }
}

@Composable
internal fun PlanetStatus(game: SpaceGameState, planet: CelestialBody) {
    val water=planet.water
    val temperature=water?.celsius ?: equilibriumCelsius(planet.position,game.bodies)
    val status=when {
        water?.living==true -> stringResource(R.string.biosphere)
        water?.fertile==true -> stringResource(R.string.growth,(water.growth*100).toInt())
        water?.liquid==true -> stringResource(R.string.ocean)
        water!=null -> stringResource(if (temperature>100) R.string.steam else R.string.ice_cap)
        else -> null
    }
    Row(Modifier.fillMaxWidth().padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically) {
        Text(if (status==null) "${temperature.roundToInt()} °C" else
            stringResource(R.string.ice_target,temperature.roundToInt(),status),
            Modifier.weight(1f).testTag("climate"),style=MaterialTheme.typography.labelMedium,
            color=if (water?.fertile==true) green else blue)
        val watching=game.observing==planet.id && game.following
        TextButton({ if (watching) game.fitCamera() else game.inspectPlanet() },Modifier.testTag("observe-planet")) {
            Text(stringResource(if (watching) R.string.fit_system else R.string.inspect),style=MaterialTheme.typography.labelMedium)
        }
    }
}
