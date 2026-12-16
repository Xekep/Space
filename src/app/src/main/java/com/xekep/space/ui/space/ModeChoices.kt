package com.xekep.space.ui.space

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.xekep.space.R
import com.xekep.space.sim.SandboxPresetKind
import kotlin.math.cos
import kotlin.math.sin

private val choiceMin = 48.dp
private val rowGap = 5.dp

internal val HudInk = Color(0xEF0B1425)
internal val ArcadeAmber = Color(0xFFFFBD6B)
internal val SandboxBlue = Color(0xFF9CD8FF)

@Composable
internal fun panelCut(size: Dp = 10.dp): Shape =
    if (LocalRetroUi.current) PixelPanelShape else CutCornerShape(topEnd=size, bottomStart=size)

@Composable
private fun Choice(active: Boolean, accent: Color, modifier: Modifier, onClick: () -> Unit,
                   content: @Composable () -> Unit) {
    Surface(onClick=onClick, modifier=modifier.heightIn(min=choiceMin).semantics {
        selected=active
        role=Role.RadioButton
    }, shape=panelCut(), color=if (active) accent.copy(alpha=.14f) else HudInk,
        border=if (active) BorderStroke(1.dp,accent) else null,
        contentColor=if (active) accent else Color(0xFFD5E2F0)) {
        content()
    }
}

@Composable
internal fun DifficultyChoices(current: ArcadeDifficulty, gap: Dp, onSelect: (ArcadeDifficulty) -> Unit) {
    val large = LocalDensity.current.fontScale > 1.2f
    // Keep the tabs still. The extra challenges row takes one button and one gap.
    val choiceHeight = choiceMin * presetRows.size + rowGap * (presetRows.size - 1) - 48.dp - gap
    Row(Modifier.fillMaxWidth().selectableGroup(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        for (level in ArcadeDifficulty.entries) {
            val active = current == level
            Choice(active, ArcadeAmber, Modifier.weight(1f).heightIn(min=choiceHeight).testTag("difficulty-${level.name}"), { onSelect(level) }) {
                Column(Modifier.padding(vertical=8.dp), horizontalAlignment=Alignment.CenterHorizontally,
                    verticalArrangement=Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
                    PixelCanvas(Modifier.size(28.dp,8.dp)) {
                        val dx = size.width / 3
                        for (i in 0..2) {
                            val x = (i + .25f) * dx
                            val color = when {
                                i > level.ordinal -> Color(0xFF394451)
                                active -> ArcadeAmber
                                else -> Color(0xFF92A5B9)
                            }
                            drawLine(color,Offset(x,size.height),Offset(x+dx*.5f,0f),4.dp.toPx())
                        }
                    }
                    Text(stringResource(level.labelId()),fontWeight=if (active) FontWeight.Bold else FontWeight.Medium,
                        style=if (large) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge)
                    Text(stringResource(R.string.hull) + " " + level.lives,
                        color=if (active) ArcadeAmber else Color(0xFFA8BCCF),
                        textAlign=TextAlign.Center,style=MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

private val presetRows = listOf(
    SandboxPresetKind.Empty to R.string.empty_space, SandboxPresetKind.SolarSystem to R.string.solar,
    SandboxPresetKind.BinaryStars to R.string.binary, SandboxPresetKind.ClassicOrbits to R.string.classic_orbits,
    SandboxPresetKind.RandomSystems to R.string.random_systems_short, SandboxPresetKind.SystemGalaxy to R.string.system_galaxy_short
).chunked(2)

@Composable
internal fun WorldChoices(current: SandboxPresetKind, onSelect: (SandboxPresetKind) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val textScale = LocalDensity.current.fontScale
        val compact = maxWidth < (330 * textScale).dp
        val showIcon = maxWidth >= (248 * textScale).dp
        Column(Modifier.selectableGroup(),verticalArrangement=Arrangement.spacedBy(rowGap)) {
            for ((index, row) in presetRows.withIndex()) {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)
                    .then(if (index == 0) Modifier.testTag("preset-row") else Modifier),
                    horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    for ((kind, label) in row) {
                        val active = kind == current
                        Choice(active,SandboxBlue,Modifier.weight(1f).fillMaxHeight().testTag("preset-${kind.name}"),
                            { onSelect(kind) }) {
                            Row(Modifier.padding(horizontal=if (compact) 6.dp else 9.dp,vertical=4.dp),
                                horizontalArrangement=if (showIcon) Arrangement.spacedBy(7.dp) else Arrangement.Center,
                                verticalAlignment=Alignment.CenterVertically) {
                                if (showIcon) PresetGlyph(kind)
                                Text(stringResource(label),textAlign=if (showIcon) TextAlign.Start else TextAlign.Center,
                                    fontWeight=if (active) FontWeight.Bold else FontWeight.Medium,
                                    style=if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetGlyph(kind: SandboxPresetKind) {
    PixelCanvas(Modifier.size(26.dp)) {
        scale(size.width/26f,size.height/26f,Offset.Zero) {
            val origin = Offset(13f,13f)
            val orbit = SandboxBlue.copy(alpha=.52f)
            fun star(at: Offset, radius: Float, tint: Color) {
                drawCircle(tint.copy(alpha=.15f),radius*1.65f,at)
                drawCircle(tint,radius,at)
                drawCircle(Color.White,radius*.54f,at)
            }
            when (kind) {
                SandboxPresetKind.Empty -> {
                    drawLine(SandboxBlue,Offset(5f,13f),Offset(21f,13f),1.6f)
                    drawLine(SandboxBlue,Offset(13f,5f),Offset(13f,21f),1.6f)
                    drawCircle(Color.White,1f,Offset(20f,5f))
                    drawCircle(orbit,1f,Offset(4f,19f))
                }
                SandboxPresetKind.SolarSystem -> {
                    drawCircle(orbit,10f,origin,style=Stroke(.9f))
                    star(origin,4.3f,ArcadeAmber)
                    drawCircle(SandboxBlue,2.4f,Offset(21f,7f))
                }
                SandboxPresetKind.BinaryStars -> {
                    star(Offset(8f,16f),4.7f,ArcadeAmber)
                    star(Offset(18f,9f),3.6f,SandboxBlue)
                }
                SandboxPresetKind.ClassicOrbits -> {
                    drawCircle(orbit,11f,origin,style=Stroke(1f))
                    drawCircle(orbit,6f,origin,style=Stroke(1f))
                    drawCircle(SandboxBlue,2.5f,origin)
                    drawCircle(Color.White,1.7f,Offset(13f,19f))
                    drawCircle(SandboxBlue,1.7f,Offset(2f,13f))
                }
                SandboxPresetKind.RandomSystems, SandboxPresetKind.SystemGalaxy -> {
                    val arms = if (kind == SandboxPresetKind.RandomSystems) 2 else 4
                    for (a in 0 until arms) for (i in 1..10) {
                        val angle = a * 6.283185f / arms + i * .34f
                        drawCircle(if (a % 2 == 0) SandboxBlue else Color(0xFFD6B3FF),1.4f-i*.06f,
                            origin + Offset(cos(angle),sin(angle))*(i*1.15f))
                    }
                    star(origin,2.2f,Color.White)
                }
            }
        }
    }
}
