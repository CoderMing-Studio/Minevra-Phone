package com.coderming.minevraphone.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.coderming.minevraphone.R
import com.coderming.minevraphone.data.model.CallType
import com.coderming.minevraphone.data.model.Contact
import com.coderming.minevraphone.data.model.GroupedCallLog
import com.coderming.minevraphone.data.model.RecentsFilter
import com.coderming.minevraphone.data.util.PhoneLocationHelper
import com.coderming.minevraphone.ui.components.ContactAvatar
import com.coderming.minevraphone.ui.components.FormatUtils
import com.coderming.minevraphone.ui.components.bounceClick
import com.coderming.minevraphone.ui.components.recentsFilterLabel
import com.coderming.minevraphone.ui.theme.HyperBlueCheck
import com.coderming.minevraphone.ui.theme.MissedCallRed

@Composable
fun RecentsTab(
    groupedLogs: List<GroupedCallLog>,
    matchedContacts: List<Contact>,
    filter: RecentsFilter,
    showLocation: Boolean,
    isQueryActive: Boolean,
    bottomPadding: Dp,
    onClearFilter: () -> Unit,
    onCallNumber: (String) -> Unit,
    onOpenCallDetail: (GroupedCallLog) -> Unit,
    onOpenContactDetail: (Contact) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Show animated filter pill when an advanced filter (Outgoing/Answered/Unknown) is active
        AnimatedVisibility(
            visible = filter != RecentsFilter.ALL && filter != RecentsFilter.MISSED,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.bounceClick(onClick = onClearFilter)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = recentsFilterLabel(filter),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        if (groupedLogs.isEmpty() && matchedContacts.isEmpty()) {
            EmptyStateBox(
                icon = Icons.Rounded.History,
                message = when {
                    isQueryActive -> stringResource(R.string.empty_search)
                    filter == RecentsFilter.MISSED -> stringResource(R.string.empty_missed)
                    else -> stringResource(R.string.empty_recents)
                }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 4.dp,
                    bottom = bottomPadding
                )
            ) {
                // T9 / Search Matched Contacts section
                if (isQueryActive && matchedContacts.isNotEmpty()) {
                    item(key = "matched_contacts_header") {
                        Text(
                            text = stringResource(R.string.tab_contacts),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .animateItem()
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                        )
                    }
                    items(matchedContacts, key = { "match_c_${it.id}" }) { contact ->
                        MatchedContactRow(
                            contact = contact,
                            onOpenDetail = { onOpenContactDetail(contact) },
                            onCall = { onCallNumber(contact.primaryNumber) },
                            modifier = Modifier.animateItem()
                        )
                    }
                    if (groupedLogs.isNotEmpty()) {
                        item(key = "matched_recents_header") {
                            Text(
                                text = stringResource(R.string.tab_recents),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .animateItem()
                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Recents Rows matching Screenshot 1:
                // Tapping row opens Contact Detail & History (does NOT auto-call!).
                // Tapping the right circular phone icon places the call!
                items(groupedLogs, key = { it.key }) { group ->
                    Column(modifier = Modifier.animateItem()) {
                        CallLogItemRow(
                            group = group,
                            showLocation = showLocation,
                            onOpenDetail = { onOpenCallDetail(group) },
                            onCall = { onCallNumber(group.representative.number) }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 58.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CallLogItemRow(
    group: GroupedCallLog,
    showLocation: Boolean,
    onOpenDetail: () -> Unit,
    onCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entry = group.representative
    val isMissed = entry.type == CallType.MISSED
    val isOutgoing = entry.type == CallType.OUTGOING

    val titleText = entry.displayTitle.ifBlank { stringResource(R.string.unknown_caller) }
    val timeText = FormatUtils.formatCallTimestamp(entry.timestamp)

    val locationPart = if (showLocation) PhoneLocationHelper.resolveLocation(entry.number) else ""
    val baseSubtitle = when {
        locationPart.isNotBlank() -> locationPart
        !entry.contactName.isNullOrBlank() && entry.formattedNumber.isNotBlank() -> entry.formattedNumber
        else -> when (entry.type) {
            CallType.OUTGOING -> stringResource(R.string.call_type_outgoing)
            CallType.MISSED -> stringResource(R.string.call_type_missed)
            CallType.REJECTED -> stringResource(R.string.call_type_rejected)
            CallType.BLOCKED -> stringResource(R.string.call_type_blocked)
            else -> stringResource(R.string.call_type_incoming)
        }
    }
    val subtitleText = if (group.count > 1) "$baseSubtitle (${group.count})" else baseSubtitle

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .bounceClick(pressedScale = 0.985f, onClick = onOpenDetail)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Real Contact Photo or Clean Initials Avatar
        ContactAvatar(
            name = entry.contactName ?: entry.formattedNumber,
            photoUri = entry.photoUri,
            size = 44.dp
        )

        Spacer(modifier = Modifier.width(14.dp))

        // Center: Name (Red if Missed) + Outgoing icon & Location (count)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isMissed) MissedCallRed else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isOutgoing) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.CallMade,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        // Right: Timestamp + Dedicated Circular Call Button
        Text(
            text = timeText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.width(12.dp))

        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .bounceClick(pressedScale = 0.88f, onClick = onCall),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Call,
                contentDescription = stringResource(R.string.action_call),
                tint = HyperBlueCheck,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun MatchedContactRow(
    contact: Contact,
    onOpenDetail: () -> Unit,
    onCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .bounceClick(pressedScale = 0.985f, onClick = onOpenDetail)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ContactAvatar(
            name = contact.displayName,
            photoUri = contact.photoUri,
            size = 42.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = contact.primaryNumber,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .bounceClick(pressedScale = 0.88f, onClick = onCall),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Call,
                contentDescription = stringResource(R.string.action_call),
                tint = HyperBlueCheck,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun EmptyStateBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
