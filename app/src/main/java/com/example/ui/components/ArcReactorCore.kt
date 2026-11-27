package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.JarvisCoreState
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.ArcCyanBright
import com.example.ui.theme.ElectricAzure
import com.example.ui.theme.ListeningEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PlasmaBlue
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ArcReactorCore(
    coreState: JarvisCoreState,
    rmsLevel: Float,
    isCompact: Boolean,
    onTapCore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetSize: Dp = if (isCompact) 92.dp else 172.dp
    val orbSize by animateDpAsState(
        targetValue = targetSize,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f),
        label = "arc_orb_size"
    )

    val primaryGlow by animateColorAsState(
        targetValue = when (coreState) {
            JarvisCoreState.STANDBY -> ArcCyan
            JarvisCoreState.LISTENING -> ListeningEmerald
            JarvisCoreState.THINKING -> PlasmaBlue
            JarvisCoreState.SPEAKING -> ArcCyanBright
            JarvisCoreState.ERROR -> AlertCoral
        },
        animationSpec = tween(300),
        label = "core_glow_color"
    )

    val secondaryGlow by animateColorAsState(
        targetValue = when (coreState) {
            JarvisCoreState.LISTENING -> ArcCyan
            JarvisCoreState.ERROR -> AlertCoral.copy(alpha = 0.7f)
            else -> ElectricAzure
        },
        animationSpec = tween(300),
        label = "core_secondary_color"
    )

    val smoothRms by animateFloatAsState(
        targetValue = if (coreState == JarvisCoreState.LISTENING) rmsLevel else 0f,
        animationSpec = tween(90),
        label = "smooth_rms"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "jarvis_arc_anim")

    val outerRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (coreState) {
                    JarvisCoreState.THINKING -> 2600
                    JarvisCoreState.LISTENING -> 5200
                    JarvisCoreState.SPEAKING -> 6400
                    else -> 16000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_rotation"
    )

    val innerRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (coreState) {
                    JarvisCoreState.THINKING -> 1900
                    JarvisCoreState.LISTENING -> 4000
                    else -> 11500
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_rotation"
    )

    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (coreState) {
                    JarvisCoreState.LISTENING -> 620
                    JarvisCoreState.SPEAKING -> 760
                    JarvisCoreState.THINKING -> 900
                    else -> 2200
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "core_pulse"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(orbSize)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = primaryGlow),
                onClick = onTapCore
            )
            .testTag("jarvis_arc_reactor_core"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(orbSize)) {
            val w = size.width
            val h = size.height
            val minDim = minOf(w, h)
            val center = Offset(w / 2f, h / 2f)
            val voiceBoost = 1f + (smoothRms * 0.22f)

            // 1. Ambient holographic aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.34f * pulse.coerceAtMost(1f)),
                        secondaryGlow.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = (minDim * 0.50f) * voiceBoost.coerceAtMost(1.0f)
                ),
                radius = minDim * 0.50f,
                center = center
            )

            // 2. Outer HUD radar tick ring (36 ticks)
            val tickOuterR = minDim * 0.455f
            val tickInnerR = minDim * 0.425f
            for (i in 0 until 36) {
                val angleDeg = i * 10f + (outerRotation * 0.25f)
                val angleRad = Math.toRadians(angleDeg.toDouble())
                val isMajor = i % 3 == 0
                val inner = if (isMajor) tickInnerR - (minDim * 0.015f) else tickInnerR
                val start = Offset(
                    center.x + (inner * cos(angleRad)).toFloat(),
                    center.y + (inner * sin(angleRad)).toFloat()
                )
                val end = Offset(
                    center.x + (tickOuterR * cos(angleRad)).toFloat(),
                    center.y + (tickOuterR * sin(angleRad)).toFloat()
                )
                drawLine(
                    color = primaryGlow.copy(alpha = if (isMajor) 0.72f else 0.28f),
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) minDim * 0.011f else minDim * 0.006f,
                    cap = StrokeCap.Round
                )
            }

            // 3. Outer rotating segmented arc brackets
            val outerArcR = minDim * 0.385f
            rotate(degrees = outerRotation, pivot = center) {
                val arcRect = Size(outerArcR * 2f, outerArcR * 2f)
                val topLeft = Offset(center.x - outerArcR, center.y - outerArcR)
                val strokeThick = Stroke(width = minDim * 0.022f, cap = StrokeCap.Round)
                for (seg in 0 until 4) {
                    drawArc(
                        color = primaryGlow.copy(alpha = 0.85f),
                        startAngle = seg * 90f + 12f,
                        sweepAngle = 52f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcRect,
                        style = strokeThick
                    )
                }
            }

            // 4. Counter-rotating inner precision ring
            val midArcR = minDim * 0.31f
            rotate(degrees = innerRotation, pivot = center) {
                val arcRect = Size(midArcR * 2f, midArcR * 2f)
                val topLeft = Offset(center.x - midArcR, center.y - midArcR)
                val strokeMed = Stroke(width = minDim * 0.014f, cap = StrokeCap.Round)
                for (seg in 0 until 3) {
                    drawArc(
                        color = secondaryGlow.copy(alpha = 0.9f),
                        startAngle = seg * 120f + 8f,
                        sweepAngle = 78f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcRect,
                        style = strokeMed
                    )
                }
            }

            // 5. Dynamic listening/speaking pulse ring
            if (coreState == JarvisCoreState.LISTENING || coreState == JarvisCoreState.SPEAKING) {
                val waveR = (minDim * 0.25f) * pulse * voiceBoost
                drawCircle(
                    color = primaryGlow.copy(alpha = 0.45f),
                    radius = waveR.coerceAtMost(minDim * 0.44f),
                    center = center,
                    style = Stroke(width = minDim * 0.012f)
                )
            }

            // 6. Luminous hexagonal inner core
            val hexR = minDim * 0.225f * (0.94f + (pulse - 0.88f) * 0.35f)
            val hexPath = Path().apply {
                for (i in 0 until 6) {
                    val rad = Math.toRadians((i * 60 - 30).toDouble())
                    val px = center.x + (hexR * cos(rad)).toFloat()
                    val py = center.y + (hexR * sin(rad)).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(
                path = hexPath,
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.42f),
                        ObsidianVoid.copy(alpha = 0.92f)
                    ),
                    center = center,
                    radius = hexR * 1.15f
                )
            )
            drawPath(
                path = hexPath,
                color = primaryGlow.copy(alpha = 0.95f),
                style = Stroke(width = minDim * 0.014f)
            )
        }

        val icon = when (coreState) {
            JarvisCoreState.LISTENING -> Icons.Rounded.Stop
            JarvisCoreState.SPEAKING -> Icons.Rounded.GraphicEq
            JarvisCoreState.THINKING -> Icons.Rounded.AutoAwesome
            else -> Icons.Rounded.Mic
        }

        Icon(
            imageVector = icon,
            contentDescription = stringResource(R.string.cd_jarvis_core),
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(if (isCompact) 24.dp else 36.dp)
        )
    }
}
