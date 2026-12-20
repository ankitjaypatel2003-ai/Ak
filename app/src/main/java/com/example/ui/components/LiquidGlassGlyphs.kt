package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.cos
import kotlin.math.sin

/**
 * Complete unified iOS 26 inspired Liquid Glass icon family.
 * Every glyph is drawn in a normalized 24x24 optical coordinate space
 * with consistent rounded geometry, dual-layer frosted fill, and specular rim stroke.
 */
enum class LiquidGlassGlyph {
    HOME,
    AI_CHAT,
    VOICE_ASSISTANT,
    MICROPHONE,
    STOP,
    CAMERA,
    GALLERY,
    IMAGE_GENERATOR,
    VIDEO_GENERATOR,
    MUSIC,
    FILES,
    INTERNET_SEARCH,
    SETTINGS,
    PROFILE,
    NOTIFICATIONS,
    HISTORY,
    MODEL_SELECTOR,
    LOCAL_AI,
    ONLINE_AI,
    PRIVACY,
    SECURITY,
    BLUETOOTH,
    WIFI,
    BATTERY,
    DOWNLOAD,
    UPLOAD,
    SEND,
    ATTACHMENTS,

    // Supporting navigation & utility glyphs in the same family
    BACK,
    VOLUME_UP,
    VOLUME_OFF,
    COPY,
    PLAY,
    MAP,
    PHONE,
    ALARM,
    CALENDAR,
    TASKS,
    MEMORY,
    KEY,
    EYE,
    EYE_OFF,
    CHECK,
    CHECKBOX,
    CHECKBOX_EMPTY,
    CLOSE,
    DELETE,
    ADD,
    ARROW_UP,
    ARROW_DOWN,
    EXTERNAL,
    REFRESH,
    WARNING,
    INFO,
    BOLT,
    HUB,
    TRANSLATE,
    TIPS,
    TUNE,
    EDIT_NOTE,
    SUN,
    TIMER,
    SEARCH,
    SHARE,
    WABI_CHAT,
    APPS
}

internal fun DrawScope.drawLiquidGlassGlyph(
    glyph: LiquidGlassGlyph,
    fillBrush: Brush,
    strokeBrush: Brush,
    specularColor: Color,
    shadowColor: Color,
    unit: Float,
    strokePx: Float
) {
    val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val thinStroke = Stroke(width = strokePx * 0.82f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Subtle lower refraction shadow for 3D depth inside the glass lens
    translate(left = 0f, top = unit * 0.85f) {
        drawGlyphGeometry(glyph, fillBrush = null, strokeBrush = Brush.linearGradient(listOf(shadowColor, shadowColor)), stroke = stroke, thinStroke = thinStroke, unit = unit, isShadow = true)
    }

    // Main translucent frosted body + luminous cyan/blue/violet rim stroke
    drawGlyphGeometry(glyph, fillBrush = fillBrush, strokeBrush = strokeBrush, stroke = stroke, thinStroke = thinStroke, unit = unit, isShadow = false)

    // Tiny glossy upper specular glint dot for crystalline liquid feel
    drawCircle(
        color = specularColor.copy(alpha = 0.72f),
        radius = unit * 0.62f,
        center = Offset(unit * 8.2f, unit * 5.8f)
    )
}

private fun DrawScope.drawGlyphGeometry(
    glyph: LiquidGlassGlyph,
    fillBrush: Brush?,
    strokeBrush: Brush,
    stroke: Stroke,
    thinStroke: Stroke,
    unit: Float,
    isShadow: Boolean
) {
    fun p(x: Float, y: Float) = Offset(x * unit, y * unit)
    fun fillPath(path: Path) {
        if (!isShadow && fillBrush != null) drawPath(path, brush = fillBrush)
        drawPath(path, brush = strokeBrush, style = stroke)
    }
    fun fillRect(x: Float, y: Float, w: Float, h: Float, r: Float) {
        val tl = p(x, y)
        val sz = Size(w * unit, h * unit)
        val cr = CornerRadius(r * unit, r * unit)
        if (!isShadow && fillBrush != null) drawRoundRect(brush = fillBrush, topLeft = tl, size = sz, cornerRadius = cr)
        drawRoundRect(brush = strokeBrush, topLeft = tl, size = sz, cornerRadius = cr, style = stroke)
    }
    fun fillCircle(cx: Float, cy: Float, r: Float) {
        if (!isShadow && fillBrush != null) drawCircle(brush = fillBrush, radius = r * unit, center = p(cx, cy))
        drawCircle(brush = strokeBrush, radius = r * unit, center = p(cx, cy), style = stroke)
    }
    fun line(x1: Float, y1: Float, x2: Float, y2: Float, thin: Boolean = false) {
        drawLine(
            brush = strokeBrush,
            start = p(x1, y1),
            end = p(x2, y2),
            strokeWidth = if (thin) thinStroke.width else stroke.width,
            cap = StrokeCap.Round
        )
    }

    when (glyph) {
        LiquidGlassGlyph.HOME -> {
            val house = Path().apply {
                moveTo(3.5f * unit, 11.2f * unit)
                lineTo(12f * unit, 4f * unit)
                lineTo(20.5f * unit, 11.2f * unit)
                lineTo(18.5f * unit, 11.2f * unit)
                lineTo(18.5f * unit, 19.5f * unit)
                lineTo(5.5f * unit, 19.5f * unit)
                lineTo(5.5f * unit, 11.2f * unit)
                close()
            }
            fillPath(house)
            fillRect(10f, 14f, 4f, 5.5f, 1.2f)
        }

        LiquidGlassGlyph.AI_CHAT, LiquidGlassGlyph.WABI_CHAT -> {
            val bubble = Path().apply {
                moveTo(4f * unit, 6.8f * unit)
                quadraticTo(4f * unit, 4f * unit, 6.8f * unit, 4f * unit)
                lineTo(17.2f * unit, 4f * unit)
                quadraticTo(20f * unit, 4f * unit, 20f * unit, 6.8f * unit)
                lineTo(20f * unit, 14.2f * unit)
                quadraticTo(20f * unit, 17f * unit, 17.2f * unit, 17f * unit)
                lineTo(10.5f * unit, 17f * unit)
                lineTo(6.2f * unit, 20.5f * unit)
                lineTo(6.2f * unit, 17f * unit)
                quadraticTo(4f * unit, 16.8f * unit, 4f * unit, 14.2f * unit)
                close()
            }
            fillPath(bubble)
            if (glyph == LiquidGlassGlyph.AI_CHAT) {
                drawSparkleStar(12f, 10.5f, 3.0f, unit, strokeBrush, if (isShadow) null else fillBrush, thinStroke)
            } else {
                line(8.2f, 9.2f, 15.8f, 9.2f, thin = true)
                line(8.2f, 12.6f, 13.4f, 12.6f, thin = true)
            }
        }

        LiquidGlassGlyph.VOICE_ASSISTANT -> {
            line(4.5f, 12f, 4.5f, 12f)
            line(8f, 7.5f, 8f, 16.5f)
            line(12f, 4.2f, 12f, 19.8f)
            line(16f, 7.8f, 16f, 16.2f)
            line(19.5f, 10.2f, 19.5f, 13.8f)
        }

        LiquidGlassGlyph.MICROPHONE -> {
            fillRect(8.8f, 3.5f, 6.4f, 10.2f, 3.2f)
            drawArc(
                brush = strokeBrush,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = p(5.6f, 8.6f),
                size = Size(12.8f * unit, 8.8f * unit),
                style = stroke
            )
            line(12f, 17.5f, 12f, 20.5f)
            line(8.8f, 20.5f, 15.2f, 20.5f)
        }

        LiquidGlassGlyph.STOP -> fillRect(6.5f, 6.5f, 11f, 11f, 2.8f)

        LiquidGlassGlyph.CAMERA -> {
            fillRect(3.2f, 7.2f, 17.6f, 12.2f, 3.2f)
            val topBump = Path().apply {
                moveTo(8f * unit, 7.2f * unit)
                lineTo(9.4f * unit, 4.8f * unit)
                lineTo(14.6f * unit, 4.8f * unit)
                lineTo(16f * unit, 7.2f * unit)
            }
            fillPath(topBump)
            fillCircle(12f, 13.3f, 3.4f)
        }

        LiquidGlassGlyph.GALLERY -> {
            fillRect(3.6f, 4.4f, 16.8f, 15.2f, 3.0f)
            fillCircle(8.4f, 9.0f, 1.5f)
            val mtn = Path().apply {
                moveTo(5.2f * unit, 16.8f * unit)
                lineTo(9.8f * unit, 12.2f * unit)
                lineTo(13.2f * unit, 15.2f * unit)
                lineTo(16.0f * unit, 11.4f * unit)
                lineTo(19.0f * unit, 16.8f * unit)
            }
            drawPath(mtn, brush = strokeBrush, style = thinStroke)
        }

        LiquidGlassGlyph.IMAGE_GENERATOR -> {
            drawSparkleStar(10.5f, 12.5f, 6.8f, unit, strokeBrush, if (isShadow) null else fillBrush, stroke)
            drawSparkleStar(18.0f, 6.2f, 3.1f, unit, strokeBrush, if (isShadow) null else fillBrush, thinStroke)
            drawSparkleStar(18.2f, 17.4f, 2.2f, unit, strokeBrush, null, thinStroke)
        }

        LiquidGlassGlyph.VIDEO_GENERATOR -> {
            fillRect(3.2f, 6.4f, 12.8f, 11.2f, 2.6f)
            val lens = Path().apply {
                moveTo(16.2f * unit, 9.6f * unit)
                lineTo(20.8f * unit, 7.2f * unit)
                lineTo(20.8f * unit, 16.8f * unit)
                lineTo(16.2f * unit, 14.4f * unit)
                close()
            }
            fillPath(lens)
            val tri = Path().apply {
                moveTo(8.2f * unit, 9.5f * unit)
                lineTo(12.2f * unit, 12f * unit)
                lineTo(8.2f * unit, 14.5f * unit)
                close()
            }
            drawPath(tri, brush = strokeBrush, style = thinStroke)
        }

        LiquidGlassGlyph.MUSIC -> {
            fillCircle(7.4f, 17.5f, 2.6f)
            fillCircle(17.2f, 15.5f, 2.6f)
            val stem = Path().apply {
                moveTo(10f * unit, 17.5f * unit)
                lineTo(10f * unit, 6.2f * unit)
                lineTo(19.8f * unit, 4.2f * unit)
                lineTo(19.8f * unit, 15.5f * unit)
            }
            drawPath(stem, brush = strokeBrush, style = stroke)
            line(10f, 9.8f, 19.8f, 7.8f, thin = true)
        }

        LiquidGlassGlyph.FILES -> {
            val folder = Path().apply {
                moveTo(3.4f * unit, 7.2f * unit)
                quadraticTo(3.4f * unit, 5f * unit, 5.6f * unit, 5f * unit)
                lineTo(9.4f * unit, 5f * unit)
                lineTo(11.4f * unit, 7.6f * unit)
                lineTo(18.4f * unit, 7.6f * unit)
                quadraticTo(20.6f * unit, 7.6f * unit, 20.6f * unit, 9.8f * unit)
                lineTo(20.6f * unit, 17.2f * unit)
                quadraticTo(20.6f * unit, 19.4f * unit, 18.4f * unit, 19.4f * unit)
                lineTo(5.6f * unit, 19.4f * unit)
                quadraticTo(3.4f * unit, 19.4f * unit, 3.4f * unit, 17.2f * unit)
                close()
            }
            fillPath(folder)
            line(7.4f, 12.6f, 16.6f, 12.6f, thin = true)
        }

        LiquidGlassGlyph.INTERNET_SEARCH -> {
            fillCircle(12f, 12f, 8.2f)
            drawOval(
                brush = strokeBrush,
                topLeft = p(8.2f, 3.8f),
                size = Size(7.6f * unit, 16.4f * unit),
                style = thinStroke
            )
            line(4.1f, 9.8f, 19.9f, 9.8f, thin = true)
            line(4.1f, 14.2f, 19.9f, 14.2f, thin = true)
        }

        LiquidGlassGlyph.SETTINGS -> {
            fillCircle(12f, 12f, 6.2f)
            fillCircle(12f, 12f, 2.5f)
            for (i in 0 until 8) {
                val rad = Math.toRadians((i * 45).toDouble())
                val x1 = 12f + (6.4f * cos(rad)).toFloat()
                val y1 = 12f + (6.4f * sin(rad)).toFloat()
                val x2 = 12f + (8.9f * cos(rad)).toFloat()
                val y2 = 12f + (8.9f * sin(rad)).toFloat()
                line(x1, y1, x2, y2)
            }
        }

        LiquidGlassGlyph.PROFILE -> {
            fillCircle(12f, 8.2f, 3.6f)
            val body = Path().apply {
                moveTo(4.8f * unit, 19.5f * unit)
                cubicTo(5.2f * unit, 14.4f * unit, 8.4f * unit, 13.4f * unit, 12f * unit, 13.4f * unit)
                cubicTo(15.6f * unit, 13.4f * unit, 18.8f * unit, 14.4f * unit, 19.2f * unit, 19.5f * unit)
            }
            fillPath(body)
        }

        LiquidGlassGlyph.NOTIFICATIONS -> {
            val bell = Path().apply {
                moveTo(6.2f * unit, 16.4f * unit)
                lineTo(6.2f * unit, 10.6f * unit)
                cubicTo(6.2f * unit, 6.4f * unit, 8.8f * unit, 4.2f * unit, 12f * unit, 4.2f * unit)
                cubicTo(15.2f * unit, 4.2f * unit, 17.8f * unit, 6.4f * unit, 17.8f * unit, 10.6f * unit)
                lineTo(17.8f * unit, 16.4f * unit)
                lineTo(20f * unit, 17.8f * unit)
                lineTo(4f * unit, 17.8f * unit)
                close()
            }
            fillPath(bell)
            drawArc(
                brush = strokeBrush,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = p(9.6f, 17.2f),
                size = Size(4.8f * unit, 3.6f * unit),
                style = thinStroke
            )
        }

        LiquidGlassGlyph.HISTORY -> {
            drawArc(
                brush = strokeBrush,
                startAngle = -140f,
                sweepAngle = 300f,
                useCenter = false,
                topLeft = p(4.2f, 4.2f),
                size = Size(15.6f * unit, 15.6f * unit),
                style = stroke
            )
            line(4.2f, 4.8f, 4.2f, 9.2f)
            line(4.2f, 9.2f, 8.6f, 9.2f)
            line(12f, 8.2f, 12f, 12.2f)
            line(12f, 12.2f, 15.2f, 14f)
        }

        LiquidGlassGlyph.MODEL_SELECTOR -> {
            val l1 = Path().apply {
                moveTo(12f * unit, 4.2f * unit)
                lineTo(20.2f * unit, 8.4f * unit)
                lineTo(12f * unit, 12.6f * unit)
                lineTo(3.8f * unit, 8.4f * unit)
                close()
            }
            fillPath(l1)
            val l2 = Path().apply {
                moveTo(3.8f * unit, 12.4f * unit)
                lineTo(12f * unit, 16.4f * unit)
                lineTo(20.2f * unit, 12.4f * unit)
            }
            drawPath(l2, brush = strokeBrush, style = thinStroke)
            val l3 = Path().apply {
                moveTo(3.8f * unit, 16.2f * unit)
                lineTo(12f * unit, 20.2f * unit)
                lineTo(20.2f * unit, 16.2f * unit)
            }
            drawPath(l3, brush = strokeBrush, style = thinStroke)
        }

        LiquidGlassGlyph.LOCAL_AI -> {
            fillRect(6.5f, 6.5f, 11f, 11f, 2.2f)
            fillRect(9.8f, 9.8f, 4.4f, 4.4f, 1f)
            for (o in listOf(9.2f, 12f, 14.8f)) {
                line(o, 3.6f, o, 6.2f, thin = true)
                line(o, 17.8f, o, 20.4f, thin = true)
                line(3.6f, o, 6.2f, o, thin = true)
                line(17.8f, o, 20.4f, o, thin = true)
            }
        }

        LiquidGlassGlyph.ONLINE_AI -> {
            val cloud = Path().apply {
                moveTo(6.8f * unit, 18f * unit)
                cubicTo(3.8f * unit, 18f * unit, 3.4f * unit, 13.2f * unit, 6.5f * unit, 12.6f * unit)
                cubicTo(6.8f * unit, 7.6f * unit, 13.8f * unit, 6.6f * unit, 15.8f * unit, 10.6f * unit)
                cubicTo(19.8f * unit, 10.6f * unit, 20.8f * unit, 18f * unit, 17.2f * unit, 18f * unit)
                close()
            }
            fillPath(cloud)
            drawSparkleStar(11.8f, 13.4f, 2.4f, unit, strokeBrush, null, thinStroke)
        }

        LiquidGlassGlyph.PRIVACY -> {
            fillRect(5.2f, 10.6f, 13.6f, 9.4f, 2.8f)
            drawArc(
                brush = strokeBrush,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = p(8.0f, 4.2f),
                size = Size(8.0f * unit, 12.8f * unit),
                style = stroke
            )
            fillCircle(12f, 15.1f, 1.4f)
        }

        LiquidGlassGlyph.SECURITY -> {
            val shield = Path().apply {
                moveTo(12f * unit, 3.5f * unit)
                lineTo(19.2f * unit, 6.4f * unit)
                lineTo(19.2f * unit, 11.8f * unit)
                cubicTo(19.2f * unit, 16.4f * unit, 16f * unit, 19.2f * unit, 12f * unit, 20.8f * unit)
                cubicTo(8f * unit, 19.2f * unit, 4.8f * unit, 16.4f * unit, 4.8f * unit, 11.8f * unit)
                lineTo(4.8f * unit, 6.4f * unit)
                close()
            }
            fillPath(shield)
            val tick = Path().apply {
                moveTo(8.8f * unit, 12.2f * unit)
                lineTo(11.1f * unit, 14.5f * unit)
                lineTo(15.6f * unit, 9.8f * unit)
            }
            drawPath(tick, brush = strokeBrush, style = thinStroke)
        }

        LiquidGlassGlyph.BLUETOOTH -> {
            val bt = Path().apply {
                moveTo(7.2f * unit, 8.2f * unit)
                lineTo(16.8f * unit, 16.2f * unit)
                lineTo(12f * unit, 20.2f * unit)
                lineTo(12f * unit, 3.8f * unit)
                lineTo(16.8f * unit, 7.8f * unit)
                lineTo(7.2f * unit, 15.8f * unit)
            }
            drawPath(bt, brush = strokeBrush, style = stroke)
        }

        LiquidGlassGlyph.WIFI -> {
            drawArc(strokeBrush, 225f, 90f, false, p(2.4f, 5.2f), Size(19.2f * unit, 19.2f * unit), style = stroke)
            drawArc(strokeBrush, 225f, 90f, false, p(5.6f, 8.6f), Size(12.8f * unit, 12.8f * unit), style = stroke)
            drawArc(strokeBrush, 225f, 90f, false, p(8.8f, 12.0f), Size(6.4f * unit, 6.4f * unit), style = thinStroke)
            fillCircle(12f, 18.4f, 1.3f)
        }

        LiquidGlassGlyph.BATTERY -> {
            fillRect(3.2f, 7.4f, 15.8f, 9.2f, 2.2f)
            line(20.6f, 10.4f, 20.6f, 13.6f)
            fillRect(5.6f, 9.6f, 9.6f, 4.8f, 1.0f)
        }

        LiquidGlassGlyph.DOWNLOAD -> {
            line(12f, 4.2f, 12f, 15.2f)
            line(7.4f, 11.2f, 12f, 15.6f)
            line(16.6f, 11.2f, 12f, 15.6f)
            val tray = Path().apply {
                moveTo(4.2f * unit, 16.4f * unit)
                lineTo(4.2f * unit, 19.4f * unit)
                lineTo(19.8f * unit, 19.4f * unit)
                lineTo(19.8f * unit, 16.4f * unit)
            }
            drawPath(tray, brush = strokeBrush, style = stroke)
        }

        LiquidGlassGlyph.UPLOAD -> {
            line(12f, 15.6f, 12f, 4.6f)
            line(7.4f, 8.8f, 12f, 4.4f)
            line(16.6f, 8.8f, 12f, 4.4f)
            val tray = Path().apply {
                moveTo(4.2f * unit, 16.4f * unit)
                lineTo(4.2f * unit, 19.4f * unit)
                lineTo(19.8f * unit, 19.4f * unit)
                lineTo(19.8f * unit, 16.4f * unit)
            }
            drawPath(tray, brush = strokeBrush, style = stroke)
        }

        LiquidGlassGlyph.SEND -> {
            val plane = Path().apply {
                moveTo(3.8f * unit, 11.4f * unit)
                lineTo(20.2f * unit, 4.4f * unit)
                lineTo(13.2f * unit, 20.2f * unit)
                lineTo(10.6f * unit, 13.6f * unit)
                close()
            }
            fillPath(plane)
            line(10.6f, 13.6f, 20.2f, 4.4f, thin = true)
        }

        LiquidGlassGlyph.ATTACHMENTS -> {
            val clip = Path().apply {
                moveTo(15.6f * unit, 7.6f * unit)
                lineTo(8.8f * unit, 14.4f * unit)
                cubicTo(7.4f * unit, 15.8f * unit, 9.6f * unit, 18.0f * unit, 11.0f * unit, 16.6f * unit)
                lineTo(17.8f * unit, 9.8f * unit)
                cubicTo(20.2f * unit, 7.4f * unit, 16.4f * unit, 3.6f * unit, 14.0f * unit, 6.0f * unit)
                lineTo(6.4f * unit, 13.6f * unit)
                cubicTo(3.4f * unit, 16.6f * unit, 7.8f * unit, 21.0f * unit, 10.8f * unit, 18.0f * unit)
                lineTo(16.8f * unit, 12.0f * unit)
            }
            drawPath(clip, brush = strokeBrush, style = stroke)
        }

        LiquidGlassGlyph.BACK -> {
            line(19.2f, 12f, 5.2f, 12f)
            line(10.8f, 6.2f, 5.0f, 12f)
            line(10.8f, 17.8f, 5.0f, 12f)
        }

        LiquidGlassGlyph.VOLUME_UP -> {
            val sp = Path().apply {
                moveTo(4f * unit, 9.4f * unit)
                lineTo(8.2f * unit, 9.4f * unit)
                lineTo(13.2f * unit, 5.2f * unit)
                lineTo(13.2f * unit, 18.8f * unit)
                lineTo(8.2f * unit, 14.6f * unit)
                lineTo(4f * unit, 14.6f * unit)
                close()
            }
            fillPath(sp)
            drawArc(strokeBrush, -45f, 90f, false, p(12.2f, 8.2f), Size(5.6f * unit, 7.6f * unit), style = thinStroke)
            drawArc(strokeBrush, -45f, 90f, false, p(14.6f, 5.6f), Size(6.6f * unit, 12.8f * unit), style = thinStroke)
        }

        LiquidGlassGlyph.VOLUME_OFF -> {
            val sp = Path().apply {
                moveTo(4f * unit, 9.4f * unit)
                lineTo(8.2f * unit, 9.4f * unit)
                lineTo(13.2f * unit, 5.2f * unit)
                lineTo(13.2f * unit, 18.8f * unit)
                lineTo(8.2f * unit, 14.6f * unit)
                lineTo(4f * unit, 14.6f * unit)
                close()
            }
            fillPath(sp)
            line(16.2f, 9.4f, 20.4f, 14.6f)
            line(20.4f, 9.4f, 16.2f, 14.6f)
        }

        LiquidGlassGlyph.COPY -> {
            fillRect(8.4f, 8.4f, 11f, 11.4f, 2.2f)
            val back = Path().apply {
                moveTo(15.2f * unit, 8.4f * unit)
                lineTo(15.2f * unit, 5.4f * unit)
                lineTo(5.2f * unit, 5.4f * unit)
                lineTo(5.2f * unit, 15.8f * unit)
                lineTo(8.4f * unit, 15.8f * unit)
            }
            drawPath(back, brush = strokeBrush, style = thinStroke)
        }

        LiquidGlassGlyph.PLAY -> {
            val tri = Path().apply {
                moveTo(7.2f * unit, 5.2f * unit)
                lineTo(19.2f * unit, 12f * unit)
                lineTo(7.2f * unit, 18.8f * unit)
                close()
            }
            fillPath(tri)
        }

        LiquidGlassGlyph.MAP -> {
            val pin = Path().apply {
                moveTo(12f * unit, 20.6f * unit)
                cubicTo(7.6f * unit, 15.6f * unit, 5.6f * unit, 12.6f * unit, 5.6f * unit, 9.8f * unit)
                cubicTo(5.6f * unit, 6.2f * unit, 8.5f * unit, 3.6f * unit, 12f * unit, 3.6f * unit)
                cubicTo(15.5f * unit, 3.6f * unit, 18.4f * unit, 6.2f * unit, 18.4f * unit, 9.8f * unit)
                cubicTo(18.4f * unit, 12.6f * unit, 16.4f * unit, 15.6f * unit, 12f * unit, 20.6f * unit)
                close()
            }
            fillPath(pin)
            fillCircle(12f, 9.6f, 2.5f)
        }

        LiquidGlassGlyph.PHONE -> {
            val phone = Path().apply {
                moveTo(6.2f * unit, 4.4f * unit)
                lineTo(9.8f * unit, 4.4f * unit)
                lineTo(11.0f * unit, 8.6f * unit)
                lineTo(8.6f * unit, 10.6f * unit)
                cubicTo(10.0f * unit, 13.0f * unit, 11.4f * unit, 14.4f * unit, 13.6f * unit, 15.6f * unit)
                lineTo(15.6f * unit, 13.2f * unit)
                lineTo(19.6f * unit, 14.4f * unit)
                lineTo(19.6f * unit, 18.2f * unit)
                cubicTo(19.6f * unit, 20.2f * unit, 17.6f * unit, 20.6f * unit, 15.2f * unit, 20.0f * unit)
                cubicTo(9.4f * unit, 18.4f * unit, 5.6f * unit, 14.6f * unit, 4.0f * unit, 8.8f * unit)
                cubicTo(3.4f * unit, 6.4f * unit, 4.0f * unit, 4.4f * unit, 6.2f * unit, 4.4f * unit)
                close()
            }
            fillPath(phone)
        }

        LiquidGlassGlyph.ALARM -> {
            fillCircle(12f, 12.8f, 7.2f)
            line(12f, 8.8f, 12f, 12.8f, thin = true)
            line(12f, 12.8f, 15.2f, 14.2f, thin = true)
            line(4.4f, 6.4f, 7.2f, 4.0f)
            line(19.6f, 6.4f, 16.8f, 4.0f)
        }

        LiquidGlassGlyph.CALENDAR -> {
            fillRect(3.8f, 6.0f, 16.4f, 14.0f, 2.8f)
            line(4.0f, 10.6f, 20.0f, 10.6f, thin = true)
            line(8.4f, 3.8f, 8.4f, 7.2f)
            line(15.6f, 3.8f, 15.6f, 7.2f)
            fillCircle(9.0f, 14.8f, 1.0f)
            fillCircle(14.8f, 14.8f, 1.0f)
        }

        LiquidGlassGlyph.TASKS -> {
            fillCircle(12f, 12f, 8.2f)
            val tick = Path().apply {
                moveTo(8.2f * unit, 12.2f * unit)
                lineTo(10.8f * unit, 14.8f * unit)
                lineTo(16.0f * unit, 9.4f * unit)
            }
            drawPath(tick, brush = strokeBrush, style = stroke)
        }

        LiquidGlassGlyph.MEMORY -> {
            fillCircle(9.2f, 9.2f, 3.2f)
            fillCircle(14.8f, 9.2f, 3.2f)
            fillCircle(9.2f, 14.6f, 3.0f)
            fillCircle(14.8f, 14.6f, 3.0f)
            line(12f, 6.0f, 12f, 18.2f, thin = true)
        }

        LiquidGlassGlyph.KEY -> {
            fillCircle(8.4f, 12.0f, 4.2f)
            line(12.6f, 12.0f, 20.4f, 12.0f)
            line(17.4f, 12.0f, 17.4f, 15.6f)
            line(20.2f, 12.0f, 20.2f, 14.8f)
        }

        LiquidGlassGlyph.EYE -> {
            val eye = Path().apply {
                moveTo(2.8f * unit, 12f * unit)
                cubicTo(6.2f * unit, 6.4f * unit, 17.8f * unit, 6.4f * unit, 21.2f * unit, 12f * unit)
                cubicTo(17.8f * unit, 17.6f * unit, 6.2f * unit, 17.6f * unit, 2.8f * unit, 12f * unit)
                close()
            }
            fillPath(eye)
            fillCircle(12f, 12f, 2.6f)
        }

        LiquidGlassGlyph.EYE_OFF -> {
            val eye = Path().apply {
                moveTo(2.8f * unit, 12f * unit)
                cubicTo(6.2f * unit, 6.4f * unit, 17.8f * unit, 6.4f * unit, 21.2f * unit, 12f * unit)
                cubicTo(17.8f * unit, 17.6f * unit, 6.2f * unit, 17.6f * unit, 2.8f * unit, 12f * unit)
                close()
            }
            drawPath(eye, brush = strokeBrush, style = thinStroke)
            line(4.4f, 19.6f, 19.6f, 4.4f)
        }

        LiquidGlassGlyph.CHECK -> {
            val tick = Path().apply {
                moveTo(4.8f * unit, 12.4f * unit)
                lineTo(9.8f * unit, 17.4f * unit)
                lineTo(19.4f * unit, 7.2f * unit)
            }
            drawPath(tick, brush = strokeBrush, style = stroke)
        }

        LiquidGlassGlyph.CHECKBOX -> {
            fillRect(4.4f, 4.4f, 15.2f, 15.2f, 3.6f)
            val tick = Path().apply {
                moveTo(8.2f * unit, 12.2f * unit)
                lineTo(10.8f * unit, 14.8f * unit)
                lineTo(16.0f * unit, 9.2f * unit)
            }
            drawPath(tick, brush = strokeBrush, style = thinStroke)
        }

        LiquidGlassGlyph.CHECKBOX_EMPTY -> fillRect(4.4f, 4.4f, 15.2f, 15.2f, 3.6f)

        LiquidGlassGlyph.CLOSE -> {
            line(6.2f, 6.2f, 17.8f, 17.8f)
            line(17.8f, 6.2f, 6.2f, 17.8f)
        }

        LiquidGlassGlyph.DELETE -> {
            line(4.8f, 7.0f, 19.2f, 7.0f)
            line(9.2f, 4.4f, 14.8f, 4.4f)
            fillRect(6.6f, 7.2f, 10.8f, 12.8f, 2.2f)
            line(10.2f, 10.6f, 10.2f, 16.6f, thin = true)
            line(13.8f, 10.6f, 13.8f, 16.6f, thin = true)
        }

        LiquidGlassGlyph.ADD -> {
            line(12f, 5.2f, 12f, 18.8f)
            line(5.2f, 12f, 18.8f, 12f)
        }

        LiquidGlassGlyph.ARROW_UP -> {
            line(12f, 19f, 12f, 5.6f)
            line(6.8f, 10.8f, 12f, 5.4f)
            line(17.2f, 10.8f, 12f, 5.4f)
        }

        LiquidGlassGlyph.ARROW_DOWN -> {
            line(12f, 5f, 12f, 18.4f)
            line(6.8f, 13.2f, 12f, 18.6f)
            line(17.2f, 13.2f, 12f, 18.6f)
        }

        LiquidGlassGlyph.EXTERNAL -> {
            val box = Path().apply {
                moveTo(11f * unit, 5.2f * unit)
                lineTo(5.6f * unit, 5.2f * unit)
                lineTo(5.6f * unit, 18.4f * unit)
                lineTo(18.8f * unit, 18.4f * unit)
                lineTo(18.8f * unit, 13f * unit)
            }
            drawPath(box, brush = strokeBrush, style = thinStroke)
            line(12.2f, 11.8f, 19.6f, 4.4f)
            line(14.2f, 4.4f, 19.6f, 4.4f)
            line(19.6f, 4.4f, 19.6f, 9.8f)
        }

        LiquidGlassGlyph.REFRESH -> {
            drawArc(strokeBrush, -40f, 290f, false, p(4.4f, 4.4f), Size(15.2f * unit, 15.2f * unit), style = stroke)
            line(19.2f, 5.4f, 19.2f, 9.8f)
            line(14.8f, 9.8f, 19.2f, 9.8f)
        }

        LiquidGlassGlyph.WARNING -> {
            val tri = Path().apply {
                moveTo(12f * unit, 3.8f * unit)
                lineTo(20.6f * unit, 19.2f * unit)
                lineTo(3.4f * unit, 19.2f * unit)
                close()
            }
            fillPath(tri)
            line(12f, 9.6f, 12f, 13.8f, thin = true)
            fillCircle(12f, 16.4f, 0.8f)
        }

        LiquidGlassGlyph.INFO -> {
            fillCircle(12f, 12f, 8.2f)
            line(12f, 11.2f, 12f, 16.2f, thin = true)
            fillCircle(12f, 7.8f, 0.9f)
        }

        LiquidGlassGlyph.BOLT -> {
            val bolt = Path().apply {
                moveTo(13.2f * unit, 3.2f * unit)
                lineTo(5.6f * unit, 13.2f * unit)
                lineTo(11.6f * unit, 13.2f * unit)
                lineTo(10.6f * unit, 20.8f * unit)
                lineTo(18.4f * unit, 10.6f * unit)
                lineTo(12.4f * unit, 10.6f * unit)
                close()
            }
            fillPath(bolt)
        }

        LiquidGlassGlyph.HUB -> {
            fillCircle(12f, 12f, 2.8f)
            val nodes = listOf(5.8f to 6.4f, 18.2f to 6.4f, 5.8f to 17.6f, 18.2f to 17.6f)
            nodes.forEach { (nx, ny) ->
                line(12f, 12f, nx, ny, thin = true)
                fillCircle(nx, ny, 2.1f)
            }
        }

        LiquidGlassGlyph.TRANSLATE -> {
            line(4.4f, 6.8f, 13.2f, 6.8f)
            line(8.8f, 4.2f, 8.8f, 6.8f)
            drawArc(strokeBrush, 0f, 85f, false, p(5.0f, 6.8f), Size(7.4f * unit, 8.8f * unit), style = thinStroke)
            line(5.8f, 9.8f, 11.8f, 15.8f, thin = true)
            val a = Path().apply {
                moveTo(13.0f * unit, 19.6f * unit)
                lineTo(16.4f * unit, 10.4f * unit)
                lineTo(19.8f * unit, 19.6f * unit)
            }
            drawPath(a, brush = strokeBrush, style = stroke)
            line(14.3f, 16.4f, 18.5f, 16.4f, thin = true)
        }

        LiquidGlassGlyph.TIPS -> {
            fillCircle(12f, 9.8f, 5.6f)
            line(9.6f, 17.4f, 14.4f, 17.4f)
            line(10.4f, 20.0f, 13.6f, 20.0f)
        }

        LiquidGlassGlyph.TUNE -> {
            line(4.2f, 7.2f, 19.8f, 7.2f, thin = true)
            line(4.2f, 12.0f, 19.8f, 12.0f, thin = true)
            line(4.2f, 16.8f, 19.8f, 16.8f, thin = true)
            fillCircle(9.0f, 7.2f, 2.0f)
            fillCircle(15.4f, 12.0f, 2.0f)
            fillCircle(10.4f, 16.8f, 2.0f)
        }

        LiquidGlassGlyph.EDIT_NOTE -> {
            line(4.2f, 7.2f, 14.2f, 7.2f, thin = true)
            line(4.2f, 11.8f, 11.4f, 11.8f, thin = true)
            line(4.2f, 16.4f, 9.2f, 16.4f, thin = true)
            val pen = Path().apply {
                moveTo(11.6f * unit, 18.8f * unit)
                lineTo(12.8f * unit, 14.4f * unit)
                lineTo(18.6f * unit, 8.6f * unit)
                lineTo(20.6f * unit, 10.6f * unit)
                lineTo(14.8f * unit, 16.4f * unit)
                close()
            }
            fillPath(pen)
        }

        LiquidGlassGlyph.SUN -> {
            fillCircle(12f, 12f, 4.2f)
            for (i in 0 until 8) {
                val rad = Math.toRadians((i * 45).toDouble())
                line(
                    12f + (6.4f * cos(rad)).toFloat(),
                    12f + (6.4f * sin(rad)).toFloat(),
                    12f + (9.0f * cos(rad)).toFloat(),
                    12f + (9.0f * sin(rad)).toFloat(),
                    thin = true
                )
            }
        }

        LiquidGlassGlyph.TIMER -> {
            fillCircle(12f, 13.0f, 7.0f)
            line(9.4f, 3.8f, 14.6f, 3.8f)
            line(12f, 13.0f, 15.2f, 9.8f)
        }

        LiquidGlassGlyph.SEARCH -> {
            fillCircle(10.6f, 10.6f, 6.2f)
            line(15.2f, 15.2f, 20.0f, 20.0f)
        }

        LiquidGlassGlyph.SHARE -> {
            fillCircle(6.2f, 12.0f, 2.5f)
            fillCircle(17.6f, 6.2f, 2.5f)
            fillCircle(17.6f, 17.8f, 2.5f)
            line(8.5f, 10.9f, 15.3f, 7.4f, thin = true)
            line(8.5f, 13.1f, 15.3f, 16.6f, thin = true)
        }

        LiquidGlassGlyph.APPS -> {
            fillRect(4.4f, 4.4f, 6.4f, 6.4f, 2.0f)
            fillRect(13.2f, 4.4f, 6.4f, 6.4f, 2.0f)
            fillRect(4.4f, 13.2f, 6.4f, 6.4f, 2.0f)
            fillRect(13.2f, 13.2f, 6.4f, 6.4f, 2.0f)
        }
    }
}

private fun DrawScope.drawSparkleStar(
    cx: Float,
    cy: Float,
    r: Float,
    unit: Float,
    strokeBrush: Brush,
    fillBrush: Brush?,
    stroke: Stroke
) {
    val star = Path().apply {
        moveTo(cx * unit, (cy - r) * unit)
        quadraticTo(cx * unit, cy * unit, (cx + r) * unit, cy * unit)
        quadraticTo(cx * unit, cy * unit, cx * unit, (cy + r) * unit)
        quadraticTo(cx * unit, cy * unit, (cx - r) * unit, cy * unit)
        quadraticTo(cx * unit, cy * unit, cx * unit, (cy - r) * unit)
        close()
    }
    if (fillBrush != null) drawPath(star, brush = fillBrush)
    drawPath(star, brush = strokeBrush, style = stroke)
}
