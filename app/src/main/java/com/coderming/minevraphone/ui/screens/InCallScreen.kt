package com.coderming.minevraphone.ui.screens

import android.telecom.CallAudioState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coderming.minevraphone.R
import com.coderming.minevraphone.data.util.PhoneLocationHelper
import com.coderming.minevraphone.telecom.ActiveCallState
import com.coderming.minevraphone.telecom.CallUiState
import com.coderming.minevraphone.ui.components.FormatUtils
import com.coderming.minevraphone.ui.theme.CallAcceptGreen
import com.coderming.minevraphone.ui.theme.CallDeclineRed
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
    var showNoteDialog by remember { mutableStateOf(false) }
    var callNote by remember { mutableStateOf("") }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }

    LaunchedEffect(callState.uiState, callState.connectTimeMillis) {
        if (callState.uiState == CallUiState.ACTIVE && callState.connectTimeMillis > 0L) {
            while (true) {
                elapsedSeconds = ((System.currentTimeMillis() - callState.connectTimeMillis) / 1000L)
                    .coerceAtLeast(0L)
                delay(500L)
            }
        }
    }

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

    val locationLabel = remember(callState.phoneNumber) {
        val loc = PhoneLocationHelper.resolveLocation(callState.phoneNumber)
        if (loc.isNotBlank()) "$loc HD" else "HD"
    }

    // HyperOS Dark Atmospheric Blurred Wallpaper Backdrop (matching reference screenshots)
    val backgroundGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0A0C0E),
            Color(0xFF151C24),
            Color(0xFF1A1418),
            Color(0xFF0C0A0C)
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
                .padding(horizontal = 28.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(34.dp))

            // Large Crisp White Caller Title (Number or Name)
            Text(
                text = callState.displayTitle,
                fontSize = 31.sp,
                fontWeight = FontWeight.Normal,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Region + HD subtitle (e.g. "Türkiye HD")
            Text(
                text = if (callState.phoneNumber.isNotBlank() && callState.phoneNumber != callState.displayTitle) {
                    "${callState.phoneNumber} · $locationLabel"
                } else {
                    locationLabel
                },
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.68f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Call Status / Live Tabular Timer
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
                    color = if (callState.isRecording) RecordingRed else Color.White.copy(alpha = 0.72f)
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
                    color = Color.White.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = callState.recordingNotice.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            if (callState.uiState == CallUiState.RINGING) {
                Spacer(modifier = Modifier.height(22.dp))
                IncomingHyperOsControls(
                    onAnswer = onAnswer,
                    onDecline = onDecline,
                    onQuickReplySms = onQuickReplySms,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))

                // Smooth Crossfade between HyperOS 2x3 Glass Control Grid and DTMF Keypad
                AnimatedContent(
                    targetState = showKeypad,
                    transitionSpec = {
                        (scaleIn(initialScale = 0.92f, animationSpec = spring(stiffness = 460f)) + fadeIn(tween(170))) togetherWith
                            (scaleOut(targetScale = 0.94f) + fadeOut(tween(130)))
                    },
                    label = "InCallControlsTransition"
                ) { keypadVisible ->
                    if (keypadVisible) {
                        InCallDtmfOverlay(
                            buffer = dtmfBuffer,
                            onDigit = { digit ->
                                dtmfBuffer += digit
                                onDtmfDigit(digit)
                            },
                            onHide = { showKeypad = false }
                        )
                    } else {
                        HyperOsInCallControlGrid(
                            isMuted = callState.isMuted,
                            isHolding = callState.isHolding,
                            isRecording = callState.isRecording,
                            onToggleMute = onToggleMute,
                            onToggleHold = onToggleHold,
                            onAddCall = onAddCall,
                            onToggleRecord = onToggleRecord,
                            onOpenNote = { showNoteDialog = true }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(38.dp))

                // Bottom 3-Button Row matching HyperOS Screenshot:
                // Left: Speaker / Audio Route (Solid White when active) | Center: Red End Call | Right: 9-dot Keypad
                val hasMultipleRoutes = hasMultipleAudioRoutes(callState.supportedAudioRoutes)
                val isSpeakerOrExternal = callState.audioRoute != CallAudioState.ROUTE_EARPIECE
                val audioIcon = when (callState.audioRoute) {
                    CallAudioState.ROUTE_BLUETOOTH -> Icons.Rounded.BluetoothAudio
                    CallAudioState.ROUTE_WIRED_HEADSET -> Icons.Rounded.HeadsetMic
                    CallAudioState.ROUTE_SPEAKER -> Icons.AutoMirrored.Rounded.VolumeUp
                    else -> Icons.Rounded.Smartphone
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Audio Route / Speaker button
                    val audioBg by animateColorAsState(
                        targetValue = if (isSpeakerOrExternal) Color.White else Color.White.copy(alpha = 0.16f),
                        label = "AudioRouteBg"
                    )
                    val audioTint by animateColorAsState(
                        targetValue = if (isSpeakerOrExternal) Color.Black else Color.White,
                        label = "AudioRouteTint"
                    )
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(audioBg)
                            .border(0.75.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                            .clickable {
                                if (hasMultipleRoutes) showAudioRouteDialog = true
                                else onToggleSpeaker()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = audioIcon,
                            contentDescription = stringResource(R.string.incall_speaker),
                            tint = audioTint,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    // Center: Red Circular End Call Button
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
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

                    // Right: Keypad Toggle Circle
                    val keypadBg by animateColorAsState(
                        targetValue = if (showKeypad) Color.White else Color.White.copy(alpha = 0.16f),
                        label = "KeypadBg"
                    )
                    val keypadTint by animateColorAsState(
                        targetValue = if (showKeypad) Color.Black else Color.White,
                        label = "KeypadTint"
                    )
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(keypadBg)
                            .border(0.75.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                            .clickable { showKeypad = !showKeypad },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Dialpad,
                            contentDescription = stringResource(R.string.incall_keypad),
                            tint = keypadTint,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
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

    if (showNoteDialog) {
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color(0xFF1E1E21),
            title = { Text(stringResource(R.string.incall_note), color = Color.White) },
            text = {
                OutlinedTextField(
                    value = callNote,
                    onValueChange = { callNote = it },
                    placeholder = { Text(stringResource(R.string.incall_note_hint)) },
                    minLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = { showNoteDialog = false }) {
                    Text(stringResource(R.string.action_save), color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun IncomingHyperOsControls(
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onQuickReplySms: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showReplies by remember { mutableStateOf(false) }
    val quickReplies = listOf(
        stringResource(R.string.quick_reply_1),
        stringResource(R.string.quick_reply_2),
        stringResource(R.string.quick_reply_3)
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // HyperOS "Reply with message" dark pill directly below caller info
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(22.dp))
                .clickable { showReplies = !showReplies },
            shape = RoundedCornerShape(22.dp),
            color = Color.Black.copy(alpha = 0.42f),
            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.14f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChatBubble,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(R.string.incoming_reply_with_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        AnimatedVisibility(
            visible = showReplies,
            enter = fadeIn() + slideInVertically { -it / 4 },
            exit = fadeOut() + slideOutVertically { -it / 4 }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickReplies.forEach { msg ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onQuickReplySms(msg) },
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Black.copy(alpha = 0.48f),
                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.12f))
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.92f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Bottom Dual Circular Buttons with Subtle Animated Upward Swipe Chevrons (matching screenshot!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            SwipeUpCallCircle(
                icon = Icons.Rounded.CallEnd,
                contentDesc = stringResource(R.string.incoming_decline),
                circleColor = CallDeclineRed,
                onTrigger = onDecline
            )
            SwipeUpCallCircle(
                icon = Icons.Rounded.Call,
                contentDesc = stringResource(R.string.incoming_answer),
                circleColor = CallAcceptGreen,
                onTrigger = onAnswer
            )
        }
    }
}

@Composable
private fun SwipeUpCallCircle(
    icon: ImageVector,
    contentDesc: String,
    circleColor: Color,
    onTrigger: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val offsetY = remember { Animatable(0f) }

    // Gentle upward pulsing chevron hint
    val infiniteTransition = rememberInfiniteTransition(label = "ChevronPulse")
    val chevronOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -8f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ChevronY"
    )
    val chevronAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ChevronAlpha"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowUp,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .size(26.dp)
                .offset { IntOffset(0, chevronOffset.roundToInt()) }
                .alpha(chevronAlpha)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .offset { IntOffset(0, offsetY.value.roundToInt()) }
                .size(72.dp)
                .clip(CircleShape)
                .background(circleColor)
                .clickable(onClick = onTrigger)
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        scope.launch {
                            val next = (offsetY.value + delta).coerceIn(-160f, 0f)
                            offsetY.snapTo(next)
                        }
                    },
                    onDragStopped = {
                        scope.launch {
                            if (offsetY.value <= -85f) {
                                onTrigger()
                            } else {
                                offsetY.animateTo(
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
                imageVector = icon,
                contentDescription = contentDesc,
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
private fun HyperOsInCallControlGrid(
    isMuted: Boolean,
    isHolding: Boolean,
    isRecording: Boolean,
    onToggleMute: () -> Unit,
    onToggleHold: () -> Unit,
    onAddCall: () -> Unit,
    onToggleRecord: () -> Unit,
    onOpenNote: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            GlassCircleAction(
                icon = Icons.Rounded.Videocam,
                label = stringResource(R.string.incall_video),
                active = false,
                enabled = false,
                onClick = {}
            )
            GlassCircleAction(
                icon = Icons.Rounded.GraphicEq,
                label = stringResource(if (isRecording) R.string.incall_recording else R.string.incall_record),
                active = isRecording,
                activeColor = RecordingRed,
                onClick = onToggleRecord
            )
            GlassCircleAction(
                icon = Icons.Rounded.Description,
                label = stringResource(R.string.incall_note),
                active = false,
                onClick = onOpenNote
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            GlassCircleAction(
                icon = Icons.Rounded.MicOff,
                label = stringResource(R.string.incall_mute),
                active = isMuted,
                onClick = onToggleMute
            )
            GlassCircleAction(
                icon = if (isHolding) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                label = stringResource(if (isHolding) R.string.incall_resume else R.string.incall_hold),
                active = isHolding,
                onClick = onToggleHold
            )
            GlassCircleAction(
                icon = Icons.Rounded.Add,
                label = stringResource(R.string.incall_add_call),
                active = false,
                onClick = onAddCall
            )
        }
    }
}

@Composable
private fun GlassCircleAction(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean = true,
    activeColor: Color = Color.White,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = when {
            active && activeColor == RecordingRed -> RecordingRed.copy(alpha = 0.28f)
            active -> Color.White
            else -> Color.White.copy(alpha = 0.14f)
        },
        label = "GlassBtnBg"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            !enabled -> Color.White.copy(alpha = 0.35f)
            active && activeColor == RecordingRed -> RecordingRed
            active -> Color.Black
            else -> Color.White
        },
        label = "GlassBtnTint"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(86.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(containerColor)
                .border(0.75.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(27.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.42f),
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
                                .background(Color.White.copy(alpha = 0.14f))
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
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(onClick = onHide) {
            Text(text = stringResource(R.string.action_close), color = Color.White.copy(alpha = 0.8f))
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
        shape = RoundedCornerShape(24.dp),
        containerColor = Color(0xFF1E1E21),
        title = { Text(stringResource(R.string.incall_audio_route), color = Color.White) },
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
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.1f)
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) Color.Black else Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = Color.White)
            }
        }
    )
}

private fun hasMultipleAudioRoutes(mask: Int): Boolean {
    return (mask and CallAudioState.ROUTE_BLUETOOTH) != 0 ||
        (mask and CallAudioState.ROUTE_WIRED_HEADSET) != 0
}
