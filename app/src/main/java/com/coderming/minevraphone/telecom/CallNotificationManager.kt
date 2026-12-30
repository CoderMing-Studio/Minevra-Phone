package com.coderming.minevraphone.telecom

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.coderming.minevraphone.R
import com.coderming.minevraphone.incall.InCallActivity

class CallNotificationManager(private val context: Context) {

    private val notificationManager: NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun createChannels() {
        val incomingChannel = NotificationChannel(
            CHANNEL_INCOMING,
            context.getString(R.string.channel_incoming_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val ongoingChannel = NotificationChannel(
            CHANNEL_ONGOING,
            context.getString(R.string.channel_ongoing_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        notificationManager.createNotificationChannel(incomingChannel)
        notificationManager.createNotificationChannel(ongoingChannel)
    }

    fun showIncomingCallNotification(callerTitle: String, phoneNumber: String) {
        val fullScreenIntent = Intent(context, InCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            100,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val answerPending = actionPendingIntent(CallActionReceiver.ACTION_ANSWER, 101)
        val declinePending = actionPendingIntent(CallActionReceiver.ACTION_DECLINE, 102)

        val notification = NotificationCompat.Builder(context, CHANNEL_INCOMING)
            .setSmallIcon(android.R.drawable.sym_call_incoming)
            .setContentTitle(callerTitle)
            .setContentText(
                if (phoneNumber.isNotBlank() && phoneNumber != callerTitle) {
                    phoneNumber
                } else {
                    context.getString(R.string.call_state_ringing)
                }
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .addAction(android.R.drawable.ic_menu_call, context.getString(R.string.incoming_answer), answerPending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, context.getString(R.string.incoming_decline), declinePending)
            .build()

        runCatching { notificationManager.notify(NOTIFICATION_ID, notification) }
    }

    fun showOngoingCallNotification(callerTitle: String, statusText: String) {
        val openIntent = Intent(context, InCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            103,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val hangupPending = actionPendingIntent(CallActionReceiver.ACTION_HANGUP, 104)

        val notification = NotificationCompat.Builder(context, CHANNEL_ONGOING)
            .setSmallIcon(android.R.drawable.stat_sys_phone_call)
            .setContentTitle(callerTitle)
            .setContentText(statusText)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setUsesChronometer(true)
            .setContentIntent(contentPending)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, context.getString(R.string.incall_end_call), hangupPending)
            .build()

        runCatching { notificationManager.notify(NOTIFICATION_ID, notification) }
    }

    fun cancelCallNotification() {
        notificationManager.cancel(NOTIFICATION_ID)
    }

    private fun actionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, CallActionReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val CHANNEL_INCOMING = "minevra_incoming_calls"
        const val CHANNEL_ONGOING = "minevra_ongoing_calls"
        const val NOTIFICATION_ID = 4201
    }
}
