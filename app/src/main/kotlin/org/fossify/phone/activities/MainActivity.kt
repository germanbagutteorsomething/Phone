package org.fossify.phone.activities

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.graphics.drawable.LayerDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.fossify.commons.extensions.addBlockedNumber
import org.fossify.commons.extensions.appLaunched
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.baseConfig
import org.fossify.commons.extensions.blockContact
import org.fossify.commons.extensions.convertToBitmap
import org.fossify.commons.extensions.copyToClipboard
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.extensions.getVisibleContactSources
import org.fossify.commons.extensions.hasPermission
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.isContactBlocked
import org.fossify.commons.extensions.isDefaultDialer
import org.fossify.commons.extensions.launchMoreAppsFromUsIntent
import org.fossify.commons.extensions.launchSendSMSIntent
import org.fossify.commons.extensions.normalizeString
import org.fossify.commons.extensions.shortcutManager
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.unblockContact
import org.fossify.commons.helpers.ContactsHelper
import org.fossify.commons.helpers.Converters
import org.fossify.commons.helpers.LICENSE_AUTOFITTEXTVIEW
import org.fossify.commons.helpers.LICENSE_GLIDE
import org.fossify.commons.helpers.LICENSE_INDICATOR_FAST_SCROLL
import org.fossify.commons.helpers.MyContactsContentProvider
import org.fossify.commons.helpers.PERMISSION_CALL_PHONE
import org.fossify.commons.helpers.PERMISSION_READ_CALL_LOG
import org.fossify.commons.helpers.PERMISSION_READ_CONTACTS
import org.fossify.commons.helpers.PERMISSION_WRITE_CALL_LOG
import org.fossify.commons.helpers.PERMISSION_WRITE_CONTACTS
import org.fossify.commons.helpers.REQUEST_CODE_SET_DEFAULT_CALLER_ID
import org.fossify.commons.helpers.REQUEST_CODE_SET_DEFAULT_DIALER
import org.fossify.commons.helpers.SMT_PRIVATE
import org.fossify.commons.helpers.SimpleContactsHelper
import org.fossify.commons.helpers.TAB_CALL_HISTORY
import org.fossify.commons.helpers.TAB_CONTACTS
import org.fossify.commons.helpers.TAB_FAVORITES
import org.fossify.commons.helpers.TAB_LAST_USED
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.getProperText
import org.fossify.commons.helpers.isNougatMR1Plus
import org.fossify.commons.helpers.isOreoPlus
import org.fossify.commons.helpers.isQPlus
import org.fossify.commons.models.FAQItem
import org.fossify.commons.models.contacts.Contact
import org.fossify.commons.models.contacts.ContactSource
import org.fossify.phone.BuildConfig
import org.fossify.phone.R
import org.fossify.phone.compose.screens.MainScreen
import org.fossify.phone.compose.screens.MainScreenActions
import org.fossify.phone.compose.screens.MainScreenState
import org.fossify.phone.compose.screens.PhoneTab
import org.fossify.phone.compose.screens.RecentItemAction
import org.fossify.phone.compose.theme.PhoneLiquidTheme
import org.fossify.phone.extensions.areMultipleSIMsAvailable
import org.fossify.phone.extensions.callContactWithSim
import org.fossify.phone.extensions.callContactWithSimWithConfirmationCheck
import org.fossify.phone.extensions.clearMissedCalls
import org.fossify.phone.extensions.config
import org.fossify.phone.extensions.getDayCode
import org.fossify.phone.extensions.handleGenericContactClick
import org.fossify.phone.extensions.handleFullScreenNotificationsPermission
import org.fossify.phone.extensions.launchCreateNewContactIntent
import org.fossify.phone.extensions.startAddContactIntent
import org.fossify.phone.extensions.startCallWithConfirmationCheck
import org.fossify.phone.extensions.startContactDetailsIntent
import org.fossify.phone.helpers.OPEN_DIAL_PAD_AT_LAUNCH
import org.fossify.phone.helpers.RecentsHelper
import org.fossify.phone.models.CallLogItem
import org.fossify.phone.models.Events
import org.fossify.phone.models.RecentCall
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import kotlin.system.exitProcess

class MainActivity : SimpleActivity(), MainScreenActions {
    private var launchedDialer = false
    private var storedShowTabs = 0
    private var currentTabIndex = 0
    private var currentTab: PhoneTab = PhoneTab.CONTACTS

    private val allContacts = MutableStateFlow<List<Contact>>(emptyList())
    private val allFavorites = MutableStateFlow<List<Contact>>(emptyList())
    private val allRecents = MutableStateFlow<List<CallLogItem>>(emptyList())
    private val themeVersion = MutableStateFlow(0)
    private val uiState = MutableStateFlow(MainScreenState())
    private val recentsHelper by lazy { RecentsHelper(this) }
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appLaunched(BuildConfig.APPLICATION_ID)
        EventBus.getDefault().register(this)

        launchedDialer = savedInstanceState?.getBoolean(OPEN_DIAL_PAD_AT_LAUNCH) ?: false
        storedShowTabs = config.showTabs
        Contact.sorting = config.sorting

        val tabs = resolveActiveTabs()
        val initialIndex = resolveInitialTabIndex(tabs)
        currentTabIndex = initialIndex
        currentTab = tabs.getOrElse(initialIndex) { PhoneTab.CONTACTS }

        uiState.value = MainScreenState(
            tabs = tabs,
            initialTabIndex = initialIndex,
            hasContactsPermission = hasPermission(PERMISSION_READ_CONTACTS),
            hasCallLogPermission = hasPermission(PERMISSION_READ_CALL_LOG),
            favoritesViewType = config.viewType,
            favoritesGridColumns = config.contactsGridColumnCount,
            isFavoritesCustomOrder = config.isCustomOrderSelected,
            sortingMask = config.sorting,
            formatPhoneNumbers = config.formatPhoneNumbers,
            areMultipleSimsAvailable = areMultipleSIMsAvailable(),
            showMoreAppsFromUs = resources.getBoolean(R.bool.is_google_play_build),
            showOverlayBanner = isDefaultDialer() && !config.wasOverlaySnackbarConfirmed && !Settings.canDrawOverlays(this),
        )

        setContent {
            val tv by themeVersion.collectAsStateWithLifecycle()
            val state by uiState.collectAsStateWithLifecycle()

            BackHandler(
                enabled = state.selectedContactIds.isNotEmpty() ||
                    state.selectedRecentIds.isNotEmpty() ||
                    state.searchQuery.isNotEmpty()
            ) {
                when {
                    state.selectedContactIds.isNotEmpty() || state.selectedRecentIds.isNotEmpty() -> onClearSelection()
                    state.searchQuery.isNotEmpty() -> onSearchQueryChanged("")
                }
            }

            PhoneLiquidTheme(themeVersion = tv) {
                MainScreen(state = state, actions = this)
            }
        }

        if (isDefaultDialer()) {
            checkContactPermissions()
            handleFullScreenNotificationsPermission { granted ->
                if (!granted) {
                    toast(org.fossify.commons.R.string.notifications_disabled)
                }
            }
        } else {
            launchSetDefaultDialerIntent()
        }

        if (isQPlus() && (config.blockUnknownNumbers || config.blockHiddenNumbers)) {
            setDefaultCallerIdApp()
        }
    }

    override fun onResume() {
        super.onResume()
        if (storedShowTabs != config.showTabs) {
            config.lastUsedViewPagerPage = 0
            exitProcess(0)
        }

        themeVersion.update { it + 1 }
        Contact.sorting = config.sorting
        uiState.update {
            it.copy(
                hasContactsPermission = hasPermission(PERMISSION_READ_CONTACTS),
                hasCallLogPermission = hasPermission(PERMISSION_READ_CALL_LOG),
                favoritesViewType = config.viewType,
                favoritesGridColumns = config.contactsGridColumnCount,
                isFavoritesCustomOrder = config.isCustomOrderSelected,
                sortingMask = config.sorting,
                formatPhoneNumbers = config.formatPhoneNumbers,
                areMultipleSimsAvailable = areMultipleSIMsAvailable(),
                showOverlayBanner = isDefaultDialer() && !config.wasOverlaySnackbarConfirmed && !Settings.canDrawOverlays(this),
            )
        }

        refreshAllData()
        checkShortcuts()
        mainHandler.postDelayed({ refreshRecents(loadAll = true) }, 1600L)
    }

    override fun onPause() {
        super.onPause()
        storedShowTabs = config.showTabs
        config.lastUsedViewPagerPage = currentTabIndex
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(OPEN_DIAL_PAD_AT_LAUNCH, launchedDialer)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        themeVersion.update { it + 1 }
        refreshAllData()
    }

    override fun onDestroy() {
        super.onDestroy()
        mainHandler.removeCallbacksAndMessages(null)
        EventBus.getDefault().unregister(this)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, resultData: Intent?) {
        super.onActivityResult(requestCode, resultCode, resultData)
        if (requestCode == REQUEST_CODE_SET_DEFAULT_DIALER) {
            checkContactPermissions()
        } else if (requestCode == REQUEST_CODE_SET_DEFAULT_CALLER_ID && resultCode != Activity.RESULT_OK) {
            toast(R.string.must_make_default_caller_id_app, length = Toast.LENGTH_LONG)
            baseConfig.blockUnknownNumbers = false
            baseConfig.blockHiddenNumbers = false
        }
    }

    private fun resolveActiveTabs(): List<PhoneTab> {
        val showTabs = config.showTabs
        return buildList {
            if (showTabs and TAB_CONTACTS != 0) add(PhoneTab.CONTACTS)
            if (showTabs and TAB_FAVORITES != 0) add(PhoneTab.FAVORITES)
            if (showTabs and TAB_CALL_HISTORY != 0) add(PhoneTab.RECENTS)
        }.ifEmpty { listOf(PhoneTab.CONTACTS, PhoneTab.FAVORITES, PhoneTab.RECENTS) }
    }

    private fun resolveInitialTabIndex(tabs: List<PhoneTab>): Int {
        if (intent.action == Intent.ACTION_VIEW && tabs.contains(PhoneTab.RECENTS)) {
            return tabs.indexOf(PhoneTab.RECENTS)
        }
        return when (config.defaultTab) {
            TAB_LAST_USED -> config.lastUsedViewPagerPage.coerceIn(0, tabs.lastIndex)
            TAB_CONTACTS -> tabs.indexOf(PhoneTab.CONTACTS).takeIf { it >= 0 } ?: 0
            TAB_FAVORITES -> tabs.indexOf(PhoneTab.FAVORITES).takeIf { it >= 0 } ?: 0
            else -> tabs.indexOf(PhoneTab.RECENTS).takeIf { it >= 0 } ?: 0
        }
    }

    private fun checkContactPermissions() {
        handlePermission(PERMISSION_READ_CONTACTS) { granted ->
            uiState.update { it.copy(hasContactsPermission = granted) }
            refreshAllData()
            if (config.openDialPadAtLaunch && !launchedDialer) {
                launchedDialer = true
                onLaunchDialpad()
            }
        }
    }

    private fun refreshAllData() {
        refreshContactsAndFavorites()
        refreshRecents(loadAll = false)
    }

    private fun refreshContactsAndFavorites() {
        if (!hasPermission(PERMISSION_READ_CONTACTS)) {
            allContacts.value = emptyList()
            allFavorites.value = emptyList()
            recomputeDisplayedLists()
            return
        }

        ContactsHelper(this).getContacts(getAll = false, showOnlyContactsWithNumbers = true) { contacts ->
            val combined = ArrayList(contacts)
            if (SMT_PRIVATE !in baseConfig.ignoredContactSources) {
                val privateCursor = getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true)
                val privateContacts = MyContactsContentProvider.getContacts(this, privateCursor)
                if (privateContacts.isNotEmpty()) {
                    combined.addAll(privateContacts)
                    combined.sort()
                }
            }
            allContacts.value = combined

            val starred = combined.filter { it.starred == 1 }
            val orderedFavs = if (config.isCustomOrderSelected) sortByCustomOrder(starred) else starred
            allFavorites.value = orderedFavs

            runOnUiThread {
                uiState.update { it.copy(cachedContacts = combined, hasContactsPermission = true) }
                recomputeDisplayedLists()
            }
        }
    }

    private fun refreshRecents(loadAll: Boolean) {
        if (!hasPermission(PERMISSION_READ_CALL_LOG)) {
            allRecents.value = emptyList()
            uiState.update { it.copy(isRecentsLoading = false, hasCallLogPermission = false) }
            recomputeDisplayedLists()
            return
        }

        if (allRecents.value.isEmpty()) {
            uiState.update { it.copy(isRecentsLoading = true) }
        }

        val queryCount = if (loadAll) Int.MAX_VALUE else RecentsHelper.QUERY_LIMIT
        val existingRecentCalls = allRecents.value.filterIsInstance<RecentCall>()

        val callback: (List<RecentCall>) -> Unit = { calls ->
            prepareCallLog(calls) { grouped ->
                allRecents.value = grouped
                runOnUiThread {
                    uiState.update { it.copy(isRecentsLoading = false, hasCallLogPermission = true) }
                    recomputeDisplayedLists()
                    if (!loadAll && calls.isNotEmpty()) {
                        mainHandler.postDelayed({ refreshRecents(loadAll = true) }, 250L)
                    }
                }
            }
        }

        if (config.groupSubsequentCalls) {
            recentsHelper.getGroupedRecentCalls(existingRecentCalls, queryCount, callback)
        } else {
            recentsHelper.getRecentCalls(existingRecentCalls, queryCount, callback)
        }
    }

    private fun prepareCallLog(calls: List<RecentCall>, callback: (List<CallLogItem>) -> Unit) {
        if (calls.isEmpty()) {
            callback(emptyList())
            return
        }
        ContactsHelper(this).getContacts(showOnlyContactsWithNumbers = true) { contacts ->
            ensureBackgroundThread {
                val privateCursor = getMyContactsCursor(favoritesOnly = false, withPhoneNumbersOnly = true)
                val privateContacts = MyContactsContentProvider.getContacts(this, privateCursor)
                val ignoredSources = baseConfig.ignoredContactSources
                val visibleCalls = if (SMT_PRIVATE in ignoredSources) {
                    val privateNumbers = privateContacts.flatMap { it.phoneNumbers }.map { it.value }.toSet()
                    calls.filterNot { it.phoneNumber in privateNumbers }
                } else {
                    calls
                }

                val contactsWithNumbers = contacts.filter { it.phoneNumbers.isNotEmpty() }
                val updated = visibleCalls.map { call ->
                    if (call.phoneNumber == call.name) {
                        val privateMatch = privateContacts.firstOrNull { it.doesContainPhoneNumber(call.phoneNumber) }
                        val contactMatch = contactsWithNumbers.firstOrNull { it.phoneNumbers.first().normalizedNumber == call.phoneNumber }
                        val matchedName = privateMatch?.getNameToDisplay() ?: contactMatch?.getNameToDisplay()
                        if (matchedName != null) {
                            call.copy(
                                name = matchedName,
                                groupedCalls = call.groupedCalls?.map { it.copy(name = matchedName) }?.toMutableList()?.ifEmpty { null }
                            )
                        } else call
                    } else call
                }

                val result = mutableListOf<CallLogItem>()
                var lastDay = ""
                for (call in updated) {
                    if (call.dayCode != lastDay) {
                        result += CallLogItem.Date(timestamp = call.startTS, dayCode = call.dayCode)
                        lastDay = call.dayCode
                    }
                    result += call
                }
                callback(result)
            }
        }
    }

    private fun sortByCustomOrder(favorites: List<Contact>): List<Contact> {
        val favoritesOrder = config.favoritesContactsOrder
        if (favoritesOrder.isEmpty()) return favorites
        val orderList = Converters().jsonToStringList(favoritesOrder)
        val map = orderList.withIndex().associate { it.value to it.index }
        return favorites.sortedBy { map[it.contactId.toString()] ?: Int.MAX_VALUE }
    }

    private fun recomputeDisplayedLists() {
        val query = uiState.value.searchQuery
        val fixedText = query.trim().replace("\\s+".toRegex(), " ")
        val shouldNormalize = fixedText.normalizeString() == fixedText

        val displayedContacts = if (fixedText.isEmpty()) {
            allContacts.value
        } else {
            allContacts.value.filter { contact ->
                getProperText(contact.getNameToDisplay(), shouldNormalize).contains(fixedText, true) ||
                    getProperText(contact.nickname, shouldNormalize).contains(fixedText, true) ||
                    (fixedText.toLongOrNull() != null && contact.doesContainPhoneNumber(fixedText, true)) ||
                    contact.emails.any { it.value.contains(fixedText, true) } ||
                    contact.addresses.any { getProperText(it.value, shouldNormalize).contains(fixedText, true) } ||
                    contact.IMs.any { it.value.contains(fixedText, true) } ||
                    getProperText(contact.notes, shouldNormalize).contains(fixedText, true) ||
                    getProperText(contact.organization.company, shouldNormalize).contains(fixedText, true) ||
                    getProperText(contact.organization.jobPosition, shouldNormalize).contains(fixedText, true) ||
                    contact.websites.any { it.contains(fixedText, true) }
            }.sortedBy {
                val name = it.getNameToDisplay()
                !getProperText(name, shouldNormalize).startsWith(fixedText, true) && !name.contains(fixedText, true)
            }
        }

        val displayedFavorites = if (fixedText.isEmpty()) {
            allFavorites.value
        } else {
            allFavorites.value.filter {
                it.name.contains(fixedText, true) || (fixedText.toLongOrNull() != null && it.doesContainPhoneNumber(fixedText))
            }.sortedByDescending { it.name.startsWith(fixedText, true) }
        }

        val displayedRecents = if (fixedText.isEmpty()) {
            allRecents.value
        } else {
            val matchingCalls = allRecents.value
                .filterIsInstance<RecentCall>()
                .filter { it.name.contains(fixedText, true) || it.doesContainPhoneNumber(fixedText) }
                .sortedWith(
                    compareByDescending<RecentCall> { it.dayCode }
                        .thenByDescending { it.name.startsWith(fixedText, true) }
                        .thenByDescending { it.startTS }
                )
            val grouped = mutableListOf<CallLogItem>()
            var lastDay = ""
            for (call in matchingCalls) {
                if (call.dayCode != lastDay) {
                    grouped += CallLogItem.Date(timestamp = call.startTS, dayCode = call.dayCode)
                    lastDay = call.dayCode
                }
                grouped += call
            }
            grouped
        }

        uiState.update {
            it.copy(
                contacts = displayedContacts,
                favorites = displayedFavorites,
                recents = displayedRecents,
            )
        }
    }

    @SuppressLint("NewApi")
    private fun checkShortcuts() {
        val appIconColor = config.appIconColor
        if (isNougatMR1Plus() && config.lastHandledShortcutColor != appIconColor) {
            try {
                val newEvent = getString(R.string.dialpad)
                val drawable = resources.getDrawable(R.drawable.shortcut_dialpad, theme)
                (drawable as LayerDrawable).findDrawableByLayerId(R.id.shortcut_dialpad_background).applyColorFilter(appIconColor)
                val bmp = drawable.convertToBitmap()
                val intent = Intent(this, DialpadActivity::class.java).apply { action = Intent.ACTION_VIEW }
                val shortcut = ShortcutInfo.Builder(this, "launch_dialpad")
                    .setShortLabel(newEvent)
                    .setLongLabel(newEvent)
                    .setIcon(Icon.createWithBitmap(bmp))
                    .setIntent(intent)
                    .build()
                shortcutManager.dynamicShortcuts = listOf(shortcut)
                config.lastHandledShortcutColor = appIconColor
            } catch (_: Exception) {
            }
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun refreshCallLog(event: Events.RefreshCallLog) {
        refreshRecents(loadAll = false)
    }

    // MainScreenActions
    override fun onPageChanged(tab: PhoneTab, index: Int) {
        currentTab = tab
        currentTabIndex = index
        onClearSelection()
        if (tab == PhoneTab.RECENTS) {
            clearMissedCalls()
        }
    }

    override fun onSearchQueryChanged(query: String) {
        uiState.update { it.copy(searchQuery = query) }
        recomputeDisplayedLists()
    }

    override fun onLaunchDialpad() {
        startActivity(Intent(applicationContext, DialpadActivity::class.java))
    }

    override fun onLaunchSettings() {
        hideKeyboard()
        startActivity(Intent(applicationContext, SettingsActivity::class.java))
    }

    override fun onLaunchAbout() {
        val licenses = LICENSE_GLIDE or LICENSE_INDICATOR_FAST_SCROLL or LICENSE_AUTOFITTEXTVIEW
        val faqItems = arrayListOf(
            FAQItem(R.string.faq_1_title, R.string.faq_1_text),
            FAQItem(R.string.faq_2_title, R.string.faq_2_text),
            FAQItem(R.string.faq_3_title, R.string.faq_3_text),
            FAQItem(R.string.faq_9_title_commons, R.string.faq_9_text_commons),
        )
        if (resources.getBoolean(R.bool.is_google_play_build)) {
            faqItems.add(FAQItem(R.string.faq_2_title_commons, R.string.faq_2_text_commons))
            faqItems.add(FAQItem(R.string.faq_6_title_commons, R.string.faq_6_text_commons))
        }
        startAboutActivity(R.string.app_name, licenses, BuildConfig.VERSION_NAME, faqItems, true)
    }

    override fun onLaunchMoreApps() {
        launchMoreAppsFromUsIntent()
    }

    override fun onCreateNewContact() {
        launchCreateNewContactIntent()
    }

    override fun onRequestContactsPermission() {
        handlePermission(PERMISSION_READ_CONTACTS) { granted ->
            uiState.update { it.copy(hasContactsPermission = granted) }
            if (granted) refreshContactsAndFavorites()
        }
    }

    override fun onRequestCallLogPermission() {
        handlePermission(PERMISSION_READ_CALL_LOG) { granted ->
            uiState.update { it.copy(hasCallLogPermission = granted) }
            if (granted) refreshRecents(loadAll = false)
        }
    }

    override fun onDismissOverlayBanner() {
        config.wasOverlaySnackbarConfirmed = true
        uiState.update { it.copy(showOverlayBanner = false) }
    }

    override fun onOpenOverlayPermission() {
        config.wasOverlaySnackbarConfirmed = true
        uiState.update { it.copy(showOverlayBanner = false) }
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
    }

    override fun onContactClick(contact: Contact) {
        val current = uiState.value.selectedContactIds
        if (current.isNotEmpty()) {
            val next = if (current.contains(contact.rawId)) current - contact.rawId else current + contact.rawId
            uiState.update { it.copy(selectedContactIds = next) }
        } else {
            handleGenericContactClick(contact)
        }
    }

    override fun onContactLongClick(contact: Contact) {
        uiState.update {
            val next = if (it.selectedContactIds.contains(contact.rawId)) {
                it.selectedContactIds - contact.rawId
            } else {
                it.selectedContactIds + contact.rawId
            }
            it.copy(selectedContactIds = next, selectedRecentIds = emptySet())
        }
    }

    override fun onContactAvatarClick(contact: Contact) {
        startContactDetailsIntent(contact)
    }

    override fun onMoveFavorite(fromIndex: Int, toIndex: Int) {
        val current = allFavorites.value.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices) return
        val moved = current.removeAt(fromIndex)
        current.add(toIndex, moved)
        allFavorites.value = current
        val orderIds = current.map { it.contactId }
        config.favoritesContactsOrder = Gson().toJson(orderIds)
        recomputeDisplayedLists()
    }

    override fun onRecentCallClick(call: RecentCall) {
        val current = uiState.value.selectedRecentIds
        if (current.isNotEmpty()) {
            val next = if (current.contains(call.id)) current - call.id else current + call.id
            uiState.update { it.copy(selectedRecentIds = next) }
        } else if (!call.isUnknownNumber) {
            startCallWithConfirmationCheck(call.phoneNumber, call.name)
        }
    }

    override fun onRecentCallLongClick(call: RecentCall) {
        uiState.update {
            val next = if (it.selectedRecentIds.contains(call.id)) {
                it.selectedRecentIds - call.id
            } else {
                it.selectedRecentIds + call.id
            }
            it.copy(selectedRecentIds = next, selectedContactIds = emptySet())
        }
    }

    override fun onRecentAvatarClick(call: RecentCall) {
        val contact = uiState.value.cachedContacts.find { it.name == call.name && it.doesHavePhoneNumber(call.phoneNumber) }
        if (contact != null) {
            startContactDetailsIntent(contact)
        } else if (!call.isUnknownNumber) {
            startAddContactIntent(call.phoneNumber)
        }
    }

    override fun onRecentItemAction(call: RecentCall, action: RecentItemAction) {
        when (action) {
            RecentItemAction.CALL -> startCallWithConfirmationCheck(call.phoneNumber, call.name)
            RecentItemAction.CALL_SIM_1 -> callContactWithSimWithConfirmationCheck(call.phoneNumber, call.name, useMainSIM = true)
            RecentItemAction.CALL_SIM_2 -> callContactWithSimWithConfirmationCheck(call.phoneNumber, call.name, useMainSIM = false)
            RecentItemAction.SEND_SMS -> launchSendSMSIntent(call.phoneNumber)
            RecentItemAction.VIEW_DETAILS -> {
                val contact = uiState.value.cachedContacts.find { it.name == call.name && it.doesHavePhoneNumber(call.phoneNumber) }
                if (contact != null) startContactDetailsIntent(contact)
            }
            RecentItemAction.ADD_TO_CONTACT -> startAddContactIntent(call.phoneNumber)
            RecentItemAction.COPY_NUMBER -> copyToClipboard(call.phoneNumber)
            RecentItemAction.REMOVE_DEFAULT_SIM -> config.removeCustomSIM("tel:${call.phoneNumber}")
            RecentItemAction.BLOCK_NUMBER -> ensureBackgroundThread {
                addBlockedNumber(call.phoneNumber)
                runOnUiThread { refreshRecents(loadAll = false) }
            }
            RecentItemAction.REMOVE -> handlePermission(PERMISSION_WRITE_CALL_LOG) { granted ->
                if (granted) {
                    val ids = ArrayList<Int>().apply {
                        add(call.id)
                        call.groupedCalls?.mapTo(this) { it.id }
                    }
                    recentsHelper.removeRecentCalls(ids) {
                        runOnUiThread { refreshRecents(loadAll = false) }
                    }
                }
            }
            RecentItemAction.SHOW_CALL_DETAILS -> Unit
        }
    }

    override fun hasCustomSim(telNumber: String): Boolean {
        return config.getCustomSIM(telNumber) != null
    }

    override fun onClearSelection() {
        uiState.update { it.copy(selectedContactIds = emptySet(), selectedRecentIds = emptySet()) }
    }

    override fun onSelectAllCurrentTab(tab: PhoneTab) {
        when (tab) {
            PhoneTab.CONTACTS -> {
                val ids = uiState.value.contacts.map { it.rawId }.toSet()
                uiState.update { it.copy(selectedContactIds = ids, selectedRecentIds = emptySet()) }
            }
            PhoneTab.FAVORITES -> {
                val ids = uiState.value.favorites.map { it.rawId }.toSet()
                uiState.update { it.copy(selectedContactIds = ids, selectedRecentIds = emptySet()) }
            }
            PhoneTab.RECENTS -> {
                val ids = uiState.value.recents.filterIsInstance<RecentCall>().map { it.id }.toSet()
                uiState.update { it.copy(selectedRecentIds = ids, selectedContactIds = emptySet()) }
            }
        }
    }

    private fun getSelectedContacts(): List<Contact> {
        val ids = uiState.value.selectedContactIds
        return (uiState.value.contacts + uiState.value.favorites)
            .distinctBy { it.rawId }
            .filter { ids.contains(it.rawId) }
    }

    private fun getSelectedRecents(): List<RecentCall> {
        val ids = uiState.value.selectedRecentIds
        return uiState.value.recents.filterIsInstance<RecentCall>().filter { ids.contains(it.id) }
    }

    override fun onCallSelectedWithSim(useSimOne: Boolean) {
        if (currentTab == PhoneTab.RECENTS) {
            val call = getSelectedRecents().firstOrNull() ?: return
            callContactWithSimWithConfirmationCheck(call.phoneNumber, call.name, useSimOne)
        } else {
            val number = getSelectedContacts().firstOrNull()?.getPrimaryNumber() ?: return
            callContactWithSim(number, useSimOne)
        }
    }

    override fun onRemoveDefaultSimSelected() {
        val number = if (currentTab == PhoneTab.RECENTS) {
            getSelectedRecents().firstOrNull()?.phoneNumber
        } else {
            getSelectedContacts().firstOrNull()?.getPrimaryNumber()
        } ?: return
        config.removeCustomSIM("tel:$number")
        onClearSelection()
    }

    override fun onSendSmsSelected() {
        val recipient = if (currentTab == PhoneTab.RECENTS) {
            TextUtils.join(";", getSelectedRecents().map { it.phoneNumber })
        } else {
            val nums = getSelectedContacts().mapNotNull { c ->
                c.phoneNumbers.firstOrNull { it.isPrimary }?.normalizedNumber
                    ?: c.phoneNumbers.firstOrNull()?.normalizedNumber
            }
            TextUtils.join(";", nums)
        }
        if (recipient.isNotEmpty()) {
            launchSendSMSIntent(recipient)
        }
    }

    override fun onDeleteSelectedContacts() {
        val selected = getSelectedContacts()
        if (selected.isEmpty()) return
        handlePermission(PERMISSION_WRITE_CONTACTS) { granted ->
            if (granted) {
                val ids = ArrayList(selected.map { it.rawId })
                SimpleContactsHelper(this).deleteContactRawIDs(ids) {
                    runOnUiThread {
                        onClearSelection()
                        refreshContactsAndFavorites()
                    }
                }
            }
        }
    }

    override fun onBlockOrUnblockSelectedContacts() {
        val contact = getSelectedContacts().firstOrNull() ?: return
        isContactBlocked(contact) { blocked ->
            val success = if (blocked) unblockContact(contact) else blockContact(contact)
            val msgRes = when {
                blocked && success -> R.string.unblock_contact_success
                blocked -> R.string.unblock_contact_fail
                success -> R.string.block_contact_success
                else -> R.string.block_contact_fail
            }
            toast(msgRes)
            onClearSelection()
        }
    }

    @SuppressLint("NewApi")
    override fun onCreateShortcutSelectedContact() {
        if (!isOreoPlus()) return
        val contact = getSelectedContacts().firstOrNull() ?: return
        val manager = shortcutManager
        if (manager.isRequestPinShortcutSupported) {
            SimpleContactsHelper(this).getShortcutImage(contact.photoUri, contact.getNameToDisplay()) { image ->
                runOnUiThread {
                    handlePermission(PERMISSION_CALL_PHONE) { hasCallPerm ->
                        val action = if (hasCallPerm) Intent.ACTION_CALL else Intent.ACTION_DIAL
                        val intent = Intent(action).apply {
                            data = Uri.fromParts("tel", contact.getPrimaryNumber(), null)
                        }
                        val shortcut = ShortcutInfo.Builder(this, contact.hashCode().toString())
                            .setShortLabel(contact.getNameToDisplay())
                            .setIcon(Icon.createWithBitmap(image))
                            .setIntent(intent)
                            .build()
                        manager.requestPinShortcut(shortcut, null)
                        onClearSelection()
                    }
                }
            }
        }
    }

    override fun onViewSelectedContactDetails() {
        if (currentTab == PhoneTab.RECENTS) {
            val call = getSelectedRecents().firstOrNull() ?: return
            val contact = uiState.value.cachedContacts.find { it.name == call.name && it.doesHavePhoneNumber(call.phoneNumber) }
            if (contact != null) startContactDetailsIntent(contact)
        } else {
            val contact = getSelectedContacts().firstOrNull() ?: return
            startContactDetailsIntent(contact)
        }
    }

    override fun onAddSelectedRecentToContact() {
        val call = getSelectedRecents().firstOrNull() ?: return
        startAddContactIntent(call.phoneNumber)
    }

    override fun onCopySelectedRecentNumber() {
        val call = getSelectedRecents().firstOrNull() ?: return
        copyToClipboard(call.phoneNumber)
        onClearSelection()
    }

    override fun onRemoveSelectedRecents() {
        val callsToRemove = getSelectedRecents()
        if (callsToRemove.isEmpty()) return
        handlePermission(PERMISSION_WRITE_CALL_LOG) { granted ->
            if (granted) {
                val ids = ArrayList<Int>()
                callsToRemove.forEach {
                    ids.add(it.id)
                    it.groupedCalls?.mapTo(ids) { sub -> sub.id }
                }
                recentsHelper.removeRecentCalls(ids) {
                    runOnUiThread {
                        onClearSelection()
                        refreshRecents(loadAll = false)
                    }
                }
            }
        }
    }

    override fun onBlockSelectedRecents() {
        val callsToBlock = getSelectedRecents()
        if (callsToBlock.isEmpty()) return
        ensureBackgroundThread {
            callsToBlock.forEach { addBlockedNumber(it.phoneNumber) }
            runOnUiThread {
                onClearSelection()
                refreshRecents(loadAll = false)
            }
        }
    }

    override fun onClearCallHistory() {
        recentsHelper.removeAllRecentCalls(this) {
            runOnUiThread {
                allRecents.value = emptyList()
                recomputeDisplayedLists()
            }
        }
    }

    override fun onApplySorting(newSorting: Int, customSelected: Boolean) {
        if (currentTab == PhoneTab.FAVORITES) {
            config.isCustomOrderSelected = customSelected
        }
        if (!customSelected) {
            config.sorting = newSorting
            Contact.sorting = newSorting
        }
        uiState.update {
            it.copy(
                sortingMask = config.sorting,
                isFavoritesCustomOrder = config.isCustomOrderSelected,
            )
        }
        refreshContactsAndFavorites()
    }

    override fun onOpenFilterSources() {
        val helper = ContactsHelper(this)
        helper.getContactSources { sources ->
            val counts = sources.map { source ->
                source.copy(count = allContacts.value.count { it.source == source.name })
            }
            val visible = getVisibleContactSources().toSet()
            runOnUiThread {
                uiState.update {
                    it.copy(
                        availableSources = counts,
                        selectedSourceKeys = visible,
                    )
                }
            }
        }
    }

    override fun onApplyFilterSources(selectedSources: List<ContactSource>) {
        val allSources = uiState.value.availableSources
        val ignored = allSources.filter { it !in selectedSources }.map {
            if (it.type == SMT_PRIVATE) SMT_PRIVATE else it.getFullIdentifier()
        }.toHashSet()
        config.ignoredContactSources = ignored
        refreshAllData()
    }

    override fun onChangeFavoritesViewType(viewType: Int) {
        config.viewType = viewType
        uiState.update { it.copy(favoritesViewType = viewType) }
    }

    override fun onChangeFavoritesGridColumns(columns: Int) {
        config.contactsGridColumnCount = columns
        uiState.update { it.copy(favoritesGridColumns = columns) }
    }
}
