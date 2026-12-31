package com.coderming.minevraphone.ui.screens

import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.coderming.minevraphone.data.model.ContactDraft
import com.coderming.minevraphone.data.model.GroupedCallLog
import com.coderming.minevraphone.data.model.LabeledField
import com.coderming.minevraphone.data.model.RecentsFilter
import com.coderming.minevraphone.ui.components.HyperOsOverflowPopup
import com.coderming.minevraphone.ui.components.HyperOsSearchBar
import com.coderming.minevraphone.ui.components.LiquidGlassBackdropHost
import com.coderming.minevraphone.ui.components.LiquidGlassSurface
import com.coderming.minevraphone.ui.components.T9DialpadSheet
import com.coderming.minevraphone.ui.components.bounceClick
import com.coderming.minevraphone.ui.theme.DarkSurfacePillActive
import com.coderming.minevraphone.ui.theme.HyperGreen
import com.coderming.minevraphone.ui.theme.LightSurfacePillActive
import com.coderming.minevraphone.ui.viewmodel.DialerUiState
import com.coderming.minevraphone.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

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

private enum class BottomFabMode {
    DIALPAD,
    CLOSE_DIALPAD,
    ADD_CONTACT
}

@Composable
fun MainScreen(
    uiState: DialerUiState,
    viewModel: MainViewModel,
    isDefaultDialer: Boolean,
    onRequestDefaultDialer: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val selectedTab = pagerState.currentPage

    var currentRoute by remember { mutableStateOf<ScreenRoute>(ScreenRoute.Home) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var editorDraft by remember { mutableStateOf<ContactDraft?>(null) }

    val updateState by viewModel.updateState.collectAsState()

    // Automatically close dialpad if user swipes from Recents over to Contacts
    LaunchedEffect(selectedTab) {
        if (selectedTab != 0 && uiState.isDialpadOpen) {
            viewModel.setDialpadOpen(false)
        }
    }

    fun openNewContactEditor(prefillPhone: String = "", prefillName: String = "") {
        val parts = prefillName.trim().split(Regex("\\s+"), limit = 2)
        editorDraft = ContactDraft(
            firstName = parts.getOrNull(0).orEmpty(),
            lastName = parts.getOrNull(1).orEmpty(),
            phones = listOf(
                LabeledField(
                    value = prefillPhone,
                    label = "mobile",
                    type = ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                )
            )
        )
    }

    fun openEditContactEditor(contactId: Long) {
        scope.launch {
            editorDraft = viewModel.loadContactDraft(contactId)
        }
    }

    // Proper Android Edge-Swipe Back Gesture handling
    val canInterceptBack = showOverflowMenu ||
        editorDraft != null ||
        currentRoute != ScreenRoute.Home ||
        uiState.isDialpadOpen ||
        uiState.searchQuery.isNotEmpty() ||
        selectedTab != 0

    BackHandler(enabled = canInterceptBack) {
        when {
            showOverflowMenu -> showOverflowMenu = false
            editorDraft != null -> editorDraft = null
            currentRoute != ScreenRoute.Home -> currentRoute = ScreenRoute.Home
            uiState.isDialpadOpen -> viewModel.setDialpadOpen(false)
            uiState.searchQuery.isNotEmpty() -> viewModel.updateSearchQuery("")
            selectedTab != 0 -> scope.launch { pagerState.animateScrollToPage(0) }
        }
    }

    // Solid themed root box guarantees zero white flash during any transition
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AnimatedContent(
            targetState = currentRoute,
            transitionSpec = {
                val isForward = targetState != ScreenRoute.Home
                if (isForward) {
                    (slideInHorizontally(
                        animationSpec = spring(dampingRatio = 0.90f, stiffness = 400f),
                        initialOffsetX = { it }
                    ) + fadeIn(tween(180))) togetherWith
                        (scaleOut(
                            targetScale = 0.95f,
                            animationSpec = spring(dampingRatio = 0.92f, stiffness = 400f)
                        ) + fadeOut(tween(200)))
                } else {
                    (scaleIn(
                        initialScale = 0.95f,
                        animationSpec = spring(dampingRatio = 0.92f, stiffness = 400f)
                    ) + fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally(
                            animationSpec = spring(dampingRatio = 0.92f, stiffness = 420f),
                            targetOffsetX = { it }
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
                            if (resolvedContact != null) {
                                openEditContactEditor(resolvedContact.id)
                            } else {
                                openNewContactEditor(
                                    prefillPhone = fallbackNumber,
                                    prefillName = fallbackName.orEmpty()
                                )
                            }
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
                    // Real-time GPU Backdrop Capture Host:
                    // Every LiquidGlassSurface in `overlay` blurs & 3D-refracts `backdrop` at 60/120fps!
                    LiquidGlassBackdropHost(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        backdrop = {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .statusBarsPadding()
                            ) {
                                // Reserve vertical space under the floating top 3D Liquid Glass bar
                                Spacer(modifier = Modifier.height(60.dp))

                                // Large Bold White Header Title ("Recents" / "Contacts")
                                AnimatedContent(
                                    targetState = selectedTab,
                                    transitionSpec = {
                                        (slideInVertically { -12 } + fadeIn(tween(200))) togetherWith
                                            (slideOutVertically { 12 } + fadeOut(tween(140)))
                                    },
                                    label = "HeaderTitleTransition"
                                ) { tab ->
                                    Text(
                                        text = stringResource(if (tab == 0) R.string.tab_recents else R.string.tab_contacts),
                                        fontSize = 34.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 12.dp)
                                    )
                                }

                                // Clean Search Bar
                                HyperOsSearchBar(
                                    query = uiState.searchQuery,
                                    onQueryChange = viewModel::updateSearchQuery,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                // Native HorizontalPager: Swipe sideways on Recents -> glides directly into Contacts!
                                HorizontalPager(
                                    state = pagerState,
                                    beyondViewportPageCount = 1,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) { page ->
                                    val bottomPad = if (uiState.isDialpadOpen && page == 0) 470.dp else 130.dp
                                    if (page == 0) {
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
                                            bottomPadding = 130.dp,
                                            onCallContact = { viewModel.placeCall(it.primaryNumber) },
                                            onOpenContactDetail = { contact ->
                                                currentRoute = ScreenRoute.Detail(DetailTarget.FromContact(contact))
                                            }
                                        )
                                    }
                                }
                            }
                        },
                        overlay = {
                            // 1) Floating Top 3D Liquid Glass Action Bar (All | Missed + Circular Filter Button)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .height(44.dp)
                            ) {
                                AnimatedVisibility(
                                    visible = selectedTab == 0,
                                    enter = scaleIn(spring(stiffness = 460f)) + fadeIn(tween(180)),
                                    exit = scaleOut(tween(130)) + fadeOut(tween(130)),
                                    modifier = Modifier.align(Alignment.Center)
                                ) {
                                    RecentsSegmentedGlassToggle(
                                        selectedFilter = uiState.recentsFilter,
                                        onSelectAll = { viewModel.setRecentsFilter(RecentsFilter.ALL) },
                                        onSelectMissed = { viewModel.setRecentsFilter(RecentsFilter.MISSED) }
                                    )
                                }

                                // Top-Right 3D Liquid Glass Circular Filter/Overflow Button
                                LiquidGlassSurface(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .size(42.dp)
                                        .bounceClick(pressedScale = 0.88f) { showOverflowMenu = true },
                                    shape = CircleShape,
                                    cornerRadius = 21.dp,
                                    blurRadius = 26.dp,
                                    refractionStrength = 12.dp,
                                    bevelWidth = 18.dp,
                                    darkTintAlpha = 0.58f
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AnimatedContent(
                                            targetState = selectedTab,
                                            transitionSpec = {
                                                (scaleIn(spring(stiffness = 500f)) + fadeIn()) togetherWith
                                                    (scaleOut() + fadeOut())
                                            },
                                            label = "TopRightIconTransition"
                                        ) { tab ->
                                            Icon(
                                                imageVector = if (tab == 0) Icons.Rounded.FilterList else Icons.Rounded.MoreVert,
                                                contentDescription = stringResource(R.string.menu_more),
                                                tint = MaterialTheme.colorScheme.onBackground,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // 2) Floating 3D Liquid Glass Dialpad Slab cleanly ABOVE the Bottom Dock
                            AnimatedVisibility(
                                visible = uiState.isDialpadOpen && selectedTab == 0,
                                enter = scaleIn(
                                    initialScale = 0.86f,
                                    transformOrigin = TransformOrigin(0.84f, 1f),
                                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f)
                                ) + slideInVertically(
                                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 420f),
                                    initialOffsetY = { it / 5 }
                                ) + fadeIn(tween(180)),
                                exit = scaleOut(
                                    targetScale = 0.88f,
                                    transformOrigin = TransformOrigin(0.84f, 1f),
                                    animationSpec = tween(160)
                                ) + fadeOut(tween(140)),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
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
                                        openNewContactEditor(prefillPhone = number)
                                    },
                                    onSendMessage = { number ->
                                        viewModel.openSms(number)
                                    }
                                )
                            }

                            // 3) ZERO-OVERLAP 3D Liquid Glass Bottom Dock:
                            // Pill Bar (Recents | Contacts) + Persistent Right FAB (Dialpad <-> Down Arrow ⌄ <-> +)
                            val fabMode = when {
                                selectedTab == 1 -> BottomFabMode.ADD_CONTACT
                                uiState.isDialpadOpen -> BottomFabMode.CLOSE_DIALPAD
                                else -> BottomFabMode.DIALPAD
                            }

                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HyperOsLiquidGlassBottomBar(
                                    selectedTab = selectedTab,
                                    onSelectTab = { newTab ->
                                        if (newTab == 0 && selectedTab == 0 && uiState.isDialpadOpen) {
                                            viewModel.setDialpadOpen(false)
                                        } else {
                                            scope.launch { pagerState.animateScrollToPage(newTab) }
                                        }
                                    }
                                )

                                // Right Circular FAB: smoothly morphs between Dialpad <-> Down Arrow (⌄) <-> +
                                AnimatedContent(
                                    targetState = fabMode,
                                    transitionSpec = {
                                        (scaleIn(
                                            initialScale = 0.80f,
                                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f)
                                        ) + fadeIn(tween(160))) togetherWith
                                            (scaleOut(targetScale = 0.80f, animationSpec = tween(120)) + fadeOut(tween(110)))
                                    },
                                    label = "RightFabModeMorph"
                                ) { mode ->
                                    if (mode == BottomFabMode.CLOSE_DIALPAD) {
                                        LiquidGlassSurface(
                                            modifier = Modifier
                                                .size(58.dp)
                                                .bounceClick(pressedScale = 0.88f) {
                                                    viewModel.setDialpadOpen(false)
                                                },
                                            shape = CircleShape,
                                            cornerRadius = 29.dp,
                                            blurRadius = 26.dp,
                                            refractionStrength = 12.dp,
                                            bevelWidth = 20.dp,
                                            darkTintAlpha = 0.62f
                                        ) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                                    contentDescription = stringResource(R.string.action_close),
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(30.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        Surface(
                                            modifier = Modifier
                                                .size(58.dp)
                                                .bounceClick(pressedScale = 0.88f) {
                                                    if (mode == BottomFabMode.DIALPAD) {
                                                        viewModel.setDialpadOpen(true)
                                                    } else {
                                                        openNewContactEditor()
                                                    }
                                                },
                                            shape = CircleShape,
                                            color = HyperGreen,
                                            shadowElevation = 10.dp
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (mode == BottomFabMode.DIALPAD) Icons.Rounded.Dialpad else Icons.Rounded.Add,
                                                    contentDescription = stringResource(
                                                        if (mode == BottomFabMode.DIALPAD) R.string.dialpad_call else R.string.create_new_contact
                                                    ),
                                                    tint = Color.White,
                                                    modifier = Modifier.size(26.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 4) Top-Right 3D Liquid Glass Popup Menu with Expandable Filter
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
                    )
                }
            }
        }

        // Full-Screen Animated Slide-Up New / Edit Contact Modal Sheet
        AnimatedVisibility(
            visible = editorDraft != null,
            enter = slideInVertically(
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 380f),
                initialOffsetY = { it }
            ) + fadeIn(tween(180)),
            exit = slideOutVertically(
                animationSpec = spring(dampingRatio = 0.92f, stiffness = 420f),
                targetOffsetY = { it }
            ) + fadeOut(tween(160))
        ) {
            val draft = editorDraft
            if (draft != null) {
                ContactEditorScreen(
                    initialDraft = draft,
                    isEditing = draft.contactId != null,
                    onClose = { editorDraft = null },
                    onSave = { updatedDraft ->
                        viewModel.saveContactDraft(updatedDraft) {
                            editorDraft = null
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun RecentsSegmentedGlassToggle(
    selectedFilter: RecentsFilter,
    onSelectAll: () -> Unit,
    onSelectMissed: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isAllSelected = selectedFilter != RecentsFilter.MISSED
    val isMissedSelected = selectedFilter == RecentsFilter.MISSED

    LiquidGlassSurface(
        modifier = Modifier.height(38.dp),
        shape = RoundedCornerShape(19.dp),
        cornerRadius = 19.dp,
        blurRadius = 26.dp,
        refractionStrength = 12.dp,
        bevelWidth = 18.dp,
        darkTintAlpha = 0.58f
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SegmentedPillItem(
                label = stringResource(R.string.segment_all),
                selected = isAllSelected,
                isDark = isDark,
                onClick = onSelectAll
            )
            SegmentedPillItem(
                label = stringResource(R.string.segment_missed),
                selected = isMissedSelected,
                isDark = isDark,
                onClick = onSelectMissed
            )
        }
    }
}

@Composable
private fun SegmentedPillItem(
    label: String,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val activeBg = if (isDark) Color(0xFF424249) else Color(0xFFE0E0E6)
    val bgColor by animateColorAsState(
        targetValue = if (selected) activeBg else Color.Transparent,
        animationSpec = spring(stiffness = 460f),
        label = "SegmentBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(stiffness = 460f),
        label = "SegmentText"
    )

    Box(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .bounceClick(pressedScale = 0.94f, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor
        )
    }
}

@Composable
private fun HyperOsLiquidGlassBottomBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    LiquidGlassSurface(
        modifier = modifier.height(58.dp),
        shape = RoundedCornerShape(30.dp),
        cornerRadius = 30.dp,
        blurRadius = 28.dp,
        refractionStrength = 14.dp,
        bevelWidth = 22.dp,
        darkTintAlpha = 0.58f
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 5.dp),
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
        targetValue = if (selected) activeBg.copy(alpha = 0.86f) else Color.Transparent,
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
            .bounceClick(pressedScale = 0.94f, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                color = contentColor,
                maxLines = 1
            )
        }
    }
}
