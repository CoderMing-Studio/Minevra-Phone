package com.coderming.minevraphone.telecom

import android.content.Intent
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import com.coderming.minevraphone.MinevraPhoneApp
import com.coderming.minevraphone.R
import com.coderming.minevraphone.incall.InCallActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class MinevraInCallService : InCallService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val callCallbacks = HashMap<Call, Call.Callback>()

    private val appContainer
        get() = (application as MinevraPhoneApp).container

    override fun onCreate() {
        super.onCreate()
        CallManager.attachService(this)
    }

    override fun onDestroy() {
        CallManager.detachService(this)
        appContainer.callNotificationManager.cancelCallNotification()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)

        val number = call.details?.handle?.schemeSpecificPart.orEmpty()
        CallManager.registerCall(call, contactName = null, photoUri = null)

        val callback = object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) {
                val autoRecord = appContainer.settingsRepository.settings.value.autoRecordEnabled
                CallManager.onCallStateChanged(call, state, appContainer.callRecorderManager, autoRecord)
                updateNotificationForState(state)
            }
        }
        callCallbacks[call] = callback
        call.registerCallback(callback)

        // Resolve contact info asynchronously
        serviceScope.launch {
            val contact = appContainer.contactsRepository.findContactByNumber(number)
            if (contact != null) {
                CallManager.updateCallerInfo(contact.displayName, contact.photoUri)
                updateNotificationForState(call.state)
            }
        }

        updateNotificationForState(call.state)
        launchInCallUi()
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        callCallbacks.remove(call)?.let { call.unregisterCallback(it) }
        CallManager.unregisterCall(call, appContainer.callRecorderManager)
        if (CallManager.callState.value.uiState == CallUiState.IDLE) {
            appContainer.callNotificationManager.cancelCallNotification()
        }
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        CallManager.onAudioStateChanged(audioState)
    }

    private fun updateNotificationForState(state: Int) {
        val current = CallManager.callState.value
        val title = current.displayTitle
        when (state) {
            Call.STATE_RINGING -> {
                appContainer.callNotificationManager.showIncomingCallNotification(title, current.phoneNumber)
            }
            Call.STATE_DIALING, Call.STATE_CONNECTING -> {
                appContainer.callNotificationManager.showOngoingCallNotification(
                    title,
                    getString(R.string.call_state_calling)
                )
            }
            Call.STATE_ACTIVE -> {
                appContainer.callNotificationManager.showOngoingCallNotification(
                    title,
                    getString(R.string.channel_ongoing_name)
                )
            }
            Call.STATE_HOLDING -> {
                appContainer.callNotificationManager.showOngoingCallNotification(
                    title,
                    getString(R.string.call_state_holding)
                )
            }
            Call.STATE_DISCONNECTED -> {
                appContainer.callNotificationManager.cancelCallNotification()
            }
        }
    }

    private fun launchInCallUi() {
        val intent = Intent(this, InCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { startActivity(intent) }
    }
}
