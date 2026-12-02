package com.example.softphone

import android.app.Application

class SoftphoneApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
        Sip.init(this)
    }
}
