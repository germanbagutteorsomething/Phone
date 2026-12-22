package org.fossify.phone.compose.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Call
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fossify.commons.models.contacts.Contact
import org.fossify.phone.R
import org.fossify.phone.compose.components.LiquidDialpadGrid
import org.fossify.phone.compose.components.LiquidTopBar
import org.fossify.phone.compose.glass.LiquidGlassBackdropContainer
import org.fossify.phone.compose.glass.LiquidGlassCircleButton
import org.fossify.phone.compose.glass.LiquidGlassSurface
import org.fossify.phone.compose.theme.LocalPhoneColors

data class DialpadScreenState(
    val inputNumber: String = "",
    val matchingContacts: List<Contact> = emptyList(),
    val hideNumbers: Boolean = false,
    val hasRussianLocale: Boolean = false,
    val enableVibration: Boolean = true,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DialpadScreen(
    state: DialpadScreenState,
    onNavigateBack: () -> Unit,
    onAddNumberToContact: () -> Unit,
    onContactClick: (Contact) -> Unit,
    onContactAvatarClick: (Contact) -> Unit,
    onKeyDown: (Char) -> Unit,
    onKeyUp: (Char) -> Unit,
    onKeyLongPress: (Char) -> Unit,
    onBackspaceClick: () -> Unit,
    onBackspaceLongClick: () -> Unit,
    onCallClick: () -> Unit,
    onCallLongClick: () -> Unit,
) {
    val colors = LocalPhoneColors.current
    val density = LocalDensity.current
    val sheetHeightDp = remember { androidx.compose.runtime.mutableStateOf(390.dp) }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topPadding = statusTop + 76.dp
    val listState = rememberLazyListState()

    val letterIndices = remember(state.matchingContacts) {
        val map = LinkedHashMap<String, Int>()
        state.matchingContacts.forEachIndexed { index, contact ->
            val first = contact.getNameToDisplay().trim().firstOrNull()?.uppercaseChar()?.toString() ?: "#"
            val key = if (first[0].isLetter()) first else "#"
            if (!map.containsKey(key)) map[key] = index
        }
        map.entries.map { it.key to it.value }
    }

    LiquidGlassBackdropContainer(
        animateOrbs = false,
        overlay = {
            // Layer 2: Floating Glass Top Bar
            LiquidTopBar(
                title = stringResource(id = R.string.dialpad),
                onNavigateBack = onNavigateBack,
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                IconButton(
                    onClick = onAddNumberToContact,
                    modifier = Modifier.testTag("add_number_to_contact_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonAdd,
                        contentDescription = stringResource(id = R.string.add_number_to_contact),
                        tint = colors.textPrimary,
                    )
                }
            }

            // Layer 3: Floating Liquid Glass Dialpad Sheet
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .onSizeChanged { size ->
                        sheetHeightDp.value = with(density) { size.height.toDp() }
                    },
            ) {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 32.dp,
                    blurRadius = 20.dp,
                    elevation = 10.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Number display + backspace
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Spacer(modifier = Modifier.width(48.dp))
                            val numberSp = when {
                                state.inputNumber.length > 17 -> 19f
                                state.inputNumber.length > 12 -> 24f
                                else -> 30f
                            }
                            if (state.inputNumber.isEmpty()) {
                                Text(
                                    text = stringResource(id = R.string.type_or_tap_digits),
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Normal,
                                    ),
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("dialpad_number_display"),
                                )
                            } else {
                                Text(
                                    text = state.inputNumber,
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = (numberSp * colors.fontScale).sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("dialpad_number_display"),
                                )
                            }
                            val hasInput = state.inputNumber.isNotEmpty()
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .alpha(if (hasInput) 1f else 0.32f)
                                    .clip(RoundedCornerShape(24.dp))
                                    .combinedClickable(
                                        enabled = hasInput,
                                        onClick = onBackspaceClick,
                                        onLongClick = onBackspaceLongClick,
                                    )
                                    .testTag("dialpad_backspace_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = stringResource(id = R.string.delete),
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        // Emerald underline indicator
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .height(2.dp)
                                .background(colors.primary, RoundedCornerShape(1.dp)),
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        LiquidDialpadGrid(
                            hideNumbers = state.hideNumbers,
                            hasRussianLocale = state.hasRussianLocale,
                            enableHaptics = state.enableVibration,
                            keyHeight = 58.dp,
                            onKeyDown = onKeyDown,
                            onKeyUp = onKeyUp,
                            onKeyLongPress = onKeyLongPress,
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(colors.primary)
                                .combinedClickable(
                                    onClick = onCallClick,
                                    onLongClick = onCallLongClick,
                                )
                                .testTag("dialpad_call_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = stringResource(id = R.string.call_number),
                                tint = colors.onPrimary,
                                modifier = Modifier.size(28.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Hold 0 for + • Hold 1–9 for speed dial • Right-click Call for SIM",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        },
    ) {
        // Layer 1: Scrollable T9 Matching Contacts List behind floating glass sheet
        Box(modifier = Modifier.fillMaxSize()) {
            if (state.matchingContacts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = topPadding + 32.dp, start = 24.dp, end = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(id = R.string.no_contacts_found),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        top = topPadding,
                        bottom = sheetHeightDp.value + 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                ) {
                    itemsIndexed(state.matchingContacts, key = { index, contact -> "${contact.rawId}_$index" }) { _, contact ->
                        ContactCardRow(
                            contact = contact,
                            highlightQuery = state.inputNumber,
                            isSelected = false,
                            showPhoneNumber = true,
                            onClick = { onContactClick(contact) },
                            onLongClick = {},
                            onAvatarClick = { onContactAvatarClick(contact) },
                        )
                    }
                }

                AlphabetFastScroller(
                    letters = letterIndices,
                    listState = listState,
                    topPadding = topPadding,
                    bottomPadding = sheetHeightDp.value + 16.dp,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
        }
    }
}
