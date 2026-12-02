package com.example.softphone

import android.content.Context
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.linphone.core.Account
import org.linphone.core.AudioDevice
import org.linphone.core.Call
import org.linphone.core.Core
import org.linphone.core.CoreListenerStub
import org.linphone.core.Factory
import org.linphone.core.MediaEncryption
import org.linphone.core.Reason
import org.linphone.core.RegistrationState
import org.linphone.core.TransportType

/** UI snapshot of the call that is on screen. */
data class CallUi(
    val name: String,
    val number: String,
    val sipUri: String,
    val state: Call.State,
    val incoming: Boolean,
    val durationSec: Int,
    val muted: Boolean,
    val speaker: Boolean,
    val onHold: Boolean,
    val codec: String,
    val quality: Float,
    val encrypted: Boolean,
    val otherCalls: Int,
)

data class Registration(val state: RegistrationState, val message: String)

/**
 * Singleton around the Linphone [Core]. All access happens on the main thread,
 * which is where the core is created and auto-iterated.
 */
object Sip {
    lateinit var core: Core
        private set
    lateinit var prefs: Prefs
        private set
    private lateinit var appContext: Context
    private val main = Handler(Looper.getMainLooper())

    private val _registration = MutableStateFlow(Registration(RegistrationState.None, "Not configured"))
    val registration: StateFlow<Registration> = _registration

    private val _call = MutableStateFlow<CallUi?>(null)
    val call: StateFlow<CallUi?> = _call

    /** Bumped whenever the call history changes. */
    private val _historyVersion = MutableStateFlow(0)
    val historyVersion: StateFlow<Int> = _historyVersion

    private val ticker = object : Runnable {
        override fun run() {
            refreshCall()
            if (core.callsNb > 0) main.postDelayed(this, 1000)
        }
    }

    fun init(context: Context) {
        appContext = context.applicationContext
        prefs = Prefs(appContext)
        val factory = Factory.instance()
        factory.setDebugMode(BuildConfig.DEBUG, "Softphone")
        core = factory.createCore(null, null, appContext)
        core.isEchoCancellationEnabled = true
        core.addListener(listener)
        core.start()

        core.defaultAccount?.let { acc ->
            _registration.value = Registration(acc.state ?: RegistrationState.None, "")
        }
        applyStun(prefs.stunServer)
        if (prefs.keepRunning) CallService.start(appContext)
    }

    // ---------------------------------------------------------------- account

    fun saveAccount(cfg: AccountConfig) {
        prefs.account = cfg
        core.clearAccounts()
        core.clearAllAuthInfo()
        if (!cfg.isComplete) {
            _registration.value = Registration(RegistrationState.None, "Not configured")
            return
        }
        val f = Factory.instance()
        val transport = when (cfg.transport) {
            Transport.UDP -> TransportType.Udp
            Transport.TCP -> TransportType.Tcp
            Transport.TLS -> TransportType.Tls
        }
        val auth = f.createAuthInfo(cfg.username, null, cfg.password, null, null, cfg.domain, null)
        val params = core.createAccountParams()
        val identity = f.createAddress("sip:${cfg.username}@${cfg.domain}")
        if (cfg.displayName.isNotBlank()) identity?.displayName = cfg.displayName
        params.identityAddress = identity

        val serverHost = cfg.proxy.ifBlank { cfg.domain }.removePrefix("sip:")
        val server = f.createAddress("sip:$serverHost")
        server?.transport = transport
        params.serverAddress = server
        params.isRegisterEnabled = true

        val account = core.createAccount(params)
        core.addAuthInfo(auth)
        core.addAccount(account)
        core.defaultAccount = account
        _registration.value = Registration(RegistrationState.Progress, "Registering…")
    }

    fun refreshRegistration() {
        core.refreshRegisters()
    }

    fun applyStun(server: String) {
        prefs.stunServer = server
        val nat = core.natPolicy ?: core.createNatPolicy()
        if (server.isBlank()) {
            nat.isStunEnabled = false
            nat.isIceEnabled = false
        } else {
            nat.stunServer = server
            nat.isStunEnabled = true
            nat.isIceEnabled = true
        }
        core.natPolicy = nat
    }

    var srtpPreferred: Boolean
        get() = core.mediaEncryption == MediaEncryption.SRTP
        set(v) {
            core.mediaEncryption = if (v) MediaEncryption.SRTP else MediaEncryption.None
            core.isMediaEncryptionMandatory = false
        }

    // ------------------------------------------------------------------ calls

    /** Turns "1002", "+15550100" or "alice@host" into a full SIP URI. */
    fun toSipUri(input: String): String? {
        val raw = input.trim().replace(" ", "")
        if (raw.isEmpty()) return null
        if (raw.startsWith("sip:") || raw.startsWith("sips:")) return raw
        if (raw.contains("@")) return "sip:$raw"
        val domain = prefs.account.domain.ifBlank { return null }
        return "sip:$raw@$domain"
    }

    /** Returns an error message, or null on success. */
    fun dial(number: String): String? {
        if (core.defaultAccount == null) return "Set up your SIP account in Settings first."
        val uri = toSipUri(number) ?: return "Enter a number."
        val address = Factory.instance().createAddress(uri) ?: return "That number isn't valid."
        // Put the current call on hold before placing another one.
        core.currentCall?.takeIf { it.state == Call.State.StreamsRunning }?.pause()
        val params = core.createCallParams(null) ?: return "Couldn't start the call."
        core.inviteAddressWithParams(address, params) ?: return "Couldn't start the call."
        return null
    }

    private fun shownCall(): Call? =
        core.calls.firstOrNull { it.state == Call.State.IncomingReceived || it.state == Call.State.IncomingEarlyMedia }
            ?: core.currentCall
            ?: core.calls.firstOrNull()

    fun answer() {
        val c = core.calls.firstOrNull {
            it.state == Call.State.IncomingReceived || it.state == Call.State.IncomingEarlyMedia
        } ?: return
        core.currentCall?.takeIf { it != c }?.pause()
        c.accept()
    }

    fun decline() {
        core.calls.firstOrNull {
            it.state == Call.State.IncomingReceived || it.state == Call.State.IncomingEarlyMedia
        }?.decline(Reason.Declined)
    }

    fun hangUp() {
        (core.currentCall ?: shownCall())?.terminate()
    }

    fun toggleMute() {
        core.isMicEnabled = !core.isMicEnabled
        refreshCall()
    }

    fun toggleSpeaker() {
        val call = core.currentCall ?: return
        val onSpeaker = call.outputAudioDevice?.type == AudioDevice.Type.Speaker
        val wanted = if (onSpeaker) AudioDevice.Type.Earpiece else AudioDevice.Type.Speaker
        core.audioDevices.firstOrNull { it.type == wanted }?.let { call.outputAudioDevice = it }
        refreshCall()
    }

    fun toggleHold() {
        val call = shownCall() ?: return
        if (call.state == Call.State.Paused) call.resume() else call.pause()
    }

    fun sendDtmf(digit: Char) {
        core.currentCall?.sendDtmf(digit)
    }

    fun transfer(number: String): String? {
        val call = shownCall() ?: return "No call to transfer."
        val uri = toSipUri(number) ?: return "Enter a number."
        val address = Factory.instance().createAddress(uri) ?: return "That number isn't valid."
        return if (call.transferTo(address) == 0) null else "Transfer failed."
    }

    private fun refreshCall() {
        val c = shownCall()
        if (c == null) {
            _call.value = null
            return
        }
        val remote = c.remoteAddress
        val state = c.state ?: Call.State.Idle
        _call.value = CallUi(
            name = remote.displayName?.takeIf { it.isNotBlank() } ?: remote.username ?: "Unknown",
            number = remote.username ?: "",
            sipUri = remote.asStringUriOnly(),
            state = state,
            incoming = c.dir == Call.Dir.Incoming,
            durationSec = c.duration,
            muted = !core.isMicEnabled,
            speaker = c.outputAudioDevice?.type == AudioDevice.Type.Speaker,
            onHold = state == Call.State.Paused || state == Call.State.Pausing,
            codec = c.currentParams.usedAudioPayloadType?.mimeType ?: "",
            quality = c.currentQuality,
            encrypted = c.currentParams.mediaEncryption != MediaEncryption.None,
            otherCalls = core.callsNb - 1,
        )
    }

    // --------------------------------------------------------------- listener

    private val listener = object : CoreListenerStub() {
        override fun onAccountRegistrationStateChanged(
            core: Core, account: Account, state: RegistrationState?, message: String
        ) {
            if (account != core.defaultAccount) return
            _registration.value = Registration(state ?: RegistrationState.None, message)
        }

        override fun onCallStateChanged(core: Core, call: Call, state: Call.State?, message: String) {
            when (state) {
                Call.State.IncomingReceived -> {
                    if (prefs.doNotDisturb) {
                        call.decline(Reason.Busy)
                        return
                    }
                    Notifications.showIncoming(appContext, call)
                }
                Call.State.OutgoingInit, Call.State.Connected, Call.State.StreamsRunning -> {
                    Notifications.cancelIncoming(appContext)
                    CallService.start(appContext)
                }
                Call.State.End, Call.State.Error, Call.State.Released -> {
                    Notifications.cancelIncoming(appContext)
                    _historyVersion.value++
                    if (core.callsNb == 0) {
                        core.isMicEnabled = true
                        if (!prefs.keepRunning) CallService.stop(appContext)
                    }
                }
                else -> Unit
            }
            refreshCall()
            main.removeCallbacks(ticker)
            if (core.callsNb > 0) main.post(ticker)
        }
    }
}
