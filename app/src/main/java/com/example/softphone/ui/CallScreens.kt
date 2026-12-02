package com.example.softphone.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMissedOutgoing
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.softphone.CallUi
import com.example.softphone.Sip
import org.linphone.core.Call

@Composable
private fun RoundAction(label: String, filled: Boolean, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (filled) {
            FilledIconButton(
                onClick = onClick,
                modifier = Modifier.size(76.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Ink),
            ) { icon() }
        } else {
            OutlinedIconButton(
                onClick = onClick,
                modifier = Modifier.size(76.dp),
                shape = CircleShape,
                border = androidx.compose.foundation.BorderStroke(2.dp, Ink),
            ) { icon() }
        }
        Spacer(Modifier.height(10.dp))
        Text(label, fontSize = 14.sp, color = Ink)
    }
}

@Composable
fun IncomingCallScreen(call: CallUi) {
    Column(
        Modifier.fillMaxSize().background(Color(0xFFF2F2F2)).systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Chip("Incoming call")
        Spacer(Modifier.height(48.dp))
        Avatar(128.dp)
        Spacer(Modifier.height(24.dp))
        Text(call.name, fontSize = 28.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        if (call.number.isNotBlank() && call.number != call.name) {
            Spacer(Modifier.height(6.dp))
            Text(call.number, fontSize = 16.sp, color = Muted)
        }
        Spacer(Modifier.height(4.dp))
        Text(call.sipUri, fontSize = 13.sp, color = Muted)
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            RoundAction("Decline", filled = false, onClick = { Sip.decline() }) {
                Icon(Icons.Filled.CallEnd, contentDescription = null, tint = Ink, modifier = Modifier.size(30.dp))
            }
            RoundAction("Answer", filled = true, onClick = { Sip.answer() }) {
                Icon(Icons.Filled.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
        }
    }
}

private fun statusText(c: CallUi): String = when (c.state) {
    Call.State.OutgoingInit, Call.State.OutgoingProgress -> "Calling…"
    Call.State.OutgoingRinging, Call.State.OutgoingEarlyMedia -> "Ringing…"
    Call.State.Paused, Call.State.Pausing -> "On hold · ${formatDuration(c.durationSec)}"
    Call.State.PausedByRemote -> "Held by other party"
    Call.State.End, Call.State.Released -> "Call ended"
    Call.State.Error -> "Call failed"
    else -> formatDuration(c.durationSec)
}

@Composable
fun ActiveCallScreen(call: CallUi, onAddCall: () -> Unit) {
    var showPad by remember { mutableStateOf(false) }
    var dtmf by remember { mutableStateOf("") }
    var showTransfer by remember { mutableStateOf(false) }
    val connected = call.state == Call.State.StreamsRunning || call.state == Call.State.Connected ||
        call.state == Call.State.Paused || call.state == Call.State.PausedByRemote

    Column(
        Modifier.fillMaxSize().background(Color.White).systemBarsPadding()
            .padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val info = buildList {
            if (call.codec.isNotBlank()) add(call.codec)
            add(if (call.encrypted) "Encrypted" else "Not encrypted")
        }.joinToString(" · ")
        Chip(info, dot = if (call.encrypted) Ok else Muted)

        if (showPad) {
            Spacer(Modifier.height(24.dp))
            Text(call.name, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Text(dtmf.ifEmpty { " " }, fontSize = 30.sp, color = Ink, modifier = Modifier.padding(vertical = 12.dp))
            Spacer(Modifier.weight(1f))
            KeyPad(onKey = { dtmf += it; Sip.sendDtmf(it) }, modifier = Modifier.padding(horizontal = 16.dp))
            TextButton(onClick = { showPad = false }, modifier = Modifier.padding(top = 8.dp)) {
                Text("Hide keypad", color = Ink)
            }
        } else {
            Spacer(Modifier.height(36.dp))
            Avatar(96.dp)
            Spacer(Modifier.height(20.dp))
            Text(call.name, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            if (call.number.isNotBlank() && call.number != call.name) {
                Text(call.number, fontSize = 15.sp, color = Muted, modifier = Modifier.padding(top = 4.dp))
            }
            Text(
                statusText(call), fontSize = 20.sp, fontWeight = FontWeight.Medium, color = Ink,
                modifier = Modifier.padding(top = 14.dp),
            )
            if (connected && call.quality > 0f) {
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Quality %.1f / 5".format(call.quality), dot = when {
                        call.quality >= 3.5f -> Ok
                        call.quality >= 2.5f -> Warn
                        else -> Bad
                    })
                    if (call.otherCalls > 0) Chip("+${call.otherCalls} on hold")
                }
            }
            Spacer(Modifier.weight(1f))

            Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    CallControl(Icons.Filled.MicOff, "Mute", call.muted, { Sip.toggleMute() })
                    CallControl(Icons.Filled.Dialpad, "Keypad", false, { showPad = true }, enabled = connected)
                    CallControl(Icons.AutoMirrored.Filled.VolumeUp, "Speaker", call.speaker, { Sip.toggleSpeaker() })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    CallControl(Icons.Filled.Pause, "Hold", call.onHold, { Sip.toggleHold() }, enabled = connected)
                    CallControl(Icons.Filled.Add, "Add call", false, onAddCall, enabled = connected)
                    CallControl(Icons.AutoMirrored.Filled.CallMissedOutgoing, "Transfer", false,
                        { showTransfer = true }, enabled = connected)
                }
            }
        }

        Spacer(Modifier.height(32.dp))
        FilledIconButton(
            onClick = { Sip.hangUp() },
            modifier = Modifier.size(76.dp),
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = Bad),
        ) { Icon(Icons.Filled.CallEnd, contentDescription = "End call", tint = Color.White, modifier = Modifier.size(30.dp)) }
    }

    if (showTransfer) {
        var target by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showTransfer = false },
            title = { Text("Transfer call") },
            text = {
                Column {
                    OutlinedTextField(
                        value = target, onValueChange = { target = it; err = null },
                        label = { Text("Number or SIP address") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    )
                    err?.let { Text(it, color = Bad, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp)) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    err = Sip.transfer(target)
                    if (err == null) showTransfer = false
                }) { Text("Transfer") }
            },
            dismissButton = { TextButton(onClick = { showTransfer = false }) { Text("Cancel") } },
        )
    }
}
