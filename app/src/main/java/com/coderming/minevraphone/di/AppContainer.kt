package com.coderming.minevraphone.di

import android.content.Context
import com.coderming.minevraphone.data.repository.BlockedNumbersRepository
import com.coderming.minevraphone.data.repository.CallLogRepository
import com.coderming.minevraphone.data.repository.ContactsRepository
import com.coderming.minevraphone.data.repository.SettingsRepository
import com.coderming.minevraphone.data.repository.SimRepository
import com.coderming.minevraphone.data.updater.AppUpdateManager
import com.coderming.minevraphone.telecom.CallNotificationManager
import com.coderming.minevraphone.telecom.CallRecorderManager
import com.coderming.minevraphone.telecom.DialerHelper

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val callLogRepository = CallLogRepository(appContext)
    val contactsRepository = ContactsRepository(appContext)
    val blockedNumbersRepository = BlockedNumbersRepository(appContext)
    val settingsRepository = SettingsRepository(appContext)
    val simRepository = SimRepository(appContext)
    val dialerHelper = DialerHelper(appContext)
    val callRecorderManager = CallRecorderManager(appContext)
    val callNotificationManager = CallNotificationManager(appContext)
    val appUpdateManager = AppUpdateManager(appContext)
}
