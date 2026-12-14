package com.xekep.space.ui.space

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.xekep.space.R
import com.xekep.space.input.FlightControlMode
import com.xekep.space.storage.GameOptions
import com.xekep.space.storage.GraphicsQuality
import kotlin.math.roundToInt

private val amber = Color(0xFFFFBD6B)
private val ice = Color(0xFFEEF4FA)
private val muted = Color(0xFFA5B7C9)
private val edge = Color(0xFF344052)
private val notch = CutCornerShape(topEnd=8.dp, bottomStart=8.dp)

@Composable
internal fun SettingsScreen(
    options: GameOptions?, loading: Boolean, onClose: () -> Unit, onPractice: () -> Unit,
    onFlight: () -> Unit, onRoles: () -> Unit, onPrivacy: () -> Unit, onSupport: () -> Unit,
) {
    BackHandler(onBack=onClose)
    val close = stringResource(R.string.close)
    BoxWithConstraints(Modifier.fillMaxSize()
        .background(Brush.verticalGradient(listOf(Color(0xAD050B13), Color(0xED060B12), Color(0xFF060910))))
        .safeDrawingPadding().padding(horizontal=22.dp), contentAlignment=Alignment.TopCenter) {
        val wide = maxWidth >= 620.dp && LocalDensity.current.fontScale <= 1.35f
        Column(Modifier.widthIn(max=if (wide) 880.dp else 480.dp).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().heightIn(min=if (wide) 60.dp else 76.dp),
                verticalAlignment=Alignment.CenterVertically) {
                IconButton(onClick=onClose, modifier=Modifier.testTag("close-menu-panel")
                    .semantics { contentDescription=close }) {
                    Canvas(Modifier.size(24.dp)) {
                        val w=size.width
                        val stroke=2.dp.toPx()
                        drawLine(ice, Offset(.08f*w,center.y), Offset(.92f*w,center.y),stroke)
                        for (sign in listOf(-1,1)) drawLine(ice,Offset(.07f*w,center.y),
                            Offset(.42f*w,center.y+sign*.35f*w),stroke,StrokeCap.Round)
                    }
                }
                Text(stringResource(R.string.settings), Modifier.weight(1f),color=ice,
                    style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.SemiBold)
                if (this@BoxWithConstraints.maxWidth >= 310.dp && LocalDensity.current.fontScale <= 1.25f) Box(Modifier.width(83.dp)) { SpaceWordmark() }
            }
            HorizontalDivider(color=edge)
            val content = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .testTag("settings-panel").padding(bottom=32.dp)
            if (wide) Row(content, horizontalArrangement=Arrangement.spacedBy(42.dp)) {
                Column(Modifier.weight(1f)) { options?.let { Controls(it); Audio(it) } }
                Column(Modifier.weight(1f)) {
                    options?.let { Display(it) }
                    Help(loading,onPractice,onFlight,onRoles,onPrivacy,onSupport)
                }
            } else Column(content) {
                options?.let { Controls(it); Display(it); Audio(it) }
                Help(loading,onPractice,onFlight,onRoles,onPrivacy,onSupport)
            }
        }
    }
}

@Composable
private fun Heading(label: Int) {
    Row(Modifier.fillMaxWidth().padding(top=20.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically) {
        Canvas(Modifier.size(16.dp)) {
            for (i in 0..2) {
                val x=(.12f+i*.32f)*size.width
                drawLine(amber.copy(alpha=1f-i*.3f),Offset(x,size.height*.83f),
                    Offset(x+size.width*.25f,size.height*.17f),2.5.dp.toPx())
            }
        }
        Text(stringResource(label),Modifier.padding(horizontal=10.dp).weight(1f,fill=false).semantics { heading() },
            style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.Bold,color=amber)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Controls(settings: GameOptions) {
    Heading(R.string.flight_controls)
    Row(Modifier.fillMaxWidth().selectableGroup().height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        for (mode in FlightControlMode.entries) {
            Choice(if (mode == FlightControlMode.Tilt) R.string.control_tilt else R.string.control_joystick,
                settings.flightControl==mode, "flight-control-${mode.name}",Modifier.weight(1f).fillMaxHeight()) {
                settings.flightControl=mode
                settings.save()
            }
        }
    }
    if (settings.flightControl == FlightControlMode.Tilt) {
        Row(Modifier.padding(top=14.dp), verticalAlignment=Alignment.CenterVertically) {
            Text(stringResource(R.string.tilt_sensitivity),Modifier.weight(1f),color=ice,style=MaterialTheme.typography.bodyMedium)
            Text("${(settings.tiltSensitivity*100).roundToInt()}%",color=amber,style=MaterialTheme.typography.labelLarge)
        }
        val retro = LocalRetroUi.current
        val range = .5f..1.75f
        Slider(settings.tiltSensitivity, { settings.tiltSensitivity=it; settings.save() },
            valueRange=range, modifier=Modifier.fillMaxWidth().testTag("tilt-sensitivity"),
            thumb={ Box(Modifier.size(12.dp,22.dp).background(amber, CutCornerShape(if (retro) 0.dp else 3.dp))) },
            track={ Canvas(Modifier.fillMaxWidth().height(5.dp)) {
                val fraction = (settings.tiltSensitivity - range.start) / (range.endInclusive - range.start)
                if (retro) drawPixelMeter(fraction, amber)
                else {
                    drawRect(edge)
                    drawRect(amber,size=size.copy(width=size.width*fraction))
                }
            } })
    }
}

@Composable
private fun Display(settings: GameOptions) {
    Heading(R.string.graphics_quality)
    val quality: @Composable (GraphicsQuality,Modifier) -> Unit = { level, modifier ->
        val label=when (level) {
            GraphicsQuality.Auto -> R.string.graphics_auto
            GraphicsQuality.Full -> R.string.graphics_high
            GraphicsQuality.Economy -> R.string.graphics_low
        }
        Choice(label,settings.graphicsQuality==level,"graphics-${level.name}",modifier) {
            settings.graphicsQuality=level
            settings.save()
        }
    }
    if (LocalDensity.current.fontScale > 1.15f || LocalRetroUi.current) {
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement=Arrangement.spacedBy(4.dp)) {
            for (level in GraphicsQuality.entries) quality(level,Modifier.fillMaxWidth())
        }
    } else Row(Modifier.fillMaxWidth().selectableGroup().height(IntrinsicSize.Min), horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        for (level in GraphicsQuality.entries) quality(level,Modifier.weight(1f).fillMaxHeight())
    }
    Toggle(R.string.retro_console,settings.retroConsole,"retro-console-switch") { settings.retroConsole=it; settings.save() }
    Toggle(R.string.reduced_flashes,settings.reducedFlashes,"reduced-flashes-switch") { settings.reducedFlashes=it; settings.save() }
    Toggle(R.string.large_vehicle_icons,settings.largeVehicleIcons,"large-vehicle-icons",
        stringResource(R.string.large_vehicle_icons_description)) { settings.largeVehicleIcons=it; settings.save() }
}

@Composable
private fun Audio(settings: GameOptions) {
    Heading(R.string.audio_feedback)
    Toggle(R.string.music,settings.music,"ambient-music-switch") { settings.music=it; settings.save() }
    Toggle(R.string.sound,settings.sound,"sound-switch") { settings.sound=it; settings.save() }
    Toggle(R.string.vibration,settings.vibration,"vibration-switch") { settings.vibration=it; settings.save() }
}

@Composable
private fun Choice(label: Int, active: Boolean, tag: String, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.heightIn(min=48.dp)
        .background(if (active) amber else Color(0xB31B2839),notch)
        .testTag(tag).selectable(active,role=Role.RadioButton,onClick=onClick)
        .padding(horizontal=3.dp,vertical=8.dp),contentAlignment=Alignment.Center) {
        Text(stringResource(label),textAlign=TextAlign.Center,style=MaterialTheme.typography.labelLarge,
            color=if (active) Color(0xFF12151B) else ice)
    }
}

@Composable
private fun Toggle(label: Int, checked: Boolean, tag: String, description: String?=null, onChange: (Boolean)->Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).testTag(tag)
        .toggleable(checked,role=Role.Switch,onValueChange=onChange)
        .semantics { description?.let { contentDescription=it } },verticalAlignment=Alignment.CenterVertically) {
        Text(stringResource(label),Modifier.weight(1f).padding(end=12.dp),color=ice,style=MaterialTheme.typography.bodyLarge)
        val retro=LocalRetroUi.current
        PixelCanvas(Modifier.size(44.dp,24.dp)) {
            val w=size.width
            val h=size.height
            val tint=if (checked) amber else muted
            val corners=CornerRadius(if (retro) 0f else h/2)
            val x=if (checked) w-h*.5f else h*.5f
            drawRoundRect(tint.copy(alpha=.10f),cornerRadius=corners)
            drawRoundRect(tint,cornerRadius=corners,style=Stroke(1.dp.toPx()))
            if (retro) drawRect(tint,Offset(x-h*.32f,h*.18f),androidx.compose.ui.geometry.Size(h*.64f,h*.64f))
            else drawCircle(tint,h*.32f,Offset(x,h*.5f))
        }
    }
}

@Composable
private fun Help(loading: Boolean, practice: ()->Unit, flight: ()->Unit, roles: ()->Unit, privacy: ()->Unit, support: ()->Unit) {
    Heading(R.string.settings_help)
    Link(R.string.how_to_play,"practice-controls",!loading,practice)
    Link(R.string.practice_flight,"flight-practice",!loading,flight)
    Link(R.string.fleet_roles,"fleet-roles",true,roles)
    HorizontalDivider(color=edge)
    Link(R.string.privacy_policy,"open-privacy",true,privacy)
    Link(R.string.support,"open-support",true,support)
}

@Composable
private fun Link(label: Int, tag: String, enabled: Boolean, action: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp).testTag(tag).clickable(enabled=enabled,role=Role.Button,onClick=action),
        verticalAlignment=Alignment.CenterVertically) {
        Text(stringResource(label),Modifier.weight(1f),color=if (enabled) ice else muted,style=MaterialTheme.typography.bodyLarge)
        Text("›",color=muted,style=MaterialTheme.typography.titleLarge)
    }
}
