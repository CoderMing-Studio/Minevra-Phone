package com.coderming.minevraphone.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coderming.minevraphone.R
import com.coderming.minevraphone.data.model.Contact
import com.coderming.minevraphone.data.model.GroupedCallLog
import com.coderming.minevraphone.ui.components.HyperOsSearchBar
import com.coderming.minevraphone.ui.components.T9DialpadSheet
import com.coderming.minevraphone.ui.theme.HyperGreen
import com.coderming.minevraphone.ui.viewmodel.DialerUiState
import com.coderming.minevraphone.ui.viewmodel.MainViewModel

private sealed interface DetailTarget {
    data class FromContact(val contact: Contact) : DetailTarget
    data class FromCallLog(val group: GroupedCallLog) : DetailTarget
}

private data class EditorTarget(
    val contactId: Long? = null,
    val initialName: String = "",
    val initialPhone: String = ""
)

@Composable
fun MainScreen(
    uiState: DialerUiState,
    viewModel: MainViewModel,
    isDefaultDialer: Boolean,
    onRequestDefaultDialer: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var detailTarget by remember { mutableStateOf<DetailTarget?>(null) }
    var editorTarget by remember { mutableStateOf<EditorTarget?>(null) }

    val updateState by viewModel.updateState.collectAsState()

    when {
        showSettings -> {
            SettingsScreen(
                settings = uiState.settings,
                isDefaultDialer = isDefaultDialer,
                blockedNumbers = uiState.blockedNumbers,
                recordings = uiState.recordings,
                currentAppVersion = viewModel.currentAppVersion,
                updateState = updateState,
                onBack = { showSettings = false },
                onRequestDefaultDialer = onRequestDefaultDialer,
                onThemeChange = viewModel::setThemeMode,
                onDialpadTonesChange = viewModel::setDialpadTones,
                onHapticsChange = viewModel::setHapticFeedback,
                onT9SearchChange = viewModel::setT9Search,
                onAutoRecordChange = viewModel::setAutoRecord,
                onAddBlockedNumber = viewModel::blockNumber,
                onUnblockNumber = viewModel::unblockNumber,
                onDeleteRecording = viewModel::deleteRecording,
                onCheckForUpdates = viewModel::checkForUpdates,
                onDownloadUpdate = viewModel::downloadUpdate,
                onInstallUpdate = viewModel::installDownloadedUpdate
            )
        }

        detailTarget != null -> {
            val target = detailTarget!!
            val resolvedContact = when (target) {
                is DetailTarget.FromContact -> uiState.contacts.firstOrNull { it.id == target.contact.id } ?: target.contact
                is DetailTarget.FromCallLog -> uiState.contacts.firstOrNull { contact ->
                    contact.phoneNumbers.any { it.number == target.group.representative.number }
                }
            }
            val fallbackName = when (target) {
                is DetailTarget.FromContact -> target.contact.displayName
                is DetailTarget.FromCallLog -> target.group.representative.contactName
            }
            val fallbackNumber = when (target) {
                is DetailTarget.FromContact -> target.contact.primaryNumber
                is DetailTarget.FromCallLog -> target.group.representative.number
            }

            ContactDetailScreen(
                contact = resolvedContact,
                fallbackName = fallbackName,
                fallbackNumber = fallbackNumber,
                callHistory = viewModel.getHistoryForNumber(fallbackNumber),
                isBlocked = viewModel.isNumberBlocked(fallbackNumber),
                onBack = { detailTarget = null },
                onCall = { viewModel.placeCall(it) },
                onMessage = { viewModel.openSms(it) },
                onToggleFavorite = resolvedContact?.let { c -> { viewModel.toggleContactStarred(c) } },
                onEditOrCreate = {
                    editorTarget = EditorTarget(
                        contactId = resolvedContact?.id,
                        initialName = resolvedContact?.displayName ?: fallbackName.orEmpty(),
                        initialPhone = resolvedContact?.primaryNumber ?: fallbackNumber
                    )
                },
                onToggleBlock = { num ->
                    if (viewModel.isNumberBlocked(num)) {
                        viewModel.unblockNumber(num)
                    } else {
                        viewModel.blockNumber(num)
                    }
                },
                onDeleteCallEntry = { id -> viewModel.deleteCallLogEntry(id) }
            )
        }

        else -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // HyperOS Messaging-style Header: top-right settings icon + large title
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 10.dp, top = 6.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showSettings = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.settings_title),
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Text(
                        text = stringResource(if (selectedTab == 0) R.string.tab_recents else R.string.tab_contacts),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                    )

                    // Neutral Pill Search Bar (matching HyperOS Messaging)
                    HyperOsSearchBar(
                        query = uiState.searchQuery,
                        onQueryChange = viewModel::updateSearchQuery,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Smooth Spring Tab Content
                    Box(modifier = Modifier.weight(1f)) {
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                                    fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                            },
                            label = "MainTabTransition"
                        ) { tab ->
                            val bottomPad = if (uiState.isDialpadOpen && tab == 0) 360.dp else 96.dp
                            if (tab == 0) {
                                RecentsTab(
                                    groupedLogs = uiState.groupedCallLogs,
                                    matchedContacts = uiState.matchedContacts,
                                    filter = uiState.recentsFilter,
                                    isQueryActive = uiState.searchQuery.isNotBlank() ||
                                        (uiState.isDialpadOpen && uiState.dialpadInput.isNotBlank()),
                                    bottomPadding = bottomPad,
                                    onFilterChange = viewModel::setRecentsFilter,
                                    onCallNumber = { viewModel.placeCall(it) },
                                    onOpenCallDetail = { group -> detailTarget = DetailTarget.FromCallLog(group) },
                                    onOpenContactDetail = { contact -> detailTarget = DetailTarget.FromContact(contact) }
                                )
                            } else {
                                ContactsTab(
                                    contacts = uiState.contacts,
                                    favorites = uiState.favoriteContacts,
                                    bottomPadding = 96.dp,
                                    onCallContact = { viewModel.placeCall(it.primaryNumber) },
                                    onOpenContactDetail = { contact -> detailTarget = DetailTarget.FromContact(contact) },
                                    onCreateNewContact = {
                                        editorTarget = EditorTarget()
                                    }
                                )
                            }
                        }
                    }

                    // Classic 2-Tab HyperOS Bottom Navigation Bar
                    if (!uiState.isDialpadOpen) {
                        HyperOsBottomBar(
                            selectedTab = selectedTab,
                            onSelectTab = { newTab ->
                                selectedTab = newTab
                                if (newTab == 1) {
                                    viewModel.setDialpadOpen(false)
                                }
                            }
                        )
                    }
                }

                // Bright Circular HyperOS Green Dialpad FAB (matching Messaging '+' FAB)
                AnimatedVisibility(
                    visible = selectedTab == 0 && !uiState.isDialpadOpen,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 20.dp, bottom = 84.dp)
                ) {
                    FloatingActionButton(
                        onClick = { viewModel.setDialpadOpen(true) },
                        shape = CircleShape,
                        containerColor = HyperGreen,
                        contentColor = Color.White,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                        modifier = Modifier.size(60.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Dialpad,
                            contentDescription = stringResource(R.string.dialpad_call),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Smooth Spring Slide-Up T9 Dialpad Sheet
                AnimatedVisibility(
                    visible = uiState.isDialpadOpen,
                    enter = slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        initialOffsetY = { it }
                    ),
                    exit = slideOutVertically(
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        targetOffsetY = { it }
                    ),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    T9DialpadSheet(
                        input = uiState.dialpadInput,
                        availableSims = uiState.availableSims,
                        selectedSimHandleId = uiState.selectedSimHandleId,
                        onDigitPress = viewModel::appendDialpadDigit,
                        onBackspace = viewModel::backspaceDialpad,
                        onClear = viewModel::clearDialpad,
                        onCall = { simId ->
                            if (uiState.dialpadInput.isNotBlank()) {
                                viewModel.placeCall(uiState.dialpadInput, simId)
                            } else {
                                val lastNumber = uiState.groupedCallLogs.firstOrNull()?.representative?.number
                                if (!lastNumber.isNullOrBlank()) {
                                    viewModel.setDialpadNumber(lastNumber, openDialpad = true)
                                }
                            }
                        },
                        onSelectSim = viewModel::selectSim,
                        onAddContact = { number ->
                            editorTarget = EditorTarget(initialPhone = number)
                        },
                        onSendMessage = { number ->
                            viewModel.openSms(number)
                        },
                        onDismiss = { viewModel.setDialpadOpen(false) }
                    )
                }
            }
        }
    }

    // In-App Create / Edit Contact Dialog
    editorTarget?.let { target ->
        ContactEditorDialog(
            initialName = target.initialName,
            initialPhone = target.initialPhone,
            isEditing = target.contactId != null,
            onDismiss = { editorTarget = null },
            onSave = { name, phone ->
                if (target.contactId != null) {
                    viewModel.updateContact(target.contactId, name, phone) {
                        editorTarget = null
                    }
                } else {
                    viewModel.createContact(name, phone) {
                        editorTarget = null
                    }
                }
            }
        )
    }
}

@Composable
private fun HyperOsBottomBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 10.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BottomTabPill(
                icon = Icons.Rounded.History,
                label = stringResource(R.string.tab_recents),
                selected = selectedTab == 0,
                onClick = { onSelectTab(0) },
                modifier = Modifier.weight(1f)
            )
            BottomTabPill(
                icon = Icons.Rounded.People,
                label = stringResource(R.string.tab_contacts),
                selected = selectedTab == 1,
                onClick = { onSelectTab(1) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomTabPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(23.dp))
            .background(if (selected) HyperGreen else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
