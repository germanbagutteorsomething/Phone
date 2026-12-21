package org.fossify.phone.compose.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.CallMerge
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddIcCall
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.SwapCalls
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fossify.phone.R
import org.fossify.phone.compose.components.ContactAvatar
import org.fossify.phone.compose.components.LiquidAudioRouteDialog
import org.fossify.phone.compose.components.LiquidDialpadGrid
import org.fossify.phone.compose.glass.LiquidGlassBackdropContainer
import org.fossify.phone.compose.glass.LiquidGlassCircleButton
import org.fossify.phone.compose.glass.LiquidGlassSurface
import org.fossify.phone.compose.theme.LocalPhoneColors
import org.fossify.phone.models.AudioRoute
import kotlin.math.roundToInt

data class CallScreenState(
    val callerName: String = "",
    val callerNumber: String = "",
    val avatarUri: String? = null,
    val statusText: String = "",
    val isIncomingRinging: Boolean = false,
    val isCallEnded: Boolean = false,
    val isOnHold: Boolean = false,
    val hasTwoCalls: Boolean = false,
    val onHoldCallerName: String = "",
    val simId: Int? = null,
    val simColor: Int? = null,
    val isMicrophoneOff: Boolean = false,
    val audioRoute: AudioRoute = AudioRoute.EARPIECE,
    val supportedAudioRoutes: List<AudioRoute> = emptyList(),
    val showAudioRouteChooser: Boolean = false,
    val singleCallActionsEnabled: Boolean = false,
    val twoCallActionsEnabled: Boolean = false,
    val canManageConference: Boolean = false,
    val disableSwipeToAnswer: Boolean = false,
    val showInCallDialpad: Boolean = false,
    val inCallDialpadInput: String = "",
    val hideDialpadNumbers: Boolean = false,
    val enableDialpadVibration: Boolean = true,
)

interface CallScreenActions {
    fun onAcceptCall()
    fun onDeclineOrEndCall()
    fun onToggleMicrophone()
    fun onAudioRouteClick()
    fun onSelectAudioRoute(route: AudioRoute)
    fun onDismissAudioRouteChooser()
    fun onToggleDialpad()
    fun onToggleHold()
    fun onAddCall()
    fun onSwapCalls()
    fun onMergeCalls()
    fun onManageConference()
    fun onDialpadKey(char: Char)
    fun onDialpadBackspace()
    fun onDialpadClear()
    fun onControlLongPress(description: String)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CallScreen(
    state: CallScreenState,
    actions: CallScreenActions,
) {
    val colors = LocalPhoneColors.current
    val displayName = state.callerName.ifBlank { stringResource(id = R.string.unknown_caller) }

    val isRingingActive = state.isIncomingRinging && !state.isCallEnded
    val pulseScale = if (isRingingActive) {
        val pulseTransition = rememberInfiniteTransition(label = "call_pulse")
        val anim by pulseTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.24f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pulse_scale",
        )
        anim
    } else {
        1f
    }

    val backdropAccent = when {
        state.isCallEnded -> colors.danger
        state.isIncomingRinging -> colors.incomingCall
        state.isOnHold -> Color(0xFFF59E0B)
        else -> colors.primary
    }

    LiquidGlassBackdropContainer(
        animateOrbs = !state.isCallEnded,
        accentOverride = backdropAccent,
        overlay = {
            // Layer 2: Floating On-Hold Call Banner (when TwoCalls)
            if (state.hasTwoCalls) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(52.dp),
                    cornerRadius = 24.dp,
                    blurRadius = 16.dp,
                    refractionStrength = 12.dp,
                    elevation = 8.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhoneInTalk,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = state.onHoldCallerName,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = stringResource(id = R.string.call_on_hold),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.missedCall,
                        )
                    }
                }
            }

            // Layer 3: Incoming Call Controls OR Ongoing Call Dock + End Orb
            if (state.isIncomingRinging && !state.isCallEnded) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                ) {
                    if (state.disableSwipeToAnswer) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                LiquidGlassCircleButton(
                                    onClick = actions::onDeclineOrEndCall,
                                    size = 72.dp,
                                    accentTint = colors.danger,
                                    useLiveBackdrop = true,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .testTag("call_decline_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CallEnd,
                                        contentDescription = stringResource(id = R.string.decline_call),
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(id = R.string.decline),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                LiquidGlassCircleButton(
                                    onClick = actions::onAcceptCall,
                                    size = 72.dp,
                                    accentTint = colors.incomingCall,
                                    useLiveBackdrop = true,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .testTag("call_accept_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = stringResource(id = R.string.accept_call),
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(id = R.string.accept),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                )
                            }
                        }
                    } else {
                        IncomingCallGlassSlider(
                            onAccept = actions::onAcceptCall,
                            onDecline = actions::onDeclineOrEndCall,
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedVisibility(
                        visible = !state.showInCallDialpad,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 32.dp,
                            blurRadius = 20.dp,
                            refractionStrength = 16.dp,
                            refractionHeight = 18.dp,
                            dispersion = 0.48f,
                            elevation = 14.dp,
                        ) {
                            val micDesc = stringResource(
                                id = if (state.isMicrophoneOff) R.string.turn_microphone_on else R.string.turn_microphone_off
                            )
                            val micShort = stringResource(
                                id = if (state.isMicrophoneOff) R.string.unmute else R.string.mute
                            )
                            val speakerDesc = if (state.supportedAudioRoutes.contains(AudioRoute.BLUETOOTH)) {
                                stringResource(id = R.string.choose_audio_route)
                            } else {
                                stringResource(id = if (state.audioRoute == AudioRoute.SPEAKER) R.string.turn_speaker_off else R.string.turn_speaker_on)
                            }
                            val speakerShort = stringResource(
                                id = if (state.audioRoute == AudioRoute.BLUETOOTH) R.string.audio_route_bluetooth else R.string.audio_route_speaker
                            )
                            val speakerIcon = when (state.audioRoute) {
                                AudioRoute.BLUETOOTH -> Icons.Rounded.BluetoothAudio
                                AudioRoute.SPEAKER -> Icons.AutoMirrored.Rounded.VolumeUp
                                else -> Icons.AutoMirrored.Rounded.VolumeUp
                            }
                            val dialpadDesc = stringResource(id = R.string.show_dialpad)
                            val dialpadShort = stringResource(id = R.string.dialpad)
                            val holdDesc = stringResource(id = if (state.isOnHold) R.string.resume_call else R.string.hold_call)
                            val addDesc = stringResource(id = R.string.call_add)
                            val swapDesc = stringResource(id = R.string.call_swap)
                            val mergeDesc = stringResource(id = R.string.call_merge)
                            val manageDesc = stringResource(id = R.string.conference_manage)
                            val manageShort = stringResource(id = R.string.conference)

                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                maxItemsInEachRow = 3,
                            ) {
                                CallControlGlassButton(
                                    icon = Icons.Rounded.MicOff,
                                    shortLabel = micShort,
                                    contentDesc = micDesc,
                                    active = state.isMicrophoneOff,
                                    enabled = !state.isCallEnded,
                                    testTag = "call_mic_button",
                                    onClick = actions::onToggleMicrophone,
                                    onLongClick = { actions.onControlLongPress(micDesc) },
                                )
                                CallControlGlassButton(
                                    icon = speakerIcon,
                                    shortLabel = speakerShort,
                                    contentDesc = speakerDesc,
                                    active = state.audioRoute != AudioRoute.EARPIECE && state.audioRoute != AudioRoute.WIRED_HEADSET,
                                    enabled = !state.isCallEnded,
                                    testTag = "call_speaker_button",
                                    onClick = actions::onAudioRouteClick,
                                    onLongClick = { actions.onControlLongPress(speakerDesc) },
                                )
                                CallControlGlassButton(
                                    icon = Icons.Rounded.Dialpad,
                                    shortLabel = dialpadShort,
                                    contentDesc = dialpadDesc,
                                    active = state.showInCallDialpad,
                                    enabled = !state.isCallEnded,
                                    testTag = "call_dialpad_button",
                                    onClick = actions::onToggleDialpad,
                                    onLongClick = { actions.onControlLongPress(dialpadDesc) },
                                )

                                if (!state.hasTwoCalls) {
                                    CallControlGlassButton(
                                        icon = Icons.Rounded.Pause,
                                        shortLabel = holdDesc,
                                        contentDesc = holdDesc,
                                        active = state.isOnHold,
                                        enabled = state.singleCallActionsEnabled && !state.isCallEnded,
                                        testTag = "call_hold_button",
                                        onClick = actions::onToggleHold,
                                        onLongClick = { actions.onControlLongPress(holdDesc) },
                                    )
                                    CallControlGlassButton(
                                        icon = Icons.Rounded.AddIcCall,
                                        shortLabel = addDesc,
                                        contentDesc = addDesc,
                                        active = false,
                                        enabled = state.singleCallActionsEnabled && !state.isCallEnded,
                                        testTag = "call_add_button",
                                        onClick = actions::onAddCall,
                                        onLongClick = { actions.onControlLongPress(addDesc) },
                                    )
                                } else {
                                    CallControlGlassButton(
                                        icon = Icons.Rounded.SwapCalls,
                                        shortLabel = swapDesc,
                                        contentDesc = swapDesc,
                                        active = false,
                                        enabled = state.twoCallActionsEnabled && !state.isCallEnded,
                                        testTag = "call_swap_button",
                                        onClick = actions::onSwapCalls,
                                        onLongClick = { actions.onControlLongPress(swapDesc) },
                                    )
                                    CallControlGlassButton(
                                        icon = Icons.AutoMirrored.Rounded.CallMerge,
                                        shortLabel = mergeDesc,
                                        contentDesc = mergeDesc,
                                        active = false,
                                        enabled = state.twoCallActionsEnabled && !state.isCallEnded,
                                        testTag = "call_merge_button",
                                        onClick = actions::onMergeCalls,
                                        onLongClick = { actions.onControlLongPress(mergeDesc) },
                                    )
                                }

                                if (state.canManageConference) {
                                    CallControlGlassButton(
                                        icon = Icons.Rounded.Groups,
                                        shortLabel = manageShort,
                                        contentDesc = manageDesc,
                                        active = false,
                                        enabled = !state.isCallEnded,
                                        testTag = "call_manage_conference_button",
                                        onClick = actions::onManageConference,
                                        onLongClick = { actions.onControlLongPress(manageDesc) },
                                    )
                                }
                            }
                        }
                    }

                    // Floating In-Call Glass Dialpad Sheet
                    AnimatedVisibility(
                        visible = state.showInCallDialpad,
                        enter = slideInVertically { it / 2 } + fadeIn(),
                        exit = slideOutVertically { it / 2 } + fadeOut(),
                    ) {
                        LiquidGlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 30.dp,
                            blurRadius = 20.dp,
                            refractionStrength = 18.dp,
                            refractionHeight = 18.dp,
                            elevation = 16.dp,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(
                                        onClick = actions::onToggleDialpad,
                                        modifier = Modifier.testTag("in_call_dialpad_close"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(id = R.string.hide_dialpad),
                                            tint = colors.textPrimary,
                                        )
                                    }
                                    Text(
                                        text = state.inCallDialpadInput,
                                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                        color = colors.textPrimary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = actions::onDialpadBackspace) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = stringResource(id = R.string.delete),
                                            tint = colors.textPrimary,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                LiquidDialpadGrid(
                                    hideNumbers = state.hideDialpadNumbers,
                                    enableHaptics = state.enableDialpadVibration,
                                    keyHeight = 52.dp,
                                    onKeyDown = { char -> actions.onDialpadKey(char) },
                                    onKeyLongPress = { char -> if (char == '0') actions.onDialpadKey('+') },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    LiquidGlassCircleButton(
                        onClick = actions::onDeclineOrEndCall,
                        size = 68.dp,
                        accentTint = colors.danger,
                        enabled = !state.isCallEnded,
                        useLiveBackdrop = true,
                        elevation = 14.dp,
                        modifier = Modifier
                            .size(68.dp)
                            .testTag("call_end_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CallEnd,
                            contentDescription = stringResource(id = R.string.end_call),
                            tint = Color.White,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
            }
        },
    ) {
        // Layer 1: Caller hero inside backdrop so floating controls refract it
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(if (state.hasTwoCalls) 76.dp else 44.dp))

            Box(contentAlignment = Alignment.Center) {
                if (isRingingActive) {
                    Box(
                        modifier = Modifier
                            .size(134.dp)
                            .graphicsLayer {
                                val outer = 1f + (pulseScale - 1f) * 1.25f
                                scaleX = outer
                                scaleY = outer
                            }
                            .clip(CircleShape)
                            .background(colors.incomingCall.copy(alpha = 0.12f))
                            .border(1.dp, colors.incomingCall.copy(alpha = 0.25f), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .graphicsLayer {
                                scaleX = pulseScale
                                scaleY = pulseScale
                            }
                            .clip(CircleShape)
                            .background(colors.incomingCall.copy(alpha = 0.22f))
                    )
                }
                ContactAvatar(
                    name = displayName,
                    photoUri = state.avatarUri,
                    size = 112.dp,
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = displayName,
                style = MaterialTheme.typography.displaySmall,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("call_caller_name"),
            )

            if (state.callerNumber.isNotBlank() && state.callerNumber != displayName) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = state.callerNumber,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (state.statusText.isNotBlank() || state.simId != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.glassSurface)
                        .border(1.dp, colors.glassBorderSubtle, RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    if (state.simId != null) {
                        val simColor = state.simColor?.let { Color(it) } ?: colors.primary
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(simColor.copy(alpha = 0.26f))
                                .border(1.dp, simColor.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "SIM ${state.simId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textPrimary,
                            )
                        }
                    }

                    Text(
                        text = state.statusText,
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = colors.textSecondary,
                        modifier = Modifier.testTag("call_status_label"),
                    )
                }
            }

            if (state.isOnHold) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.missedCall.copy(alpha = 0.20f))
                        .border(1.dp, colors.missedCall.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.call_on_hold),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.missedCall,
                    )
                }
            }
        }
    }

    if (state.showAudioRouteChooser) {
        LiquidAudioRouteDialog(
            routes = state.supportedAudioRoutes,
            selectedRoute = state.audioRoute,
            onSelect = actions::onSelectAudioRoute,
            onDismiss = actions::onDismissAudioRouteChooser,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CallControlGlassButton(
    icon: ImageVector,
    shortLabel: String,
    contentDesc: String,
    active: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val colors = LocalPhoneColors.current
    val tint = if (active) colors.onPrimary else colors.textPrimary
    val bgTint = if (active) colors.primary else colors.glassSurfaceElevated
    val borderColor = if (active) colors.primary else colors.glassBorderHighlight.copy(alpha = 0.65f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(78.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.38f },
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(bgTint)
                .border(1.dp, borderColor, CircleShape)
                .combinedClickable(
                    enabled = enabled,
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
                .testTag(testTag),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = tint,
                modifier = Modifier.size(25.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = shortLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = if (active) colors.primary else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun IncomingCallGlassSlider(
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    val colors = LocalPhoneColors.current
    val haptics = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current

    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var triggered by remember { mutableStateOf(false) }

    val knobSize = 64.dp
    val knobSizePx = with(density) { knobSize.toPx() }
    val maxTravel = ((trackWidthPx - knobSizePx) / 2f - with(density) { 10.dp.toPx() }).coerceAtLeast(1f)

    val animatedOffset by animateFloatAsState(
        targetValue = dragOffsetPx,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "swipe_knob_offset",
    )

    val chevronTransition = rememberInfiniteTransition(label = "chevrons")
    val chevronAlpha by chevronTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "chevron_alpha",
    )

    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat() },
        cornerRadius = 40.dp,
        blurRadius = 18.dp,
        refractionStrength = 16.dp,
        refractionHeight = 16.dp,
        elevation = 12.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.danger.copy(alpha = 0.24f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CallEnd,
                            contentDescription = stringResource(id = R.string.decline_call),
                            tint = colors.danger,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = null,
                        tint = colors.danger,
                        modifier = Modifier
                            .alpha(chevronAlpha)
                            .size(22.dp),
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = colors.incomingCall,
                        modifier = Modifier
                            .alpha(chevronAlpha)
                            .size(22.dp),
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.incomingCall.copy(alpha = 0.24f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = stringResource(id = R.string.accept_call),
                            tint = colors.incomingCall,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            val knobColor = when {
                dragOffsetPx > 24f -> if (isRtl) colors.danger else colors.incomingCall
                dragOffsetPx < -24f -> if (isRtl) colors.incomingCall else colors.danger
                else -> colors.primary
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                    .size(knobSize)
                    .clip(CircleShape)
                    .background(knobColor)
                    .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                    .pointerInput(maxTravel, isRtl) {
                        detectHorizontalDragGestures(
                            onDragStart = { triggered = false },
                            onDragEnd = {
                                if (!triggered) dragOffsetPx = 0f
                            },
                            onDragCancel = {
                                if (!triggered) dragOffsetPx = 0f
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                if (triggered) return@detectHorizontalDragGestures
                                val next = (dragOffsetPx + dragAmount).coerceIn(-maxTravel, maxTravel)
                                dragOffsetPx = next
                                if (next >= maxTravel * 0.82f) {
                                    triggered = true
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (isRtl) onDecline() else onAccept()
                                } else if (next <= -maxTravel * 0.82f) {
                                    triggered = true
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (isRtl) onAccept() else onDecline()
                                }
                            },
                        )
                    }
                    .testTag("incoming_call_swipe_knob"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}
