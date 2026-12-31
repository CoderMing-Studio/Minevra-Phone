package com.coderming.minevraphone.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

// Warm luminous rim colors inspired by the reference tactile button
val LuminousAmberCore = Color(0xFFFFF6E0)
val LuminousAmberMid = Color(0xFFFFC266)
val LuminousAmberSoft = Color(0xFFFF9F2E)

val LuminousMintCore = Color(0xFFE8FFF0)
val LuminousMintMid = Color(0xFF7BFF9F)

/**
 * Tactile sculpted surface with a dynamic luminous glowing rim border.
 * - Matches the reference elevated button aesthetic: solid, ultra-legible sculpted body,
 *   soft inner ambient edge glow, and a glowing light arc tracing the rounded perimeter.
 * - Whenever [pulseTrigger] increments (e.g. on tap or selection change), the glowing rim light
 *   dynamically orbits 360 degrees around the border with an intensity surge.
 */
@Composable
fun LuminousTactileSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    cornerRadius: Dp = 24.dp,
    isActive: Boolean = false,
    ambientOrbit: Boolean = false,
    pulseTrigger: Int = 0,
    glowCoreColor: Color = LuminousAmberCore,
    glowAccentColor: Color = LuminousAmberMid,
    glowOuterColor: Color = LuminousAmberSoft,
    darkFillTop: Color = Color(0xFF222227),
    darkFillBottom: Color = Color(0xFF151519),
    lightFillTop: Color = Color(0xFFFFFFFF),
    lightFillBottom: Color = Color(0xFFEFEFF4),
    elevation: Dp = 10.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    // Continuous slow ambient shimmer when ambientOrbit is enabled
    val infiniteTransition = rememberInfiniteTransition(label = "AmbientRimOrbit")
    val ambientAngle by infiniteTransition.animateFloat(
        initialValue = -60f,
        targetValue = 300f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "AmbientAngle"
    )

    // Dynamic click/tap triggered 360° rim light sweep + glow burst
    val sweepAngle = remember { Animatable(-55f) }
    val glowSurge = remember { Animatable(0f) }

    LaunchedEffect(pulseTrigger) {
        if (pulseTrigger > 0) {
            val start = sweepAngle.value % 360f
            launch {
                sweepAngle.snapTo(start)
                sweepAngle.animateTo(
                    targetValue = start + 360f,
                    animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
                )
            }
            launch {
                glowSurge.snapTo(1f)
                glowSurge.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    val activeAngle = if (ambientOrbit && glowSurge.value < 0.05f) ambientAngle else sweepAngle.value
    val baseGlowAlpha = when {
        isActive -> 0.85f
        ambientOrbit -> 0.42f
        else -> 0.22f
    }
    val effectiveGlow = (baseGlowAlpha + glowSurge.value * (1f - baseGlowAlpha)).coerceIn(0f, 1f)

    val fillBrush = if (isDark) {
        Brush.verticalGradient(listOf(darkFillTop, darkFillBottom))
    } else {
        Brush.verticalGradient(listOf(lightFillTop, lightFillBottom))
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = if (effectiveGlow > 0.5f) {
                    glowOuterColor.copy(alpha = 0.35f)
                } else {
                    Color.Black.copy(alpha = 0.55f)
                }
            )
            .clip(shape)
            .background(fillBrush)
            .drawWithContent {
                val r = minOf(cornerRadius.toPx(), minOf(size.width, size.height) * 0.5f)
                val cr = CornerRadius(r, r)

                // Soft internal top-rim glow wash (matching reference warm inner edge illumination)
                if (effectiveGlow > 0.25f) {
                    val washAlpha = ((effectiveGlow - 0.15f) * if (isDark) 0.22f else 0.28f).coerceIn(0f, 0.35f)
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glowAccentColor.copy(alpha = washAlpha),
                                glowOuterColor.copy(alpha = washAlpha * 0.35f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, 0f),
                            radius = maxOf(size.width, size.height) * 0.75f
                        ),
                        cornerRadius = cr
                    )
                }

                // Draw crisp foreground children
                drawContent()

                // Base subtle sculpted metallic rim
                drawRoundRect(
                    color = if (isDark) Color.White.copy(alpha = 0.13f) else Color.Black.copy(alpha = 0.08f),
                    cornerRadius = cr,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Dynamic rotating luminous rim border highlight
                val strokeWidth = (1.35.dp + (glowSurge.value * 0.9f).dp).toPx()
                val inset = strokeWidth * 0.5f
                val rectSize = Size(
                    (size.width - strokeWidth).coerceAtLeast(0f),
                    (size.height - strokeWidth).coerceAtLeast(0f)
                )
                val innerR = (r - inset).coerceAtLeast(0f)

                rotate(degrees = activeAngle, pivot = center) {
                    val rimBrush = Brush.sweepGradient(
                        colorStops = arrayOf(
                            0.00f to Color.Transparent,
                            0.12f to glowOuterColor.copy(alpha = 0.35f * effectiveGlow),
                            0.22f to glowAccentColor.copy(alpha = 0.85f * effectiveGlow),
                            0.28f to glowCoreColor.copy(alpha = 1.00f * effectiveGlow),
                            0.34f to glowAccentColor.copy(alpha = 0.78f * effectiveGlow),
                            0.44f to glowOuterColor.copy(alpha = 0.20f * effectiveGlow),
                            0.55f to Color.Transparent,
                            0.78f to Color.White.copy(alpha = 0.16f * effectiveGlow),
                            1.00f to Color.Transparent
                        ),
                        center = center
                    )
                    drawRoundRect(
                        brush = rimBrush,
                        topLeft = Offset(inset, inset),
                        size = rectSize,
                        cornerRadius = CornerRadius(innerR, innerR),
                        style = Stroke(width = strokeWidth)
                    )
                }
            },
        content = content
    )
}

/**
 * Interactive tactile button that fires a dynamic orbiting luminous rim glow + spring bounce
 * every time it is clicked or long-clicked.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LuminousTactileButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    shape: Shape = RoundedCornerShape(22.dp),
    cornerRadius: Dp = 22.dp,
    isActive: Boolean = false,
    enabled: Boolean = true,
    pressedScale: Float = 0.92f,
    glowCoreColor: Color = LuminousAmberCore,
    glowAccentColor: Color = LuminousAmberMid,
    glowOuterColor: Color = LuminousAmberSoft,
    darkFillTop: Color = Color(0xFF25252B),
    darkFillBottom: Color = Color(0xFF19191E),
    lightFillTop: Color = Color(0xFFFFFFFF),
    lightFillBottom: Color = Color(0xFFEEEEF3),
    elevation: Dp = 6.dp,
    content: @Composable BoxScope.() -> Unit
) {
    var pulseCount by remember { mutableIntStateOf(0) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 580f),
        label = "TactileBtnScale"
    )

    LuminousTactileSurface(
        modifier = modifier
            .scale(scale)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = {
                    pulseCount++
                    onClick()
                },
                onLongClick = onLongClick?.let { longAction ->
                    {
                        pulseCount++
                        longAction()
                    }
                }
            ),
        shape = shape,
        cornerRadius = cornerRadius,
        isActive = isActive || isPressed,
        pulseTrigger = pulseCount,
        glowCoreColor = glowCoreColor,
        glowAccentColor = glowAccentColor,
        glowOuterColor = glowOuterColor,
        darkFillTop = darkFillTop,
        darkFillBottom = darkFillBottom,
        lightFillTop = lightFillTop,
        lightFillBottom = lightFillBottom,
        elevation = elevation,
        content = content
    )
}
