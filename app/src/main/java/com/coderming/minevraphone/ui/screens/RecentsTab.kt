package com.coderming.minevraphone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Voicemail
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
import com.coderming.minevraphone.ui.components.recentsFilterLabel
import com.coderming.minevraphone.ui.theme.IncomingNeutral
import com.coderming.minevraphone.ui.theme.MissedCallRed
import com.coderming.minevraphone.ui.theme.OutgoingNeutral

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
        // Subtle active filter badge when a non-default filter is selected from the 3-dot menu
        if (filter != RecentsFilter.ALL) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onClearFilter)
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
                    start = 14.dp,
                    end = 14.dp,
                    top = 4.dp,
                    bottom = bottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(2.dp)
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
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    items(matchedContacts, key = { "match_c_${it.id}" }) { contact ->
                        MatchedContactRow(
                            contact = contact,
                            onCall = { onCallNumber(contact.primaryNumber) },
                            onOpenDetail = { onOpenContactDetail(contact) },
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
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // HyperOS Smart-Grouped Call Logs
                items(groupedLogs, key = { it.key }) { group ->
                    CallLogItemRow(
                        group = group,
                        showLocation = showLocation,
                        onCall = { onCallNumber(group.representative.number) },
                        onOpenDetail = { onOpenCallDetail(group) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun CallLogItemRow(
    group: GroupedCallLog,
    showLocation: Boolean,
    onCall: () -> Unit,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entry = group.representative
    val isMissed = entry.type == CallType.MISSED
    val titleText = buildString {
        append(entry.displayTitle.ifBlank { stringResource(R.string.unknown_caller) })
        if (group.count > 1) {
            append(" (${group.count})")
        }
    }

    val (callIcon, callTint) = when (entry.type) {
        CallType.INCOMING -> Icons.AutoMirrored.Rounded.CallReceived to IncomingNeutral
        CallType.OUTGOING -> Icons.AutoMirrored.Rounded.CallMade to OutgoingNeutral
        CallType.MISSED -> Icons.AutoMirrored.Rounded.CallMissed to MissedCallRed
        CallType.REJECTED, CallType.BLOCKED -> Icons.Rounded.Block to MissedCallRed
        CallType.VOICEMAIL -> Icons.Rounded.Voicemail to IncomingNeutral
        CallType.UNKNOWN -> Icons.Rounded.Call to IncomingNeutral
    }

    val timePart = FormatUtils.formatCallTimestamp(entry.timestamp)
    val locationPart = if (showLocation) PhoneLocationHelper.resolveLocation(entry.number) else ""
    val subtitleText = buildString {
        append(timePart)
        if (locationPart.isNotBlank()) {
            if (isNotEmpty()) append(" · ")
            append(locationPart)
        } else if (!entry.contactName.isNullOrBlank() && entry.formattedNumber.isNotBlank()) {
            if (isNotEmpty()) append(" · ")
            append(entry.formattedNumber)
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onCall),
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ContactAvatar(
                name = entry.contactName ?: entry.formattedNumber,
                size = 44.dp
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (isMissed) MissedCallRed else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = callIcon,
                        contentDescription = null,
                        tint = callTint,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Right circular dark gray detail '>' button (HyperOS signature)
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(onClick = onOpenDetail),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun MatchedContactRow(
    contact: Contact,
    onCall: () -> Unit,
    onOpenDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onCall),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ContactAvatar(name = contact.displayName, size = 40.dp)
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
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(onClick = onOpenDetail),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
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
