package app.querr.lumix.desktop.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import androidx.compose.ui.unit.dp
import app.querr.lumix.desktop.core.DesktopAppUpdateState
import app.querr.lumix.desktop.core.DesktopAvailableUpdate
import app.querr.lumix.desktop.core.DesktopDeepLinkParser
import app.querr.lumix.desktop.core.DesktopFormatters
import app.querr.lumix.desktop.core.DesktopQrCode
import app.querr.lumix.desktop.core.LUMIX_DESKTOP_VERSION
import app.querr.lumix.desktop.model.DesktopAppLanguage
import app.querr.lumix.desktop.model.DesktopCoreEngine
import app.querr.lumix.desktop.model.DesktopDynamicSource
import app.querr.lumix.desktop.model.DesktopHomeLayoutStyle
import app.querr.lumix.desktop.model.DesktopLumixTheme
import app.querr.lumix.desktop.model.DesktopPingType
import app.querr.lumix.desktop.model.DesktopRoutingMode
import app.querr.lumix.desktop.model.DesktopServerProfile
import app.querr.lumix.desktop.model.DesktopSubscription
import app.querr.lumix.desktop.model.DesktopTunnelMode
import app.querr.lumix.desktop.model.DesktopVpnState
import app.querr.lumix.desktop.platform.DesktopPlatform
import java.nio.charset.StandardCharsets

private sealed interface DesktopRoute {
    data class Tab(val tab: DesktopDockTab) : DesktopRoute
    data class SettingsSection(val section: DesktopSettingsSection) : DesktopRoute
    data object Themes : DesktopRoute
    data class ThemeEditor(val editing: DesktopLumixTheme?) : DesktopRoute
    data object SplitTunneling : DesktopRoute
    data object Logs : DesktopRoute
}

private sealed interface DesktopServersTab {
    val title: String
    data object All : DesktopServersTab { override val title: String = "Все" }
    data class Sub(val subscription: DesktopSubscription) : DesktopServersTab { override val title: String = subscription.name }
    data object Manual : DesktopServersTab { override val title: String = "Вручную" }
}

private val ServerRowShape = RoundedCornerShape(18.dp)

@Composable
fun LumixDesktopApp(
    viewModel: DesktopViewModel,
    singBoxPath: String?,
    xrayPath: String? = null,
) {
    val uiState by viewModel.uiState.collectAsState()
    val logs by viewModel.logs.collectAsState()
    val appUpdateState by viewModel.appUpdateState.collectAsState()
    val toastState = rememberDesktopToastState()
    var route by remember { mutableStateOf<DesktopRoute>(DesktopRoute.Tab(DesktopDockTab.HOME)) }
    var qrSharePayload by remember { mutableStateOf<Pair<String, String>?>(null) }
    var airShareSendPayload by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg -> toastState.show(msg) }
    }
    LaunchedEffect(route) {
        toastState.dismiss()
    }

    LumixDesktopTheme(
        activeTheme = uiState.activeTheme,
        appearanceMode = uiState.settings.appearanceMode,
        voidBlackEnabled = uiState.settings.voidBlackEnabled,
        useMonet = uiState.settings.useMonet,
        dynamicSource = uiState.settings.dynamicSource,
        dynamicWallpaperPath = uiState.settings.dynamicWallpaperPath,
        appLanguage = uiState.settings.appLanguage,
        wallpaperPath = uiState.effectiveWallpaperPath,
        wallpaperAlpha = uiState.effectiveWallpaperAlpha,
        appleTactileUi = uiState.settings.appleTactileUi,
    ) {
        if (!uiState.settings.onboardingCompleted) {
            Box(modifier = Modifier.fillMaxSize()) {
                DesktopOnboardingScreen(
                    uiState = uiState,
                    onSelectLanguage = viewModel::setAppLanguage,
                    onSelectRoutingMode = viewModel::setRoutingMode,
                    onSelectTheme = viewModel::selectTheme,
                    onSelectDynamicTheme = { viewModel.setUseMonet(true) },
                    onImportWithCallback = viewModel::importFromTextWithCallback,
                    onSetConnectOnOpen = viewModel::setConnectOnAppOpen,
                    onSetKillSwitch = viewModel::setKillSwitchEnabled,
                    onSetDiagnosticsOptIn = viewModel::setDiagnosticsOptIn,
                    onFinished = {
                        viewModel.setOnboardingCompleted(true)
                        route = DesktopRoute.Tab(DesktopDockTab.HOME)
                    },
                )
                DesktopFloatingToastHost(
                    toastState = toastState,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
            return@LumixDesktopTheme
        }

        val currentDockTab = when (val r = route) {
            is DesktopRoute.Tab -> r.tab
            is DesktopRoute.SettingsSection, DesktopRoute.Themes -> DesktopDockTab.SETTINGS
            else -> null
        }

        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = route,
                transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(
                        initialScale = 0.97f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )) togetherWith fadeOut(tween(150))
                },
            ) { current ->
                when (current) {
                    is DesktopRoute.Tab -> when (current.tab) {
                        DesktopDockTab.HOME -> MobileDashboardView(
                            uiState = uiState,
                            onToggleVpn = {
                                if (uiState.selectedProfile == null) {
                                    route = DesktopRoute.Tab(DesktopDockTab.SERVERS)
                                } else {
                                    viewModel.toggleConnection()
                                }
                            },
                            onOpenServers = { route = DesktopRoute.Tab(DesktopDockTab.SERVERS) },
                            onRefreshSub = viewModel::refreshSubscription,
                            onRoutingSelected = viewModel::setRoutingMode,
                        )
                        DesktopDockTab.SERVERS -> MobileServersView(
                            uiState = uiState,
                            onSelectProfile = {
                                viewModel.selectProfile(it)
                                route = DesktopRoute.Tab(DesktopDockTab.HOME)
                            },
                            onEnableAutoSelect = {
                                viewModel.enableAutoSelect()
                                route = DesktopRoute.Tab(DesktopDockTab.HOME)
                            },
                            onPingAll = viewModel::pingAll,
                            onToggleExclude = viewModel::toggleExcludeAutoSelect,
                            onDeleteProfile = viewModel::deleteProfile,
                            onRefreshSub = viewModel::refreshSubscription,
                            onRenameSub = viewModel::renameSubscription,
                            onDeleteSub = viewModel::deleteSubscription,
                            onShareQr = { title, payload -> qrSharePayload = title to payload },
                            onOpenAddScreen = { route = DesktopRoute.Tab(DesktopDockTab.ADD) },
                        )
                        DesktopDockTab.ADD -> MobileAddView(
                            uiState = uiState,
                            onImport = { text, name ->
                                if (DesktopDeepLinkParser.isLumixUri(text)) {
                                    viewModel.handleDeepLink(text)
                                } else {
                                    viewModel.importFromText(
                                        rawText = text,
                                        customName = name,
                                        onSuccessNavigate = { route = DesktopRoute.Tab(DesktopDockTab.SERVERS) },
                                    )
                                }
                            },
                            onNotify = viewModel::notifyMessage,
                        )
                        DesktopDockTab.SETTINGS -> DesktopSettingsBentoRoot(
                            uiState = uiState,
                            onOpenSection = { section ->
                                route = if (section == DesktopSettingsSection.APPEARANCE) {
                                    DesktopRoute.Themes
                                } else {
                                    DesktopRoute.SettingsSection(section)
                                }
                            },
                        )
                    }

                    is DesktopRoute.SettingsSection -> when (current.section) {
                        DesktopSettingsSection.APPEARANCE -> DesktopThemesScreen(
                            uiState = uiState,
                            onBack = { route = DesktopRoute.Tab(DesktopDockTab.SETTINGS) },
                            onSelectTheme = viewModel::selectTheme,
                            onSetAppearanceMode = viewModel::setAppearanceMode,
                            onSetVoidBlackEnabled = viewModel::setVoidBlackEnabled,
                            onSetUseMonet = viewModel::setUseMonet,
                            onSetDynamicSource = viewModel::setDynamicSource,
                            onPickDynamicImage = viewModel::setDynamicWallpaperImage,
                            onSetHomeLayoutStyle = viewModel::setHomeLayoutStyle,
                            onCreateTheme = { route = DesktopRoute.ThemeEditor(null) },
                            onEditTheme = { theme -> route = DesktopRoute.ThemeEditor(theme) },
                            onDeleteTheme = viewModel::deleteCustomTheme,
                            onExportTheme = viewModel::exportTheme,
                            onImportTheme = viewModel::importTheme,
                            onSetWallpaper = viewModel::setGlobalWallpaper,
                            onClearWallpaper = viewModel::clearGlobalWallpaper,
                            onWallpaperAlphaChange = viewModel::setGlobalWallpaperAlpha,
                            onSetAppleTactileUi = viewModel::setAppleTactileUi,
                        )
                        DesktopSettingsSection.ROUTING -> DesktopRoutingSettingsScreen(
                            uiState = uiState,
                            onBack = { route = DesktopRoute.Tab(DesktopDockTab.SETTINGS) },
                            onSelectRoutingMode = viewModel::setRoutingMode,
                            onOpenSplitTunneling = { route = DesktopRoute.SplitTunneling },
                        )
                        DesktopSettingsSection.CORE -> DesktopCoreSettingsScreen(
                            uiState = uiState,
                            onBack = { route = DesktopRoute.Tab(DesktopDockTab.SETTINGS) },
                            onSetCoreEngine = viewModel::setCoreEngine,
                            onSetTunnelMode = viewModel::setTunnelMode,
                            onSetConnectOnOpen = viewModel::setConnectOnAppOpen,
                            onSetKillSwitch = viewModel::setKillSwitchEnabled,
                            onSetAllowLan = viewModel::setAllowLan,
                            localLanIpv4 = remember(uiState.settings.allowLan, uiState.vpnState) { viewModel.getLocalLanIpv4() },
                            onShareQr = { title, payload -> qrSharePayload = title to payload },
                            onCopyAddress = { viewModel.notifyCopied("Адрес прокси") },
                        )
                        DesktopSettingsSection.PING -> DesktopPingSettingsScreen(
                            uiState = uiState,
                            onBack = { route = DesktopRoute.Tab(DesktopDockTab.SETTINGS) },
                            onSetPingType = viewModel::setPingType,
                            onSetPingTimeout = viewModel::setPingTimeoutSeconds,
                            onSetPingTestUrl = viewModel::setPingTestUrl,
                            onSetPingOnOpen = viewModel::setPingOnAppOpen,
                        )
                        DesktopSettingsSection.SUBSCRIPTIONS -> DesktopSubscriptionsSettingsScreen(
                            uiState = uiState,
                            onBack = { route = DesktopRoute.Tab(DesktopDockTab.SETTINGS) },
                            onSetSubAutoUpdate = viewModel::setSubAutoUpdate,
                            onSetSubIntervalHours = viewModel::setSubUpdateIntervalHours,
                            onSetUpdateOnLaunch = viewModel::setUpdateSubOnLaunch,
                            onSetSubTimeout = viewModel::setSubRequestTimeoutSeconds,
                            onSetSendDeviceInfo = viewModel::setSendDeviceInfo,
                            onCopyHwid = { viewModel.notifyCopied("HWID") },
                        )
                        DesktopSettingsSection.LANGUAGE -> DesktopLanguageSettingsScreen(
                            currentLanguage = uiState.settings.appLanguage,
                            onBack = { route = DesktopRoute.Tab(DesktopDockTab.SETTINGS) },
                            onSelectLanguage = viewModel::setAppLanguage,
                        )
                        DesktopSettingsSection.SYSTEM -> DesktopSystemSettingsScreen(
                            uiState = uiState,
                            appUpdateState = appUpdateState,
                            onBack = { route = DesktopRoute.Tab(DesktopDockTab.SETTINGS) },
                            onSetAutoCheckUpdates = viewModel::setAutoCheckAppUpdates,
                            onCheckUpdates = viewModel::checkForAppUpdates,
                            onExportMacShortcuts = {
                                DesktopPlatform.exportMacOsShortcutScripts(DesktopPlatform.dataDir)
                                    .onSuccess { dir ->
                                        DesktopPlatform.openExternalUrl(dir.toURI().toString())
                                        viewModel.notifyMessage("Команды сохранены в ${dir.name}")
                                    }
                                    .onFailure { viewModel.notifyMessage(it.message ?: "Ошибка экспорта команд") }
                            },
                            onOpenMacShortcutsApp = { DesktopPlatform.openMacOsShortcutsApp() },
                        )
                        DesktopSettingsSection.DIAGNOSTICS -> DesktopDiagnosticsSettingsScreen(
                            uiState = uiState,
                            onBack = { route = DesktopRoute.Tab(DesktopDockTab.SETTINGS) },
                            onSetDiagnosticsOptIn = viewModel::setDiagnosticsOptIn,
                            onOpenLogs = { route = DesktopRoute.Logs },
                        )
                        DesktopSettingsSection.ABOUT -> DesktopAboutScreen(
                            language = uiState.settings.appLanguage,
                            appUpdateState = appUpdateState,
                            onBack = { route = DesktopRoute.Tab(DesktopDockTab.SETTINGS) },
                            onCheckUpdates = viewModel::checkForAppUpdates,
                            onReplayOnboarding = viewModel::replayOnboarding,
                            onNotify = viewModel::notifyMessage,
                        )
                    }

                    DesktopRoute.SplitTunneling -> DesktopSplitTunnelingScreen(
                        selectedApps = uiState.settings.splitTunnelApps,
                        allowListMode = uiState.settings.splitTunnelAllowListMode,
                        loadRunningProcesses = viewModel::getRunningProcesses,
                        onAllowListModeChange = viewModel::setSplitTunnelAllowListMode,
                        onToggleApp = viewModel::toggleSplitTunnelApp,
                        onBack = { route = DesktopRoute.SettingsSection(DesktopSettingsSection.ROUTING) },
                    )

                    DesktopRoute.Themes -> DesktopThemesScreen(
                        uiState = uiState,
                        onBack = { route = DesktopRoute.Tab(DesktopDockTab.SETTINGS) },
                        onSelectTheme = viewModel::selectTheme,
                        onSetAppearanceMode = viewModel::setAppearanceMode,
                        onSetVoidBlackEnabled = viewModel::setVoidBlackEnabled,
                        onSetUseMonet = viewModel::setUseMonet,
                        onSetDynamicSource = viewModel::setDynamicSource,
                        onPickDynamicImage = viewModel::setDynamicWallpaperImage,
                        onSetHomeLayoutStyle = viewModel::setHomeLayoutStyle,
                        onCreateTheme = { route = DesktopRoute.ThemeEditor(null) },
                        onEditTheme = { theme -> route = DesktopRoute.ThemeEditor(theme) },
                        onDeleteTheme = viewModel::deleteCustomTheme,
                        onExportTheme = viewModel::exportTheme,
                        onImportTheme = viewModel::importTheme,
                        onSetWallpaper = viewModel::setGlobalWallpaper,
                        onClearWallpaper = viewModel::clearGlobalWallpaper,
                        onWallpaperAlphaChange = viewModel::setGlobalWallpaperAlpha,
                        onSetAppleTactileUi = viewModel::setAppleTactileUi,
                    )

                    is DesktopRoute.ThemeEditor -> DesktopThemeEditorScreen(
                        initialTheme = current.editing,
                        existingCustomCount = uiState.settings.customThemes.size,
                        onBack = { route = DesktopRoute.Themes },
                        onPickWallpaper = viewModel::copyThemeWallpaper,
                        onExportDraft = viewModel::exportTheme,
                        onImportIntoDraft = viewModel::decodeThemeForEditor,
                        onSave = viewModel::saveCustomTheme,
                    )

                    DesktopRoute.Logs -> MobileLogsView(
                        logs = logs,
                        coreEngine = uiState.settings.coreEngine,
                        onBack = { route = DesktopRoute.SettingsSection(DesktopSettingsSection.DIAGNOSTICS) },
                        onClear = viewModel::clearLogs,
                    )
                }
            }

            uiState.unsupportedXrayProfilePrompt?.let { promptProfile ->
                AlertDialog(
                    onDismissRequest = viewModel::dismissUnsupportedXrayPrompt,
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    title = {
                        Text(
                            text = "Требуется ядро sing-box",
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    text = {
                        Text(
                            text = "Выбранный движок Xray (Бета) нативно не поддерживает протокол ${promptProfile.protocolBadge} («${promptProfile.name}»).\n\nПереключиться на основное рекомендуемое ядро sing-box и подключиться?",
                        )
                    },
                    confirmButton = {
                        Button(onClick = viewModel::switchToSingBoxAndConnect) {
                            Text("Переключить на sing-box")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = viewModel::dismissUnsupportedXrayPrompt) {
                            Text("Отмена")
                        }
                    },
                )
            }

            val pendingImport = uiState.pendingDeepLinkImport
            if (pendingImport != null) {
                AlertDialog(
                    onDismissRequest = viewModel::dismissDeepLinkImport,
                    icon = { Icon(Icons.Rounded.Download, contentDescription = null) },
                    title = { Text("Подтвердите импорт") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Добавить подписку или конфигурацию из внешней ссылки?",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            if (!pendingImport.name.isNullOrBlank()) {
                                Text(
                                    text = "Название: ${pendingImport.name}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = pendingImport.url,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.confirmDeepLinkImport {
                                    route = DesktopRoute.Tab(DesktopDockTab.HOME)
                                }
                            },
                        ) {
                            Text(LumixDesktopStrings.importAction)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = viewModel::dismissDeepLinkImport) {
                            Text(LumixDesktopStrings.cancel)
                        }
                    },
                )
            }

            val activeQr = qrSharePayload
            if (activeQr != null) {
                DesktopQrShareDialog(
                    title = activeQr.first,
                    payload = activeQr.second,
                    onCopy = { viewModel.notifyCopied("Ссылка") },
                    onNotify = viewModel::notifyMessage,
                    onSendByAir = { shareTitle, shareData, shareType ->
                        qrSharePayload = null
                        airShareSendPayload = Triple(shareTitle, shareData, shareType)
                    },
                    onDismiss = { qrSharePayload = null },
                )
            }

            val activeAirSend = airShareSendPayload
            if (activeAirSend != null) {
                val isTunActive = uiState.vpnState is DesktopVpnState.Connected &&
                    uiState.settings.tunnelMode == DesktopTunnelMode.TUN
                DesktopAirShareSendDialog(
                    title = activeAirSend.first,
                    data = activeAirSend.second,
                    type = activeAirSend.third,
                    isTunActive = isTunActive,
                    onDismiss = { airShareSendPayload = null },
                )
            }

            DesktopAppUpdateDialogHost(
                updateState = appUpdateState,
                onStartDownload = viewModel::startAppUpdate,
                onCancelDownload = viewModel::cancelAppUpdate,
                onDismiss = viewModel::dismissAppUpdate,
            )

            AnimatedVisibility(
                visible = currentDockTab != null,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ) { it } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(150)),
            ) {
                DesktopBottomNavigation(
                    selectedTab = currentDockTab ?: DesktopDockTab.HOME,
                    onTabSelected = { tab -> route = DesktopRoute.Tab(tab) },
                    showCenterPowerButton = uiState.settings.homeLayoutStyle == DesktopHomeLayoutStyle.DOCK_MINIMAL,
                    vpnState = uiState.vpnState,
                    onToggleVpn = {
                        if (uiState.selectedProfile == null) {
                            route = DesktopRoute.Tab(DesktopDockTab.SERVERS)
                        } else {
                            viewModel.toggleConnection()
                        }
                    },
                )
            }

            DesktopFloatingToastHost(
                toastState = toastState,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }
}

/**
 * 1:1 port of Android's `DashboardScreen.kt`.
 */
@Composable
private fun MobileDashboardView(
    uiState: DesktopUiState,
    onToggleVpn: () -> Unit,
    onOpenServers: () -> Unit,
    onRefreshSub: (String) -> Unit,
    onRoutingSelected: (DesktopRoutingMode) -> Unit,
) {
    val scaffoldBg = if (LumixDesktopStyle.hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.surface
    val layoutStyle = uiState.settings.homeLayoutStyle
    val isConnected = uiState.vpnState is DesktopVpnState.Connected
    val isConnecting = uiState.vpnState is DesktopVpnState.Connecting
    val connectedSince = (uiState.vpnState as? DesktopVpnState.Connected)?.connectedSinceMs
    val s = LumixDesktopStrings
    val statusLabel = when (val st = uiState.vpnState) {
        is DesktopVpnState.Connected -> s.connected
        is DesktopVpnState.Connecting -> s.connecting
        is DesktopVpnState.Error -> st.message
        DesktopVpnState.Disconnected -> s.disconnected
    }

    Scaffold(containerColor = scaffoldBg) { innerPadding ->
        when (layoutStyle) {
            DesktopHomeLayoutStyle.CLASSIC -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 120.dp),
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
                            DesktopSubscriptionSummaryCard(
                                subscription = activeSub,
                                isRefreshing = uiState.isRefreshing,
                                onRefresh = { onRefreshSub(activeSub.id) },
                            )
                        }

                        DesktopSelectedServerCard(
                            profile = uiState.selectedProfile,
                            isAutoSelect = uiState.settings.autoSelectFastest,
                            onClick = onOpenServers,
                        )

                        DesktopConnectionHero(
                            vpnState = uiState.vpnState,
                            trafficStats = uiState.trafficStats,
                            hasSelectedProfile = uiState.selectedProfile != null,
                            onToggleClick = onToggleVpn,
                        )
                    }
                }
            }

            DesktopHomeLayoutStyle.CENTER_BUTTON -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 118.dp),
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

                    val btnColor = when {
                        isConnected -> MaterialTheme.colorScheme.primary
                        isConnecting -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    }
                    val btnTint = when {
                        isConnected -> MaterialTheme.colorScheme.onPrimary
                        isConnecting -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    val isMonet = LumixDesktopStyle.isMonetActive
                    val morphAmount by animateFloatAsState(
                        targetValue = if (isMonet && isConnected) 1f else if (isMonet && isConnecting) 0.48f else 0f,
                        animationSpec = spring(dampingRatio = 0.68f, stiffness = 220f),
                        label = "desktopConnectMorph",
                    )
                    val haloScale by animateFloatAsState(
                        targetValue = if (isConnected) 1.0f else if (isConnecting) 0.96f else 0.80f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 200f),
                        label = "desktopConnectHaloScale",
                    )
                    val haloAlpha by animateFloatAsState(
                        targetValue = if (isConnected) 0.22f else if (isConnecting) 0.10f else 0f,
                        animationSpec = tween(320),
                        label = "desktopConnectHaloAlpha",
                    )
                    val dInf = rememberInfiniteTransition(label = "desktopConnectMotion")
                    val dSpin by dInf.animateFloat(
                        initialValue = 0f,
                        targetValue = if (isConnected || isConnecting) 360f else 0f,
                        animationSpec = infiniteRepeatable(tween(if (isMonet) 22000 else 18000, easing = LinearEasing), RepeatMode.Restart),
                        label = "desktopConnectSpin",
                    )
                    val dPulse by dInf.animateFloat(
                        initialValue = if (isConnected) 0.985f else 1f,
                        targetValue = if (isConnected) 1.035f else 1f,
                        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                        label = "desktopConnectPulse",
                    )
                    val dOrbit by dInf.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
                        label = "desktopConnectOrbit",
                    )
                    val dCookiePath = { cx: Float, cy: Float, r: Float, amp: Float, rotDeg: Float ->
                        val p = Path()
                        val rot = rotDeg * (PI.toFloat() / 180f)
                        val steps = 144
                        for (i in 0..steps) {
                            val t = (i.toFloat() / steps) * (2f * PI.toFloat())
                            val w = cos(12 * (t - rot))
                            val rr = r * (1f + amp * sign(w) * abs(w).pow(0.78f))
                            val x = cx + rr * cos(t)
                            val y = cy + rr * sin(t)
                            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                        }
                        p.close()
                        p
                    }
                    val dBtnShape: Shape = if (morphAmount > 0.01f) {
                        object : Shape {
                            override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
                                val r = (minOf(size.width, size.height) / 2f) * (1f - 0.082f * morphAmount * 0.65f)
                                return Outline.Generic(dCookiePath(size.width / 2f, size.height / 2f, r, 0.082f * morphAmount, dSpin))
                            }
                        }
                    } else {
                        CircleShape
                    }
                    val dOrbitColor = MaterialTheme.colorScheme.primary
                    val dTopColor = lerp(btnColor, Color.White, 0.16f)
                    val dBottomColor = lerp(btnColor, Color.Black, 0.12f)
                    val dRimColor = if (LocalDesktopAppleTactileUi.current) {
                        lerp(btnColor, Color.White, 0.30f)
                    } else {
                        btnColor.copy(alpha = 0.85f)
                    }
                    Box(modifier = Modifier.size(196.dp), contentAlignment = Alignment.Center) {
                        if (haloAlpha > 0.01f) {
                            Canvas(
                                modifier = Modifier
                                    .size(190.dp)
                                    .graphicsLayer {
                                        scaleX = haloScale * dPulse
                                        scaleY = haloScale * dPulse
                                    },
                            ) {
                                val hp = dCookiePath(
                                    size.width / 2f,
                                    size.height / 2f,
                                    (size.minDimension / 2f) * 0.90f,
                                    if (isMonet) 0.04f else 0.075f,
                                    if (isMonet) -dSpin else dSpin,
                                )
                                drawPath(hp, btnColor.copy(alpha = haloAlpha))
                                drawPath(hp, btnColor.copy(alpha = haloAlpha * 1.9f), style = Stroke(width = 1.4.dp.toPx()))
                            }
                        }
                        if (isConnecting) {
                            Canvas(modifier = Modifier.size(180.dp)) {
                                val strokePx = 3.dp.toPx()
                                val pad = strokePx / 2f
                                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                drawArc(dOrbitColor.copy(alpha = 0.16f), 0f, 360f, false, Offset(pad, pad), arcSize, style = Stroke(strokePx))
                                drawArc(dOrbitColor, dOrbit, 108f, false, Offset(pad, pad), arcSize, style = Stroke(strokePx, cap = StrokeCap.Round))
                                drawArc(dOrbitColor.copy(alpha = 0.50f), dOrbit + 180f, 44f, false, Offset(pad, pad), arcSize, style = Stroke(strokePx, cap = StrokeCap.Round))
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(154.dp)
                                .shadow(
                                    elevation = if (isConnected) 14.dp else 8.dp,
                                    shape = dBtnShape,
                                    ambientColor = btnColor,
                                    spotColor = btnColor,
                                )
                                .clip(dBtnShape)
                                .background(Brush.verticalGradient(listOf(dTopColor, dBottomColor)))
                                .border(1.5.dp, dRimColor, dBtnShape)
                                .clickable(enabled = !isConnecting, onClick = onToggleVpn),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isConnecting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(46.dp),
                                    strokeWidth = 3.5.dp,
                                    color = btnTint,
                                )
                            } else {
                                AnimatedContent(
                                    targetState = isConnected,
                                    transitionSpec = {
                                        (fadeIn(tween(220)) + scaleIn(spring(dampingRatio = 0.65f, stiffness = 380f), initialScale = 0.72f)) togetherWith
                                            (fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.78f))
                                    },
                                    label = "desktopConnectIconSwap",
                                ) { connected ->
                                    Icon(
                                        imageVector = if (connected) Icons.Rounded.Shield else Icons.Rounded.PowerSettingsNew,
                                        contentDescription = "Подключить / отключить",
                                        tint = btnTint,
                                        modifier = Modifier.size(58.dp),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    val dStatusDotColor = when {
                        isConnected -> LumixDesktopStyle.extendedColors.connected
                        isConnecting -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(dStatusDotColor),
                        )
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    if (connectedSince != null) {
                        DesktopRollingSessionTimer(
                            connectedSinceMillis = connectedSince,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    } else {
                        Text(
                            text = "00:00:00",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        )
                    }

                    if (isConnected) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "↓ ${DesktopFormatters.formatSpeed(uiState.trafficStats.downloadSpeedBps)}  ·  ↑ ${DesktopFormatters.formatSpeed(uiState.trafficStats.uploadSpeedBps)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    DesktopSelectedServerCard(
                        profile = uiState.selectedProfile,
                        isAutoSelect = uiState.settings.autoSelectFastest,
                        onClick = onOpenServers,
                    )
                }
            }

            DesktopHomeLayoutStyle.DOCK_MINIMAL -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 118.dp),
                    horizontalAlignment = Alignment.Start,
                ) {
                    Text(
                        text = "Lumix",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        TactileCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isConnected) LumixDesktopStyle.extendedColors.connected else MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (isConnected) {
                                        Text(
                                            text = "↓ ${DesktopFormatters.formatSpeed(uiState.trafficStats.downloadSpeedBps)} · ↑ ${DesktopFormatters.formatSpeed(uiState.trafficStats.uploadSpeedBps)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (connectedSince != null) {
                                    DesktopRollingSessionTimer(
                                        connectedSinceMillis = connectedSince,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                } else {
                                    Text(
                                        text = "00:00:00",
                                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                    )
                                }
                            }
                        }

                        DesktopSelectedServerCard(
                            profile = uiState.selectedProfile,
                            isAutoSelect = uiState.settings.autoSelectFastest,
                            onClick = onOpenServers,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 1:1 port of Android's `ServersScreen.kt` (with a button next to each server instead of swipe to toggle auto-select exclusion).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MobileServersView(
    uiState: DesktopUiState,
    onSelectProfile: (String) -> Unit,
    onEnableAutoSelect: () -> Unit,
    onPingAll: (String?, Boolean) -> Unit,
    onToggleExclude: (String, String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onRefreshSub: (String) -> Unit,
    onRenameSub: (String, String) -> Unit = { _, _ -> },
    onDeleteSub: (String) -> Unit,
    onShareQr: (title: String, payload: String) -> Unit,
    onOpenAddScreen: () -> Unit,
) {
    val listState = rememberLazyListState()
    val isListScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
    }

    val hasManualProfiles = remember(uiState.profiles) {
        uiState.profiles.any { it.subscriptionId == null }
    }
    val tabs = remember(uiState.subscriptions, hasManualProfiles) {
        buildList {
            add(DesktopServersTab.All)
            uiState.subscriptions.forEach { add(DesktopServersTab.Sub(it)) }
            if (hasManualProfiles) add(DesktopServersTab.Manual)
        }
    }

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var sortByPing by remember { mutableStateOf(false) }
    var renameSubTarget by remember { mutableStateOf<DesktopSubscription?>(null) }
    var renameSubDraft by remember { mutableStateOf("") }
    val safeTabIndex = selectedTabIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))
    val activeTab = tabs.getOrElse(safeTabIndex) { DesktopServersTab.All }

    val filteredProfiles = remember(uiState.profiles, activeTab, searchQuery, sortByPing) {
        val byTab = when (activeTab) {
            DesktopServersTab.All -> uiState.profiles
            is DesktopServersTab.Sub -> uiState.profiles.filter { it.subscriptionId == activeTab.subscription.id }
            DesktopServersTab.Manual -> uiState.profiles.filter { it.subscriptionId == null }
        }
        val q = searchQuery.trim().lowercase()
        val byQuery = if (q.isEmpty()) byTab else byTab.filter { p ->
            p.name.lowercase().contains(q) ||
                p.serverAddress.lowercase().contains(q) ||
                p.protocol.lowercase().contains(q)
        }
        if (!sortByPing) {
            byQuery
        } else {
            byQuery.sortedBy { p ->
                val ms = p.latencyMs
                when {
                    ms == null -> Int.MAX_VALUE - 1
                    ms < 0 -> Int.MAX_VALUE
                    else -> ms
                }
            }
        }
    }

    val activeSubId = (activeTab as? DesktopServersTab.Sub)?.subscription?.id
    val scaffoldBg = if (LumixDesktopStyle.hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.surface
    val barBg = if (LumixDesktopStyle.hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.surface

    Scaffold(
        containerColor = scaffoldBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = LumixDesktopStrings.tabServers,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                actions = {
                    FilledTonalIconButton(
                        onClick = { onPingAll(activeSubId, false) },
                        enabled = !uiState.isPinging && filteredProfiles.isNotEmpty(),
                    ) {
                        if (uiState.isPinging) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = "Пинг всех серверов",
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    FilledTonalIconButton(
                        onClick = { onPingAll(activeSubId, true) },
                        enabled = !uiState.isPinging && filteredProfiles.isNotEmpty(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Автовыбор лучшего узла",
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = barBg),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ),
        ) {
            // Search + sort by ping row (matches Android ServersScreen)
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    val s = LumixDesktopStrings
                    val ph = when {
                        s === DesktopStringsEn -> "Search server or protocol…"
                        s === DesktopStringsZh -> "搜索服务器或协议…"
                        s === DesktopStringsAr -> "ابحث عن خادم أو بروتوكول…"
                        else -> "Поиск сервера или протокола…"
                    }
                    Text(ph, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val s = LumixDesktopStrings
                val sortLabel = when {
                    s === DesktopStringsEn -> "By ping"
                    s === DesktopStringsZh -> "按延迟"
                    s === DesktopStringsAr -> "حسب البينغ"
                    else -> "По пингу"
                }
                FilterChip(
                    selected = sortByPing,
                    onClick = { sortByPing = !sortByPing },
                    label = { Text(sortLabel, maxLines = 1) },
                    leadingIcon = {
                        Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                )
            }

            if (tabs.size > 1) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    PrimaryScrollableTabRow(
                        selectedTabIndex = safeTabIndex,
                        containerColor = barBg,
                        edgePadding = 16.dp,
                        divider = {},
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            val tabLabel = when (tab) {
                                DesktopServersTab.All -> LumixDesktopStrings.all
                                DesktopServersTab.Manual -> LumixDesktopStrings.manual
                                is DesktopServersTab.Sub -> tab.subscription.name
                            }
                            Tab(
                                selected = index == safeTabIndex,
                                onClick = { selectedTabIndex = index },
                                text = {
                                    Text(
                                        text = tabLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }
            }

            if (activeTab is DesktopServersTab.Sub) {
                DesktopSubscriptionSummaryCard(
                    subscription = activeTab.subscription,
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = { onRefreshSub(activeTab.subscription.id) },
                    onRename = {
                        renameSubTarget = activeTab.subscription
                        renameSubDraft = activeTab.subscription.name
                    },
                    onDelete = {
                        onDeleteSub(activeTab.subscription.id)
                        selectedTabIndex = 0
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    val s = LumixDesktopStrings
                    TextButton(
                        onClick = {
                            val sub = activeTab.subscription
                            val qrTitle = when {
                                s === DesktopStringsEn -> "${s.qrDialogSubPrefix} \"${sub.name}\""
                                s === DesktopStringsZh -> "${s.qrDialogSubPrefix}「${sub.name}」"
                                else -> "${s.qrDialogSubPrefix} «${sub.name}»"
                            }
                            onShareQr(
                                qrTitle,
                                DesktopDeepLinkParser.buildImportUri(sub.url, sub.name),
                            )
                        },
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.shareQr)
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }

            if (isListScrolled) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                )
            }

            if (filteredProfiles.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp, vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Список серверов пуст",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Добавьте URL-подписку, вставьте ключ или импортируйте конфиг",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = onOpenAddScreen) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Добавить")
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = 112.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(
                        key = "auto_select_fastest_row",
                        contentType = "auto_select_row",
                    ) {
                        AutoSelectServerRow(
                            isSelected = uiState.settings.autoSelectFastest,
                            isPinging = uiState.isPinging,
                            activeProfileName = uiState.selectedProfile?.name,
                            activeLatencyMs = uiState.selectedProfile?.latencyMs,
                            onClick = onEnableAutoSelect,
                        )
                    }

                    items(
                        items = filteredProfiles,
                        key = { it.id },
                        contentType = { "server_row" },
                    ) { profile ->
                        val isSelected = !uiState.settings.autoSelectFastest && profile.id == uiState.selectedProfile?.id
                        val isExcluded = uiState.isExcludedFromAutoSelect(profile)
                        DedicatedServerRow(
                            profile = profile,
                            isSelected = isSelected,
                            isExcludedFromAutoSelect = isExcluded,
                            onClick = { onSelectProfile(profile.id) },
                            onToggleExclusion = { onToggleExclude(profile.id, profile.name) },
                            onShareQr = {
                                onShareQr(
                                    profile.name,
                                    DesktopDeepLinkParser.buildImportUri(profile.rawUri, profile.name),
                                )
                            },
                            onDelete = { onDeleteProfile(profile.id) },
                        )
                    }
                }
            }
        }
    }

    renameSubTarget?.let { target ->
        val s = LumixDesktopStrings
        val dlgTitle = when {
            s === DesktopStringsEn -> "Rename subscription"
            s === DesktopStringsZh -> "重命名订阅"
            s === DesktopStringsAr -> "إعادة تسمية الاشتراك"
            else -> "Переименовать подписку"
        }
        val fieldLabel = when {
            s === DesktopStringsEn -> "Name"
            s === DesktopStringsZh -> "名称"
            s === DesktopStringsAr -> "الاسم"
            else -> "Название"
        }
        val saveLabel = when {
            s === DesktopStringsEn -> "Save"
            s === DesktopStringsZh -> "保存"
            s === DesktopStringsAr -> "حفظ"
            else -> "Сохранить"
        }
        AlertDialog(
            onDismissRequest = { renameSubTarget = null },
            title = { Text(dlgTitle) },
            text = {
                OutlinedTextField(
                    value = renameSubDraft,
                    onValueChange = { renameSubDraft = it },
                    singleLine = true,
                    label = { Text(fieldLabel) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = renameSubDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            onRenameSub(target.id, trimmed)
                        }
                        renameSubTarget = null
                    },
                    enabled = renameSubDraft.isNotBlank(),
                ) { Text(saveLabel) }
            },
            dismissButton = {
                TextButton(onClick = { renameSubTarget = null }) { Text(s.cancel) }
            },
        )
    }
}

@Composable
private fun AutoSelectServerRow(
    isSelected: Boolean,
    isPinging: Boolean,
    activeProfileName: String?,
    activeLatencyMs: Int?,
    onClick: () -> Unit,
) {
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
    }
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant

    TactilePressable(
        onClick = onClick,
        enabled = !isPinging,
        shape = ServerRowShape,
        containerColor = containerColor,
        borderColor = borderColor,
        borderWidth = if (isSelected) 1.5.dp else 1.dp,
        watermark = TileWatermarkKind.SOFT_STAR_5,
        watermarkColor = MaterialTheme.colorScheme.primary,
        isActive = isSelected,
        phaseKey = "auto_select_row",
        watermarkSize = 84.dp,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                if (isPinging && isSelected) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = LumixDesktopStrings.autoSelect,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            val s = LumixDesktopStrings
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = s.autoSelect,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = if (isSelected && activeProfileName != null) {
                        "${s.autoPrefix} · $activeProfileName"
                    } else {
                        s.autoSelectDesc
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isSelected && activeLatencyMs != null) {
                Spacer(modifier = Modifier.width(8.dp))
                DesktopLatencyBadge(latencyMs = activeLatencyMs)
            }

            if (isSelected) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun DedicatedServerRow(
    profile: DesktopServerProfile,
    isSelected: Boolean,
    isExcludedFromAutoSelect: Boolean,
    onClick: () -> Unit,
    onToggleExclusion: () -> Unit,
    onShareQr: () -> Unit,
    onDelete: () -> Unit,
) {
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ServerRowShape)
            .background(containerColor)
            .then(
                if (isSelected) {
                    Modifier.border(width = 1.5.dp, color = borderColor, shape = ServerRowShape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            if (profile.countryFlag != null) {
                DesktopFlagIcon(profile.countryFlag, size = 40.dp)
            } else {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = profile.name,
                style = MaterialTheme.typography.bodyLarge.copy(
                    textDirection = TextDirection.Content,
                ),
                textAlign = TextAlign.Start,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${profile.protocolBadge} · ${profile.serverAddress}",
                style = MaterialTheme.typography.bodySmall.copy(
                    textDirection = TextDirection.Ltr,
                ),
                textAlign = TextAlign.Start,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                DesktopLatencyBadge(latencyMs = profile.latencyMs)

                // Button next to server (replacing touch swipe on Windows desktop)
                if (!profile.isInfoBanner) {
                    IconButton(
                        onClick = onShareQr,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = LumixDesktopStrings.shareQr,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    IconButton(
                        onClick = onToggleExclusion,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = if (isExcludedFromAutoSelect) {
                                Icons.Rounded.AutoAwesome
                            } else {
                                Icons.Rounded.VisibilityOff
                            },
                            contentDescription = if (isExcludedFromAutoSelect) "Вернуть в автовыбор" else "Исключить из автовыбора",
                            tint = if (isExcludedFromAutoSelect) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
            if (isExcludedFromAutoSelect) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Text(
                        text = LumixDesktopStrings.noAutoBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }
            }
        }

        if (isSelected) {
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Выбрано",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        } else if (profile.subscriptionId == null) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Удалить",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * 1:1 port of Android's `AddConnectionScreen.kt`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MobileAddView(
    uiState: DesktopUiState,
    onImport: (String, String?) -> Unit,
    onNotify: (String) -> Unit,
) {
    var inputText by remember { mutableStateOf("") }
    var customName by remember { mutableStateOf("") }
    var showAirShareReceive by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    val scaffoldBg = if (LumixDesktopStyle.hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.surface
    val barBg = if (LumixDesktopStyle.hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.surface

    Scaffold(
        containerColor = scaffoldBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = LumixDesktopStrings.tabAdd,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = barBg),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val s = LumixDesktopStrings
            val clipSubShort = when {
                s === DesktopStringsEn -> "Paste link"
                s === DesktopStringsZh -> "粘贴链接"
                s === DesktopStringsAr -> "لصق رابط"
                else -> "Вставить ссылку"
            }
            val qrClipSubShort = when {
                s === DesktopStringsEn -> "From image"
                s === DesktopStringsZh -> "从图片"
                s === DesktopStringsAr -> "من صورة"
                else -> "Из картинки"
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuickImportCard(
                    title = s.fromClipboard,
                    subtitle = clipSubShort,
                    icon = Icons.Rounded.ContentPaste,
                    watermark = TileWatermarkKind.CLOVER_4,
                    onClick = {
                        val text = clipboard.getText()?.text?.trim()
                        if (!text.isNullOrBlank()) {
                            inputText = text
                            onImport(text, null)
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )

                QuickImportCard(
                    title = s.fromFile,
                    subtitle = ".conf / .json / .txt",
                    icon = Icons.Rounded.FolderOpen,
                    watermark = TileWatermarkKind.PENTAGON,
                    onClick = {
                        val file = pickWindowsFile(s.pickConfigFile)
                        if (file != null && file.exists()) {
                            val raw = runCatching { file.readText(StandardCharsets.UTF_8) }.getOrNull()
                            if (!raw.isNullOrBlank()) {
                                inputText = raw
                                onImport(raw, null)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickImportCard(
                    title = s.qrClipboardShort,
                    subtitle = qrClipSubShort,
                    icon = Icons.Rounded.QrCodeScanner,
                    watermark = TileWatermarkKind.COOKIE_7,
                    onClick = {
                        val decoded = DesktopQrCode.decodeFromClipboard()
                        if (decoded != null) {
                            inputText = decoded
                            onImport(decoded, null)
                        } else {
                            onNotify(s.modalClipboardEmpty)
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                QuickImportCard(
                    title = s.qrFileShort,
                    subtitle = "PNG / JPG",
                    icon = Icons.Rounded.QrCode2,
                    watermark = TileWatermarkKind.FLOWER,
                    onClick = {
                        val imgFile = pickWindowsFile(s.qrFile, imageFilter = true)
                        if (imgFile != null && imgFile.exists()) {
                            val decoded = DesktopQrCode.decodeFromFile(imgFile)
                            if (decoded != null) {
                                inputText = decoded
                                onImport(decoded, null)
                            } else {
                                onNotify(s.qrGenerateError)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                val screenSubShort = when {
                    s === DesktopStringsEn -> "Screen capture"
                    s === DesktopStringsZh -> "屏幕识别"
                    s === DesktopStringsAr -> "لقطة شاشة"
                    else -> "Снимок экрана"
                }
                QuickImportCard(
                    title = s.qrScreenShort,
                    subtitle = screenSubShort,
                    icon = Icons.Rounded.ScreenshotMonitor,
                    watermark = TileWatermarkKind.GEM,
                    onClick = {
                        val decoded = DesktopQrCode.decodeFromScreen()
                        if (decoded != null) {
                            inputText = decoded
                            onImport(decoded, null)
                        } else {
                            onNotify(s.qrGenerateError)
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }

            // Full-width tactile "По воздуху" receiver tile between QR row and manual URL card
            TactilePressable(
                onClick = { showAirShareReceive = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(if (LumixDesktopStyle.isExpressive) 20.dp else 12.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                watermark = TileWatermarkKind.COOKIE_12,
                watermarkColor = MaterialTheme.colorScheme.onPrimaryContainer,
                isAccentSurface = true,
                phaseKey = "add_airshare",
                watermarkSize = 96.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TactileIconBadge(
                        icon = Icons.Rounded.WifiTethering,
                        size = 40.dp,
                        iconSize = 22.dp,
                        containerColor = MaterialTheme.colorScheme.primary,
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.airShareTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = s.airShareSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                    )
                }
            }

            if (showAirShareReceive) {
                val isTunActive = uiState.vpnState is DesktopVpnState.Connected &&
                    uiState.settings.tunnelMode == DesktopTunnelMode.TUN
                DesktopAirShareReceiveDialog(
                    isTunActive = isTunActive,
                    onAccepted = { payload ->
                        showAirShareReceive = false
                        inputText = payload.data
                        onImport(payload.data, payload.title.takeIf { it.isNotBlank() })
                    },
                    onDismiss = { showAirShareReceive = false },
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    ),
                shape = RoundedCornerShape(if (LumixDesktopStyle.isExpressive) 24.dp else 12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = s.linkOrConfigLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = s.linkOrConfigHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        label = { Text(s.urlOrKeyPlaceholder) },
                        singleLine = false,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                    )

                    if (inputText.trim().startsWith("http", ignoreCase = true)) {
                        OutlinedTextField(
                            value = customName,
                            onValueChange = { customName = it },
                            label = { Text(s.modalNameOptional) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                        )
                    }

                    val importEnabled = inputText.isNotBlank() && !uiState.isImporting
                    TactilePressable(
                        onClick = {
                            if (inputText.isNotBlank()) {
                                onImport(inputText, customName.takeIf { it.isNotBlank() })
                                inputText = ""
                                customName = ""
                            }
                        },
                        enabled = importEnabled,
                        shape = RoundedCornerShape(16.dp),
                        containerColor = if (importEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        borderColor = if (importEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant,
                        watermark = TileWatermarkKind.COOKIE_6,
                        watermarkColor = if (importEnabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        isAccentSurface = importEnabled,
                        phaseKey = "add_import_btn",
                        watermarkSize = 60.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (uiState.isImporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    val fg = if (importEnabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = fg,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = s.importAction,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = fg,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickImportCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    watermark: TileWatermarkKind = TileWatermarkKind.NONE,
) {
    TactilePressable(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(if (LumixDesktopStyle.isExpressive) 22.dp else 12.dp),
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        borderColor = MaterialTheme.colorScheme.outlineVariant,
        watermark = watermark,
        watermarkColor = MaterialTheme.colorScheme.onSecondaryContainer,
        phaseKey = title,
        watermarkSize = 68.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TactileIconBadge(
                icon = icon,
                size = 36.dp,
                iconSize = 19.dp,
                cornerRadius = 12.dp,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.42f),
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MobileSettingsView(
    uiState: DesktopUiState,
    appUpdateState: DesktopAppUpdateState,
    singBoxPath: String?,
    xrayPath: String?,
    onOpenThemes: () -> Unit,
    onOpenSplitTunneling: () -> Unit,
    onOpenLogs: () -> Unit,
    onSetHomeLayoutStyle: (DesktopHomeLayoutStyle) -> Unit,
    onSetAppLanguage: (DesktopAppLanguage) -> Unit,
    onSetKillSwitch: (Boolean) -> Unit,
    onSetDiagnosticsOptIn: (Boolean) -> Unit,
    onSetHapticsEnabled: (Boolean) -> Unit,
    onSetCoreEngine: (DesktopCoreEngine) -> Unit,
    onSetTunnelMode: (DesktopTunnelMode) -> Unit,
    onSetAllowLan: (Boolean) -> Unit,
    localLanIpv4: String?,
    onShareQr: (title: String, payload: String) -> Unit,
    onExportMacShortcuts: () -> Unit,
    onOpenMacShortcutsApp: () -> Unit,
    onSetSendDeviceInfo: (Boolean) -> Unit,
    onCopyHwid: () -> Unit,
    onSetPingType: (DesktopPingType) -> Unit,
    onSetPingTimeout: (Int) -> Unit,
    onSetPingTestUrl: (String) -> Unit,
    onSetPingOnOpen: (Boolean) -> Unit,
    onSetSubAutoUpdate: (Boolean) -> Unit,
    onSetSubIntervalHours: (Int) -> Unit,
    onSetUpdateOnLaunch: (Boolean) -> Unit,
    onSetConnectOnOpen: (Boolean) -> Unit,
    onSetSubTimeout: (Int) -> Unit,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onCheckUpdates: () -> Unit,
) {
    val corner = 22.dp
    val clipboard = LocalClipboardManager.current
    val settings = uiState.settings
    var pingUrlDraft by remember(settings.pingTestUrl) { mutableStateOf(settings.pingTestUrl) }
    var showHomeLayoutPicker by remember { mutableStateOf(false) }

    val splitTunnelPlaceholder = when {
        DesktopPlatform.isWindows -> "выберите .exe приложения"
        DesktopPlatform.isMacOs -> "выберите .app приложения"
        else -> "выберите приложения"
    }

    Scaffold(
        containerColor = if (LumixDesktopStyle.hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.surface,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Настройки", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)

            // Asymmetric Hero Bento Grid: 2 compact tiles on the left + 1 tall accent tile on the right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DesktopBentoTile(
                        onClick = { showHomeLayoutPicker = !showHomeLayoutPicker },
                        modifier = Modifier.fillMaxWidth().height(86.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        decorationShape = DesktopBentoShape.SQUIRCLE,
                        decorationColor = MaterialTheme.colorScheme.primary,
                    ) {
                        Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                            Icon(Icons.Rounded.Dashboard, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Column {
                                Text("Главный экран", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(settings.homeLayoutStyle.title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    DesktopBentoTile(
                        onClick = onOpenSplitTunneling,
                        modifier = Modifier.fillMaxWidth().height(86.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        decorationShape = DesktopBentoShape.CONCENTRIC_CIRCLES,
                        decorationColor = MaterialTheme.colorScheme.secondary,
                    ) {
                        Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxSize()) {
                            Icon(Icons.Rounded.Apps, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Column {
                                Text("Туннелирование", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = if (settings.splitTunnelApps.isEmpty()) splitTunnelPlaceholder
                                    else "${settings.splitTunnelApps.size} прил.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Tall accent tile on the right: Themes & Wallpapers
                DesktopBentoTile(
                    onClick = onOpenThemes,
                    modifier = Modifier.weight(1f).height(182.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                    decorationShape = DesktopBentoShape.STAR_4,
                    decorationColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                                Box(Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.tertiary))
                                Box(Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface))
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Темы и обои",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = if (settings.useMonet) "${uiState.activeTheme.name} · Monet" else uiState.activeTheme.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Expandable 3-variation Home Screen Layout Picker
            AnimatedVisibility(visible = showHomeLayoutPicker) {
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(corner),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Стиль главного экрана", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DesktopHomeLayoutStyle.entries.forEachIndexed { idx, style ->
                                val selected = settings.homeLayoutStyle == style
                                TactilePressable(
                                    onClick = { onSetHomeLayoutStyle(style) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp),
                                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    borderWidth = if (selected) 1.5.dp else 1.dp,
                                    contentPadding = PaddingValues(10.dp),
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Вариант ${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = style.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = "Ядро подключения",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp),
            )
            DesktopCoreEngine.entries.forEach { engineOption ->
                val selected = settings.coreEngine == engineOption
                TactilePressable(
                    onClick = { onSetCoreEngine(engineOption) },
                    shape = RoundedCornerShape(corner),
                    containerColor = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    borderWidth = if (selected) 1.5.dp else 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = engineOption.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (engineOption.isBeta) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                    ) {
                                        Text(
                                            text = "Бета",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Text(
                                            text = "По умолчанию",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = engineOption.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (selected) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            Text("Настройки пинга", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp))
            TactileCard(
                shape = RoundedCornerShape(corner),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SegmentedPillControl(
                        items = DesktopPingType.entries,
                        selectedItem = settings.pingType,
                        itemLabel = { it.title },
                        onItemSelected = onSetPingType,
                    )

                    Column {
                        Text(
                            text = "Таймаут пинга: ${settings.pingTimeoutSeconds} с",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        AppleSlider(
                            value = settings.pingTimeoutSeconds.toFloat(),
                            onValueChange = { onSetPingTimeout(it.toInt()) },
                            valueRange = 5f..15f,
                            steps = 9,
                        )
                    }

                    OutlinedTextField(
                        value = pingUrlDraft,
                        onValueChange = {
                            pingUrlDraft = it
                            onSetPingTestUrl(it)
                        },
                        label = { Text("URL проверки пинга") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null,
                        ) { onSetPingOnOpen(!settings.pingOnAppOpen) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Пинг при запуске", style = MaterialTheme.typography.titleSmall)
                            Text("Проверять задержку при открытии", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AppleSwitch(checked = settings.pingOnAppOpen, onCheckedChange = onSetPingOnOpen)
                    }
                }
            }

            Text("Настройки подписки", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp))
            TactileCard(
                shape = RoundedCornerShape(corner),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null,
                        ) { onSetSubAutoUpdate(!settings.subAutoUpdate) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Автообновление подписок", style = MaterialTheme.typography.titleSmall)
                            Text("Фоновое обновление по расписанию", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AppleSwitch(checked = settings.subAutoUpdate, onCheckedChange = onSetSubAutoUpdate)
                    }

                    if (settings.subAutoUpdate) {
                        Column {
                            Text(
                                text = "Интервал автообновления: каждые ${settings.subUpdateIntervalHours} ч",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            AppleSlider(
                                value = settings.subUpdateIntervalHours.toFloat(),
                                onValueChange = { onSetSubIntervalHours(it.toInt()) },
                                valueRange = 1f..72f,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null,
                        ) { onSetUpdateOnLaunch(!settings.updateSubOnLaunch) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Обновлять при запуске", style = MaterialTheme.typography.titleSmall)
                            Text("Загружать свежие серверы при старте", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AppleSwitch(checked = settings.updateSubOnLaunch, onCheckedChange = onSetUpdateOnLaunch)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null,
                        ) { onSetConnectOnOpen(!settings.connectOnAppOpen) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Подключаться при запуске", style = MaterialTheme.typography.titleSmall)
                            Text("Автоматически запускать VPN", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AppleSwitch(checked = settings.connectOnAppOpen, onCheckedChange = onSetConnectOnOpen)
                    }

                    Column {
                        Text(
                            text = "Таймаут запроса подписки: ${settings.subRequestTimeoutSeconds} с",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        AppleSlider(
                            value = settings.subRequestTimeoutSeconds.toFloat(),
                            onValueChange = { onSetSubTimeout(it.toInt()) },
                            valueRange = 5f..15f,
                            steps = 9,
                        )
                    }
                }
            }

            Text("Язык и поведение", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp))
            TactileCard(
                shape = RoundedCornerShape(corner),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("Язык интерфейса", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    }
                    SegmentedPillControl(
                        items = DesktopAppLanguage.entries,
                        selectedItem = settings.appLanguage,
                        itemLabel = { it.nativeName },
                        onItemSelected = onSetAppLanguage,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null,
                        ) { onSetKillSwitch(!settings.killSwitchEnabled) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Блокировка без VPN", style = MaterialTheme.typography.titleSmall)
                            Text("Блокировать трафик при обрыве туннеля", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AppleSwitch(checked = settings.killSwitchEnabled, onCheckedChange = onSetKillSwitch)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null,
                        ) { onSetHapticsEnabled(!settings.hapticsEnabled) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Виброотклик и тактильность", style = MaterialTheme.typography.titleSmall)
                            Text("Тактильная отдача при нажатии элементов", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AppleSwitch(checked = settings.hapticsEnabled, onCheckedChange = onSetHapticsEnabled)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null,
                        ) { onSetDiagnosticsOptIn(!settings.diagnosticsOptIn) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Анонимная диагностика", style = MaterialTheme.typography.titleSmall)
                            Text("Отчёты только при сбоях (без ключей и IP)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AppleSwitch(checked = settings.diagnosticsOptIn, onCheckedChange = onSetDiagnosticsOptIn)
                    }
                }
            }

            Text("Данные устройства", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp))
            TactileCard(
                shape = RoundedCornerShape(corner),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null,
                        ) { onSetSendDeviceInfo(!settings.sendDeviceInfo) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Передавать ID устройства", style = MaterialTheme.typography.titleSmall)
                            Text("Передавать x-hwid и ОС при обновлении", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AppleSwitch(checked = settings.sendDeviceInfo, onCheckedChange = onSetSendDeviceInfo)
                    }

                    val hwidText = settings.deviceHwid ?: "—"
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("HWID", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = hwidText,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(hwidText))
                                    onCopyHwid()
                                },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Скопировать HWID", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            Text("Режим подключения ${DesktopPlatform.osDisplayName}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp))
            DesktopTunnelMode.entries.forEach { mode ->
                val selected = settings.tunnelMode == mode
                Surface(
                    onClick = { onSetTunnelMode(mode) },
                    shape = RoundedCornerShape(corner),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(mode.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(mode.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Windows-only: Allow LAN proxy sharing
            if (DesktopPlatform.isWindows) {
                Text("Сеть (Windows)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp))
                Surface(
                    shape = RoundedCornerShape(corner),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onSetAllowLan(!settings.allowLan) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Раздача VPN по локальной сети (Allow LAN)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Открывает локальный прокси (0.0.0.0:${settings.mixedPort}) и правило Брандмауэра Windows",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            AppleSwitch(checked = settings.allowLan, onCheckedChange = onSetAllowLan)
                        }

                        if (settings.allowLan) {
                            val ipDisplay = localLanIpv4 ?: "IP не определён"
                            val proxyAddr = if (localLanIpv4 != null) "${localLanIpv4}:${settings.mixedPort}" else "127.0.0.1:${settings.mixedPort}"
                            val socksUri = "socks5://$proxyAddr#Lumix-LAN"
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Адрес для других устройств", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = "$ipDisplay : ${settings.mixedPort}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(proxyAddr))
                                            onCopyHwid()
                                        },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Копировать адрес", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onShareQr("Allow LAN ($proxyAddr)", socksUri) },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(Icons.Rounded.QrCode2, contentDescription = "QR для подключения", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // macOS-only: Apple Shortcuts (Команды) integration
            if (DesktopPlatform.isMacOs) {
                Text("Apple Shortcuts (Команды)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 4.dp))
                Surface(
                    shape = RoundedCornerShape(corner),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Управляйте Lumix через «Команды» (Shortcuts) и Siri с помощью URL-действий:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val shortcutActions = listOf(
                            "Подключить" to "lumix://connect",
                            "Отключить" to "lumix://disconnect",
                            "Переключить (Toggle)" to "lumix://toggle",
                        )
                        shortcutActions.forEach { (label, uri) ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                        Text(uri, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(uri))
                                            onCopyHwid()
                                        },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Копировать URL", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onExportMacShortcuts,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text("Создать скрипты", maxLines = 1)
                            }
                            Button(
                                onClick = onOpenMacShortcutsApp,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text("Открыть Команды", maxLines = 1)
                            }
                        }
                    }
                }
            }

            val activeEngineLabel = if (settings.coreEngine.isBeta) {
                "${settings.coreEngine.title} (Бета)"
            } else {
                settings.coreEngine.title
            }
            val activeBinaryAvailable = when (settings.coreEngine) {
                DesktopCoreEngine.SING_BOX -> singBoxPath != null
                DesktopCoreEngine.XRAY -> xrayPath != null
            }
            Surface(
                onClick = onOpenLogs,
                shape = RoundedCornerShape(corner),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Terminal, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Логи ядра $activeEngineLabel", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (activeBinaryAvailable) {
                                "${settings.coreEngine.binaryName} готов · данные в ${DesktopPlatform.storageDisplayPath}"
                            } else {
                                "${settings.coreEngine.binaryName} не найден"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Text(
                text = "О приложении",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp),
            )
            Surface(
                shape = RoundedCornerShape(corner),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Lumix $LUMIX_DESKTOP_VERSION", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "Ядро: $activeEngineLabel · ${DesktopPlatform.osArchBadge}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSetAutoCheckUpdates(!settings.autoCheckAppUpdates) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Автопроверка обновлений", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Проверять выход новых версий при запуске",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        AppleSwitch(
                            checked = settings.autoCheckAppUpdates,
                            onCheckedChange = onSetAutoCheckUpdates,
                        )
                    }

                    val isCheckingUpdates = appUpdateState is DesktopAppUpdateState.Checking
                    val availableDesktopVer = (appUpdateState as? DesktopAppUpdateState.Available)?.update?.latestVersion
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = !isCheckingUpdates, onClick = onCheckUpdates)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isCheckingUpdates) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdateAlt,
                                contentDescription = "Проверить обновления",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Проверить обновления",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = when {
                                    isCheckingUpdates -> "Проверка новой версии…"
                                    availableDesktopVer != null -> "Доступна версия $availableDesktopVer — нажмите для установки"
                                    else -> "Нажмите для проверки актуальной версии"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (availableDesktopVer != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { openExternalUrlOnWindows(LUMIX_GITHUB_URL) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = GitHubMarkVector,
                            contentDescription = "GitHub",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Исходный код на GitHub",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = LUMIX_GITHUB_LABEL,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Открыть GitHub",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { openExternalUrlOnWindows(LUMIX_DONATION_URL) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Поддержать проект",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Поддержать проект",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = LUMIX_DONATION_LABEL,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Открыть DonationAlerts",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MobileLogsView(
    logs: List<String>,
    coreEngine: DesktopCoreEngine,
    onBack: () -> Unit,
    onClear: () -> Unit,
) {
    val s = LumixDesktopStrings
    val engineTitle = if (coreEngine.isBeta) "${coreEngine.title} (${s.betaBadge})" else coreEngine.title
    val logsTitle = when {
        s === DesktopStringsEn -> "$engineTitle Logs"
        s === DesktopStringsZh -> "$engineTitle 日志"
        s === DesktopStringsAr -> "سجلات $engineTitle"
        else -> "Логи $engineTitle"
    }
    val clearLabel = when {
        s === DesktopStringsEn -> "Clear"
        s === DesktopStringsZh -> "清除"
        s === DesktopStringsAr -> "مسح"
        else -> "Очистить"
    }
    val emptyLogsLabel = when {
        s === DesktopStringsEn -> "Logs will appear after connecting"
        s === DesktopStringsZh -> "连接后将显示日志"
        s === DesktopStringsAr -> "ستظهر السجلات بعد الاتصال"
        else -> "Логи появятся после подключения"
    }
    Scaffold(
        containerColor = if (LumixDesktopStyle.hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(logsTitle, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back) }
                },
                actions = {
                    OutlinedButton(onClick = onClear, modifier = Modifier.padding(end = 8.dp)) { Text(clearLabel) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { innerPadding ->
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(14.dp),
        ) {
            if (logs.isEmpty()) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text(emptyLogsLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(logs) { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopAppUpdateDialogHost(
    updateState: DesktopAppUpdateState,
    onStartDownload: (DesktopAvailableUpdate) -> Unit,
    onCancelDownload: () -> Unit,
    onDismiss: () -> Unit,
) {
    val activeUpdate: DesktopAvailableUpdate = when (updateState) {
        is DesktopAppUpdateState.Available -> {
            if (updateState.dismissed) return
            updateState.update
        }
        is DesktopAppUpdateState.Downloading -> updateState.update
        is DesktopAppUpdateState.Installing -> updateState.update
        is DesktopAppUpdateState.Error -> updateState.update ?: return
        else -> return
    }

    val isBusy = updateState is DesktopAppUpdateState.Downloading || updateState is DesktopAppUpdateState.Installing
    val canDismiss = !activeUpdate.isMandatory && !isBusy

    AlertDialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdateAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Доступно обновление Lumix",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    val sizePart = if (activeUpdate.sizeBytes > 0L) {
                        " · ${DesktopFormatters.formatBytes(activeUpdate.sizeBytes)}"
                    } else {
                        ""
                    }
                    Text(
                        text = "${activeUpdate.currentVersion} → ${activeUpdate.latestVersion}$sizePart",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                    ) {
                        Text(
                            text = activeUpdate.changelog,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                when (updateState) {
                    is DesktopAppUpdateState.Downloading -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (updateState.totalBytes > 0L) {
                                LinearProgressIndicator(
                                    progress = { updateState.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    strokeCap = StrokeCap.Round,
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    strokeCap = StrokeCap.Round,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                val dlText = if (updateState.totalBytes > 0L) {
                                    "${DesktopFormatters.formatBytes(updateState.downloadedBytes)} / ${DesktopFormatters.formatBytes(updateState.totalBytes)}"
                                } else {
                                    DesktopFormatters.formatBytes(updateState.downloadedBytes)
                                }
                                Text(
                                    text = dlText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (updateState.totalBytes > 0L) {
                                    Text(
                                        text = "${(updateState.progress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }

                    is DesktopAppUpdateState.Installing -> {
                        Text(
                            text = "Запуск тихого обновления и перезапуск Lumix…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    is DesktopAppUpdateState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = updateState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    else -> Unit
                }
            }
        },
        confirmButton = {
            when (updateState) {
                is DesktopAppUpdateState.Downloading -> {
                    TextButton(onClick = onCancelDownload) {
                        Text("Отменить")
                    }
                }
                is DesktopAppUpdateState.Installing -> {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.2.dp)
                }
                else -> {
                    Button(onClick = { onStartDownload(activeUpdate) }) {
                        Text(if (updateState is DesktopAppUpdateState.Error) "Повторить" else "Обновить и перезапустить")
                    }
                }
            }
        },
        dismissButton = {
            if (!isBusy) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (updateState is DesktopAppUpdateState.Error) {
                        TextButton(onClick = { openExternalUrlOnWindows(activeUpdate.releasePageUrl) }) {
                            Text("GitHub")
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    if (!activeUpdate.isMandatory) {
                        TextButton(onClick = onDismiss) {
                            Text("Позже")
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun DesktopQrShareDialog(
    title: String,
    payload: String,
    onCopy: () -> Unit,
    onNotify: (String) -> Unit,
    onSendByAir: (title: String, data: String, type: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LumixDesktopStrings
    val clipboard = LocalClipboardManager.current
    val qrBitmap = remember(payload) { DesktopQrCode.generateQrBitmap(payload, sizePx = 520) }
    val sourceUrl = remember(payload) {
        (DesktopDeepLinkParser.parse(payload) as? app.querr.lumix.desktop.core.DesktopDeepLinkCommand.Import)?.url ?: payload
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.QrCode2, contentDescription = null) },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (qrBitmap != null) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        tonalElevation = 2.dp,
                    ) {
                        Image(
                            bitmap = qrBitmap,
                            contentDescription = "QR-код",
                            modifier = Modifier
                                .padding(12.dp)
                                .size(200.dp),
                        )
                    }
                } else {
                    Text(
                        text = s.qrGenerateError,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Text(
                    text = s.qrDialogHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            clipboard.setText(AnnotatedString(sourceUrl))
                            onCopy()
                        },
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = sourceUrl,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = s.copy,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                DesktopTactilePressable(
                    onClick = {
                        val isSub = sourceUrl.startsWith("http", ignoreCase = true)
                        onSendByAir(title, sourceUrl, if (isSub) "subscription" else "uri")
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    borderColor = MaterialTheme.colorScheme.primary,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WifiTethering,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = s.airShareTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        val safeName = title.replace(Regex("[^a-zA-Z0-9а-яА-Я._-]"), "_").take(40).ifBlank { "lumix_share" }
                        val dest = pickWindowsFile(
                            title = "Сохранить подписку как JSON",
                            saveMode = true,
                            defaultFile = "${safeName}.json",
                        )
                        if (dest != null) {
                            runCatching {
                                fun esc(s: String) = s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
                                val jsonPayload = """
                                    {
                                      "lumixShare": true,
                                      "version": "$LUMIX_DESKTOP_VERSION",
                                      "title": "${esc(title)}",
                                      "url": "${esc(sourceUrl)}",
                                      "lumixUri": "${esc(payload)}"
                                    }
                                """.trimIndent() + "\n"
                                dest.writeText(jsonPayload, StandardCharsets.UTF_8)
                            }.onSuccess {
                                onNotify("${s.savedToPrefix} ${dest.name}")
                            }.onFailure { err ->
                                onNotify("${s.saveErrorPrefix} ${err.message ?: ""}")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.saveAsJson)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    clipboard.setText(AnnotatedString(sourceUrl))
                    onCopy()
                },
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(s.copy)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.close)
            }
        },
    )
}
