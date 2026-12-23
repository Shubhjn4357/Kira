package com.emptysol.kira.ui

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emptysol.kira.core.HardwareMonitor
import com.emptysol.kira.core.HardwareStatus
import com.emptysol.kira.data.VaultItem
import com.emptysol.kira.data.VaultKind
import com.emptysol.kira.data.VaultSyncRepository
import com.emptysol.kira.data.ble.BleScannerManager
import com.emptysol.kira.data.ble.DiscoveredBleDevice
import com.emptysol.kira.data.nfc.CardCatalog
import com.emptysol.kira.data.nfc.NfcCardRef
import com.emptysol.kira.data.nfc.NfcTagHelper
import com.emptysol.kira.data.nfc.ScannedNfcTag
import com.emptysol.kira.data.wifi.WifiAnalyzerManager
import com.emptysol.kira.data.wifi.WifiLinkSummary
import com.emptysol.kira.data.wifi.WifiNetworkInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface VaultUiState {
    data object Loading : VaultUiState
    data class Success(val items: List<VaultItem>) : VaultUiState
    data class Error(val message: String) : VaultUiState
}

class KiraMainViewModel(
    private val userId: String,
    private val appContext: Context,
    private val repository: VaultSyncRepository
) : ViewModel() {

    private val hardwareMonitor = HardwareMonitor(appContext)
    private val bleScanner = BleScannerManager(appContext)
    private val wifiAnalyzer = WifiAnalyzerManager(appContext)

    val hardwareStatus: StateFlow<HardwareStatus> = hardwareMonitor.observeStatus()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = hardwareMonitor.snapshot()
        )

    val vaultState: StateFlow<VaultUiState> = repository.observeLocalItems(userId)
        .map<List<VaultItem>, VaultUiState> { VaultUiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(VaultUiState.Error(error.message ?: "Failed to load offline vault."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = VaultUiState.Loading
        )

    val pendingSyncCount: StateFlow<Int> = repository.observePendingCount(userId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = 0
        )

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    // BLE state
    private var bleJob: Job? = null
    private val _bleScanning = MutableStateFlow(false)
    val bleScanning: StateFlow<Boolean> = _bleScanning.asStateFlow()
    private val _bleDevices = MutableStateFlow<List<DiscoveredBleDevice>>(emptyList())
    val bleDevices: StateFlow<List<DiscoveredBleDevice>> = _bleDevices.asStateFlow()
    private val _bleError = MutableStateFlow<String?>(null)
    val bleError: StateFlow<String?> = _bleError.asStateFlow()

    // Wi-Fi state
    private val _wifiLink = MutableStateFlow(wifiAnalyzer.currentLink())
    val wifiLink: StateFlow<WifiLinkSummary> = _wifiLink.asStateFlow()
    private val _wifiNetworks = MutableStateFlow<List<WifiNetworkInfo>>(emptyList())
    val wifiNetworks: StateFlow<List<WifiNetworkInfo>> = _wifiNetworks.asStateFlow()
    private val _wifiError = MutableStateFlow<String?>(null)
    val wifiError: StateFlow<String?> = _wifiError.asStateFlow()

    // NFC state
    private val _lastNfcTag = MutableStateFlow<ScannedNfcTag?>(null)
    val lastNfcTag: StateFlow<ScannedNfcTag?> = _lastNfcTag.asStateFlow()

    private val _allCards = MutableStateFlow<List<NfcCardRef>>(emptyList())
    val allCards: StateFlow<List<NfcCardRef>> = _allCards.asStateFlow()

    private val _cardCategories = MutableStateFlow<List<String>>(listOf("All"))
    val cardCategories: StateFlow<List<String>> = _cardCategories.asStateFlow()

    init {
        viewModelScope.launch {
            val (cards, cats) = withContext(Dispatchers.IO) {
                val loaded = CardCatalog.loadAll(appContext)
                loaded to (listOf("All") + CardCatalog.categories(appContext))
            }
            _allCards.value = cards
            _cardCategories.value = cats
        }

        // Observe Firestore remote changes into local Room cache
        viewModelScope.launch {
            repository.observeAndCacheRemote(userId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    _syncMessage.value = "Cloud sync paused (working offline)"
                }
                .collect {}
        }

        // Seamlessly push pending offline records whenever connectivity returns
        viewModelScope.launch {
            hardwareMonitor.observeStatus()
                .map { it.hasInternet }
                .distinctUntilChanged()
                .collect { online ->
                    if (online) {
                        syncNow(silent = true)
                    }
                }
        }
    }

    fun clearSyncMessage() {
        _syncMessage.value = null
    }

    fun syncNow(silent: Boolean = false) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                val res = repository.pushPending(userId)
                res.onSuccess { count ->
                    if (!silent) {
                        _syncMessage.value = if (count > 0) {
                            "Synced $count record(s) to cloud."
                        } else {
                            "All records are up to date."
                        }
                    }
                }.onFailure { err ->
                    if (!silent) {
                        _syncMessage.value = err.message ?: "Sync deferred while offline."
                    }
                }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun saveCapture(
        kind: VaultKind,
        title: String,
        subtitle: String,
        identifier: String,
        details: String,
        signalDbm: Int? = null
    ) {
        viewModelScope.launch {
            repository.saveRecord(kind, title, subtitle, identifier, details, signalDbm)
                .onSuccess {
                    _syncMessage.value = if (hardwareStatus.value.hasInternet) {
                        "Saved & syncing to vault."
                    } else {
                        "Saved offline. Will sync automatically when reconnected."
                    }
                }
                .onFailure {
                    _syncMessage.value = it.message ?: "Could not save record."
                }
        }
    }

    fun deleteCapture(clientKey: String) {
        viewModelScope.launch {
            repository.deleteRecord(clientKey)
                .onSuccess { _syncMessage.value = "Record removed from vault." }
                .onFailure { _syncMessage.value = it.message ?: "Could not remove record." }
        }
    }

    fun toggleBleScan() {
        if (_bleScanning.value) {
            bleJob?.cancel()
            bleJob = null
            _bleScanning.value = false
            return
        }
        _bleError.value = null
        _bleScanning.value = true
        bleJob = viewModelScope.launch {
            bleScanner.scanDevices().collect { result ->
                result.onSuccess { list ->
                    _bleDevices.value = list
                }.onFailure { err ->
                    _bleError.value = err.message ?: "BLE scan unavailable."
                    _bleScanning.value = false
                }
            }
        }
    }

    fun refreshWifi() {
        _wifiError.value = null
        _wifiLink.value = wifiAnalyzer.currentLink()
        wifiAnalyzer.scanNetworks()
            .onSuccess { _wifiNetworks.value = it }
            .onFailure { _wifiError.value = it.message }
    }

    fun handleNfcIntent(intent: Intent) {
        viewModelScope.launch {
            val tag = NfcTagHelper.parseIntent(intent) ?: return@launch
            _lastNfcTag.value = tag
        }
    }

    override fun onCleared() {
        bleJob?.cancel()
        super.onCleared()
    }
}
