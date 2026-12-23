package com.emptysol.kira.data.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class DiscoveredBleDevice(
    val address: String,
    val name: String,
    val vendor: String,
    val rssi: Int,
    val connectable: Boolean,
    val serviceCount: Int,
    val txPower: Int?,
    val lastSeenMs: Long
)

class BleScannerManager(private val context: Context) {

    @SuppressLint("MissingPermission")
    fun scanDevices(): Flow<Result<List<DiscoveredBleDevice>>> = callbackFlow {
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = btManager?.adapter
        if (adapter == null) {
            trySend(Result.failure(IllegalStateException("Bluetooth hardware is not available on this device.")))
            close()
            return@callbackFlow
        }
        if (!adapter.isEnabled) {
            trySend(Result.failure(IllegalStateException("Bluetooth is turned off. Enable Bluetooth to scan.")))
            close()
            return@callbackFlow
        }
        val scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            trySend(Result.failure(IllegalStateException("BLE scanner is unavailable on this device.")))
            close()
            return@callbackFlow
        }

        val devices = LinkedHashMap<String, DiscoveredBleDevice>()

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val addr = result.device?.address ?: return
                val devName = runCatching { result.device?.name }.getOrNull()
                    ?: result.scanRecord?.deviceName
                    ?: "Unnamed BLE Device"
                val vendor = BleVendorDb.lookupVendor(context, addr)
                devices[addr] = DiscoveredBleDevice(
                    address = addr,
                    name = devName,
                    vendor = vendor,
                    rssi = result.rssi,
                    connectable = result.isConnectable,
                    serviceCount = result.scanRecord?.serviceUuids?.size ?: 0,
                    txPower = result.txPower.takeIf { it != ScanResult.TX_POWER_NOT_PRESENT },
                    lastSeenMs = System.currentTimeMillis()
                )
                trySend(Result.success(devices.values.sortedByDescending { it.rssi }))
            }

            override fun onScanFailed(errorCode: Int) {
                trySend(Result.failure(IllegalStateException("BLE scan failed (code $errorCode).")))
            }
        }

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        try {
            scanner.startScan(null, settings, callback)
        } catch (e: SecurityException) {
            trySend(Result.failure(IllegalStateException("Bluetooth scan permission is required.")))
            close()
            return@callbackFlow
        } catch (e: Exception) {
            trySend(Result.failure(e))
            close()
            return@callbackFlow
        }

        awaitClose {
            runCatching { scanner.stopScan(callback) }
        }
    }
}
