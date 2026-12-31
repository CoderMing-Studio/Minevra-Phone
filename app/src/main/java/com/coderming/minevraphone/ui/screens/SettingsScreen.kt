package com.coderming.minevraphone.ui.screens

import android.content.Intent
import android.media.MediaPlayer
import android.telecom.TelecomManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coderming.minevraphone.R
import com.coderming.minevraphone.data.model.BlockedNumber
import com.coderming.minevraphone.data.model.RecordingFile
import com.coderming.minevraphone.data.model.ThemeMode
import com.coderming.minevraphone.data.model.UserSettings
import com.coderming.minevraphone.data.updater.ReleaseInfo
import com.coderming.minevraphone.data.updater.UpdateUiState
import com.coderming.minevraphone.ui.components.FormatUtils
import java.io.File

private enum class SettingsDialogType {
    CALL_RECORDING,
    INCOMING_CALL_SETTINGS,
    BLOCKLIST,
    PRIVACY,
    FEEDBACK
}

@Composable
fun SettingsScreen(
    settings: UserSettings,
    isDefaultDialer: Boolean,
    blockedNumbers: List<BlockedNumber>,
    recordings: List<RecordingFile>,
    currentAppVersion: String,
    updateState: UpdateUiState,
    onBack: () -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onDialpadTonesChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onT9SearchChange: (Boolean) -> Unit,
    onAutoRecordChange: (Boolean) -> Unit,
    onShowLocationChange: (Boolean) -> Unit,
    onAutoAnswerChange: (Boolean) -> Unit,
    onRaiseToAnswerChange: (Boolean) -> Unit,
    onAddBlockedNumber: (String) -> Unit,
    onUnblockNumber: (String) -> Unit,
    onDeleteRecording: (String) -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (ReleaseInfo) -> Unit,
    onInstallUpdate: (File) -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var activeDialog by remember { mutableStateOf<SettingsDialogType?>(null) }

    // Smooth HyperOS collapsing title progress (0f = expanded large title, 1f = collapsed in top bar)
    val collapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / 110f).coerceIn(0f, 1f)
            }
        }
    }

    fun openCarrierCallSettings() {
        val intent = Intent(TelecomManager.ACTION_CHANGE_PHONE_ACCOUNTS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallback = Intent("android.telecom.action.SHOW_CALL_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
            .onFailure { runCatching { context.startActivity(intent) } }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            // Fixed monochrome top bar with back '<' button and collapsing title
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(54.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.alpha(collapseFraction)
                )
            }
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Large Collapsing "Phone" Header (fades smoothly into top bar while scrolling)
            item(key = "collapsing_title") {
                Text(
                    text = stringResource(R.string.settings_title),
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .padding(start = 6.dp, top = 4.dp, bottom = 10.dp)
                        .alpha((1f - collapseFraction * 1.4f).coerceIn(0f, 1f))
                )
            }

            // Card 1: Main HyperOS Phone Settings Group (Monochrome Dark Gray Card + Thin Dividers)
            item(key = "main_settings_card") {
                HyperOsGroupedCard {
                    HyperOsNavigationRow(
                        title = stringResource(R.string.settings_call_recording),
                        trailingText = stringResource(
                            if (settings.autoRecordEnabled) R.string.settings_on else R.string.settings_off
                        ),
                        onClick = { activeDialog = SettingsDialogType.CALL_RECORDING }
                    )
                    HyperOsRowDivider()
                    HyperOsNavigationRow(
                        title = stringResource(R.string.settings_call_forwarding),
                        onClick = { openCarrierCallSettings() }
                    )
                    HyperOsRowDivider()
                    HyperOsNavigationRow(
                        title = stringResource(R.string.settings_call_waiting),
                        onClick = { openCarrierCallSettings() }
                    )
                    HyperOsRowDivider()
                    HyperOsNavigationRow(
                        title = stringResource(R.string.settings_incoming_call_settings),
                        onClick = { activeDialog = SettingsDialogType.INCOMING_CALL_SETTINGS }
                    )
                    HyperOsRowDivider()
                    HyperOsSwitchRow(
                        title = stringResource(R.string.settings_location),
                        subtitle = stringResource(R.string.settings_location_desc),
                        checked = settings.showLocationEnabled,
                        onCheckedChange = onShowLocationChange
                    )
                    HyperOsRowDivider()
                    HyperOsSwitchRow(
                        title = stringResource(R.string.settings_auto_answer),
                        subtitle = stringResource(R.string.settings_auto_answer_desc),
                        checked = settings.autoAnswerEnabled,
                        onCheckedChange = onAutoAnswerChange
                    )
                    HyperOsRowDivider()
                    HyperOsSwitchRow(
                        title = stringResource(R.string.settings_raise_to_answer),
                        subtitle = stringResource(R.string.settings_raise_to_answer_desc),
                        checked = settings.raiseToAnswerEnabled,
                        onCheckedChange = onRaiseToAnswerChange
                    )
                }
            }

            // Card 2: Call Blocklist, Default Phone App & App Updates (Monochrome)
            item(key = "system_updates_card") {
                HyperOsGroupedCard {
                    HyperOsNavigationRow(
                        title = stringResource(R.string.settings_blocked_numbers),
                        trailingText = blockedNumbers.size.takeIf { it > 0 }?.toString(),
                        onClick = { activeDialog = SettingsDialogType.BLOCKLIST }
                    )
                    HyperOsRowDivider()
                    HyperOsNavigationRow(
                        title = stringResource(R.string.settings_default_dialer),
                        trailingText = stringResource(
                            if (isDefaultDialer) R.string.settings_default_dialer_active
                            else R.string.settings_default_dialer_inactive
                        ),
                        onClick = { if (!isDefaultDialer) onRequestDefaultDialer() }
                    )
                    HyperOsRowDivider()

                    // Monochrome In-App GitHub Updater Row
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_section_updates),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val statusText = when (updateState) {
                                    is UpdateUiState.Idle -> stringResource(R.string.settings_current_version, currentAppVersion)
                                    is UpdateUiState.Checking -> stringResource(R.string.settings_checking_updates)
                                    is UpdateUiState.UpToDate -> stringResource(R.string.settings_up_to_date)
                                    is UpdateUiState.Available -> stringResource(
                                        R.string.settings_update_available,
                                        updateState.release.versionName
                                    )
                                    is UpdateUiState.Downloading -> stringResource(
                                        R.string.settings_downloading_update,
                                        (updateState.progress * 100).toInt()
                                    )
                                    is UpdateUiState.ReadyToInstall -> stringResource(
                                        R.string.settings_update_available,
                                        updateState.release.versionName
                                    )
                                    is UpdateUiState.Error -> updateState.message
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            when (updateState) {
                                is UpdateUiState.Available -> {
                                    Button(
                                        onClick = { onDownloadUpdate(updateState.release) },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Text(stringResource(R.string.settings_download_update))
                                    }
                                }
                                is UpdateUiState.ReadyToInstall -> {
                                    Button(
                                        onClick = { onInstallUpdate(updateState.apkFile) },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Text(stringResource(R.string.settings_install_update))
                                    }
                                }
                                is UpdateUiState.Checking, is UpdateUiState.Downloading -> Unit
                                else -> {
                                    FilledTonalButton(
                                        onClick = onCheckForUpdates,
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Text(stringResource(R.string.settings_check_updates))
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = updateState is UpdateUiState.Downloading,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            val progress = (updateState as? UpdateUiState.Downloading)?.progress ?: 0f
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        }
                    }
                }
            }

            // Card 3: Privacy & Feedback (Separate Grouped Card at Bottom)
            item(key = "privacy_feedback_card") {
                HyperOsGroupedCard {
                    HyperOsNavigationRow(
                        title = stringResource(R.string.settings_privacy),
                        onClick = { activeDialog = SettingsDialogType.PRIVACY }
                    )
                    HyperOsRowDivider()
                    HyperOsNavigationRow(
                        title = stringResource(R.string.settings_feedback),
                        onClick = { activeDialog = SettingsDialogType.FEEDBACK }
                    )
                }
            }
        }
    }

    // Sub-dialogs for Call Recording, Incoming Call / Dialpad / Theme Settings, Blocklist, Privacy, Feedback
    when (activeDialog) {
        SettingsDialogType.CALL_RECORDING -> {
            CallRecordingDialog(
                autoRecordEnabled = settings.autoRecordEnabled,
                recordings = recordings,
                onAutoRecordChange = onAutoRecordChange,
                onDeleteRecording = onDeleteRecording,
                onDismiss = { activeDialog = null }
            )
        }

        SettingsDialogType.INCOMING_CALL_SETTINGS -> {
            IncomingAndDialpadSettingsDialog(
                settings = settings,
                onThemeChange = onThemeChange,
                onDialpadTonesChange = onDialpadTonesChange,
                onHapticsChange = onHapticsChange,
                onT9SearchChange = onT9SearchChange,
                onDismiss = { activeDialog = null }
            )
        }

        SettingsDialogType.BLOCKLIST -> {
            BlocklistManageDialog(
                blockedNumbers = blockedNumbers,
                onAddBlockedNumber = onAddBlockedNumber,
                onUnblockNumber = onUnblockNumber,
                onDismiss = { activeDialog = null }
            )
        }

        SettingsDialogType.PRIVACY -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                shape = RoundedCornerShape(24.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                title = { Text(stringResource(R.string.settings_privacy)) },
                text = { Text(stringResource(R.string.settings_privacy_body)) },
                confirmButton = {
                    TextButton(onClick = { activeDialog = null }) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            )
        }

        SettingsDialogType.FEEDBACK -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                shape = RoundedCornerShape(24.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                title = { Text(stringResource(R.string.settings_feedback)) },
                text = { Text(stringResource(R.string.settings_feedback_body)) },
                confirmButton = {
                    TextButton(onClick = { activeDialog = null }) {
                        Text(stringResource(R.string.action_close))
                    }
                }
            )
        }

        null -> Unit
    }
}

@Composable
fun CallBlocklistScreen(
    blockedNumbers: List<BlockedNumber>,
    onBack: () -> Unit,
    onAddBlockedNumber: (String) -> Unit,
    onUnblockNumber: (String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(54.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = stringResource(R.string.menu_call_blocklist),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(onClick = { showAddDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.settings_add_blocked),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    ) { padding ->
        if (blockedNumbers.isEmpty()) {
            EmptyStateBox(
                icon = Icons.Rounded.Block,
                message = stringResource(R.string.settings_blocked_empty),
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp)
            ) {
                item {
                    HyperOsGroupedCard {
                        blockedNumbers.forEachIndexed { idx, blocked ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = blocked.originalNumber,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { onUnblockNumber(blocked.originalNumber) }) {
                                    Text(stringResource(R.string.action_unblock))
                                }
                            }
                            if (idx < blockedNumbers.lastIndex) HyperOsRowDivider()
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddBlockedNumberDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { num ->
                onAddBlockedNumber(num)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun HyperOsGroupedCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun HyperOsRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 18.dp),
        thickness = 0.6.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
private fun HyperOsNavigationRow(
    title: String,
    trailingText: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (!trailingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailingText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun HyperOsSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun CallRecordingDialog(
    autoRecordEnabled: Boolean,
    recordings: List<RecordingFile>,
    onAutoRecordChange: (Boolean) -> Unit,
    onDeleteRecording: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var playingPath by remember { mutableStateOf<String?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopPlayback() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        playingPath = null
    }

    fun togglePlayback(path: String) {
        if (playingPath == path) {
            stopPlayback()
            return
        }
        stopPlayback()
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                setOnCompletionListener { stopPlayback() }
                start()
            }
            mediaPlayer = mp
            playingPath = path
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopPlayback() }
    }

    AlertDialog(
        onDismissRequest = {
            stopPlayback()
            onDismiss()
        },
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(stringResource(R.string.settings_call_recording)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HyperOsSwitchRow(
                    title = stringResource(R.string.settings_auto_record),
                    subtitle = stringResource(R.string.settings_auto_record_desc),
                    checked = autoRecordEnabled,
                    onCheckedChange = onAutoRecordChange
                )
                Text(
                    text = stringResource(R.string.recording_restricted_notice),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = stringResource(R.string.settings_recordings),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (recordings.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_recordings_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    recordings.take(6).forEach { rec ->
                        val isPlaying = playingPath == rec.filePath
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rec.displayLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = FormatUtils.formatFileSize(rec.sizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { togglePlayback(rec.filePath) }) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = null
                                )
                            }
                            IconButton(onClick = {
                                if (isPlaying) stopPlayback()
                                onDeleteRecording(rec.filePath)
                            }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                stopPlayback()
                onDismiss()
            }) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

@Composable
private fun IncomingAndDialpadSettingsDialog(
    settings: UserSettings,
    onThemeChange: (ThemeMode) -> Unit,
    onDialpadTonesChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onT9SearchChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(stringResource(R.string.settings_incoming_call_settings)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_theme),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ThemeOptionPill(
                        label = stringResource(R.string.theme_system),
                        selected = settings.themeMode == ThemeMode.SYSTEM,
                        onClick = { onThemeChange(ThemeMode.SYSTEM) },
                        modifier = Modifier.weight(1f)
                    )
                    ThemeOptionPill(
                        label = stringResource(R.string.theme_light),
                        selected = settings.themeMode == ThemeMode.LIGHT,
                        onClick = { onThemeChange(ThemeMode.LIGHT) },
                        modifier = Modifier.weight(1f)
                    )
                    ThemeOptionPill(
                        label = stringResource(R.string.theme_dark),
                        selected = settings.themeMode == ThemeMode.DARK,
                        onClick = { onThemeChange(ThemeMode.DARK) },
                        modifier = Modifier.weight(1f)
                    )
                }
                HyperOsSwitchRow(
                    title = stringResource(R.string.settings_dialpad_tones),
                    checked = settings.dialpadTonesEnabled,
                    onCheckedChange = onDialpadTonesChange
                )
                HyperOsSwitchRow(
                    title = stringResource(R.string.settings_haptics),
                    checked = settings.hapticFeedbackEnabled,
                    onCheckedChange = onHapticsChange
                )
                HyperOsSwitchRow(
                    title = stringResource(R.string.settings_t9_search),
                    checked = settings.t9SearchEnabled,
                    onCheckedChange = onT9SearchChange
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

@Composable
private fun BlocklistManageDialog(
    blockedNumbers: List<BlockedNumber>,
    onAddBlockedNumber: (String) -> Unit,
    onUnblockNumber: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(stringResource(R.string.settings_blocked_numbers)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (blockedNumbers.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_blocked_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    blockedNumbers.take(8).forEach { blocked ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = blocked.originalNumber,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { onUnblockNumber(blocked.originalNumber) }) {
                                Text(stringResource(R.string.action_unblock))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { showAdd = true }) {
                Text(stringResource(R.string.settings_add_blocked))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )

    if (showAdd) {
        AddBlockedNumberDialog(
            onDismiss = { showAdd = false },
            onConfirm = { num ->
                onAddBlockedNumber(num)
                showAdd = false
            }
        )
    }
}

@Composable
private fun AddBlockedNumberDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var numberToBlock by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(stringResource(R.string.settings_add_blocked)) },
        text = {
            OutlinedTextField(
                value = numberToBlock,
                onValueChange = { numberToBlock = it },
                label = { Text(stringResource(R.string.contact_phone_label)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(numberToBlock) },
                enabled = numberToBlock.isNotBlank(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(stringResource(R.string.action_block))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun ThemeOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier
                .padding(vertical = 10.dp)
                .fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}
