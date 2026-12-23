package com.emptysol.kira

import android.app.PendingIntent
import android.content.Intent
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.emptysol.kira.ai.KiraAiViewModel
import com.emptysol.kira.auth.AuthScreen
import com.emptysol.kira.auth.signOut
import com.emptysol.kira.core.configureAppCheck
import com.emptysol.kira.data.VaultKind
import com.emptysol.kira.data.VaultSyncRepository
import com.emptysol.kira.ui.KiraMainViewModel
import com.emptysol.kira.ui.screens.AiStudioScreen
import com.emptysol.kira.ui.screens.HubScreen
import com.emptysol.kira.ui.screens.KiraSplashOverlay
import com.emptysol.kira.ui.screens.NfcScreen
import com.emptysol.kira.ui.screens.RadioScreen
import com.emptysol.kira.ui.screens.VaultScreen
import com.emptysol.kira.ui.theme.KiraCyan
import com.emptysol.kira.ui.theme.KiraTheme
import com.emptysol.kira.ui.theme.ObsidianBg
import com.emptysol.kira.ui.theme.ObsidianSurface
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

private data class NavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val KIRA_TABS = listOf(
    NavTab("Hub", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    NavTab("Radio", Icons.Rounded.Bluetooth, Icons.Outlined.Bluetooth),
    NavTab("NFC", Icons.Rounded.Nfc, Icons.Outlined.Nfc),
    NavTab("Kira AI", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavTab("Vault", Icons.Rounded.CloudDone, Icons.Outlined.CloudDone),
)

class MainActivity : ComponentActivity() {

    private var nfcAdapter: NfcAdapter? = null
    private val _nfcIntentFlow = MutableStateFlow<Intent?>(null)
    val nfcIntentFlow = _nfcIntentFlow.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        nfcAdapter = runCatching { NfcAdapter.getDefaultAdapter(this) }.getOrNull()
        if (intent?.action?.startsWith("android.nfc.action.") == true) {
            _nfcIntentFlow.value = intent
        }

        setContent {
            KiraTheme {
                KiraRoot(
                    nfcIntentFlow = nfcIntentFlow,
                    onNfcIntentConsumed = { _nfcIntentFlow.value = null }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val adapter = nfcAdapter ?: return
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, javaClass).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        )
        runCatching { adapter.enableForegroundDispatch(this, pendingIntent, null, null) }
    }

    override fun onPause() {
        runCatching { nfcAdapter?.disableForegroundDispatch(this) }
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action?.startsWith("android.nfc.action.") == true) {
            _nfcIntentFlow.value = intent
        }
    }
}

@Composable
private fun KiraRoot(
    nfcIntentFlow: kotlinx.coroutines.flow.StateFlow<Intent?>,
    onNfcIntentConsumed: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var showSplash by rememberSaveable { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = currentUser,
            contentKey = { it?.uid },
            transitionSpec = {
                (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.98f, animationSpec = tween(260, easing = FastOutSlowInEasing))) togetherWith
                    fadeOut(tween(180))
            },
            label = "kira_auth_transition"
        ) { user ->
            if (user == null) {
                AuthScreen(onAuthSuccess = { signedInUser -> currentUser = signedInUser })
            } else {
                key(user.uid) {
                    KiraAuthenticatedShell(
                        userId = user.uid,
                        displayName = user.displayName.orEmpty().substringBefore(" "),
                        email = user.email.orEmpty(),
                        nfcIntentFlow = nfcIntentFlow,
                        onNfcIntentConsumed = onNfcIntentConsumed
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showSplash,
            exit = fadeOut(tween(240, easing = FastOutSlowInEasing))
        ) {
            KiraSplashOverlay(onFinished = { showSplash = false })
        }
    }
}

@Composable
private fun KiraAuthenticatedShell(
    userId: String,
    displayName: String,
    email: String,
    nfcIntentFlow: kotlinx.coroutines.flow.StateFlow<Intent?>,
    onNfcIntentConsumed: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val mainViewModel: KiraMainViewModel = viewModel(
        key = "kira_main_$userId",
        factory = viewModelFactory {
            initializer {
                KiraMainViewModel(
                    userId = userId,
                    appContext = context.applicationContext,
                    repository = VaultSyncRepository(context.applicationContext)
                )
            }
        }
    )

    val aiViewModel: KiraAiViewModel = viewModel(key = "kira_ai_$userId")

    val hardware by mainViewModel.hardwareStatus.collectAsStateWithLifecycle()
    val vaultState by mainViewModel.vaultState.collectAsStateWithLifecycle()
    val pendingCount by mainViewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val isSyncing by mainViewModel.isSyncing.collectAsStateWithLifecycle()
    val syncMessage by mainViewModel.syncMessage.collectAsStateWithLifecycle()

    val bleScanning by mainViewModel.bleScanning.collectAsStateWithLifecycle()
    val bleDevices by mainViewModel.bleDevices.collectAsStateWithLifecycle()
    val bleError by mainViewModel.bleError.collectAsStateWithLifecycle()

    val wifiLink by mainViewModel.wifiLink.collectAsStateWithLifecycle()
    val wifiNetworks by mainViewModel.wifiNetworks.collectAsStateWithLifecycle()
    val wifiError by mainViewModel.wifiError.collectAsStateWithLifecycle()

    val lastNfcTag by mainViewModel.lastNfcTag.collectAsStateWithLifecycle()
    val allCards by mainViewModel.allCards.collectAsStateWithLifecycle()
    val categories by mainViewModel.cardCategories.collectAsStateWithLifecycle()

    val pendingNfcIntent by nfcIntentFlow.collectAsStateWithLifecycle()
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var aiPrefill by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(pendingNfcIntent) {
        val intent = pendingNfcIntent ?: return@LaunchedEffect
        mainViewModel.handleNfcIntent(intent)
        activeTab = 2 // Jump directly to NFC tab on real tap
        onNfcIntentConsumed()
    }

    LaunchedEffect(syncMessage) {
        val msg = syncMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        mainViewModel.clearSyncMessage()
    }

    if (activeTab != 0) {
        BackHandler { activeTab = 0 }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        tonalElevation = 0.dp
                    ) {
                        KIRA_TABS.forEachIndexed { idx, tab ->
                            val selected = activeTab == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = KiraCyan,
                                    selectedTextColor = KiraCyan,
                                    indicatorColor = KiraCyan.copy(alpha = 0.16f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets(0, 0, 0, 0))
                    ) {
                        KIRA_TABS.forEachIndexed { idx, tab ->
                            val selected = activeTab == idx
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = KiraCyan,
                                    selectedTextColor = KiraCyan,
                                    indicatorColor = KiraCyan.copy(alpha = 0.16f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            val forward = targetState > initialState
                            val enter = fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(
                                    animationSpec = tween(180, easing = FastOutSlowInEasing),
                                    initialOffsetX = { fullWidth -> if (forward) fullWidth / 16 else -fullWidth / 16 }
                                ) +
                                scaleIn(initialScale = 0.985f, animationSpec = tween(180, easing = FastOutSlowInEasing))
                            val exit = fadeOut(tween(120)) +
                                slideOutHorizontally(
                                    animationSpec = tween(120),
                                    targetOffsetX = { fullWidth -> if (forward) -fullWidth / 24 else fullWidth / 24 }
                                )
                            enter togetherWith exit
                        },
                        label = "kira_tab_transition"
                    ) { tab ->
                        when (tab) {
                            0 -> HubScreen(
                                displayName = displayName,
                                hardware = hardware,
                                cardCount = allCards.size,
                                pendingSyncCount = pendingCount,
                                vaultState = vaultState,
                                onNavigateTab = { activeTab = it },
                                onSyncNow = { mainViewModel.syncNow() }
                            )

                            1 -> RadioScreen(
                                bleScanning = bleScanning,
                                bleDevices = bleDevices,
                                bleError = bleError,
                                wifiLink = wifiLink,
                                wifiNetworks = wifiNetworks,
                                wifiError = wifiError,
                                onToggleBleScan = { mainViewModel.toggleBleScan() },
                                onRefreshWifi = { mainViewModel.refreshWifi() },
                                onSaveCapture = { kind, title, sub, id, details, rssi ->
                                    mainViewModel.saveCapture(kind, title, sub, id, details, rssi)
                                }
                            )

                            2 -> NfcScreen(
                                hasNfc = hardware.hasNfc,
                                nfcEnabled = hardware.nfcEnabled,
                                lastTag = lastNfcTag,
                                allCards = allCards,
                                categories = categories,
                                onSaveCapture = { kind, title, sub, id, details, rssi ->
                                    mainViewModel.saveCapture(kind, title, sub, id, details, rssi)
                                },
                                onAskAi = { prompt ->
                                    aiPrefill = prompt
                                    activeTab = 3
                                }
                            )

                            3 -> AiStudioScreen(
                                aiViewModel = aiViewModel,
                                prefillPrompt = aiPrefill,
                                onPrefillConsumed = { aiPrefill = null }
                            )

                            4 -> VaultScreen(
                                userEmail = email,
                                hardware = hardware,
                                vaultState = vaultState,
                                pendingSyncCount = pendingCount,
                                isSyncing = isSyncing,
                                onSyncNow = { mainViewModel.syncNow() },
                                onAddNote = { title, body ->
                                    mainViewModel.saveCapture(
                                        kind = VaultKind.NOTE,
                                        title = title,
                                        subtitle = "Field Note",
                                        identifier = "",
                                        details = body,
                                        signalDbm = null
                                    )
                                },
                                onDeleteItem = { key -> mainViewModel.deleteCapture(key) },
                                onSignOut = {
                                    signOut(credentialManager = credentialManager, scope = scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
