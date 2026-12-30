package com.coderming.minevraphone

import android.app.Application
import com.coderming.minevraphone.di.AppContainer

class MinevraPhoneApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.callNotificationManager.createChannels()
    }
}
