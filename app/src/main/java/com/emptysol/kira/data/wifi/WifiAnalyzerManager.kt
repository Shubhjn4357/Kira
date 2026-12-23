package com.emptysol.kira.data.wifi

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build

data class WifiNetworkInfo(
    val ssid: String,
    val bssid: String,
    val rssi: Int,
    val frequencyMhz: Int,
    val channel: Int,
    val bandLabel: String,
    val security: String
)

data class WifiLinkSummary(
    val connected: Boolean,
    val ssid: String,
    val linkSpeedMbps: Int,
    val frequencyMhz: Int,
    val ipAddress: String
)

class WifiAnalyzerManager(private val context: Context) {

    private val wifiManager: WifiManager? =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    @SuppressLint("MissingPermission")
    fun currentLink(): WifiLinkSummary {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val onWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        if (!onWifi) {
            return WifiLinkSummary(
                connected = false,
                ssid = "Not connected to Wi-Fi",
                linkSpeedMbps = 0,
                frequencyMhz = 0,
                ipAddress = "—"
            )
        }
        @Suppress("DEPRECATION")
        val info = runCatching { wifiManager?.connectionInfo }.getOrNull()
        val ssid = info?.ssid?.trim('"')?.takeIf { it.isNotBlank() && it != "<unknown ssid>" } ?: "Connected Wi-Fi"
        val linkProps = activeNetwork?.let { cm.getLinkProperties(it) }
        val ip = linkProps?.linkAddresses?.firstOrNull { !it.address.isLoopbackAddress }?.address?.hostAddress ?: "—"
        return WifiLinkSummary(
            connected = true,
            ssid = ssid,
            linkSpeedMbps = info?.linkSpeed ?: 0,
            frequencyMhz = info?.frequency ?: 0,
            ipAddress = ip
        )
    }

    @SuppressLint("MissingPermission")
    fun scanNetworks(): Result<List<WifiNetworkInfo>> {
        val wm = wifiManager
            ?: return Result.failure(IllegalStateException("Wi-Fi service is unavailable on this device."))
        return try {
            @Suppress("DEPRECATION")
            runCatching { wm.startScan() }
            val results: List<ScanResult> = wm.scanResults.orEmpty()
            val mapped = results.map { sr ->
                val rawSsid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    sr.wifiSsid?.toString()?.trim('"').orEmpty()
                } else {
                    @Suppress("DEPRECATION")
                    sr.SSID.orEmpty()
                }
                WifiNetworkInfo(
                    ssid = rawSsid.ifBlank { "Hidden Network" },
                    bssid = sr.BSSID.orEmpty(),
                    rssi = sr.level,
                    frequencyMhz = sr.frequency,
                    channel = freqToChannel(sr.frequency),
                    bandLabel = freqToBand(sr.frequency),
                    security = parseSecurity(sr.capabilities.orEmpty())
                )
            }.sortedByDescending { it.rssi }
            Result.success(mapped)
        } catch (e: SecurityException) {
            Result.failure(IllegalStateException("Location or Nearby Wi-Fi permission is required to read scan results."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun freqToChannel(freq: Int): Int = when (freq) {
        in 2412..2472 -> (freq - 2407) / 5
        2484 -> 14
        in 5170..5825 -> (freq - 5000) / 5
        in 5955..7115 -> (freq - 5950) / 5
        else -> 0
    }

    private fun freqToBand(freq: Int): String = when {
        freq >= 5925 -> "6 GHz"
        freq >= 5000 -> "5 GHz"
        freq >= 2400 -> "2.4 GHz"
        else -> "RF"
    }

    private fun parseSecurity(caps: String): String = when {
        caps.contains("SAE") -> "WPA3"
        caps.contains("WPA2") -> "WPA2"
        caps.contains("WPA") -> "WPA"
        caps.contains("WEP") -> "WEP"
        else -> "Open"
    }
}
