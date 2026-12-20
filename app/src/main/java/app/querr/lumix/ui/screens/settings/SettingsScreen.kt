package app.querr.lumix.ui.screens.settings

import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.querr.lumix.BuildConfig
import app.querr.lumix.R
import app.querr.lumix.core.common.AppLinks
import app.querr.lumix.core.update.AppUpdateState
import app.querr.lumix.data.local.datastore.LumixSettings
import app.querr.lumix.data.local.datastore.PingType
import app.querr.lumix.domain.model.AppLanguage
import app.querr.lumix.domain.model.HomeLayoutStyle
import app.querr.lumix.domain.model.RoutingMode
import app.querr.lumix.domain.model.SystemThemes
import app.querr.lumix.ui.components.AppleSlider
import app.querr.lumix.ui.components.AppleSwitch
import app.querr.lumix.ui.components.BentoDecoration
import app.querr.lumix.ui.components.BentoTile
import app.querr.lumix.ui.components.LumixFloatingToastHost
import app.querr.lumix.ui.components.LumixToastState
import app.querr.lumix.ui.components.SegmentedPillControl
import app.querr.lumix.ui.components.TactileCard
import app.querr.lumix.ui.components.TactileIconBadge
import app.querr.lumix.ui.components.TactilePillShape
import app.querr.lumix.ui.components.TactilePressable
import app.querr.lumix.ui.components.TileWatermarkKind
import app.querr.lumix.ui.components.rememberLumixToastState
import app.querr.lumix.ui.theme.LumixTheme
import app.querr.lumix.ui.theme.LumixUiStrings
import app.querr.lumix.ui.theme.tabular
import app.querr.lumix.vpn.LumixQuickSettingsTile
import kotlin.math.roundToInt

private enum class AndroidSettingsSection {
    ROUTING,
    CORE,
    PING,
    SUBSCRIPTIONS,
    LANGUAGE,
    SYSTEM,
    DIAGNOSTICS,
    ABOUT,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: (() -> Unit)? = null,
    onOpenSplitTunneling: () -> Unit,
    onOpenThemes: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val deviceIdentity by viewModel.deviceIdentity.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val toastState = rememberLumixToastState()
    var activeSection by remember { mutableStateOf<AndroidSettingsSection?>(null) }

    LaunchedEffect(Unit) {
        viewModel.updateMessages.collect { msg -> toastState.show(msg) }
    }
    LaunchedEffect(activeSection) {
        toastState.dismiss()
    }

    BackHandler(enabled = activeSection != null) {
        activeSection = null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = activeSection,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(
                    initialScale = 0.97f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )) togetherWith fadeOut(tween(150))
            },
            label = "settingsSectionTransition",
        ) { section ->
            when (section) {
                null -> AndroidSettingsBentoRoot(
                    settings = settings,
                    onNavigateBack = onNavigateBack,
                    onOpenAppearance = onOpenThemes,
                    onOpenSection = { activeSection = it },
                )
                AndroidSettingsSection.ROUTING -> AndroidRoutingSubScreen(
                    settings = settings,
                    onBack = { activeSection = null },
                    onSelectRoutingMode = viewModel::setRoutingMode,
                    onOpenSplitTunneling = onOpenSplitTunneling,
                )
                AndroidSettingsSection.CORE -> AndroidCoreSubScreen(
                    settings = settings,
                    toastState = toastState,
                    onBack = { activeSection = null },
                    viewModel = viewModel,
                )
                AndroidSettingsSection.PING -> AndroidPingSubScreen(
                    settings = settings,
                    onBack = { activeSection = null },
                    viewModel = viewModel,
                )
                AndroidSettingsSection.SUBSCRIPTIONS -> AndroidSubscriptionsSubScreen(
                    settings = settings,
                    hwid = deviceIdentity?.hwid ?: "—",
                    toastState = toastState,
                    onBack = { activeSection = null },
                    viewModel = viewModel,
                )
                AndroidSettingsSection.LANGUAGE -> AndroidLanguageSubScreen(
                    current = settings.appLanguage,
                    onBack = { activeSection = null },
                    onSelect = viewModel::setAppLanguage,
                )
                AndroidSettingsSection.SYSTEM -> AndroidSystemSubScreen(
                    settings = settings,
                    toastState = toastState,
                    onBack = { activeSection = null },
                    viewModel = viewModel,
                )
                AndroidSettingsSection.DIAGNOSTICS -> AndroidDiagnosticsSubScreen(
                    settings = settings,
                    onBack = { activeSection = null },
                    viewModel = viewModel,
                )
                AndroidSettingsSection.ABOUT -> AndroidAboutSubScreen(
                    language = settings.appLanguage,
                    updateState = updateState,
                    toastState = toastState,
                    onBack = { activeSection = null },
                    onCheckUpdates = viewModel::checkForAppUpdates,
                    onReplayOnboarding = viewModel::replayOnboarding,
                )
            }
        }

        LumixFloatingToastHost(toastState = toastState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AndroidSettingsBentoRoot(
    settings: LumixSettings,
    onNavigateBack: (() -> Unit)?,
    onOpenAppearance: () -> Unit,
    onOpenSection: (AndroidSettingsSection) -> Unit,
) {
    val s = LumixUiStrings
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val scaffoldBg = if (LumixTheme.hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.surface

    val activeTheme = remember(settings.activeThemeId, settings.customThemes) {
        SystemThemes.findById(settings.activeThemeId)
            ?: settings.customThemes.firstOrNull { it.id == settings.activeThemeId }
            ?: SystemThemes.systemAuto
    }
    val layoutShort = when (settings.homeLayoutStyle) {
        HomeLayoutStyle.CLASSIC -> "Панель"
        HomeLayoutStyle.CENTER_BUTTON -> "Центр"
        HomeLayoutStyle.DOCK_MINIMAL -> "Док"
    }
    val appearanceSubtitle = if (LumixTheme.isMonetActive) {
        "${activeTheme.name} · $layoutShort"
    } else {
        "${activeTheme.name} · $layoutShort"
    }

    val routingSubtitle = when (settings.routingMode) {
        RoutingMode.ALL_TRAFFIC -> "Весь трафик"
        RoutingMode.BYPASS_RU_AND_LAN -> "Обход РФ"
        RoutingMode.PER_APP -> "Приложения"
    }
    val pingSubtitle = "${settings.pingType.label} · ${settings.pingTimeoutSeconds} с"
    val subSubtitle = when {
        settings.subAutoUpdate && settings.sendDeviceInfo -> "Авто · HWID"
        settings.subAutoUpdate -> "Авто · ${settings.subUpdateIntervalHours} ч"
        settings.sendDeviceInfo -> "HWID вкл."
        else -> "Вручную"
    }
    val systemSubtitle = when {
        settings.hapticsEnabled && settings.autoConnectOnBoot -> "Вибро · Авто"
        settings.hapticsEnabled -> "Вибро вкл."
        else -> "Без вибро"
    }
    val diagSubtitle = if (settings.diagnosticsOptIn) "Сбои вкл." else "Логи · Сбои"

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = scaffoldBg,
        topBar = {
            LargeTopAppBar(
                title = { Text(s.settingsTitle) },
                navigationIcon = {
                    if (onNavigateBack != null) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Row 1: Asymmetric Hero Bento block (2 compact left + 1 tall accent right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AndroidBentoCompactTile(
                        title = s.secRouting,
                        subtitle = routingSubtitle,
                        icon = Icons.Rounded.AltRoute,
                        watermark = TileWatermarkKind.COOKIE_4,
                        onClick = { onOpenSection(AndroidSettingsSection.ROUTING) },
                        modifier = Modifier.fillMaxWidth().height(98.dp),
                    )
                    AndroidBentoCompactTile(
                        title = s.secCore,
                        subtitle = "sing-box · VPN",
                        icon = Icons.Rounded.Memory,
                        watermark = TileWatermarkKind.COOKIE_9,
                        onClick = { onOpenSection(AndroidSettingsSection.CORE) },
                        modifier = Modifier.fillMaxWidth().height(98.dp),
                    )
                }

                BentoTile(
                    onClick = onOpenAppearance,
                    modifier = Modifier.weight(1f).height(206.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                    watermark = TileWatermarkKind.SOFT_STAR_5,
                    decorationColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    isAccentSurface = true,
                    phaseKey = "android_settings_appearance",
                    watermarkSize = 114.dp,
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
                            TactileIconBadge(
                                icon = Icons.Rounded.Palette,
                                size = 36.dp,
                                iconSize = 19.dp,
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                                Box(Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.tertiary))
                                Box(Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface))
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = s.secAppearance,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = appearanceSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Row 2: Пинг + Подписки
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AndroidBentoCompactTile(
                    title = s.secPing,
                    subtitle = pingSubtitle,
                    icon = Icons.Rounded.Speed,
                    watermark = TileWatermarkKind.SOFT_BURST,
                    onClick = { onOpenSection(AndroidSettingsSection.PING) },
                    modifier = Modifier.weight(1f).height(100.dp),
                )
                AndroidBentoCompactTile(
                    title = s.secSubscriptions,
                    subtitle = subSubtitle,
                    icon = Icons.Rounded.RssFeed,
                    watermark = TileWatermarkKind.CLOVER_4,
                    onClick = { onOpenSection(AndroidSettingsSection.SUBSCRIPTIONS) },
                    modifier = Modifier.weight(1f).height(100.dp),
                )
            }

            // Row 3: Язык + Система и отклик
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AndroidBentoCompactTile(
                    title = s.secLanguage,
                    subtitle = settings.appLanguage.nativeName,
                    icon = Icons.Rounded.Language,
                    watermark = TileWatermarkKind.COOKIE_6,
                    onClick = { onOpenSection(AndroidSettingsSection.LANGUAGE) },
                    modifier = Modifier.weight(1f).height(100.dp),
                )
                AndroidBentoCompactTile(
                    title = s.secSystem,
                    subtitle = systemSubtitle,
                    icon = Icons.Rounded.Tune,
                    watermark = TileWatermarkKind.SUNNY,
                    onClick = { onOpenSection(AndroidSettingsSection.SYSTEM) },
                    modifier = Modifier.weight(1f).height(100.dp),
                )
            }

            // Row 4: Диагностика + О Lumix
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AndroidBentoCompactTile(
                    title = s.secDiagnostics,
                    subtitle = diagSubtitle,
                    icon = Icons.Rounded.BugReport,
                    watermark = TileWatermarkKind.PUFFY_DIAMOND,
                    onClick = { onOpenSection(AndroidSettingsSection.DIAGNOSTICS) },
                    modifier = Modifier.weight(1f).height(100.dp),
                )
                AndroidBentoCompactTile(
                    title = s.secAbout,
                    subtitle = "v${BuildConfig.VERSION_NAME}",
                    icon = Icons.Rounded.Shield,
                    watermark = TileWatermarkKind.COOKIE_12,
                    onClick = { onOpenSection(AndroidSettingsSection.ABOUT) },
                    modifier = Modifier.weight(1f).height(100.dp),
                )
            }
        }
    }
}

@Composable
private fun AndroidBentoCompactTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    watermark: TileWatermarkKind = TileWatermarkKind.NONE,
) {
    BentoTile(
        onClick = onClick,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        watermark = watermark,
        decorationColor = MaterialTheme.colorScheme.primary,
        phaseKey = title,
        watermarkSize = 84.dp,
        contentPadding = PaddingValues(start = 13.dp, end = 13.dp, top = 12.dp, bottom = 14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            TactileIconBadge(
                icon = icon,
                size = 32.dp,
                iconSize = 17.dp,
                cornerRadius = 10.dp,
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AndroidSubScreenScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    val bg = if (LumixTheme.hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.surface
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = bg,
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun AndroidRoutingSubScreen(
    settings: LumixSettings,
    onBack: () -> Unit,
    onSelectRoutingMode: (RoutingMode) -> Unit,
    onOpenSplitTunneling: () -> Unit,
) {
    var selectedRegion by remember { mutableStateOf("Россия") }

    AndroidSubScreenScaffold(title = "Маршрутизация", onBack = onBack) {
        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Режим маршрутизации", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                SegmentedPillControl(
                    items = RoutingMode.entries,
                    selectedItem = settings.routingMode,
                    itemLabel = {
                        when (it) {
                            RoutingMode.ALL_TRAFFIC -> "Весь трафик"
                            RoutingMode.BYPASS_RU_AND_LAN -> "РФ"
                            RoutingMode.PER_APP -> "Приложения"
                        }
                    },
                    onItemSelected = onSelectRoutingMode,
                )
            }
        }

        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Регион / пресет правил", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                SegmentedPillControl(
                    items = listOf("Россия", "Китай", "Иран", "Другая"),
                    selectedItem = selectedRegion,
                    itemLabel = { it },
                    onItemSelected = { region ->
                        selectedRegion = region
                        onSelectRoutingMode(
                            if (region == "Другая") RoutingMode.ALL_TRAFFIC else RoutingMode.BYPASS_RU_AND_LAN,
                        )
                    },
                )
            }
        }

        TactilePressable(
            onClick = onOpenSplitTunneling,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Apps, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Раздельное туннелирование", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = if (settings.splitTunnelPackages.isEmpty()) "Выбранные приложения"
                        else "${settings.splitTunnelPackages.size} прил.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        TactileCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = LumixTheme.extendedColors.surfaceAlt,
            contentPadding = PaddingValues(14.dp),
        ) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = "Обход локальной сети (Bypass LAN) активен автоматически — передача «По воздуху» работает даже при включённом VPN.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AndroidCoreSubScreen(
    settings: LumixSettings,
    toastState: LumixToastState,
    onBack: () -> Unit,
    viewModel: SettingsViewModel,
) {
    val context = LocalContext.current

    AndroidSubScreenScaffold(title = "Ядро и подключение", onBack = onBack) {
        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Ядро sing-box", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Встроенное ядро VPN с поддержкой VLESS Reality, Hysteria 2, TUIC, WireGuard, Trojan, VMess и Shadowsocks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsSwitchRow(
                    title = "Подключение при открытии",
                    subtitle = "Автоматически подключаться к последнему серверу",
                    checked = settings.connectOnAppOpen,
                    onCheckedChange = viewModel::setConnectOnAppOpen,
                )
                SettingsSwitchRow(
                    title = "Автозапуск при загрузке",
                    subtitle = "Запускать VPN после перезагрузки устройства",
                    checked = settings.autoConnectOnBoot,
                    onCheckedChange = viewModel::setAutoConnectOnBoot,
                )
                SettingsSwitchRow(
                    title = "Kill Switch",
                    subtitle = "Блокировать трафик при обрыве VPN-соединения",
                    checked = settings.killSwitchEnabled,
                    onCheckedChange = viewModel::setKillSwitchEnabled,
                )
            }
        }

        TactilePressable(
            onClick = {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_VPN_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
                    )
                }.onFailure {
                    toastState.show("Не удалось открыть системные настройки VPN")
                }
            },
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Постоянный VPN (Always-on)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Открыть системные настройки VPN Android", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun AndroidPingSubScreen(
    settings: LumixSettings,
    onBack: () -> Unit,
    viewModel: SettingsViewModel,
) {
    var pingUrlDraft by remember(settings.pingTestUrl) { mutableStateOf(settings.pingTestUrl) }
    var pingTimeoutSlider by remember(settings.pingTimeoutSeconds) { mutableFloatStateOf(settings.pingTimeoutSeconds.toFloat()) }

    AndroidSubScreenScaffold(title = "Пинг", onBack = onBack) {
        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Метод проверки", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                SegmentedPillControl(
                    items = PingType.entries,
                    selectedItem = settings.pingType,
                    itemLabel = { it.label },
                    onItemSelected = viewModel::setPingType,
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Тайм-аут пинга", style = MaterialTheme.typography.titleSmall)
                    Text("${pingTimeoutSlider.roundToInt()} сек", style = MaterialTheme.typography.labelLarge.tabular(), color = MaterialTheme.colorScheme.primary)
                }
                AppleSlider(
                    value = pingTimeoutSlider,
                    onValueChange = {
                        pingTimeoutSlider = it
                        viewModel.setPingTimeoutSeconds(it.roundToInt())
                    },
                    valueRange = 5f..15f,
                    steps = 9,
                )

                OutlinedTextField(
                    value = pingUrlDraft,
                    onValueChange = {
                        pingUrlDraft = it
                        viewModel.setPingTestUrl(it)
                    },
                    label = { Text("URL теста") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                SettingsSwitchRow(
                    title = "Пинг при открытии",
                    subtitle = "Проверять задержку серверов при запуске",
                    checked = settings.pingOnAppOpen,
                    onCheckedChange = viewModel::setPingOnAppOpen,
                )
            }
        }
    }
}

@Composable
private fun AndroidSubscriptionsSubScreen(
    settings: LumixSettings,
    hwid: String,
    toastState: LumixToastState,
    onBack: () -> Unit,
    viewModel: SettingsViewModel,
) {
    val clipboard = LocalClipboardManager.current
    var subIntervalSlider by remember(settings.subUpdateIntervalHours) { mutableFloatStateOf(settings.subUpdateIntervalHours.toFloat()) }
    var subTimeoutSlider by remember(settings.subRequestTimeoutSeconds) { mutableFloatStateOf(settings.subRequestTimeoutSeconds.toFloat()) }

    AndroidSubScreenScaffold(title = "Подписки", onBack = onBack) {
        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsSwitchRow(
                    title = "Автообновление подписок",
                    subtitle = "Фоновое обновление серверов по расписанию",
                    checked = settings.subAutoUpdate,
                    onCheckedChange = viewModel::setSubAutoUpdate,
                )
                if (settings.subAutoUpdate) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Интервал", style = MaterialTheme.typography.titleSmall)
                        Text("${subIntervalSlider.roundToInt()} ч", style = MaterialTheme.typography.labelLarge.tabular(), color = MaterialTheme.colorScheme.primary)
                    }
                    AppleSlider(
                        value = subIntervalSlider,
                        onValueChange = {
                            subIntervalSlider = it
                            viewModel.setSubUpdateIntervalHours(it.roundToInt())
                        },
                        valueRange = 1f..48f,
                        steps = 46,
                    )
                }
                SettingsSwitchRow(
                    title = "Обновление при открытии",
                    subtitle = "Загружать свежие серверы при запуске",
                    checked = settings.subUpdateOnAppOpen,
                    onCheckedChange = viewModel::setSubUpdateOnAppOpen,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Тайм-аут запроса", style = MaterialTheme.typography.titleSmall)
                    Text("${subTimeoutSlider.roundToInt()} сек", style = MaterialTheme.typography.labelLarge.tabular(), color = MaterialTheme.colorScheme.primary)
                }
                AppleSlider(
                    value = subTimeoutSlider,
                    onValueChange = {
                        subTimeoutSlider = it
                        viewModel.setSubRequestTimeoutSeconds(it.roundToInt())
                    },
                    valueRange = 5f..15f,
                    steps = 9,
                )
            }
        }

        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsSwitchRow(
                    title = "Отправлять HWID устройства",
                    subtitle = "Передавать модель, ОС и HWID при обновлении подписок",
                    checked = settings.sendDeviceInfo,
                    onCheckedChange = viewModel::setSendDeviceInfo,
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LumixTheme.extendedColors.surfaceAlt,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("HWID", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(hwid, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace), fontWeight = FontWeight.SemiBold)
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(hwid))
                            toastState.show("HWID скопирован")
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Копировать HWID", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = {
                            viewModel.regenerateHwid()
                            toastState.show("HWID обновлён")
                        }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Обновить HWID", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AndroidLanguageSubScreen(
    current: AppLanguage,
    onBack: () -> Unit,
    onSelect: (AppLanguage) -> Unit,
) {
    AndroidSubScreenScaffold(title = "Язык", onBack = onBack) {
        AppLanguage.entries.forEach { lang ->
            val selected = lang == current
            TactilePressable(
                onClick = { onSelect(lang) },
                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surfaceContainerLow,
                borderColor = if (selected) MaterialTheme.colorScheme.primary else LumixTheme.extendedColors.border,
                borderWidth = if (selected) 1.5.dp else 1.dp,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lang.nativeName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(if (lang.isRtl) "${lang.code.uppercase()} · RTL" else lang.code.uppercase(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (selected) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun AndroidSystemSubScreen(
    settings: LumixSettings,
    toastState: LumixToastState,
    onBack: () -> Unit,
    viewModel: SettingsViewModel,
) {
    val context = LocalContext.current

    AndroidSubScreenScaffold(title = "Система и отклик", onBack = onBack) {
        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            SettingsSwitchRow(
                title = "Виброотклик (Haptics)",
                subtitle = "Тактильная отдача при нажатии кнопок и тумблеров",
                checked = settings.hapticsEnabled,
                onCheckedChange = viewModel::setHapticsEnabled,
            )
        }

        TactilePressable(
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val sbm = context.getSystemService(StatusBarManager::class.java)
                    sbm?.requestAddTileService(
                        ComponentName(context, LumixQuickSettingsTile::class.java),
                        "Lumix",
                        Icon.createWithResource(context, R.drawable.ic_tile_lumix),
                        ContextCompat.getMainExecutor(context),
                    ) { resultCode ->
                        val msg = when (resultCode) {
                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "Плитка Lumix добавлена в шторку"
                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "Плитка Lumix уже в шторке"
                            else -> "Добавление плитки отменено"
                        }
                        toastState.show(msg)
                    }
                } else {
                    toastState.show("Откройте шторку → «Изменить» и добавьте плитку Lumix")
                }
            },
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Widgets, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Плитка быстрых настроек", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Добавить переключатель Lumix в шторку Android", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AndroidDiagnosticsSubScreen(
    settings: LumixSettings,
    onBack: () -> Unit,
    viewModel: SettingsViewModel,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val lastCrash = remember { app.querr.lumix.core.diagnostics.LumixCrashReporter.readLastCrash(context) }

    AndroidSubScreenScaffold(title = "Диагностика", onBack = onBack) {
        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            SettingsSwitchRow(
                title = "Анонимная диагностика сбоев",
                subtitle = "Отправлять технические отчёты только при багах/крашах (без ключей, ссылок подписок и IP)",
                checked = settings.diagnosticsOptIn,
                onCheckedChange = viewModel::setDiagnosticsOptIn,
            )
        }
        if (lastCrash != null) {
            TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "ID последнего сбоя",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = lastCrash.incidentId,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Укажите этот ID при обращении в поддержку.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { clipboard.setText(AnnotatedString(lastCrash.incidentId)) }) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Копировать ID",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AndroidAboutSubScreen(
    language: AppLanguage,
    updateState: AppUpdateState,
    toastState: LumixToastState,
    onBack: () -> Unit,
    onCheckUpdates: () -> Unit,
    onReplayOnboarding: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val isChecking = updateState is AppUpdateState.Checking

    val mainDescription = when (language) {
        AppLanguage.RU ->
            "Lumix — кроссплатформенный VPN-клиент для удобного подключения по вашим ключам, конфигурациям и подпискам. Поддерживает движки sing-box и Xray, популярные протоколы (VLESS, VMess, Trojan, Shadowsocks, Hysteria 2, TUIC, WireGuard, SOCKS5, HTTP), гибкую маршрутизацию и раздельное туннелирование, проверку пинга, передачу подписок по локальной сети («По воздуху») и темы оформления."
        AppLanguage.EN ->
            "Lumix is a cross-platform VPN client for connecting with your own keys, configs, and subscriptions. Supports sing-box and Xray cores, popular protocols (VLESS, VMess, Trojan, Shadowsocks, Hysteria 2, TUIC, WireGuard, SOCKS5, HTTP), flexible routing & split tunneling, ping checks, local network AirShare transfer, and custom themes."
        AppLanguage.ZH ->
            "Lumix 是一款跨平台 VPN 客户端，可使用您自己的密钥、配置和订阅轻松连接。支持 sing-box 和 Xray 核心、主流协议（VLESS、VMess、Trojan、Shadowsocks、Hysteria 2、TUIC、WireGuard、SOCKS5、HTTP）、灵活路由与分流、延迟测试、局域网隔空传输及主题定制。"
        AppLanguage.AR ->
            "Lumix هو عميل VPN متعدد المنصات للاتصال باستخدام مفاتيحك وإعداداتك واشتراكاتك الخاصة. يدعم محركي sing-box وXray والبروتوكولات الشائعة (VLESS وVMess وTrojan وShadowsocks وHysteria 2 وTUIC وWireGuard وSOCKS5 وHTTP) والتوجيه المرن والأنفاق المقسمة وفحص البينغ والنقل عبر الشبكة المحلية والسمات."
    }

    val importantNotice = when (language) {
        AppLanguage.RU ->
            "Важно: Lumix — это всего лишь VPN-клиент. У него нет собственных серверов, и он не предоставляет VPN-подписки — для подключения нужно добавить собственный ключ, конфиг или подписку."
        AppLanguage.EN ->
            "Important: Lumix is strictly a VPN client. It has no servers of its own and does not provide VPN subscriptions — you need to add your own key, config, or subscription to connect."
        AppLanguage.ZH ->
            "重要提示：Lumix 仅是一个 VPN 客户端，不提供任何自有服务器或订阅服务——您需要自行添加密钥、配置或订阅才能连接。"
        AppLanguage.AR ->
            "مهم: Lumix هو مجرد عميل VPN فقط. لا يملك خوادم خاصة به ولا يوفر اشتراكات VPN — تحتاج إلى إضافة مفتاحك أو إعدادك أو اشتراكك الخاص للاتصال."
    }

    fun openOrCopy(url: String, label: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
        }.onFailure {
            clipboard.setText(AnnotatedString(url))
            toastState.show("Ссылка $label скопирована")
        }
    }

    AndroidSubScreenScaffold(title = "О Lumix", onBack = onBack) {
        BentoTile(
            modifier = Modifier.fillMaxWidth().height(92.dp),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
            decoration = BentoDecoration.STAR,
            decorationColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(26.dp))
                    }
                    Column {
                        Text("Lumix", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("Версия ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                    }
                }
                TactilePressable(
                    onClick = onCheckUpdates,
                    enabled = !isChecking,
                    shape = TactilePillShape,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Обновления", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Text(mainDescription, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }

        TactileCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = LumixTheme.extendedColors.surfaceAlt,
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
            contentPadding = PaddingValues(15.dp),
        ) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text(importantNotice, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
            }
        }

        Text("Соцсети и поддержка автора", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

        AndroidAboutLinkTile(
            title = "Telegram",
            subtitle = "${AppLinks.TELEGRAM_HANDLE} — новости, обновления и связь",
            icon = Icons.AutoMirrored.Rounded.Send,
            onClick = { openOrCopy(AppLinks.TELEGRAM_URL, "Telegram") },
        )
        AndroidAboutLinkTile(
            title = "GitHub",
            subtitle = AppLinks.GITHUB_REPO_LABEL,
            icon = Icons.Rounded.Code,
            onClick = { openOrCopy(AppLinks.GITHUB_REPO_URL, "GitHub") },
        )
        AndroidAboutLinkTile(
            title = "Поддержать автора (DonationAlerts)",
            subtitle = AppLinks.DONATION_ALERTS_LABEL,
            icon = Icons.Rounded.Favorite,
            onClick = { openOrCopy(AppLinks.DONATION_ALERTS_URL, "DonationAlerts") },
        )

        Spacer(modifier = Modifier.height(4.dp))

        TactilePressable(
            onClick = onReplayOnboarding,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Пройти первоначальную настройку заново", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Запустить мастер настройки с первого шага", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun AndroidAboutLinkTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    TactilePressable(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        AppleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
