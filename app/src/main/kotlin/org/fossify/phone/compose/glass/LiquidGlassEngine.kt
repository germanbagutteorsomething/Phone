package org.fossify.phone.compose.glass

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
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
 *    (preventing RenderNode self-draw cycles while delivering authentic frosted backdrop blur).
 */
@Composable
fun LiquidGlassBackdropContainer(
    modifier: Modifier = Modifier,
    animateOrbs: Boolean = false,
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

/**
 * Material 3 Expressive ambient gradient backdrop with tasteful atmospheric depth.
 */
@Composable
fun LiquidAmbientBackdrop(
    modifier: Modifier = Modifier,
    animate: Boolean = false,
    accentOverride: Color? = null,
) {
    val colors = LocalPhoneColors.current
    val primary = accentOverride ?: colors.primary

    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "ambient_backdrop")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ambient_phase",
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
                if (colors.isDark) 0xFF0D1726.toInt() else 0xFFF0F4FA.toInt(),
                0.50f,
            )
        )
    }
    val bgBottom = remember(colors.isDark, baseArgb) {
        Color(
            ColorUtils.blendARGB(
                baseArgb,
                if (colors.isDark) 0xFF080D17.toInt() else 0xFFF7F9FD.toInt(),
                0.35f,
            )
        )
    }
    val orbPrimary = remember(colors.isDark, primaryArgb) {
        Color(primaryArgb).copy(alpha = if (colors.isDark) 0.28f else 0.16f)
    }
    val orbSecondary = remember(colors.isDark, colors.secondaryContainer) {
        colors.secondaryContainer.copy(alpha = if (colors.isDark) 0.32f else 0.18f)
    }
    val orbAccent = remember(colors.isDark) {
        Color(0xFF38BDF8).copy(alpha = if (colors.isDark) 0.20f else 0.14f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height

                val baseBrush = Brush.verticalGradient(
                    colors = listOf(bgTop, bgBottom),
                    startY = 0f,
                    endY = h,
                )

                val r1 = (w * 0.58f).coerceAtLeast(10f)
                val r2 = (w * 0.48f).coerceAtLeast(10f)
                val r3 = (w * 0.52f).coerceAtLeast(10f)

                val brush1 = Brush.radialGradient(
                    colors = listOf(orbPrimary, Color.Transparent),
                    center = Offset.Zero,
                    radius = r1,
                )
                val brush2 = Brush.radialGradient(
                    colors = listOf(orbSecondary, Color.Transparent),
                    center = Offset.Zero,
                    radius = r2,
                )
                val brush3 = Brush.radialGradient(
                    colors = listOf(orbAccent, Color.Transparent),
                    center = Offset.Zero,
                    radius = r3,
                )

                onDrawBehind {
                    drawRect(brush = baseBrush)

                    if (animate) {
                        val driftX = sin(phase) * (w * 0.05f)
                        val driftY = cos(phase) * (h * 0.04f)

                        translate(left = w * 0.22f + driftX, top = h * 0.16f + driftY) {
                            drawCircle(brush = brush1, radius = r1, center = Offset.Zero)
                        }
                        translate(left = w * 0.82f - driftX * 0.8f, top = h * 0.46f - driftY) {
                            drawCircle(brush = brush2, radius = r2, center = Offset.Zero)
                        }
                        translate(left = w * 0.40f + driftY * 0.6f, top = h * 0.84f + driftX * 0.5f) {
                            drawCircle(brush = brush3, radius = r3, center = Offset.Zero)
                        }
                    } else {
                        translate(left = w * 0.22f, top = h * 0.16f) {
                            drawCircle(brush = brush1, radius = r1, center = Offset.Zero)
                        }
                        translate(left = w * 0.82f, top = h * 0.46f) {
                            drawCircle(brush = brush2, radius = r2, center = Offset.Zero)
                        }
                        translate(left = w * 0.40f, top = h * 0.84f) {
                            drawCircle(brush = brush3, radius = r3, center = Offset.Zero)
                        }
                    }
                }
            }
    )
}

/**
 * Material 3 Expressive Frosted Glass Surface.
 * Blends high-performance Gaussian backdrop blur with Material 3 Expressive tonal surface containers,
 * delicate specular luminous sheen, and crisp M3 outline borders.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    blurRadius: Dp = 20.dp,
    refractionStrength: Dp = 0.dp, // Maintained for backward API compatibility
    refractionHeight: Dp = 0.dp,   // Maintained for backward API compatibility
    dispersion: Float = 0f,        // Maintained for backward API compatibility
    accentTint: Color? = null,
    tintAlpha: Float? = null,
    elevation: Dp = 8.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalPhoneColors.current
    val backdropState = LocalLiquidBackdrop.current
    val density = LocalDensity.current

    val selfPositionRef = remember { floatArrayOf(0f, 0f) }
    var selfSize by remember { mutableStateOf(Size.Zero) }
    val blurPx = with(density) { blurRadius.toPx() }.coerceAtLeast(1f)

    val resolvedContainerFill = remember(accentTint, tintAlpha, colors.isDark, colors.surfaceContainerHigh) {
        if (accentTint != null) {
            val alpha = tintAlpha ?: if (colors.isDark) 0.28f else 0.24f
            accentTint.copy(alpha = alpha)
        } else {
            val alpha = tintAlpha ?: if (colors.isDark) 0.74f else 0.86f
            colors.surfaceContainerHigh.copy(alpha = alpha)
        }
    }

    val renderEffect = remember(backdropState != null, blurPx) {
        if (backdropState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.MIRROR).asComposeRenderEffect()
            }.getOrNull()
        } else {
            null
        }
    }

    val borderBrush = remember(colors.glassBorderHighlight, colors.glassBorderSubtle, accentTint) {
        val topRim = if (accentTint != null) {
            Color(ColorUtils.blendARGB(colors.glassBorderHighlight.toArgb(), accentTint.toArgb(), 0.35f))
        } else {
            colors.glassBorderHighlight
        }
        Brush.verticalGradient(
            colors = listOf(
                topRim,
                colors.glassBorderSubtle,
                topRim.copy(alpha = topRim.alpha * 0.5f),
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
        // GPU backdrop sampling + Gaussian blur layer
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
                        drawRect(resolvedContainerFill)
                    }
                    drawRect(resolvedContainerFill)
                }
        )

        // Expressive specular highlight & crisp hairline border
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (colors.isDark) 0.09f else 0.28f),
                            Color.Transparent,
                            Color.Black.copy(alpha = if (colors.isDark) 0.08f else 0.02f),
                        )
                    )
                )
                .border(BorderStroke(1.dp, borderBrush), shape)
        )

        content()
    }
}

/**
 * Material 3 Expressive Frosted Glass Card for scrollable lists, grids, dialpad keys, and settings rows.
 * Features tactile spring bounce physics, M3 ripple, expressive rounded corners, and tonal depth.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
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
        targetValue = if (isPressed && enabled) 0.972f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "expressive_card_scale",
    )

    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val activeTint = when {
        selected -> colors.primary
        accentTint != null -> accentTint
        else -> null
    }

    val topFill = remember(activeTint, selected, colors.surfaceContainerHighest, colors.surfaceContainerHigh) {
        if (activeTint != null) {
            Color(
                ColorUtils.blendARGB(
                    colors.surfaceContainerHighest.toArgb(),
                    activeTint.toArgb(),
                    if (selected) 0.38f else 0.22f,
                )
            )
        } else {
            colors.surfaceContainerHighest.copy(alpha = if (colors.isDark) 0.76f else 0.92f)
        }
    }

    val bottomFill = remember(activeTint, selected, colors.surfaceContainer, colors.surfaceContainerLow) {
        if (activeTint != null) {
            Color(
                ColorUtils.blendARGB(
                    colors.surfaceContainer.toArgb(),
                    activeTint.toArgb(),
                    if (selected) 0.26f else 0.14f,
                )
            )
        } else {
            colors.surfaceContainer.copy(alpha = if (colors.isDark) 0.64f else 0.84f)
        }
    }

    val rimTopColor = remember(selected, colors.primary, colors.glassBorderHighlight, colors.outlineVariant) {
        if (selected) colors.primary.copy(alpha = 0.90f) else colors.glassBorderHighlight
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
                        Color.White.copy(alpha = if (colors.isDark) 0.10f else 0.26f),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = (safeH * 0.45f).coerceAtLeast(1f),
                )
                val borderBrush = Brush.verticalGradient(
                    colors = listOf(
                        rimTopColor,
                        colors.glassBorderSubtle,
                        rimTopColor.copy(alpha = 0.45f),
                    ),
                    startY = 0f,
                    endY = safeH,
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
 * Material 3 Expressive circular or pill action button with spring press physics and frosted glass depth.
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
        targetValue = if (isPressed && enabled) 0.91f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "expressive_circle_btn_scale",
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
            accentTint = accentTint,
            tintAlpha = if (accentTint != null) 0.88f else null,
            elevation = elevation,
            shape = CircleShape,
            contentAlignment = Alignment.Center,
            content = content,
        )
    } else {
        val fillTop = accentTint?.copy(alpha = 0.94f) ?: colors.surfaceContainerHighest
        val fillBottom = accentTint?.copy(alpha = 0.82f) ?: colors.surfaceContainer
        val borderBrush = Brush.verticalGradient(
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
