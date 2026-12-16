package com.xekep.space.ui.space

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.*
import kotlin.random.Random

/** A small analytic star system, independent of the paused game and its potentially large solver. */
@Composable
internal fun rememberMenuPhase(): State<Float> {
    val transition=rememberInfiniteTransition(label="menu-cosmos")
    val raw=transition.animateFloat(0f,(2*PI).toFloat(),infiniteRepeatable(tween(90000,easing=LinearEasing)),label="cosmos-phase")
    return remember { derivedStateOf { floor(raw.value*1800/(2*PI).toFloat())*(2*PI).toFloat()/1800 } }
}

@Composable
internal fun MenuCosmos(modifier: Modifier,phase: State<Float>,retroConsole: Boolean = false,economy: Boolean = false) {
    val renderer=remember(retroConsole) { if (retroConsole) RetroRenderer() else null }
    val points=remember { val random=Random(79); List(260) { Triple(random.nextFloat(),random.nextFloat(),random.nextFloat()) } }
    Canvas(modifier.testTag("menu-cosmos")) {
        drawRetroFrame(renderer) {
            val t = phase.value
            val wide = size.width > size.height * 1.3f
            val short = size.height < 700.dp.toPx()
            val planet = if (wide) Offset(size.width*.22f, size.height*.38f)
                else Offset(size.width*.63f, size.height * if (short) .21f else .245f)
            val radius = min(size.width * .245f, size.height * if (wide) .20f else if (short) .098f else .122f)
            val night = Color(0xFF060910)
            drawRect(night)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF20384B),night), planet,radius*3.5f),radius*3.5f,planet)
            points.forEachIndexed { i,(x,y,brightness) ->
                if (economy && i%2 != 0) return@forEachIndexed
                val point=Offset(x*size.width+sin(t+i)*7.dp.toPx(),y*size.height+cos(t+i)*9.dp.toPx())
                val light=Color.White.copy(alpha=.15f+brightness*.56f)
                drawCircle(light,(.25f+brightness*.55f).dp.toPx(),point)
                if (i%23 == 0) {
                    val arm = Offset(2.dp.toPx(),0f)
                    drawLine(light,point-arm,point+arm,.5.dp.toPx())
                    drawLine(light,point-arm.copy(x=0f,y=arm.x),point+arm.copy(x=0f,y=arm.x),.5.dp.toPx())
                }
            }
            val sun = planet + Offset(-.91f, -.42f)*radius + Offset(sin(t),cos(t))*(radius*.07f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF8CE),Color(0xAAFFAE62),
                Color(0x35DF7137),Color.Transparent),sun,radius*.96f),radius,sun)
            val ray = Offset(radius*1.9f,0f)
            drawLine(Brush.horizontalGradient(listOf(Color.Transparent,Color(0xFFFFE0A2),Color.Transparent),
                sun.x-ray.x,sun.x+ray.x),sun-ray,sun+ray,1.dp.toPx())
            drawRingWorld(planet,radius,t,economy)
            val moon = planet + Offset(cos(t+3.13f)*1.65f,sin(t+3.13f)*.75f+.6f)*radius
            drawCircle(Brush.radialGradient(listOf(Color(0xFFCCE2E7),Color(0xFF445665),night),moon-Offset(.06f,.06f)*radius,radius*.14f),
                radius*.106f,moon)
            val shade = Color(0xFC060910)
            drawRect(if (wide) Brush.horizontalGradient(listOf(Color.Transparent,shade),size.width*.23f,size.width*.55f)
                else Brush.verticalGradient(listOf(Color.Transparent,shade),size.height*.28f,size.height*.61f))
        }
    }
}

private fun DrawScope.drawRingWorld(center: Offset, radius: Float, phase: Float, economy: Boolean) {
    rotate(-19f,center) {
        fun rings(front: Boolean) {
            val step = if (economy) 4 else 1
            for (i in 0..96 step step) {
                if (i in 23..27 || i in 66..75 || i in 86..88) continue
                val extent = radius * (1.31f + i*.009f)
                val light = (.38f + .17f*sin(i*1.7f) + .08f*cos(i*.21f)) * if (i in 29..65) 1f else .58f
                val tint = if (i < 52) Color(0xFFFFD7A2) else Color(0xFFA8BCC3)
                drawArc(tint.copy(alpha=light), if (front) 0f else 180f, 180f, false,
                    center-Offset(extent,extent*.205f),Size(2*extent,extent*.41f),style=Stroke(radius*.003f*step))
            }
        }
        rings(false)
        val light = center - Offset(.65f,.74f)*radius
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE8B1),Color(0xFFCC8552),
            Color(0xFF495063),Color(0xFF0D1829),Color(0xFF030815)), light,radius*1.62f),radius,center)
        if (!economy) {
            for (i in -44..44) {
                val y = i / 45f
                val edge = sqrt(1f-y*y)
                val a = center + Offset(-edge,y)*radius
                val b = center + Offset(edge,y)*radius
                val curve = (1f-y*y)*radius*.15f
                val stripe = Path().apply {
                    moveTo(a.x,a.y)
                    quadraticTo(center.x+cos(phase+i)*.12f*radius,center.y+y*radius+curve,b.x,b.y)
                }
                drawPath(stripe,Color(0xFFFFD7A2).copy(alpha=(.045f+.036f*sin(i*1.33f))*(1f-y)),
                    style=Stroke(radius*.021f))
            }
        }
        drawCircle(Brush.radialGradient(listOf(Color.Transparent,Color(0x11030710),Color(0xE4030710)),
            light,radius*1.65f),radius,center)
        drawCircle(Brush.linearGradient(listOf(Color(0xFFFFEECA),Color(0xFFFFB073),Color.Transparent),
            light,center),radius,center,style=Stroke(1.dp.toPx()))
        rings(true)
    }
}
