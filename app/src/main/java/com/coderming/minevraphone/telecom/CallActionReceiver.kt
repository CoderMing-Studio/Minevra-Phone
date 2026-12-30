package com.coderming.minevraphone.telecom

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_ANSWER -> CallManager.answer()
            ACTION_DECLINE -> CallManager.reject()
            ACTION_HANGUP -> CallManager.disconnect()
        }
    }

    companion object {
        const val ACTION_ANSWER = "com.coderming.minevraphone.action.ANSWER"
        const val ACTION_DECLINE = "com.coderming.minevraphone.action.DECLINE"
        const val ACTION_HANGUP = "com.coderming.minevraphone.action.HANGUP"
    }
}
