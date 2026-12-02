package com.example.softphone

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import org.linphone.core.Call

object Notifications {
    const val CHANNEL_INCOMING = "incoming_calls"
    const val CHANNEL_SERVICE = "service"
    const val ID_INCOMING = 1
    const val ID_SERVICE = 2

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_INCOMING, "Incoming calls", NotificationManager.IMPORTANCE_HIGH)
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_SERVICE, "Calls in progress", NotificationManager.IMPORTANCE_LOW)
        )
    }

    private fun openApp(context: Context, answer: Boolean = false): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(MainActivity.EXTRA_ANSWER, answer)
        return PendingIntent.getActivity(
            context, if (answer) 11 else 10, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showIncoming(context: Context, call: Call) {
        val remote = call.remoteAddress
        val name = remote.displayName?.takeIf { it.isNotBlank() } ?: remote.username ?: "Unknown"
        val decline = PendingIntent.getBroadcast(
            context, 20,
            Intent(context, CallActionReceiver::class.java).setAction(CallActionReceiver.ACTION_DECLINE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val caller = Person.Builder().setName(name).setImportant(true).build()
        val n = NotificationCompat.Builder(context, CHANNEL_INCOMING)
            .setSmallIcon(R.drawable.ic_call_notification)
            .setContentTitle(name)
            .setContentText("Incoming call")
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setFullScreenIntent(openApp(context), true)
            .setContentIntent(openApp(context))
            .setStyle(NotificationCompat.CallStyle.forIncomingCall(caller, decline, openApp(context, answer = true)))
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(ID_INCOMING, n) }
    }

    fun cancelIncoming(context: Context) {
        NotificationManagerCompat.from(context).cancel(ID_INCOMING)
    }

    fun service(context: Context, text: String) =
        NotificationCompat.Builder(context, CHANNEL_SERVICE)
            .setSmallIcon(R.drawable.ic_call_notification)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(openApp(context))
            .build()
}
