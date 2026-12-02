package com.example.softphone.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.softphone.AccountConfig
import com.example.softphone.BuildConfig
import com.example.softphone.CallService
import com.example.softphone.Sip
import com.example.softphone.Transport

@Composable
private fun SectionTitle(text: String) {
    Text(
        text.uppercase(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp,
        color = Muted, modifier = Modifier.padding(top = 20.dp, bottom = 4.dp),
    )
}

@Composable
private fun ToggleRow(label: String, sub: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 15.sp, color = Ink)
            if (sub != null) Text(sub, fontSize = 12.sp, color = Muted)
        }
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Ink, checkedThumbColor = Color.White),
        )
    }
    HorizontalDivider(color = Color(0xFFEEEEEE))
}

@Composable
private fun Field(label: String, value: String, sub: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 15.sp, color = Ink)
            Text(value.ifBlank { sub ?: "Not set" }, fontSize = 12.sp, color = Muted)
        }
    }
    HorizontalDivider(color = Color(0xFFEEEEEE))
}

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val prefs = Sip.prefs
    val reg by Sip.registration.collectAsStateWithLifecycle()
    var account by remember { mutableStateOf(prefs.account) }
    var editing by remember { mutableStateOf(!account.isComplete) }
    var dnd by remember { mutableStateOf(prefs.doNotDisturb) }
    var keep by remember { mutableStateOf(prefs.keepRunning) }
    var echo by remember { mutableStateOf(Sip.core.isEchoCancellationEnabled) }
    var srtp by remember { mutableStateOf(Sip.srtpPreferred) }
    var codecsOpen by remember { mutableStateOf(false) }
    var codecTick by remember { mutableStateOf(0) }
    var textEdit by remember { mutableStateOf<String?>(null) } // "voicemail" | "stun"

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Text(
            "Settings", fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = Ink,
            modifier = Modifier.padding(top = 20.dp, bottom = 12.dp),
        )

        // Account card
        Surface(shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Line), color = Color.White) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("SIP ACCOUNT", fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp, color = Muted, modifier = Modifier.weight(1f))
                    val (label, color) = reg.state.label()
                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = color)
                }
                if (account.isComplete) {
                    Text("${account.username}@${account.domain}", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Ink)
                    Text(
                        "Transport ${account.transport}" + if (account.proxy.isNotBlank()) " · proxy ${account.proxy}" else "",
                        fontSize = 13.sp, color = Muted,
                    )
                    if (reg.message.isNotBlank() && reg.state.name == "Failed") {
                        Text(reg.message, fontSize = 13.sp, color = Bad)
                    }
                } else {
                    Text("Add your SIP account from your VoIP provider or PBX to make calls.", fontSize = 14.sp, color = Muted)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { editing = true }, modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Ink),
                    ) { Text(if (account.isComplete) "Edit account" else "Add account") }
                    if (account.isComplete) {
                        PillButton("Re-register", { Sip.refreshRegistration() }, Modifier.weight(1f))
                    }
                }
            }
        }

        SectionTitle("Calls")
        ToggleRow("Do not disturb", "Reject incoming calls as busy", dnd) { dnd = it; prefs.doNotDisturb = it }
        ToggleRow("Keep running in background", "Stay registered so calls can reach you", keep) {
            keep = it; prefs.keepRunning = it
            if (it) CallService.start(context) else if (Sip.core.callsNb == 0) CallService.stop(context)
        }
        Field("Voicemail number", prefs.voicemailNumber) { textEdit = "voicemail" }

        SectionTitle("Audio")
        ToggleRow("Echo cancellation", null, echo) { echo = it; Sip.core.isEchoCancellationEnabled = it }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { codecsOpen = !codecsOpen },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Audio codecs", fontSize = 15.sp, color = Ink)
                val enabled = remember(codecTick) {
                    Sip.core.audioPayloadTypes.filter { it.enabled() }.joinToString(", ") { it.mimeType }
                }
                Text(enabled.ifBlank { "None enabled" }, fontSize = 12.sp, color = Muted)
            }
            Icon(if (codecsOpen) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = Muted)
        }
        if (codecsOpen) {
            Sip.core.audioPayloadTypes.forEach { pt ->
                var on by remember(pt.mimeType, pt.clockRate) { mutableStateOf(pt.enabled()) }
                Row(
                    Modifier.fillMaxWidth().padding(start = 12.dp).heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${pt.mimeType} · ${pt.clockRate / 1000} kHz", fontSize = 14.sp, color = Ink, modifier = Modifier.weight(1f))
                    Switch(
                        checked = on,
                        onCheckedChange = { pt.enable(it); on = it; codecTick++ },
                        colors = SwitchDefaults.colors(checkedTrackColor = Ink, checkedThumbColor = Color.White),
                    )
                }
            }
        }
        HorizontalDivider(color = Color(0xFFEEEEEE))

        SectionTitle("Network & security")
        ToggleRow("Encrypt media (SRTP)", "Used when the other side supports it", srtp) { srtp = it; Sip.srtpPreferred = it }
        Field("STUN server", prefs.stunServer, "Off · e.g. stun.l.google.com:19302") { textEdit = "stun" }

        SectionTitle("About")
        Text("Softphone ${BuildConfig.VERSION_NAME}", fontSize = 14.sp, color = Ink)
        Text("SIP engine: Linphone SDK (GPLv3)", fontSize = 12.sp, color = Muted)
        Spacer(Modifier.height(32.dp))
    }

    if (editing) {
        AccountDialog(
            initial = account,
            onDismiss = { editing = false },
            onSave = { Sip.saveAccount(it); account = it; editing = false },
        )
    }

    textEdit?.let { which ->
        var value by remember { mutableStateOf(if (which == "stun") prefs.stunServer else prefs.voicemailNumber) }
        AlertDialog(
            onDismissRequest = { textEdit = null },
            title = { Text(if (which == "stun") "STUN server" else "Voicemail number") },
            text = {
                OutlinedTextField(
                    value = value, onValueChange = { value = it }, singleLine = true,
                    placeholder = { Text(if (which == "stun") "stun.example.com:3478" else "*97") },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (which == "stun") Sip.applyStun(value.trim()) else prefs.voicemailNumber = value.trim()
                    textEdit = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { textEdit = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun AccountDialog(initial: AccountConfig, onDismiss: () -> Unit, onSave: (AccountConfig) -> Unit) {
    var cfg by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("SIP account") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(cfg.username, { cfg = cfg.copy(username = it.trim()) },
                    label = { Text("Username / extension") }, singleLine = true)
                OutlinedTextField(cfg.password, { cfg = cfg.copy(password = it) },
                    label = { Text("Password") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                OutlinedTextField(cfg.domain, { cfg = cfg.copy(domain = it.trim()) },
                    label = { Text("Domain / server") }, singleLine = true,
                    placeholder = { Text("sip.example.com") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
                OutlinedTextField(cfg.displayName, { cfg = cfg.copy(displayName = it) },
                    label = { Text("Display name (optional)") }, singleLine = true)
                OutlinedTextField(cfg.proxy, { cfg = cfg.copy(proxy = it.trim()) },
                    label = { Text("Outbound proxy (optional)") }, singleLine = true,
                    placeholder = { Text("proxy.example.com:5060") })
                Text("Transport", fontSize = 13.sp, color = Muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Transport.entries.forEach { t ->
                        FilterChip(selected = cfg.transport == t, onClick = { cfg = cfg.copy(transport = t) },
                            label = { Text(t.name) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(cfg) }, enabled = cfg.isComplete) { Text("Save & register") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
