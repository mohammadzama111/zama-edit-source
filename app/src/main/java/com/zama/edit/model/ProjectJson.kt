package com.zama.edit.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

fun Project.toJson(): String {
    val o = JSONObject()
    o.put("id", id); o.put("name", name); o.put("ratio", ratio)
    o.put("transition", transition); o.put("transitionMs", transitionMs)
    o.put("createdAt", createdAt); o.put("modifiedAt", modifiedAt)
    val c = JSONArray()
    clips.forEach { clip ->
        c.put(JSONObject().apply {
            put("id", clip.id); put("uri", clip.uri); put("sourceDurationMs", clip.sourceDurationMs)
            put("startMs", clip.startMs); put("endMs", clip.endMs)
            put("speed", clip.speed.toDouble()); put("volume", clip.volume.toDouble())
            put("filter", clip.filter); put("voiceClean", clip.voiceClean)
        })
    }
    o.put("clips", c)
    val t = JSONArray()
    texts.forEach { layer ->
        t.put(JSONObject().apply {
            put("id", layer.id); put("text", layer.text); put("startMs", layer.startMs); put("endMs", layer.endMs)
            put("x", layer.x.toDouble()); put("y", layer.y.toDouble())
            put("sizeSp", layer.sizeSp.toDouble()); put("colorArgb", layer.colorArgb); put("shadow", layer.shadow)
            put("font", layer.font)
            put("rotation", layer.rotation.toDouble())
            put("animation", layer.animation)
            put("exitAnimation", layer.exitAnimation)
        })
    }
    o.put("texts", t)
    audio?.let { a ->
        o.put("audio", JSONObject().apply {
            put("id", a.id); put("uri", a.uri); put("volume", a.volume.toDouble()); put("startAtMs", a.startAtMs)
        })
    }
    return o.toString()
}

fun projectFromJson(s: String): Project {
    val o = JSONObject(s)
    val clips = mutableListOf<Clip>()
    o.optJSONArray("clips")?.let { arr ->
        for (i in 0 until arr.length()) {
            val c = arr.getJSONObject(i)
            clips.add(
                Clip(
                    id = c.optString("id", UUID.randomUUID().toString()),
                    uri = c.getString("uri"),
                    sourceDurationMs = c.optLong("sourceDurationMs", 0L),
                    startMs = c.optLong("startMs", 0L),
                    endMs = c.optLong("endMs", c.optLong("sourceDurationMs", 0L)),
                    speed = c.optDouble("speed", 1.0).toFloat(),
                    volume = c.optDouble("volume", 1.0).toFloat(),
                    filter = c.optString("filter", "none"),
                    voiceClean = c.optBoolean("voiceClean", false)
                )
            )
        }
    }
    val texts = mutableListOf<TextLayer>()
    o.optJSONArray("texts")?.let { arr ->
        for (i in 0 until arr.length()) {
            val t = arr.getJSONObject(i)
            texts.add(
                TextLayer(
                    id = t.optString("id", UUID.randomUUID().toString()),
                    text = t.optString("text", ""),
                    startMs = t.optLong("startMs", 0L),
                    endMs = t.optLong("endMs", 3000L),
                    x = t.optDouble("x", 0.5).toFloat(),
                    y = t.optDouble("y", 0.5).toFloat(),
                    sizeSp = t.optDouble("sizeSp", 28.0).toFloat(),
                    colorArgb = t.optInt("colorArgb", 0xFFFFFFFF.toInt()),
                    shadow = t.optBoolean("shadow", true),
                    font = t.optString("font", "sans-serif"),
                    rotation = t.optDouble("rotation", 0.0).toFloat(),
                    animation = t.optString("animation", "none"),
                    exitAnimation = t.optString("exitAnimation", "none")
                )
            )
        }
    }
    val audio = o.optJSONObject("audio")?.let {
        AudioTrack(
            id = it.optString("id", UUID.randomUUID().toString()),
            uri = it.getString("uri"),
            volume = it.optDouble("volume", 0.6).toFloat(),
            startAtMs = it.optLong("startAtMs", 0L)
        )
    }
    return Project(
        id = o.optString("id", UUID.randomUUID().toString()),
        name = o.optString("name", "Untitled"),
        ratio = o.optString("ratio", "9:16"),
        transition = o.optString("transition", Transitions.NONE),
        transitionMs = o.optLong("transitionMs", 500L),
        clips = clips, texts = texts, audio = audio,
        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
        modifiedAt = o.optLong("modifiedAt", System.currentTimeMillis())
    )
}
