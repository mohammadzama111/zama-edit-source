package com.zama.edit.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class Clip(
    val id: String = UUID.randomUUID().toString(),
    val uri: String,
    val sourceDurationMs: Long,
    val startMs: Long = 0L,
    val endMs: Long = sourceDurationMs,
    val speed: Float = 1f,
    val volume: Float = 1f,
    val filter: String = "none",
    val voiceClean: Boolean = false
) {
    val durationMs: Long get() = ((endMs - startMs) / speed).toLong().coerceAtLeast(1L)
}

data class TextLayer(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val startMs: Long = 0L,
    val endMs: Long = 3000L,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val sizeSp: Float = 28f,
    val colorArgb: Int = 0xFFFFFFFF.toInt(),
    val shadow: Boolean = true,
    val font: String = "sans-serif",
    val rotation: Float = 0f,
    val animation: String = "none",
    val exitAnimation: String = "none"
)

data class AudioTrack(
    val id: String = UUID.randomUUID().toString(),
    val uri: String,
    val volume: Float = 0.6f,
    val startAtMs: Long = 0L
)

data class Project(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Untitled",
    val ratio: String = "9:16",
    val transition: String = Transitions.NONE,
    val transitionMs: Long = 500L,
    val clips: List<Clip> = emptyList(),
    val texts: List<TextLayer> = emptyList(),
    val audio: AudioTrack? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val modifiedAt: Long = System.currentTimeMillis()
) {
    val totalDurationMs: Long get() = clips.sumOf { it.durationMs }
}
