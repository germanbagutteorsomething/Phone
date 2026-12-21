package org.fossify.phone.compose.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import org.fossify.phone.compose.theme.LocalPhoneColors
import kotlin.math.cos
import kotlin.math.sin

/**
 * PrismalAGSL-inspired real-time Liquid Glass AGSL shader for Android 13+ (API 33+).
 * Combines rounded-rect SDF circular-arc bevel height profile, Snell's-law edge refraction,
 * RGB chromatic dispersion, dual Blinn-Phong specular highlights, and Schlick Fresnel rim glow.
 */
private const val PRISMAL_LIQUID_GLASS_AGSL = """
    uniform shader content;
    uniform float2 resolution;
    uniform float cornerRadius;
    uniform float refractionHeight;
    uniform float refractionStrength;
    uniform float dispersion;
    uniform float4 tintColor;
    uniform float isDark;

    float2 sdRoundedBoxGrad(float2 p, float2 b, float r, out float dist) {
        float2 q = abs(p) - b + float2(r);
        float maxQ = max(q.x, q.y);
        dist = length(max(q, 0.0)) + min(maxQ, 0.0) - r;
        float2 s = float2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
        if (maxQ > 0.0) {
            return s * normalize(max(q, 0.0) + float2(0.0001));
        }
        return q.x > q.y ? float2(s.x, 0.0) : float2(0.0, s.y);
    }

    float3 sampleClamped(float2 coord) {
        float2 safeCoord = clamp(coord, float2(1.0), max(resolution - float2(1.0), float2(1.0)));
        return content.eval(safeCoord).rgb;
    }

    half4 main(float2 fragCoord) {
        float2 halfSize = resolution * 0.5;
        float maxRadius = min(halfSize.x, halfSize.y);
        float r = clamp(cornerRadius, 1.0, max(maxRadius, 1.0));
        float2 p = fragCoord - halfSize;
        float d;
        float2 normal = sdRoundedBoxGrad(p, halfSize, r, d);

        if (d > 1.0) {
            return half4(0.0);
        }

        // Circular-arc bevel factor near perimeter (-d in 0..refractionHeight)
        float bevelDepth = max(refractionHeight, 2.0);
        float edgeDist = clamp(-d / bevelDepth, 0.0, 1.0);
        float bezelCurve = sqrt(max(0.0, 1.0 - edgeDist * edgeDist));
        float domePull = 1.0 - edgeDist;

        // Subtle interior magnification + Snell edge bending
        float2 centerDir = (p / max(length(p), 1.0));
        float2 refractVec = normal * (refractionStrength * bezelCurve) + centerDir * (domePull * 2.2);

        // Chromatic RGB dispersion along curved glass bevel
        float disp = dispersion * bezelCurve * 5.0;
        float3 col;
        col.r = sampleClamped(fragCoord - refractVec + normal * disp).r;
        col.g = sampleClamped(fragCoord - refractVec).g;
        col.b = sampleClamped(fragCoord - refractVec - normal * disp).b;

        // Dual Blinn-Phong directional specular highlights (clamped > 0 for GPU pow safety)
        float2 lightDir1 = normalize(float2(-0.62, -0.78));
        float2 lightDir2 = normalize(float2(0.65, 0.76));
        float spec1 = pow(max(dot(normal, lightDir1), 0.0001), 10.0) * bezelCurve;
        float spec2 = pow(max(dot(normal, lightDir2), 0.0001), 14.0) * bezelCurve * 0.55;

        // Schlick Fresnel rim reflection
        float fresnel = pow(max(1.0 - edgeDist, 0.0001), 3.2);
        float topSheen = clamp(1.0 - fragCoord.y / max(resolution.y, 1.0), 0.0, 1.0);

        // Blend translucent frost tint
        float3 tinted = mix(col, tintColor.rgb, clamp(tintColor.a, 0.0, 0.75));
        float specularGain = mix(0.45, 0.34, isDark);
        tinted += float3(1.0) * (spec1 * specularGain + spec2 * 0.22 + fresnel * 0.14 + topSheen * 0.05);

        float alpha = 1.0 - smoothstep(-0.75, 1.0, d);
        return half4(clamp(tinted, 0.0, 1.0) * alpha, alpha);
    }
"""

@Stable
class LiquidBackdropState(
    val graphicsLayer: GraphicsLayer,
) {
    var rootOffset by mutableStateOf(Offset.Zero)
}

val LocalLiquidBackdrop = compositionLocalOf<LiquidBackdropState?> { null }

/**
 * Splits rendering into:
 * 1) Backdrop source layer ([LiquidAmbientBackdrop] + [content]) recorded into [graphicsLayer]
 * 2) Foreground [overlay] layer that safely samples [graphicsLayer] after recording completes
 *    (preventing RenderNode self-draw cycles).
 */
@Composable
fun LiquidGlassBackdropContainer(
    modifier: Modifier = Modifier,
    animateOrbs: Boolean = true,
    accentOverride: Color? = null,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val graphicsLayer = rememberGraphicsLayer()
    val backdropState = remember(graphicsLayer) { LiquidBackdropState(graphicsLayer) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                backdropState.rootOffset = coords.positionInRoot()
            }
    ) {
        CompositionLocalProvider(LocalLiquidBackdrop provides null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        graphicsLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(graphicsLayer)
                    }
            ) {
                LiquidAmbientBackdrop(
                    animate = animateOrbs,
                    accentOverride = accentOverride,
                    modifier = Modifier.fillMaxSize(),
                )
                content()
            }
        }

        CompositionLocalProvider(LocalLiquidBackdrop provides backdropState) {
            Box(modifier = Modifier.fillMaxSize()) {
                overlay()
            }
        }
    }
}

@Composable
fun LiquidAmbientBackdrop(
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    accentOverride: Color? = null,
) {
    val colors = LocalPhoneColors.current
    val primary = accentOverride ?: colors.primary

    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "liquid_backdrop")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "orb_phase",
        )
        p
    } else {
        0.5f
    }

    val baseArgb = colors.background.toArgb()
    val primaryArgb = primary.toArgb()
    val bgTop = remember(colors.isDark, baseArgb) {
        Color(
            ColorUtils.blendARGB(
                baseArgb,
                if (colors.isDark) 0xFF0A1324.toInt() else 0xFFEAF2FF.toInt(),
                0.45f,
            )
        )
    }
    val bgBottom = remember(colors.isDark, baseArgb) {
        Color(
            ColorUtils.blendARGB(
                baseArgb,
                if (colors.isDark) 0xFF070B14.toInt() else 0xFFF5F8FF.toInt(),
                0.35f,
            )
        )
    }
    val orbPrimary = remember(colors.isDark, primaryArgb) {
        Color(primaryArgb).copy(alpha = if (colors.isDark) 0.34f else 0.24f)
    }
    val orbCyan = remember(colors.isDark) {
        Color(0xFF38BDF8).copy(alpha = if (colors.isDark) 0.24f else 0.18f)
    }
    val orbViolet = remember(colors.isDark) {
        Color(0xFF818CF8).copy(alpha = if (colors.isDark) 0.22f else 0.15f)
    }

    val bgBrush = remember(bgTop, colors.background, bgBottom) {
        Brush.verticalGradient(listOf(bgTop, colors.background, bgBottom))
    }

    Box(
        modifier = modifier
            .drawWithCache {
                val w = size.width
                val h = size.height
                if (w <= 1f || h <= 1f) {
                    onDrawBehind { }
                } else {
                    val r1 = (w * 0.72f).coerceAtLeast(1f)
                    val r2 = (w * 0.65f).coerceAtLeast(1f)
                    val r3 = (w * 0.70f).coerceAtLeast(1f)
                    val brush1 = Brush.radialGradient(
                        colors = listOf(orbPrimary, Color.Transparent),
                        center = Offset.Zero,
                        radius = r1,
                    )
                    val brush2 = Brush.radialGradient(
                        colors = listOf(orbCyan, Color.Transparent),
                        center = Offset.Zero,
                        radius = r2,
                    )
                    val brush3 = Brush.radialGradient(
                        colors = listOf(orbViolet, Color.Transparent),
                        center = Offset.Zero,
                        radius = r3,
                    )
                    onDrawBehind {
                        drawRect(brush = bgBrush)
                        val driftX = if (animate) cos(phase) * w * 0.055f else 0f
                        val driftY = if (animate) sin(phase) * h * 0.035f else 0f

                        translate(left = w * 0.20f + driftX, top = h * 0.18f + driftY) {
                            drawCircle(brush = brush1, radius = r1, center = Offset.Zero)
                        }
                        translate(left = w * 0.84f - driftX * 0.8f, top = h * 0.44f - driftY) {
                            drawCircle(brush = brush2, radius = r2, center = Offset.Zero)
                        }
                        translate(left = w * 0.42f + driftY * 0.7f, top = h * 0.86f + driftX * 0.5f) {
                            drawCircle(brush = brush3, radius = r3, center = Offset.Zero)
                        }
                    }
                }
            }
    )
}

/**
 * Floating real-time refracting Liquid Glass surface.
 * Samples the sibling [LiquidBackdropState] graphics layer directly on the GPU, applies Gaussian blur
 * and (on API 33+) the PrismalAGSL-inspired AGSL refraction + dispersion + Fresnel rim shader.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    blurRadius: Dp = 18.dp,
    refractionStrength: Dp = 18.dp,
    refractionHeight: Dp = 20.dp,
    dispersion: Float = 0.55f,
    accentTint: Color? = null,
    tintAlpha: Float? = null,
    elevation: Dp = 10.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalPhoneColors.current
    val backdropState = LocalLiquidBackdrop.current
    val density = LocalDensity.current

    val selfPositionRef = remember { floatArrayOf(0f, 0f) }
    var selfSize by remember { mutableStateOf(Size.Zero) }

    val cornerPx = with(density) { cornerRadius.toPx() }
    val blurPx = with(density) { blurRadius.toPx() }.coerceAtLeast(1f)
    val refractHeightPx = with(density) { refractionHeight.toPx() }
    val refractStrengthPx = with(density) { refractionStrength.toPx() }

    val resolvedTint = remember(accentTint, tintAlpha, colors.isDark, colors.glassSurfaceElevated) {
        if (accentTint != null) {
            accentTint.copy(alpha = tintAlpha ?: if (colors.isDark) 0.28f else 0.26f)
        } else {
            val base = if (colors.isDark) Color(0xFF1A2538) else Color(0xFFF6FAFF)
            base.copy(alpha = tintAlpha ?: if (colors.isDark) 0.34f else 0.52f)
        }
    }

    val runtimeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(PRISMAL_LIQUID_GLASS_AGSL) }.getOrNull()
        } else {
            null
        }
    }

    val renderEffect = remember(
        backdropState != null,
        runtimeShader,
        selfSize,
        cornerPx,
        blurPx,
        refractHeightPx,
        refractStrengthPx,
        dispersion,
        resolvedTint,
        colors.isDark,
    ) {
        when {
            backdropState == null -> null

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                runtimeShader != null &&
                selfSize.width > 2f &&
                selfSize.height > 2f -> {
                runCatching {
                    buildAgslLiquidRenderEffect(
                        shader = runtimeShader,
                        width = selfSize.width,
                        height = selfSize.height,
                        cornerRadius = cornerPx,
                        blurRadius = blurPx,
                        refractionHeight = refractHeightPx,
                        refractionStrength = refractStrengthPx,
                        dispersion = dispersion,
                        tint = resolvedTint,
                        isDark = colors.isDark,
                    )
                }.getOrNull()
            }

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                runCatching {
                    RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.MIRROR).asComposeRenderEffect()
                }.getOrNull()
            }

            else -> null
        }
    }

    val borderBrush = remember(colors.glassBorderHighlight, colors.glassBorderSubtle, accentTint) {
        val topLeft = if (accentTint != null) {
            Color(ColorUtils.blendARGB(colors.glassBorderHighlight.toArgb(), accentTint.toArgb(), 0.22f))
        } else {
            colors.glassBorderHighlight
        }
        Brush.linearGradient(
            colors = listOf(
                topLeft,
                colors.glassBorderSubtle,
                topLeft.copy(alpha = topLeft.alpha * 0.65f),
            )
        )
    }

    Box(
        modifier = modifier
            .shadow(elevation = elevation, shape = shape, clip = false)
            .clip(shape)
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                selfPositionRef[0] = pos.x
                selfPositionRef[1] = pos.y
                val measured = Size(coords.size.width.toFloat(), coords.size.height.toFloat())
                if (measured != selfSize) {
                    selfSize = measured
                }
            },
        contentAlignment = contentAlignment,
    ) {
        // GPU backdrop sampling + blur + AGSL refraction layer (never includes foreground children)
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    clip = true
                    this.shape = shape
                    if (renderEffect != null) {
                        this.renderEffect = renderEffect
                    }
                }
                .drawBehind {
                    val layer = backdropState?.graphicsLayer
                    if (layer != null &&
                        !layer.isReleased &&
                        layer.size.width > 0 &&
                        layer.size.height > 0 &&
                        size.width > 1f &&
                        size.height > 1f
                    ) {
                        val deltaX = selfPositionRef[0] - backdropState.rootOffset.x
                        val deltaY = selfPositionRef[1] - backdropState.rootOffset.y
                        clipRect(
                            left = -blurPx,
                            top = -blurPx,
                            right = size.width + blurPx,
                            bottom = size.height + blurPx,
                        ) {
                            translate(left = -deltaX, top = -deltaY) {
                                drawLayer(layer)
                            }
                        }
                    } else {
                        drawRect(resolvedTint)
                    }
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || renderEffect == null) {
                        drawRect(resolvedTint)
                    }
                }
        )

        // Subtle glass specular overlay & crisp Fresnel bevel border
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (colors.isDark) 0.10f else 0.34f),
                            Color.Transparent,
                            Color.Black.copy(alpha = if (colors.isDark) 0.10f else 0.03f),
                        )
                    )
                )
                .border(BorderStroke(1.dp, borderBrush), shape)
        )

        content()
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun buildAgslLiquidRenderEffect(
    shader: RuntimeShader,
    width: Float,
    height: Float,
    cornerRadius: Float,
    blurRadius: Float,
    refractionHeight: Float,
    refractionStrength: Float,
    dispersion: Float,
    tint: Color,
    isDark: Boolean,
): androidx.compose.ui.graphics.RenderEffect {
    shader.setFloatUniform("resolution", width, height)
    shader.setFloatUniform("cornerRadius", cornerRadius)
    shader.setFloatUniform("refractionHeight", refractionHeight)
    shader.setFloatUniform("refractionStrength", refractionStrength)
    shader.setFloatUniform("dispersion", dispersion)
    shader.setFloatUniform("tintColor", tint.red, tint.green, tint.blue, tint.alpha)
    shader.setFloatUniform("isDark", if (isDark) 1f else 0f)

    val blurEffect = RenderEffect.createBlurEffect(blurRadius, blurRadius, Shader.TileMode.MIRROR)
    val shaderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content")
    return RenderEffect.createChainEffect(shaderEffect, blurEffect).asComposeRenderEffect()
}

/**
 * Lightweight high-FPS frosted glass card for scrollable lists, grids, dialpad keys, and settings rows.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    accentTint: Color? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    contentAlignment: Alignment = Alignment.CenterStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalPhoneColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "glass_card_scale",
    )

    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val activeTint = when {
        selected -> colors.primary
        accentTint != null -> accentTint
        else -> null
    }
    val topFill = remember(activeTint, selected, colors.glassSurfaceElevated) {
        if (activeTint != null) {
            Color(
                ColorUtils.blendARGB(
                    colors.glassSurfaceElevated.toArgb(),
                    activeTint.toArgb(),
                    if (selected) 0.36f else 0.24f,
                )
            )
        } else {
            colors.glassSurfaceElevated
        }
    }
    val bottomFill = remember(activeTint, selected, colors.glassSurface) {
        if (activeTint != null) {
            Color(
                ColorUtils.blendARGB(
                    colors.glassSurface.toArgb(),
                    activeTint.toArgb(),
                    if (selected) 0.24f else 0.14f,
                )
            )
        } else {
            colors.glassSurface
        }
    }
    val rimTopColor = remember(selected, colors.primary, colors.glassBorderHighlight) {
        if (selected) colors.primary.copy(alpha = 0.88f) else colors.glassBorderHighlight
    }

    val clickableModifier = when {
        onClick != null || onLongClick != null -> Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            enabled = enabled,
            onClick = { onClick?.invoke() },
            onLongClick = onLongClick,
        )
        else -> Modifier
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                if (scale != 1f) {
                    scaleX = scale
                    scaleY = scale
                }
            }
            .clip(shape)
            .drawWithCache {
                val radiusPx = cornerRadius.toPx()
                val safeW = size.width.coerceAtLeast(1f)
                val safeH = size.height.coerceAtLeast(1f)
                val bodyBrush = Brush.linearGradient(
                    colors = listOf(topFill, bottomFill),
                    start = Offset.Zero,
                    end = Offset(safeW, safeH),
                )
                val sheenBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (colors.isDark) 0.12f else 0.34f),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = (safeH * 0.42f).coerceAtLeast(1f),
                )
                val borderBrush = Brush.linearGradient(
                    colors = listOf(
                        rimTopColor,
                        colors.glassBorderSubtle,
                        rimTopColor.copy(alpha = 0.48f),
                    ),
                    start = Offset.Zero,
                    end = Offset(safeW, safeH),
                )
                val strokeWidth = if (selected) 1.5.dp.toPx() else 1.dp.toPx()

                onDrawBehind {
                    if (size.width <= 1f || size.height <= 1f) return@onDrawBehind
                    drawRoundRect(
                        brush = bodyBrush,
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                    )
                    drawRoundRect(
                        brush = sheenBrush,
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                    )
                    drawRoundRect(
                        brush = borderBrush,
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                        style = Stroke(width = strokeWidth),
                    )
                }
            }
            .then(clickableModifier),
        contentAlignment = contentAlignment,
        content = content,
    )
}

/**
 * Circular Liquid Glass orb button with spring press physics and optional real-time GPU refraction.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun LiquidGlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    size: Dp = 56.dp,
    accentTint: Color? = null,
    enabled: Boolean = true,
    useLiveBackdrop: Boolean = false,
    elevation: Dp = 8.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalPhoneColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "circle_orb_scale",
    )

    val clickMod = Modifier.combinedClickable(
        interactionSource = interactionSource,
        indication = LocalIndication.current,
        enabled = enabled,
        onClick = onClick,
        onLongClick = onLongClick,
    )

    if (useLiveBackdrop) {
        LiquidGlassSurface(
            modifier = modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = if (enabled) 1f else 0.42f
                }
                .then(clickMod),
            cornerRadius = size / 2f,
            blurRadius = 14.dp,
            refractionStrength = 16.dp,
            refractionHeight = size * 0.34f,
            dispersion = 0.65f,
            accentTint = accentTint,
            tintAlpha = if (accentTint != null) 0.56f else null,
            elevation = elevation,
            shape = CircleShape,
            contentAlignment = Alignment.Center,
            content = content,
        )
    } else {
        val fillTop = accentTint?.copy(alpha = 0.92f) ?: colors.glassSurfaceElevated
        val fillBottom = accentTint?.copy(alpha = 0.78f) ?: colors.glassSurface
        val borderBrush = Brush.linearGradient(
            listOf(
                colors.glassBorderHighlight,
                colors.glassBorderSubtle,
                colors.glassBorderHighlight.copy(alpha = 0.5f),
            )
        )

        Box(
            modifier = modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = if (enabled) 1f else 0.42f
                }
                .shadow(elevation, CircleShape, clip = false)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(fillTop, fillBottom)))
                .border(BorderStroke(1.dp, borderBrush), CircleShape)
                .then(clickMod),
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}
