package com.example.softphone.ui

import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.softphone.Sip
import org.linphone.core.Call

private data class HistoryItem(
    val name: String,
    val dialString: String,
    val kind: String,
    val missed: Boolean,
    val whenMs: Long,
)

@Composable
fun RecentsScreen(onDial: (String) -> String?, onEdit: (String) -> Unit) {
    val version by Sip.historyVersion.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf(0) } // 0 all, 1 missed, 2 incoming, 3 outgoing
    var error by remember { mutableStateOf<String?>(null) }

    val items = remember(version) {
        Sip.core.callLogs.map { log ->
            val a = log.remoteAddress
            val missed = log.dir == Call.Dir.Incoming && log.status == Call.Status.Missed
            HistoryItem(
                name = a.displayName?.takeIf { it.isNotBlank() } ?: a.username ?: a.asStringUriOnly(),
                dialString = a.asStringUriOnly(),
                kind = when {
                    missed -> "Missed"
                    log.dir == Call.Dir.Incoming -> "Incoming"
                    else -> "Outgoing"
                },
                missed = missed,
                whenMs = log.startDate * 1000,
            )
        }.sortedByDescending { it.whenMs }
    }
    val shown = items.filter {
        when (filter) {
            1 -> it.missed
            2 -> it.kind == "Incoming"
            3 -> it.kind == "Outgoing"
            else -> true
        }
    }

    Column(Modifier.fillMaxSize()) {
        Text(
            "Recents", fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = Ink,
            modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 12.dp),
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("All", "Missed", "Incoming", "Outgoing").forEachIndexed { i, label ->
                FilterChip(
                    selected = filter == i, onClick = { filter = i }, label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Ink, selectedLabelColor = Color.White,
                    ),
                )
            }
        }
        error?.let { Text(it, color = Bad, fontSize = 13.sp, modifier = Modifier.padding(20.dp, 8.dp)) }

        if (shown.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No calls yet", color = Muted)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(shown) { item ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onEdit(item.dialString) }
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Avatar(44.dp)
                        Column(Modifier.weight(1f)) {
                            Text(
                                item.name, fontSize = 15.sp, maxLines = 1,
                                fontWeight = if (item.missed) FontWeight.Bold else FontWeight.Medium,
                                color = if (item.missed) Bad else Ink,
                            )
                            Text(
                                "${item.kind} · ${DateUtils.getRelativeTimeSpanString(item.whenMs)}",
                                fontSize = 13.sp, color = Muted,
                            )
                        }
                        OutlinedIconButton(
                            onClick = { error = onDial(item.dialString) },
                            border = BorderStroke(1.dp, Line),
                        ) { Icon(Icons.Filled.Call, contentDescription = "Call back ${item.name}", tint = Ink) }
                    }
                    HorizontalDivider(color = Color(0xFFEEEEEE))
                }
            }
        }
    }
}
