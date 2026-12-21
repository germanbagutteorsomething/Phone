package org.fossify.phone.compose.components

import android.provider.CallLog.Calls
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.ColorUtils
import org.fossify.commons.extensions.formatDateOrTime
import org.fossify.commons.extensions.formatSecondsToShortTimeString
import org.fossify.commons.helpers.SORT_BY_CUSTOM
import org.fossify.commons.helpers.SORT_BY_DATE_CREATED
import org.fossify.commons.helpers.SORT_BY_FIRST_NAME
import org.fossify.commons.helpers.SORT_BY_FULL_NAME
import org.fossify.commons.helpers.SORT_BY_MIDDLE_NAME
import org.fossify.commons.helpers.SORT_BY_SURNAME
import org.fossify.commons.helpers.SORT_DESCENDING
import org.fossify.commons.helpers.TAB_CALL_HISTORY
import org.fossify.commons.helpers.TAB_CONTACTS
import org.fossify.commons.helpers.TAB_FAVORITES
import org.fossify.commons.models.contacts.Contact
import org.fossify.commons.models.contacts.ContactSource
import org.fossify.phone.R
import org.fossify.phone.compose.glass.LiquidGlassCard
import org.fossify.phone.compose.theme.LocalPhoneColors
import org.fossify.phone.helpers.ALL_TABS_MASK
import org.fossify.phone.models.AudioRoute
import org.fossify.phone.models.RecentCall

@Composable
fun LiquidGlassDialogShell(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String? = null,
    onConfirm: (() -> Unit)? = null,
    dismissText: String? = stringResource(id = R.string.cancel),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalPhoneColors.current
    val baseArgb = colors.background.toArgb()
    val panelTop = remember(colors.isDark, baseArgb) {
        Color(
            ColorUtils.blendARGB(
                baseArgb,
                if (colors.isDark) 0xFF202D45.toInt() else android.graphics.Color.WHITE,
                if (colors.isDark) 0.72f else 0.90f,
            )
        )
    }
    val panelBottom = remember(colors.isDark, baseArgb) {
        Color(
            ColorUtils.blendARGB(
                baseArgb,
                if (colors.isDark) 0xFF131C2E.toInt() else 0xFFF0F5FF.toInt(),
                if (colors.isDark) 0.85f else 0.92f,
            )
        )
    }
    val shape = RoundedCornerShape(28.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .clip(shape)
                .background(Brush.linearGradient(listOf(panelTop, panelBottom)))
                .border(
                    BorderStroke(
                        1.dp,
                        Brush.linearGradient(listOf(colors.glassBorderHighlight, colors.glassBorderSubtle)),
                    ),
                    shape,
                )
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(14.dp))

            content()

            if (confirmText != null || dismissText != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (dismissText != null) {
                        TextButton(onClick = onDismiss) {
                            Text(text = dismissText, color = colors.textSecondary)
                        }
                    }
                    if (confirmText != null && onConfirm != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(onClick = onConfirm) {
                            Text(
                                text = confirmText,
                                color = colors.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

data class RadioChoice<T>(
    val value: T,
    val label: String,
)

@Composable
fun <T> LiquidRadioDialog(
    title: String,
    items: List<RadioChoice<T>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalPhoneColors.current
    LiquidGlassDialogShell(
        title = title,
        onDismiss = onDismiss,
        dismissText = stringResource(id = R.string.cancel),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(items) { item ->
                val isSelected = item.value == selectedValue
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onSelect(item.value)
                            onDismiss()
                        }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(
                            selectedColor = colors.primary,
                            unselectedColor = colors.textSecondary,
                        ),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textPrimary,
                    )
                }
            }
        }
    }
}

@Composable
fun LiquidConfirmationDialog(
    title: String,
    message: String,
    confirmText: String = stringResource(id = R.string.ok),
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalPhoneColors.current
    LiquidGlassDialogShell(
        title = title,
        onDismiss = onDismiss,
        confirmText = confirmText,
        onConfirm = {
            onConfirm()
            onDismiss()
        },
        dismissText = stringResource(id = R.string.cancel),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textSecondary,
        )
    }
}

@Composable
fun LiquidSortingDialog(
    currentSorting: Int,
    isCustomOrderSelected: Boolean,
    showCustomSorting: Boolean,
    onConfirm: (newSorting: Int, customSelected: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalPhoneColors.current
    val initialKey = when {
        showCustomSorting && isCustomOrderSelected -> SORT_BY_CUSTOM
        currentSorting and SORT_BY_FIRST_NAME != 0 -> SORT_BY_FIRST_NAME
        currentSorting and SORT_BY_MIDDLE_NAME != 0 -> SORT_BY_MIDDLE_NAME
        currentSorting and SORT_BY_SURNAME != 0 -> SORT_BY_SURNAME
        currentSorting and SORT_BY_FULL_NAME != 0 -> SORT_BY_FULL_NAME
        else -> SORT_BY_DATE_CREATED
    }
    var selectedKey by remember { mutableIntStateOf(initialKey) }
    var descending by remember { mutableStateOf(currentSorting and SORT_DESCENDING != 0) }

    val sortOptions = buildList {
        add(RadioChoice(SORT_BY_FIRST_NAME, stringResource(id = R.string.first_name)))
        add(RadioChoice(SORT_BY_MIDDLE_NAME, stringResource(id = R.string.middle_name)))
        add(RadioChoice(SORT_BY_SURNAME, stringResource(id = R.string.surname)))
        add(RadioChoice(SORT_BY_FULL_NAME, stringResource(id = R.string.full_name)))
        add(RadioChoice(SORT_BY_DATE_CREATED, stringResource(id = R.string.date_created)))
        if (showCustomSorting) {
            add(RadioChoice(SORT_BY_CUSTOM, stringResource(id = R.string.custom)))
        }
    }

    LiquidGlassDialogShell(
        title = stringResource(id = R.string.sort_by),
        onDismiss = onDismiss,
        confirmText = stringResource(id = R.string.ok),
        onConfirm = {
            if (showCustomSorting && selectedKey == SORT_BY_CUSTOM) {
                onConfirm(currentSorting, true)
            } else {
                val finalSorting = if (descending) selectedKey or SORT_DESCENDING else selectedKey
                onConfirm(finalSorting, false)
            }
            onDismiss()
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            sortOptions.forEach { option ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedKey = option.value }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = selectedKey == option.value,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(
                            selectedColor = colors.primary,
                            unselectedColor = colors.textSecondary,
                        ),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textPrimary,
                    )
                }
            }

            if (selectedKey != SORT_BY_CUSTOM) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = colors.glassBorderSubtle,
                )
                listOf(
                    false to stringResource(id = R.string.ascending),
                    true to stringResource(id = R.string.descending),
                ).forEach { (isDesc, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { descending = isDesc }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = descending == isDesc,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = colors.primary,
                                unselectedColor = colors.textSecondary,
                            ),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiquidFilterSourcesDialog(
    sources: List<ContactSource>,
    initiallySelectedKeys: Set<String>,
    onConfirm: (selectedSources: List<ContactSource>) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalPhoneColors.current
    val checkedMap = remember(sources, initiallySelectedKeys) {
        mutableStateMapOf<String, Boolean>().apply {
            sources.forEach { source ->
                put(source.getFullIdentifier(), initiallySelectedKeys.contains(source.getFullIdentifier()))
            }
        }
    }

    LiquidGlassDialogShell(
        title = stringResource(id = R.string.filter),
        onDismiss = onDismiss,
        confirmText = stringResource(id = R.string.ok),
        onConfirm = {
            val selected = sources.filter { checkedMap[it.getFullIdentifier()] == true }
            onConfirm(selected)
            onDismiss()
        },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            itemsIndexed(sources, key = { index, src -> "${src.getFullIdentifier()}_$index" }) { _, source ->
                val key = source.getFullIdentifier()
                val checked = checkedMap[key] == true
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { checkedMap[key] = !checked }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = null,
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.primary,
                            uncheckedColor = colors.textSecondary,
                        ),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (source.count >= 0) "${source.publicName} (${source.count})" else source.publicName,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun LiquidManageVisibleTabsDialog(
    initialMask: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalPhoneColors.current
    var showContacts by remember { mutableStateOf(initialMask and TAB_CONTACTS != 0) }
    var showFavorites by remember { mutableStateOf(initialMask and TAB_FAVORITES != 0) }
    var showRecents by remember { mutableStateOf(initialMask and TAB_CALL_HISTORY != 0) }

    LiquidGlassDialogShell(
        title = stringResource(id = R.string.manage_shown_tabs),
        onDismiss = onDismiss,
        confirmText = stringResource(id = R.string.ok),
        onConfirm = {
            var mask = 0
            if (showContacts) mask += TAB_CONTACTS
            if (showFavorites) mask += TAB_FAVORITES
            if (showRecents) mask += TAB_CALL_HISTORY
            if (mask == 0) mask = ALL_TABS_MASK
            onConfirm(mask)
            onDismiss()
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                Triple(stringResource(id = R.string.contacts_tab), showContacts) { v: Boolean -> showContacts = v },
                Triple(stringResource(id = R.string.favorites_tab), showFavorites) { v: Boolean -> showFavorites = v },
                Triple(stringResource(id = R.string.call_history_tab), showRecents) { v: Boolean -> showRecents = v },
            ).forEach { (label, checked, setter) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { setter(!checked) }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = null,
                        colors = CheckboxDefaults.colors(
                            checkedColor = colors.primary,
                            uncheckedColor = colors.textSecondary,
                        ),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textPrimary,
                    )
                }
            }
        }
    }
}

@Composable
fun LiquidExportCallHistoryDialog(
    initialFilename: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalPhoneColors.current
    var filename by remember { mutableStateOf(initialFilename) }

    LiquidGlassDialogShell(
        title = stringResource(id = R.string.export_call_history),
        onDismiss = onDismiss,
        confirmText = stringResource(id = R.string.ok),
        onConfirm = {
            val cleaned = filename.trim()
            if (cleaned.isNotEmpty()) {
                onConfirm(cleaned)
                onDismiss()
            }
        },
    ) {
        OutlinedTextField(
            value = filename,
            onValueChange = { filename = it },
            singleLine = true,
            label = { Text(text = stringResource(id = R.string.filename)) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("export_filename_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.glassBorderSubtle,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                focusedLabelColor = colors.primary,
                unfocusedLabelColor = colors.textSecondary,
            ),
        )
    }
}

@Composable
fun LiquidSelectContactDialog(
    contacts: List<Contact>,
    onSelect: (Contact) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalPhoneColors.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(contacts, query) {
        val q = query.trim()
        if (q.isEmpty()) contacts else contacts.filter {
            it.getNameToDisplay().contains(q, ignoreCase = true) || it.doesContainPhoneNumber(q)
        }
    }

    LiquidGlassDialogShell(
        title = stringResource(id = R.string.choose_contact),
        onDismiss = onDismiss,
        dismissText = stringResource(id = R.string.cancel),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text(text = stringResource(id = R.string.search)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = colors.textSecondary,
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(id = R.string.delete),
                            tint = colors.textSecondary,
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.glassBorderSubtle,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
            ),
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(filtered, key = { index, contact -> "${contact.rawId}_$index" }) { _, contact ->
                LiquidGlassCard(
                    cornerRadius = 16.dp,
                    onClick = {
                        onSelect(contact)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ContactAvatar(
                            name = contact.getNameToDisplay(),
                            photoUri = contact.photoUri,
                            size = 40.dp,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = contact.getNameToDisplay(),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val primaryNum = contact.phoneNumbers.firstOrNull()?.value.orEmpty()
                            if (primaryNum.isNotEmpty()) {
                                Text(
                                    text = primaryNum,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiquidShowGroupedCallsDialog(
    recentCalls: List<RecentCall>,
    onCallClick: (RecentCall) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalPhoneColors.current

    LiquidGlassDialogShell(
        title = stringResource(id = R.string.show_call_details),
        onDismiss = onDismiss,
        dismissText = stringResource(id = R.string.close),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(recentCalls, key = { index, call -> "${call.id}_$index" }) { _, call ->
                val icon = when (call.type) {
                    Calls.OUTGOING_TYPE -> Icons.AutoMirrored.Rounded.CallMade
                    Calls.MISSED_TYPE -> Icons.AutoMirrored.Rounded.CallMissed
                    else -> Icons.AutoMirrored.Rounded.CallReceived
                }
                val iconColor = when (call.type) {
                    Calls.OUTGOING_TYPE -> colors.outgoingCall
                    Calls.MISSED_TYPE -> colors.missedCall
                    else -> colors.incomingCall
                }

                LiquidGlassCard(
                    cornerRadius = 16.dp,
                    onClick = {
                        onCallClick(call)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconColor,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = call.startTS.formatDateOrTime(context, hideTimeOnOtherDays = false, showCurrentYear = false),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = call.phoneNumber,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                        if (call.duration > 0) {
                            Text(
                                text = context.formatSecondsToShortTimeString(call.duration),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiquidAudioRouteDialog(
    routes: List<AudioRoute>,
    selectedRoute: AudioRoute?,
    onSelect: (AudioRoute) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalPhoneColors.current
    LiquidGlassDialogShell(
        title = stringResource(id = R.string.choose_audio_route),
        onDismiss = onDismiss,
        dismissText = stringResource(id = R.string.cancel),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            routes.forEach { route ->
                val isSelected = route == selectedRoute
                val icon = when (route) {
                    AudioRoute.SPEAKER -> Icons.AutoMirrored.Rounded.VolumeUp
                    AudioRoute.BLUETOOTH -> Icons.Rounded.BluetoothAudio
                    AudioRoute.WIRED_HEADSET -> Icons.Rounded.HeadsetMic
                    AudioRoute.EARPIECE, AudioRoute.WIRED_OR_EARPIECE -> Icons.Rounded.PhoneInTalk
                }
                LiquidGlassCard(
                    cornerRadius = 16.dp,
                    selected = isSelected,
                    onClick = {
                        onSelect(route)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isSelected) colors.primary else colors.textPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(id = route.stringRes),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                    }
                }
            }
        }
    }
}
