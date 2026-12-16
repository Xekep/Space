package com.xekep.space.ui.space

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.xekep.space.sim.*
import kotlin.math.*

internal fun fieldAt(point: Vec2, sources: List<CelestialBody>): Vec2 {
    var x=0.0
    var y=0.0
    for (body in sources) {
        val dx=body.position.x-point.x
        val dy=body.position.y-point.y
        val soft=body.gravitySoftening
        val d=dx*dx+dy*dy+soft*soft
        val factor=SimulationEngine.gravitationalConstant*body.gravityMass/(d*sqrt(d))
        x+=dx*factor
        y+=dy*factor
    }
    return Vec2(x,y)
}

internal fun DrawScope.drawGravityField(bodies: List<CelestialBody>, camera: SpaceCamera, viewport: IntSize, economy: Boolean) {
    if (bodies.isEmpty()) return
    val sources=bodies.filter { it.orbitalDetail==null && it.gravityMass>0 }
    // Bound the overlay separately from the physics solver in large galaxies.
    val reach=size.maxDimension*.55/camera.zoom
    val limit=if (economy) 28 else 72
    val active=if (sources.size<=limit) sources else sources.sortedByDescending {
        val d=((it.position-camera.center).magnitude()-reach).coerceAtLeast(1.0)
        it.gravityMass/(d*d)
    }.take(limit)
    val step=max((if (economy) 56.dp else 38.dp).toPx(),size.maxDimension/30)
    val rows=(size.height/step/2).toInt()
    val cols=(size.width/step/2).toInt()
    for (i in -cols..cols) for (j in -rows..rows) {
        val p=center+Offset(i*step,j*step)
        val g=fieldAt(screenToWorld(p,viewport,camera.center,camera.zoom,0.0),active)
        val force=g.magnitude()
        if (force<1e-16) continue
        val t=(atan(sqrt(force*camera.zoom)*.32)*2/PI).toFloat()
        val v=Offset((g.x/force).toFloat(),(g.y/force).toFloat())
        val side=Offset(-v.y,v.x)
        val color=lerp(Color(0x704994C8),Color(0xF9FFBE6A),t)
        val line=v*(step*(.11f+.23f*t))
        val tip=p+line*.5f
        drawLine(color,p-line*.5f,tip,1.15.dp.toPx(),StrokeCap.Round)
        for (sign in -1..1 step 2) drawLine(color,tip,tip-v*step*.08f+side*(step*.06f*sign),1.dp.toPx())
    }
}

internal fun DrawScope.drawPlacement(game: SpaceGameState, camera: SpaceCamera) {
    val preview=game.placement ?: return
    val body=preview.body
    val p=worldToScreen(body.position,game.viewport,camera.center,camera.zoom)
    val color=if (preview.valid) Color(0xFF85F1DA) else Color(0xFFFF806A)
    val radius=bodyScreenRadius(body,camera.zoom,density)
    game.draft?.parent?.let { parent ->
        val origin=worldToScreen(parent.position,game.viewport,camera.center,camera.zoom)
        if (parent.isStar && body.material==PlanetMaterial.Ice) {
            val middle=(parent.temperateDistance()*camera.zoom).toFloat()
            val near=middle*(290f/318f).pow(2)
            val far=middle*(290f/274f).pow(2)
            if (near in 1f..1e5f) {
                drawCircle(Color(0x324AE7A7),(near+far)/2,origin,style=Stroke(far-near))
                drawCircle(Color(0x8052D9AA),near,origin,style=Stroke(.7.dp.toPx()))
                drawCircle(Color(0x8052D9AA),far,origin,style=Stroke(.7.dp.toPx()))
            }
        }
        val r=(p-origin).getDistance()
        if (r<1e5f && r>0) {
            drawCircle(color.copy(alpha=.62f),r,origin,style=Stroke(1.dp.toPx(),
                pathEffect=PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(),4.dp.toPx()))))
            drawLine(color.copy(alpha=.35f),origin,p,1.dp.toPx())
            val speed=(body.velocity-parent.velocity).normalized()
            val v=Offset(speed.x.toFloat(),speed.y.toFloat())
            if (preview.valid) drawArrow(p+v*radius,p+v*(radius+31.dp.toPx()),color)
        }
    }
    drawBody(body,game.viewport,camera.center,camera.zoom,game.cameraRotation)
    drawCircle(color,max(radius+5.dp.toPx(),12.dp.toPx()),p,style=Stroke(1.5.dp.toPx()))
}

internal fun DrawScope.drawWorkshopBody(body: CelestialBody, p: Offset, radius: Float) {
    val base=body.color
    if (radius<2f) { drawCircle(base,radius,p); return }
    if (body.isDebris) {
        val path=Path()
        for (i in 0..7) {
            val a=i*PI/4+body.id*.27
            val r=radius*(if (i%3==0) .71f else 1f)
            val point=p+Offset(cos(a).toFloat(),sin(a).toFloat())*r
            if (i==0) path.moveTo(point.x,point.y) else path.lineTo(point.x,point.y)
        }
        path.close()
        drawPath(path,Brush.linearGradient(listOf(base,Color(0xFF342D3D)),p-Offset(radius,radius),p+Offset(radius,radius)))
        return
    }
    if (body.water!=null && body.water.celsius>=0) {
        drawOcean(body,p,radius,body.water)
        return
    }
    val light=p-Offset(radius*.38f,radius*.42f)
    drawCircle(base.copy(alpha=.13f),radius*1.18f,p)
    drawCircle(Brush.radialGradient(listOf(lerp(base,Color.White,.5f),base,lerp(base,Color(0xFF060718),.92f)),light,radius*1.45f),radius,p)
    if (radius<7f) return
    clipPath(Path().apply { addOval(Rect(p,radius)) }) {
        if (body.material==PlanetMaterial.Gas) {
            rotate(-14f,p) {
                for (i in -4..4) {
                    val dy=i*.21f*radius
                    drawLine(if (i%2==0) Color(0x45FFFFFF) else Color(0x50592109),
                        p+Offset(-radius,dy),p+Offset(radius,dy),radius*(if(i%3==0) .15f else .08f))
                }
            }
        } else {
            for (i in 1..9) {
                val a=i*2.4+body.id*.3
                val pos=p+Offset(cos(a).toFloat(),sin(a).toFloat())*(radius*(.22f+.065f*i))
                drawCircle(Color(0x37111220),radius*(.05f+.028f*(i%4)),pos)
            }
            if (body.material==PlanetMaterial.Ice) drawCircle(Color(0x90EDF9FF),radius*.8f,p-Offset(0f,1.44f*radius))
        }
    }
}

internal fun DrawScope.drawSupernova(burst: Explosion, p: Offset, zoom: Float, reduced: Boolean) {
    val t=(burst.age/burst.duration).toFloat().coerceIn(0f,1f)
    val fade=(1f-t)*(if (reduced) .36f else .86f)
    val scale=(burst.collapseRadius*zoom).coerceIn(18.dp.toPx(),64.dp.toPx())
    val r=scale*(1.15f+6f*sqrt(t))
    val hot=Color(0xFFFFDA8B)
    val outer=Color(0xFFFA634A)
    drawCircle(Brush.radialGradient(listOf(Color.Transparent,outer.copy(alpha=fade*.08f),
        hot.copy(alpha=fade*.22f),Color.Transparent),p,r),r,p)
    for (i in 0..2) {
        val wave=r*(.67f+.12f*i)
        drawCircle(lerp(hot,outer,i*.45f).copy(alpha=fade*.65f),wave,p,style=Stroke(1.4.dp.toPx()))
    }
    for (i in 0..47) {
        val angle=i*PI/24 + burst.seed*.015
        val v=Offset(cos(angle).toFloat(),sin(angle).toFloat())
        val d=r*(.48f+.48f*abs(sin(3.73f*i)))
        drawLine(hot.copy(alpha=fade*.63f),p+v*(d*.81f),p+v*d,1.1.dp.toPx())
    }
    if (!reduced) {
        val glow=scale*(1.1f+2f*t)
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha=fade),
            hot.copy(alpha=fade*.46f),Color.Transparent),p,glow),glow,p)
    }
}
