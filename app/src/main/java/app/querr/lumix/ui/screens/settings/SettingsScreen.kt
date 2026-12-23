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
import app.querr.lumix.ui.theme.lumixTr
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
        HomeLayoutStyle.CLASSIC -> lumixTr("Панель", "Panel", "面板", "لوحة")
        HomeLayoutStyle.CENTER_BUTTON -> lumixTr("Центр", "Center", "居中", "وسط")
        HomeLayoutStyle.DOCK_MINIMAL -> lumixTr("Док", "Dock", "底栏", "شريط")
    }
    val appearanceSubtitle = if (LumixTheme.isMonetActive) {
        "${activeTheme.name} · $layoutShort"
    } else {
        "${activeTheme.name} · $layoutShort"
    }

    val routingSubtitle = when (settings.routingMode) {
        RoutingMode.ALL_TRAFFIC -> lumixTr("Весь трафик", "All traffic", "全局流量", "كل الحركة")
        RoutingMode.BYPASS_RU_AND_LAN -> lumixTr("Обход РФ", "RU Bypass", "分流", "استثناء محلي")
        RoutingMode.PER_APP -> lumixTr("Приложения", "Apps", "按应用", "التطبيقات")
    }
    val secUnit = lumixTr("с", "s", "秒", "ث")
    val hourUnit = lumixTr("ч", "h", "小时", "س")
    val pingSubtitle = "${settings.pingType.label} · ${settings.pingTimeoutSeconds} $secUnit"
    val subSubtitle = when {
        settings.subAutoUpdate && settings.sendDeviceInfo -> "${lumixTr("Авто", "Auto", "自动", "تلقائي")} · ID"
        settings.subAutoUpdate -> "${lumixTr("Авто", "Auto", "自动", "تلقائي")} · ${settings.subUpdateIntervalHours} $hourUnit"
        settings.sendDeviceInfo -> "ID"
        else -> lumixTr("Вручную", "Manual", "手动", "يدوي")
    }
    val systemSubtitle = when {
        settings.hapticsEnabled && settings.autoConnectOnBoot -> "${lumixTr("Вибро", "Haptics", "触感", "اهتزاز")} · ${lumixTr("Авто", "Auto", "自动", "تلقائي")}"
        settings.hapticsEnabled -> lumixTr("Вибро вкл.", "Haptics on", "触感开启", "الاهتزاز مفعل")
        else -> lumixTr("Без вибро", "No haptics", "无触感", "بدون اهتزاز")
    }
    val diagSubtitle = if (settings.diagnosticsOptIn) lumixTr("Отчёты вкл.", "Reports on", "报告已开", "التقارير مفعلة") else lumixTr("Журнал · Сбои", "Logs · Crashes", "日志 · 崩溃", "السجلات · الأعطال")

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
    val lblAll = lumixTr("Весь трафик", "All traffic", "全局流量", "كل الحركة")
    val lblRu = lumixTr("Обход РФ", "RU Bypass", "分流", "استثناء محلي")
    val lblApps = lumixTr("Приложения", "Apps", "按应用", "التطبيقات")
    val regionRu = lumixTr("Россия", "Russia", "俄罗斯", "روسيا")
    val regionCn = lumixTr("Китай", "China", "中国", "الصين")
    val regionIr = lumixTr("Иран", "Iran", "伊朗", "إيران")
    val regionOther = lumixTr("Другая", "Other", "其他", "أخرى")
    var selectedRegion by remember(regionRu) { mutableStateOf(regionRu) }

    AndroidSubScreenScaffold(title = lumixTr("Маршрутизация", "Routing", "路由", "التوجيه"), onBack = onBack) {
        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(lumixTr("Режим маршрутизации", "Routing mode", "路由模式", "وضع التوجيه"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                SegmentedPillControl(
                    items = RoutingMode.entries,
                    selectedItem = settings.routingMode,
                    itemLabel = {
                        when (it) {
                            RoutingMode.ALL_TRAFFIC -> lblAll
                            RoutingMode.BYPASS_RU_AND_LAN -> lblRu
                            RoutingMode.PER_APP -> lblApps
                        }
                    },
                    onItemSelected = onSelectRoutingMode,
                )
            }
        }

        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(lumixTr("Регион / пресет правил", "Region / rules preset", "地区 / 规则预设", "المنطقة / قواعد التوجيه"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                SegmentedPillControl(
                    items = listOf(regionRu, regionCn, regionIr, regionOther),
                    selectedItem = selectedRegion,
                    itemLabel = { it },
                    onItemSelected = { region ->
                        selectedRegion = region
                        onSelectRoutingMode(
                            if (region == regionOther) RoutingMode.ALL_TRAFFIC else RoutingMode.BYPASS_RU_AND_LAN,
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
                    Text(lumixTr("Выбор приложений", "Split tunneling", "分应用代理", "النفق المقسم"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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
                    text = lumixTr(
                        "Локальная сеть и передача «По воздуху» работают автоматически, даже с включённым VPN.",
                        "Bypass LAN is enabled automatically — AirShare works even while VPN is active.",
                        "局域网绕过 (Bypass LAN) 已自动启用，开启 VPN 时隔空传输依然可用。",
                        "تم تفعيل تجاوز الشبكة المحلية (Bypass LAN) تلقائياً — يعمل النقل عبر الشبكة حتى أثناء تشغيل VPN.",
                    ),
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

    AndroidSubScreenScaffold(title = lumixTr("Подключение", "Connection", "连接", "الاتصال"), onBack = onBack) {
        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(lumixTr("Ядро sing-box", "sing-box core", "sing-box 核心", "نواة sing-box"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = lumixTr(
                        "Встроенное ядро VPN с поддержкой VLESS Reality, Hysteria 2, TUIC, WireGuard, Trojan, VMess и Shadowsocks.",
                        "Built-in VPN engine supporting VLESS Reality, Hysteria 2, TUIC, WireGuard, Trojan, VMess, and Shadowsocks.",
                        "内置 VPN 核心，支持 VLESS Reality、Hysteria 2、TUIC、WireGuard、Trojan、VMess 与 Shadowsocks。",
                        "نواة VPN مدمجة تدعم VLESS Reality و Hysteria 2 و TUIC و WireGuard و Trojan و VMess و Shadowsocks.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsSwitchRow(
                    title = lumixTr("Подключение при открытии", "Connect on launch", "启动时连接", "الاتصال عند الفتح"),
                    subtitle = lumixTr("Автоматически подключаться к последнему серверу", "Automatically connect to the last server", "自动连接到上次使用的服务器", "الاتصال تلقائياً بآخر خادم"),
                    checked = settings.connectOnAppOpen,
                    onCheckedChange = viewModel::setConnectOnAppOpen,
                )
                SettingsSwitchRow(
                    title = lumixTr("Автозапуск при загрузке", "Start on boot", "开机自启", "التشغيل عند الإقلاع"),
                    subtitle = lumixTr("Запускать VPN после перезагрузки устройства", "Start VPN after device reboot", "设备重启后自动启动 VPN", "تشغيل VPN بعد إعادة تشغيل الجهاز"),
                    checked = settings.autoConnectOnBoot,
                    onCheckedChange = viewModel::setAutoConnectOnBoot,
                )
                SettingsSwitchRow(
                    title = lumixTr("Блокировка без VPN", "Kill Switch", "断线保护", "حظر بدون VPN"),
                    subtitle = lumixTr("Останавливать интернет при внезапном обрыве VPN", "Block traffic if the VPN connection drops", "VPN 断开时阻止流量", "حظر الاتصال عند انقطاع VPN"),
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
                    Text(lumixTr("Постоянный VPN", "Always-on VPN", "始终开启 VPN", "VPN دائم"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(lumixTr("Открыть системные настройки VPN Android", "Open Android system VPN settings", "打开 Android 系统 VPN 设置", "فتح إعدادات VPN في نظام Android"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

    AndroidSubScreenScaffold(title = lumixTr("Пинг", "Ping", "延迟测试", "البينغ"), onBack = onBack) {
        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(lumixTr("Как проверять", "Check method", "检测方式", "طريقة الفحص"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                SegmentedPillControl(
                    items = PingType.entries,
                    selectedItem = settings.pingType,
                    itemLabel = { it.label },
                    onItemSelected = viewModel::setPingType,
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(lumixTr("Время ожидания", "Ping timeout", "延迟超时", "مهلة البينغ"), style = MaterialTheme.typography.titleSmall)
                    Text("${pingTimeoutSlider.roundToInt()} ${lumixTr("с", "s", "秒", "ث")}", style = MaterialTheme.typography.labelLarge.tabular(), color = MaterialTheme.colorScheme.primary)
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
                    label = { Text(lumixTr("Адрес для проверки", "Test URL", "测试 URL", "رابط الفحص")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                SettingsSwitchRow(
                    title = lumixTr("Пинг при открытии", "Ping on launch", "启动时检测延迟", "البينغ عند الفتح"),
                    subtitle = lumixTr("Проверять задержку серверов при запуске", "Check server latency on startup", "启动时检测服务器延迟", "فحص استجابة الخوادم عند التشغيل"),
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

    AndroidSubScreenScaffold(title = lumixTr("Подписки", "Subscriptions", "订阅", "الاشتراكات"), onBack = onBack) {
        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingsSwitchRow(
                    title = lumixTr("Автообновление подписок", "Auto-update subscriptions", "自动更新订阅", "تحديث الاشتراكات تلقائياً"),
                    subtitle = lumixTr("Фоновое обновление серверов по расписанию", "Background server refresh on schedule", "按计划后台更新服务器", "تحديث الخوادم في الخلفية حسب الجدول"),
                    checked = settings.subAutoUpdate,
                    onCheckedChange = viewModel::setSubAutoUpdate,
                )
                if (settings.subAutoUpdate) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(lumixTr("Интервал", "Interval", "间隔", "الفاصل الزمني"), style = MaterialTheme.typography.titleSmall)
                        Text("${subIntervalSlider.roundToInt()} ${lumixTr("ч", "h", "小时", "س")}", style = MaterialTheme.typography.labelLarge.tabular(), color = MaterialTheme.colorScheme.primary)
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
                    title = lumixTr("Обновление при открытии", "Update on launch", "启动时更新", "التحديث عند الفتح"),
                    subtitle = lumixTr("Загружать свежие серверы при запуске", "Fetch fresh servers on startup", "启动时拉取最新服务器", "جلب أحدث الخوادم عند التشغيل"),
                    checked = settings.subUpdateOnAppOpen,
                    onCheckedChange = viewModel::setSubUpdateOnAppOpen,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(lumixTr("Время ожидания", "Request timeout", "请求超时", "مهلة الطلب"), style = MaterialTheme.typography.titleSmall)
                    Text("${subTimeoutSlider.roundToInt()} ${lumixTr("с", "s", "秒", "ث")}", style = MaterialTheme.typography.labelLarge.tabular(), color = MaterialTheme.colorScheme.primary)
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
                    title = lumixTr("Передавать ID устройства", "Send device ID", "发送设备 ID", "إرسال معرّف الجهاز"),
                    subtitle = lumixTr("Передавать модель и систему при обновлении подписок", "Send model and OS when updating subscriptions", "更新订阅时附带型号与系统信息", "إرسال الطراز والنظام عند تحديث الاشتراكات"),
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
    AndroidSubScreenScaffold(title = lumixTr("Язык", "Language", "语言", "اللغة"), onBack = onBack) {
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

    AndroidSubScreenScaffold(title = lumixTr("Система и отклик", "System & Haptics", "系统与反馈", "النظام والاهتزاز"), onBack = onBack) {
        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            SettingsSwitchRow(
                title = lumixTr("Виброотклик (Haptics)", "Haptics", "触感反馈", "الاهتزاز (Haptics)"),
                subtitle = lumixTr("Тактильная отдача при нажатии кнопок и тумблеров", "Tactile feedback on buttons and toggles", "点击按钮和开关时的振动反馈", "استجابة لمسية عند الضغط على الأزرار والمفاتيح"),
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
                    Text(lumixTr("Плитка быстрых настроек", "Quick Settings tile", "快捷设置磁贴", "مربع الإعدادات السريعة"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(lumixTr("Добавить переключатель Lumix в шторку Android", "Add a Lumix toggle to Android Quick Settings", "将 Lumix 开关添加到 Android 通知栏", "إضافة زر Lumix إلى لوحة الإعدادات السريعة"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

    AndroidSubScreenScaffold(title = lumixTr("Диагностика", "Diagnostics", "诊断", "التشخيص"), onBack = onBack) {
        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            SettingsSwitchRow(
                title = lumixTr("Отправлять отчёты о сбоях", "Send crash reports", "发送崩溃报告", "إرسال تقارير الأعطال"),
                subtitle = lumixTr(
                    "Только при ошибках — без ключей, ссылок и IP",
                    "Only on errors — no keys, links, or IPs",
                    "仅在异常时发送，不含密钥、链接与 IP",
                    "عند الأخطاء فقط — بدون مفاتيح أو روابط أو IP",
                ),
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
                            text = lumixTr("ID последнего сбоя", "Last crash ID", "最近崩溃 ID", "معرّف آخر عطل"),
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
                            text = lumixTr("Укажите этот ID при обращении в поддержку.", "Share this ID when contacting support.", "联系支持时请提供此 ID。", "أرفق هذا المعرّف عند التواصل مع الدعم."),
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
        AndroidAboutLinkTile(
            title = lumixTr("Поддержка Lumix (бот)", "Lumix Support (bot)", "Lumix 客服机器人", "دعم Lumix (بوت)"),
            subtitle = "${AppLinks.SUPPORT_BOT_HANDLE} — ${lumixTr("вопросы, баги и помощь", "questions, bugs, and help", "问题咨询、故障反馈与帮助", "الأسئلة والأعطال والمساعدة")}",
            icon = Icons.AutoMirrored.Rounded.Send,
            onClick = {
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(AppLinks.SUPPORT_BOT_URL))
                    context.startActivity(intent)
                }.onFailure {
                    clipboard.setText(AnnotatedString(AppLinks.SUPPORT_BOT_URL))
                }
            },
        )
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
            lumixTr(
                "Lumix — кроссплатформенный VPN-клиент для удобного подключения по вашим ключам, конфигурациям и подпискам. Поддерживает движки sing-box и Xray, популярные протоколы (VLESS, VMess, Trojan, Shadowsocks, Hysteria 2, TUIC, WireGuard, SOCKS5, HTTP), гибкую маршрутизацию и раздельное туннелирование, проверку пинга, передачу подписок по локальной сети («По воздуху») и темы оформления.",
                "Lumix is a cross-platform VPN client for connecting with your own keys, configs, and subscriptions. It supports sing-box and Xray cores, popular protocols (VLESS, VMess, Trojan, Shadowsocks, Hysteria 2, TUIC, WireGuard, SOCKS5, HTTP), flexible routing and split tunneling, ping checks, local LAN sharing (AirShare), and custom themes.",
                "Lumix 是一款跨平台 VPN 客户端，支持导入您的密钥、配置与订阅。内置 sing-box 与 Xray 核心，支持常见协议（VLESS、VMess、Trojan、Shadowsocks、Hysteria 2、TUIC、WireGuard、SOCKS5、HTTP）、灵活路由与分应用代理、延迟测试、局域网隔空传输以及主题外观。",
                "Lumix هو عميل VPN متعدد المنصات للاتصال باستخدام مفاتيحك وإعداداتك واشتراكاتك الخاصة. يدعم نواتَي sing-box و Xray والبروتوكولات الشائعة (VLESS و VMess و Trojan و Shadowsocks و Hysteria 2 و TUIC و WireGuard و SOCKS5 و HTTP) والتوجيه المرن والنفق المقسم وفحص البينغ والنقل عبر الشبكة المحلية والسمات.",
            )
        AppLanguage.EN ->
            "Lumix is a cross-platform VPN client for connecting with your own keys, configs, and subscriptions. Supports sing-box and Xray cores, popular protocols (VLESS, VMess, Trojan, Shadowsocks, Hysteria 2, TUIC, WireGuard, SOCKS5, HTTP), flexible routing & split tunneling, ping checks, local network AirShare transfer, and custom themes."
        AppLanguage.ZH ->
            "Lumix 是一款跨平台 VPN 客户端，可使用您自己的密钥、配置和订阅轻松连接。支持 sing-box 和 Xray 核心、主流协议（VLESS、VMess、Trojan、Shadowsocks、Hysteria 2、TUIC、WireGuard、SOCKS5、HTTP）、灵活路由与分流、延迟测试、局域网隔空传输及主题定制。"
        AppLanguage.AR ->
            "Lumix هو عميل VPN متعدد المنصات للاتصال باستخدام مفاتيحك وإعداداتك واشتراكاتك الخاصة. يدعم محركي sing-box وXray والبروتوكولات الشائعة (VLESS وVMess وTrojan وShadowsocks وHysteria 2 وTUIC وWireGuard وSOCKS5 وHTTP) والتوجيه المرن والأنفاق المقسمة وفحص البينغ والنقل عبر الشبكة المحلية والسمات."
    }

    val importantNotice = when (language) {
        AppLanguage.RU ->
            lumixTr(
                "Важно: Lumix — это всего лишь VPN-клиент. У него нет собственных серверов, и он не предоставляет VPN-подписки — для подключения нужно добавить собственный ключ, конфиг или подписку.",
                "Important: Lumix is strictly a VPN client. It has no servers of its own and does not provide VPN subscriptions — add your own key, config, or subscription to connect.",
                "重要提示：Lumix 仅是一款 VPN 客户端，不提供自有服务器或 VPN 订阅。请自行添加密钥、配置或订阅以进行连接。",
                "مهم: Lumix مجرد عميل VPN ولا يمتلك خوادم خاصة ولا يوفر اشتراكات — يجب إضافة مفتاحك أو إعداداتك أو اشتراكك الخاص للاتصال.",
            )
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

    AndroidSubScreenScaffold(title = lumixTr("О Lumix", "About Lumix", "关于 Lumix", "حول Lumix"), onBack = onBack) {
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
                        Text("${lumixTr("Версия", "Version", "版本", "الإصدار")} ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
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
                        Text(lumixTr("Обновления", "Updates", "检查更新", "التحديثات"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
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

        Text(lumixTr("Соцсети и поддержка автора", "Social & Support", "社区与支持作者", "التواصل ودعم المطور"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

        AndroidAboutLinkTile(
            title = "Telegram",
            subtitle = "${AppLinks.TELEGRAM_HANDLE} — ${lumixTr("новости, обновления и связь", "news, updates, and contact", "新闻、更新与联系", "الأخبار والتحديثات والتواصل")}",
            icon = Icons.AutoMirrored.Rounded.Send,
            onClick = { openOrCopy(AppLinks.TELEGRAM_URL, "Telegram") },
        )
        AndroidAboutLinkTile(
            title = lumixTr("Поддержка Lumix (бот)", "Lumix Support (bot)", "Lumix 客服机器人", "دعم Lumix (بوت)"),
            subtitle = "${AppLinks.SUPPORT_BOT_HANDLE} — ${lumixTr("вопросы, баги и помощь", "questions, bugs, and help", "问题咨询、故障反馈与帮助", "الأسئلة والأعطال والمساعدة")}",
            icon = Icons.Rounded.BugReport,
            onClick = { openOrCopy(AppLinks.SUPPORT_BOT_URL, "Support") },
        )
        AndroidAboutLinkTile(
            title = "GitHub",
            subtitle = AppLinks.GITHUB_REPO_LABEL,
            icon = Icons.Rounded.Code,
            onClick = { openOrCopy(AppLinks.GITHUB_REPO_URL, "GitHub") },
        )
        AndroidAboutLinkTile(
            title = lumixTr("Поддержать автора", "Support the author", "支持作者", "دعم المطور"),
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
                    Text(lumixTr("Пройти первоначальную настройку заново", "Run initial setup again", "重新运行初始向导", "إعادة الإعداد الأولي"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(lumixTr("Запустить мастер настройки с первого шага", "Restart the onboarding wizard from step 1", "从第一步重新配置 Lumix", "تشغيل معالج الإعداد من الخطوة الأولى"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
