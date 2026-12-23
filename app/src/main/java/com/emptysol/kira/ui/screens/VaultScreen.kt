package com.emptysol.kira.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.emptysol.kira.core.HardwareStatus
import com.emptysol.kira.data.VaultKind
import com.emptysol.kira.ui.VaultUiState
import com.emptysol.kira.ui.components.GlassSurface
import com.emptysol.kira.ui.components.SectionHeader
import com.emptysol.kira.ui.components.SyncBadge
import com.emptysol.kira.ui.theme.KiraCyan
import com.emptysol.kira.ui.theme.KiraEmerald
import com.emptysol.kira.ui.theme.KiraRose
import com.emptysol.kira.ui.theme.ObsidianBg
import com.emptysol.kira.ui.theme.ObsidianSurface
import com.emptysol.kira.ui.theme.ObsidianSurfaceHigh

@Composable
fun VaultScreen(
    userEmail: String,
    hardware: HardwareStatus,
    vaultState: VaultUiState,
    pendingSyncCount: Int,
    isSyncing: Boolean,
    onSyncNow: () -> Unit,
    onAddNote: (String, String) -> Unit,
    onDeleteItem: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showNoteDialog by remember { mutableStateOf(false) }
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Vault & Profile",
                subtitle = "Offline-first storage with seamless cloud sync"
            )
        }

        item {
            GlassSurface(color = ObsidianSurfaceHigh, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = userEmail.ifBlank { "Google Account" },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${hardware.transportLabel} · $pendingSyncCount pending upload(s)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (hardware.hasInternet) KiraEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onSyncNow,
                        enabled = !isSyncing,
                        colors = ButtonDefaults.buttonColors(containerColor = KiraCyan, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("vault_sync_now_button")
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = ObsidianBg, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sync")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Saved Records",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Button(
                    onClick = { showNoteDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianSurfaceHigh, contentColor = KiraCyan),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("vault_add_note_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Field Note")
                }
            }
        }

        when (vaultState) {
            is VaultUiState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp)) {
                        CircularProgressIndicator(color = KiraCyan, modifier = Modifier.align(Alignment.Center))
                    }
                }
            }
            is VaultUiState.Error -> {
                item {
                    GlassSurface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                        Text(vaultState.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(16.dp))
                    }
                }
            }
            is VaultUiState.Success -> {
                if (vaultState.items.isEmpty()) {
                    item {
                        GlassSurface(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "No records yet. Save BLE beacons, Wi-Fi snapshots, NFC tags, or add a field note. Everything works offline and syncs when reconnected.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    items(vaultState.items, key = { it.clientKey }) { item ->
                        GlassSurface(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = item.kind.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KiraCyan
                                        )
                                        SyncBadge(isSynced = item.isSynced)
                                    }
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    if (item.identifier.isNotBlank()) {
                                        Text(
                                            text = item.identifier,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = KiraEmerald
                                        )
                                    }
                                    if (item.details.isNotBlank()) {
                                        Text(
                                            text = item.details,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteItem(item.clientKey) },
                                    modifier = Modifier.testTag("delete_record_${item.clientKey}")
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Delete record",
                                        tint = KiraRose
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Hardware Diagnostics")
        }

        item {
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DiagRow("Device", hardware.deviceModel)
                    DiagRow("OS", hardware.androidVersion)
                    DiagRow("Bluetooth / BLE", if (hardware.hasBle) "BLE Supported" else "Unavailable")
                    DiagRow("NFC Hardware", if (hardware.hasNfc) (if (hardware.nfcEnabled) "Active" else "Disabled") else "Unavailable")
                    DiagRow("IR Emitter", if (hardware.hasIrEmitter) "Built-in IR Present" else "Not built-in")
                    DiagRow("USB Devices", "${hardware.usbDevicesCount} attached")
                }
            }
        }

        item {
            GlassSurface(color = ObsidianSurfaceHigh, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.DeveloperBoard, contentDescription = null, tint = KiraCyan, modifier = Modifier.size(20.dp))
                        Text("About Kira", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                    }
                    Text(
                        text = "Kira · Package: com.emptysol.kira",
                        style = MaterialTheme.typography.labelMedium,
                        color = KiraCyan
                    )
                    Text(
                        text = "Designed & engineered by Shubh Jain (@Shubhjn4357)\nGitHub: github.com/Shubhjn4357",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "English-primary borderless wireless toolkit rebuilt with modern Jetpack Compose, Room offline-first caching, Firebase Firestore cloud sync, and Gemini AI Logic.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sign out")
                    }
                }
            }
        }
    }

    if (showNoteDialog) {
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("New Field Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = noteTitle,
                        onValueChange = { noteTitle = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("note_title_input")
                    )
                    OutlinedTextField(
                        value = noteBody,
                        onValueChange = { noteBody = it },
                        label = { Text("Observation / Notes") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("note_body_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (noteTitle.isNotBlank()) {
                            onAddNote(noteTitle, noteBody)
                            noteTitle = ""
                            noteBody = ""
                            showNoteDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_note_confirm_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DiagRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onBackground)
    }
}
