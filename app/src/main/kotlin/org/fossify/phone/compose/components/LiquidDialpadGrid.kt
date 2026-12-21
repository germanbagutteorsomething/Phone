package org.fossify.phone.compose.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.fossify.phone.compose.theme.LocalPhoneColors

data class DialpadKeySpec(
    val digit: Char,
    val primaryLabel: String,
    val letters: String,
    val ruLetters: String = "",
    val longClickable: Boolean = true,
)

private val DIALPAD_ROWS = listOf(
    listOf(
        DialpadKeySpec('1', "1", ""),
        DialpadKeySpec('2', "2", "ABC", "АБВГ"),
        DialpadKeySpec('3', "3", "DEF", "ДЕЁЖЗ"),
    ),
    listOf(
        DialpadKeySpec('4', "4", "GHI", "ИЙКЛ"),
        DialpadKeySpec('5', "5", "JKL", "МНОП"),
        DialpadKeySpec('6', "6", "MNO", "РСТУ"),
    ),
    listOf(
        DialpadKeySpec('7', "7", "PQRS", "ФХЦЧ"),
        DialpadKeySpec('8', "8", "TUV", "ШЩЪЫ"),
        DialpadKeySpec('9', "9", "WXYZ", "ЬЭЮЯ"),
    ),
    listOf(
        DialpadKeySpec('*', "*", "", longClickable = false),
        DialpadKeySpec('0', "0", "+"),
        DialpadKeySpec('#', "#", "", longClickable = false),
    ),
)

@Composable
fun LiquidDialpadGrid(
    modifier: Modifier = Modifier,
    hideNumbers: Boolean = false,
    hasRussianLocale: Boolean = false,
    enableHaptics: Boolean = true,
    keyHeight: Dp = 60.dp,
    onKeyDown: (Char) -> Unit,
    onKeyUp: (Char) -> Unit = {},
    onKeyLongPress: (Char) -> Unit = {},
) {
    val bottomRow = if (hideNumbers) {
        listOf(
            DialpadKeySpec('*', "*", "", longClickable = false),
            DialpadKeySpec('+', "+", "", longClickable = false),
            DialpadKeySpec('#', "#", "", longClickable = false),
        )
    } else {
        DIALPAD_ROWS.last()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!hideNumbers) {
            DIALPAD_ROWS.dropLast(1).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { key ->
                        LiquidDialpadKey(
                            spec = key,
                            hasRussianLocale = hasRussianLocale,
                            enableHaptics = enableHaptics,
                            keyHeight = keyHeight,
                            modifier = Modifier.weight(1f),
                            onKeyDown = onKeyDown,
                            onKeyUp = onKeyUp,
                            onKeyLongPress = onKeyLongPress,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            bottomRow.forEach { key ->
                LiquidDialpadKey(
                    spec = key,
                    hasRussianLocale = hasRussianLocale,
                    enableHaptics = enableHaptics,
                    keyHeight = keyHeight,
                    modifier = Modifier.weight(1f),
                    onKeyDown = onKeyDown,
                    onKeyUp = onKeyUp,
                    onKeyLongPress = onKeyLongPress,
                )
            }
        }
    }
}

@Composable
private fun LiquidDialpadKey(
    spec: DialpadKeySpec,
    hasRussianLocale: Boolean,
    enableHaptics: Boolean,
    keyHeight: Dp,
    modifier: Modifier = Modifier,
    onKeyDown: (Char) -> Unit,
    onKeyUp: (Char) -> Unit,
    onKeyLongPress: (Char) -> Unit,
) {
    val colors = LocalPhoneColors.current
    val haptics = LocalHapticFeedback.current
    val viewConfig = LocalViewConfiguration.current
    val scope = rememberCoroutineScope()

    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.91f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "dial_key_scale",
    )

    val shape = remember { RoundedCornerShape(24.dp) }
    val fillBrush = remember(isPressed, colors.isDark, colors.primaryContainer, colors.surfaceContainerHigh, colors.surfaceContainerHighest) {
        if (isPressed) {
            Brush.linearGradient(
                listOf(
                    colors.primaryContainer,
                    colors.primaryContainer.copy(alpha = 0.85f),
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    colors.surfaceContainerHighest.copy(alpha = if (colors.isDark) 0.82f else 0.94f),
                    colors.surfaceContainerHigh.copy(alpha = if (colors.isDark) 0.70f else 0.86f),
                )
            )
        }
    }
    val borderBrush = remember(isPressed, colors.primary, colors.glassBorderHighlight, colors.outlineVariant) {
        Brush.verticalGradient(
            listOf(
                if (isPressed) colors.primary.copy(alpha = 0.85f) else colors.glassBorderHighlight,
                colors.outlineVariant.copy(alpha = 0.40f),
            )
        )
    }

    Box(
        modifier = modifier
            .height(keyHeight)
            .then(
                if (scale != 1f) {
                    Modifier.graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(fillBrush)
            .border(BorderStroke(1.dp, borderBrush), shape)
            .semantics {
                role = Role.Button
                contentDescription = spec.primaryLabel
            }
            .testTag("dialpad_key_${spec.digit}")
            .pointerInput(spec.digit, spec.longClickable, enableHaptics) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    if (enableHaptics) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onKeyDown(spec.digit)

                    var longPressed = false
                    val longPressJob = if (spec.longClickable) {
                        scope.launch {
                            delay(viewConfig.longPressTimeoutMillis)
                            longPressed = true
                            onKeyLongPress(spec.digit)
                        }
                    } else null

                    waitForUpOrCancellation()
                    longPressJob?.cancel()
                    isPressed = false
                    if (!longPressed || spec.longClickable) {
                        onKeyUp(spec.digit)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(vertical = 2.dp),
        ) {
            Text(
                text = spec.primaryLabel,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = (24 * colors.fontScale).sp,
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                ),
                color = colors.textPrimary,
            )

            val sub = if (hasRussianLocale && spec.ruLetters.isNotEmpty()) {
                "${spec.letters}\n${spec.ruLetters}"
            } else {
                spec.letters
            }
            if (sub.isNotEmpty()) {
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (hasRussianLocale && spec.ruLetters.isNotEmpty()) 8.5f.sp else 10.sp,
                        lineHeight = if (hasRussianLocale && spec.ruLetters.isNotEmpty()) 9.5f.sp else 11.sp,
                        letterSpacing = 1.sp,
                    ),
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.alpha(0.85f),
                )
            }
        }
    }
}
