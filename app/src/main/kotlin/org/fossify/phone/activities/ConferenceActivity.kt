package org.fossify.phone.activities

import android.os.Bundle
import android.telecom.Call
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.fossify.phone.R
import org.fossify.phone.compose.screens.ConferenceParticipantUi
import org.fossify.phone.compose.screens.ConferenceScreen
import org.fossify.phone.compose.theme.PhoneLiquidTheme
import org.fossify.phone.extensions.hasCapability
import org.fossify.phone.helpers.CallManager
import org.fossify.phone.helpers.CallManagerListener
import org.fossify.phone.helpers.getCallContact
import org.fossify.phone.models.AudioRoute

class ConferenceActivity : SimpleActivity() {
    private val themeVersion = MutableStateFlow(0)
    private val participants = MutableStateFlow<List<ConferenceParticipantUi>>(emptyList())

    private val callCallback = object : CallManagerListener {
        override fun onStateChanged() {
            runOnUiThread { refreshConferenceCalls() }
        }

        override fun onAudioStateChanged(audioState: AudioRoute) = Unit

        override fun onPrimaryCallChanged(call: Call) {
            runOnUiThread { refreshConferenceCalls() }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        CallManager.addListener(callCallback)
        refreshConferenceCalls()

        setContent {
            val tv by themeVersion.collectAsStateWithLifecycle()
            val list by participants.collectAsStateWithLifecycle()

            PhoneLiquidTheme(themeVersion = tv) {
                ConferenceScreen(
                    participants = list,
                    onNavigateBack = { finish() },
                    onSplitParticipant = { participant ->
                        participant.call.splitFromConference()
                        removeParticipantLocally(participant.id)
                    },
                    onEndParticipant = { participant ->
                        participant.call.disconnect()
                        removeParticipantLocally(participant.id)
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        themeVersion.update { it + 1 }
        refreshConferenceCalls()
    }

    override fun onDestroy() {
        super.onDestroy()
        CallManager.removeListener(callCallback)
    }

    private fun refreshConferenceCalls() {
        val calls = CallManager.getConferenceCalls()
        val initial = calls.mapIndexed { idx, call ->
            val id = call.details?.telephonyCallIdCompat() ?: "call_$idx:${System.identityHashCode(call)}"
            ConferenceParticipantUi(
                id = id,
                call = call,
                name = getString(R.string.unknown_caller),
                number = call.details?.handle?.schemeSpecificPart.orEmpty(),
                photoUri = null,
                canSeparate = call.hasCapability(Call.Details.CAPABILITY_SEPARATE_FROM_CONFERENCE),
                canDisconnect = call.hasCapability(Call.Details.CAPABILITY_DISCONNECT_FROM_CONFERENCE),
            )
        }
        participants.value = initial

        calls.forEachIndexed { idx, call ->
            val id = call.details?.telephonyCallIdCompat() ?: "call_$idx:${System.identityHashCode(call)}"
            getCallContact(this, call) { contact ->
                runOnUiThread {
                    val displayName = contact.name.ifEmpty { getString(R.string.unknown_caller) }
                    participants.update { current ->
                        current.map { item ->
                            if (item.id == id) {
                                item.copy(
                                    name = displayName,
                                    number = contact.number.ifEmpty { item.number },
                                    photoUri = contact.photoUri,
                                )
                            } else {
                                item
                            }
                        }
                    }
                }
            }
        }
    }

    private fun removeParticipantLocally(id: String) {
        val remaining = participants.value.filterNot { it.id == id }
        participants.value = remaining
        if (remaining.size <= 1) {
            finish()
        }
    }

    private fun Call.Details.telephonyCallIdCompat(): String? {
        return handle?.toString()
    }
}
