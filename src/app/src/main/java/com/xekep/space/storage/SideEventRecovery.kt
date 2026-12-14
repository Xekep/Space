package com.xekep.space.storage

import com.xekep.space.sim.*
import com.xekep.space.ui.space.*
import org.json.JSONObject

private fun point(p: Vec2)=JSONObject().put("x",p.x).put("y",p.y)
private fun JSONObject.position(): Vec2 = getJSONObject("position").let { Vec2(it.getDouble("x"),it.getDouble("y")) }.also { require(it.x in -1e6..1e6 && it.y in -1e6..1e6) }
internal fun encodeSideEvent(event: ArcadeSideEvent)=JSONObject().put("kind",event.kind.name).put("position",point(event.position)).put("remaining",event.remaining).put("status",event.status.name)
internal fun decodeSideEvent(obj: JSONObject)=ArcadeSideEvent(SideEventKind.valueOf(obj.getString("kind")),obj.position(),obj.getDouble("remaining").also { require(it in 0.0..40.0) },SideEventStatus.valueOf(obj.getString("status")))
