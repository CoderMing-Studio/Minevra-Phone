package com.coderming.minevraphone.incall

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.telecom.CallAudioState
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.coderming.minevraphone.MainActivity
import com.coderming.minevraphone.MinevraPhoneApp
import com.coderming.minevraphone.data.model.ThemeMode
import com.coderming.minevraphone.telecom.CallManager
import com.coderming.minevraphone.telecom.CallUiState
import com.coderming.minevraphone.ui.screens.InCallScreen
import com.coderming.minevraphone.ui.theme.MinevraPhoneTheme
import kotlinx.coroutines.delay

class InCallActivity : ComponentActivity() {

    private var proximityWakeLock: PowerManager.WakeLock? = null

    private val appContainer
        get() = (application as MinevraPhoneApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockscreenVisibility()

        setContent {
            val callState by CallManager.callState.collectAsState()

            // Manage proximity sensor screen-off when on earpiece
            LaunchedEffect(callState.audioRoute, callState.uiState) {
                val shouldAcquireProximity = callState.uiState in setOf(
                    CallUiState.DIALING,
                    CallUiState.CONNECTING,
                    CallUiState.ACTIVE
                ) && callState.audioRoute == CallAudioState.ROUTE_EARPIECE
                updateProximityWakeLock(shouldAcquireProximity)
            }

            // Close activity cleanly when call finishes
            LaunchedEffect(callState.uiState) {
                if (callState.uiState == CallUiState.DISCONNECTED) {
                    delay(700L)
                    finish()
                } else if (callState.uiState == CallUiState.IDLE) {
                    finish()
                }
            }

            MinevraPhoneTheme(
                themeMode = ThemeMode.DARK,
                forceDarkStatusIcons = true
            ) {
                InCallScreen(
                    callState = callState,
                    onAnswer = { CallManager.answer() },
                    onDecline = { CallManager.reject() },
                    onQuickReplySms = { message ->
                        val number = callState.phoneNumber
                        CallManager.reject()
                        appContainer.dialerHelper.openSmsComposer(number, message)
                    },
                    onEndCall = { CallManager.disconnect() },
                    onToggleMute = { CallManager.toggleMute() },
                    onToggleHold = { CallManager.toggleHold() },
                    onSelectAudioRoute = { route -> CallManager.setAudioRoute(route) },
                    onToggleSpeaker = { CallManager.toggleSpeaker() },
                    onAddCall = {
                        val intent = Intent(this, MainActivity::class.java).apply {
                            action = Intent.ACTION_DIAL
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        startActivity(intent)
                    },
                    onToggleRecord = {
                        CallManager.toggleRecording(appContainer.callRecorderManager)
                    },
                    onDtmfDigit = { digit ->
                        CallManager.playDtmfTone(digit)
                    },
                    onDismissNotice = { CallManager.clearRecordingNotice() }
                )
            }
        }
    }

    override fun onDestroy() {
        updateProximityWakeLock(false)
        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    private fun configureLockscreenVisibility() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun updateProximityWakeLock(acquire: Boolean) {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            if (acquire) {
                if (proximityWakeLock == null && pm.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
                    proximityWakeLock = pm.newWakeLock(
                        PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK,
                        "MinevraPhone:InCallProximity"
                    )
                }
                if (proximityWakeLock?.isHeld == false) {
                    proximityWakeLock?.acquire(60 * 60 * 1000L)
                }
            } else {
                if (proximityWakeLock?.isHeld == true) {
                    proximityWakeLock?.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY)
                }
            }
        }
    }
}
