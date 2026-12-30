package com.coderming.minevraphone.telecom

import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.VideoProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class CallUiState {
    IDLE,
    RINGING,
    DIALING,
    CONNECTING,
    ACTIVE,
    HOLDING,
    DISCONNECTING,
    DISCONNECTED
}

data class ActiveCallState(
    val uiState: CallUiState = CallUiState.IDLE,
    val phoneNumber: String = "",
    val contactName: String? = null,
    val photoUri: String? = null,
    val connectTimeMillis: Long = 0L,
    val isMuted: Boolean = false,
    val audioRoute: Int = CallAudioState.ROUTE_EARPIECE,
    val supportedAudioRoutes: Int = CallAudioState.ROUTE_EARPIECE or CallAudioState.ROUTE_SPEAKER,
    val isHolding: Boolean = false,
    val isRecording: Boolean = false,
    val recordingNotice: String? = null,
    val hasSecondaryCall: Boolean = false
) {
    val displayTitle: String
        get() = contactName?.takeIf { it.isNotBlank() }
            ?: phoneNumber.takeIf { it.isNotBlank() }
            ?: "Unknown"

    val isSpeakerOn: Boolean
        get() = audioRoute == CallAudioState.ROUTE_SPEAKER
}

object CallManager {

    private val _callState = MutableStateFlow(ActiveCallState())
    val callState: StateFlow<ActiveCallState> = _callState.asStateFlow()

    private var inCallService: MinevraInCallService? = null
    private var primaryCall: Call? = null
    private var secondaryCall: Call? = null
    private var autoRecordAttemptedForCurrentCall = false

    fun attachService(service: MinevraInCallService) {
        inCallService = service
    }

    fun detachService(service: MinevraInCallService) {
        if (inCallService === service) {
            inCallService = null
        }
    }

    fun registerCall(call: Call, contactName: String?, photoUri: String?) {
        if (primaryCall == null || primaryCall === call) {
            primaryCall = call
            autoRecordAttemptedForCurrentCall = false
        } else {
            secondaryCall = call
        }

        val number = call.details?.handle?.schemeSpecificPart.orEmpty()
        val mapped = mapState(call.state)
        val connectTime = if (mapped == CallUiState.ACTIVE) {
            call.details?.connectTimeMillis?.takeIf { it > 0L } ?: System.currentTimeMillis()
        } else {
            0L
        }

        _callState.update { current ->
            current.copy(
                uiState = mapped,
                phoneNumber = number,
                contactName = contactName ?: call.details?.callerDisplayName?.takeIf { it.isNotBlank() },
                photoUri = photoUri,
                connectTimeMillis = connectTime,
                isHolding = mapped == CallUiState.HOLDING,
                hasSecondaryCall = secondaryCall != null
            )
        }
    }

    fun updateCallerInfo(contactName: String?, photoUri: String?) {
        _callState.update { current ->
            current.copy(
                contactName = contactName ?: current.contactName,
                photoUri = photoUri ?: current.photoUri
            )
        }
    }

    fun onCallStateChanged(call: Call, state: Int, recorderManager: CallRecorderManager?, autoRecordEnabled: Boolean) {
        if (call !== primaryCall) return

        val mapped = mapState(state)
        val connectTime = when {
            mapped == CallUiState.ACTIVE && _callState.value.connectTimeMillis == 0L -> {
                call.details?.connectTimeMillis?.takeIf { it > 0L } ?: System.currentTimeMillis()
            }
            mapped == CallUiState.IDLE || mapped == CallUiState.DISCONNECTED -> 0L
            else -> _callState.value.connectTimeMillis
        }

        _callState.update {
            it.copy(
                uiState = mapped,
                connectTimeMillis = connectTime,
                isHolding = mapped == CallUiState.HOLDING
            )
        }

        if (mapped == CallUiState.ACTIVE && autoRecordEnabled && !autoRecordAttemptedForCurrentCall && recorderManager != null) {
            autoRecordAttemptedForCurrentCall = true
            toggleRecording(recorderManager)
        }

        if (mapped == CallUiState.DISCONNECTED || mapped == CallUiState.DISCONNECTING) {
            if (recorderManager?.isRecording == true) {
                recorderManager.stopRecording()
                _callState.update { it.copy(isRecording = false) }
            }
        }
    }

    fun unregisterCall(call: Call, recorderManager: CallRecorderManager?) {
        if (call === secondaryCall) {
            secondaryCall = null
            _callState.update { it.copy(hasSecondaryCall = false) }
            return
        }

        if (call === primaryCall) {
            if (recorderManager?.isRecording == true) {
                recorderManager.stopRecording()
            }
            primaryCall = secondaryCall
            secondaryCall = null
            autoRecordAttemptedForCurrentCall = false

            val next = primaryCall
            if (next != null) {
                val number = next.details?.handle?.schemeSpecificPart.orEmpty()
                _callState.update {
                    it.copy(
                        uiState = mapState(next.state),
                        phoneNumber = number,
                        contactName = next.details?.callerDisplayName,
                        isRecording = false,
                        hasSecondaryCall = false
                    )
                }
            } else {
                _callState.value = ActiveCallState(uiState = CallUiState.IDLE)
            }
        }
    }

    fun onAudioStateChanged(audioState: CallAudioState) {
        _callState.update {
            it.copy(
                isMuted = audioState.isMuted,
                audioRoute = audioState.route,
                supportedAudioRoutes = audioState.supportedRouteMask
            )
        }
    }

    fun answer() {
        primaryCall?.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun reject(withMessage: String? = null) {
        val call = primaryCall ?: return
        if (withMessage != null) {
            call.reject(true, withMessage)
        } else {
            call.reject(false, null)
        }
    }

    fun disconnect() {
        primaryCall?.disconnect()
    }

    fun toggleMute() {
        val next = !_callState.value.isMuted
        inCallService?.setMuted(next)
        _callState.update { it.copy(isMuted = next) }
    }

    fun setAudioRoute(route: Int) {
        inCallService?.setAudioRoute(route)
        _callState.update { it.copy(audioRoute = route) }
    }

    fun toggleSpeaker() {
        val nextRoute = if (_callState.value.isSpeakerOn) {
            CallAudioState.ROUTE_EARPIECE
        } else {
            CallAudioState.ROUTE_SPEAKER
        }
        setAudioRoute(nextRoute)
    }

    fun toggleHold() {
        val call = primaryCall ?: return
        if (_callState.value.isHolding) {
            call.unhold()
        } else {
            call.hold()
        }
    }

    fun playDtmfTone(digit: Char) {
        val call = primaryCall ?: return
        call.playDtmfTone(digit)
        call.stopDtmfTone()
    }

    fun toggleRecording(recorderManager: CallRecorderManager) {
        if (recorderManager.isRecording) {
            val saved = recorderManager.stopRecording()
            _callState.update {
                it.copy(
                    isRecording = false,
                    recordingNotice = if (saved != null) "Recording saved" else null
                )
            }
        } else {
            val label = _callState.value.displayTitle
            when (val outcome = recorderManager.startRecording(label)) {
                is RecordingOutcome.Started -> {
                    _callState.update {
                        it.copy(
                            isRecording = true,
                            recordingNotice = if (outcome.isMicFallback) {
                                "Recording microphone audio (Android OS restricts direct line capture)"
                            } else {
                                "Call recording started"
                            }
                        )
                    }
                }
                is RecordingOutcome.PermissionDenied -> {
                    _callState.update {
                        it.copy(
                            isRecording = false,
                            recordingNotice = "Microphone permission is required to record calls"
                        )
                    }
                }
                is RecordingOutcome.Failed -> {
                    _callState.update {
                        it.copy(
                            isRecording = false,
                            recordingNotice = "Recording unavailable on this device: ${outcome.reason}"
                        )
                    }
                }
            }
        }
    }

    fun clearRecordingNotice() {
        _callState.update { it.copy(recordingNotice = null) }
    }

    private fun mapState(state: Int): CallUiState = when (state) {
        Call.STATE_RINGING -> CallUiState.RINGING
        Call.STATE_DIALING, Call.STATE_SELECT_PHONE_ACCOUNT -> CallUiState.DIALING
        Call.STATE_CONNECTING -> CallUiState.CONNECTING
        Call.STATE_ACTIVE -> CallUiState.ACTIVE
        Call.STATE_HOLDING -> CallUiState.HOLDING
        Call.STATE_DISCONNECTING -> CallUiState.DISCONNECTING
        Call.STATE_DISCONNECTED -> CallUiState.DISCONNECTED
        else -> CallUiState.IDLE
    }
}
