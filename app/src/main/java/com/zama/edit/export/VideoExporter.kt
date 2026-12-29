package com.zama.edit.export

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.zama.edit.model.Clip
import com.zama.edit.model.Project
import com.zama.edit.model.TextLayer
import com.zama.edit.model.Transitions
import java.io.File

/**
 * Exports a project with Media3 Transformer (MediaCodec based, no FFmpeg, armv7 friendly).
 *
 * Video clips are stitched in order, each with its own trim, speed and volume; an optional
 * music track is mixed as a looping second sequence at its own volume. Text layers are burned
 * in: each clip is cut at the text layer boundaries into segments, and a segment carries the
 * overlays that are visible during it, so text appears and disappears where the user put it.
 */
class VideoExporter(private val context: Context) {

    private var transformer: Transformer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var pollRunnable: Runnable? = null

    fun export(
        project: Project,
        outputFile: File,
        heightPx: Int = 1080,
        onProgress: (Float) -> Unit,
        onResult: (ok: Boolean, message: String?) -> Unit
    ) {
        if (project.clips.isEmpty()) {
            onResult(false, "Koi clip nahi hai")
            return
        }

        val frameWidth = widthForRatio(project.ratio, heightPx)
        val videoItems = mutableListOf<EditedMediaItem>()
        var cursor = 0L
        project.clips.forEach { clip ->
            val clipDur = clip.durationMs.coerceAtLeast(1L)
            val bounds = sortedSetOf(0L, clipDur)
            project.texts.forEach { layer ->
                if (layer.text.isBlank()) return@forEach
                val s = layer.startMs - cursor
                val e = layer.endMs - cursor
                if (s > 0 && s < clipDur) bounds.add(s)
                if (e > 0 && e < clipDur) bounds.add(e)
            }
            val marks = bounds.toList()
            for (i in 0 until marks.size - 1) {
                val a = marks[i]
                val b = marks[i + 1]
                if (b <= a) continue
                val absStart = cursor + a
                val absEnd = cursor + b
                val active = project.texts.filter {
                    it.text.isNotBlank() && it.startMs < absEnd && it.endMs > absStart
                }
                val srcStart = clip.startMs + (a * clip.speed).toLong()
                val srcEnd = clip.startMs + (b * clip.speed).toLong()
                val transitionArgb = if (Transitions.isNone(project)) null else Transitions.colorArgb(project)
                videoItems.add(buildItem(clip, srcStart, srcEnd, active, heightPx, frameWidth, absStart, transitionArgb) { t -> Transitions.alphaAt(project, t) })
            }
            cursor += clipDur
        }

        val sequences = mutableListOf(EditedMediaItemSequence(videoItems))
        project.audio?.let { audio ->
            val audioItem = EditedMediaItem.Builder(MediaItem.fromUri(audio.uri))
                .setRemoveVideo(true)
                .setEffects(Effects(listOf(volumeProcessor(audio.volume)), emptyList()))
                .build()
            sequences.add(EditedMediaItemSequence(listOf(audioItem), true))
        }

        val composition = Composition.Builder(sequences)
            .experimentalSetForceAudioTrack(true)
            .build()

        val t = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    stopPolling()
                    onProgress(1f)
                    onResult(true, outputFile.absolutePath)
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    stopPolling()
                    onResult(false, exportException.message)
                }
            })
            .build()

        transformer = t
        outputFile.parentFile?.mkdirs()
        t.start(composition, outputFile.absolutePath)
        startPolling(t, onProgress)
    }

    private fun buildItem(
        clip: Clip,
        srcStart: Long,
        srcEnd: Long,
        activeTexts: List<TextLayer>,
        heightPx: Int,
        widthPx: Int,
        segmentStartMs: Long,
        transitionArgb: Int? = null,
        transitionAlphaAt: (Long) -> Float = { 0f }
    ): EditedMediaItem {
        val mediaItem = MediaItem.Builder()
            .setUri(clip.uri)
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(srcStart)
                    .setEndPositionMs(srcEnd)
                    .build()
            )
            .build()
        val videoEffects = mutableListOf<Effect>(Presentation.createForHeight(heightPx))
        videoEffects.addAll(Filters.effects(clip.filter))
        val audioProcessors = mutableListOf<AudioProcessor>()
        if (clip.voiceClean) audioProcessors.add(VoiceCleanProcessor())
        if (clip.volume != 1f) audioProcessors.add(volumeProcessor(clip.volume))
        if (clip.speed != 1f) {
            val speed = Effects.createExperimentalSpeedChangingEffect(constantSpeed(clip.speed))
            audioProcessors.add(speed.first)
            videoEffects.add(speed.second)
        }
        if (activeTexts.isNotEmpty()) {
            videoEffects.add(TextBurner.effect(activeTexts, widthPx, heightPx, segmentStartMs))
        }
        if (transitionArgb != null) {
            videoEffects.add(TransitionBurner.effect(transitionArgb, widthPx, heightPx, segmentStartMs, transitionAlphaAt))
        }
        return EditedMediaItem.Builder(mediaItem)
            .setEffects(Effects(audioProcessors, videoEffects))
            .build()
    }

    private fun widthForRatio(ratio: String, heightPx: Int): Int = when (ratio) {
        "1:1" -> heightPx
        "4:5" -> heightPx * 4 / 5
        "16:9" -> heightPx * 16 / 9
        else -> heightPx * 9 / 16
    }

    private fun volumeProcessor(volume: Float): AudioProcessor {
        val mixer = ChannelMixingAudioProcessor()
        val v = volume.coerceIn(0f, 2f)
        mixer.putChannelMixingMatrix(ChannelMixingMatrix.create(1, 1).scaleBy(v))
        mixer.putChannelMixingMatrix(ChannelMixingMatrix.create(2, 2).scaleBy(v))
        return mixer
    }

    private fun constantSpeed(speed: Float): SpeedProvider = object : SpeedProvider {
        override fun getSpeed(timeUs: Long): Float = speed
        override fun getNextSpeedChangeTimeUs(timeUs: Long): Long = C.TIME_UNSET
    }

    private fun startPolling(t: Transformer, onProgress: (Float) -> Unit) {
        val holder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                val state = t.getProgress(holder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress(holder.progress / 100f)
                }
                handler.postDelayed(this, 300)
            }
        }
        pollRunnable = runnable
        handler.postDelayed(runnable, 300)
    }

    private fun stopPolling() {
        pollRunnable?.let { handler.removeCallbacks(it) }
        pollRunnable = null
    }

    fun cancel() {
        stopPolling()
        transformer?.cancel()
        transformer = null
    }
}
