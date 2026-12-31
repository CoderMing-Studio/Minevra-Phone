package com.coderming.minevraphone.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coderming.minevraphone.R
import com.coderming.minevraphone.data.model.CallLogEntry
import com.coderming.minevraphone.data.model.CallType
import com.coderming.minevraphone.data.model.Contact
import com.coderming.minevraphone.ui.components.ContactAvatar
import com.coderming.minevraphone.ui.components.FormatUtils
import com.coderming.minevraphone.ui.theme.IncomingNeutral
import com.coderming.minevraphone.ui.theme.MissedCallRed
import com.coderming.minevraphone.ui.theme.OutgoingNeutral

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactDetailScreen(
    contact: Contact?,
    fallbackName: String?,
    fallbackNumber: String,
    callHistory: List<CallLogEntry>,
    isBlocked: Boolean,
    onBack: () -> Unit,
    onCall: (String) -> Unit,
    onMessage: (String) -> Unit,
    onToggleFavorite: (() -> Unit)?,
    onEditOrCreate: () -> Unit,
    onToggleBlock: (String) -> Unit,
    onDeleteCallEntry: (Long) -> Unit
) {
    val displayTitle = contact?.displayName
        ?: fallbackName?.takeIf { it.isNotBlank() }
        ?: fallbackNumber.ifBlank { stringResource(R.string.unknown_caller) }
    val primaryNumber = contact?.primaryNumber?.ifBlank { fallbackNumber } ?: fallbackNumber

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null
                        )
                    }
                },
                actions = {
                    if (contact != null && onToggleFavorite != null) {
                        IconButton(onClick = onToggleFavorite) {
                            Icon(
                                imageVector = if (contact.isStarred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = stringResource(R.string.action_favorite),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(onClick = onEditOrCreate) {
                        Icon(
                            imageVector = if (contact != null) Icons.Rounded.Edit else Icons.Rounded.PersonAdd,
                            contentDescription = stringResource(
                                if (contact != null) R.string.edit_contact else R.string.create_new_contact
                            )
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Header Card
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ContactAvatar(
                        name = displayTitle,
                        photoUri = contact?.photoUri,
                        size = 92.dp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (primaryNumber.isNotBlank() && primaryNumber != displayTitle) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = primaryNumber,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))

                    // Quick Action Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DetailActionPill(
                            icon = Icons.Rounded.Call,
                            label = stringResource(R.string.action_call),
                            onClick = { onCall(primaryNumber) },
                            modifier = Modifier.weight(1f)
                        )
                        DetailActionPill(
                            icon = Icons.Rounded.Sms,
                            label = stringResource(R.string.action_message),
                            onClick = { onMessage(primaryNumber) },
                            modifier = Modifier.weight(1f)
                        )
                        DetailActionPill(
                            icon = Icons.Rounded.Block,
                            label = stringResource(if (isBlocked) R.string.action_unblock else R.string.action_block),
                            isDestructive = !isBlocked,
                            onClick = { onToggleBlock(primaryNumber) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Phone Numbers Card
            val numbers = contact?.phoneNumbers?.takeIf { it.isNotEmpty() }
            if (numbers != null) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            numbers.forEachIndexed { idx, phone ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onCall(phone.number) }
                                        .padding(vertical = 8.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = phone.number,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = phone.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onCall(phone.number) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Call,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                if (idx < numbers.lastIndex) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Call History Section
            item {
                Text(
                    text = stringResource(R.string.call_history_section),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }

            if (callHistory.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Text(
                            text = stringResource(R.string.no_call_history),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(callHistory, key = { it.id }) { entry ->
                    CallHistoryEntryCard(
                        entry = entry,
                        onDelete = { onDeleteCallEntry(entry.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailActionPill(
    icon: ImageVector,
    label: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = if (isDestructive) {
            MissedCallRed.copy(alpha = 0.12f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isDestructive) MissedCallRed else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isDestructive) MissedCallRed else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun CallHistoryEntryCard(
    entry: CallLogEntry,
    onDelete: () -> Unit
) {
    val (icon, tint, labelRes) = when (entry.type) {
        CallType.INCOMING -> Triple(Icons.AutoMirrored.Rounded.CallReceived, IncomingNeutral, R.string.call_type_incoming)
        CallType.OUTGOING -> Triple(Icons.AutoMirrored.Rounded.CallMade, OutgoingNeutral, R.string.call_type_outgoing)
        CallType.MISSED -> Triple(Icons.AutoMirrored.Rounded.CallMissed, MissedCallRed, R.string.call_type_missed)
        CallType.REJECTED -> Triple(Icons.Rounded.Block, MissedCallRed, R.string.call_type_rejected)
        CallType.BLOCKED -> Triple(Icons.Rounded.Block, MissedCallRed, R.string.call_type_blocked)
        else -> Triple(Icons.Rounded.Call, MaterialTheme.colorScheme.onSurfaceVariant, R.string.call_type_incoming)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${FormatUtils.formatCallTimestamp(entry.timestamp)} · ${FormatUtils.formatDuration(entry.durationSeconds)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.clip(CircleShape)) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun ContactEditorDialog(
    initialName: String,
    initialPhone: String,
    isEditing: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var phone by remember { mutableStateOf(initialPhone) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = stringResource(if (isEditing) R.string.edit_contact else R.string.create_new_contact),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.contact_name_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(stringResource(R.string.contact_phone_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, phone) },
                enabled = name.isNotBlank() && phone.isNotBlank(),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
