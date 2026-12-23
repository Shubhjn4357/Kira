package com.emptysol.kira.core

import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.ConsumerIrManager
import android.hardware.usb.UsbManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.Build
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

data class HardwareStatus(
    val hasInternet: Boolean = false,
    val transportLabel: String = "Offline",
    val wifiEnabled: Boolean = false,
    val hasBluetooth: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val hasBle: Boolean = false,
    val hasNfc: Boolean = false,
    val nfcEnabled: Boolean = false,
    val hasIrEmitter: Boolean = false,
    val usbDevicesCount: Int = 0,
    val androidVersion: String = "Android ${Build.VERSION.RELEASE}",
    val deviceModel: String = "${Build.MANUFACTURER} ${Build.MODEL}"
)

class HardwareMonitor(private val context: Context) {

    fun snapshot(): HardwareStatus {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val transport = when {
            !hasInternet -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Online"
        }

        val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val btAdapter = runCatching { btManager?.adapter }.getOrNull()
        val hasBle = context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)

        val nfcAdapter = runCatching { NfcAdapter.getDefaultAdapter(context) }.getOrNull()
        val irManager = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
        val hasIr = runCatching { irManager?.hasIrEmitter() == true }.getOrDefault(false)
        val usbCount = runCatching {
            val usb = context.getSystemService(Context.USB_SERVICE) as? UsbManager
            usb?.deviceList?.size ?: 0
        }.getOrDefault(0)

        return HardwareStatus(
            hasInternet = hasInternet,
            transportLabel = transport,
            wifiEnabled = runCatching { wifiManager?.isWifiEnabled == true }.getOrDefault(false),
            hasBluetooth = btAdapter != null,
            bluetoothEnabled = runCatching { btAdapter?.isEnabled == true }.getOrDefault(false),
            hasBle = hasBle,
            hasNfc = nfcAdapter != null,
            nfcEnabled = runCatching { nfcAdapter?.isEnabled == true }.getOrDefault(false),
            hasIrEmitter = hasIr,
            usbDevicesCount = usbCount
        )
    }

    fun observeStatus(): Flow<HardwareStatus> = callbackFlow {
        trySend(snapshot())

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(snapshot())
            }

            override fun onLost(network: Network) {
                trySend(snapshot())
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                trySend(snapshot())
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        runCatching { cm?.registerNetworkCallback(request, callback) }
        awaitClose {
            runCatching { cm?.unregisterNetworkCallback(callback) }
        }
    }.distinctUntilChanged()
}
