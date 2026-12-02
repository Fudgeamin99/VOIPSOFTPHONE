package com.example.softphone.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PhoneContact(val name: String, val number: String, val starred: Boolean)

private fun loadContacts(context: Context): List<PhoneContact> {
    val projection = arrayOf(
        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
        ContactsContract.CommonDataKinds.Phone.NUMBER,
        ContactsContract.CommonDataKinds.Phone.STARRED,
    )
    val out = mutableListOf<PhoneContact>()
    context.contentResolver.query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI, projection, null, null,
        "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE NOCASE ASC",
    )?.use { c ->
        while (c.moveToNext()) {
            val number = c.getString(1)
            if (number.isNullOrBlank()) continue
            out += PhoneContact(name = c.getString(0) ?: number, number = number, starred = c.getInt(2) == 1)
        }
    }
    return out.distinctBy { it.name to it.number.filter(Char::isDigit) }
}

@Composable
fun ContactsScreen(onDial: (String) -> String?) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    var contacts by remember { mutableStateOf<List<PhoneContact>>(emptyList()) }
    var query by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(granted) {
        if (granted) contacts = withContext(Dispatchers.IO) { loadContacts(context) }
        else askPermission.launch(Manifest.permission.READ_CONTACTS)
    }

    val filtered = contacts.filter {
        query.isBlank() || it.name.contains(query, ignoreCase = true) || it.number.contains(query)
    }
    val favourites = contacts.filter { it.starred }.distinctBy { it.name }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Text(
                "Contacts", fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = Ink,
                modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 12.dp),
            )
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                placeholder = { Text("Search name or number") },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = Muted) },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color(0xFFF2F2F2), focusedContainerColor = Color(0xFFF2F2F2),
                    unfocusedBorderColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            )
            error?.let { Text(it, color = Bad, fontSize = 13.sp, modifier = Modifier.padding(20.dp, 8.dp)) }

            if (!granted) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Allow access to show your phone's contacts.", color = Muted)
                        PillButton("Allow access", { askPermission.launch(Manifest.permission.READ_CONTACTS) },
                            Modifier.padding(top = 12.dp))
                    }
                }
                return@Column
            }

            LazyColumn(Modifier.fillMaxSize()) {
                if (favourites.isNotEmpty() && query.isBlank()) {
                    item {
                        Text(
                            "FAVOURITES", fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp, color = Muted,
                            modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp),
                        )
                        LazyRow(
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            items(favourites) { f ->
                                Column(
                                    Modifier.width(64.dp).clickable { error = onDial(f.number) },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Avatar(56.dp)
                                    Text(f.name.substringBefore(' '), fontSize = 12.sp, maxLines = 1,
                                        overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                                }
                            }
                        }
                    }
                }
                val grouped = filtered.groupBy { it.name.firstOrNull()?.uppercaseChar() ?: '#' }
                grouped.forEach { (letter, group) ->
                    item {
                        Text(
                            letter.toString(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Muted,
                            modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 4.dp),
                        )
                    }
                    items(group) { c ->
                        Row(
                            Modifier.fillMaxWidth().clickable { error = onDial(c.number) }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Avatar(40.dp)
                            Column(Modifier.weight(1f)) {
                                Text(c.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Ink, maxLines = 1)
                                Text(c.number, fontSize = 13.sp, color = Muted)
                            }
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item { Text("No contacts found", color = Muted, modifier = Modifier.padding(20.dp)) }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                context.startActivity(
                    Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            },
            containerColor = Ink, contentColor = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
        ) { Icon(Icons.Filled.Add, contentDescription = "Add contact") }
    }
}
