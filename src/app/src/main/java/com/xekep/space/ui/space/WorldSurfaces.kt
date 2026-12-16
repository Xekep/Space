package com.xekep.space.ui.space

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.dp
import com.xekep.space.sim.*
import kotlin.math.*

internal fun DrawScope.drawPhotosphere(body: CelestialBody, p: Offset, r: Float) {
    val tint=body.color
    if (r<4.dp.toPx()) { drawCircle(tint,r,p); return }
    val limb=if (tint.blue>tint.red) Color(0xFF549FFF) else if (body.giant) Color(0xFFEA3515) else Color(0xFFFF832C)
    val halo=r*3.35f
    drawCircle(Brush.radialGradient(0f to tint, .27f to tint.copy(alpha=.50f),
        .45f to limb.copy(alpha=.17f),1f to limb.copy(alpha=0f),center=p,radius=halo),halo,p)
    drawCircle(Brush.radialGradient(0f to lerp(tint,Color.White,.92f),.59f to lerp(tint,Color.White,.46f),
        .93f to tint,1f to limb,center=p,radius=r),r,p)
    if (r<13.dp.toPx()) return
    // Each star has a persistent pattern, including while paused and after rewind.
    for (i in 0..23) {
        val angle=(i*137.5 + body.id%127).toFloat()
        val length=r*(.04f+.018f*(i%7))
        rotate(angle,p) {
            val path=Path().apply {
                moveTo(p.x-r*.13f,p.y-r*.98f)
                cubicTo(p.x-r*.06f,p.y-r-length*1.6f,p.x+r*.18f,p.y-r-length,p.x+r*.1f,p.y-r*.98f)
            }
            drawPath(path,tint.copy(alpha=.42f),style=Stroke(max(.6.dp.toPx(),r*.016f)))
        }
    }
    for (i in 0..53) {
        val a=i*2.4+body.id%43
        val pos=p+Offset(cos(a).toFloat(),sin(a).toFloat())*(r*sqrt(i/62f))
        drawCircle(if (i%3==0) limb.copy(alpha=.13f) else Color(0x40FFFFFF),r*(.015f+.009f*(i%6)),pos)
    }
}

internal fun DrawScope.drawOcean(body: CelestialBody,p: Offset,r: Float,water: WaterClimate) {
    val steam=water.celsius>100
    val haze=if (steam) Color(0xFFFFD2A4) else Color(0xFF67DCFF)
    val ocean=if (steam) Color(0xFFBD6437) else Color(0xFF1264AE)
    if (r<5.dp.toPx()) { drawCircle(ocean,r,p); return }
    drawCircle(Brush.radialGradient(.78f to haze.copy(alpha=.7f),1f to haze.copy(alpha=0f),
        center=p,radius=r*1.24f),r*1.24f,p)
    drawCircle(Brush.radialGradient(listOf(haze,ocean,Color(0xFF061333)),p-Offset(r*.54f,r*.62f),r*1.56f),r,p)
    if (r<10.dp.toPx()) return
    clipPath(Path().apply { addOval(Rect(p,r)) }) {
        val land=lerp(Color(0xFFB79065),Color(0xFF46AB74),water.growth.toFloat())
        // Jagged coasts and scattered islands, stable for this body ID.
        for (i in 0..14) {
            val a=i*2.4+(body.id%37)*.31
            val at=p+Offset(cos(a).toFloat(),sin(a).toFloat())*(r*(.35f+.047f*i))
            val coast=Path()
            for (k in 0..55) {
                val t=k*2*PI/56
                val d=r*(if (i%3==0) .32 else .14)*(.86+.22*sin(t*3+i)+.16*cos(7*t+a)+.1*sin(17*t+a))
                val x=at.x+(d*cos(t)).toFloat()
                val y=at.y+(d*sin(t)*1.15).toFloat()
                if (k==0) coast.moveTo(x,y) else coast.lineTo(x,y)
            }
            coast.close()
            drawPath(coast,Color(0x805DE4DC),style=Stroke(.039f*r))
            drawPath(coast,land)
        }
        val ice=((26-water.celsius)/26).toFloat().coerceIn(0f,1f)
        if (ice>0) for (sign in listOf(-1,1)) {
            drawCircle(Color(0xEFDCF7FF),r*1.26f,p+Offset(0f,sign*r*(2.25f-.52f*ice)))
        }
        rotate(-19f,p) {
            for (i in -10..10) {
                val y=r*i*.091f
                val x=r*sin(i*4.21).toFloat()*.69f
                val cloud=Path().apply {
                    moveTo(p.x+x-r*.46f,p.y+y)
                    relativeCubicTo(.45f*r,-.26f*r,.37f*r,.17f*r,.9f*r,-.09f*r)
                }
                drawPath(cloud,Color.White.copy(alpha=if (steam) .8f else .4f),
                    style=Stroke(r*(if (steam) .16f else .013f+.009f*(abs(i)%5)),cap=StrokeCap.Round))
            }
        }
        drawCircle(Brush.radialGradient(.28f to Color.Transparent,.67f to Color(0x33030C25),
            .82f to Color(0xCB030B22),1f to Color(0xFF02061B),center=p-Offset(r*.57f,r*.48f),radius=r*1.69f),r,p)
        drawCircle(Brush.radialGradient(.89f to haze.copy(alpha=0f),1f to haze.copy(alpha=.48f),
            center=p,radius=r),r,p)
    }
}
