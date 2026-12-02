package com.example.softphone

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_DECLINE -> Sip.decline()
            ACTION_HANGUP -> Sip.hangUp()
        }
    }

    companion object {
        const val ACTION_DECLINE = "com.example.softphone.DECLINE"
        const val ACTION_HANGUP = "com.example.softphone.HANGUP"
    }
}
