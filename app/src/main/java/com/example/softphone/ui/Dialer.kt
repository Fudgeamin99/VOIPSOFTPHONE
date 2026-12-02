package com.example.softphone.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Voicemail
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.softphone.Sip

private val keys = listOf(
    "1" to "", "2" to "ABC", "3" to "DEF",
    "4" to "GHI", "5" to "JKL", "6" to "MNO",
    "7" to "PQRS", "8" to "TUV", "9" to "WXYZ",
    "*" to "", "0" to "+", "#" to "",
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeyPad(onKey: (Char) -> Unit, onLongZero: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        keys.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                row.forEach { (digit, letters) ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .background(Soft, RoundedCornerShape(34.dp))
                            .border(1.dp, Line, RoundedCornerShape(34.dp))
                            .combinedClickable(
                                role = Role.Button,
                                onClick = { onKey(digit[0]) },
                                onLongClick = if (digit == "0" && onLongZero != null) onLongZero else null,
                            )
                            .semantics { contentDescription = digit },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(digit, fontSize = 26.sp, fontWeight = FontWeight.Medium, color = Ink)
                        Text(letters, fontSize = 10.sp, letterSpacing = 2.sp, color = Muted)
                    }
                }
            }
        }
    }
}

@Composable
fun DialerScreen(prefill: String, onPrefillUsed: () -> Unit, onOpenSettings: () -> Unit) {
    var number by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val reg by Sip.registration.collectAsStateWithLifecycle()
    val account = remember(reg) { Sip.prefs.account }

    LaunchedEffect(prefill) {
        if (prefill.isNotEmpty()) { number = prefill; onPrefillUsed() }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val (label, color) = reg.state.label()
            Chip(if (account.isComplete) "$label · ${account.username}" else label, dot = color)
            OutlinedIconButton(onClick = onOpenSettings, border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
                Icon(Icons.Filled.Person, contentDescription = "Account settings", tint = Ink)
            }
        }

        Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                number.ifEmpty { "Enter number" },
                fontSize = if (number.length > 14) 26.sp else 34.sp,
                fontWeight = FontWeight.Medium,
                color = if (number.isEmpty()) Line else Ink,
                maxLines = 1, overflow = TextOverflow.StartEllipsis, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                error ?: account.domain.ifBlank { "No SIP account yet" },
                fontSize = 13.sp, color = if (error != null) Bad else Muted,
            )
        }

        KeyPad(
            onKey = { number = (number + it).take(32); error = null },
            onLongZero = { number = (number + "+").take(32) },
            modifier = Modifier.padding(horizontal = 44.dp),
        )

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 44.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OutlinedIconButton(
                onClick = {
                    val vm = Sip.prefs.voicemailNumber
                    error = if (vm.isBlank()) "Set a voicemail number in Settings." else Sip.dial(vm)
                },
                border = androidx.compose.foundation.BorderStroke(1.dp, Line),
                modifier = Modifier.size(48.dp),
            ) { Icon(Icons.Filled.Voicemail, contentDescription = "Voicemail", tint = Ink) }

            FilledIconButton(
                onClick = { error = Sip.dial(number); if (error == null) number = "" },
                modifier = Modifier.size(72.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Ink),
            ) { Icon(Icons.Filled.Call, contentDescription = "Call", tint = Color.White, modifier = Modifier.size(30.dp)) }

            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                if (number.isNotEmpty()) {
                    IconButton(onClick = { number = number.dropLast(1) }) {
                        Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Delete digit", tint = Ink)
                    }
                }
            }
        }
    }
}
