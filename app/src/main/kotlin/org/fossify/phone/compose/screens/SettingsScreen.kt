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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GroupWork
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneEnabled
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material.icons.rounded.SettingsPhone
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.fossify.commons.helpers.FONT_SIZE_EXTRA_LARGE
import org.fossify.commons.helpers.FONT_SIZE_LARGE
import org.fossify.commons.helpers.FONT_SIZE_MEDIUM
import org.fossify.commons.helpers.FONT_SIZE_SMALL
import org.fossify.commons.helpers.ON_CLICK_CALL_CONTACT
import org.fossify.commons.helpers.ON_CLICK_VIEW_CONTACT
import org.fossify.commons.helpers.TAB_CALL_HISTORY
import org.fossify.commons.helpers.TAB_CONTACTS
import org.fossify.commons.helpers.TAB_FAVORITES
import org.fossify.commons.helpers.TAB_LAST_USED
import org.fossify.phone.R
import org.fossify.phone.compose.components.LiquidExportCallHistoryDialog
import org.fossify.phone.compose.components.LiquidManageVisibleTabsDialog
import org.fossify.phone.compose.components.LiquidRadioDialog
import org.fossify.phone.compose.components.LiquidTopBar
import org.fossify.phone.compose.components.RadioChoice
import org.fossify.phone.compose.glass.LiquidGlassBackdropContainer
import org.fossify.phone.compose.glass.LiquidGlassCard
import org.fossify.phone.compose.theme.LocalPhoneColors

data class SettingsScreenState(
    val canLaunchAccountsConfiguration: Boolean = false,
    val showUseEnglish: Boolean = false,
    val useEnglish: Boolean = false,
    val showLanguage: Boolean = false,
    val languageName: String = "",
    val showBlockedNumbers: Boolean = true,
    val fontSizeValue: Int = FONT_SIZE_MEDIUM,
    val fontSizeText: String = "",
    val startNameWithSurname: Boolean = false,
    val formatPhoneNumbers: Boolean = true,
    val visibleTabsMask: Int = 0,
    val defaultTabValue: Int = TAB_LAST_USED,
    val defaultTabText: String = "",
    val onContactClickValue: Int = ON_CLICK_VIEW_CONTACT,
    val onContactClickText: String = "",
    val openDialpadAtLaunch: Boolean = false,
    val groupSubsequentCalls: Boolean = true,
    val showCallConfirmation: Boolean = false,
    val disableProximitySensor: Boolean = false,
    val disableSwipeToAnswer: Boolean = false,
    val alwaysShowFullscreen: Boolean = false,
    val hideDialpadNumbers: Boolean = false,
    val dialpadVibration: Boolean = true,
    val dialpadBeeps: Boolean = true,
)

interface SettingsScreenActions {
    fun onNavigateBack()
    fun onLaunchAccountsConfiguration()
    fun onCustomizeColors()
    fun onToggleUseEnglish(enabled: Boolean)
    fun onChangeLanguage()
    fun onManageBlockedNumbers()
    fun onChangeDateTimeFormat()
    fun onSelectFontSize(fontSize: Int)
    fun onToggleStartNameWithSurname(enabled: Boolean)
    fun onToggleFormatPhoneNumbers(enabled: Boolean)
    fun onSaveVisibleTabs(mask: Int)
    fun onSelectDefaultTab(tab: Int)
    fun onSelectOnContactClick(action: Int)
    fun onToggleOpenDialpadAtLaunch(enabled: Boolean)
    fun onToggleGroupSubsequentCalls(enabled: Boolean)
    fun onToggleShowCallConfirmation(enabled: Boolean)
    fun onToggleDisableProximitySensor(enabled: Boolean)
    fun onToggleDisableSwipeToAnswer(enabled: Boolean)
    fun onToggleAlwaysShowFullscreen(enabled: Boolean)
    fun onManageSpeedDial()
    fun onToggleHideDialpadNumbers(enabled: Boolean)
    fun onToggleDialpadVibration(enabled: Boolean)
    fun onToggleDialpadBeeps(enabled: Boolean)
    fun onExportCallHistory(filename: String)
    fun onImportCallHistory()
}

private enum class SettingsDialog {
    NONE,
    FONT_SIZE,
    MANAGE_TABS,
    DEFAULT_TAB,
    ON_CONTACT_CLICK,
    EXPORT_CALLS,
}

@Composable
fun SettingsScreen(
    state: SettingsScreenState,
    actions: SettingsScreenActions,
) {
    val colors = LocalPhoneColors.current
    var activeDialog by remember { mutableStateOf(SettingsDialog.NONE) }
    val topPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp

    LiquidGlassBackdropContainer(
        modifier = Modifier.fillMaxSize(),
        animateOrbs = false,
        overlay = {
            LiquidTopBar(
                title = stringResource(id = R.string.settings),
                onNavigateBack = actions::onNavigateBack,
                modifier = Modifier.align(Alignment.TopCenter),
                actions = {
                    if (state.canLaunchAccountsConfiguration) {
                        IconButton(
                            onClick = actions::onLaunchAccountsConfiguration,
                            modifier = Modifier.testTag("settings_calling_accounts_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SettingsPhone,
                                contentDescription = stringResource(id = R.string.calling_accounts),
                                tint = colors.textPrimary,
                            )
                        }
                    }
                },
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
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Color Customization
                item {
                    SettingsSectionTitle(text = stringResource(id = R.string.color_customization))
                }
                item {
                    SettingsActionCard(
                        icon = Icons.Rounded.Palette,
                        title = stringResource(id = R.string.customize_colors),
                        onClick = actions::onCustomizeColors,
                        testTag = "settings_customize_colors",
                    )
                }

                // General Settings
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingsSectionTitle(text = stringResource(id = R.string.general_settings))
                }
                if (state.showUseEnglish) {
                    item {
                        SettingsSwitchCard(
                            icon = Icons.Rounded.Language,
                            title = stringResource(id = R.string.use_english_language),
                            checked = state.useEnglish,
                            onCheckedChange = actions::onToggleUseEnglish,
                            testTag = "settings_use_english",
                        )
                    }
                }
                if (state.showLanguage) {
                    item {
                        SettingsActionCard(
                            icon = Icons.Rounded.Language,
                            title = stringResource(id = R.string.language),
                            subtitle = state.languageName,
                            onClick = actions::onChangeLanguage,
                            testTag = "settings_language",
                        )
                    }
                }
                if (state.showBlockedNumbers) {
                    item {
                        SettingsActionCard(
                            icon = Icons.Rounded.Block,
                            title = stringResource(id = R.string.manage_blocked_numbers),
                            onClick = actions::onManageBlockedNumbers,
                            testTag = "settings_blocked_numbers",
                        )
                    }
                }
                item {
                    SettingsActionCard(
                        icon = Icons.Rounded.Schedule,
                        title = stringResource(id = R.string.change_date_and_time_format),
                        onClick = actions::onChangeDateTimeFormat,
                        testTag = "settings_date_time_format",
                    )
                }
                item {
                    SettingsActionCard(
                        icon = Icons.Rounded.FormatSize,
                        title = stringResource(id = R.string.font_size),
                        subtitle = state.fontSizeText,
                        onClick = { activeDialog = SettingsDialog.FONT_SIZE },
                        testTag = "settings_font_size",
                    )
                }
                item {
                    SettingsSwitchCard(
                        icon = Icons.Rounded.SortByAlpha,
                        title = stringResource(id = R.string.start_name_with_surname),
                        checked = state.startNameWithSurname,
                        onCheckedChange = actions::onToggleStartNameWithSurname,
                        testTag = "settings_start_name_surname",
                    )
                }
                item {
                    SettingsSwitchCard(
                        icon = Icons.Rounded.ColorLens,
                        title = stringResource(id = R.string.format_phone_numbers),
                        checked = state.formatPhoneNumbers,
                        onCheckedChange = actions::onToggleFormatPhoneNumbers,
                        testTag = "settings_format_phone_numbers",
                    )
                }

                // Startup / Main Screen
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingsSectionTitle(text = stringResource(id = R.string.main_screen))
                }
                item {
                    SettingsActionCard(
                        icon = Icons.Rounded.Tab,
                        title = stringResource(id = R.string.manage_shown_tabs),
                        onClick = { activeDialog = SettingsDialog.MANAGE_TABS },
                        testTag = "settings_manage_tabs",
                    )
                }
                item {
                    SettingsActionCard(
                        icon = Icons.Rounded.Tab,
                        title = stringResource(id = R.string.default_tab_to_open),
                        subtitle = state.defaultTabText,
                        onClick = { activeDialog = SettingsDialog.DEFAULT_TAB },
                        testTag = "settings_default_tab",
                    )
                }
                item {
                    SettingsActionCard(
                        icon = Icons.Rounded.TouchApp,
                        title = stringResource(id = R.string.on_contact_click),
                        subtitle = state.onContactClickText,
                        onClick = { activeDialog = SettingsDialog.ON_CONTACT_CLICK },
                        testTag = "settings_on_contact_click",
                    )
                }
                item {
                    SettingsSwitchCard(
                        icon = Icons.Rounded.Dialpad,
                        title = stringResource(id = R.string.open_dialpad_by_default),
                        checked = state.openDialpadAtLaunch,
                        onCheckedChange = actions::onToggleOpenDialpadAtLaunch,
                        testTag = "settings_open_dialpad_default",
                    )
                }

                // Calls
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingsSectionTitle(text = stringResource(id = R.string.calls))
                }
                item {
                    SettingsSwitchCard(
                        icon = Icons.Rounded.GroupWork,
                        title = stringResource(id = R.string.group_subsequent_calls),
                        checked = state.groupSubsequentCalls,
                        onCheckedChange = actions::onToggleGroupSubsequentCalls,
                        testTag = "settings_group_calls",
                    )
                }
                item {
                    SettingsSwitchCard(
                        icon = Icons.Rounded.PhoneEnabled,
                        title = stringResource(id = R.string.show_call_confirmation_dialog),
                        checked = state.showCallConfirmation,
                        onCheckedChange = actions::onToggleShowCallConfirmation,
                        testTag = "settings_call_confirmation",
                    )
                }
                item {
                    SettingsSwitchCard(
                        icon = Icons.Rounded.SensorsOff,
                        title = stringResource(id = R.string.disable_proximity_sensor),
                        checked = state.disableProximitySensor,
                        onCheckedChange = actions::onToggleDisableProximitySensor,
                        testTag = "settings_disable_proximity",
                    )
                }
                item {
                    SettingsSwitchCard(
                        icon = Icons.Rounded.Swipe,
                        title = stringResource(id = R.string.disable_swipe_to_answer),
                        checked = state.disableSwipeToAnswer,
                        onCheckedChange = actions::onToggleDisableSwipeToAnswer,
                        testTag = "settings_disable_swipe",
                    )
                }
                item {
                    SettingsSwitchCard(
                        icon = Icons.Rounded.Fullscreen,
                        title = stringResource(id = R.string.show_incoming_calls_full_screen),
                        checked = state.alwaysShowFullscreen,
                        onCheckedChange = actions::onToggleAlwaysShowFullscreen,
                        testTag = "settings_always_fullscreen",
                    )
                }

                // Dialpad
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingsSectionTitle(text = stringResource(id = R.string.dialpad))
                }
                item {
                    SettingsActionCard(
                        icon = Icons.Rounded.Speed,
                        title = stringResource(id = R.string.manage_speed_dial),
                        onClick = actions::onManageSpeedDial,
                        testTag = "settings_manage_speed_dial",
                    )
                }
                item {
                    SettingsSwitchCard(
                        icon = Icons.Rounded.VisibilityOff,
                        title = stringResource(id = R.string.hide_dialpad_numbers),
                        checked = state.hideDialpadNumbers,
                        onCheckedChange = actions::onToggleHideDialpadNumbers,
                        testTag = "settings_hide_dialpad_numbers",
                    )
                }
                item {
                    SettingsSwitchCard(
                        icon = Icons.Rounded.Vibration,
                        title = stringResource(id = R.string.dialpad_vibrations),
                        checked = state.dialpadVibration,
                        onCheckedChange = actions::onToggleDialpadVibration,
                        testTag = "settings_dialpad_vibration",
                    )
                }
                item {
                    SettingsSwitchCard(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        title = stringResource(id = R.string.dialpad_beeps),
                        checked = state.dialpadBeeps,
                        onCheckedChange = actions::onToggleDialpadBeeps,
                        testTag = "settings_dialpad_beeps",
                    )
                }

                // Migrating
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    SettingsSectionTitle(text = stringResource(id = R.string.migrating))
                }
                item {
                    SettingsActionCard(
                        icon = Icons.Rounded.Upload,
                        title = stringResource(id = R.string.export_call_history),
                        onClick = { activeDialog = SettingsDialog.EXPORT_CALLS },
                        testTag = "settings_export_calls",
                    )
                }
                item {
                    SettingsActionCard(
                        icon = Icons.Rounded.Download,
                        title = stringResource(id = R.string.import_call_history),
                        onClick = actions::onImportCallHistory,
                        testTag = "settings_import_calls",
                    )
                }
            }
        }
    }

    when (activeDialog) {
        SettingsDialog.NONE -> Unit

        SettingsDialog.FONT_SIZE -> {
            LiquidRadioDialog(
                title = stringResource(id = R.string.font_size),
                items = listOf(
                    RadioChoice(FONT_SIZE_SMALL, stringResource(id = R.string.small)),
                    RadioChoice(FONT_SIZE_MEDIUM, stringResource(id = R.string.medium)),
                    RadioChoice(FONT_SIZE_LARGE, stringResource(id = R.string.large)),
                    RadioChoice(FONT_SIZE_EXTRA_LARGE, stringResource(id = R.string.extra_large)),
                ),
                selectedValue = state.fontSizeValue,
                onSelect = actions::onSelectFontSize,
                onDismiss = { activeDialog = SettingsDialog.NONE },
            )
        }

        SettingsDialog.MANAGE_TABS -> {
            LiquidManageVisibleTabsDialog(
                initialMask = state.visibleTabsMask,
                onConfirm = actions::onSaveVisibleTabs,
                onDismiss = { activeDialog = SettingsDialog.NONE },
            )
        }

        SettingsDialog.DEFAULT_TAB -> {
            LiquidRadioDialog(
                title = stringResource(id = R.string.default_tab_to_open),
                items = listOf(
                    RadioChoice(TAB_CONTACTS, stringResource(id = R.string.contacts_tab)),
                    RadioChoice(TAB_FAVORITES, stringResource(id = R.string.favorites_tab)),
                    RadioChoice(TAB_CALL_HISTORY, stringResource(id = R.string.call_history_tab)),
                    RadioChoice(TAB_LAST_USED, stringResource(id = R.string.last_used_tab)),
                ),
                selectedValue = state.defaultTabValue,
                onSelect = actions::onSelectDefaultTab,
                onDismiss = { activeDialog = SettingsDialog.NONE },
            )
        }

        SettingsDialog.ON_CONTACT_CLICK -> {
            LiquidRadioDialog(
                title = stringResource(id = R.string.on_contact_click),
                items = listOf(
                    RadioChoice(ON_CLICK_CALL_CONTACT, stringResource(id = org.fossify.commons.R.string.call_contact)),
                    RadioChoice(ON_CLICK_VIEW_CONTACT, stringResource(id = org.fossify.commons.R.string.view_contact)),
                ),
                selectedValue = state.onContactClickValue,
                onSelect = actions::onSelectOnContactClick,
                onDismiss = { activeDialog = SettingsDialog.NONE },
            )
        }

        SettingsDialog.EXPORT_CALLS -> {
            LiquidExportCallHistoryDialog(
                initialFilename = "call_history",
                onConfirm = actions::onExportCallHistory,
                onDismiss = { activeDialog = SettingsDialog.NONE },
            )
        }
    }
}

@Composable
private fun SettingsSectionTitle(text: String) {
    val colors = LocalPhoneColors.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = colors.primary,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
private fun SettingsActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    testTag: String,
    onClick: () -> Unit,
) {
    val colors = LocalPhoneColors.current
    LiquidGlassCard(
        cornerRadius = 20.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.primary.copy(alpha = 0.14f))
                    .border(1.dp, colors.primary.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SettingsSwitchCard(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = LocalPhoneColors.current
    LiquidGlassCard(
        cornerRadius = 20.dp,
        onClick = { onCheckedChange(!checked) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (checked) colors.primary.copy(alpha = 0.16f)
                        else colors.glassSurfaceElevated
                    )
                    .border(
                        1.dp,
                        if (checked) colors.primary.copy(alpha = 0.32f) else colors.glassBorderSubtle,
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) colors.primary else colors.textSecondary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.onPrimary,
                    checkedTrackColor = colors.primary,
                    uncheckedThumbColor = colors.textSecondary,
                    uncheckedTrackColor = colors.glassSurface,
                    uncheckedBorderColor = colors.glassBorderSubtle,
                ),
            )
        }
    }
}
