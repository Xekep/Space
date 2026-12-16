package com.xekep.space.ui.space

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xekep.space.R
import kotlin.math.roundToInt
import java.text.NumberFormat
import java.util.Locale

internal fun compactScore(score: Double, locale: Locale): String {
    val divisor=if (score >= 1_000_000) 1_000_000.0 else if (score >= 10_000) 1000.0 else return score.roundToInt().toString()
    val number=NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits=if (score/divisor < 10) 1 else 0; isGroupingUsed=false }
    return number.format(score/divisor)+(if (divisor == 1000.0) "k" else "M")
}

@Composable
fun ArcadeTopHud(game: SpaceGameState, compactPilot: Boolean = false) {
    val session=game.arcade ?: return
    val menu=stringResource(R.string.menu)
    val core=stringResource(R.string.find_core)
    val accent=ArcadeAmber
    Surface(Modifier.retroFrame(accent).fillMaxWidth().testTag("arcade-top-hud").blockWorldTouches(),shape=panelCut(),color=HudInk) {
        BoxWithConstraints {
        val tight=maxWidth < 360.dp || (maxWidth < 460.dp && LocalDensity.current.fontScale > 1.2f)
        val locale=LocalConfiguration.current.locales[0]
        Row(Modifier.drawBehind {
            if (session.practice || session.endless) return@drawBehind
            val inset = 20.dp.toPx()
            val step = (size.width - 2 * inset) / 20
            if (step <= 0) return@drawBehind
            val y = size.height - 3.dp.toPx()
            for (wave in 1..20) {
                val color = when {
                    wave < session.wave || wave == session.wave && session.resting -> accent
                    wave == session.wave -> Color.White
                    wave == 10 || wave == 15 || wave == 20 -> Color(0xFFFFA46B)
                    else -> accent.copy(alpha=.2f)
                }
                val x = inset + (wave - 1) * step
                drawLine(color, Offset(x, y), Offset(x + step * .76f, y), 2.dp.toPx(), StrokeCap.Round)
            }
        }.padding(horizontal=4.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically) {
            IconButton(onClick=game::openMenu,modifier=Modifier.size(48.dp).testTag("open-menu")
                .semantics { contentDescription=menu }) {
                PixelCanvas(Modifier.size(22.dp)) {
                    for (y in listOf(.25f,.5f,.75f)) drawLine(accent,Offset(size.width*.1f,size.height*y),
                        Offset(size.width*.9f,size.height*y),2.dp.toPx(),StrokeCap.Round)
                }
            }
            Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically) {
                val stats=listOf(R.string.score to if (tight) compactScore(session.score,locale) else session.score.roundToInt().toString(), R.string.hull to session.lives.toString(),
                    R.string.wave to session.wave.toString())+if (tight) emptyList() else listOf(R.string.combo to "x${"%.1f".format(session.combo)}")
                for ((label,value) in stats) {
                    val name=stringResource(label)
                    val full=when {
                        label == R.string.score -> session.score.roundToInt().toString()
                        label == R.string.wave && !session.practice && !session.endless -> "$value/20"
                        else -> value
                    }
                    Column(Modifier.weight(1f).padding(horizontal=2.dp).semantics(mergeDescendants=true) { contentDescription=name; stateDescription=full },horizontalAlignment=Alignment.CenterHorizontally) {
                    Text(name,style=MaterialTheme.typography.labelSmall,maxLines=1,overflow=TextOverflow.Ellipsis,
                        color=MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(if (label == R.string.wave && !tight) full else value,style=MaterialTheme.typography.titleSmall,maxLines=1,overflow=TextOverflow.Ellipsis,
                        color=if (label == R.string.hull && session.lives == 1) MaterialTheme.colorScheme.error else accent)
                    }
                }
            }
            if (compactPilot) PilotExitButton(game) else IconButton(onClick=game::fitCamera,modifier=Modifier.size(48.dp).testTag("find-core")
                .semantics { contentDescription=core }) {
                PixelCanvas(Modifier.size(22.dp)) {
                    drawCircle(accent,size.minDimension*.27f,style=Stroke(1.5.dp.toPx()))
                    drawCircle(accent,size.minDimension*.08f)
                    val w=size.width; val h=size.height
                    for (range in listOf(.05f to .18f,.82f to .95f)) {
                        drawLine(accent,Offset(w*range.first,h*.5f),Offset(w*range.second,h*.5f),1.5.dp.toPx(),StrokeCap.Round)
                        drawLine(accent,Offset(w*.5f,h*range.first),Offset(w*.5f,h*range.second),1.5.dp.toPx(),StrokeCap.Round)
                    }
                }
            }
        }
        }
    }
}
