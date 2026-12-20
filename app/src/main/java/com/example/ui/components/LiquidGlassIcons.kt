package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanBright
import com.example.ui.theme.ElectricAzure
import com.example.ui.theme.GlassCyanRim
import com.example.ui.theme.GlassElectricBlue
import com.example.ui.theme.GlassFrostedBase
import com.example.ui.theme.GlassIceTint
import com.example.ui.theme.GlassIndigo
import com.example.ui.theme.GlassLavenderTint
import com.example.ui.theme.GlassPurple
import com.example.ui.theme.GlassShadowTint
import com.example.ui.theme.GlassSpecular
import com.example.ui.theme.GlassViolet
import com.example.ui.theme.ListeningEmerald
import com.example.ui.theme.PlasmaBlue

enum class LiquidGlassTone {
    CYAN,
    VIOLET,
    HYBRID,
    EMERALD,
    CORAL,
    ICE
}

/**
 * Battery-efficient, iOS 26 inspired Liquid Glass icon surface.
 * Uses transparent frosted layers, cyan/blue/purple/violet chromatic refraction,
 * glossy top specular arcs, 3D rim lighting, and optional reactive animations.
 */
@Composable
fun LiquidGlassIcon(
    glyph: LiquidGlassGlyph,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    tone: LiquidGlassTone = LiquidGlassTone.HYBRID,
    showLens: Boolean = true,
    isCircle: Boolean = false,
    isSelected: Boolean = false,
    isListening: Boolean = false,
    isProcessing: Boolean = false,
    floating: Boolean = false,
    enabled: Boolean = true,
    pressedScale: Float = 1f
) {
    val palette = when {
        isListening -> Triple(ListeningEmerald, ArcCyan, GlassElectricBlue)
        isProcessing -> Triple(GlassViolet, ArcCyan, GlassPurple)
        tone == LiquidGlassTone.CYAN -> Triple(ArcCyan, GlassElectricBlue, GlassCyanRim)
        tone == LiquidGlassTone.VIOLET -> Triple(GlassViolet, GlassPurple, GlassIndigo)
        tone == LiquidGlassTone.EMERALD -> Triple(ListeningEmerald, ArcCyan, GlassCyanRim)
        tone == LiquidGlassTone.CORAL -> Triple(AlertCoral, GlassPurple, AlertCoral.copy(alpha = 0.85f))
        tone == LiquidGlassTone.ICE -> Triple(GlassIceTint, PlasmaBlue, GlassLavenderTint)
        else -> Triple(ArcCyan, ElectricAzure, GlassViolet)
    }

    val c1 = palette.first
    val c2 = palette.second
    val c3 = palette.third

    val needsAnim = floating || isSelected || isListening || isProcessing
    val infinite = if (needsAnim) rememberInfiniteTransition(label = "lg_anim_${glyph.name}") else null

    val glowPulse = if (infinite != null) {
        infinite.animateFloat(
            initialValue = 0.78f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when {
                        isListening -> 680
                        isProcessing -> 900
                        else -> 2400
                    },
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "lg_glow"
        ).value
    } else 0.86f

    val floatOffsetPx = if (infinite != null && (floating || isListening || isProcessing)) {
        infinite.animateFloat(
            initialValue = -1.6f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(if (isListening) 900 else 2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "lg_float"
        ).value
    } else 0f

    val shimmerShift = if (infinite != null) {
        infinite.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (isProcessing) 1400 else 3600,
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "lg_shimmer"
        ).value
    } else 0.25f

    val alphaFactor = if (enabled) 1f else 0.38f

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = floatOffsetPx * density
                scaleX = pressedScale
                scaleY = pressedScale
                alpha = alphaFactor
            }
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val minDim = minOf(w, h)
            val center = Offset(w / 2f, h / 2f)

            if (showLens) {
                val corner = if (isCircle) minDim * 0.5f else minDim * 0.30f
                val inset = minDim * 0.06f
                val lensSize = Size(w - inset * 2f, h - inset * 2f)
                val lensTL = Offset(inset, inset)
                val cornerR = CornerRadius(corner, corner)

                // 1. Soft outer neon glow (stronger when selected / listening / processing)
                val glowAlpha = when {
                    isListening -> 0.52f * glowPulse
                    isProcessing -> 0.46f * glowPulse
                    isSelected -> 0.40f * glowPulse
                    else -> 0.16f
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            c1.copy(alpha = glowAlpha),
                            c3.copy(alpha = glowAlpha * 0.45f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = minDim * 0.52f
                    ),
                    radius = minDim * 0.52f,
                    center = center
                )

                // 2. Translucent frosted liquid glass body (no solid black/white square!)
                val bodyAlpha = if (isSelected || isListening || isProcessing) 0.30f else 0.18f
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            GlassIceTint.copy(alpha = bodyAlpha * 0.85f),
                            GlassFrostedBase.copy(alpha = bodyAlpha * 1.45f),
                            c3.copy(alpha = bodyAlpha * 0.90f)
                        ),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    ),
                    topLeft = lensTL,
                    size = lensSize,
                    cornerRadius = cornerR
                )

                // 3. Moving internal chromatic glass refraction highlight
                val bandStart = Offset(w * (shimmerShift - 0.35f), 0f)
                val bandEnd = Offset(w * (shimmerShift + 0.35f), h)
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            c1.copy(alpha = if (isSelected || isProcessing || isListening) 0.28f else 0.11f),
                            GlassSpecular.copy(alpha = if (isSelected || isProcessing) 0.22f else 0.10f),
                            c3.copy(alpha = if (isSelected || isProcessing) 0.18f else 0.08f),
                            Color.Transparent
                        ),
                        start = bandStart,
                        end = bandEnd
                    ),
                    topLeft = lensTL,
                    size = lensSize,
                    cornerRadius = cornerR
                )

                // 4. Glossy top curved specular reflection (signature iOS 26 glass cap)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            GlassSpecular.copy(alpha = if (isSelected) 0.36f else 0.24f),
                            Color.Transparent
                        ),
                        startY = inset,
                        endY = h * 0.52f
                    ),
                    topLeft = Offset(inset + minDim * 0.06f, inset + minDim * 0.04f),
                    size = Size(lensSize.width - minDim * 0.12f, lensSize.height * 0.42f),
                    cornerRadius = CornerRadius(corner * 0.85f, corner * 0.85f)
                )

                // 5. 3D glass bevel edge rim (bright cyan/white top-left, violet bottom-right)
                val rimWidth = (minDim * 0.036f).coerceAtLeast(1.1f)
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            GlassSpecular.copy(alpha = if (isSelected) 0.85f else 0.55f),
                            c1.copy(alpha = if (isSelected || isListening) 0.90f else 0.52f),
                            c2.copy(alpha = 0.42f),
                            c3.copy(alpha = if (isSelected || isProcessing) 0.82f else 0.48f)
                        ),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    ),
                    topLeft = lensTL,
                    size = lensSize,
                    cornerRadius = cornerR,
                    style = Stroke(width = rimWidth)
                )
            }

            // 6. Custom-drawn unified Liquid Glass glyph centered inside
            val glyphScale = if (showLens) 0.58f else 0.86f
            val glyphBox = minDim * glyphScale
            val padX = (w - glyphBox) / 2f
            val padY = (h - glyphBox) / 2f
            val unit = glyphBox / 24f
            val strokePx = (glyphBox * 0.088f).coerceIn(1.5f, 4.4f)

            val fillBrush = Brush.linearGradient(
                colors = listOf(
                    c1.copy(alpha = if (isSelected || isListening) 0.42f else 0.24f),
                    c2.copy(alpha = 0.16f),
                    c3.copy(alpha = if (isSelected || isProcessing) 0.36f else 0.20f)
                ),
                start = Offset(padX, padY),
                end = Offset(padX + glyphBox, padY + glyphBox)
            )
            val strokeBrush = Brush.linearGradient(
                colors = listOf(
                    if (isSelected || isListening) GlassSpecular else ArcCyanBright,
                    c1,
                    c2,
                    c3
                ),
                start = Offset(padX, padY),
                end = Offset(padX + glyphBox, padY + glyphBox)
            )

            drawContext.canvas.save()
            drawContext.canvas.translate(padX, padY)
            drawLiquidGlassGlyph(
                glyph = glyph,
                fillBrush = fillBrush,
                strokeBrush = strokeBrush,
                specularColor = GlassSpecular,
                shadowColor = GlassShadowTint.copy(alpha = 0.45f),
                unit = unit,
                strokePx = strokePx
            )
            drawContext.canvas.restore()
        }
    }
}

/**
 * Guaranteed >= 48.dp touch-target Liquid Glass button with spring press compression & ripple.
 */
@Composable
fun LiquidGlassIconButton(
    glyph: LiquidGlassGlyph,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    lensSize: Dp = 40.dp,
    tone: LiquidGlassTone = LiquidGlassTone.HYBRID,
    isCircle: Boolean = false,
    isSelected: Boolean = false,
    isListening: Boolean = false,
    isProcessing: Boolean = false,
    floating: Boolean = false,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
        label = "lg_btn_press"
    )
    val rippleColor = when (tone) {
        LiquidGlassTone.VIOLET -> GlassViolet
        LiquidGlassTone.EMERALD -> ListeningEmerald
        LiquidGlassTone.CORAL -> AlertCoral
        else -> ArcCyan
    }
    val shape = if (isCircle) CircleShape else RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = rippleColor),
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassIcon(
            glyph = glyph,
            contentDescription = contentDescription,
            size = lensSize,
            tone = tone,
            showLens = true,
            isCircle = isCircle,
            isSelected = isSelected,
            isListening = isListening,
            isProcessing = isProcessing,
            floating = floating,
            enabled = enabled,
            pressedScale = scale
        )
    }
}
