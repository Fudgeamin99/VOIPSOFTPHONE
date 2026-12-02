package com.example.softphone

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.softphone.ui.ActiveCallScreen
import com.example.softphone.ui.ContactsScreen
import com.example.softphone.ui.DialerScreen
import com.example.softphone.ui.IncomingCallScreen
import com.example.softphone.ui.Ink
import com.example.softphone.ui.Line
import com.example.softphone.ui.Muted
import com.example.softphone.ui.RecentsScreen
import com.example.softphone.ui.SettingsScreen
import com.example.softphone.ui.SoftphoneTheme
import org.linphone.core.Call

class MainActivity : ComponentActivity() {

    private val askPermissions =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val needed = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33) needed += Manifest.permission.POST_NOTIFICATIONS
        if (Build.VERSION.SDK_INT >= 31) needed += Manifest.permission.BLUETOOTH_CONNECT
        askPermissions.launch(needed.toTypedArray())
        handleIntent(intent)

        setContent { SoftphoneTheme { AppRoot() } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_ANSWER, false) == true) {
            Sip.answer()
            intent.removeExtra(EXTRA_ANSWER)
        }
    }

    companion object {
        const val EXTRA_ANSWER = "answer"
    }
}

private enum class Tab(val label: String, val icon: ImageVector) {
    Keypad("Keypad", Icons.Filled.Dialpad),
    Recents("Recents", Icons.Filled.History),
    Contacts("Contacts", Icons.Filled.Contacts),
    Settings("Settings", Icons.Filled.Settings),
}

@Composable
private fun AppRoot() {
    val call by Sip.call.collectAsStateWithLifecycle()
    // First launch with no account goes straight to Settings.
    var tab by rememberSaveable { mutableIntStateOf(if (Sip.prefs.account.isComplete) 0 else 3) }
    var browsingDuringCall by remember { mutableStateOf(false) }
    var prefill by remember { mutableStateOf("") }

    LaunchedEffect(call == null) { if (call == null) browsingDuringCall = false }

    val c = call
    val ringing = c != null && c.incoming &&
        (c.state == Call.State.IncomingReceived || c.state == Call.State.IncomingEarlyMedia)

    if (c != null && (ringing || !browsingDuringCall)) {
        if (ringing) IncomingCallScreen(c)
        else ActiveCallScreen(c, onAddCall = { browsingDuringCall = true; tab = 0 })
        return
    }

    val dialFrom: (String) -> Unit = { number -> prefill = number; tab = 0 }

    Scaffold(
        containerColor = Color.White,
        bottomBar = {
            NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                Tab.entries.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(t.icon, contentDescription = null) },
                        label = { Text(t.label, fontWeight = if (tab == i) FontWeight.SemiBold else FontWeight.Normal) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Ink, selectedTextColor = Ink,
                            indicatorColor = Line, unselectedIconColor = Muted, unselectedTextColor = Muted,
                        ),
                    )
                }
            }
        },
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            AnimatedVisibility(visible = c != null) {
                Text(
                    "Call in progress · tap to return",
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Ink)
                        .clickable { browsingDuringCall = false }
                        .padding(14.dp),
                )
            }
            when (Tab.entries[tab]) {
                Tab.Keypad -> DialerScreen(
                    prefill = prefill,
                    onPrefillUsed = { prefill = "" },
                    onOpenSettings = { tab = 3 },
                )
                Tab.Recents -> RecentsScreen(onDial = { Sip.dial(it) }, onEdit = dialFrom)
                Tab.Contacts -> ContactsScreen(onDial = { Sip.dial(it) })
                Tab.Settings -> SettingsScreen()
            }
        }
    }
}
