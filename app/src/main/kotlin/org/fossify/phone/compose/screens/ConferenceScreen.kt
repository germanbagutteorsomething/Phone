package org.fossify.phone.compose.screens

import android.telecom.Call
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.fossify.phone.R
import org.fossify.phone.compose.components.ContactAvatar
import org.fossify.phone.compose.components.LiquidTopBar
import org.fossify.phone.compose.glass.LiquidGlassBackdropContainer
import org.fossify.phone.compose.glass.LiquidGlassCard
import org.fossify.phone.compose.glass.LiquidGlassCircleButton
import org.fossify.phone.compose.theme.LocalPhoneColors

data class ConferenceParticipantUi(
    val id: String,
    val call: Call,
    val name: String,
    val number: String,
    val photoUri: String?,
    val canSeparate: Boolean,
    val canDisconnect: Boolean,
)

@Composable
fun ConferenceScreen(
    participants: List<ConferenceParticipantUi>,
    onNavigateBack: () -> Unit,
    onSplitParticipant: (ConferenceParticipantUi) -> Unit,
    onEndParticipant: (ConferenceParticipantUi) -> Unit,
) {
    val colors = LocalPhoneColors.current
    val topPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp

    LiquidGlassBackdropContainer(
        modifier = Modifier.fillMaxSize(),
        animateOrbs = false,
        overlay = {
            LiquidTopBar(
                title = stringResource(id = R.string.conference),
                onNavigateBack = onNavigateBack,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (participants.isEmpty()) {
                GlassEmptyState(
                    icon = Icons.Rounded.Groups,
                    message = stringResource(id = R.string.conference),
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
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
                    itemsIndexed(participants, key = { index, p -> "${p.id}_$index" }) { _, participant ->
                        LiquidGlassCard(
                            cornerRadius = 22.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("conference_participant_${participant.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ContactAvatar(
                                    name = participant.name,
                                    photoUri = participant.photoUri,
                                    size = 46.dp,
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = participant.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (participant.number.isNotEmpty() && participant.number != participant.name) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = participant.number,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                LiquidGlassCircleButton(
                                    onClick = { onSplitParticipant(participant) },
                                    size = 48.dp,
                                    enabled = participant.canSeparate,
                                    elevation = 4.dp,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("conference_split_${participant.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.CallSplit,
                                        contentDescription = stringResource(id = R.string.call_split),
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                LiquidGlassCircleButton(
                                    onClick = { onEndParticipant(participant) },
                                    size = 48.dp,
                                    enabled = participant.canDisconnect,
                                    accentTint = colors.danger,
                                    elevation = 4.dp,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("conference_end_${participant.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CallEnd,
                                        contentDescription = stringResource(id = R.string.end_call),
                                        tint = colors.onPrimary,
                                        modifier = Modifier.size(20.dp),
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
