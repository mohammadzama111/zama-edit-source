package com.zama.edit.ui

import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.zama.edit.export.GalleryPublisher
import com.zama.edit.export.Filters
import com.zama.edit.export.VideoExporter
import com.zama.edit.model.Clip
import com.zama.edit.model.TextLayer
import com.zama.edit.model.Project
import com.zama.edit.model.Transitions
import com.zama.edit.ui.theme.ZamaColors
import java.io.File
import kotlinx.coroutines.delay

private fun durationOf(context: android.content.Context, uri: String): Long = runCatching {
    val r = MediaMetadataRetriever()
    r.setDataSource(context, Uri.parse(uri))
    val d = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
    r.release()
    d
}.getOrDefault(0L)

@Composable
fun EditorScreen(
    project: Project,
    onChange: (Project) -> Unit,
    onBack: () -> Unit,
    exportHeight: Int = 1080
) {
    val context = LocalContext.current
    val exoPlayer = remember { ExoPlayer.Builder(context).build() }
    val history = remember { mutableStateListOf<Project>() }
    val future = remember { mutableStateListOf<Project>() }
    val update: (Project) -> Unit = { next ->
        history.add(project)
        if (history.size > 60) history.removeAt(0)
        future.clear()
        onChange(next)
    }
    DisposableEffect(Unit) { onDispose { exoPlayer.release() } }

    var notice by remember { mutableStateOf<String?>(null) }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris ->
        if (uris.isNotEmpty()) {
            val good = mutableListOf<Clip>()
            var skipped = 0
            uris.forEach { u ->
                val d = durationOf(context, u.toString())
                if (d < 300L) skipped++ else good.add(Clip(uri = u.toString(), sourceDurationMs = d, startMs = 0L, endMs = d))
            }
            if (good.isNotEmpty()) onChange(project.copy(clips = project.clips + good))
            notice = when {
                good.isEmpty() -> "Ye video phone me khul nahi rahi (format support nahi)"
                skipped > 0 -> "$skipped video skip hui - format support nahi"
                else -> null
            }
        }
    }
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            onChange(project.copy(audio = com.zama.edit.model.AudioTrack(uri = uri.toString(), volume = 0.6f)))
        }
    }
    EditorLayout(
        project = project,
        onChange = update,
        canUndo = history.isNotEmpty(),
        canRedo = future.isNotEmpty(),
        onUndo = {
            if (history.isNotEmpty()) {
                future.add(project)
                onChange(history.removeAt(history.size - 1))
            }
        },
        onRedo = {
            if (future.isNotEmpty()) {
                history.add(project)
                onChange(future.removeAt(future.size - 1))
            }
        },
        onBack = onBack,
        player = exoPlayer,
        exportHeight = exportHeight,
        onImportRequest = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
        onAudioRequest = { audioPicker.launch(arrayOf("audio/*")) },
        preview = { modifier ->
            AndroidView(
                factory = { ctx ->
                    android.view.TextureView(ctx).also { tv ->
                        exoPlayer.setVideoTextureView(tv)
                    }
                },
                modifier = modifier
            )
        }
    )
}

@Composable
fun EditorLayout(
    project: Project,
    onChange: (Project) -> Unit,
    onBack: () -> Unit,
    exportHeight: Int = 1080,
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    initialTextPanelOpen: Boolean = false,
    initialTextId: String? = null,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    player: ExoPlayer? = null,
    onImportRequest: () -> Unit = {},
    onAudioRequest: () -> Unit = {},
    preview: @Composable (Modifier) -> Unit
) {
    val context = LocalContext.current
    var selectedId by remember { mutableStateOf(project.clips.firstOrNull()?.id) }
    LaunchedEffect(project.clips) {
        val current = selectedId
        if (current == null || project.clips.none { it.id == current }) {
            selectedId = project.clips.firstOrNull()?.id
        }
    }
    val selected = project.clips.firstOrNull { it.id == selectedId }
    var playing by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var exportMsg by remember { mutableStateOf<String?>(null) }
    var exportFile by remember { mutableStateOf<File?>(null) }
    var sharedUri by remember { mutableStateOf<Uri?>(null) }
    val startLayer = project.texts.firstOrNull { it.id == initialTextId }
    var showTextPanel by remember { mutableStateOf(initialTextPanelOpen && startLayer != null) }
    var draftText by remember { mutableStateOf(startLayer?.text ?: "") }
    var draftColor by remember { mutableStateOf(0xFFFFFFFF.toInt()) }
    var draftSize by remember { mutableStateOf(startLayer?.sizeSp ?: 28f) }
    var draftFont by remember { mutableStateOf(startLayer?.font ?: "sans-serif") }
    var draftX by remember { mutableStateOf(startLayer?.x ?: 0.5f) }
    var draftY by remember { mutableStateOf(startLayer?.y ?: 0.5f) }
    var draftRotation by remember { mutableStateOf(startLayer?.rotation ?: 0f) }
    var draftAnimation by remember { mutableStateOf(startLayer?.animation ?: "none") }
    var draftExit by remember { mutableStateOf(startLayer?.exitAnimation ?: "none") }
    var selectedTextId by remember { mutableStateOf<String?>(initialTextId) }
    var editingTextId by remember { mutableStateOf<String?>(initialTextId) }
    var previewTimeMs by remember { mutableStateOf(0L) }
    var showSpeedPanel by remember { mutableStateOf(false) }
    var showTransitionPanel by remember { mutableStateOf(false) }
    var showFilterPanel by remember { mutableStateOf(false) }
    var showAudioPanel by remember { mutableStateOf(false) }
    var playheadMs by remember { mutableStateOf(0L) }
    var zoom by remember { mutableStateOf(0.028f) }

    LaunchedEffect(selected?.id) {
        val clip = selected ?: return@LaunchedEffect
        player?.let { p ->
            p.setMediaItem(MediaItem.fromUri(clip.uri))
            p.prepare()
            p.seekTo(clip.startMs)
            p.playWhenReady = playing
        }
    }

    // the trim handles move the preview with them, without re-preparing the player
    LaunchedEffect(selected?.startMs) {
        val clip = selected ?: return@LaunchedEffect
        player?.seekTo(clip.startMs)
    }

    LaunchedEffect(playing) {
        player?.playWhenReady = playing
    }

    // the selected clip's colour preset, applied to the preview by the player itself
    LaunchedEffect(selected?.id, selected?.filter) {
        player?.setVideoEffects(Filters.effects(selected?.filter ?: Filters.NONE))
    }

    // play the whole timeline: when a clip ends, move on to the next one instead of stopping
    LaunchedEffect(selected?.endMs, playing) {
        while (playing) {
            val clip = selected
            val pos = player?.currentPosition ?: 0L
            if (clip != null && pos >= clip.endMs) {
                val index = project.clips.indexOfFirst { it.id == clip.id }
                val next = project.clips.getOrNull(index + 1)
                if (next != null) {
                    selectedId = next.id
                } else {
                    player?.pause()
                    player?.seekTo(clip.startMs)
                    playing = false
                }
            }
            delay(80)
        }
    }

    LaunchedEffect(playheadMs, selected?.id, playing) {
        val clip = selected ?: return@LaunchedEffect
        if (!playing) {
            val clipStart = projectStartOf(project, clip)
            val local = ((playheadMs - clipStart) * clip.speed).toLong().coerceIn(clip.startMs, clip.endMs)
            player?.seekTo(local)
        }
        previewTimeMs = playheadMs
    }

    // frame clock: while playing, the playhead follows the player so the preview animates
    LaunchedEffect(playing, selected?.id) {
        while (playing) {
            val clip = selected
            if (clip != null) {
                playheadMs = projectStartOf(project, clip) + (player?.currentPosition ?: 0L)
            }
            delay(40)
        }
    }

    FeatureScaffold(
        title = project.name,
        onBack = onBack,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = canUndo) { onUndo() }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Rounded.Undo,
                        contentDescription = "Undo",
                        tint = if (canUndo) ZamaColors.Ink else ZamaColors.Muted.copy(alpha = 0.45f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = canRedo) { onRedo() }
                        .padding(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Rounded.Redo,
                        contentDescription = "Redo",
                        tint = if (canRedo) ZamaColors.Ink else ZamaColors.Muted.copy(alpha = 0.45f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (exporting || project.clips.isEmpty()) ZamaColors.PageAlt else ZamaColors.Accent)
                        .clickable(enabled = !exporting && project.clips.isNotEmpty()) {
                            exporting = true
                            progress = 0f
                            exportMsg = null
                            val out = File(context.getExternalFilesDir("exports"), "zama_" + System.currentTimeMillis() + ".mp4")
                            VideoExporter(context).export(
                                project = project,
                                outputFile = out,
                                heightPx = exportHeight,
                                onProgress = { progress = it },
                                onResult = { ok, message ->
                                    exporting = false
                                    if (ok) {
                                        exportFile = out
                                        val published = GalleryPublisher.publish(context, out)
                                        sharedUri = published
                                        exportMsg = if (published != null)
                                            "Save ho gaya - Gallery me Movies/" + GalleryPublisher.FOLDER
                                        else
                                            "Save ho gaya: " + out.name
                                    } else {
                                        exportMsg = "Fail: " + (message ?: "unknown")
                                    }
                                }
                            )
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        if (exporting) "${(progress * 100).toInt()}%" else "Export",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (exporting || project.clips.isEmpty()) ZamaColors.Muted else ZamaColors.AccentInk,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
            MediaCard(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Column(modifier = Modifier.fillMaxSize().padding(bottom = 14.dp)) {
                    Box(
                        modifier = Modifier.fillMaxWidth().weight(1f).background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected != null) {
                            preview(Modifier.fillMaxSize())
                            TextLayerPreview(
                                project = project,
                                timeMs = playheadMs,
                                onTransform = { id, dx, dy, zoom, rot ->
                                    onChange(
                                        project.copy(
                                            texts = project.texts.map { layer ->
                                                if (layer.id != id) layer
                                                else layer.copy(
                                                    x = (layer.x + dx).coerceIn(0.02f, 0.98f),
                                                    y = (layer.y + dy).coerceIn(0.02f, 0.98f),
                                                    sizeSp = (layer.sizeSp * zoom).coerceIn(10f, 80f),
                                                    rotation = (layer.rotation + rot).coerceIn(-180f, 180f)
                                                )
                                            }
                                        )
                                    )
                                },
                                onMove = { id, dx, dy ->
                                    onChange(
                                        project.copy(
                                            texts = project.texts.map { layer ->
                                                if (layer.id != id) layer
                                                else layer.copy(
                                                    x = (layer.x + dx).coerceIn(0.02f, 0.98f),
                                                    y = (layer.y + dy).coerceIn(0.02f, 0.98f)
                                                )
                                            }
                                        )
                                    )
                                },
                                onSelect = { id ->
                                    selectedTextId = id
                                    editingTextId = id
                                    val layer = project.texts.firstOrNull { it.id == id }
                                    if (layer != null) {
                                        draftText = layer.text
                                        draftColor = layer.colorArgb
                                        draftSize = layer.sizeSp
                                        draftFont = layer.font
                                        draftX = layer.x
                                        draftY = layer.y
                                        draftRotation = layer.rotation
                                draftAnimation = layer.animation
                                        showTextPanel = true
                                        showSpeedPanel = false
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                            val washAlpha = Transitions.alphaAt(project, playheadMs)
                            if (washAlpha > 0f) {
                                Box(
                                    Modifier
                                        .fillMaxSize()
                                        .background(Color(Transitions.colorArgb(project)).copy(alpha = washAlpha))
                                )
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = ZamaColors.PanelMuted, modifier = Modifier.size(40.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("Video import karo", style = MaterialTheme.typography.bodyMedium, color = ZamaColors.PanelMuted)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(formatMs(selected?.startMs ?: 0L), style = MaterialTheme.typography.labelMedium, color = ZamaColors.Accent)
                        Spacer(Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(17.dp))
                                .background(ZamaColors.PanelAlt)
                                .clickable {
                                    playing = !playing

                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play",
                                tint = ZamaColors.PanelText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Text(formatMs(selected?.endMs ?: 0L), style = MaterialTheme.typography.labelMedium, color = ZamaColors.PanelMuted)
                    }

                    TrimRow(
                        clip = selected,
                        onTrim = { newStart, newEnd ->
                            val clip = selected ?: return@TrimRow
                            val s0 = newStart.coerceIn(0L, clip.endMs - 300L)
                            val e0 = newEnd.coerceIn(s0 + 300L, clip.sourceDurationMs)
                            onChange(project.copy(clips = project.clips.map { if (it.id == clip.id) it.copy(startMs = s0, endMs = e0) else it }))
                        }
                    )
                    Spacer(Modifier.height(6.dp))
                    ProjectTimeline(
                        project = project,
                        playheadMs = playheadMs,
                        zoom = zoom,
                        selectedId = selectedId,
                        textSelectedId = selectedTextId,
                        onScrub = { ms ->
                            val clamped = ms.coerceIn(0L, project.totalDurationMs)
                            playheadMs = clamped
                            val hit = clipAt(project, clamped)
                            if (hit != null && hit.id != selectedId) selectedId = hit.id
                        },
                        onZoom = { z -> zoom = z.coerceIn(0.02f, 0.5f) },
                        onSelect = { id -> selectedId = id },
                        onTextSelect = { id ->
                            selectedTextId = id
                            val layer = project.texts.firstOrNull { it.id == id }
                            if (layer != null) {
                                editingTextId = layer.id
                                draftText = layer.text
                                draftColor = layer.colorArgb
                                draftSize = layer.sizeSp
                                draftFont = layer.font
                                draftX = layer.x
                                draftY = layer.y
                                draftRotation = layer.rotation
                                draftAnimation = layer.animation
                                draftExit = layer.exitAnimation
                                showTextPanel = true
                                showSpeedPanel = false
                            }
                        },
                        onTextMove = { id, deltaMs ->
                            onChange(
                                project.copy(
                                    texts = project.texts.map { layer ->
                                        if (layer.id != id) layer
                                        else {
                                            val dur = (layer.endMs - layer.startMs).coerceAtLeast(300L)
                                            val maxStart = (project.totalDurationMs - dur).coerceAtLeast(0L)
                                            val newStart = (layer.startMs + deltaMs).coerceIn(0L, maxStart)
                                            layer.copy(startMs = newStart, endMs = newStart + dur)
                                        }
                                    }
                                )
                            )
                        }
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }

            Spacer(Modifier.height(10.dp))

            DarkPanel(modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.height(4.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ToolAction("Import", Icons.Rounded.VideoLibrary) {
                        onImportRequest()
                    }
                    ToolAction("Split", Icons.Rounded.ContentCut) {
                        val clip = selected ?: return@ToolAction
                        val cut = (clip.startMs + (playheadMs - projectStartOf(project, clip)) * clip.speed).toLong()
                        if (cut - clip.startMs > 200 && clip.endMs - cut > 200) {
                            val a = clip.copy(endMs = cut)
                            val b = clip.copy(id = java.util.UUID.randomUUID().toString(), startMs = cut)
                            onChange(project.copy(clips = project.clips.flatMap { if (it.id == clip.id) listOf(a, b) else listOf(it) }))
                        } else {
                            exportMsg = "Playhead ko clip ke beech me le jao, phir Split dabao"
                        }
                    }
                    ToolAction("Speed", Icons.Rounded.PlayArrow) {
                        showSpeedPanel = !showSpeedPanel
                        if (showSpeedPanel) showTextPanel = false
                    }
                    ToolAction("Text", Icons.Rounded.TextFields) {
                        if (showTextPanel) {
                            showTextPanel = false
                        } else {
                            val layer = project.texts.firstOrNull { it.id == selectedTextId }
                            if (layer != null) {
                                editingTextId = layer.id
                                draftText = layer.text
                                draftColor = layer.colorArgb
                                draftSize = layer.sizeSp
                                draftFont = layer.font
                                draftX = layer.x
                                draftY = layer.y
                                draftAnimation = layer.animation
                                draftExit = layer.exitAnimation
                            } else {
                                editingTextId = null
                                draftText = ""
                            }
                            showTextPanel = true
                        }
                    }
                    ToolAction("Music", Icons.Rounded.MusicNote) {
                        if (project.audio == null) {
                            onAudioRequest()
                        } else {
                            showAudioPanel = !showAudioPanel
                            if (showAudioPanel) {
                                showTextPanel = false
                                showSpeedPanel = false
                                showTransitionPanel = false
                                showFilterPanel = false
                            }
                        }
                    }
                    ToolAction("Filter", Icons.Rounded.FilterVintage) {
                        showFilterPanel = !showFilterPanel
                        if (showFilterPanel) {
                            showTextPanel = false
                            showSpeedPanel = false
                            showTransitionPanel = false
                        }
                    }
                    ToolAction("Transition", Icons.Rounded.AutoAwesome) {
                        showTransitionPanel = !showTransitionPanel
                        if (showTransitionPanel) {
                            showTextPanel = false
                            showSpeedPanel = false
                            showFilterPanel = false
                        }
                    }
                    ToolAction("Delete", Icons.Rounded.Delete) {
                        val clip = selected ?: return@ToolAction
                        val list = project.clips.filterNot { it.id == clip.id }
                        onChange(project.copy(clips = list))
                        selectedId = list.firstOrNull()?.id
                    }
                }
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(26.dp)
                            .height(46.dp)
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, ZamaColors.Panel)))
                    )
                }
                if (showAudioPanel && project.audio != null) {
                    Spacer(Modifier.height(10.dp))
                    AudioPanel(
                        volume = project.audio!!.volume,
                        onVolume = { value -> onChange(project.copy(audio = project.audio?.copy(volume = value))) },
                        onChangeTrack = {
                            showAudioPanel = false
                            onAudioRequest()
                        },
                        onRemove = {
                            showAudioPanel = false
                            onChange(project.copy(audio = null))
                        }
                    )
                }
                if (showFilterPanel) {
                    Spacer(Modifier.height(10.dp))
                    FilterPanel(
                        filter = selected?.filter ?: Filters.NONE,
                        onFilter = { value ->
                            val clip = selected ?: return@FilterPanel
                            onChange(project.copy(clips = project.clips.map { if (it.id == clip.id) it.copy(filter = value) else it }))
                        }
                    )
                }
                if (showSpeedPanel) {
                    Spacer(Modifier.height(10.dp))
                    SpeedPanel(
                        speed = selected?.speed ?: 1f,
                        onSpeed = { value ->
                            val clip = selected ?: return@SpeedPanel
                            onChange(project.copy(clips = project.clips.map { if (it.id == clip.id) it.copy(speed = value) else it }))
                        },
                        volume = selected?.volume ?: 1f,
                        onVolume = { value ->
                            val clip = selected ?: return@SpeedPanel
                            onChange(project.copy(clips = project.clips.map { if (it.id == clip.id) it.copy(volume = value) else it }))
                        }
                    )
                }
                if (showTransitionPanel) {
                    Spacer(Modifier.height(10.dp))
                    TransitionPanel(
                        transition = project.transition,
                        durationMs = project.transitionMs,
                        onTransition = { value -> onChange(project.copy(transition = value)) },
                        onDuration = { value -> onChange(project.copy(transitionMs = value)) }
                    )
                }
                if (showTextPanel) {
                    Spacer(Modifier.height(10.dp))
                    TextPanel(
                        draftText = draftText,
                        onTextChange = { value ->
                            draftText = value
                            val id = editingTextId
                            if (id != null) {
                                onChange(project.copy(texts = project.texts.map { if (it.id == id) it.copy(text = value) else it }))
                            }
                        },
                        draftSize = draftSize,
                        onSizeChange = { draftSize = it },
                        draftColor = draftColor,
                        onColorChange = { draftColor = it },
                        draftFont = draftFont,
                        onFontChange = { draftFont = it },
                        draftX = draftX,
                        draftY = draftY,
                        draftRotation = draftRotation,
                        onRotationChange = { draftRotation = it },
                        draftAnimation = draftAnimation,
                        onAnimationChange = { draftAnimation = it },
                        draftExit = draftExit,
                        onExitChange = { draftExit = it },
                        onPositionChange = { x, y -> draftX = x; draftY = y },
                        editing = editingTextId != null,
                        onApply = {
                            if (draftText.isNotBlank()) {
                                val editing = project.texts.firstOrNull { it.id == editingTextId }
                                if (editing != null) {
                                    val updated = editing.copy(
                                        text = draftText,
                                        colorArgb = draftColor,
                                        sizeSp = draftSize,
                                        font = draftFont,
                                        x = draftX,
                                        y = draftY,
                                        rotation = draftRotation,
                                        animation = draftAnimation,
                                        exitAnimation = draftExit
                                    )
                                    onChange(project.copy(texts = project.texts.map { if (it.id == updated.id) updated else it }))
                                } else {
                                    val start = projectStartOf(project, selected)
                                    val clipDur = selected?.durationMs ?: 3000L
                                    val layer = TextLayer(
                                        text = draftText,
                                        startMs = start,
                                        endMs = start + clipDur.coerceAtMost(3000L),
                                        colorArgb = draftColor,
                                        sizeSp = draftSize,
                                        font = draftFont,
                                        x = draftX,
                                        y = draftY,
                                        rotation = draftRotation,
                                        animation = draftAnimation,
                                        exitAnimation = draftExit
                                    )
                                    onChange(project.copy(texts = project.texts + layer))
                                    selectedTextId = layer.id
                                }
                            }
                        },
                        onDelete = {
                            val id = editingTextId
                            if (id != null) {
                                onChange(project.copy(texts = project.texts.filterNot { it.id == id }))
                                editingTextId = null
                                selectedTextId = null
                                showTextPanel = false
                                draftText = ""
                            }
                        }
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
        }
        exportMsg?.let { msg ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZamaColors.Muted,
                    modifier = Modifier.weight(1f)
                )
                val f = exportFile
                if (f != null) {
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ZamaColors.Accent)
                            .clickable {
                                context.startActivity(GalleryPublisher.shareIntent(context, f, sharedUri))
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Share", style = MaterialTheme.typography.labelMedium, color = ZamaColors.AccentInk, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun clipAt(project: com.zama.edit.model.Project, timeMs: Long): com.zama.edit.model.Clip? {
    var t = 0L
    for (c in project.clips) {
        if (timeMs >= t && timeMs < t + c.durationMs) return c
        t += c.durationMs
    }
    return project.clips.lastOrNull()
}

@Composable
private fun ProjectTimeline(
    project: com.zama.edit.model.Project,
    playheadMs: Long,
    zoom: Float,
    selectedId: String?,
    textSelectedId: String?,
    onScrub: (Long) -> Unit,
    onZoom: (Float) -> Unit,
    onSelect: (String) -> Unit,
    onTextSelect: (String) -> Unit,
    onTextMove: (String, Long) -> Unit
) {
    val textTrackHeight = 18.dp
    val videoTrackHeight = 40.dp
    val audioTrackHeight = 14.dp
    val total = project.totalDurationMs.coerceAtLeast(1L)
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
        Text(
            formatMs(playheadMs) + " / " + formatMs(total) + "  -  " + project.clips.size + " clips  -  pinch to zoom",
            style = MaterialTheme.typography.labelSmall,
            color = ZamaColors.PanelMuted
        )
        Spacer(Modifier.height(4.dp))
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(textTrackHeight + videoTrackHeight + audioTrackHeight + 8.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ZamaColors.Panel)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        if (gestureZoom != 1f) onZoom(zoom * gestureZoom)
                        if (pan.x != 0f) onScrub(playheadMs - (pan.x / zoom).toLong())
                    }
                }
                .pointerInput(project.id, project.clips, project.texts, playheadMs, zoom) {
                    detectTapGestures { offset ->
                        val x = offset.x
                        val y = offset.y
                        val centre = size.width / 2f
                        fun toMs(px: Float): Long = playheadMs + ((px - centre) / zoom).toLong()
                        if (y < textTrackHeight.toPx() + 4f) {
                            val ms = toMs(x)
                            project.texts.firstOrNull { ms >= it.startMs && ms <= it.endMs }?.let { onTextSelect(it.id) }
                        } else {
                            val ms = toMs(x)
                            clipAt(project, ms)?.let { onSelect(it.id) }
                        }
                    }
                }
        ) {
            val centre = maxWidth / 2
            fun xOf(ms: Long) = centre + ((ms - playheadMs) * zoom).dp
            fun wOf(ms: Long) = (ms * zoom).dp

            // text track
            project.texts.forEach { layer ->
                val dur = (layer.endMs - layer.startMs).coerceAtLeast(200L)
                Box(
                    modifier = Modifier
                        .offset(x = xOf(layer.startMs), y = 4.dp)
                        .width(wOf(dur))
                        .height(textTrackHeight - 4.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(if (layer.id == textSelectedId) ZamaColors.TrackText else ZamaColors.TrackText.copy(alpha = 0.45f))
                        .pointerInput(layer.id, playheadMs, zoom) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                onTextMove(layer.id, (drag.x / zoom).toLong())
                            }
                        },
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        layer.text,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            // video clips, laid end to end on project time
            var cursor = 0L
            project.clips.forEach { clip ->
                val dur = clip.durationMs.coerceAtLeast(1L)
                Box(
                    modifier = Modifier
                        .offset(x = xOf(cursor), y = textTrackHeight + 4.dp)
                        .width(wOf(dur))
                        .height(videoTrackHeight)
                        .padding(end = 2.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (clip.id == selectedId) ZamaColors.TrackVideo else ZamaColors.PanelAlt)
                        .border(
                            1.dp,
                            if (clip.id == selectedId) ZamaColors.Accent else ZamaColors.PanelLine,
                            RoundedCornerShape(6.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (clip.speed == 1f) formatMs(dur) else formatMs(dur) + " " + formatSpeed(clip.speed),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (clip.id == selectedId) ZamaColors.AccentInk else ZamaColors.PanelMuted,
                        maxLines = 1
                    )
                }
                cursor += dur
            }

            // audio track
            project.audio?.let {
                Box(
                    modifier = Modifier
                        .offset(x = xOf(0L), y = textTrackHeight + videoTrackHeight + 6.dp)
                        .width(wOf(total))
                        .height(audioTrackHeight)
                        .clip(RoundedCornerShape(5.dp))
                        .background(ZamaColors.TrackAudio.copy(alpha = 0.85f)),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text("  music", style = MaterialTheme.typography.labelSmall, color = Color(0xFF00201B))
                }
            }

            // fixed centre playhead: line plus a cap so it reads at a glance
            Box(
                modifier = Modifier
                    .offset(x = centre - 1.dp)
                    .width(2.dp)
                    .height(textTrackHeight + videoTrackHeight + 8.dp)
                    .background(ZamaColors.Accent)
            )
            Box(
                modifier = Modifier
                    .offset(x = centre - 4.dp, y = 0.dp)
                    .size(width = 8.dp, height = 6.dp)
                    .clip(RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                    .background(ZamaColors.Accent)
            )
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun ToolAction(label: String, icon: ImageVector, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = ZamaColors.PanelText, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelMuted)
    }
}

fun ratioValue(ratio: String): Float = when (ratio) {
    "1:1" -> 1f
    "4:5" -> 4f / 5f
    "16:9" -> 16f / 9f
    else -> 9f / 16f
}

fun formatMs(ms: Long): String {
    val totalSec = ms / 1000
    return String.format("%d:%02d", totalSec / 60, totalSec % 60)
}

private fun projectStartOf(project: com.zama.edit.model.Project, clip: com.zama.edit.model.Clip?): Long {
    var t = 0L
    for (c in project.clips) {
        if (clip != null && c.id == clip.id) return t
        t += c.durationMs
    }
    return t
}

private fun fontFamilyFor(name: String): FontFamily = when (name) {
    "serif" -> FontFamily.Serif
    "monospace" -> FontFamily.Monospace
    "cursive" -> FontFamily.Cursive
    else -> FontFamily.SansSerif
}

@Composable
private fun TextLayerPreview(
    project: com.zama.edit.model.Project,
    timeMs: Long,
    onMove: (String, Float, Float) -> Unit = { _, _, _ -> },
    onTransform: (String, Float, Float, Float, Float) -> Unit = { _, _, _, _, _ -> },
    onSelect: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val active = project.texts.filter { timeMs >= it.startMs && timeMs <= it.endMs && it.text.isNotBlank() }
    if (active.isEmpty()) return
    BoxWithConstraints(modifier) {
        val w = maxWidth
        val h = maxHeight
        active.forEach { layer ->
            val enter = if (layer.animation == "none") 1f else ((timeMs - layer.startMs).toFloat() / 400f).coerceIn(0f, 1f)
            val exit = if (layer.exitAnimation == "none") 1f else ((layer.endMs - timeMs).toFloat() / 400f).coerceIn(0f, 1f)
            val shownSize = if (layer.animation == "pop") layer.sizeSp * (0.6f + 0.4f * enter) else layer.sizeSp
            val slideDy = if (layer.animation == "slide") (1f - enter) * 60f else 0f
            val exitDy = if (layer.exitAnimation == "slide") (1f - exit) * 60f else 0f
            if (enter <= 0f || exit <= 0f) return@forEach
            Text(
                layer.text,
                color = Color(layer.colorArgb).copy(alpha = enter * exit),
                fontSize = shownSize.sp,
                fontFamily = fontFamilyFor(layer.font),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .width(w)
                    .offset(x = w * (layer.x - 0.5f), y = h * layer.y - layer.sizeSp.dp + (slideDy + exitDy).dp)
                    .graphicsLayer(rotationZ = layer.rotation)
                    .pointerInput(layer.id, w, h) {
                        detectTransformGestures { _, pan, zoom, rotationDegrees ->
                            onSelect(layer.id)
                            onTransform(
                                layer.id,
                                pan.x / w.toPx(),
                                pan.y / h.toPx(),
                                zoom,
                                rotationDegrees
                            )
                        }
                    }
            )
        }
    }
}

@Composable
private fun TextTrack(
    project: com.zama.edit.model.Project,
    selectedTextId: String?,
    onSelect: (String) -> Unit,
    onMove: (String, Long) -> Unit
) {
    val total = project.totalDurationMs.coerceAtLeast(1L)
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(20.dp)) {
        val fullWidth = maxWidth
        project.texts.forEach { layer ->
            val startFrac = layer.startMs.toFloat() / total.toFloat()
            val durFrac = ((layer.endMs - layer.startMs).toFloat() / total.toFloat()).coerceIn(0.06f, 1f)
            Box(
                modifier = Modifier
                    .offset(x = fullWidth * startFrac)
                    .width(fullWidth * durFrac)
                    .fillMaxHeight()
                    .padding(end = 2.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (layer.id == selectedTextId) ZamaColors.TrackText else ZamaColors.PanelAlt)
                    .clickable { onSelect(layer.id) }
                    .pointerInput(layer.id, total) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onMove(layer.id, (dragAmount.x / size.width * total).toLong())
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    layer.text.take(14),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (layer.id == selectedTextId) Color.White else ZamaColors.PanelMuted,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TextPanel(
    draftText: String,
    onTextChange: (String) -> Unit,
    draftSize: Float,
    onSizeChange: (Float) -> Unit,
    draftColor: Int,
    onColorChange: (Int) -> Unit,
    draftFont: String,
    onFontChange: (String) -> Unit,
    draftX: Float,
    draftY: Float,
    draftRotation: Float,
    onRotationChange: (Float) -> Unit,
    draftAnimation: String,
    onAnimationChange: (String) -> Unit,
    draftExit: String,
    onExitChange: (String) -> Unit,
    onPositionChange: (Float, Float) -> Unit,
    editing: Boolean,
    onApply: () -> Unit,
    onDelete: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.text.BasicTextField(
                value = draftText,
                onValueChange = onTextChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = ZamaColors.PanelText),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ZamaColors.PanelAlt)
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(ZamaColors.Accent)
                    .clickable { onApply() }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    if (editing) "Update" else "Add",
                    style = MaterialTheme.typography.labelMedium,
                    color = ZamaColors.AccentInk,
                    fontWeight = FontWeight.Bold
                )
            }
            if (editing) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ZamaColors.PanelAlt)
                        .clickable { onDelete() }
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete text", tint = ZamaColors.PanelText, modifier = Modifier.size(16.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Preset", style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelMuted)
            Spacer(Modifier.width(8.dp))
            listOf("Title", "Caption", "Subtitle").forEach { name ->
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(ZamaColors.PanelAlt)
                        .clickable {
                            when (name) {
                                "Title" -> {
                                    onSizeChange(46f); onFontChange("sans-serif-medium")
                                    onColorChange(0xFFFFFFFF.toInt()); onAnimationChange("pop")
                                    onRotationChange(0f)
                                }
                                "Caption" -> {
                                    onSizeChange(28f); onFontChange("serif")
                                    onColorChange(0xFFF5A300.toInt()); onAnimationChange("fade")
                                    onRotationChange(0f)
                                }
                                else -> {
                                    onSizeChange(22f); onFontChange("sans-serif")
                                    onColorChange(0xFFFFFFFF.toInt()); onAnimationChange("slide")
                                    onRotationChange(0f)
                                }
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(name, style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelMuted)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Size", style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelMuted)
            Spacer(Modifier.width(8.dp))
            Slider(
                value = draftSize,
                onValueChange = onSizeChange,
                valueRange = 14f..64f,
                modifier = Modifier.weight(1f)
            )
            Text("${draftSize.toInt()}", style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelText)
        }
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Anim", style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelMuted)
            Spacer(Modifier.width(8.dp))
            listOf("none" to "None", "fade" to "Fade", "slide" to "Slide", "pop" to "Pop").forEach { (key, label) ->
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (key == draftAnimation) ZamaColors.Accent else ZamaColors.PanelAlt)
                        .clickable { onAnimationChange(key) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (key == draftAnimation) ZamaColors.AccentInk else ZamaColors.PanelMuted
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Exit", style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelMuted)
            Spacer(Modifier.width(8.dp))
            listOf("none" to "None", "fade" to "Fade", "slide" to "Slide").forEach { (key, label) ->
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (key == draftExit) ZamaColors.Accent else ZamaColors.PanelAlt)
                        .clickable { onExitChange(key) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (key == draftExit) ZamaColors.AccentInk else ZamaColors.PanelMuted
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Rotate", style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelMuted)
            Spacer(Modifier.width(8.dp))
            Slider(
                value = draftRotation,
                onValueChange = { v -> onRotationChange(((v / 5f).toInt() * 5).toFloat()) },
                valueRange = -180f..180f,
                modifier = Modifier.weight(1f)
            )
            Text("${draftRotation.toInt()}", style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelText)
        }
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            listOf(
                0xFFFFFFFF.toInt(), 0xFFF5A300.toInt(), 0xFF35D0BA.toInt(),
                0xFF4C8DFF.toInt(), 0xFFD92D20.toInt(), 0xFF111111.toInt()
            ).forEach { c ->
                Box(
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(22.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(c))
                        .border(
                            if (c == draftColor) 2.dp else 1.dp,
                            if (c == draftColor) ZamaColors.Accent else ZamaColors.PanelLine,
                            RoundedCornerShape(11.dp)
                        )
                        .clickable { onColorChange(c) }
                )
            }
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .width(150.dp)
                    .horizontalScroll(rememberScrollState())
            ) {
            listOf(
                "sans-serif" to "Sans",
                "sans-serif-condensed" to "Cond",
                "sans-serif-light" to "Light",
                "sans-serif-medium" to "Med",
                "serif" to "Serif",
                "monospace" to "Mono",
                "cursive" to "Hand",
                "casual" to "Casual"
            ).forEach { (key, label) ->
                Box(
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (key == draftFont) ZamaColors.Accent else ZamaColors.PanelAlt)
                        .clickable { onFontChange(key) }
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (key == draftFont) ZamaColors.AccentInk else ZamaColors.PanelMuted
                    )
                }
            }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Position", style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelMuted)
            Spacer(Modifier.width(10.dp))
            Column {
                listOf(0.2f, 0.5f, 0.8f).forEach { y ->
                    Row {
                        listOf(0.2f, 0.5f, 0.8f).forEach { x ->
                            val on = kotlin.math.abs(draftX - x) < 0.01f && kotlin.math.abs(draftY - y) < 0.01f
                            Box(
                                modifier = Modifier
                                    .padding(end = 4.dp, bottom = 4.dp)
                                    .size(16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (on) ZamaColors.Accent else ZamaColors.PanelAlt)
                                    .clickable { onPositionChange(x, y) }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                "Text timeline par drag karke time badlo",
                style = MaterialTheme.typography.labelSmall,
                color = ZamaColors.PanelMuted
            )
        }
    }
}

private fun formatSpeed(speed: Float): String =
    if (speed == speed.toInt().toFloat()) speed.toInt().toString() + "x" else String.format("%.2fx", speed)

@Composable
private fun TrimRow(clip: com.zama.edit.model.Clip?, onTrim: (Long, Long) -> Unit) {
    if (clip == null) return
    val total = clip.sourceDurationMs.coerceAtLeast(1L)
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
        Text(
            "Trim: " + formatMs(clip.startMs) + " - " + formatMs(clip.endMs) + "  (" + formatMs(clip.durationMs) + ")",
            style = MaterialTheme.typography.labelSmall,
            color = ZamaColors.PanelMuted
        )
        Spacer(Modifier.height(4.dp))
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(28.dp)) {
            val w = maxWidth
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .align(Alignment.CenterStart)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ZamaColors.PanelAlt)
            )
            val startFrac = clip.startMs.toFloat() / total.toFloat()
            val endFrac = clip.endMs.toFloat() / total.toFloat()
            Box(
                modifier = Modifier
                    .offset(x = w * startFrac)
                    .width((w * (endFrac - startFrac)).coerceAtLeast(8.dp))
                    .height(12.dp)
                    .align(Alignment.CenterStart)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ZamaColors.TrackVideo.copy(alpha = 0.35f))
            )
            listOf(0, 1).forEach { which ->
                Box(
                    modifier = Modifier
                        .offset(x = (w * (if (which == 0) startFrac else endFrac)) - 9.dp)
                        .size(width = 18.dp, height = 26.dp)
                        .align(Alignment.CenterStart)
                        .clip(RoundedCornerShape(5.dp))
                        .background(ZamaColors.Accent)
                        .pointerInput(clip.id, clip.startMs, clip.endMs, total, w) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val rowPx = w.toPx().coerceAtLeast(1f)
                                val deltaMs = (dragAmount.x / rowPx * total).toLong()
                                if (which == 0) onTrim(clip.startMs + deltaMs, clip.endMs)
                                else onTrim(clip.startMs, clip.endMs + deltaMs)
                            }
                        }
                )
            }
        }
    }
}

@Composable
private fun SpeedPanel(speed: Float, onSpeed: (Float) -> Unit, volume: Float = 1f, onVolume: (Float) -> Unit = {}) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Speed", style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelMuted)
            Spacer(Modifier.width(10.dp))
            listOf(0.25f, 0.5f, 1f, 1.5f, 2f, 3f).forEach { value ->
                val on = kotlin.math.abs(speed - value) < 0.001f
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (on) ZamaColors.Accent else ZamaColors.PanelAlt)
                        .clickable { onSpeed(value) }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        formatSpeed(value),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (on) ZamaColors.AccentInk else ZamaColors.PanelMuted
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(formatSpeed(speed), style = MaterialTheme.typography.labelMedium, color = ZamaColors.PanelText)
        }
        Slider(
            value = speed,
            onValueChange = { v -> onSpeed((v * 20f).toInt() / 20f) },
            valueRange = 0.25f..3f,
            modifier = Modifier.fillMaxWidth()
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Volume", style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelMuted)
            Spacer(Modifier.width(10.dp))
            Slider(
                value = volume,
                onValueChange = { v -> onVolume((v * 20f).toInt() / 20f) },
                valueRange = 0f..2f,
                modifier = Modifier.weight(1f)
            )
            Text("${(volume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelText)
        }
    }
}

@Composable
private fun TransitionPanel(
    transition: String,
    durationMs: Long,
    onTransition: (String) -> Unit,
    onDuration: (Long) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Transition", style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelMuted)
            Spacer(Modifier.width(10.dp))
            listOf(
                Transitions.NONE to "None",
                Transitions.BLACK to "Fade black",
                Transitions.WHITE to "Fade white"
            ).forEach { (key, label) ->
                val on = transition == key
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (on) ZamaColors.Accent else ZamaColors.PanelAlt)
                        .clickable { onTransition(key) }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (on) ZamaColors.AccentInk else ZamaColors.PanelMuted
                    )
                }
            }
        }
        if (transition != Transitions.NONE) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Length", style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelMuted)
                Spacer(Modifier.width(10.dp))
                listOf(300L, 500L, 1000L).forEach { value ->
                    val on = durationMs == value
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (on) ZamaColors.Accent else ZamaColors.PanelAlt)
                            .clickable { onDuration(value) }
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            String.format(java.util.Locale.US, "%.1fs", value / 1000f),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (on) ZamaColors.AccentInk else ZamaColors.PanelMuted
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("Har clip ke beech", style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelMuted)
            }
        }
    }
}

@Composable
private fun FilterPanel(filter: String, onFilter: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Colour", style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelMuted)
            Spacer(Modifier.width(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Filters.OPTIONS.forEach { (key, label) ->
                    val on = filter == key
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (on) ZamaColors.Accent else ZamaColors.PanelAlt)
                            .clickable { onFilter(key) }
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (on) ZamaColors.AccentInk else ZamaColors.PanelMuted
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Filter sirf chuni hui clip par lagta hai - preview me turant dikhta hai",
            style = MaterialTheme.typography.labelSmall,
            color = ZamaColors.PanelMuted
        )
    }
}

@Composable
private fun AudioPanel(
    volume: Float,
    onVolume: (Float) -> Unit,
    onChangeTrack: () -> Unit,
    onRemove: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Music", style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelMuted)
        Spacer(Modifier.width(10.dp))
        Slider(
            value = volume,
            onValueChange = { v -> onVolume((v * 20f).toInt() / 20f) },
            valueRange = 0f..1f,
            modifier = Modifier.weight(1f)
        )
        Text("${(volume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelText)
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(9.dp))
                .background(ZamaColors.PanelAlt)
                .clickable { onChangeTrack() }
                .padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
            Text("Change", style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelText)
        }
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(9.dp))
                .background(ZamaColors.PanelAlt)
                .clickable { onRemove() }
                .padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
            Text("Remove", style = MaterialTheme.typography.labelSmall, color = ZamaColors.PanelText)
        }
    }
}
