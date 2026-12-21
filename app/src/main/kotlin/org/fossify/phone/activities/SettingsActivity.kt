package org.fossify.phone.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.fossify.commons.activities.ManageBlockedNumbersActivity
import org.fossify.commons.dialogs.ChangeDateTimeFormatDialog
import org.fossify.commons.extensions.baseConfig
import org.fossify.commons.extensions.getFontSizeText
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ON_CLICK_CALL_CONTACT
import org.fossify.commons.helpers.TAB_CALL_HISTORY
import org.fossify.commons.helpers.TAB_CONTACTS
import org.fossify.commons.helpers.TAB_FAVORITES
import org.fossify.commons.helpers.isNougatPlus
import org.fossify.commons.helpers.isQPlus
import org.fossify.commons.helpers.isTiramisuPlus
import org.fossify.phone.R
import org.fossify.phone.compose.screens.SettingsScreen
import org.fossify.phone.compose.screens.SettingsScreenActions
import org.fossify.phone.compose.screens.SettingsScreenState
import org.fossify.phone.compose.theme.PhoneLiquidTheme
import org.fossify.phone.extensions.canLaunchAccountsConfiguration
import org.fossify.phone.extensions.config
import org.fossify.phone.extensions.launchAccountsConfiguration
import org.fossify.phone.helpers.RecentsHelper
import org.fossify.phone.models.RecentCall
import java.util.Locale
import kotlin.system.exitProcess

class SettingsActivity : SimpleActivity(), SettingsScreenActions {
    companion object {
        private const val CALL_HISTORY_FILE_TYPE = "application/json"
        private val IMPORT_CALL_HISTORY_FILE_TYPES = buildList {
            add("application/json")
            if (!isQPlus()) {
                // Workaround for https://github.com/FossifyOrg/Messages/issues/88
                add("application/octet-stream")
            }
        }
    }

    private val themeVersion = MutableStateFlow(0)
    private val uiState = MutableStateFlow(SettingsScreenState())

    private val getContent =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                toast(R.string.importing)
                importCallHistory(uri)
            }
        }

    private val saveDocument =
        registerForActivityResult(ActivityResultContracts.CreateDocument(CALL_HISTORY_FILE_TYPE)) { uri ->
            if (uri != null) {
                toast(R.string.exporting)
                RecentsHelper(this).getRecentCalls(queryLimit = Int.MAX_VALUE) { recents ->
                    exportCallHistory(recents, uri)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        syncStateFromConfig()

        setContent {
            val tv by themeVersion.collectAsStateWithLifecycle()
            val state by uiState.collectAsStateWithLifecycle()

            PhoneLiquidTheme(themeVersion = tv) {
                SettingsScreen(state = state, actions = this)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        themeVersion.update { it + 1 }
        syncStateFromConfig()
    }

    private fun syncStateFromConfig() {
        uiState.value = SettingsScreenState(
            canLaunchAccountsConfiguration = canLaunchAccountsConfiguration(),
            showUseEnglish = (config.wasUseEnglishToggled || Locale.getDefault().language != "en") && !isTiramisuPlus(),
            useEnglish = config.useEnglish,
            showLanguage = isTiramisuPlus(),
            languageName = Locale.getDefault().displayLanguage,
            showBlockedNumbers = isNougatPlus(),
            fontSizeValue = config.fontSize,
            fontSizeText = getFontSizeText(),
            startNameWithSurname = config.startNameWithSurname,
            formatPhoneNumbers = config.formatPhoneNumbers,
            visibleTabsMask = config.showTabs,
            defaultTabValue = config.defaultTab,
            defaultTabText = getDefaultTabText(),
            onContactClickValue = config.onContactClick,
            onContactClickText = getOnContactClickText(),
            openDialpadAtLaunch = config.openDialPadAtLaunch,
            groupSubsequentCalls = config.groupSubsequentCalls,
            showCallConfirmation = config.showCallConfirmation,
            disableProximitySensor = config.disableProximitySensor,
            disableSwipeToAnswer = config.disableSwipeToAnswer,
            alwaysShowFullscreen = config.alwaysShowFullscreen,
            hideDialpadNumbers = config.hideDialpadNumbers,
            dialpadVibration = config.dialpadVibration,
            dialpadBeeps = config.dialpadBeeps,
        )
    }

    private fun getDefaultTabText() = getString(
        when (baseConfig.defaultTab) {
            TAB_CONTACTS -> R.string.contacts_tab
            TAB_FAVORITES -> R.string.favorites_tab
            TAB_CALL_HISTORY -> R.string.call_history_tab
            else -> R.string.last_used_tab
        }
    )

    private fun getOnContactClickText() = getString(
        when (config.onContactClick) {
            ON_CLICK_CALL_CONTACT -> org.fossify.commons.R.string.call_contact
            else -> org.fossify.commons.R.string.view_contact
        }
    )

    private fun importCallHistory(uri: Uri) {
        try {
            val jsonString = contentResolver.openInputStream(uri)!!.use { inputStream ->
                inputStream.bufferedReader().readText()
            }

            val objects = Json.decodeFromString<List<RecentCall>>(jsonString)

            if (objects.isEmpty()) {
                toast(R.string.no_entries_for_importing)
                return
            }

            RecentsHelper(this).restoreRecentCalls(this, objects) {
                toast(R.string.importing_successful)
            }
        } catch (_: SerializationException) {
            toast(R.string.invalid_file_format)
        } catch (_: IllegalArgumentException) {
            toast(R.string.invalid_file_format)
        } catch (e: Exception) {
            showErrorToast(e)
        }
    }

    private fun exportCallHistory(recents: List<RecentCall>, uri: Uri) {
        if (recents.isEmpty()) {
            toast(R.string.no_entries_for_exporting)
        } else {
            try {
                val outputStream = contentResolver.openOutputStream(uri)!!
                val jsonString = Json.encodeToString(recents)
                outputStream.use {
                    it.write(jsonString.toByteArray())
                }
                toast(R.string.exporting_successful)
            } catch (e: Exception) {
                showErrorToast(e)
            }
        }
    }

    // SettingsScreenActions
    override fun onNavigateBack() = finish()

    override fun onLaunchAccountsConfiguration() = launchAccountsConfiguration()

    override fun onCustomizeColors() = startCustomizationActivity()

    override fun onToggleUseEnglish(enabled: Boolean) {
        config.useEnglish = enabled
        exitProcess(0)
    }

    override fun onChangeLanguage() = launchChangeAppLanguageIntent()

    override fun onManageBlockedNumbers() {
        startActivity(Intent(this, ManageBlockedNumbersActivity::class.java))
    }

    override fun onChangeDateTimeFormat() {
        ChangeDateTimeFormatDialog(this) {}
    }

    override fun onSelectFontSize(fontSize: Int) {
        config.fontSize = fontSize
        themeVersion.update { it + 1 }
        syncStateFromConfig()
    }

    override fun onToggleStartNameWithSurname(enabled: Boolean) {
        config.startNameWithSurname = enabled
        syncStateFromConfig()
    }

    override fun onToggleFormatPhoneNumbers(enabled: Boolean) {
        config.formatPhoneNumbers = enabled
        syncStateFromConfig()
    }

    override fun onSaveVisibleTabs(mask: Int) {
        config.showTabs = mask
        syncStateFromConfig()
    }

    override fun onSelectDefaultTab(tab: Int) {
        config.defaultTab = tab
        syncStateFromConfig()
    }

    override fun onSelectOnContactClick(action: Int) {
        config.onContactClick = action
        syncStateFromConfig()
    }

    override fun onToggleOpenDialpadAtLaunch(enabled: Boolean) {
        config.openDialPadAtLaunch = enabled
        syncStateFromConfig()
    }

    override fun onToggleGroupSubsequentCalls(enabled: Boolean) {
        config.groupSubsequentCalls = enabled
        syncStateFromConfig()
    }

    override fun onToggleShowCallConfirmation(enabled: Boolean) {
        config.showCallConfirmation = enabled
        syncStateFromConfig()
    }

    override fun onToggleDisableProximitySensor(enabled: Boolean) {
        config.disableProximitySensor = enabled
        syncStateFromConfig()
    }

    override fun onToggleDisableSwipeToAnswer(enabled: Boolean) {
        config.disableSwipeToAnswer = enabled
        syncStateFromConfig()
    }

    override fun onToggleAlwaysShowFullscreen(enabled: Boolean) {
        config.alwaysShowFullscreen = enabled
        syncStateFromConfig()
    }

    override fun onManageSpeedDial() {
        startActivity(Intent(this, ManageSpeedDialActivity::class.java))
    }

    override fun onToggleHideDialpadNumbers(enabled: Boolean) {
        config.hideDialpadNumbers = enabled
        syncStateFromConfig()
    }

    override fun onToggleDialpadVibration(enabled: Boolean) {
        config.dialpadVibration = enabled
        syncStateFromConfig()
    }

    override fun onToggleDialpadBeeps(enabled: Boolean) {
        config.dialpadBeeps = enabled
        syncStateFromConfig()
    }

    override fun onExportCallHistory(filename: String) {
        saveDocument.launch("$filename.json")
    }

    override fun onImportCallHistory() {
        getContent.launch(IMPORT_CALL_HISTORY_FILE_TYPES.toTypedArray())
    }
}
