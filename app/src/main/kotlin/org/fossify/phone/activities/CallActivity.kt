package org.fossify.phone.activities

import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.telecom.Call
import android.telecom.CallAudioState
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.os.postDelayed
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.fossify.commons.extensions.getFormattedDuration
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.MINUTE_SECONDS
import org.fossify.commons.helpers.isOreoMr1Plus
import org.fossify.commons.helpers.isOreoPlus
import org.fossify.phone.R
import org.fossify.phone.compose.screens.CallScreen
import org.fossify.phone.compose.screens.CallScreenActions
import org.fossify.phone.compose.screens.CallScreenState
import org.fossify.phone.compose.theme.PhoneLiquidTheme
import org.fossify.phone.extensions.audioManager
import org.fossify.phone.extensions.config
import org.fossify.phone.extensions.getAvailableSIMCardLabels
import org.fossify.phone.extensions.getCallDuration
import org.fossify.phone.extensions.getHandleToUse
import org.fossify.phone.extensions.getStateCompat
import org.fossify.phone.extensions.hasCapability
import org.fossify.phone.extensions.isConference
import org.fossify.phone.helpers.CallManager
import org.fossify.phone.helpers.CallManagerListener
import org.fossify.phone.helpers.NoCall
import org.fossify.phone.helpers.SingleCall
import org.fossify.phone.helpers.TwoCalls
import org.fossify.phone.helpers.getCallContact
import org.fossify.phone.models.AudioRoute
import org.fossify.phone.models.CallContact

class CallActivity : SimpleActivity(), CallScreenActions {
    companion object {
        fun getStartIntent(context: Context): Intent {
            return Intent(context, CallActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT or
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            }
        }
    }

    private var isSpeakerOn = false
    private var isMicrophoneOff = false
    private var isCallEnded = false
    private var callContact: CallContact? = null
    private var proximityWakeLock: PowerManager.WakeLock? = null
    private var screenOnWakeLock: PowerManager.WakeLock? = null
    private var callDuration = 0
    private val callDurationHandler = Handler(Looper.getMainLooper())

    private val themeVersion = MutableStateFlow(0)
    private val uiState = MutableStateFlow(CallScreenState())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (CallManager.getPhoneState() == NoCall) {
            finish()
            return
        }

        uiState.value = CallScreenState(
            disableSwipeToAnswer = config.disableSwipeToAnswer,
            hideDialpadNumbers = config.hideDialpadNumbers,
            enableDialpadVibration = config.dialpadVibration,
        )

        setContent {
            val tv by themeVersion.collectAsStateWithLifecycle()
            val state by uiState.collectAsStateWithLifecycle()

            BackHandler(enabled = state.showInCallDialpad) {
                uiState.update { it.copy(showInCallDialpad = false) }
            }

            PhoneLiquidTheme(themeVersion = tv) {
                CallScreen(state = state, actions = this)
            }
        }

        audioManager.mode = AudioManager.MODE_IN_CALL
        addLockScreenFlags()
        CallManager.addListener(callCallback)
        updateCallContactInfo(CallManager.getPrimaryCall())
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        updateState()
    }

    override fun onResume() {
        super.onResume()
        themeVersion.update { it + 1 }
        uiState.update {
            it.copy(
                disableSwipeToAnswer = config.disableSwipeToAnswer,
                hideDialpadNumbers = config.hideDialpadNumbers,
                enableDialpadVibration = config.dialpadVibration,
            )
        }
        updateState()
    }

    override fun onDestroy() {
        super.onDestroy()
        CallManager.removeListener(callCallback)
        callDurationHandler.removeCallbacks(updateCallDurationTask)
        disableProximitySensor()
        if (screenOnWakeLock?.isHeld == true) {
            screenOnWakeLock?.release()
        }
    }

    override fun onBackPressedCompat(): Boolean {
        if (uiState.value.showInCallDialpad) {
            uiState.update { it.copy(showInCallDialpad = false) }
            return true
        }
        val callState = CallManager.getState()
        if (callState == Call.STATE_CONNECTING || callState == Call.STATE_DIALING) {
            toast(R.string.call_is_being_connected)
            return false
        }
        return false
    }

    private fun updateCallAudioState(route: AudioRoute?) {
        if (route == null) return
        isMicrophoneOff = audioManager.isMicrophoneMute
        isSpeakerOn = route == AudioRoute.SPEAKER
        val supported = CallManager.getSupportedAudioRoutes().toList()

        uiState.update {
            it.copy(
                isMicrophoneOff = isMicrophoneOff,
                audioRoute = route,
                supportedAudioRoutes = supported,
            )
        }

        if (isSpeakerOn) {
            disableProximitySensor()
        } else {
            enableProximitySensor()
        }
    }

    private fun updateOtherPersonsInfo(avatarUri: String?) {
        val contact = callContact ?: return
        val formattedNumber = if (contact.number.isNotEmpty() && contact.number != contact.name) {
            if (contact.numberLabel.isNotEmpty()) "${contact.number} - ${contact.numberLabel}" else contact.number
        } else {
            ""
        }

        uiState.update {
            it.copy(
                callerName = contact.name.ifEmpty { getString(R.string.unknown_caller) },
                callerNumber = formattedNumber,
                avatarUri = avatarUri,
            )
        }
    }

    private fun getContactNameOrNumber(contact: CallContact): String {
        return contact.name.ifEmpty {
            contact.number.ifEmpty { getString(R.string.unknown_caller) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun checkCalledSIMCard() {
        try {
            val simLabels = getAvailableSIMCardLabels()
            if (simLabels.size > 1) {
                val primaryHandle = CallManager.getPrimaryCall()?.details?.accountHandle
                val matched = simLabels.firstOrNull { it.handle == primaryHandle }
                if (matched != null) {
                    uiState.update {
                        it.copy(simId = matched.id, simColor = matched.color)
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun updateCallState(call: Call) {
        val state = call.getStateCompat()
        when (state) {
            Call.STATE_RINGING -> {
                uiState.update { it.copy(isIncomingRinging = true) }
            }
            Call.STATE_ACTIVE -> {
                enableProximitySensor()
                uiState.update { it.copy(isIncomingRinging = false) }
                callDurationHandler.removeCallbacks(updateCallDurationTask)
                callDurationHandler.post(updateCallDurationTask)
            }
            Call.STATE_DISCONNECTED -> endCall()
            Call.STATE_CONNECTING, Call.STATE_DIALING -> {
                enableProximitySensor()
                uiState.update { it.copy(isIncomingRinging = false) }
            }
            Call.STATE_SELECT_PHONE_ACCOUNT -> showPhoneAccountPicker()
        }

        val statusTextId = when (state) {
            Call.STATE_RINGING -> R.string.is_calling
            Call.STATE_CONNECTING, Call.STATE_DIALING -> R.string.dialing
            else -> 0
        }

        uiState.update {
            it.copy(
                statusText = if (statusTextId != 0) getString(statusTextId) else it.statusText,
                canManageConference = !isCallEnded && call.hasCapability(Call.Details.CAPABILITY_MANAGE_CONFERENCE),
                twoCallActionsEnabled = !isCallEnded && state == Call.STATE_ACTIVE,
                isOnHold = state == Call.STATE_HOLDING,
            )
        }
    }

    private fun updateState() {
        when (val phoneState = CallManager.getPhoneState()) {
            is SingleCall -> {
                updateCallState(phoneState.call)
                updateCallOnHoldState(null)
                val state = phoneState.call.getStateCompat()
                val singleEnabled = !isCallEnded && (
                    state == Call.STATE_ACTIVE ||
                        state == Call.STATE_DISCONNECTED ||
                        state == Call.STATE_DISCONNECTING ||
                        state == Call.STATE_HOLDING
                    )
                uiState.update { it.copy(singleCallActionsEnabled = singleEnabled) }
            }
            is TwoCalls -> {
                updateCallState(phoneState.active)
                updateCallOnHoldState(phoneState.onHold)
            }
            is NoCall -> Unit
        }
        updateCallAudioState(CallManager.getCallAudioRoute())
    }

    private fun updateCallOnHoldState(holdCall: Call?) {
        val hasCallOnHold = holdCall != null
        if (hasCallOnHold) {
            getCallContact(applicationContext, holdCall) { contact ->
                runOnUiThread {
                    uiState.update { it.copy(onHoldCallerName = getContactNameOrNumber(contact)) }
                }
            }
        }
        uiState.update { it.copy(hasTwoCalls = hasCallOnHold) }
    }

    private fun updateCallContactInfo(call: Call?) {
        getCallContact(applicationContext, call) { contact ->
            if (call != CallManager.getPrimaryCall()) {
                return@getCallContact
            }
            callContact = contact
            val avatar = if (call?.isConference() != true) contact.photoUri else null
            runOnUiThread {
                updateOtherPersonsInfo(avatar)
                checkCalledSIMCard()
            }
        }
    }

    private fun showPhoneAccountPicker() {
        val contact = callContact ?: return
        getHandleToUse(intent, contact.number) { handle ->
            CallManager.getPrimaryCall()?.phoneAccountSelected(handle, false)
        }
    }

    private fun endCall() {
        CallManager.reject()
        disableProximitySensor()

        if (isCallEnded) {
            safeFinishAndRemoveTask()
            return
        }

        try {
            audioManager.mode = AudioManager.MODE_NORMAL
        } catch (_: Exception) {
        }

        isCallEnded = true
        runOnUiThread {
            if (callDuration > 0) {
                uiState.update {
                    it.copy(
                        isCallEnded = true,
                        showAudioRouteChooser = false,
                        statusText = "${callDuration.getFormattedDuration()} (${getString(R.string.call_ended)})",
                    )
                }
                Handler(mainLooper).postDelayed(3000) {
                    safeFinishAndRemoveTask()
                }
            } else {
                uiState.update {
                    it.copy(
                        isCallEnded = true,
                        showAudioRouteChooser = false,
                        statusText = getString(R.string.call_ended),
                    )
                }
                finish()
            }
        }
    }

    private fun safeFinishAndRemoveTask() {
        try {
            if (intent != null) finishAndRemoveTask() else finish()
        } catch (_: Exception) {
            finish()
        }
    }

    private val callCallback = object : CallManagerListener {
        override fun onStateChanged() {
            runOnUiThread { updateState() }
        }

        override fun onAudioStateChanged(audioState: AudioRoute) {
            runOnUiThread { updateCallAudioState(audioState) }
        }

        override fun onPrimaryCallChanged(call: Call) {
            callDurationHandler.removeCallbacks(updateCallDurationTask)
            updateCallContactInfo(call)
            runOnUiThread { updateState() }
        }
    }

    private val updateCallDurationTask = object : Runnable {
        override fun run() {
            callDuration = CallManager.getPrimaryCall().getCallDuration()
            if (!isCallEnded) {
                uiState.update { it.copy(statusText = callDuration.getFormattedDuration()) }
                callDurationHandler.postDelayed(this, 1000)
            }
        }
    }

    @SuppressLint("NewApi")
    private fun addLockScreenFlags() {
        if (isOreoMr1Plus()) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        if (isOreoPlus()) {
            (getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD)
        }

        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            @Suppress("DEPRECATION")
            screenOnWakeLock = powerManager.newWakeLock(PowerManager.FULL_WAKE_LOCK, "org.fossify.phone:full_wake_lock")
            screenOnWakeLock?.acquire(5 * 1000L)
        } catch (_: Exception) {
        }
    }

    private fun enableProximitySensor() {
        if (!config.disableProximitySensor && (proximityWakeLock == null || proximityWakeLock?.isHeld == false)) {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            proximityWakeLock = powerManager.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "org.fossify.phone:wake_lock")
            proximityWakeLock?.acquire(60 * MINUTE_SECONDS * 1000L)
        }
    }

    private fun disableProximitySensor() {
        if (proximityWakeLock?.isHeld == true) {
            proximityWakeLock?.release()
        }
    }

    // CallScreenActions
    override fun onAcceptCall() {
        CallManager.accept()
    }

    override fun onDeclineOrEndCall() {
        endCall()
    }

    override fun onToggleMicrophone() {
        isMicrophoneOff = !isMicrophoneOff
        audioManager.isMicrophoneMute = isMicrophoneOff
        CallManager.inCallService?.setMuted(isMicrophoneOff)
        uiState.update { it.copy(isMicrophoneOff = isMicrophoneOff) }
    }

    override fun onAudioRouteClick() {
        val supported = CallManager.getSupportedAudioRoutes()
        if (supported.contains(AudioRoute.BLUETOOTH)) {
            uiState.update { it.copy(supportedAudioRoutes = supported.sortedByDescending { r -> r.route }, showAudioRouteChooser = true) }
        } else {
            val nextRoute = if (isSpeakerOn) CallAudioState.ROUTE_WIRED_OR_EARPIECE else CallAudioState.ROUTE_SPEAKER
            CallManager.setAudioRoute(nextRoute)
        }
    }

    override fun onSelectAudioRoute(route: AudioRoute) {
        CallManager.setAudioRoute(route.route)
        uiState.update { it.copy(showAudioRouteChooser = false) }
    }

    override fun onDismissAudioRouteChooser() {
        uiState.update { it.copy(showAudioRouteChooser = false) }
    }

    override fun onToggleDialpad() {
        uiState.update { it.copy(showInCallDialpad = !it.showInCallDialpad) }
    }

    override fun onToggleHold() {
        val onHold = CallManager.toggleHold()
        uiState.update { it.copy(isOnHold = onHold) }
    }

    override fun onAddCall() {
        Intent(applicationContext, DialpadActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)
            startActivity(this)
        }
    }

    override fun onSwapCalls() {
        CallManager.swap()
    }

    override fun onMergeCalls() {
        CallManager.merge()
    }

    override fun onManageConference() {
        startActivity(Intent(this, ConferenceActivity::class.java))
    }

    override fun onDialpadKey(char: Char) {
        CallManager.keypad(char)
        uiState.update { it.copy(inCallDialpadInput = it.inCallDialpadInput + char) }
    }

    override fun onDialpadBackspace() {
        uiState.update { it.copy(inCallDialpadInput = it.inCallDialpadInput.dropLast(1)) }
    }

    override fun onDialpadClear() {
        uiState.update { it.copy(inCallDialpadInput = "") }
    }

    override fun onControlLongPress(description: String) {
        if (description.isNotEmpty()) {
            toast(description)
        }
    }
}
