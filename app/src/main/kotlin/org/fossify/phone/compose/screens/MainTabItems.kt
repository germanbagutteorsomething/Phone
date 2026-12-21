package org.fossify.phone.compose.screens

import android.provider.CallLog.Calls
import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.google.i18n.phonenumbers.NumberParseException
import com.google.i18n.phonenumbers.PhoneNumberUtil
import com.google.i18n.phonenumbers.Phonenumber
import com.google.i18n.phonenumbers.geocoding.PhoneNumberOfflineGeocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fossify.commons.extensions.formatDateOrTime
import org.fossify.commons.extensions.formatPhoneNumber
import org.fossify.commons.extensions.formatSecondsToShortTimeString
import org.fossify.commons.extensions.formatTime
import org.fossify.commons.helpers.VIEW_TYPE_GRID
import org.fossify.commons.helpers.isNougatPlus
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.R
import org.fossify.phone.compose.components.ContactAvatar
import org.fossify.phone.compose.glass.LiquidGlassCard
import org.fossify.phone.compose.theme.LocalPhoneColors
import org.fossify.phone.extensions.getDayCode
import org.fossify.phone.models.CallLogItem
import org.fossify.phone.models.RecentCall
import org.joda.time.DateTime
import java.util.Locale

fun buildHighlightedText(text: String, query: String, highlightColor: Color): AnnotatedString {
    if (query.isBlank()) return AnnotatedString(text)
    val startIndex = text.indexOf(query, ignoreCase = true)
    if (startIndex < 0) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text.substring(0, startIndex))
        withStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold)) {
            append(text.substring(startIndex, startIndex + query.length))
        }
        append(text.substring(startIndex + query.length))
    }
}

@Composable
fun GlassEmptyState(
    icon: ImageVector,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalPhoneColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        LiquidGlassCard(
            cornerRadius = 26.dp,
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    colors.primary.copy(alpha = 0.24f),
                                    colors.primary.copy(alpha = 0.06f),
                                )
                            )
                        )
                        .border(1.dp, colors.primary.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(36.dp),
                    )
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
                if (actionLabel != null && onAction != null) {
                    Button(
                        onClick = onAction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary,
                        ),
                    ) {
                        Text(text = actionLabel)
                    }
                }
            }
        }
    }
}

@Composable
fun AlphabetFastScroller(
    letters: List<Pair<String, Int>>,
    listState: LazyListState,
    topPadding: Dp,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    if (letters.isEmpty()) return
    val colors = LocalPhoneColors.current
    val scope = rememberCoroutineScope()
    var railHeight by remember { mutableStateOf(1) }
    var activeLetter by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(top = topPadding + 6.dp, bottom = bottomPadding + 6.dp, end = 4.dp),
    ) {
        AnimatedVisibility(
            visible = activeLetter != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 36.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = activeLetter.orEmpty(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(24.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.glassSurfaceElevated.copy(alpha = 0.65f))
                .border(0.8.dp, colors.glassBorderSubtle, RoundedCornerShape(12.dp))
                .onSizeChanged { railHeight = it.height.coerceAtLeast(1) }
                .pointerInput(letters) {
                    detectVerticalDragGestures(
                        onDragEnd = { activeLetter = null },
                        onDragCancel = { activeLetter = null },
                        onVerticalDrag = { change, _ ->
                            val frac = (change.position.y / railHeight.toFloat()).coerceIn(0f, 0.999f)
                            val idx = (frac * letters.size).toInt().coerceIn(0, letters.lastIndex)
                            val (letter, targetIndex) = letters[idx]
                            activeLetter = letter
                            scope.launch {
                                listState.scrollToItem(targetIndex)
                            }
                        },
                    )
                }
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            val step = if (letters.size > 20) 2 else 1
            letters.filterIndexed { index, _ -> index % step == 0 }.forEach { (letter, _) ->
                Text(
                    text = letter,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (activeLetter == letter) colors.primary else colors.textSecondary,
                    fontWeight = if (activeLetter == letter) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
fun ContactCardRow(
    contact: Contact,
    highlightQuery: String,
    isSelected: Boolean,
    showPhoneNumber: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onAvatarClick: () -> Unit,
) {
    val colors = LocalPhoneColors.current
    val displayName = contact.getNameToDisplay()
    val subtitle = if (showPhoneNumber) contact.phoneNumbers.firstOrNull()?.value.orEmpty() else ""

    LiquidGlassCard(
        cornerRadius = 20.dp,
        selected = isSelected,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("contact_card_${contact.rawId}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                ContactAvatar(
                    name = displayName,
                    photoUri = contact.photoUri,
                    size = 46.dp,
                    onClick = onAvatarClick,
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier
                            .size(18.dp)
                            .align(Alignment.BottomEnd)
                            .background(Color.White, CircleShape),
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildHighlightedText(displayName, highlightQuery, colors.primary),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildHighlightedText(subtitle, highlightQuery, colors.primary),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (trailingContent != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailingContent()
            }
        }
    }
}

@Composable
fun ContactsTabContent(
    contacts: List<Contact>,
    hasPermission: Boolean,
    searchQuery: String,
    selectedIds: Set<Int>,
    contentPadding: PaddingValues,
    topOverlayPadding: Dp,
    bottomOverlayPadding: Dp,
    onContactClick: (Contact) -> Unit,
    onContactLongClick: (Contact) -> Unit,
    onContactAvatarClick: (Contact) -> Unit,
    onCreateContact: () -> Unit,
    onRequestPermission: () -> Unit,
) {
    if (contacts.isEmpty()) {
        val msg = if (hasPermission) stringResource(id = R.string.no_contacts_found) else stringResource(id = R.string.could_not_access_contacts)
        val action = if (hasPermission) stringResource(id = R.string.create_new_contact) else stringResource(id = R.string.request_access)
        GlassEmptyState(
            icon = Icons.Rounded.Contacts,
            message = msg,
            actionLabel = action,
            onAction = if (hasPermission) onCreateContact else onRequestPermission,
        )
        return
    }

    val listState = rememberLazyListState()
    val letterIndices = remember(contacts) {
        val map = LinkedHashMap<String, Int>()
        contacts.forEachIndexed { index, contact ->
            val first = contact.getNameToDisplay().trim().firstOrNull()?.uppercaseChar()?.toString() ?: "#"
            val key = if (first[0].isLetter()) first else "#"
            if (!map.containsKey(key)) {
                map[key] = index
            }
        }
        map.entries.map { it.key to it.value }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
        ) {
            itemsIndexed(contacts, key = { index, contact -> "${contact.rawId}_$index" }) { _, contact ->
                val isSelected = selectedIds.contains(contact.rawId)
                ContactCardRow(
                    contact = contact,
                    highlightQuery = searchQuery,
                    isSelected = isSelected,
                    onClick = { onContactClick(contact) },
                    onLongClick = { onContactLongClick(contact) },
                    onAvatarClick = {
                        if (selectedIds.isNotEmpty()) onContactClick(contact) else onContactAvatarClick(contact)
                    },
                )
            }
        }

        AlphabetFastScroller(
            letters = letterIndices,
            listState = listState,
            topPadding = topOverlayPadding,
            bottomPadding = bottomOverlayPadding,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

@Composable
fun FavoritesTabContent(
    favorites: List<Contact>,
    hasPermission: Boolean,
    viewType: Int,
    gridColumns: Int,
    isCustomOrder: Boolean,
    searchQuery: String,
    selectedIds: Set<Int>,
    contentPadding: PaddingValues,
    topOverlayPadding: Dp,
    bottomOverlayPadding: Dp,
    onContactClick: (Contact) -> Unit,
    onContactLongClick: (Contact) -> Unit,
    onContactAvatarClick: (Contact) -> Unit,
    onMoveFavorite: (fromIndex: Int, toIndex: Int) -> Unit,
    onRequestPermission: () -> Unit,
) {
    val colors = LocalPhoneColors.current
    if (favorites.isEmpty()) {
        val msg = if (hasPermission) stringResource(id = R.string.no_contacts_found) else stringResource(id = R.string.could_not_access_contacts)
        val action = if (!hasPermission) stringResource(id = R.string.request_access) else null
        GlassEmptyState(
            icon = Icons.Rounded.Star,
            message = msg,
            actionLabel = action,
            onAction = if (!hasPermission) onRequestPermission else null,
        )
        return
    }

    if (viewType == VIEW_TYPE_GRID) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(gridColumns.coerceIn(1, 6)),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
        ) {
            gridItemsIndexed(favorites, key = { index, item -> "${item.rawId}_$index" }) { _, contact ->
                val isSelected = selectedIds.contains(contact.rawId)
                val displayName = contact.getNameToDisplay()
                LiquidGlassCard(
                    cornerRadius = 22.dp,
                    selected = isSelected,
                    onClick = { onContactClick(contact) },
                    onLongClick = { onContactLongClick(contact) },
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ContactAvatar(
                            name = displayName,
                            photoUri = contact.photoUri,
                            size = 58.dp,
                            onClick = {
                                if (selectedIds.isNotEmpty()) onContactClick(contact) else onContactAvatarClick(contact)
                            },
                        )
                        Text(
                            text = buildHighlightedText(displayName, searchQuery, colors.primary),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    } else {
        val listState = rememberLazyListState()
        val letterIndices = remember(favorites) {
            val map = LinkedHashMap<String, Int>()
            favorites.forEachIndexed { index, contact ->
                val first = contact.getNameToDisplay().trim().firstOrNull()?.uppercaseChar()?.toString() ?: "#"
                val key = if (first[0].isLetter()) first else "#"
                if (!map.containsKey(key)) map[key] = index
            }
            map.entries.map { it.key to it.value }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
            ) {
                items(favorites.size, key = { idx -> "${favorites[idx].rawId}_$idx" }) { index ->
                    val contact = favorites[index]
                    val isSelected = selectedIds.contains(contact.rawId)
                    ContactCardRow(
                        contact = contact,
                        highlightQuery = searchQuery,
                        isSelected = isSelected,
                        trailingContent = if (isCustomOrder && searchQuery.isBlank() && selectedIds.isEmpty()) {
                            {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (index > 0) {
                                        IconButton(onClick = { onMoveFavorite(index, index - 1) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowUpward,
                                                contentDescription = null,
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    if (index < favorites.lastIndex) {
                                        IconButton(onClick = { onMoveFavorite(index, index + 1) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDownward,
                                                contentDescription = null,
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        } else null,
                        onClick = { onContactClick(contact) },
                        onLongClick = { onContactLongClick(contact) },
                        onAvatarClick = {
                            if (selectedIds.isNotEmpty()) onContactClick(contact) else onContactAvatarClick(contact)
                        },
                    )
                }
            }

            if (!isCustomOrder) {
                AlphabetFastScroller(
                    letters = letterIndices,
                    listState = listState,
                    topPadding = topOverlayPadding,
                    bottomPadding = bottomOverlayPadding,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
        }
    }
}

enum class RecentItemAction {
    CALL,
    CALL_SIM_1,
    CALL_SIM_2,
    SEND_SMS,
    VIEW_DETAILS,
    ADD_TO_CONTACT,
    COPY_NUMBER,
    SHOW_CALL_DETAILS,
    REMOVE_DEFAULT_SIM,
    BLOCK_NUMBER,
    REMOVE,
}

@Composable
fun RecentsTabContent(
    items: List<CallLogItem>,
    isLoading: Boolean,
    hasPermission: Boolean,
    formatPhoneNumbers: Boolean,
    areMultipleSimsAvailable: Boolean,
    searchQuery: String,
    selectedIds: Set<Int>,
    cachedContacts: List<Contact>,
    hasCustomSim: (String) -> Boolean,
    contentPadding: PaddingValues,
    onCallClick: (RecentCall) -> Unit,
    onCallLongClick: (RecentCall) -> Unit,
    onAvatarClick: (RecentCall) -> Unit,
    onItemAction: (RecentCall, RecentItemAction) -> Unit,
    onRequestPermission: () -> Unit,
) {
    val context = LocalContext.current
    val colors = LocalPhoneColors.current

    if (isLoading && items.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = colors.primary)
        }
        return
    }

    if (items.isEmpty()) {
        val msg = if (hasPermission) stringResource(id = R.string.no_previous_calls) else stringResource(id = R.string.could_not_access_the_call_history)
        val action = if (!hasPermission) stringResource(id = R.string.request_access) else null
        GlassEmptyState(
            icon = Icons.Rounded.History,
            message = msg,
            actionLabel = action,
            onAction = if (!hasPermission) onRequestPermission else null,
        )
        return
    }

    val contactsByName = remember(cachedContacts) {
        cachedContacts.groupBy { it.name }
    }
    val geoCache = remember { LruCache<String, String>(256) }
    val todayCode = remember { DateTime.now().millis.getDayCode() }
    val yesterdayCode = remember { DateTime.now().minusDays(1).millis.getDayCode() }

    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
    ) {
        itemsIndexed(
            items = items,
            key = { index, item ->
                when (item) {
                    is CallLogItem.Date -> "date_${index}_${item.dayCode}"
                    is RecentCall -> "call_${index}_${item.id}"
                }
            },
        ) { _, entry ->
            when (entry) {
                is CallLogItem.Date -> {
                    val dateLabel = when (entry.dayCode) {
                        todayCode -> stringResource(id = R.string.today)
                        yesterdayCode -> stringResource(id = R.string.yesterday)
                        else -> entry.timestamp.formatDateOrTime(
                            context = context,
                            hideTimeOnOtherDays = true,
                            showCurrentYear = false,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .padding(top = 10.dp, bottom = 2.dp, start = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.glassSurfaceElevated.copy(alpha = 0.72f))
                            .border(0.8.dp, colors.glassBorderSubtle, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary,
                        )
                    }
                }

                is RecentCall -> {
                    val isSelected = selectedIds.contains(entry.id)
                    val matchingContact = remember(entry.name, entry.phoneNumber, contactsByName) {
                        contactsByName[entry.name]?.firstOrNull { it.doesHavePhoneNumber(entry.phoneNumber) }
                    }
                    val baseName = matchingContact?.getNameToDisplay() ?: entry.name
                    val formattedBase = remember(baseName, entry.phoneNumber, formatPhoneNumbers) {
                        if (baseName == entry.phoneNumber && formatPhoneNumbers) {
                            baseName.formatPhoneNumber()
                        } else {
                            baseName
                        }
                    }
                    val withType = if (entry.specificType.isNotBlank()) {
                        "$formattedBase - ${entry.specificType}"
                    } else {
                        formattedBase
                    }
                    val finalTitle = if (entry.groupedCalls != null) {
                        "$withType (${entry.groupedCalls.size})"
                    } else {
                        withType
                    }

                    val shouldShowDuration = entry.type != Calls.MISSED_TYPE && entry.type != Calls.REJECTED_TYPE && entry.duration > 0
                    val callIcon = when (entry.type) {
                        Calls.OUTGOING_TYPE -> Icons.AutoMirrored.Rounded.CallMade
                        Calls.MISSED_TYPE -> Icons.AutoMirrored.Rounded.CallMissed
                        else -> Icons.AutoMirrored.Rounded.CallReceived
                    }
                    val callIconTint = when (entry.type) {
                        Calls.OUTGOING_TYPE -> colors.outgoingCall
                        Calls.MISSED_TYPE -> colors.missedCall
                        else -> colors.incomingCall
                    }

                    val geoCacheKey = "${entry.phoneNumber}|${matchingContact != null}"
                    val geoLocation by produceState<String?>(
                        initialValue = geoCache.get(geoCacheKey)?.ifEmpty { null },
                        key1 = geoCacheKey,
                    ) {
                        val cached = geoCache.get(geoCacheKey)
                        if (cached != null) {
                            value = cached.ifEmpty { null }
                            return@produceState
                        }
                        if (entry.isUnknownNumber || entry.phoneNumber.length < 6) {
                            geoCache.put(geoCacheKey, "")
                            value = null
                            return@produceState
                        }
                        val resolved = withContext(Dispatchers.Default) {
                            val locale = Locale.getDefault()
                            val defaultCountry = locale.country
                            val parsed = try {
                                PhoneNumberUtil.getInstance().parse(entry.phoneNumber, defaultCountry)
                            } catch (_: NumberParseException) {
                                null
                            }
                            if (parsed != null &&
                                parsed.countryCodeSource != Phonenumber.PhoneNumber.CountryCodeSource.FROM_DEFAULT_COUNTRY
                            ) {
                                val desc = PhoneNumberOfflineGeocoder.getInstance().getDescriptionForNumber(parsed, locale, defaultCountry)
                                if (desc.isNotBlank() && (desc != locale.displayCountry || matchingContact == null)) desc else ""
                            } else {
                                ""
                            }
                        }
                        geoCache.put(geoCacheKey, resolved)
                        value = resolved.ifEmpty { null }
                    }

                    var menuExpanded by remember { mutableStateOf(false) }

                    LiquidGlassCard(
                        cornerRadius = 20.dp,
                        selected = isSelected,
                        enabled = !entry.isUnknownNumber || selectedIds.isNotEmpty(),
                        onClick = { onCallClick(entry) },
                        onLongClick = { if (!entry.isUnknownNumber) onCallLongClick(entry) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recent_call_card_${entry.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box {
                                ContactAvatar(
                                    name = baseName,
                                    photoUri = entry.photoUri,
                                    size = 46.dp,
                                    onClick = {
                                        if (selectedIds.isNotEmpty()) onCallClick(entry) else onAvatarClick(entry)
                                    },
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .align(Alignment.BottomEnd)
                                            .background(Color.White, CircleShape),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = buildHighlightedText(finalTitle, searchQuery, colors.primary),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )

                                Spacer(modifier = Modifier.height(3.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = callIcon,
                                        contentDescription = null,
                                        tint = callIconTint,
                                        modifier = Modifier.size(14.dp),
                                    )

                                    Text(
                                        text = entry.startTS.formatTime(context),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (entry.type == Calls.MISSED_TYPE) colors.missedCall else colors.textSecondary,
                                    )

                                    if (shouldShowDuration) {
                                        Text(
                                            text = "• ${context.formatSecondsToShortTimeString(entry.duration)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textSecondary,
                                        )
                                    }

                                    if (areMultipleSimsAvailable && entry.simID != -1) {
                                        val simBg = if (entry.simColor != -1) Color(entry.simColor) else colors.primary
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(simBg.copy(alpha = 0.25f))
                                                .border(0.8.dp, simBg.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                                .padding(horizontal = 5.dp, vertical = 1.dp),
                                        ) {
                                            Text(
                                                text = "SIM ${entry.simID}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.textPrimary,
                                            )
                                        }
                                    }
                                }

                                val resolvedGeo = geoLocation
                                if (!resolvedGeo.isNullOrEmpty()) {
                                    Text(
                                        text = resolvedGeo,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Box {
                                IconButton(
                                    onClick = { menuExpanded = true },
                                    modifier = Modifier.testTag("recent_call_menu_${entry.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(id = R.string.more_info),
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }

                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false },
                                ) {
                                    if (!entry.isUnknownNumber) {
                                        if (areMultipleSimsAvailable) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.call_from_sim_1)) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onItemAction(entry, RecentItemAction.CALL_SIM_1)
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.call_from_sim_2)) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onItemAction(entry, RecentItemAction.CALL_SIM_2)
                                                },
                                            )
                                        } else {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.call)) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onItemAction(entry, RecentItemAction.CALL)
                                                },
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.send_sms)) },
                                            onClick = {
                                                menuExpanded = false
                                                onItemAction(entry, RecentItemAction.SEND_SMS)
                                            },
                                        )
                                        if (matchingContact != null) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.view_contact_details)) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onItemAction(entry, RecentItemAction.VIEW_DETAILS)
                                                },
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.add_number_to_contact)) },
                                            onClick = {
                                                menuExpanded = false
                                                onItemAction(entry, RecentItemAction.ADD_TO_CONTACT)
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.copy_number_to_clipboard)) },
                                            onClick = {
                                                menuExpanded = false
                                                onItemAction(entry, RecentItemAction.COPY_NUMBER)
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.show_call_details)) },
                                            onClick = {
                                                menuExpanded = false
                                                onItemAction(entry, RecentItemAction.SHOW_CALL_DETAILS)
                                            },
                                        )
                                        if (hasCustomSim("tel:${entry.phoneNumber}")) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.unset_default_sim)) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onItemAction(entry, RecentItemAction.REMOVE_DEFAULT_SIM)
                                                },
                                            )
                                        }
                                        if (isNougatPlus()) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.block_number)) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onItemAction(entry, RecentItemAction.BLOCK_NUMBER)
                                                },
                                            )
                                        }
                                    }
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.delete)) },
                                        onClick = {
                                            menuExpanded = false
                                            onItemAction(entry, RecentItemAction.REMOVE)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
