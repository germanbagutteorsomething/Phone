package org.fossify.phone.compose.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.fossify.commons.extensions.getPhoneNumberTypeText
import org.fossify.commons.models.PhoneNumber
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.R
import org.fossify.phone.compose.components.LiquidRadioDialog
import org.fossify.phone.compose.components.LiquidSelectContactDialog
import org.fossify.phone.compose.components.LiquidTopBar
import org.fossify.phone.compose.components.RadioChoice
import org.fossify.phone.compose.glass.LiquidGlassBackdropContainer
import org.fossify.phone.compose.glass.LiquidGlassCard
import org.fossify.phone.compose.theme.LocalPhoneColors
import org.fossify.phone.models.SpeedDial

data class ManageSpeedDialScreenState(
    val speedDialValues: List<SpeedDial> = emptyList(),
    val allContacts: List<Contact> = emptyList(),
)

@Composable
fun ManageSpeedDialScreen(
    state: ManageSpeedDialScreenState,
    onNavigateBack: () -> Unit,
    onAssignSpeedDial: (slotId: Int, displayName: String, phoneNumber: PhoneNumber) -> Unit,
    onRemoveSpeedDial: (slotId: Int) -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalPhoneColors.current
    var pickingSlot by remember { mutableStateOf<SpeedDial?>(null) }
    var multiNumberChoice by remember { mutableStateOf<Pair<SpeedDial, Contact>?>(null) }
    val topPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp

    LiquidGlassBackdropContainer(
        modifier = Modifier.fillMaxSize(),
        animateOrbs = false,
        overlay = {
            LiquidTopBar(
                title = stringResource(id = R.string.manage_speed_dial),
                onNavigateBack = onNavigateBack,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = topPadding,
                    bottom = 28.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(state.speedDialValues, key = { index, slot -> "${slot.id}_$index" }) { _, slot ->
                    val isConfigured = slot.isValid()
                    LiquidGlassCard(
                        cornerRadius = 22.dp,
                        onClick = {
                            if (state.allContacts.isNotEmpty()) {
                                pickingSlot = slot
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("speed_dial_slot_${slot.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isConfigured) colors.primary.copy(alpha = 0.22f)
                                        else colors.glassSurfaceElevated
                                    )
                                    .border(
                                        1.dp,
                                        if (isConfigured) colors.primary.copy(alpha = 0.45f) else colors.glassBorderSubtle,
                                        CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = slot.id.toString(),
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isConfigured) colors.primary else colors.textSecondary,
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                if (isConfigured) {
                                    Text(
                                        text = slot.getName(context),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = slot.number,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                } else {
                                    Text(
                                        text = stringResource(id = R.string.choose_contact),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            if (isConfigured) {
                                IconButton(
                                    onClick = { onRemoveSpeedDial(slot.id) },
                                    modifier = Modifier.testTag("speed_dial_remove_${slot.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(id = R.string.delete),
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pickingSlot?.let { slot ->
        LiquidSelectContactDialog(
            contacts = state.allContacts,
            onSelect = { contact ->
                if (contact.phoneNumbers.size > 1) {
                    multiNumberChoice = slot to contact
                } else {
                    contact.phoneNumbers.firstOrNull()?.let { phone ->
                        onAssignSpeedDial(slot.id, contact.getNameToDisplay(), phone)
                    }
                }
                pickingSlot = null
            },
            onDismiss = { pickingSlot = null },
        )
    }

    multiNumberChoice?.let { (slot, contact) ->
        val choices = remember(contact) {
            contact.phoneNumbers.map { item ->
                RadioChoice(
                    value = item,
                    label = "${item.value} (${context.getPhoneNumberTypeText(item.type, item.label)})",
                )
            }
        }
        val selectedPhone = contact.phoneNumbers.firstOrNull { it.value == slot.number } ?: contact.phoneNumbers.first()
        LiquidRadioDialog(
            title = contact.getNameToDisplay(),
            items = choices,
            selectedValue = selectedPhone,
            onSelect = { chosen ->
                onAssignSpeedDial(slot.id, contact.getNameToDisplay(), chosen)
                multiNumberChoice = null
            },
            onDismiss = { multiNumberChoice = null },
        )
    }
}
