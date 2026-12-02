package com.example.softphone

import android.content.Context
import android.content.SharedPreferences

enum class Transport { UDP, TCP, TLS }

data class AccountConfig(
    val username: String = "",
    val password: String = "",
    val domain: String = "",
    val displayName: String = "",
    val transport: Transport = Transport.UDP,
    val proxy: String = "",
) {
    val isComplete get() = username.isNotBlank() && domain.isNotBlank()
}

/** Small wrapper around SharedPreferences for app-level settings. */
class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.getSharedPreferences("softphone", Context.MODE_PRIVATE)

    var account: AccountConfig
        get() = AccountConfig(
            username = sp.getString("username", "") ?: "",
            password = sp.getString("password", "") ?: "",
            domain = sp.getString("domain", "") ?: "",
            displayName = sp.getString("displayName", "") ?: "",
            transport = runCatching { Transport.valueOf(sp.getString("transport", "UDP")!!) }
                .getOrDefault(Transport.UDP),
            proxy = sp.getString("proxy", "") ?: "",
        )
        set(v) = sp.edit()
            .putString("username", v.username)
            .putString("password", v.password)
            .putString("domain", v.domain)
            .putString("displayName", v.displayName)
            .putString("transport", v.transport.name)
            .putString("proxy", v.proxy)
            .apply()

    var doNotDisturb: Boolean
        get() = sp.getBoolean("dnd", false)
        set(v) = sp.edit().putBoolean("dnd", v).apply()

    var keepRunning: Boolean
        get() = sp.getBoolean("keepRunning", false)
        set(v) = sp.edit().putBoolean("keepRunning", v).apply()

    var voicemailNumber: String
        get() = sp.getString("voicemail", "") ?: ""
        set(v) = sp.edit().putString("voicemail", v).apply()

    var stunServer: String
        get() = sp.getString("stun", "") ?: ""
        set(v) = sp.edit().putString("stun", v).apply()
}
