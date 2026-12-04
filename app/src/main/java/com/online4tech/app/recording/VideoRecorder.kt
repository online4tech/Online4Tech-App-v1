package com.online4tech.app.recording

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import com.online4tech.app.data.BoxConfig
import com.online4tech.app.data.GrabMode
import com.online4tech.app.network.BoxApiClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class RecQuality(val width: Int, val height: Int, val bitrate: Int, val labelAr: String) {
    P720(1280, 720, 4_000_000, "720p · أسرع"),
    P1080(1920, 1080, 8_000_000, "1080p · أوضح، أبطأ")
}

enum class RecMode(val labelAr: String, val grabMode: GrabMode) {
    VIDEO_MENUS("فيديو + قوائم", GrabMode.FULL),
    MENUS_ONLY("القوائم فقط", GrabMode.OSD),
    VIDEO_ONLY("الفيديو فقط", GrabMode.VIDEO)
}

enum class RecPhase { IDLE, RECORDING, PAUSED }

data class RecUiState(
    val phase: RecPhase = RecPhase.IDLE,
    val frames: Int = 0,
    val encodedBytes: Long = 0,
    val lastGrabMs: Long = 0,
    val error: String? = null,
    val savedName: String? = null,
    val preview: Bitmap? = null,
    val hasPicture: Boolean = false
)

data class SavedVideo(val name: String, val uri: Uri, val size: Long, val date: Long)

/**
 * Records the receiver screen by polling OpenWebif `/grab` and encoding
 * the frames to MP4 with MediaCodec (H.264) + MediaMuxer.
 * Video only — no audio in v2.0.
 */
class VideoRecorder(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(RecUiState())
    val state: StateFlow<RecUiState> = _state

    private var grabJob: Job? = null
    private var encodeJob: Job? = null
    private var cfg: BoxConfig? = null
    private var quality: RecQuality = RecQuality.P720
    private var mode: RecMode = RecMode.VIDEO_ONLY
    private var watermark: Boolean = false

    @Volatile
    private var latestBitmap: Bitmap? = null
    private var consecutiveFailures = 0
    private var frameIndex = 0L
    private var encodedBytes = 0L

    private var codec: MediaCodec? = null
    private var muxer: MediaMuxer? = null
    private var muxerTrack = -1
    private var muxerStarted = false
    private var outputPfd: ParcelFileDescriptor? = null
    private var outputFile: File? = null
    private var outputUri: Uri? = null
    private var savedName: String? = null

    private val textPaint = Paint().apply {
        color = Color.parseColor("#F5C518")
        textSize = 30f
        isFakeBoldText = true
        isAntiAlias = true
    }

    fun startPreview(cfg: BoxConfig, quality: RecQuality, mode: RecMode, watermark: Boolean) {
        this.cfg = cfg
        this.quality = quality
        this.mode = mode
        this.watermark = watermark
        if (grabJob?.isActive == true) return
        consecutiveFailures = 0
        grabJob = scope.launch { grabLoop() }
    }

    fun updateSettings(quality: RecQuality, mode: RecMode, watermark: Boolean) {
        this.quality = quality
        this.mode = mode
        this.watermark = watermark
    }

    fun startRecording(): Boolean {
        if (_state.value.phase == RecPhase.RECORDING) return true
        val c = cfg ?: return false
        return try {
            setupEncoder(c)
            frameIndex = 0L
            encodedBytes = 0L
            _state.value = _state.value.copy(phase = RecPhase.RECORDING, frames = 0, encodedBytes = 0, error = null, savedName = null)
            if (encodeJob?.isActive != true) {
                encodeJob = scope.launch { encodeLoop() }
            }
            true
        } catch (e: Exception) {
            _state.value = _state.value.copy(error = "تعذر بدء التسجيل: ${e.message}")
            teardownEncoder()
            false
        }
    }

    fun pauseRecording() {
        if (_state.value.phase == RecPhase.RECORDING) {
            _state.value = _state.value.copy(phase = RecPhase.PAUSED)
        }
    }

    fun resumeRecording() {
        if (_state.value.phase == RecPhase.PAUSED) {
            _state.value = _state.value.copy(phase = RecPhase.RECORDING)
        }
    }

    /** Stops recording, finalizes the MP4 and returns the saved file name (or null). */
    suspend fun stopRecording(): String? = withContext(Dispatchers.IO) {
        if (_state.value.phase == RecPhase.IDLE) return@withContext savedName
        try {
            codec?.signalEndOfInputStream()
        } catch (_: Exception) {
        }
        drainEncoder(endOfStream = true)
        teardownEncoder()
        val name = savedName
        if (outputFile != null && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            outputFile?.let { f ->
                MediaScannerConnection.scanFile(context, arrayOf(f.absolutePath), arrayOf("video/mp4"), null)
            }
        }
        _state.value = _state.value.copy(phase = RecPhase.IDLE, savedName = name)
        name
    }

    fun release() {
        grabJob?.cancel()
        encodeJob?.cancel()
        try { codec?.signalEndOfInputStream() } catch (_: Exception) {}
        teardownEncoder()
        latestBitmap?.recycle()
        latestBitmap = null
        scope.cancel()
    }

    // ---------- grabbing ----------

    private suspend fun grabLoop() {
        while (scope.isActive) {
            val c = cfg ?: break
            val t0 = System.currentTimeMillis()
            try {
                val bytes = BoxApiClient.grabScreenshot(c, mode.grabMode)
                val grabMs = System.currentTimeMillis() - t0
                if (bytes != null && bytes.size > 100) {
                    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (decoded != null) {
                        val scaled = scaleTo(decoded, quality.width, quality.height)
                        if (scaled !== decoded) decoded.recycle()
                        val old = latestBitmap
                        latestBitmap = scaled
                        old?.recycle()
                        consecutiveFailures = 0
                        val st = _state.value
                        _state.value = st.copy(lastGrabMs = grabMs, hasPicture = true, error = null)
                        maybeUpdatePreview(scaled)
                    } else {
                        onGrabFailure()
                    }
                } else {
                    onGrabFailure()
                }
            } catch (_: Exception) {
                onGrabFailure()
            }
            delay(120)
        }
    }

    private fun onGrabFailure() {
        consecutiveFailures++
        if (consecutiveFailures >= 5 && _state.value.error == null) {
            _state.value = _state.value.copy(
                error = "لا توجد صورة من الرسيفر بعد. هل OpenWebif يعمل عليه؟",
                hasPicture = false
            )
        }
    }

    private var lastPreviewAt = 0L

    private fun maybeUpdatePreview(frame: Bitmap) {
        val now = System.currentTimeMillis()
        if (now - lastPreviewAt < 250) return
        lastPreviewAt = now
        val small = scaleTo(frame, 640, 360)
        _state.value = _state.value.copy(preview = small)
    }

    private fun scaleTo(src: Bitmap, w: Int, h: Int): Bitmap {
        if (src.width == w && src.height == h) return src
        return Bitmap.createScaledBitmap(src, w, h, true)
    }

    // ---------- encoding ----------

    private fun setupEncoder(cfg: BoxConfig) {
        val name = "VideoRec_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".mp4"
        savedName = name
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, quality.width, quality.height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, quality.bitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, 25)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
        }
        val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        enc.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val surface = enc.createInputSurface()
        enc.start()

        val (mux, pfd, file, uri) = createMuxer(name)
        muxer = mux
        outputPfd = pfd
        outputFile = file
        outputUri = uri
        codec = enc
        inputSurface = surface
    }

    private var inputSurface: android.view.Surface? = null

    private fun createMuxer(name: String): Quadruple<MediaMuxer, ParcelFileDescriptor?, File?, Uri?> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Online4Tech")
            }
            val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("تعذر إنشاء ملف الفيديو")
            val pfd = context.contentResolver.openFileDescriptor(uri, "w")
                ?: throw IllegalStateException("تعذر فتح ملف الفيديو")
            Quadruple(MediaMuxer(pfd.fileDescriptor, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4), pfd, null, uri)
        } else {
            val dir = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "Online4Tech")
            } else {
                File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "Online4Tech")
            }
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, name)
            Quadruple(MediaMuxer(file.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4), null, file, null)
        }
    }

    private suspend fun encodeLoop() {
        while (scope.isActive) {
            if (_state.value.phase == RecPhase.RECORDING) {
                val frame = latestBitmap
                if (frame != null && !frame.isRecycled) {
                    drawFrame(frame)
                    frameIndex++
                    val st = _state.value
                    _state.value = st.copy(frames = frameIndex.toInt(), encodedBytes = encodedBytes)
                }
                drainEncoder(endOfStream = false)
            }
            delay(40) // 25 fps cadence; duplicates the last frame when the grab is slow
        }
    }

    private fun drawFrame(frame: Bitmap) {
        val surface = inputSurface ?: return
        try {
            val canvas: Canvas = surface.lockCanvas(null)
            try {
                canvas.drawBitmap(frame, null, Rect(0, 0, quality.width, quality.height), null)
                if (watermark) {
                    canvas.drawText(
                        "Online4Tech",
                        quality.width - 220f,
                        quality.height - 24f,
                        textPaint
                    )
                }
            } finally {
                surface.unlockCanvasAndPost(canvas)
            }
        } catch (_: Exception) {
            // surface not ready — skip this frame
        }
    }

    private fun drainEncoder(endOfStream: Boolean) {
        val enc = codec ?: return
        val mux = muxer ?: return
        val info = MediaCodec.BufferInfo()
        while (true) {
            val idx = try {
                enc.dequeueOutputBuffer(info, if (endOfStream) 10_000 else 0)
            } catch (_: Exception) {
                return
            }
            when {
                idx == MediaCodec.INFO_TRY_AGAIN_LATER -> return
                idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!muxerStarted) {
                        muxerTrack = mux.addTrack(enc.outputFormat)
                        mux.start()
                        muxerStarted = true
                    }
                }
                idx >= 0 -> {
                    val buf = enc.getOutputBuffer(idx)
                    if (buf != null && info.size > 0 && muxerStarted && muxerTrack >= 0) {
                        info.presentationTimeUs = frameIndex * 40_000L
                        mux.writeSampleData(muxerTrack, buf, info)
                        encodedBytes += info.size
                    }
                    enc.releaseOutputBuffer(idx, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                }
            }
            if (!endOfStream) return
        }
    }

    private fun teardownEncoder() {
        try { codec?.stop() } catch (_: Exception) {}
        try { codec?.release() } catch (_: Exception) {}
        codec = null
        try { inputSurface?.release() } catch (_: Exception) {}
        inputSurface = null
        if (muxerStarted) {
            try { muxer?.stop() } catch (_: Exception) {}
        }
        try { muxer?.release() } catch (_: Exception) {}
        muxer = null
        muxerStarted = false
        muxerTrack = -1
        try { outputPfd?.close() } catch (_: Exception) {}
        outputPfd = null
    }

    // ---------- saved videos ----------

    fun listSavedVideos(): List<SavedVideo> {
        val out = mutableListOf<SavedVideo>()
        try {
            val uri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            val projection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.DATE_ADDED
            )
            val sel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                "${MediaStore.Video.Media.RELATIVE_PATH} LIKE ?"
            } else {
                "${MediaStore.Video.Media.DATA} LIKE ?"
            }
            val arg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) "Movies/Online4Tech/%" else "%/Movies/Online4Tech/%"
            context.contentResolver.query(uri, projection, sel, arrayOf(arg), "${MediaStore.Video.Media.DATE_ADDED} DESC")
                ?.use { c ->
                    val idIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                    val nameIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                    val sizeIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                    val dateIdx = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                    while (c.moveToNext()) {
                        val id = c.getLong(idIdx)
                        out.add(
                            SavedVideo(
                                name = c.getString(nameIdx) ?: "VideoRec.mp4",
                                uri = Uri.withAppendedPath(uri, id.toString()),
                                size = c.getLong(sizeIdx),
                                date = c.getLong(dateIdx) * 1000L
                            )
                        )
                    }
                }
        } catch (_: Exception) {
        }
        return out
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
