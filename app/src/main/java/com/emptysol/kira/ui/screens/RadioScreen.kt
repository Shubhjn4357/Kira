package com.emptysol.kira.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.emptysol.kira.data.VaultKind
import com.emptysol.kira.data.ble.DiscoveredBleDevice
import com.emptysol.kira.data.wifi.WifiLinkSummary
import com.emptysol.kira.data.wifi.WifiNetworkInfo
import com.emptysol.kira.ui.components.GlassSurface
import com.emptysol.kira.ui.components.SectionHeader
import com.emptysol.kira.ui.components.SignalMeter
import com.emptysol.kira.ui.theme.KiraCyan
import com.emptysol.kira.ui.theme.KiraIndigo
import com.emptysol.kira.ui.theme.ObsidianBg
import com.emptysol.kira.ui.theme.ObsidianSurfaceHigh

@Composable
fun RadioScreen(
    bleScanning: Boolean,
    bleDevices: List<DiscoveredBleDevice>,
    bleError: String?,
    wifiLink: WifiLinkSummary,
    wifiNetworks: List<WifiNetworkInfo>,
    wifiError: String?,
    onToggleBleScan: () -> Unit,
    onRefreshWifi: () -> Unit,
    onSaveCapture: (VaultKind, String, String, String, String, Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by rememberSaveable { mutableIntStateOf(0) } // 0 = BLE, 1 = Wi-Fi

    val blePermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.all { it }) {
            onToggleBleScan()
        }
    }

    val wifiPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        onRefreshWifi()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Radio Lab",
                subtitle = "Live Bluetooth Low Energy & Wi-Fi spectrum diagnostics"
            )
        }

        item {
            Surface(
                color = ObsidianSurfaceHigh,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val isBle = mode == 0
                    Surface(
                        onClick = { mode = 0 },
                        color = if (isBle) KiraCyan else ObsidianSurfaceHigh,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("radio_tab_ble")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Bluetooth,
                                contentDescription = "Bluetooth",
                                tint = if (isBle) ObsidianBg else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Bluetooth",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isBle) ObsidianBg else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val isWifi = mode == 1
                    Surface(
                        onClick = { mode = 1 },
                        color = if (isWifi) KiraIndigo else ObsidianSurfaceHigh,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("radio_tab_wifi")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Wifi,
                                contentDescription = "Wi-Fi",
                                tint = if (isWifi) ObsidianBg else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Wi-Fi",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isWifi) ObsidianBg else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (mode == 0) {
            item {
                Button(
                    onClick = {
                        if (bleScanning) {
                            onToggleBleScan()
                        } else {
                            val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                arrayOf(
                                    Manifest.permission.BLUETOOTH_SCAN,
                                    Manifest.permission.BLUETOOTH_CONNECT
                                )
                            } else {
                                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
                            }
                            blePermLauncher.launch(perms)
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (bleScanning) MaterialTheme.colorScheme.errorContainer else KiraCyan,
                        contentColor = if (bleScanning) MaterialTheme.colorScheme.onErrorContainer else ObsidianBg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("ble_scan_button")
                ) {
                    Icon(
                        if (bleScanning) Icons.Rounded.Stop else Icons.Rounded.Bluetooth,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (bleScanning) "Stop BLE Scan (${bleDevices.size})" else "Start BLE Scan",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            if (bleError != null) {
                item {
                    GlassSurface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = bleError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            if (bleDevices.isEmpty() && bleError == null) {
                item {
                    GlassSurface(color = ObsidianSurfaceHigh, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(22.dp)) {
                            Text(
                                text = if (bleScanning) "Listening for BLE advertisements..." else "No BLE devices scanned yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Tap Start BLE Scan to discover nearby peripherals with IEEE OUI vendor lookup and RSSI telemetry.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(bleDevices, key = { it.address }) { dev ->
                    GlassSurface(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = dev.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${dev.vendor}  ·  ${dev.address}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (dev.connectable) "Connectable  ·  ${dev.serviceCount} services" else "Non-connectable beacon",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            SignalMeter(rssiDbm = dev.rssi)
                            Spacer(Modifier.width(4.dp))
                            IconButton(
                                onClick = {
                                    onSaveCapture(
                                        VaultKind.BLE,
                                        dev.name,
                                        dev.vendor,
                                        dev.address,
                                        "Connectable: ${dev.connectable}, Services: ${dev.serviceCount}, TX: ${dev.txPower ?: "N/A"}",
                                        dev.rssi
                                    )
                                },
                                modifier = Modifier.testTag("save_ble_${dev.address}")
                            ) {
                                Icon(
                                    Icons.Rounded.BookmarkAdd,
                                    contentDescription = "Save BLE device to vault",
                                    tint = KiraCyan
                                )
                            }
                        }
                    }
                }
            }
        } else {
            item {
                GlassSurface(color = ObsidianSurfaceHigh, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = wifiLink.ssid,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (wifiLink.connected) {
                                    "${wifiLink.linkSpeedMbps} Mbps  ·  ${wifiLink.frequencyMhz} MHz  ·  ${wifiLink.ipAddress}"
                                } else {
                                    "Connect to Wi-Fi or refresh to inspect nearby channels"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = {
                                val perms = buildList {
                                    add(Manifest.permission.ACCESS_FINE_LOCATION)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        add(Manifest.permission.NEARBY_WIFI_DEVICES)
                                    }
                                }.toTypedArray()
                                wifiPermLauncher.launch(perms)
                            },
                            modifier = Modifier.testTag("wifi_refresh_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Wi-Fi scan", tint = KiraIndigo)
                        }
                    }
                }
            }

            if (wifiError != null) {
                item {
                    GlassSurface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = wifiError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            if (wifiNetworks.isEmpty() && wifiError == null) {
                item {
                    GlassSurface(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Tap the refresh icon above to scan nearby Wi-Fi networks, channels, bands, and security protocols.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(wifiNetworks, key = { it.bssid.ifBlank { it.ssid + it.frequencyMhz } }) { net ->
                    GlassSurface(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = net.ssid,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${net.bandLabel} · Ch ${net.channel} · ${net.security}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = net.bssid,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }
                            SignalMeter(rssiDbm = net.rssi)
                            Spacer(Modifier.width(4.dp))
                            IconButton(
                                onClick = {
                                    onSaveCapture(
                                        VaultKind.WIFI,
                                        net.ssid,
                                        "${net.bandLabel} · Ch ${net.channel}",
                                        net.bssid,
                                        "Security: ${net.security}, Frequency: ${net.frequencyMhz} MHz",
                                        net.rssi
                                    )
                                },
                                modifier = Modifier.testTag("save_wifi_${net.bssid}")
                            ) {
                                Icon(
                                    Icons.Rounded.BookmarkAdd,
                                    contentDescription = "Save Wi-Fi snapshot to vault",
                                    tint = KiraIndigo
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
