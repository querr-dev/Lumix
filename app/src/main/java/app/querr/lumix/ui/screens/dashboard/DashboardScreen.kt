package app.querr.lumix.ui.screens.dashboard

import android.app.Activity
import android.net.VpnService
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import app.querr.lumix.ui.components.LumixFloatingToastHost
import app.querr.lumix.ui.components.rememberLumixToastState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.querr.lumix.domain.model.HomeLayoutStyle
import app.querr.lumix.domain.model.TrafficStats
import app.querr.lumix.domain.model.VpnState
import app.querr.lumix.ui.components.IsolatedSessionTimer
import app.querr.lumix.ui.components.LumixConnectionHero
import app.querr.lumix.ui.components.PrimaryConnectButton
import app.querr.lumix.ui.components.RoutingModeSelector
import app.querr.lumix.ui.components.SelectedServerCard
import app.querr.lumix.ui.components.SubscriptionSummaryCard
import app.querr.lumix.ui.components.TactileCard
import app.querr.lumix.ui.theme.LumixTheme
import app.querr.lumix.ui.theme.lumixTr
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import app.querr.lumix.vpn.LumixVpnService
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.StateFlow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenServers: () -> Unit,
    scannedQrPayload: String? = null,
    onQrPayloadConsumed: () -> Unit = {},
    autoConnectRequested: Boolean = false,
    onAutoConnectConsumed: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingTvTarget by viewModel.pendingTvTarget.collectAsStateWithLifecycle()
    val pendingDeepLinkImport by viewModel.pendingDeepLinkImport.collectAsStateWithLifecycle()
    val isSendingToTv by viewModel.isSendingToTv.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toastState = rememberLumixToastState()
    var pendingProfileIdForVpn by remember { mutableStateOf<String?>(null) }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val profileId = pendingProfileIdForVpn
        pendingProfileIdForVpn = null
        if (result.resultCode == Activity.RESULT_OK && profileId != null) {
            LumixVpnService.start(context, profileId)
        }
    }

    LaunchedEffect(scannedQrPayload) {
        if (!scannedQrPayload.isNullOrBlank()) {
            viewModel.onQrPayloadScanned(scannedQrPayload)
            onQrPayloadConsumed()
        }
    }

    LaunchedEffect(autoConnectRequested, uiState.selectedProfile) {
        if (autoConnectRequested && uiState.selectedProfile != null) {
            onAutoConnectConsumed()
            viewModel.onToggleConnection()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is DashboardEvent.ShowMessage -> {
                    toastState.show(event.message)
                }
                is DashboardEvent.RequestVpnStart -> {
                    val prepareIntent = VpnService.prepare(context)
                    if (prepareIntent != null) {
                        pendingProfileIdForVpn = event.profileId
                        vpnPermissionLauncher.launch(prepareIntent)
                    } else {
                        LumixVpnService.start(context, event.profileId)
                    }
                }
                is DashboardEvent.RequestSilentVpnStart -> {
                    if (VpnService.prepare(context) == null) {
                        LumixVpnService.start(context, event.profileId)
                    }
                }
                DashboardEvent.RequestVpnStop -> {
                    LumixVpnService.stop(context)
                }
            }
        }
    }

    val scaffoldBg = if (LumixTheme.hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.surface

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = scaffoldBg,
    ) { innerPadding ->
        val layoutStyle = LumixTheme.homeLayoutStyle
        val toggleAction: () -> Unit = {
            if (uiState.selectedProfile == null) {
                onOpenServers()
            } else {
                viewModel.onToggleConnection()
            }
        }
        val trafficStats by viewModel.trafficStats.collectAsStateWithLifecycle()
        val isConnected = uiState.vpnState is VpnState.Connected
        val statusText = when (val st = uiState.vpnState) {
            is VpnState.Connected -> lumixTr("Подключено", "Connected", "已连接", "متصل")
            is VpnState.Connecting -> lumixTr("Подключение…", "Connecting…", "连接中…", "جارٍ الاتصال…")
            is VpnState.Disconnecting -> lumixTr("Отключение…", "Disconnecting…", "断开中…", "جارٍ قطع الاتصال…")
            is VpnState.Error -> st.message.ifBlank { lumixTr("Ошибка", "Error", "错误", "خطأ") }
            is VpnState.Disconnected -> if (uiState.selectedProfile != null) {
                lumixTr("Отключено", "Disconnected", "未连接", "غير متصل")
            } else {
                lumixTr("Выберите узел", "Choose a node", "选择节点", "اختر خادماً")
            }
        }
        val statusDotColor = when (uiState.vpnState) {
            is VpnState.Connected -> LumixTheme.extendedColors.connected
            is VpnState.Connecting, is VpnState.Disconnecting -> MaterialTheme.colorScheme.primary
            is VpnState.Error -> MaterialTheme.colorScheme.error
            is VpnState.Disconnected -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        }

        when (layoutStyle) {
            HomeLayoutStyle.CLASSIC -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 108.dp),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Spacer(modifier = Modifier.weight(1f, fill = true))

                    Text(
                        text = "Lumix",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 6.dp, bottom = 14.dp),
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        uiState.activeSubscription?.let { activeSub ->
                            SubscriptionSummaryCard(
                                subscription = activeSub,
                                isRefreshing = uiState.isRefreshing,
                                onRefresh = { viewModel.onRefreshSubscription(activeSub.id) },
                            )
                        }

                        SelectedServerCard(
                            profile = uiState.selectedProfile,
                            isAutoSelect = uiState.autoSelectFastest,
                            onClick = onOpenServers,
                        )

                        IsolatedConnectionHero(
                            vpnState = uiState.vpnState,
                            trafficStatsFlow = viewModel.trafficStats,
                            hasSelectedProfile = uiState.selectedProfile != null,
                            onToggleClick = toggleAction,
                        )
                    }
                }
            }

            HomeLayoutStyle.CENTER_BUTTON -> {
                // Variation 2: Centered Tactile Button + Status & Rolling Timer below + Server Card (with speed left of ping) above Dock
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 104.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Lumix",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        uiState.activeSubscription?.let { sub ->
                            Text(
                                text = sub.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    PrimaryConnectButton(
                        vpnState = uiState.vpnState,
                        onClick = toggleAction,
                        size = 154.dp,
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(statusDotColor),
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val connectedState = uiState.vpnState as? VpnState.Connected
                    if (connectedState != null) {
                        IsolatedSessionTimer(
                            connectedSinceMillis = connectedState.connectedSinceMillis,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    } else {
                        Text(
                            text = "00:00:00",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f),
                        )
                    }

                    if (isConnected) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "↓ ${app.querr.lumix.core.common.Formatters.formatSpeed(trafficStats.downloadSpeedBps)}  ·  ↑ ${app.querr.lumix.core.common.Formatters.formatSpeed(trafficStats.uploadSpeedBps)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    SelectedServerCard(
                        profile = uiState.selectedProfile,
                        isAutoSelect = uiState.autoSelectFastest,
                        trafficStats = trafficStats,
                        showSpeed = false,
                        onClick = onOpenServers,
                    )
                }
            }

            HomeLayoutStyle.DOCK_MINIMAL -> {
                // Variation 3: Power Button in Floating Dock — Minimalism: Header top + 2 compact blocks grouped at bottom
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
                    horizontalAlignment = Alignment.Start,
                ) {
                    Text(
                        text = "Lumix",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 4.dp),
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Block 1: Compact status + rolling-digit timer (exact same animation!)
                        TactileCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(statusDotColor),
                                    )
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }

                                val connectedState = uiState.vpnState as? VpnState.Connected
                                if (connectedState != null) {
                                    IsolatedSessionTimer(
                                        connectedSinceMillis = connectedState.connectedSinceMillis,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                } else {
                                    Text(
                                        text = "00:00:00",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                                    )
                                }
                            }
                        }

                        // Block 2: Selected Server Card directly above the Floating Dock (with ping + live speed)
                        SelectedServerCard(
                            profile = uiState.selectedProfile,
                            isAutoSelect = uiState.autoSelectFastest,
                            trafficStats = trafficStats,
                            showSpeed = isConnected,
                            onClick = onOpenServers,
                        )
                    }
                }
            }
        }
    }
    LumixFloatingToastHost(toastState = toastState)
    }

    if (pendingDeepLinkImport != null) {
        val pending = pendingDeepLinkImport!!
        AlertDialog(
            onDismissRequest = viewModel::onDismissDeepLinkImport,
            shape = RoundedCornerShape(28.dp),
            title = { Text(lumixTr("Подтвердите импорт", "Confirm import", "确认导入", "تأكيد الاستيراد")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Добавить подписку или конфигурацию из внешней ссылки lumix://?",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (!pending.name.isNullOrBlank()) {
                        Text(
                            text = "Название: ${pending.name}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        text = pending.url,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 4,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::onConfirmDeepLinkImport) {
                    Text(lumixTr("Импортировать", "Import", "导入", "استيراد"))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::onDismissDeepLinkImport) {
                    Text(lumixTr("Отмена", "Cancel", "取消", "إلغاء"))
                }
            },
        )
    }

    if (pendingTvTarget != null) {
        val options = remember(uiState.subscriptions, uiState.selectedProfile) {
            buildList {
                uiState.subscriptions.forEach { sub ->
                    add(Triple(sub.id, sub.name, sub.url))
                }
                if (isEmpty() && uiState.selectedProfile != null) {
                    val p = uiState.selectedProfile!!
                    add(Triple(p.id, p.name, p.rawUri))
                }
            }
        }
        var selectedIdx by remember(options) { mutableStateOf(0) }

        AlertDialog(
            onDismissRequest = { if (!isSendingToTv) viewModel.onDismissTvTransfer() },
            shape = RoundedCornerShape(28.dp),
            title = { Text(lumixTr("Отправить на Android TV", "Send to Android TV", "发送到 Android TV", "إرسال إلى Android TV")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ТВ найден по адресу ${pendingTvTarget!!.host}:${pendingTvTarget!!.port}. Выберите подписку для отправки:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (options.isEmpty()) {
                        Text(
                            text = "Сначала добавьте подписку или сервер на телефоне.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        options.forEachIndexed { idx, (_, title, _) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedIdx = idx }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = selectedIdx == idx,
                                    onClick = { selectedIdx = idx },
                                )
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val chosen = options.getOrNull(selectedIdx) ?: return@Button
                        viewModel.onConfirmSendToTv(url = chosen.third, name = chosen.second)
                    },
                    enabled = options.isNotEmpty() && !isSendingToTv,
                ) {
                    if (isSendingToTv) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text(lumixTr("Отправить", "Send", "发送", "إرسال"))
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::onDismissTvTransfer,
                    enabled = !isSendingToTv,
                ) {
                    Text(lumixTr("Отмена", "Cancel", "取消", "إلغاء"))
                }
            },
        )
    }
}

@Composable
private fun IsolatedConnectionHero(
    vpnState: VpnState,
    trafficStatsFlow: StateFlow<TrafficStats>,
    hasSelectedProfile: Boolean,
    onToggleClick: () -> Unit,
) {
    val stats by trafficStatsFlow.collectAsStateWithLifecycle()
    LumixConnectionHero(
        vpnState = vpnState,
        trafficStats = stats,
        hasSelectedProfile = hasSelectedProfile,
        onToggleClick = onToggleClick,
    )
}
