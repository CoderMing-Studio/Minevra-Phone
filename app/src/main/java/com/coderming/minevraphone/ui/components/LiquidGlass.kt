package com.coderming.minevraphone.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/**
 * Shared real-time backdrop layer captured once per frame from the scrollable content host.
 */
@Stable
class LiquidGlassBackdropState(
    val graphicsLayer: GraphicsLayer
) {
    var hostOffsetInRoot by mutableStateOf(Offset.Zero)
    var hostSize by mutableStateOf(IntSize.Zero)
    var isRecorded by mutableStateOf(false)
}

val LocalLiquidGlassBackdrop = compositionLocalOf<LiquidGlassBackdropState?> { null }

/**
 * Wraps the background content and overlay layers so every [LiquidGlassSurface] inside [overlay]
 * samples, blurs, and refracts the live pixels of [backdrop] at 60/120fps without blurring its own text.
 */
@Composable
fun LiquidGlassBackdropHost(
    modifier: Modifier = Modifier,
    backdrop: @Composable BoxScope.() -> Unit,
    overlay: @Composable BoxScope.() -> Unit
) {
    val graphicsLayer = rememberGraphicsLayer()
    val state = remember(graphicsLayer) { LiquidGlassBackdropState(graphicsLayer) }

    CompositionLocalProvider(LocalLiquidGlassBackdrop provides state) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    state.hostOffsetInRoot = coords.positionInRoot()
                    state.hostSize = coords.size
                }
        ) {
            // Layer 1: Live scrollable content recorded into GPU GraphicsLayer once per frame
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        if (size.width > 0f && size.height > 0f) {
                            graphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            state.isRecorded = true
                            drawLayer(graphicsLayer)
                        } else {
                            drawContent()
                        }
                    },
                content = backdrop
            )

            // Layer 2: Floating 3D Liquid Glass overlays
            overlay()
        }
    }
}

/**
 * Android 13+ (API 33+) AGSL RuntimeShader simulating thick curved 3D glass:
 * - Signed Distance Field (SDF) rounded-rect bevel normal calculation
 * - Optical edge refraction / lens magnification near curved borders
 * - Faint chromatic dispersion (RGB shift) along refracted bevels
 * - Directional overhead top-left Fresnel specular rim + subtle bottom-right bounce
 */
private const val LIQUID_GLASS_AGSL = """
uniform shader backdrop;
uniform float2 resolution;
uniform float cornerRadius;
uniform float bevelWidth;
uniform float refractionStrength;
uniform float chromaticStrength;
uniform float isDark;

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

half4 main(float2 fragCoord) {
    if (resolution.x <= 2.0 || resolution.y <= 2.0) {
        return backdrop.eval(fragCoord);
    }

    float2 halfSize = resolution * 0.5;
    float r = min(cornerRadius, min(halfSize.x, halfSize.y) - 0.5);
    float2 p = fragCoord - halfSize;

    float d = sdRoundedBox(p, halfSize, r);

    // Distance inward from outer glass edge
    float edgeDist = clamp(-d, 0.0, bevelWidth);
    float t = 1.0 - (edgeDist / max(bevelWidth, 1.0));
    // Smooth thick curved lens profile
    float lensCurve = t * t * (3.0 - 2.0 * t);

    // Numerical SDF outward normal for curved rounded corners
    float eps = 1.25;
    float dx = sdRoundedBox(p + float2(eps, 0.0), halfSize, r) - sdRoundedBox(p - float2(eps, 0.0), halfSize, r);
    float dy = sdRoundedBox(p + float2(0.0, eps), halfSize, r) - sdRoundedBox(p - float2(0.0, eps), halfSize, r);
    float2 normal = normalize(float2(dx, dy) + float2(0.0001));

    // Curved edge lens warp + subtle center magnification
    float2 edgeOffset = -normal * (lensCurve * refractionStrength);
    float2 maxCoord = resolution - float2(1.0);

    float2 uvG = clamp(fragCoord + edgeOffset, float2(0.0), maxCoord);
    float2 uvR = clamp(fragCoord + edgeOffset * (1.0 + chromaticStrength), float2(0.0), maxCoord);
    float2 uvB = clamp(fragCoord + edgeOffset * (1.0 - chromaticStrength), float2(0.0), maxCoord);

    half4 sampleG = backdrop.eval(uvG);
    half rCh = backdrop.eval(uvR).r;
    half bCh = backdrop.eval(uvB).b;

    half3 refracted = half3(rCh, sampleG.g, bCh);

    // Directional 3D overhead specular rim lighting (top-left primary + bottom-right faint bounce)
    float2 topLeftLight = normalize(float2(-0.72, -0.92));
    float2 bottomRightBounce = normalize(float2(0.70, 0.88));

    float rimBand = pow(clamp(t, 0.0, 1.0), 3.2);
    float specTopLeft = pow(max(dot(normal, topLeftLight), 0.0), 1.6) * rimBand;
    float specBottomRight = pow(max(dot(normal, bottomRightBounce), 0.0), 2.2) * rimBand;

    float lightIntensity = (isDark > 0.5) ? 0.30 : 0.42;
    float bounceIntensity = (isDark > 0.5) ? 0.11 : 0.18;
    refracted += half3(specTopLeft * lightIntensity + specBottomRight * bounceIntensity);

    // Subtle internal glass depth darkening just inside the bevel
    float innerDepth = (1.0 - t) * t * 4.0;
    refracted *= half(1.0 - innerDepth * ((isDark > 0.5) ? 0.08 : 0.04));

    return half4(clamp(refracted, half3(0.0), half3(1.0)), 1.0);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun buildLiquidGlassRenderEffect(
    shader: RuntimeShader,
    widthPx: Float,
    heightPx: Float,
    cornerRadiusPx: Float,
    blurRadiusPx: Float,
    bevelWidthPx: Float,
    refractionPx: Float,
    chromaticStrength: Float,
    isDark: Boolean
): RenderEffect {
    val blurEffect = RenderEffect.createBlurEffect(
        blurRadiusPx,
        blurRadiusPx,
        Shader.TileMode.CLAMP
    )
    shader.setFloatUniform("resolution", widthPx, heightPx)
    shader.setFloatUniform("cornerRadius", cornerRadiusPx)
    shader.setFloatUniform("bevelWidth", bevelWidthPx)
    shader.setFloatUniform("refractionStrength", refractionPx)
    shader.setFloatUniform("chromaticStrength", chromaticStrength)
    shader.setFloatUniform("isDark", if (isDark) 1f else 0f)

    val refractionEffect = RenderEffect.createRuntimeShaderEffect(shader, "backdrop")
    return RenderEffect.createChainEffect(refractionEffect, blurEffect)
}

/**
 * Realistic 3D Liquid Glass surface:
 * - API 33+: Real-time 28.dp backdrop blur chained with AGSL RuntimeShader 3D edge refraction + light chromatic dispersion
 * - API 31-32: Real-time 28.dp backdrop blur + 3D specular bevel & inner depth sheen
 * - API < 31: Polished heavy frosted glass fallback with full 3D bevel highlights & depth gloss
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    cornerRadius: Dp = 28.dp,
    blurRadius: Dp = 28.dp,
    refractionStrength: Dp = 14.dp,
    bevelWidth: Dp = 24.dp,
    darkTintAlpha: Float = 0.62f,
    lightTintAlpha: Float = 0.72f,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val density = LocalDensity.current
    val backdropState = LocalLiquidGlassBackdrop.current

    var myOffsetInRoot by remember { mutableStateOf(Offset.Zero) }
    var mySize by remember { mutableStateOf(IntSize.Zero) }

    val runtimeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_GLASS_AGSL) }.getOrNull()
        } else {
            null
        }
    }

    val blurPx = with(density) { blurRadius.toPx() }
    val cornerPx = with(density) { cornerRadius.toPx() }
    val refractionPx = with(density) { refractionStrength.toPx() }
    val bevelPx = with(density) { bevelWidth.toPx() }

    val supportsRealtimeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        backdropState != null &&
        backdropState.isRecorded &&
        mySize.width > 2 &&
        mySize.height > 2

    val composeRenderEffect = remember(
        supportsRealtimeBlur,
        mySize,
        blurPx,
        cornerPx,
        refractionPx,
        bevelPx,
        isDark,
        runtimeShader
    ) {
        if (!supportsRealtimeBlur) {
            null
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && runtimeShader != null) {
            runCatching {
                buildLiquidGlassRenderEffect(
                    shader = runtimeShader,
                    widthPx = mySize.width.toFloat(),
                    heightPx = mySize.height.toFloat(),
                    cornerRadiusPx = cornerPx,
                    blurRadiusPx = blurPx,
                    bevelWidthPx = bevelPx,
                    refractionPx = refractionPx,
                    chromaticStrength = 0.09f,
                    isDark = isDark
                ).asComposeRenderEffect()
            }.getOrNull()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
                    .asComposeRenderEffect()
            }.getOrNull()
        } else {
            null
        }
    }

    // Heavier frosted opacity on API < 31 so underlying text NEVER bleeds through
    val effectiveTintAlpha = if (supportsRealtimeBlur) {
        if (isDark) darkTintAlpha else lightTintAlpha
    } else {
        if (isDark) 0.88f else 0.92f
    }

    val frostedBaseColor = if (isDark) {
        Color(0xFF121216).copy(alpha = effectiveTintAlpha)
    } else {
        Color(0xFFF6F6FA).copy(alpha = effectiveTintAlpha)
    }

    // Diagonal physical glass surface sheen (top-left light source -> soft bottom-right falloff)
    val surfaceSheenBrush = if (isDark) {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = 0.13f),
                0.35f to Color.White.copy(alpha = 0.03f),
                0.72f to Color.Transparent,
                1.0f to Color.White.copy(alpha = 0.05f)
            )
        )
    } else {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = 0.55f),
                0.45f to Color.White.copy(alpha = 0.12f),
                1.0f to Color.Black.copy(alpha = 0.04f)
            )
        )
    }

    // Outer 3D directional specular rim bevel (bright crisp top-left -> subtle bottom-right reflection)
    val outerRimBrush = if (isDark) {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = 0.52f),
                0.28f to Color.White.copy(alpha = 0.18f),
                0.68f to Color.White.copy(alpha = 0.05f),
                1.0f to Color.White.copy(alpha = 0.22f)
            )
        )
    } else {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = 0.95f),
                0.45f to Color.Black.copy(alpha = 0.08f),
                1.0f to Color.White.copy(alpha = 0.65f)
            )
        )
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                myOffsetInRoot = coords.positionInRoot()
                mySize = coords.size
            }
            .clip(shape)
    ) {
        // 1) Real-time blurred + AGSL 3D refracted backdrop layer (strictly behind foreground text!)
        if (supportsRealtimeBlur && backdropState != null) {
            val relX = myOffsetInRoot.x - backdropState.hostOffsetInRoot.x
            val relY = myOffsetInRoot.y - backdropState.hostOffsetInRoot.y

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        renderEffect = composeRenderEffect
                        clip = true
                        this.shape = shape
                    }
                    .drawBehind {
                        if (backdropState.hostSize.width > 0 && backdropState.hostSize.height > 0) {
                            translate(left = -relX, top = -relY) {
                                drawLayer(backdropState.graphicsLayer)
                            }
                        }
                    }
            )
        }

        // 2) Frosted dark glass tint + diagonal gloss + subtle inner 3D bevel depth
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(frostedBaseColor)
                .background(surfaceSheenBrush)
                .drawBehind {
                    // Inner subtle glass thickness ring (1.5dp inset soft shadow/glow)
                    val inset = 1.6.dp.toPx()
                    val r = (cornerPx - inset).coerceAtLeast(0f)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = if (isDark) {
                                listOf(
                                    Color.White.copy(alpha = 0.14f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.28f)
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 0.60f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.08f)
                                )
                            }
                        ),
                        topLeft = Offset(inset, inset),
                        size = Size(
                            (size.width - inset * 2f).coerceAtLeast(0f),
                            (size.height - inset * 2f).coerceAtLeast(0f)
                        ),
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
                .border(width = 1.05.dp, brush = outerRimBrush, shape = shape)
        )

        // 3) Crisp, high-contrast foreground content on top of the 3D glass slab
        content()
    }
}
