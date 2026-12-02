package com.example.softphone.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.linphone.core.RegistrationState

val Ink = Color(0xFF1F1F1F)
val Line = Color(0xFFD4D4D4)
val Soft = Color(0xFFF5F5F5)
val Muted = Color(0xFF6B6B6B)
val Ok = Color(0xFF3A7D44)
val Warn = Color(0xFFB4531A)
val Bad = Color(0xFFB3261E)

@Composable
fun SoftphoneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Ink, onPrimary = Color.White,
            secondary = Ink, background = Color.White, surface = Color.White,
            onSurface = Ink, onBackground = Ink, outline = Line,
            surfaceVariant = Soft, onSurfaceVariant = Muted,
        ),
        content = content,
    )
}

@Composable
fun Avatar(size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).background(Color(0xFFE5E5E5), CircleShape),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Filled.Person, null, tint = Color(0xFF8A8A8A), modifier = Modifier.size(size * 0.5f)) }
}

@Composable
fun Chip(text: String, modifier: Modifier = Modifier, dot: Color? = null) {
    Row(
        modifier
            .border(1.dp, Line, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot != null) {
            Box(Modifier.size(8.dp).background(dot, CircleShape))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, fontSize = 13.sp, color = Ink)
    }
}

fun RegistrationState.label(): Pair<String, Color> = when (this) {
    RegistrationState.Ok -> "Registered" to Ok
    RegistrationState.Progress, RegistrationState.Refreshing -> "Registering…" to Warn
    RegistrationState.Failed -> "Registration failed" to Bad
    RegistrationState.Cleared -> "Signed out" to Muted
    else -> "No account" to Muted
}

/** Round toggle used on the in-call screen. */
@Composable
fun CallControl(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit, enabled: Boolean = true) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Surface(
            shape = CircleShape,
            color = if (active) Ink else Soft,
            border = BorderStroke(1.dp, if (active) Ink else Line),
            modifier = Modifier.size(64.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = if (active) Color.White else if (enabled) Ink else Line)
            }
        }
        Text(label, fontSize = 13.sp, color = if (enabled) Ink else Muted)
    }
}

@Composable
fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick, modifier = modifier,
        border = BorderStroke(1.dp, Line), shape = RoundedCornerShape(50),
    ) { Text(text, color = Ink) }
}

fun formatDuration(sec: Int): String = "%02d:%02d".format(sec / 60, sec % 60).let {
    if (sec >= 3600) "%d:%02d:%02d".format(sec / 3600, (sec / 60) % 60, sec % 60) else it
}
