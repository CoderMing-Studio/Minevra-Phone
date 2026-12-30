package com.coderming.minevraphone.ui.screens

import android.telecom.CallAudioState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddIcCall
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coderming.minevraphone.R
import com.coderming.minevraphone.telecom.ActiveCallState
import com.coderming.minevraphone.telecom.CallUiState
import com.coderming.minevraphone.ui.components.ContactAvatar
import com.coderming.minevraphone.ui.components.FormatUtils
import com.coderming.minevraphone.ui.theme.CallAcceptGreen
import com.coderming.minevraphone.ui.theme.CallDeclineRed
import com.coderming.minevraphone.ui.theme.HyperGreen
import com.coderming.minevraphone.ui.theme.HyperGreenLight
import com.coderming.minevraphone.ui.theme.RecordingRed
import com.coderming.minevraphone.ui.theme.TabularDialpadDigitStyle
import com.coderming.minevraphone.ui.theme.TabularTimerStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun InCallScreen(
    callState: ActiveCallState,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onQuickReplySms: (String) -> Unit,
    onEndCall: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleHold: () -> Unit,
    onSelectAudioRoute: (Int) -> Unit,
    onToggleSpeaker: () -> Unit,
    onAddCall: () -> Unit,
    onToggleRecord: () -> Unit,
    onDtmfDigit: (Char) -> Unit,
    onDismissNotice: () -> Unit
) {
    var showKeypad by remember { mutableStateOf(false) }
    var dtmfBuffer by remember { mutableStateOf("") }
    var showAudioRouteDialog by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }

    // Live 00:00 chronometer ticker while call is active
    LaunchedEffect(callState.uiState, callState.connectTimeMillis) {
        if (callState.uiState == CallUiState.ACTIVE && callState.connectTimeMillis > 0L) {
            while (true) {
                elapsedSeconds = ((System.currentTimeMillis() - callState.connectTimeMillis) / 1000L)
                    .coerceAtLeast(0L)
                delay(500L)
            }
        }
    }

    // Auto-clear recording notice banner after 4.5s
    LaunchedEffect(callState.recordingNotice) {
        if (callState.recordingNotice != null) {
            delay(4500L)
            onDismissNotice()
        }
    }

    val statusText = when (callState.uiState) {
        CallUiState.RINGING -> stringResource(R.string.call_state_ringing)
        CallUiState.DIALING -> stringResource(R.string.call_state_calling)
        CallUiState.CONNECTING -> stringResource(R.string.call_state_connecting)
        CallUiState.HOLDING -> stringResource(R.string.call_state_holding)
        CallUiState.DISCONNECTING -> stringResource(R.string.call_state_disconnecting)
        CallUiState.DISCONNECTED -> stringResource(R.string.call_state_ended)
        CallUiState.ACTIVE -> FormatUtils.formatChronometer(elapsedSeconds)
        CallUiState.IDLE -> ""
    }

    val backgroundGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF000000),
            Color(0xFF111113),
            Color(0xFF000000)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundGradient)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(22.dp))

            // Caller Info Hero
            ContactAvatar(
                name = callState.displayTitle,
                size = if (showKeypad) 64.dp else 104.dp
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = callState.displayTitle,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            if (callState.phoneNumber.isNotBlank() && callState.phoneNumber != callState.displayTitle) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = callState.phoneNumber,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.65f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (callState.isRecording) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(RecordingRed)
                    )
                }
                Text(
                    text = statusText,
                    style = TabularTimerStyle,
                    color = if (callState.isRecording) RecordingRed else HyperGreenLight
                )
            }

            // Recording Feedback Banner
            AnimatedVisibility(
                visible = callState.recordingNotice != null,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 }
            ) {
                Surface(
                    modifier = Modifier.padding(top = 14.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = callState.recordingNotice.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (callState.uiState == CallUiState.RINGING) {
                IncomingCallControls(
                    onAnswer = onAnswer,
                    onDecline = onDecline,
                    onQuickReplySms = onQuickReplySms
                )
            } else {
                // Active / Outgoing Call Controls or In-Call DTMF Keypad
                if (showKeypad) {
                    InCallDtmfOverlay(
                        buffer = dtmfBuffer,
                        onDigit = { digit ->
                            dtmfBuffer += digit
                            onDtmfDigit(digit)
                        },
                        onHide = { showKeypad = false }
                    )
                } else {
                    val hasMultipleRoutes = hasMultipleAudioRoutes(callState.supportedAudioRoutes)
                    val audioIcon = when (callState.audioRoute) {
                        CallAudioState.ROUTE_BLUETOOTH -> Icons.Rounded.BluetoothAudio
                        CallAudioState.ROUTE_WIRED_HEADSET -> Icons.Rounded.HeadsetMic
                        else -> Icons.AutoMirrored.Rounded.VolumeUp
                    }

                    InCallControlGrid(
                        isMuted = callState.isMuted,
                        isSpeakerOrExternal = callState.audioRoute != CallAudioState.ROUTE_EARPIECE,
                        audioIcon = audioIcon,
                        isHolding = callState.isHolding,
                        isRecording = callState.isRecording,
                        onToggleMute = onToggleMute,
                        onOpenKeypad = { showKeypad = true },
                        onAudioClick = {
                            if (hasMultipleRoutes) {
                                showAudioRouteDialog = true
                            } else {
                                onToggleSpeaker()
                            }
                        },
                        onToggleHold = onToggleHold,
                        onAddCall = onAddCall,
                        onToggleRecord = onToggleRecord
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Large Centered Red Rounded End Call Button
                Box(
                    modifier = Modifier
                        .size(width = 164.dp, height = 66.dp)
                        .clip(RoundedCornerShape(33.dp))
                        .background(CallDeclineRed)
                        .clickable(onClick = onEndCall),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CallEnd,
                        contentDescription = stringResource(R.string.incall_end_call),
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showAudioRouteDialog) {
        AudioRouteDialog(
            currentRoute = callState.audioRoute,
            supportedMask = callState.supportedAudioRoutes,
            onSelect = { route ->
                onSelectAudioRoute(route)
                showAudioRouteDialog = false
            },
            onDismiss = { showAudioRouteDialog = false }
        )
    }
}

@Composable
private fun IncomingCallControls(
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onQuickReplySms: (String) -> Unit
) {
    val quickReplies = listOf(
        stringResource(R.string.quick_reply_1),
        stringResource(R.string.quick_reply_2),
        stringResource(R.string.quick_reply_3)
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Quick-Reply SMS Chips
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Sms,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.quick_reply_title),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.7f)
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            quickReplies.forEach { msg ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onQuickReplySms(msg) },
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.10f)
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        // Slide-to-Answer / Slide-to-Decline Track
        SlideToAnswerBar(
            onAnswer = onAnswer,
            onDecline = onDecline
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.incoming_slide_decline),
                style = MaterialTheme.typography.labelSmall,
                color = CallDeclineRed.copy(alpha = 0.9f)
            )
            Text(
                text = stringResource(R.string.incoming_slide_answer),
                style = MaterialTheme.typography.labelSmall,
                color = CallAcceptGreen.copy(alpha = 0.95f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}

@Composable
private fun SlideToAnswerBar(
    onAnswer: () -> Unit,
    onDecline: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    var trackWidthPx by remember { mutableStateOf(1f) }
    val maxDragPx = (trackWidthPx * 0.36f).coerceAtLeast(80f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp)
            .clip(RoundedCornerShape(37.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) },
        contentAlignment = Alignment.Center
    ) {
        // Left Decline target (also tappable)
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 10.dp)
                .size(54.dp)
                .clip(CircleShape)
                .background(CallDeclineRed.copy(alpha = 0.28f))
                .clickable(onClick = onDecline),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CallEnd,
                contentDescription = stringResource(R.string.incoming_decline),
                tint = CallDeclineRed,
                modifier = Modifier.size(26.dp)
            )
        }

        // Right Answer target (also tappable)
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
                .size(54.dp)
                .clip(CircleShape)
                .background(CallAcceptGreen.copy(alpha = 0.28f))
                .clickable(onClick = onAnswer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Call,
                contentDescription = stringResource(R.string.incoming_answer),
                tint = CallAcceptGreen,
                modifier = Modifier.size(26.dp)
            )
        }

        // Draggable Center Handle
        val handleColor = when {
            offsetX.value > maxDragPx * 0.35f -> CallAcceptGreen
            offsetX.value < -maxDragPx * 0.35f -> CallDeclineRed
            else -> HyperGreen
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .size(62.dp)
                .clip(CircleShape)
                .background(handleColor)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        scope.launch {
                            val next = (offsetX.value + delta).coerceIn(-maxDragPx, maxDragPx)
                            offsetX.snapTo(next)
                        }
                    },
                    onDragStopped = {
                        scope.launch {
                            when {
                                offsetX.value >= maxDragPx * 0.72f -> onAnswer()
                                offsetX.value <= -maxDragPx * 0.72f -> onDecline()
                                else -> offsetX.animateTo(
                                    0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PhoneInTalk,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun InCallControlGrid(
    isMuted: Boolean,
    isSpeakerOrExternal: Boolean,
    audioIcon: ImageVector,
    isHolding: Boolean,
    isRecording: Boolean,
    onToggleMute: () -> Unit,
    onOpenKeypad: () -> Unit,
    onAudioClick: () -> Unit,
    onToggleHold: () -> Unit,
    onAddCall: () -> Unit,
    onToggleRecord: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            InCallControlButton(
                icon = if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                label = stringResource(R.string.incall_mute),
                active = isMuted,
                onClick = onToggleMute,
                modifier = Modifier.weight(1f)
            )
            InCallControlButton(
                icon = Icons.Rounded.Dialpad,
                label = stringResource(R.string.incall_keypad),
                active = false,
                onClick = onOpenKeypad,
                modifier = Modifier.weight(1f)
            )
            InCallControlButton(
                icon = audioIcon,
                label = stringResource(R.string.incall_speaker),
                active = isSpeakerOrExternal,
                onClick = onAudioClick,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            InCallControlButton(
                icon = if (isHolding) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                label = stringResource(if (isHolding) R.string.incall_resume else R.string.incall_hold),
                active = isHolding,
                onClick = onToggleHold,
                modifier = Modifier.weight(1f)
            )
            InCallControlButton(
                icon = Icons.Rounded.AddIcCall,
                label = stringResource(R.string.incall_add_call),
                active = false,
                onClick = onAddCall,
                modifier = Modifier.weight(1f)
            )
            InCallControlButton(
                icon = Icons.Rounded.FiberManualRecord,
                label = stringResource(if (isRecording) R.string.incall_recording else R.string.incall_record),
                active = isRecording,
                activeColor = RecordingRed,
                onClick = onToggleRecord,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun InCallControlButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color = Color.White,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when {
        active && activeColor == RecordingRed -> RecordingRed.copy(alpha = 0.25f)
        active -> Color.White
        else -> Color.White.copy(alpha = 0.11f)
    }
    val contentTint = when {
        active && activeColor == RecordingRed -> RecordingRed
        active -> Color.Black
        else -> Color.White
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentTint,
            modifier = Modifier.size(26.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = contentTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun InCallDtmfOverlay(
    buffer: String,
    onDigit: (Char) -> Unit,
    onHide: () -> Unit
) {
    val rows = listOf(
        listOf('1', '2', '3'),
        listOf('4', '5', '6'),
        listOf('7', '8', '9'),
        listOf('*', '0', '#')
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (buffer.isNotEmpty()) {
            Text(
                text = buffer,
                style = TabularTimerStyle.copy(fontSize = 24.sp),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { digit ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .clickable { onDigit(digit) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = digit.toString(),
                                style = TabularDialpadDigitStyle,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        TextButton(onClick = onHide) {
            Text(text = stringResource(R.string.action_cancel), color = Color.White.copy(alpha = 0.85f))
        }
    }
}

@Composable
private fun AudioRouteDialog(
    currentRoute: Int,
    supportedMask: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val routes = buildList {
        if ((supportedMask and CallAudioState.ROUTE_EARPIECE) != 0) {
            add(CallAudioState.ROUTE_EARPIECE to R.string.audio_route_earpiece)
        }
        if ((supportedMask and CallAudioState.ROUTE_SPEAKER) != 0) {
            add(CallAudioState.ROUTE_SPEAKER to R.string.audio_route_speaker)
        }
        if ((supportedMask and CallAudioState.ROUTE_BLUETOOTH) != 0) {
            add(CallAudioState.ROUTE_BLUETOOTH to R.string.audio_route_bluetooth)
        }
        if ((supportedMask and CallAudioState.ROUTE_WIRED_HEADSET) != 0) {
            add(CallAudioState.ROUTE_WIRED_HEADSET to R.string.audio_route_headset)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = { Text(stringResource(R.string.incall_audio_route)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                routes.forEach { (route, labelRes) ->
                    val selected = route == currentRoute
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelect(route) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        }
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

private fun hasMultipleAudioRoutes(mask: Int): Boolean {
    val external = (mask and CallAudioState.ROUTE_BLUETOOTH) != 0 ||
        (mask and CallAudioState.ROUTE_WIRED_HEADSET) != 0
    return external
}
