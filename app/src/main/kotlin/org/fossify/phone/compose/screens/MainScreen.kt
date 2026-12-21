package org.fossify.phone.compose.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.fossify.commons.helpers.TAB_CALL_HISTORY
import org.fossify.commons.helpers.TAB_CONTACTS
import org.fossify.commons.helpers.TAB_FAVORITES
import org.fossify.commons.helpers.VIEW_TYPE_GRID
import org.fossify.commons.helpers.VIEW_TYPE_LIST
import org.fossify.commons.models.contacts.Contact
import org.fossify.commons.models.contacts.ContactSource
import org.fossify.phone.R
import org.fossify.phone.compose.components.LiquidConfirmationDialog
import org.fossify.phone.compose.components.LiquidFilterSourcesDialog
import org.fossify.phone.compose.components.LiquidRadioDialog
import org.fossify.phone.compose.components.LiquidShowGroupedCallsDialog
import org.fossify.phone.compose.components.LiquidSortingDialog
import org.fossify.phone.compose.components.RadioChoice
import org.fossify.phone.compose.glass.LiquidGlassBackdropContainer
import org.fossify.phone.compose.glass.LiquidGlassCard
import org.fossify.phone.compose.glass.LiquidGlassCircleButton
import org.fossify.phone.compose.glass.LiquidGlassSurface
import org.fossify.phone.compose.theme.LocalPhoneColors
import org.fossify.phone.models.CallLogItem
import org.fossify.phone.models.RecentCall

enum class PhoneTab {
    CONTACTS,
    FAVORITES,
    RECENTS,
}

data class MainScreenState(
    val tabs: List<PhoneTab> = listOf(PhoneTab.CONTACTS, PhoneTab.FAVORITES, PhoneTab.RECENTS),
    val initialTabIndex: Int = 0,
    val contacts: List<Contact> = emptyList(),
    val favorites: List<Contact> = emptyList(),
    val recents: List<CallLogItem> = emptyList(),
    val cachedContacts: List<Contact> = emptyList(),
    val isRecentsLoading: Boolean = false,
    val hasContactsPermission: Boolean = true,
    val hasCallLogPermission: Boolean = true,
    val searchQuery: String = "",
    val favoritesViewType: Int = VIEW_TYPE_LIST,
    val favoritesGridColumns: Int = 3,
    val isFavoritesCustomOrder: Boolean = false,
    val sortingMask: Int = 0,
    val formatPhoneNumbers: Boolean = true,
    val areMultipleSimsAvailable: Boolean = false,
    val showMoreAppsFromUs: Boolean = false,
    val showOverlayBanner: Boolean = false,
    val selectedContactIds: Set<Int> = emptySet(),
    val selectedRecentIds: Set<Int> = emptySet(),
    val availableSources: List<ContactSource> = emptyList(),
    val selectedSourceKeys: Set<String> = emptySet(),
)

interface MainScreenActions {
    fun onPageChanged(tab: PhoneTab, index: Int)
    fun onSearchQueryChanged(query: String)
    fun onLaunchDialpad()
    fun onLaunchSettings()
    fun onLaunchAbout()
    fun onLaunchMoreApps()
    fun onCreateNewContact()
    fun onRequestContactsPermission()
    fun onRequestCallLogPermission()
    fun onDismissOverlayBanner()
    fun onOpenOverlayPermission()
    fun onContactClick(contact: Contact)
    fun onContactLongClick(contact: Contact)
    fun onContactAvatarClick(contact: Contact)
    fun onMoveFavorite(fromIndex: Int, toIndex: Int)
    fun onRecentCallClick(call: RecentCall)
    fun onRecentCallLongClick(call: RecentCall)
    fun onRecentAvatarClick(call: RecentCall)
    fun onRecentItemAction(call: RecentCall, action: RecentItemAction)
    fun hasCustomSim(telNumber: String): Boolean
    fun onClearSelection()
    fun onSelectAllCurrentTab(tab: PhoneTab)
    fun onCallSelectedWithSim(useSimOne: Boolean)
    fun onRemoveDefaultSimSelected()
    fun onSendSmsSelected()
    fun onDeleteSelectedContacts()
    fun onBlockOrUnblockSelectedContacts()
    fun onCreateShortcutSelectedContact()
    fun onViewSelectedContactDetails()
    fun onAddSelectedRecentToContact()
    fun onCopySelectedRecentNumber()
    fun onRemoveSelectedRecents()
    fun onBlockSelectedRecents()
    fun onClearCallHistory()
    fun onApplySorting(newSorting: Int, customSelected: Boolean)
    fun onOpenFilterSources()
    fun onApplyFilterSources(selectedSources: List<ContactSource>)
    fun onChangeFavoritesViewType(viewType: Int)
    fun onChangeFavoritesGridColumns(columns: Int)
}

@Composable
fun MainScreen(
    state: MainScreenState,
    actions: MainScreenActions,
) {
    val colors = LocalPhoneColors.current
    val scope = rememberCoroutineScope()
    val tabs = state.tabs.ifEmpty { listOf(PhoneTab.CONTACTS, PhoneTab.FAVORITES, PhoneTab.RECENTS) }
    val pagerState = rememberPagerState(
        initialPage = state.initialTabIndex.coerceIn(0, tabs.lastIndex),
        pageCount = { tabs.size },
    )

    LaunchedEffect(pagerState, tabs) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            tabs.getOrNull(page)?.let { tab ->
                actions.onPageChanged(tab, page)
            }
        }
    }

    LaunchedEffect(state.initialTabIndex, tabs.size) {
        val target = state.initialTabIndex.coerceIn(0, tabs.lastIndex)
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }

    val currentTab = tabs.getOrElse(pagerState.currentPage) { PhoneTab.CONTACTS }
    val isSelectionActive = state.selectedContactIds.isNotEmpty() || state.selectedRecentIds.isNotEmpty()
    val selectedCount = when (currentTab) {
        PhoneTab.RECENTS -> state.selectedRecentIds.size
        else -> state.selectedContactIds.size
    }

    // Dialog states
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showSortingDialog by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showViewTypeDialog by remember { mutableStateOf(false) }
    var showColumnCountDialog by remember { mutableStateOf(false) }
    var showGroupedCallsFor by remember { mutableStateOf<List<RecentCall>?>(null) }
    var confirmRemoveRecents by remember { mutableStateOf(false) }
    var confirmDeleteContacts by remember { mutableStateOf(false) }
    var confirmBlockNumber by remember { mutableStateOf<RecentCall?>(null) }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topOverlayPadding = statusTop + 76.dp
    val bottomOverlayPadding = navBottom + 96.dp
    val listContentPadding = PaddingValues(top = topOverlayPadding, bottom = bottomOverlayPadding)

    LiquidGlassBackdropContainer(
        animateOrbs = false,
        overlay = {
            // Layer 2: Floating Liquid Glass Top Search Bar or Contextual Action Bar
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                if (isSelectionActive) {
                    ContextualSelectionGlassBar(
                        selectedCount = selectedCount,
                        currentTab = currentTab,
                        areMultipleSimsAvailable = state.areMultipleSimsAvailable,
                        onClose = actions::onClearSelection,
                        onSelectAll = { actions.onSelectAllCurrentTab(currentTab) },
                        onSendSms = actions::onSendSmsSelected,
                        onDelete = {
                            if (currentTab == PhoneTab.RECENTS) confirmRemoveRecents = true else confirmDeleteContacts = true
                        },
                        onBlock = {
                            if (currentTab == PhoneTab.RECENTS) actions.onBlockSelectedRecents() else actions.onBlockOrUnblockSelectedContacts()
                        },
                        onCallSim1 = { actions.onCallSelectedWithSim(true) },
                        onCallSim2 = { actions.onCallSelectedWithSim(false) },
                        onViewContactDetails = actions::onViewSelectedContactDetails,
                        onCreateShortcut = actions::onCreateShortcutSelectedContact,
                        onAddRecentToContact = actions::onAddSelectedRecentToContact,
                        onCopyRecentNumber = actions::onCopySelectedRecentNumber,
                        onRemoveDefaultSim = actions::onRemoveDefaultSimSelected,
                    )
                } else {
                    FloatingSearchGlassBar(
                        query = state.searchQuery,
                        onQueryChange = actions::onSearchQueryChanged,
                        currentTab = currentTab,
                        favoritesViewType = state.favoritesViewType,
                        showMoreApps = state.showMoreAppsFromUs,
                        onClearCallHistory = { showClearHistoryDialog = true },
                        onCreateContact = actions::onCreateNewContact,
                        onSort = { showSortingDialog = true },
                        onFilter = {
                            actions.onOpenFilterSources()
                            showFilterDialog = true
                        },
                        onChangeViewType = { showViewTypeDialog = true },
                        onColumnCount = { showColumnCountDialog = true },
                        onSettings = actions::onLaunchSettings,
                        onAbout = actions::onLaunchAbout,
                        onMoreApps = actions::onLaunchMoreApps,
                    )
                }
            }

            // Overlay permission prompt banner above bottom dock if needed
            AnimatedVisibility(
                visible = state.showOverlayBanner && !isSelectionActive,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 90.dp),
            ) {
                LiquidGlassCard(
                    cornerRadius = 20.dp,
                    accentTint = colors.primary,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(id = R.string.allow_displaying_over_other_apps),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = actions::onOpenOverlayPermission) {
                            Text(text = stringResource(id = R.string.ok), color = colors.primary, fontWeight = FontWeight.SemiBold)
                        }
                        IconButton(onClick = actions::onDismissOverlayBanner) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(id = R.string.close),
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Layer 3: Floating Liquid Glass Bottom Tab Dock + Dialpad Orb
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                if (tabs.size > 1) {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp),
                        cornerRadius = 32.dp,
                        blurRadius = 18.dp,
                        refractionStrength = 18.dp,
                        refractionHeight = 16.dp,
                        dispersion = 0.55f,
                        elevation = 12.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            tabs.forEachIndexed { index, tab ->
                                val selected = pagerState.currentPage == index
                                val (labelRes, selectedIcon, unselectedIcon) = when (tab) {
                                    PhoneTab.CONTACTS -> Triple(R.string.contacts_tab, Icons.Rounded.Person, Icons.Outlined.Person)
                                    PhoneTab.FAVORITES -> Triple(R.string.favorites_tab, Icons.Rounded.Star, Icons.Outlined.StarBorder)
                                    PhoneTab.RECENTS -> Triple(R.string.call_history_tab, Icons.Rounded.History, Icons.Outlined.History)
                                }
                                val label = stringResource(id = labelRes)
                                val pillShape = RoundedCornerShape(26.dp)
                                val pillBg by animateColorAsState(
                                    targetValue = if (selected) colors.primary.copy(alpha = 0.24f) else Color.Transparent,
                                    animationSpec = tween(180),
                                    label = "tab_pill_bg",
                                )
                                val pillBorder by animateColorAsState(
                                    targetValue = if (selected) colors.primary.copy(alpha = 0.58f) else Color.Transparent,
                                    animationSpec = tween(180),
                                    label = "tab_pill_border",
                                )
                                val contentTint by animateColorAsState(
                                    targetValue = if (selected) colors.primary else colors.textSecondary,
                                    animationSpec = tween(180),
                                    label = "tab_content_tint",
                                )

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .clip(pillShape)
                                        .background(pillBg, pillShape)
                                        .then(
                                            if (selected) Modifier.border(1.dp, pillBorder, pillShape) else Modifier
                                        )
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                        ) {
                                            scope.launch {
                                                pagerState.animateScrollToPage(
                                                    page = index,
                                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                                )
                                            }
                                        }
                                        .testTag("bottom_tab_${tab.name.lowercase()}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (selected) selectedIcon else unselectedIcon,
                                            contentDescription = label,
                                            tint = contentTint,
                                            modifier = Modifier.size(21.dp),
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = contentTint,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))
                }

                LiquidGlassCircleButton(
                    onClick = actions::onLaunchDialpad,
                    size = 64.dp,
                    accentTint = colors.primary,
                    useLiveBackdrop = true,
                    elevation = 14.dp,
                    modifier = Modifier
                        .size(64.dp)
                        .testTag("main_dialpad_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Dialpad,
                        contentDescription = stringResource(id = R.string.dialpad),
                        tint = colors.onPrimary,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        },
    ) {
        // Layer 1: Scrollable Tabs inside Backdrop Container
        Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { pageIndex ->
                when (tabs[pageIndex]) {
                    PhoneTab.CONTACTS -> ContactsTabContent(
                        contacts = state.contacts,
                        hasPermission = state.hasContactsPermission,
                        searchQuery = state.searchQuery,
                        selectedIds = state.selectedContactIds,
                        contentPadding = listContentPadding,
                        topOverlayPadding = topOverlayPadding,
                        bottomOverlayPadding = bottomOverlayPadding,
                        onContactClick = actions::onContactClick,
                        onContactLongClick = actions::onContactLongClick,
                        onContactAvatarClick = actions::onContactAvatarClick,
                        onCreateContact = actions::onCreateNewContact,
                        onRequestPermission = actions::onRequestContactsPermission,
                    )

                    PhoneTab.FAVORITES -> FavoritesTabContent(
                        favorites = state.favorites,
                        hasPermission = state.hasContactsPermission,
                        viewType = state.favoritesViewType,
                        gridColumns = state.favoritesGridColumns,
                        isCustomOrder = state.isFavoritesCustomOrder,
                        searchQuery = state.searchQuery,
                        selectedIds = state.selectedContactIds,
                        contentPadding = listContentPadding,
                        topOverlayPadding = topOverlayPadding,
                        bottomOverlayPadding = bottomOverlayPadding,
                        onContactClick = actions::onContactClick,
                        onContactLongClick = actions::onContactLongClick,
                        onContactAvatarClick = actions::onContactAvatarClick,
                        onMoveFavorite = actions::onMoveFavorite,
                        onRequestPermission = actions::onRequestContactsPermission,
                    )

                    PhoneTab.RECENTS -> RecentsTabContent(
                        items = state.recents,
                        isLoading = state.isRecentsLoading,
                        hasPermission = state.hasCallLogPermission,
                        formatPhoneNumbers = state.formatPhoneNumbers,
                        areMultipleSimsAvailable = state.areMultipleSimsAvailable,
                        searchQuery = state.searchQuery,
                        selectedIds = state.selectedRecentIds,
                        cachedContacts = state.cachedContacts,
                        hasCustomSim = actions::hasCustomSim,
                        contentPadding = listContentPadding,
                        onCallClick = actions::onRecentCallClick,
                        onCallLongClick = actions::onRecentCallLongClick,
                        onAvatarClick = actions::onRecentAvatarClick,
                        onItemAction = { call, action ->
                            when (action) {
                                RecentItemAction.SHOW_CALL_DETAILS -> {
                                    showGroupedCallsFor = call.groupedCalls ?: listOf(call)
                                }
                                RecentItemAction.BLOCK_NUMBER -> {
                                    confirmBlockNumber = call
                                }
                                else -> actions.onRecentItemAction(call, action)
                            }
                        },
                        onRequestPermission = actions::onRequestCallLogPermission,
                    )
                }
            }
        }
    }

    // Liquid Glass Dialogs
    if (showClearHistoryDialog) {
        val text = "${stringResource(id = R.string.clear_history_confirmation)}\n\n${stringResource(id = R.string.cannot_be_undone)}"
        LiquidConfirmationDialog(
            title = stringResource(id = R.string.clear_call_history),
            message = text,
            onConfirm = actions::onClearCallHistory,
            onDismiss = { showClearHistoryDialog = false },
        )
    }

    if (showSortingDialog) {
        LiquidSortingDialog(
            currentSorting = state.sortingMask,
            isCustomOrderSelected = state.isFavoritesCustomOrder,
            showCustomSorting = currentTab == PhoneTab.FAVORITES,
            onConfirm = actions::onApplySorting,
            onDismiss = { showSortingDialog = false },
        )
    }

    if (showFilterDialog && state.availableSources.isNotEmpty()) {
        LiquidFilterSourcesDialog(
            sources = state.availableSources,
            initiallySelectedKeys = state.selectedSourceKeys,
            onConfirm = actions::onApplyFilterSources,
            onDismiss = { showFilterDialog = false },
        )
    }

    if (showViewTypeDialog) {
        LiquidRadioDialog(
            title = stringResource(id = R.string.change_view_type),
            items = listOf(
                RadioChoice(VIEW_TYPE_LIST, stringResource(id = R.string.list_view)),
                RadioChoice(VIEW_TYPE_GRID, stringResource(id = R.string.grid)),
            ),
            selectedValue = state.favoritesViewType,
            onSelect = actions::onChangeFavoritesViewType,
            onDismiss = { showViewTypeDialog = false },
        )
    }

    if (showColumnCountDialog) {
        val choices = (1..6).map { count ->
            RadioChoice(count, pluralStringResource(id = R.plurals.column_counts, count = count, count))
        }
        LiquidRadioDialog(
            title = stringResource(id = R.string.column_count),
            items = choices,
            selectedValue = state.favoritesGridColumns,
            onSelect = actions::onChangeFavoritesGridColumns,
            onDismiss = { showColumnCountDialog = false },
        )
    }

    showGroupedCallsFor?.let { grouped ->
        LiquidShowGroupedCallsDialog(
            recentCalls = grouped,
            onCallClick = actions::onRecentCallClick,
            onDismiss = { showGroupedCallsFor = null },
        )
    }

    if (confirmRemoveRecents) {
        LiquidConfirmationDialog(
            title = stringResource(id = R.string.delete),
            message = stringResource(id = R.string.remove_confirmation),
            onConfirm = actions::onRemoveSelectedRecents,
            onDismiss = { confirmRemoveRecents = false },
        )
    }

    if (confirmDeleteContacts) {
        val label = pluralStringResource(id = R.plurals.delete_contacts, count = state.selectedContactIds.size, state.selectedContactIds.size)
        LiquidConfirmationDialog(
            title = stringResource(id = R.string.delete),
            message = stringResource(id = R.string.deletion_confirmation, label),
            onConfirm = actions::onDeleteSelectedContacts,
            onDismiss = { confirmDeleteContacts = false },
        )
    }

    confirmBlockNumber?.let { target ->
        LiquidConfirmationDialog(
            title = stringResource(id = R.string.block_number),
            message = stringResource(id = R.string.block_confirmation, target.phoneNumber),
            onConfirm = { actions.onRecentItemAction(target, RecentItemAction.BLOCK_NUMBER) },
            onDismiss = { confirmBlockNumber = null },
        )
    }
}

@Composable
private fun FloatingSearchGlassBar(
    query: String,
    onQueryChange: (String) -> Unit,
    currentTab: PhoneTab,
    favoritesViewType: Int,
    showMoreApps: Boolean,
    onClearCallHistory: () -> Unit,
    onCreateContact: () -> Unit,
    onSort: () -> Unit,
    onFilter: () -> Unit,
    onChangeViewType: () -> Unit,
    onColumnCount: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
    onMoreApps: () -> Unit,
) {
    val colors = LocalPhoneColors.current
    val focusManager = LocalFocusManager.current
    var menuExpanded by remember { mutableStateOf(false) }

    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp),
        cornerRadius = 29.dp,
        blurRadius = 18.dp,
        refractionStrength = 14.dp,
        refractionHeight = 14.dp,
        dispersion = 0.45f,
        elevation = 8.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = stringResource(id = R.string.search),
                tint = colors.textSecondary,
                modifier = Modifier
                    .padding(start = 12.dp, end = 8.dp)
                    .size(21.dp),
            )

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(id = R.string.search),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textSecondary,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("main_search_input"),
                )
            }

            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.testTag("main_search_clear_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(id = R.string.delete),
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (currentTab == PhoneTab.CONTACTS) {
                IconButton(
                    onClick = onCreateContact,
                    modifier = Modifier.testTag("create_new_contact_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonAdd,
                        contentDescription = stringResource(id = R.string.create_new_contact),
                        tint = colors.textPrimary,
                        modifier = Modifier.size(21.dp),
                    )
                }
            } else if (currentTab == PhoneTab.RECENTS) {
                IconButton(
                    onClick = onClearCallHistory,
                    modifier = Modifier.testTag("clear_call_history_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = stringResource(id = R.string.clear_call_history),
                        tint = colors.textPrimary,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }

            if (currentTab != PhoneTab.RECENTS) {
                IconButton(onClick = onSort) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Sort,
                        contentDescription = stringResource(id = R.string.sort_by),
                        tint = colors.textPrimary,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("main_overflow_menu_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(id = R.string.more_info),
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    if (currentTab != PhoneTab.RECENTS) {
                        DropdownMenuItem(
                            text = { Text(stringResource(id = R.string.filter)) },
                            leadingIcon = { Icon(Icons.Rounded.FilterList, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onFilter()
                            },
                        )
                    }
                    if (currentTab == PhoneTab.FAVORITES) {
                        DropdownMenuItem(
                            text = { Text(stringResource(id = R.string.change_view_type)) },
                            onClick = {
                                menuExpanded = false
                                onChangeViewType()
                            },
                        )
                        if (favoritesViewType == VIEW_TYPE_GRID) {
                            DropdownMenuItem(
                                text = { Text(stringResource(id = R.string.column_count)) },
                                onClick = {
                                    menuExpanded = false
                                    onColumnCount()
                                },
                            )
                        }
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(id = R.string.settings)) },
                        onClick = {
                            menuExpanded = false
                            onSettings()
                        },
                    )
                    if (showMoreApps) {
                        DropdownMenuItem(
                            text = { Text(stringResource(id = R.string.more_fossify_apps)) },
                            onClick = {
                                menuExpanded = false
                                onMoreApps()
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(id = R.string.about)) },
                        onClick = {
                            menuExpanded = false
                            onAbout()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ContextualSelectionGlassBar(
    selectedCount: Int,
    currentTab: PhoneTab,
    areMultipleSimsAvailable: Boolean,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onSendSms: () -> Unit,
    onDelete: () -> Unit,
    onBlock: () -> Unit,
    onCallSim1: () -> Unit,
    onCallSim2: () -> Unit,
    onViewContactDetails: () -> Unit,
    onCreateShortcut: () -> Unit,
    onAddRecentToContact: () -> Unit,
    onCopyRecentNumber: () -> Unit,
    onRemoveDefaultSim: () -> Unit,
) {
    val colors = LocalPhoneColors.current
    var overflow by remember { mutableStateOf(false) }

    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp),
        cornerRadius = 29.dp,
        blurRadius = 18.dp,
        refractionStrength = 14.dp,
        refractionHeight = 14.dp,
        accentTint = colors.primary,
        tintAlpha = 0.34f,
        elevation = 10.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close), tint = colors.textPrimary)
            }
            Text(
                text = selectedCount.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onSendSms) {
                Icon(Icons.AutoMirrored.Rounded.Message, contentDescription = stringResource(R.string.send_sms), tint = colors.textPrimary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.delete), tint = colors.textPrimary)
            }
            IconButton(onClick = onSelectAll) {
                Icon(Icons.Rounded.SelectAll, contentDescription = stringResource(R.string.select_all), tint = colors.textPrimary)
            }
            Box {
                IconButton(onClick = { overflow = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.more_info), tint = colors.textPrimary)
                }
                DropdownMenu(expanded = overflow, onDismissRequest = { overflow = false }) {
                    if (selectedCount == 1 && areMultipleSimsAvailable) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.call_from_sim_1)) },
                            onClick = { overflow = false; onCallSim1() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.call_from_sim_2)) },
                            onClick = { overflow = false; onCallSim2() },
                        )
                    }
                    if (selectedCount == 1) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.view_contact_details)) },
                            onClick = { overflow = false; onViewContactDetails() },
                        )
                        if (currentTab == PhoneTab.RECENTS) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.add_number_to_contact)) },
                                onClick = { overflow = false; onAddRecentToContact() },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.copy_number_to_clipboard)) },
                                onClick = { overflow = false; onCopyRecentNumber() },
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.create_shortcut)) },
                                onClick = { overflow = false; onCreateShortcut() },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.unset_default_sim)) },
                            onClick = { overflow = false; onRemoveDefaultSim() },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.block_number)) },
                        leadingIcon = { Icon(Icons.Rounded.Block, contentDescription = null) },
                        onClick = { overflow = false; onBlock() },
                    )
                }
            }
        }
    }
}
