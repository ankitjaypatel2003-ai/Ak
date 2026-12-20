package com.example.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import com.example.ai.ReelStoryboard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.OutputStream
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val TAG = "MediaExportManager"

enum class ReelVisualTheme(
    val labelEn: String,
    val labelHi: String,
    val accentHex: String,
    val secondaryHex: String,
    val bgTopHex: String,
    val bgBottomHex: String
) {
    ARC_CYAN("Arc Cyan", "आर्क सियान", "#00E5FF", "#29B6F6", "#08142B", "#051C2C"),
    SOLAR_GOLD("Solar Gold", "सोलर गोल्ड", "#FFD54F", "#FF9800", "#1C1406", "#2A1805"),
    EMERALD("Emerald", "एमराल्ड", "#00F5D4", "#00BFA5", "#041A18", "#052B24"),
    CRIMSON("Stark Red", "स्टार्क रेड", "#FF5E7E", "#FF3D57", "#1F070E", "#2C0A15")
}

enum class ReelMotionStyle(val labelEn: String, val labelHi: String) {
    ZOOM_IN("Zoom In", "ज़ूम इन"),
    ZOOM_OUT("Zoom Out", "ज़ूम आउट"),
    PAN_HORIZONTAL("Pan", "पैन")
}

enum class VideoAspectOption(
    val label: String,
    val width: Int,
    val height: Int
) {
    REEL_9x16("9:16", 540, 960),
    LANDSCAPE_16x9("16:9", 960, 540),
    SQUARE_1x1("1:1", 720, 720)
}

data class VideoEditConfig(
    val theme: ReelVisualTheme = ReelVisualTheme.ARC_CYAN,
    val motionStyle: ReelMotionStyle = ReelMotionStyle.ZOOM_IN,
    val aspect: VideoAspectOption = VideoAspectOption.REEL_9x16,
    val fps: Int = 15,
    val showHudRing: Boolean = true
)

class MediaExportManager(private val context: Context) {

    fun loadBitmapFromUri(uri: Uri, maxEdgePx: Int = 1024): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / sample > maxEdgePx) sample *= 2

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load bitmap from URI: $uri", e)
            null
        }
    }

    suspend fun saveBitmapToGallery(bitmap: Bitmap, titlePrefix: String = "JARVIS_Photo"): Uri? =
        withContext(Dispatchers.IO) {
            val fileName = "${titlePrefix}_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/JARVIS"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext null

            try {
                val out: OutputStream = resolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Cannot open output stream for $uri")
                out.use {
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) {
                        throw IllegalStateException("Bitmap compression failed")
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val ready = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
                    resolver.update(uri, ready, null, null)
                }
                uri
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving bitmap to gallery", e)
                resolver.delete(uri, null, null)
                null
            }
        }

    fun shareImage(uri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share JARVIS Photo").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun shareVideo(uri: Uri, caption: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share JARVIS Video").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun playVideo(uri: Uri): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "video/mp4")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "No video player found for $uri", e)
            false
        }
    }

    /**
     * Renders a playable H.264 MP4 video completely on-device (free, unlimited, offline-capable)
     * supporting single or multi-photo image-to-video montage, custom themes, motion styles,
     * aspect ratios (9:16, 16:9, 1:1), and editable scenes.
     */
    suspend fun exportReelToMp4(
        storyboard: ReelStoryboard,
        sceneBitmaps: List<Bitmap>,
        editConfig: VideoEditConfig = VideoEditConfig(),
        onProgress: (Float) -> Unit
    ): Uri = withContext(Dispatchers.IO) {
        val width = editConfig.aspect.width
        val height = editConfig.aspect.height
        val fps = if (editConfig.fps >= 24) 24 else 15
        val bitRate = if (fps >= 24) 3_200_000 else 2_400_000

        val scenes = storyboard.scenes.ifEmpty {
            error("Storyboard contains no scenes.")
        }
        val totalFrames = scenes.sumOf { (it.durationSec.coerceIn(2, 6)) * fps }
        val tempFile = File(context.cacheDir, "jarvis_reel_${System.currentTimeMillis()}.mp4")

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(
                MediaFormat.KEY_COLOR_FORMAT,
                MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
            )
            setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        val muxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false

        val accentColor = Color.parseColor(editConfig.theme.accentHex)
        val secondaryColor = Color.parseColor(editConfig.theme.secondaryHex)
        val bgTopColor = Color.parseColor(editConfig.theme.bgTopHex)
        val bgBottomColor = Color.parseColor(editConfig.theme.bgBottomHex)

        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = encoder.createInputSurface()
            encoder.start()

            val bufferInfo = MediaCodec.BufferInfo()
            var frameIndex = 0

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) encoder.signalEndOfInputStream()
                while (true) {
                    val outIndex = encoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            check(!muxerStarted) { "Muxer format changed twice" }
                            trackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                        outIndex >= 0 -> {
                            val encoded = encoder.getOutputBuffer(outIndex)
                            if (encoded != null &&
                                (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                                bufferInfo.size > 0 &&
                                muxerStarted
                            ) {
                                encoded.position(bufferInfo.offset)
                                encoded.limit(bufferInfo.offset + bufferInfo.size)
                                bufferInfo.presentationTimeUs =
                                    (frameIndex.toLong() * 1_000_000L) / fps
                                muxer.writeSampleData(trackIndex, encoded, bufferInfo)
                            }
                            encoder.releaseOutputBuffer(outIndex, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                break
                            }
                        }
                    }
                }
            }

            val isLandscape = width > height
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E6F8FF")
                textSize = if (isLandscape) 34f else 40f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = if (isLandscape) 30f else 35f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B5C9DC")
                textSize = if (isLandscape) 20f else 22f
            }
            val smallAccentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = if (isLandscape) 19f else 21f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }

            for ((sIdx, scene) in scenes.withIndex()) {
                val sceneFrames = scene.durationSec.coerceIn(2, 6) * fps
                val activeBitmap = if (sceneBitmaps.isNotEmpty()) {
                    sceneBitmaps[sIdx % sceneBitmaps.size]
                } else null

                for (localF in 0 until sceneFrames) {
                    val sceneT = localF.toFloat() / sceneFrames.coerceAtLeast(1)
                    val globalT = frameIndex.toFloat() / totalFrames.coerceAtLeast(1)

                    val canvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        inputSurface.lockHardwareCanvas()
                    } else {
                        inputSurface.lockCanvas(null)
                    }
                    try {
                        drawReelFrame(
                            canvas = canvas,
                            width = width,
                            height = height,
                            storyboard = storyboard,
                            sceneIndex = sIdx,
                            sceneCaption = scene.caption,
                            sceneDirection = scene.visualDirection,
                            sceneProgress = sceneT,
                            overallProgress = globalT,
                            bgBitmap = activeBitmap,
                            accentColor = accentColor,
                            secondaryColor = secondaryColor,
                            bgTopColor = bgTopColor,
                            bgBottomColor = bgBottomColor,
                            motionStyle = editConfig.motionStyle,
                            showHudRing = editConfig.showHudRing,
                            bgPaint = bgPaint,
                            ringPaint = ringPaint,
                            barPaint = barPaint,
                            badgePaint = badgePaint,
                            titlePaint = titlePaint,
                            bodyPaint = bodyPaint,
                            subPaint = subPaint,
                            smallAccentPaint = smallAccentPaint
                        )
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }

                    frameIndex++
                    drainEncoder(false)
                    if (frameIndex % 3 == 0 || frameIndex == totalFrames) {
                        onProgress(frameIndex.toFloat() / totalFrames)
                    }
                }
            }

            drainEncoder(true)
            inputSurface.release()
        } finally {
            try {
                encoder.stop()
            } catch (_: Exception) { }
            encoder.release()
            try {
                if (muxerStarted) muxer.stop()
            } catch (_: Exception) { }
            muxer.release()
        }

        val finalUri = persistVideoToMediaStore(tempFile)
        tempFile.delete()
        onProgress(1f)
        finalUri
    }

    private fun drawReelFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        storyboard: ReelStoryboard,
        sceneIndex: Int,
        sceneCaption: String,
        sceneDirection: String,
        sceneProgress: Float,
        overallProgress: Float,
        bgBitmap: Bitmap?,
        accentColor: Int,
        secondaryColor: Int,
        bgTopColor: Int,
        bgBottomColor: Int,
        motionStyle: ReelMotionStyle,
        showHudRing: Boolean,
        bgPaint: Paint,
        ringPaint: Paint,
        barPaint: Paint,
        badgePaint: Paint,
        titlePaint: TextPaint,
        bodyPaint: TextPaint,
        subPaint: TextPaint,
        smallAccentPaint: Paint
    ) {
        if (bgBitmap != null) {
            val scale = when (motionStyle) {
                ReelMotionStyle.ZOOM_IN -> 1.04f + sceneProgress * 0.10f
                ReelMotionStyle.ZOOM_OUT -> 1.14f - sceneProgress * 0.10f
                ReelMotionStyle.PAN_HORIZONTAL -> 1.12f
            }
            val bmpRatio = bgBitmap.width.toFloat() / bgBitmap.height.toFloat().coerceAtLeast(1f)
            val canvasRatio = width.toFloat() / height.toFloat()
            val drawW: Float
            val drawH: Float
            if (bmpRatio > canvasRatio) {
                drawH = height * scale
                drawW = drawH * bmpRatio
            } else {
                drawW = width * scale
                drawH = drawW / bmpRatio
            }
            val panShift = if (motionStyle == ReelMotionStyle.PAN_HORIZONTAL) {
                val maxShift = ((drawW - width) * 0.45f).coerceAtLeast(0f)
                (sceneProgress * 2f - 1f) * maxShift
            } else 0f
            val left = (width - drawW) / 2f + panShift
            val top = (height - drawH) / 2f
            canvas.drawBitmap(bgBitmap, null, RectF(left, top, left + drawW, top + drawH), bgPaint)

            bgPaint.shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(
                    Color.argb(180, 4, 9, 20),
                    Color.argb(95, 4, 9, 20),
                    Color.argb(225, 4, 9, 20)
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
            bgPaint.shader = null
        } else {
            bgPaint.shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(bgTopColor, Color.parseColor("#040914"), bgBottomColor),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
            bgPaint.shader = null
        }

        // Optional animated HUD ring
        if (showHudRing && bgBitmap == null) {
            val cx = width / 2f
            val cy = height * 0.41f
            val ringBase = min(width, height) * 0.24f
            val pulseR = ringBase + (sin(overallProgress * Math.PI * 6).toFloat() * 18f)
            bgPaint.shader = RadialGradient(
                cx, cy, pulseR * 1.6f,
                intArrayOf(
                    Color.argb(90, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
                    Color.argb(30, Color.red(secondaryColor), Color.green(secondaryColor), Color.blue(secondaryColor)),
                    Color.TRANSPARENT
                ),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, pulseR * 1.6f, bgPaint)
            bgPaint.shader = null

            ringPaint.color = Color.argb(150, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            val baseAngle = overallProgress * 360f * 2f
            canvas.drawArc(
                cx - ringBase, cy - ringBase, cx + ringBase, cy + ringBase,
                baseAngle, 78f, false, ringPaint
            )
            canvas.drawArc(
                cx - ringBase, cy - ringBase, cx + ringBase, cy + ringBase,
                baseAngle + 180f, 78f, false, ringPaint
            )
            val innerR = ringBase * 0.76f
            ringPaint.color = Color.argb(110, Color.red(secondaryColor), Color.green(secondaryColor), Color.blue(secondaryColor))
            canvas.drawCircle(cx, cy, innerR, ringPaint)

            val orbitRad = Math.toRadians((baseAngle * 1.4f).toDouble())
            canvas.drawCircle(
                cx + (innerR * cos(orbitRad)).toFloat(),
                cy + (innerR * sin(orbitRad)).toFloat(),
                6.5f,
                badgePaint
            )
        }

        // Top progress bar
        barPaint.color = Color.argb(75, 255, 255, 255)
        canvas.drawRoundRect(26f, 28f, width - 26f, 36f, 4f, 4f, barPaint)
        barPaint.color = accentColor
        val fillEnd = 26f + (width - 52f) * overallProgress.coerceIn(0f, 1f)
        canvas.drawRoundRect(26f, 28f, fillEnd, 36f, 4f, 4f, barPaint)

        // Header badge & title
        canvas.drawText(
            "J.A.R.V.I.S  •  SCENE ${sceneIndex + 1}/${storyboard.scenes.size}",
            28f,
            72f,
            smallAccentPaint
        )
        drawWrappedText(
            canvas = canvas,
            text = storyboard.title,
            paint = titlePaint,
            x = 28f,
            y = 92f,
            maxWidth = width - 56
        )

        // Lower animated glass caption card
        val isLandscape = width > height
        val cardTop = if (isLandscape) height * 0.56f else height * 0.63f
        val cardBottom = height - if (isLandscape) 66f else 98f
        val fadeIn = min(1f, sceneProgress * 4f)
        val slideOffset = (1f - fadeIn) * 24f

        barPaint.color = Color.argb(195, 8, 18, 36)
        canvas.drawRoundRect(24f, cardTop + slideOffset, width - 24f, cardBottom + slideOffset, 22f, 22f, barPaint)
        ringPaint.color = Color.argb(120, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        canvas.drawRoundRect(24f, cardTop + slideOffset, width - 24f, cardBottom + slideOffset, 22f, 22f, ringPaint)

        drawWrappedText(
            canvas = canvas,
            text = sceneCaption.ifBlank { storyboard.title },
            paint = bodyPaint,
            x = 44f,
            y = cardTop + 26f + slideOffset,
            maxWidth = width - 88
        )
        if (sceneDirection.isNotBlank()) {
            drawWrappedText(
                canvas = canvas,
                text = sceneDirection,
                paint = subPaint,
                x = 44f,
                y = cardBottom - (if (isLandscape) 56f else 72f) + slideOffset,
                maxWidth = width - 88
            )
        }

        // Subtle scene fade transition at end
        if (sceneProgress > 0.88f) {
            val fadeAlpha = (((sceneProgress - 0.88f) / 0.12f) * 110f).toInt().coerceIn(0, 110)
            barPaint.color = Color.argb(fadeAlpha, 4, 9, 20)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), barPaint)
        }

        val tagsLine = storyboard.hashtags.take(4).joinToString(" ")
        if (tagsLine.isNotBlank()) {
            canvas.drawText(tagsLine, 28f, height - 30f, smallAccentPaint)
        }
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        maxWidth: Int
    ) {
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, maxWidth.coerceAtLeast(100))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun persistVideoToMediaStore(sourceFile: File): Uri {
        val fileName = "JARVIS_Reel_${System.currentTimeMillis()}.mp4"
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Video.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_MOVIES + "/JARVIS"
                )
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Could not create MediaStore video entry.")

        return try {
            val out = resolver.openOutputStream(uri)
                ?: error("Could not open video output stream.")
            out.use { outputStream ->
                FileInputStream(sourceFile).use { inputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val ready = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
                resolver.update(uri, ready, null, null)
            }
            uri
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
    }
}
