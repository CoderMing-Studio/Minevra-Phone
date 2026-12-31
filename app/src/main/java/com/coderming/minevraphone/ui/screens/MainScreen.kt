package com.coderming.minevraphone.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.People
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coderming.minevraphone.R
import com.coderming.minevraphone.data.model.Contact
import com.coderming.minevraphone.data.model.GroupedCallLog
import com.coderming.minevraphone.data.model.RecentsFilter
import com.coderming.minevraphone.ui.components.HyperOsOverflowPopup
import com.coderming.minevraphone.ui.components.HyperOsSearchBar
import com.coderming.minevraphone.ui.components.T9DialpadSheet
import com.coderming.minevraphone.ui.theme.DarkFloatingBar
import com.coderming.minevraphone.ui.theme.DarkSurfacePillActive
import com.coderming.minevraphone.ui.theme.HyperGreen
import com.coderming.minevraphone.ui.theme.LightFloatingBar
import com.coderming.minevraphone.ui.theme.LightSurfacePillActive
import com.coderming.minevraphone.ui.viewmodel.DialerUiState
import com.coderming.minevraphone.ui.viewmodel.MainViewModel

private sealed interface ScreenRoute {
    data object Home : ScreenRoute
    data object Settings : ScreenRoute
    data object Blocklist : ScreenRoute
    data class Detail(val target: DetailTarget) : ScreenRoute
}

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
    var currentRoute by remember { mutableStateOf<ScreenRoute>(ScreenRoute.Home) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var editorTarget by remember { mutableStateOf<EditorTarget?>(null) }

    val updateState by viewModel.updateState.collectAsState()

    // Smooth HyperOS horizontal slide + fade screen transitions
    AnimatedContent(
        targetState = currentRoute,
        transitionSpec = {
            val isForward = targetState != ScreenRoute.Home
            if (isForward) {
                (slideInHorizontally(
                    animationSpec = spring(dampingRatio = 0.92f, stiffness = 420f),
                    initialOffsetX = { it / 3 }
                ) + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(
                        animationSpec = spring(dampingRatio = 0.92f, stiffness = 420f),
                        targetOffsetX = { -it / 6 }
                    ) + fadeOut(tween(180)))
            } else {
                (slideInHorizontally(
                    animationSpec = spring(dampingRatio = 0.92f, stiffness = 420f),
                    initialOffsetX = { -it / 5 }
                ) + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(
                        animationSpec = spring(dampingRatio = 0.92f, stiffness = 420f),
                        targetOffsetX = { it / 3 }
                    ) + fadeOut(tween(180)))
            }
        },
        label = "ScreenRouteTransition"
    ) { route ->
        when (route) {
            ScreenRoute.Settings -> {
                SettingsScreen(
                    settings = uiState.settings,
                    isDefaultDialer = isDefaultDialer,
                    blockedNumbers = uiState.blockedNumbers,
                    recordings = uiState.recordings,
                    currentAppVersion = viewModel.currentAppVersion,
                    updateState = updateState,
                    onBack = { currentRoute = ScreenRoute.Home },
                    onRequestDefaultDialer = onRequestDefaultDialer,
                    onThemeChange = viewModel::setThemeMode,
                    onDialpadTonesChange = viewModel::setDialpadTones,
                    onHapticsChange = viewModel::setHapticFeedback,
                    onT9SearchChange = viewModel::setT9Search,
                    onAutoRecordChange = viewModel::setAutoRecord,
                    onShowLocationChange = viewModel::setShowLocation,
                    onAutoAnswerChange = viewModel::setAutoAnswer,
                    onRaiseToAnswerChange = viewModel::setRaiseToAnswer,
                    onAddBlockedNumber = viewModel::blockNumber,
                    onUnblockNumber = viewModel::unblockNumber,
                    onDeleteRecording = viewModel::deleteRecording,
                    onCheckForUpdates = viewModel::checkForUpdates,
                    onDownloadUpdate = viewModel::downloadUpdate,
                    onInstallUpdate = viewModel::installDownloadedUpdate
                )
            }

            ScreenRoute.Blocklist -> {
                CallBlocklistScreen(
                    blockedNumbers = uiState.blockedNumbers,
                    onBack = { currentRoute = ScreenRoute.Home },
                    onAddBlockedNumber = viewModel::blockNumber,
                    onUnblockNumber = viewModel::unblockNumber
                )
            }

            is ScreenRoute.Detail -> {
                val target = route.target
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
                    onBack = { currentRoute = ScreenRoute.Home },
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

            ScreenRoute.Home -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // HyperOS Header: top-right 3-dot overflow icon + large white title
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 8.dp, top = 6.dp),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { showOverflowMenu = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = stringResource(R.string.menu_more),
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                            },
                            label = "HeaderTitleTransition"
                        ) { tab ->
                            Text(
                                text = stringResource(if (tab == 0) R.string.tab_recents else R.string.tab_contacts),
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                            )
                        }

                        // Rounded dark gray Search contacts bar
                        HyperOsSearchBar(
                            query = uiState.searchQuery,
                            onQueryChange = viewModel::updateSearchQuery,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Directional Smooth Tab Content
                        Box(modifier = Modifier.weight(1f)) {
                            AnimatedContent(
                                targetState = selectedTab,
                                transitionSpec = {
                                    if (targetState > initialState) {
                                        (slideInHorizontally(spring(stiffness = 420f)) { it / 4 } + fadeIn(tween(180))) togetherWith
                                            (slideOutHorizontally(spring(stiffness = 420f)) { -it / 4 } + fadeOut(tween(150)))
                                    } else {
                                        (slideInHorizontally(spring(stiffness = 420f)) { -it / 4 } + fadeIn(tween(180))) togetherWith
                                            (slideOutHorizontally(spring(stiffness = 420f)) { it / 4 } + fadeOut(tween(150)))
                                    }
                                },
                                label = "MainTabTransition"
                            ) { tab ->
                                val bottomPad = if (uiState.isDialpadOpen && tab == 0) 440.dp else 104.dp
                                if (tab == 0) {
                                    RecentsTab(
                                        groupedLogs = uiState.groupedCallLogs,
                                        matchedContacts = uiState.matchedContacts,
                                        filter = uiState.recentsFilter,
                                        showLocation = uiState.settings.showLocationEnabled,
                                        isQueryActive = uiState.searchQuery.isNotBlank() ||
                                            (uiState.isDialpadOpen && uiState.dialpadInput.isNotBlank()),
                                        bottomPadding = bottomPad,
                                        onClearFilter = { viewModel.setRecentsFilter(RecentsFilter.ALL) },
                                        onCallNumber = { viewModel.placeCall(it) },
                                        onOpenCallDetail = { group ->
                                            currentRoute = ScreenRoute.Detail(DetailTarget.FromCallLog(group))
                                        },
                                        onOpenContactDetail = { contact ->
                                            currentRoute = ScreenRoute.Detail(DetailTarget.FromContact(contact))
                                        }
                                    )
                                } else {
                                    ContactsTab(
                                        contacts = uiState.contacts,
                                        favorites = uiState.favoriteContacts,
                                        bottomPadding = 104.dp,
                                        onCallContact = { viewModel.placeCall(it.primaryNumber) },
                                        onOpenContactDetail = { contact ->
                                            currentRoute = ScreenRoute.Detail(DetailTarget.FromContact(contact))
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Floating Rounded Dialpad Card directly ABOVE the Floating Bottom Bar (Scale + Fade)
                    AnimatedVisibility(
                        visible = uiState.isDialpadOpen && selectedTab == 0,
                        enter = scaleIn(
                            initialScale = 0.88f,
                            transformOrigin = TransformOrigin(0.85f, 1f),
                            animationSpec = spring(
                                dampingRatio = 0.86f,
                                stiffness = 420f
                            )
                        ) + fadeIn(tween(180)),
                        exit = scaleOut(
                            targetScale = 0.90f,
                            transformOrigin = TransformOrigin(0.85f, 1f),
                            animationSpec = tween(150)
                        ) + fadeOut(tween(140)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 86.dp)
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

                    // Bottom Dock: Centered Translucent Floating Pill Bar + Independent Right Circular Green FAB
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        // Centered Floating Pill Navigation Bar (ALWAYS visible, even when dialpad is open)
                        HyperOsFloatingPillBar(
                            selectedTab = selectedTab,
                            onSelectTab = { newTab ->
                                if (newTab == 0 && selectedTab == 0 && uiState.isDialpadOpen) {
                                    viewModel.setDialpadOpen(false)
                                } else {
                                    selectedTab = newTab
                                    if (newTab == 1) {
                                        viewModel.setDialpadOpen(false)
                                    }
                                }
                            },
                            modifier = Modifier.align(Alignment.Center)
                        )

                        // Independent Right Circular Green FAB (Hidden while Dialpad is open)
                        AnimatedVisibility(
                            visible = !(selectedTab == 0 && uiState.isDialpadOpen),
                            enter = scaleIn(spring(dampingRatio = 0.78f, stiffness = 460f)) + fadeIn(tween(160)),
                            exit = scaleOut(tween(130)) + fadeOut(tween(120)),
                            modifier = Modifier.align(Alignment.CenterEnd)
                        ) {
                            val fabInteraction = remember { MutableInteractionSource() }
                            val fabPressed by fabInteraction.collectIsPressedAsState()
                            val fabScale by animateFloatAsState(
                                targetValue = if (fabPressed) 0.90f else 1f,
                                animationSpec = spring(stiffness = 600f),
                                label = "FabPressScale"
                            )

                            Surface(
                                modifier = Modifier
                                    .size(58.dp)
                                    .scale(fabScale)
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = fabInteraction,
                                        indication = null,
                                        onClick = {
                                            if (selectedTab == 0) {
                                                viewModel.setDialpadOpen(true)
                                            } else {
                                                editorTarget = EditorTarget()
                                            }
                                        }
                                    ),
                                shape = CircleShape,
                                color = HyperGreen,
                                shadowElevation = 10.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    AnimatedContent(
                                        targetState = selectedTab,
                                        transitionSpec = {
                                            (scaleIn(spring(stiffness = 500f)) + fadeIn(tween(150))) togetherWith
                                                (scaleOut(tween(120)) + fadeOut(tween(110)))
                                        },
                                        label = "FabIconTransition"
                                    ) { tab ->
                                        Icon(
                                            imageVector = if (tab == 0) Icons.Rounded.Dialpad else Icons.Rounded.Add,
                                            contentDescription = stringResource(
                                                if (tab == 0) R.string.dialpad_call else R.string.create_new_contact
                                            ),
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Top-Right 3-Dot Overflow Popup Menu with Expandable Filter
                    HyperOsOverflowPopup(
                        visible = showOverflowMenu,
                        showFilterOption = selectedTab == 0,
                        selectedFilter = uiState.recentsFilter,
                        identifyNumbersEnabled = uiState.settings.identifyNumbersEnabled,
                        onSelectFilter = { filter -> viewModel.setRecentsFilter(filter) },
                        onOpenBlocklist = { currentRoute = ScreenRoute.Blocklist },
                        onToggleIdentifyNumbers = {
                            viewModel.setIdentifyNumbers(!uiState.settings.identifyNumbersEnabled)
                        },
                        onOpenSettings = { currentRoute = ScreenRoute.Settings },
                        onDismiss = { showOverflowMenu = false }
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
private fun HyperOsFloatingPillBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val barBg = if (isDark) DarkFloatingBar else LightFloatingBar

    Surface(
        modifier = modifier.height(58.dp),
        shape = RoundedCornerShape(30.dp),
        color = barBg,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FloatingPillTabItem(
                icon = Icons.Rounded.History,
                label = stringResource(R.string.tab_recents),
                selected = selectedTab == 0,
                isDark = isDark,
                onClick = { onSelectTab(0) }
            )
            FloatingPillTabItem(
                icon = Icons.Rounded.People,
                label = stringResource(R.string.tab_contacts),
                selected = selectedTab == 1,
                isDark = isDark,
                onClick = { onSelectTab(1) }
            )
        }
    }
}

@Composable
private fun FloatingPillTabItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val activeBg = if (isDark) DarkSurfacePillActive else LightSurfacePillActive
    val pillColor by animateColorAsState(
        targetValue = if (selected) activeBg else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "TabPillColor"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "TabContentColor"
    )

    Box(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(pillColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor
            )
        }
    }
}
