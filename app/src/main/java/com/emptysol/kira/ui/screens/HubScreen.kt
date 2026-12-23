package com.emptysol.kira.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.emptysol.kira.R
import com.emptysol.kira.core.HardwareStatus
import com.emptysol.kira.data.VaultItem
import com.emptysol.kira.data.VaultKind
import com.emptysol.kira.ui.VaultUiState
import com.emptysol.kira.ui.components.GlassSurface
import com.emptysol.kira.ui.components.SectionHeader
import com.emptysol.kira.ui.components.StatusPill
import com.emptysol.kira.ui.components.SyncBadge
import com.emptysol.kira.ui.theme.KiraAmber
import com.emptysol.kira.ui.theme.KiraCyan
import com.emptysol.kira.ui.theme.KiraEmerald
import com.emptysol.kira.ui.theme.KiraIndigo
import com.emptysol.kira.ui.theme.ObsidianBg
import com.emptysol.kira.ui.theme.ObsidianSurfaceHigh

@Composable
fun HubScreen(
    displayName: String,
    hardware: HardwareStatus,
    cardCount: Int,
    pendingSyncCount: Int,
    vaultState: VaultUiState,
    onNavigateTab: (Int) -> Unit,
    onSyncNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val recentItems = (vaultState as? VaultUiState.Success)?.items?.take(4).orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(28.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_kira_hero_1798024846778),
                    contentDescription = "Kira wireless signal waves",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ObsidianBg.copy(alpha = 0.25f),
                                    ObsidianBg.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(22.dp)
                ) {
                    Surface(
                        color = KiraCyan.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "KIRA  ·  BY @SHUBHJN4357",
                            style = MaterialTheme.typography.labelSmall,
                            color = KiraCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (displayName.isNotBlank()) "Ready, $displayName" else "Wireless Workspace",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${hardware.transportLabel}  ·  $cardCount NFC profiles indexed",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusPill(
                    icon = if (hardware.hasInternet) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                    label = if (hardware.hasInternet) "Cloud Ready" else "Offline Mode",
                    active = hardware.hasInternet,
                    accent = if (hardware.hasInternet) KiraEmerald else KiraAmber
                )
                StatusPill(
                    icon = Icons.Rounded.Bluetooth,
                    label = if (hardware.bluetoothEnabled) "BT On" else "BT Off",
                    active = hardware.bluetoothEnabled,
                    accent = KiraCyan
                )
                StatusPill(
                    icon = Icons.Rounded.Wifi,
                    label = if (hardware.wifiEnabled) "Wi-Fi On" else "Wi-Fi Off",
                    active = hardware.wifiEnabled,
                    accent = KiraIndigo
                )
                StatusPill(
                    icon = Icons.Rounded.Nfc,
                    label = when {
                        !hardware.hasNfc -> "No NFC"
                        hardware.nfcEnabled -> "NFC Ready"
                        else -> "NFC Off"
                    },
                    active = hardware.nfcEnabled,
                    accent = KiraEmerald
                )
            }
        }

        if (pendingSyncCount > 0) {
            item {
                GlassSurface(
                    color = KiraAmber.copy(alpha = 0.14f),
                    onClick = onSyncNow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hub_sync_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = "Pending sync",
                            tint = KiraAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "$pendingSyncCount item(s) waiting to sync",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Tap to sync now. Data is safely cached offline.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Modules",
                subtitle = "Borderless hardware inspection & AI diagnostics"
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ModuleTile(
                    icon = Icons.Rounded.Bluetooth,
                    title = "Radio Lab",
                    subtitle = "BLE & Wi-Fi",
                    accent = KiraCyan,
                    onClick = { onNavigateTab(1) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hub_radio_tile")
                )
                ModuleTile(
                    icon = Icons.Rounded.Nfc,
                    title = "NFC Atlas",
                    subtitle = "$cardCount cards",
                    accent = KiraEmerald,
                    onClick = { onNavigateTab(2) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hub_nfc_tile")
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ModuleTile(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Kira AI",
                    subtitle = "Decode & analyze",
                    accent = KiraIndigo,
                    onClick = { onNavigateTab(3) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hub_ai_tile")
                )
                ModuleTile(
                    icon = Icons.Rounded.CloudDone,
                    title = "Sync Vault",
                    subtitle = if (pendingSyncCount == 0) "All synced" else "$pendingSyncCount queued",
                    accent = KiraCyan,
                    onClick = { onNavigateTab(4) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hub_vault_tile")
                )
            }
        }

        item {
            SectionHeader(
                title = "Recent Captures",
                subtitle = "Synced across devices with offline caching"
            )
        }

        if (recentItems.isEmpty()) {
            item {
                GlassSurface(
                    color = ObsidianSurfaceHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_kira_empty_radar_1798024846397),
                            contentDescription = "No captures yet",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Your vault is empty",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Scan a Bluetooth device, Wi-Fi network, or NFC tag to save it offline and sync automatically.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(recentItems, key = { it.clientKey }) { item ->
                RecentVaultRow(item = item, onClick = { onNavigateTab(4) })
            }
        }
    }
}

@Composable
private fun ModuleTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassSurface(
        color = ObsidianSurfaceHigh,
        onClick = onClick,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecentVaultRow(item: VaultItem, onClick: () -> Unit) {
    val icon = when (item.kind) {
        VaultKind.BLE -> Icons.Rounded.Bluetooth
        VaultKind.WIFI -> Icons.Rounded.Wifi
        VaultKind.NFC -> Icons.Rounded.Nfc
        VaultKind.NOTE -> Icons.Rounded.AutoAwesome
    }
    GlassSurface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(KiraCyan.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = item.kind.name, tint = KiraCyan, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.identifier.ifBlank { item.subtitle },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            SyncBadge(isSynced = item.isSynced)
        }
    }
}
