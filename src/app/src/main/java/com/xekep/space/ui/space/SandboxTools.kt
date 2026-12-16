package com.xekep.space.ui.space

import com.xekep.space.R
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.xekep.space.sim.*
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SandboxTools(game: SpaceGameState) {
    val context = LocalContext.current
    var restoring by remember { mutableStateOf(false) }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = game::undo, shape=panelCut(), contentPadding=PaddingValues(horizontal=8.dp), enabled = game.undoCount > 0, modifier = Modifier.testTag("sandbox-undo")) { Text(context.getString(R.string.undo)) }
        TextButton(onClick = game::saveCheckpoint,shape=panelCut()) { Text(context.getString(R.string.checkpoint)) }
        TextButton(onClick = { restoring = true },shape=panelCut(), enabled = game.checkpoint != null) { Text(context.getString(R.string.restore)) }
    }
    if (restoring) AlertDialog(onDismissRequest = { restoring = false }, title = { Text(context.getString(R.string.restore_question)) },
        text = { Text(context.getString(R.string.restore_confirmation)) },
        confirmButton = { TextButton(onClick = { game.restoreCheckpoint(); restoring = false }) { Text(context.getString(R.string.restore)) } },
        dismissButton = { TextButton(onClick = { restoring = false }) { Text(context.getString(R.string.cancel)) } })
}

@Composable
internal fun BodyEditDialog(initialMass: Double, initialVelocity: Vec2, onDismiss: () -> Unit, onApply: (Double, Vec2, Float?, PlanetMaterial?) -> Unit, onBurst: () -> Unit, body: CelestialBody, room: Boolean) {
    val context = LocalContext.current
    var mass by remember { mutableStateOf(initialMass.toString()) }
    var radius by remember { mutableStateOf(body.radius.toString()) }
    var material by remember { mutableStateOf(body.material) }
    val r=radius.replace(',','.').toFloatOrNull()
    var x by remember { mutableStateOf(initialVelocity.x.toString()) }
    var y by remember { mutableStateOf(initialVelocity.y.toString()) }
    val m = mass.replace(',','.').toDoubleOrNull()
    val vx = x.replace(',','.').toDoubleOrNull()
    val vy = y.replace(',','.').toDoubleOrNull()
    val valid = (!body.isPlanet || (r != null && r in 1e-20f..10000f)) && m != null && m.isFinite() && m in 1e-8..100000000.0 && vx != null && vx.isFinite() && vy != null && vy.isFinite() && Vec2(vx, vy).magnitude() <= 5000.0
    androidx.activity.compose.BackHandler(onBack = onDismiss)
    Box(Modifier.fillMaxSize().blockWorldTouches(), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Surface(modifier = Modifier.matchParentSize(), color = androidx.compose.ui.graphics.Color(0x9902050E),
            onClick = onDismiss) {}
        Surface(Modifier.safeDrawingPadding().imePadding().padding(12.dp).widthIn(max = 400.dp)
            .fillMaxWidth().blockWorldTouches(), shape = panelCut(14.dp),
            color = androidx.compose.ui.graphics.Color(0xFF111E34), contentColor = androidx.compose.ui.graphics.Color.White) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(context.getString(R.string.edit_body), style = MaterialTheme.typography.titleMedium)
                Column(Modifier.weight(1f,fill=false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    body.solar?.let {
                        Text(context.getString(body.labelId()), style = MaterialTheme.typography.titleSmall)
                        Text(context.getString(R.string.solar_catalog_details,
                            String.format(java.util.Locale.ROOT,"%.0f",body.radius * com.xekep.space.sim.AU_KM / com.xekep.space.sim.AU_WORLD),
                            String.format(java.util.Locale.ROOT,"%.2e",body.mass / 100000.0 * com.xekep.space.sim.SolarBody.Sun.massKg)), style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(mass, { mass = it }, label = { Text(context.getString(R.string.mass)) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("body-mass"))
                    if (body.isPlanet) {
                        OutlinedTextField(radius, { radius=it },label={ Text(context.getString(R.string.planet_radius)) },
                            singleLine=true, modifier=Modifier.fillMaxWidth().testTag("body-radius"))
                        Text(context.getString(R.string.composition),style=MaterialTheme.typography.labelLarge)
                        MaterialRow(material) { material=it }
                    }
                    if (androidx.compose.ui.platform.LocalDensity.current.fontScale>1.2f) {
                        OutlinedTextField(x, { x=it }, label={ Text(context.getString(R.string.velocity_x)) },
                            singleLine=true,modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(y, { y=it }, label={ Text(context.getString(R.string.velocity_y)) },
                            singleLine=true,modifier=Modifier.fillMaxWidth())
                    } else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(x, { x = it }, label = { Text(context.getString(R.string.velocity_x)) },
                            singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(y, { y = it }, label = { Text(context.getString(R.string.velocity_y)) },
                            singleLine = true, modifier = Modifier.weight(1f))
                    }
                    if (body.isStar || body.isPlanet) {
                        TextButton(onClick=onBurst,enabled=room,modifier=Modifier.fillMaxWidth().testTag("body-burst")) {
                            Text(context.getString(if (body.isStar) R.string.supernova else R.string.shatter),color=MaterialTheme.colorScheme.error)
                        }
                    }
                    if (!valid) Text(context.getString(R.string.numeric_limits), style = MaterialTheme.typography.bodySmall)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f),contentPadding=PaddingValues(2.dp)) { Text(context.getString(R.string.cancel)) }
                    Button(onClick = { onApply(m!!, Vec2(vx!!, vy!!), if (body.isPlanet) r else null, material) },
                        enabled = valid, contentPadding=PaddingValues(2.dp), modifier = Modifier.weight(1.15f).testTag("apply-body-edit"),
                        shape = spaceShape(12.dp)) { Text(context.getString(R.string.apply)) }
                }
            }
        }
    }
}
