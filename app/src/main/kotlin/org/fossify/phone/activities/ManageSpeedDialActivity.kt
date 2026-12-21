package org.fossify.phone.activities

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.helpers.ContactsHelper
import org.fossify.commons.helpers.MyContactsContentProvider
import org.fossify.commons.models.PhoneNumber
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.compose.screens.ManageSpeedDialScreen
import org.fossify.phone.compose.screens.ManageSpeedDialScreenState
import org.fossify.phone.compose.theme.PhoneLiquidTheme
import org.fossify.phone.extensions.config
import org.fossify.phone.models.SpeedDial

class ManageSpeedDialActivity : SimpleActivity() {
    private val themeVersion = MutableStateFlow(0)
    private val uiState = MutableStateFlow(ManageSpeedDialScreenState())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        uiState.value = ManageSpeedDialScreenState(
            speedDialValues = config.getSpeedDialValues().toList(),
        )

        setContent {
            val tv by themeVersion.collectAsStateWithLifecycle()
            val state by uiState.collectAsStateWithLifecycle()

            PhoneLiquidTheme(themeVersion = tv) {
                ManageSpeedDialScreen(
                    state = state,
                    onNavigateBack = { finish() },
                    onAssignSpeedDial = { slotId, displayName, phoneNumber ->
                        assignSpeedDial(slotId, displayName, phoneNumber)
                    },
                    onRemoveSpeedDial = { slotId ->
                        removeSpeedDialSlot(slotId)
                    },
                )
            }
        }

        ContactsHelper(this).getContacts(showOnlyContactsWithNumbers = true) { contacts ->
            val combined = ArrayList<Contact>(contacts)
            val privateCursor = getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true)
            val privateContacts = MyContactsContentProvider.getContacts(this, privateCursor)
            combined.addAll(privateContacts)
            combined.sort()
            uiState.update { it.copy(allContacts = combined) }
        }
    }

    override fun onResume() {
        super.onResume()
        themeVersion.update { it + 1 }
    }

    override fun onStop() {
        super.onStop()
        config.speedDial = Gson().toJson(uiState.value.speedDialValues)
    }

    private fun assignSpeedDial(slotId: Int, displayName: String, phoneNumber: PhoneNumber) {
        uiState.update { current ->
            val updated = current.speedDialValues.map { slot ->
                if (slot.id == slotId) {
                    slot.copy(
                        displayName = displayName,
                        number = phoneNumber.value,
                        type = phoneNumber.type,
                        label = phoneNumber.label,
                    )
                } else {
                    slot
                }
            }
            config.speedDial = Gson().toJson(updated)
            current.copy(speedDialValues = updated)
        }
    }

    private fun removeSpeedDialSlot(slotId: Int) {
        uiState.update { current ->
            val updated = current.speedDialValues.map { slot ->
                if (slot.id == slotId) {
                    slot.copy(
                        displayName = "",
                        number = "",
                        type = null,
                        label = null,
                    )
                } else {
                    slot
                }
            }
            config.speedDial = Gson().toJson(updated)
            current.copy(speedDialValues = updated)
        }
    }
}
