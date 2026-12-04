package com.online4tech.app.ui

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.online4tech.app.data.BoxConfig
import com.online4tech.app.recording.RecMode
import com.online4tech.app.recording.RecPhase
import com.online4tech.app.recording.RecQuality
import com.online4tech.app.recording.SavedVideo
import com.online4tech.app.recording.VideoRecorder
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.1f MB", bytes / 1024.0 / 1024.0)
    }
}

@Composable
fun VideoRecScreen(
    config: BoxConfig,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val recorder = remember { VideoRecorder(context) }
    val state by recorder.state.collectAsState()

    var quality by remember { mutableStateOf(RecQuality.P720) }
    var mode by remember { mutableStateOf(RecMode.VIDEO_ONLY) }
    var watermark by remember { mutableStateOf(false) }
    var showGallery by remember { mutableStateOf(false) }
    var savedVideos by remember { mutableStateOf<List<SavedVideo>>(emptyList()) }

    LaunchedEffect(config.ip) {
        recorder.startPreview(config, quality, mode, watermark)
        savedVideos = recorder.listSavedVideos()
    }
    DisposableEffect(Unit) {
        onDispose { recorder.release() }
    }

    val statusText = when (state.phase) {
        RecPhase.IDLE -> if (state.savedName != null) "تم الحفظ: ${state.savedName}" else "جاهز"
        RecPhase.RECORDING -> "يسجّل…"
        RecPhase.PAUSED -> "متوقف مؤقتاً"
    }
    val statusColor = when (state.phase) {
        RecPhase.IDLE -> GreenOk
        RecPhase.RECORDING -> RedRec
        RecPhase.PAUSED -> AccentYellow
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        val landscape = maxWidth > maxHeight
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = p.text)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("VideoRec", color = p.text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text("${config.name} · ${config.ip}", color = p.muted, fontSize = 12.sp)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "الإعدادات", tint = p.text)
                }
            }

            // Status + quality
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier.size(10.dp).clip(CircleShape)
                        .background(statusColor)
                )
                Spacer(Modifier.width(6.dp))
                Text(statusText, color = statusColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(Modifier.weight(1f))
                Text("720p MP4 · 25 fps", color = p.muted, fontSize = 11.sp)
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                RecQuality.values().forEach { q ->
                    val selected = q == quality
                    Button(
                        onClick = { quality = q; recorder.updateSettings(q, mode, watermark) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selected) p.accent else p.card,
                            contentColor = if (selected) Color.Black else p.text
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(q.labelAr, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }

            if (landscape) {
                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PreviewArea(
                        preview = state.preview,
                        hasPicture = state.hasPicture,
                        error = state.error,
                        modifier = Modifier.weight(1.4f)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatsRow(state.frames, state.encodedBytes, state.lastGrabMs)
                        ModeButtons(mode) { mode = it; recorder.updateSettings(quality, it, watermark) }
                        WatermarkRow(watermark) { watermark = it; recorder.updateSettings(quality, mode, it) }
                        SoundNote()
                    }
                }
            } else {
                PreviewArea(
                    preview = state.preview,
                    hasPicture = state.hasPicture,
                    error = state.error,
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                )
                StatsRow(state.frames, state.encodedBytes, state.lastGrabMs)
                ModeButtons(mode) { mode = it; recorder.updateSettings(quality, it, watermark) }
                WatermarkRow(watermark) { watermark = it; recorder.updateSettings(quality, mode, it) }
                SoundNote()
            }

            Spacer(Modifier.weight(1f))

            // Bottom controls: gallery, record, pause
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            ) {
                // Gallery thumbnail with saved count badge
                Box(
                    modifier = Modifier.size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.card2)
                        .border(1.dp, p.border, RoundedCornerShape(12.dp))
                        .clickable {
                            savedVideos = recorder.listSavedVideos()
                            showGallery = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("🎬", fontSize = 24.sp)
                    if (savedVideos.isNotEmpty()) {
                        Box(
                            modifier = Modifier.align(Alignment.TopEnd)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(savedVideos.size.toString(), color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Record / stop button
                val recBg = if (state.phase == RecPhase.RECORDING || state.phase == RecPhase.PAUSED) Color.White else RedRec
                Box(
                    modifier = Modifier.size(76.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(3.dp, Color.White, CircleShape)
                        .clickable {
                            scope.launch {
                                when (state.phase) {
                                    RecPhase.IDLE -> {
                                        if (recorder.startRecording()) {
                                            // started
                                        }
                                    }
                                    RecPhase.RECORDING, RecPhase.PAUSED -> {
                                        val name = recorder.stopRecording()
                                        savedVideos = recorder.listSavedVideos()
                                        if (name != null) {
                                            android.widget.Toast.makeText(
                                                context, "تم حفظ الفيديو: $name", android.widget.Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier.size(58.dp).clip(CircleShape).background(recBg),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.phase == RecPhase.RECORDING || state.phase == RecPhase.PAUSED) {
                            Box(modifier = Modifier.size(22.dp).background(Color.Black, RoundedCornerShape(4.dp)))
                        }
                    }
                }

                // Pause / resume button
                val pauseEnabled = state.phase == RecPhase.RECORDING || state.phase == RecPhase.PAUSED
                Box(
                    modifier = Modifier.size(56.dp)
                        .clip(CircleShape)
                        .background(if (pauseEnabled) p.card2 else p.card)
                        .border(1.dp, p.border, CircleShape)
                        .clickable(enabled = pauseEnabled) {
                            if (state.phase == RecPhase.RECORDING) recorder.pauseRecording()
                            else if (state.phase == RecPhase.PAUSED) recorder.resumeRecording()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.phase == RecPhase.PAUSED) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = "إيقاف مؤقت",
                        tint = if (pauseEnabled) p.text else p.muted
                    )
                }
            }
        }
    }

    if (showGallery) {
        AlertDialog(
            onDismissRequest = { showGallery = false },
            containerColor = p.surface,
            title = { Text("الفيديوهات المحفوظة", color = p.text) },
            text = {
                if (savedVideos.isEmpty()) {
                    Text("لا توجد فيديوهات محفوظة بعد.", color = p.muted)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(savedVideos) { v ->
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(p.card)
                                    .clickable {
                                        showGallery = false
                                        val intent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(v.uri, "video/mp4")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(intent)
                                    }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(v.name, color = p.text, fontSize = 13.sp)
                                    Text(
                                        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(Date(v.date)),
                                        color = p.muted, fontSize = 11.sp
                                    )
                                }
                                Text(formatBytes(v.size), color = p.accent, fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGallery = false }) { Text("إغلاق", color = p.accent) }
            }
        )
    }
}

@Composable
private fun PreviewArea(preview: Bitmap?, hasPicture: Boolean, error: String?, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(p.backgroundDeep)
            .border(1.dp, p.border, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (preview != null && hasPicture) {
            Image(
                bitmap = preview.asImageBitmap(),
                contentDescription = "معاينة الرسيفر",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = error ?: "لا توجد صورة من الرسيفر بعد. هل OpenWebif يعمل عليه؟",
                color = p.muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Composable
private fun StatsRow(frames: Int, bytes: Long, grabMs: Long) {
    val p = LocalPalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        StatBox("Frames", frames.toString(), Modifier.weight(1f))
        StatBox("File size", if (bytes > 0) formatBytes(bytes) else "—", Modifier.weight(1f))
        StatBox("Grab time", if (grabMs > 0) "${grabMs}ms" else "—", Modifier.weight(1f))
    }
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(p.card)
            .padding(10.dp)
    ) {
        Text(label, color = p.muted, fontSize = 11.sp)
        Text(value, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ModeButtons(mode: RecMode, onSelect: (RecMode) -> Unit) {
    val p = LocalPalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        RecMode.values().forEach { m ->
            val selected = m == mode
            Button(
                onClick = { onSelect(m) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selected) p.accent else p.card,
                    contentColor = if (selected) Color.Black else p.text
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(m.labelAr, fontSize = 11.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun WatermarkRow(watermark: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text("علامة Online4Tech على الفيديو", color = p.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(checked = watermark, onCheckedChange = onChange)
    }
}

@Composable
private fun SoundNote() {
    val p = LocalPalette.current
    Text(
        "الصوت: مغلق — التسجيل فيديو فقط في v2.0 (الصوت في تحديث قادم).",
        color = p.muted,
        fontSize = 11.5.sp
    )
}
