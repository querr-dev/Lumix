package app.querr.lumix.desktop.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.querr.lumix.desktop.core.DesktopAppUpdateState
import app.querr.lumix.desktop.core.LUMIX_DESKTOP_VERSION
import app.querr.lumix.desktop.model.DesktopAppLanguage
import app.querr.lumix.desktop.model.DesktopCoreEngine
import app.querr.lumix.desktop.model.DesktopDynamicSource
import app.querr.lumix.desktop.model.DesktopHomeLayoutStyle
import app.querr.lumix.desktop.model.DesktopPingType
import app.querr.lumix.desktop.model.DesktopRoutingMode
import app.querr.lumix.desktop.model.DesktopTunnelMode
import app.querr.lumix.desktop.platform.DesktopPlatform

const val LUMIX_TELEGRAM_URL = "https://t.me/lumix_dev"
const val LUMIX_TELEGRAM_HANDLE = "@lumix_dev"
const val LUMIX_SUPPORT_BOT_URL = "https://t.me/lumix_support_bot"
const val LUMIX_SUPPORT_BOT_HANDLE = "@lumix_support_bot"

enum class DesktopSettingsSection {
    APPEARANCE,
    ROUTING,
    CORE,
    PING,
    SUBSCRIPTIONS,
    LANGUAGE,
    SYSTEM,
    DIAGNOSTICS,
    ABOUT,
}

/**
 * Root Settings screen: PURE 9-tile asymmetric Bento grid (zero inline switches/sliders/inputs).
 */
@Composable
fun DesktopSettingsBentoRoot(
    uiState: DesktopUiState,
    onOpenSection: (DesktopSettingsSection) -> Unit,
) {
    val s = LumixDesktopStrings
    val settings = uiState.settings
    val scaffoldBg = if (LumixDesktopStyle.hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.surface

    val layoutShort = when (settings.homeLayoutStyle) {
        DesktopHomeLayoutStyle.CLASSIC -> s.homeStyleClassic
        DesktopHomeLayoutStyle.CENTER_BUTTON -> s.homeStyleCenter
        DesktopHomeLayoutStyle.DOCK_MINIMAL -> s.homeStyleDock
    }

    // Honest Appearance subtitle: never contradicts Monet vs fixed theme
    val appearanceSubtitle = if (settings.useMonet) {
        "Monet · ${DesktopPlatform.osDisplayName}"
    } else {
        "${uiState.activeTheme.name} · $layoutShort"
    }

    val routingSubtitle = when (settings.routingMode) {
        DesktopRoutingMode.ALL_TRAFFIC -> s.routingAllTraffic
        DesktopRoutingMode.BYPASS_RU_AND_LAN -> s.routingRu
        DesktopRoutingMode.PER_APP -> s.routingApps
    }
    val coreSubtitle = "${settings.coreEngine.title} · ${if (settings.tunnelMode == DesktopTunnelMode.TUN) "VPN" else "Прокси"}"
    val pingMethod = if (settings.pingType == DesktopPingType.TCP) "TCP" else "HTTP"
    val pingMethodSafe = if (settings.appLanguage == DesktopAppLanguage.AR) "\u2066$pingMethod\u2069" else pingMethod
    val pingSecText = if (settings.appLanguage == DesktopAppLanguage.EN) {
        "${settings.pingTimeoutSeconds}s"
    } else {
        "${settings.pingTimeoutSeconds} ${s.secondsShort}"
    }
    val pingSubtitle = "$pingMethodSafe · $pingSecText"
    val subSubtitle = when {
        settings.subAutoUpdate && settings.sendDeviceInfo -> "Авто · ID"
        settings.subAutoUpdate -> "Авто · ${settings.subUpdateIntervalHours} ${s.hoursShort}"
        settings.sendDeviceInfo -> "ID"
        else -> s.manual
    }
    val systemSubtitle = DesktopPlatform.osDisplayName
    val diagSubtitle = s.connectionLogs

    Scaffold(containerColor = scaffoldBg) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 124.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = s.settingsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 4.dp),
                )

                // Row 1: Asymmetric Hero Bento block (2 compact left + 1 tall accent right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SettingsBentoCompactTile(
                            title = s.secRouting,
                            subtitle = routingSubtitle,
                            icon = Icons.Rounded.AltRoute,
                            watermark = TileWatermarkKind.COOKIE_4,
                            onClick = { onOpenSection(DesktopSettingsSection.ROUTING) },
                            modifier = Modifier.fillMaxWidth().height(98.dp),
                        )
                        SettingsBentoCompactTile(
                            title = s.secCore,
                            subtitle = coreSubtitle,
                            icon = Icons.Rounded.Memory,
                            watermark = TileWatermarkKind.COOKIE_9,
                            onClick = { onOpenSection(DesktopSettingsSection.CORE) },
                            modifier = Modifier.fillMaxWidth().height(98.dp),
                        )
                    }

                    // Tall accent tile on the right: Оформление
                    DesktopBentoTile(
                        onClick = { onOpenSection(DesktopSettingsSection.APPEARANCE) },
                        modifier = Modifier.weight(1f).height(206.dp),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                        watermark = TileWatermarkKind.SOFT_STAR_5,
                        decorationColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        isAccentSurface = true,
                        phaseKey = "settings_appearance",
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
                    SettingsBentoCompactTile(
                        title = s.secPing,
                        subtitle = pingSubtitle,
                        icon = Icons.Rounded.Speed,
                        watermark = TileWatermarkKind.SOFT_BURST,
                        onClick = { onOpenSection(DesktopSettingsSection.PING) },
                        modifier = Modifier.weight(1f).height(100.dp),
                    )
                    SettingsBentoCompactTile(
                        title = s.secSubscriptions,
                        subtitle = subSubtitle,
                        icon = Icons.Rounded.RssFeed,
                        watermark = TileWatermarkKind.CLOVER_4,
                        onClick = { onOpenSection(DesktopSettingsSection.SUBSCRIPTIONS) },
                        modifier = Modifier.weight(1f).height(100.dp),
                    )
                }

                // Row 3: Язык + Система и отклик
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SettingsBentoCompactTile(
                        title = s.secLanguage,
                        subtitle = settings.appLanguage.nativeName,
                        icon = Icons.Rounded.Language,
                        watermark = TileWatermarkKind.COOKIE_6,
                        onClick = { onOpenSection(DesktopSettingsSection.LANGUAGE) },
                        modifier = Modifier.weight(1f).height(100.dp),
                    )
                    SettingsBentoCompactTile(
                        title = s.secSystem,
                        subtitle = systemSubtitle,
                        icon = Icons.Rounded.Tune,
                        watermark = TileWatermarkKind.SUNNY,
                        onClick = { onOpenSection(DesktopSettingsSection.SYSTEM) },
                        modifier = Modifier.weight(1f).height(100.dp),
                    )
                }

                // Row 4: Диагностика + О Lumix
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SettingsBentoCompactTile(
                        title = s.secDiagnostics,
                        subtitle = diagSubtitle,
                        icon = Icons.Rounded.BugReport,
                        watermark = TileWatermarkKind.PUFFY_DIAMOND,
                        onClick = { onOpenSection(DesktopSettingsSection.DIAGNOSTICS) },
                        modifier = Modifier.weight(1f).height(100.dp),
                    )
                    SettingsBentoCompactTile(
                        title = s.secAbout,
                        subtitle = "v$LUMIX_DESKTOP_VERSION",
                        icon = Icons.Rounded.Shield,
                        watermark = TileWatermarkKind.COOKIE_12,
                        onClick = { onOpenSection(DesktopSettingsSection.ABOUT) },
                        modifier = Modifier.weight(1f).height(100.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsBentoCompactTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    watermark: TileWatermarkKind = TileWatermarkKind.NONE,
) {
    DesktopBentoTile(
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
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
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
private fun SettingsSubScreenScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    val bg = if (LumixDesktopStyle.hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.surface
    Scaffold(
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 124.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                content()
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Sub-screen 2: Маршрутизация
// ---------------------------------------------------------------------------
@Composable
fun DesktopRoutingSettingsScreen(
    uiState: DesktopUiState,
    onBack: () -> Unit,
    onSelectRoutingMode: (DesktopRoutingMode) -> Unit,
    onOpenSplitTunneling: () -> Unit,
) {
    val s = LumixDesktopStrings
    val settings = uiState.settings
    var selectedRegion by remember { mutableStateOf("Россия") }
    val splitSubtitle = when {
        settings.splitTunnelApps.isNotEmpty() -> {
            val mode = if (settings.splitTunnelAllowListMode) s.splitTunnelOnlySelected else s.splitTunnelExclude
            "$mode: ${settings.splitTunnelApps.size} ${s.appsShort}"
        }
        DesktopPlatform.isWindows -> s.splitTunnelPickExe
        DesktopPlatform.isMacOs -> s.splitTunnelPickApp
        else -> s.splitTunnelPickGeneric
    }

    SettingsSubScreenScaffold(title = s.secRouting, onBack = onBack) {
        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(s.routingModeTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                SegmentedPillControl(
                    items = DesktopRoutingMode.entries,
                    selectedItem = settings.routingMode,
                    itemLabel = {
                        when (it) {
                            DesktopRoutingMode.ALL_TRAFFIC -> s.routingAllTraffic
                            DesktopRoutingMode.BYPASS_RU_AND_LAN -> s.routingRu
                            DesktopRoutingMode.PER_APP -> s.routingApps
                        }
                    },
                    onItemSelected = onSelectRoutingMode,
                )
                val modeDesc = when (settings.routingMode) {
                    DesktopRoutingMode.ALL_TRAFFIC -> s.routingAllTraffic
                    DesktopRoutingMode.BYPASS_RU_AND_LAN -> when (settings.appLanguage) {
                        DesktopAppLanguage.RU -> "Российские и локальные адреса идут напрямую"
                        DesktopAppLanguage.EN -> "Russian and local addresses bypass the tunnel"
                        DesktopAppLanguage.ZH -> "本地与指定地区地址直连绕过隧道"
                        DesktopAppLanguage.AR -> "تجاوز العناوين المحلية مباشرة دون النفق"
                    }
                    DesktopRoutingMode.PER_APP -> splitSubtitle
                }
                Text(
                    text = modeDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(s.regionPresetTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                val regions = listOf(s.regionRussia, s.regionChina, s.regionIran, s.regionOther)
                SegmentedPillControl(
                    items = regions,
                    selectedItem = if (selectedRegion in regions) selectedRegion else regions.first(),
                    itemLabel = { it },
                    onItemSelected = { region ->
                        selectedRegion = region
                        val mode = if (region == s.regionOther) DesktopRoutingMode.ALL_TRAFFIC else DesktopRoutingMode.BYPASS_RU_AND_LAN
                        onSelectRoutingMode(mode)
                    },
                )
                Text(
                    text = s.regionPresetDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        TactilePressable(
            onClick = onOpenSplitTunneling,
            modifier = Modifier.fillMaxWidth(),
            watermark = TileWatermarkKind.CLOVER_4,
            watermarkColor = MaterialTheme.colorScheme.primary,
            phaseKey = "split_tunnel",
            watermarkSize = 64.dp,
            contentPadding = PaddingValues(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TactileIconBadge(icon = Icons.Rounded.Apps)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.splitTunneling, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(splitSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        TactileCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentPadding = PaddingValues(14.dp),
        ) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = s.bypassLanNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Sub-screen 3: Ядро и подключение
// ---------------------------------------------------------------------------
@Composable
fun DesktopCoreSettingsScreen(
    uiState: DesktopUiState,
    onBack: () -> Unit,
    onSetCoreEngine: (DesktopCoreEngine) -> Unit,
    onSetTunnelMode: (DesktopTunnelMode) -> Unit,
    onSetConnectOnOpen: (Boolean) -> Unit,
    onSetKillSwitch: (Boolean) -> Unit,
    onSetAllowLan: (Boolean) -> Unit,
    localLanIpv4: String?,
    onShareQr: (String, String) -> Unit,
    onCopyAddress: () -> Unit,
) {
    val settings = uiState.settings
    val clipboard = LocalClipboardManager.current

    val s = LumixDesktopStrings
    SettingsSubScreenScaffold(title = s.secCore, onBack = onBack) {
        Text(s.coreSectionTitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        DesktopCoreEngine.entries.forEach { engineOption ->
            val selected = settings.coreEngine == engineOption
            TactilePressable(
                onClick = { onSetCoreEngine(engineOption) },
                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surfaceContainerLow,
                borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                borderWidth = if (selected) 1.5.dp else 1.dp,
                watermark = if (engineOption == DesktopCoreEngine.SING_BOX) TileWatermarkKind.GEM else TileWatermarkKind.PUFFY_DIAMOND,
                watermarkColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                isActive = selected,
                phaseKey = "core_${engineOption.name}",
                watermarkSize = 72.dp,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(engineOption.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (engineOption.isBeta) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = if (engineOption.isBeta) s.betaBadge else s.defaultBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (engineOption.isBeta) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        val engineSub = when (engineOption) {
                            DesktopCoreEngine.SING_BOX -> when (settings.appLanguage) {
                                DesktopAppLanguage.RU -> "Основной рекомендуемый движок (VLESS, Hysteria 2, TUIC, WireGuard, Trojan, VMess, Shadowsocks)"
                                DesktopAppLanguage.EN -> "Recommended primary core (VLESS, Hysteria 2, TUIC, WireGuard, Trojan, VMess, Shadowsocks)"
                                DesktopAppLanguage.ZH -> "推荐主核心（VLESS、Hysteria 2、TUIC、WireGuard、Trojan、VMess、Shadowsocks）"
                                DesktopAppLanguage.AR -> "النواة الأساسية الموصى بها \u2066(VLESS, Hysteria 2, TUIC, WireGuard, Trojan, VMess, Shadowsocks)\u2069"
                            }
                            DesktopCoreEngine.XRAY -> when (settings.appLanguage) {
                                DesktopAppLanguage.RU -> "Альтернативный движок Xray-core (VLESS, VMess, Trojan, Shadowsocks)"
                                DesktopAppLanguage.EN -> "Alternative Xray-core engine (VLESS, VMess, Trojan, Shadowsocks)"
                                DesktopAppLanguage.ZH -> "备选 Xray-core 核心（VLESS、VMess、Trojan、Shadowsocks）"
                                DesktopAppLanguage.AR -> "نواة \u2066Xray-core\u2069 البديلة \u2066(VLESS, VMess, Trojan, Shadowsocks)\u2069"
                            }
                        }
                        Text(engineSub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (selected) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        Text("${s.workModeTitle} (${DesktopPlatform.osDisplayName})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        DesktopTunnelMode.entries.forEach { mode ->
            val selected = settings.tunnelMode == mode
            val modeTitle = when (mode) {
                DesktopTunnelMode.SYSTEM_PROXY -> when (settings.appLanguage) {
                    DesktopAppLanguage.RU -> "Системный прокси"
                    DesktopAppLanguage.EN -> "System proxy"
                    DesktopAppLanguage.ZH -> "系统代理"
                    DesktopAppLanguage.AR -> "وكيل النظام"
                }
                DesktopTunnelMode.TUN -> when (settings.appLanguage) {
                    DesktopAppLanguage.RU -> "TUN-интерфейс"
                    DesktopAppLanguage.EN -> "TUN interface"
                    DesktopAppLanguage.ZH -> "TUN 虚拟网卡"
                    DesktopAppLanguage.AR -> "واجهة TUN"
                }
            }
            val modeSub = when (mode) {
                DesktopTunnelMode.SYSTEM_PROXY -> when (settings.appLanguage) {
                    DesktopAppLanguage.RU -> "Настройка системного прокси ${DesktopPlatform.osDisplayName} (127.0.0.1:${settings.mixedPort}), без виртуального адаптера"
                    DesktopAppLanguage.EN -> "Routes traffic via 127.0.0.1:${settings.mixedPort} without a virtual adapter"
                    DesktopAppLanguage.ZH -> "配置系统代理（127.0.0.1:${settings.mixedPort}），无需虚拟网卡"
                    DesktopAppLanguage.AR -> "إعداد وكيل النظام \u2066(127.0.0.1:${settings.mixedPort})\u2069 دون محوّل افتراضي"
                }
                DesktopTunnelMode.TUN -> when (settings.appLanguage) {
                    DesktopAppLanguage.RU -> "Системный виртуальный интерфейс (весь TCP/UDP/QUIC трафик)"
                    DesktopAppLanguage.EN -> "Virtual network interface (all TCP/UDP/QUIC traffic)"
                    DesktopAppLanguage.ZH -> "虚拟网络接口（接管全部 TCP/UDP/QUIC 流量）"
                    DesktopAppLanguage.AR -> "واجهة شبكة افتراضية (جميع حركة مرور \u2066TCP/UDP/QUIC\u2069)"
                }
            }
            TactilePressable(
                onClick = { onSetTunnelMode(mode) },
                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surfaceContainerLow,
                borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                borderWidth = if (selected) 1.5.dp else 1.dp,
                watermark = if (mode == DesktopTunnelMode.SYSTEM_PROXY) TileWatermarkKind.BUN else TileWatermarkKind.COOKIE_12,
                watermarkColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                isActive = selected,
                phaseKey = "tunnel_${mode.name}",
                watermarkSize = 68.dp,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(modeTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(modeSub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (selected) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BentoSwitchRow(
                    title = s.connectOnStart,
                    subtitle = s.connectOnStartDesc,
                    checked = settings.connectOnAppOpen,
                    onCheckedChange = onSetConnectOnOpen,
                )
                BentoSwitchRow(
                    title = s.killSwitch,
                    subtitle = s.killSwitchDesc,
                    checked = settings.killSwitchEnabled,
                    onCheckedChange = onSetKillSwitch,
                )
            }
        }

        if (DesktopPlatform.isWindows) {
            Text("Раздача по LAN (Windows)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    BentoSwitchRow(
                        title = "Раздача VPN по локальной сети (Allow LAN)",
                        subtitle = "Открывает 0.0.0.0:${settings.mixedPort} и правило Брандмауэра Windows",
                        checked = settings.allowLan,
                        onCheckedChange = onSetAllowLan,
                    )
                    if (settings.allowLan) {
                        val ipDisplay = localLanIpv4 ?: "IP не определён"
                        val proxyAddr = if (localLanIpv4 != null) "$localLanIpv4:${settings.mixedPort}" else "127.0.0.1:${settings.mixedPort}"
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.allowLanProxyLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("$ipDisplay : ${settings.mixedPort}", style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace), fontWeight = FontWeight.SemiBold)
                                }
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(proxyAddr))
                                        onCopyAddress()
                                    },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Копировать", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onShareQr("Allow LAN ($proxyAddr)", "socks5://$proxyAddr#Lumix-LAN") },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(Icons.Rounded.QrCode2, contentDescription = "QR", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Sub-screen 4: Пинг
// ---------------------------------------------------------------------------
@Composable
fun DesktopPingSettingsScreen(
    uiState: DesktopUiState,
    onBack: () -> Unit,
    onSetPingType: (DesktopPingType) -> Unit,
    onSetPingTimeout: (Int) -> Unit,
    onSetPingTestUrl: (String) -> Unit,
    onSetPingOnOpen: (Boolean) -> Unit,
) {
    val settings = uiState.settings
    var pingUrlDraft by remember(settings.pingTestUrl) { mutableStateOf(settings.pingTestUrl) }

    val s = LumixDesktopStrings
    SettingsSubScreenScaffold(title = s.secPing, onBack = onBack) {
        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(s.pingMethodTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                SegmentedPillControl(
                    items = DesktopPingType.entries,
                    selectedItem = settings.pingType,
                    itemLabel = { it.title },
                    onItemSelected = onSetPingType,
                )

                Column {
                    val pingTimeText = if (settings.appLanguage == DesktopAppLanguage.EN) {
                        "${settings.pingTimeoutSeconds}s"
                    } else {
                        "${settings.pingTimeoutSeconds} ${s.secondsShort}"
                    }
                    val pingSep = if (settings.appLanguage == DesktopAppLanguage.ZH) "：" else ": "
                    Text(
                        text = "${s.pingTimeoutLabel}$pingSep$pingTimeText",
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
                    label = { Text(s.pingUrlLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                BentoSwitchRow(
                    title = s.pingOnStart,
                    subtitle = s.pingOnStartDesc,
                    checked = settings.pingOnAppOpen,
                    onCheckedChange = onSetPingOnOpen,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Sub-screen 5: Подписки
// ---------------------------------------------------------------------------
@Composable
fun DesktopSubscriptionsSettingsScreen(
    uiState: DesktopUiState,
    onBack: () -> Unit,
    onSetSubAutoUpdate: (Boolean) -> Unit,
    onSetSubIntervalHours: (Int) -> Unit,
    onSetUpdateOnLaunch: (Boolean) -> Unit,
    onSetSubTimeout: (Int) -> Unit,
    onSetSendDeviceInfo: (Boolean) -> Unit,
    onCopyHwid: () -> Unit,
) {
    val settings = uiState.settings
    val clipboard = LocalClipboardManager.current

    val s = LumixDesktopStrings
    SettingsSubScreenScaffold(title = s.secSubscriptions, onBack = onBack) {
        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BentoSwitchRow(
                    title = s.subAutoUpdate,
                    subtitle = s.subAutoUpdateDesc,
                    checked = settings.subAutoUpdate,
                    onCheckedChange = onSetSubAutoUpdate,
                )

                if (settings.subAutoUpdate) {
                    Column {
                        Text(
                            text = "${s.subIntervalLabel} ${settings.subUpdateIntervalHours} ${s.hoursShort}",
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

                BentoSwitchRow(
                    title = s.subUpdateOnStart,
                    subtitle = s.subUpdateOnStartDesc,
                    checked = settings.updateSubOnLaunch,
                    onCheckedChange = onSetUpdateOnLaunch,
                )

                Column {
                    val subTimeText = if (settings.appLanguage == DesktopAppLanguage.EN) {
                        "${settings.subRequestTimeoutSeconds}s"
                    } else {
                        "${settings.subRequestTimeoutSeconds} ${s.secondsShort}"
                    }
                    val subSep = if (settings.appLanguage == DesktopAppLanguage.ZH) "：" else ": "
                    Text(
                        text = "${s.subTimeoutLabel}$subSep$subTimeText",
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

        Text(s.deviceHwidTitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BentoSwitchRow(
                    title = s.sendHwid,
                    subtitle = s.sendHwidDesc,
                    checked = settings.sendDeviceInfo,
                    onCheckedChange = onSetSendDeviceInfo,
                )
                val hwidText = settings.deviceHwid ?: "—"
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("HWID", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(hwidText, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace), fontWeight = FontWeight.SemiBold)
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
    }
}

// ---------------------------------------------------------------------------
// Sub-screen 6: Язык
// ---------------------------------------------------------------------------
@Composable
fun DesktopLanguageSettingsScreen(
    currentLanguage: DesktopAppLanguage,
    onBack: () -> Unit,
    onSelectLanguage: (DesktopAppLanguage) -> Unit,
) {
    val s = LumixDesktopStrings
    SettingsSubScreenScaffold(title = s.secLanguage, onBack = onBack) {
        DesktopAppLanguage.entries.forEach { lang ->
            val selected = lang == currentLanguage
            TactilePressable(
                onClick = { onSelectLanguage(lang) },
                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surfaceContainerLow,
                borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                borderWidth = if (selected) 1.5.dp else 1.dp,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lang.nativeName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        val hint = if (lang.isRtl) "${lang.code.uppercase()} · RTL" else lang.code.uppercase()
                        Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (selected) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Sub-screen 7: Система и отклик (Desktop-only relevant options)
// ---------------------------------------------------------------------------
@Composable
fun DesktopSystemSettingsScreen(
    uiState: DesktopUiState,
    appUpdateState: DesktopAppUpdateState,
    onBack: () -> Unit,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onCheckUpdates: () -> Unit,
    onExportMacShortcuts: () -> Unit,
    onOpenMacShortcutsApp: () -> Unit,
) {
    val settings = uiState.settings
    val isCheckingUpdates = appUpdateState is DesktopAppUpdateState.Checking
    val availableVer = (appUpdateState as? DesktopAppUpdateState.Available)?.update?.latestVersion

    val s = LumixDesktopStrings
    SettingsSubScreenScaffold(title = s.secSystem, onBack = onBack) {
        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            BentoSwitchRow(
                title = s.autoCheckUpdates,
                subtitle = s.autoCheckUpdatesDesc,
                checked = settings.autoCheckAppUpdates,
                onCheckedChange = onSetAutoCheckUpdates,
            )
        }

        if (DesktopPlatform.isMacOs) {
            Text(s.secAppleShortcuts, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = s.macShortcutsDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TactilePressable(
                            onClick = onExportMacShortcuts,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            isAccentSurface = true,
                            watermark = TileWatermarkKind.FLOWER,
                            watermarkColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            phaseKey = "export_shortcuts",
                            watermarkSize = 60.dp,
                            contentPadding = PaddingValues(vertical = 11.dp),
                        ) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text(s.exportShortcuts, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        TactilePressable(
                            onClick = onOpenMacShortcutsApp,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            watermark = TileWatermarkKind.SUNNY,
                            watermarkColor = MaterialTheme.colorScheme.onSurface,
                            phaseKey = "open_shortcuts",
                            watermarkSize = 60.dp,
                            contentPadding = PaddingValues(vertical = 11.dp),
                        ) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text(s.openShortcuts, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Sub-screen 8: Диагностика
// ---------------------------------------------------------------------------
@Composable
fun DesktopDiagnosticsSettingsScreen(
    uiState: DesktopUiState,
    onBack: () -> Unit,
    onSetDiagnosticsOptIn: (Boolean) -> Unit,
    onOpenLogs: () -> Unit,
) {
    val s = LumixDesktopStrings
    val clipboard = LocalClipboardManager.current
    val lastCrash = remember { app.querr.lumix.desktop.core.DesktopCrashReporter.readLastCrash() }
    val isEn = s === DesktopStringsEn
    val isZh = s === DesktopStringsZh
    val isAr = s === DesktopStringsAr

    SettingsSubScreenScaffold(title = s.secDiagnostics, onBack = onBack) {
        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            BentoSwitchRow(
                title = s.diagnosticsOptIn,
                subtitle = s.diagnosticsOptInDesc,
                checked = uiState.settings.diagnosticsOptIn,
                onCheckedChange = onSetDiagnosticsOptIn,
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
                            text = when {
                                isEn -> "Last crash report ID"
                                isZh -> "最近崩溃报告 ID"
                                isAr -> "معرّف آخر تقرير عطل"
                                else -> "ID последнего сбоя"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "\u2066${lastCrash.incidentId}\u2069",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = when {
                                isEn -> "Share this ID with support to locate the report."
                                isZh -> "向支持提供此 ID 以便快速定位问题。"
                                isAr -> "أرسل هذا المعرّف للدعم للعثور على التقرير."
                                else -> "Укажите этот ID при обращении в поддержку."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = { clipboard.setText(AnnotatedString(lastCrash.incidentId)) },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = s.copy,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        AboutLinkBentoTile(
            title = when {
                isEn -> "Lumix Support (bot)"
                isZh -> "Lumix 客服机器人"
                isAr -> "دعم Lumix (بوت)"
                else -> "Поддержка Lumix (бот)"
            },
            subtitle = "\u2066$LUMIX_SUPPORT_BOT_HANDLE\u2069 — ${
                when {
                    isEn -> "questions, bugs, and help"
                    isZh -> "问题咨询、故障反馈与帮助"
                    isAr -> "الأسئلة والأعطال والمساعدة"
                    else -> "вопросы, баги и помощь"
                }
            }",
            icon = Icons.AutoMirrored.Rounded.Send,
            watermark = TileWatermarkKind.BUN,
            onClick = {
                runCatching { openExternalUrlOnWindows(LUMIX_SUPPORT_BOT_URL) }.onFailure {
                    clipboard.setText(AnnotatedString(LUMIX_SUPPORT_BOT_URL))
                }
            },
        )

        TactilePressable(
            onClick = onOpenLogs,
            modifier = Modifier.fillMaxWidth(),
            watermark = TileWatermarkKind.PUFFY,
            watermarkColor = MaterialTheme.colorScheme.primary,
            phaseKey = "diag_logs",
            watermarkSize = 78.dp,
            contentPadding = PaddingValues(16.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TactileIconBadge(icon = Icons.Rounded.Terminal)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.connectionLogs, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(s.connectionLogsDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Sub-screen 9: О Lumix
// ---------------------------------------------------------------------------
@Composable
fun DesktopAboutScreen(
    language: DesktopAppLanguage,
    appUpdateState: DesktopAppUpdateState,
    onBack: () -> Unit,
    onCheckUpdates: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val isChecking = appUpdateState is DesktopAppUpdateState.Checking

    val mainDescription = when (language) {
        DesktopAppLanguage.RU ->
            "Lumix — кроссплатформенный VPN-клиент для удобного подключения по вашим ключам, конфигурациям и подпискам. Поддерживает движки sing-box и Xray, популярные протоколы (VLESS, VMess, Trojan, Shadowsocks, Hysteria 2, TUIC, WireGuard, SOCKS5, HTTP), гибкую маршрутизацию и раздельное туннелирование, проверку пинга, передачу подписок по локальной сети («По воздуху») и темы оформления."
        DesktopAppLanguage.EN ->
            "Lumix is a cross-platform VPN client for connecting with your own keys, configs, and subscriptions. Supports sing-box and Xray cores, popular protocols (VLESS, VMess, Trojan, Shadowsocks, Hysteria 2, TUIC, WireGuard, SOCKS5, HTTP), flexible routing & split tunneling, ping checks, local-network transfer via AirShare, and appearance themes."
        DesktopAppLanguage.ZH ->
            "Lumix 是一款跨平台 VPN 客户端，可使用您自己的密钥、配置和订阅轻松连接。支持 sing-box 和 Xray 核心、主流协议（VLESS、VMess、Trojan、Shadowsocks、Hysteria 2、TUIC、WireGuard、SOCKS5、HTTP）、灵活路由与分流、延迟测试、局域网隔空传输及外观主题。"
        DesktopAppLanguage.AR ->
            "Lumix هو عميل VPN متعدد المنصات للاتصال باستخدام مفاتيحك وإعداداتك واشتراكاتك الخاصة. يدعم محركي \u2066sing-box\u2069 و\u2066Xray\u2069 والبروتوكولات الشائعة \u2066(VLESS, VMess, Trojan, Shadowsocks, Hysteria 2, TUIC, WireGuard, SOCKS5, HTTP)\u2069 والتوجيه المرن والأنفاق المقسمة وفحص البينغ والنقل عبر الشبكة المحلية والسمات."
    }

    val importantNotice = when (language) {
        DesktopAppLanguage.RU ->
            "Важно: Lumix — это всего лишь VPN-клиент. У него нет собственных серверов, и он не предоставляет VPN-подписки — для подключения нужно добавить собственный ключ, конфиг или подписку."
        DesktopAppLanguage.EN ->
            "Important: Lumix is strictly a VPN client. It has no servers of its own and does not provide VPN subscriptions — you need to add your own key, config, or subscription to connect."
        DesktopAppLanguage.ZH ->
            "重要提示：Lumix 仅是一个 VPN 客户端，不提供任何自有服务器或订阅服务——您需要自行添加密钥、配置或订阅才能连接。"
        DesktopAppLanguage.AR ->
            "مهم: Lumix هو مجرد عميل VPN. لا يملك خوادم خاصة به ولا يوفر اشتراكات VPN — تحتاج إلى إضافة مفتاحك أو إعدادك أو اشتراكك الخاص للاتصال."
    }

    fun openOrCopy(url: String, label: String) {
        runCatching { openExternalUrlOnWindows(url) }.onFailure {
            clipboard.setText(AnnotatedString(url))
            onNotify("Ссылка $label скопирована")
        }
    }

    val s = LumixDesktopStrings
    SettingsSubScreenScaffold(title = s.secAbout, onBack = onBack) {
        // Bento Header Card
        DesktopBentoTile(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
            watermark = TileWatermarkKind.COOKIE_12,
            decorationColor = MaterialTheme.colorScheme.onPrimaryContainer,
            isAccentSurface = true,
            phaseKey = "about_header",
            watermarkSize = 98.dp,
            contentPadding = PaddingValues(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Column {
                        Text("Lumix", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("${s.versionPrefix} $LUMIX_DESKTOP_VERSION · ${DesktopPlatform.osDisplayName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
                    }
                }
                TactilePressable(
                    onClick = onCheckUpdates,
                    enabled = !isChecking,
                    shape = DesktopPillShape,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = if (isChecking) s.checking else s.updates,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Main Description Card
        TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Text(
                text = mainDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        // Highlighted Client-only Notice
        TactileCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
            borderWidth = 1.dp,
            contentPadding = PaddingValues(15.dp),
        ) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = importantNotice,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        // Social & Support Bento Links
        Text(s.socialAndSupport, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)

        AboutLinkBentoTile(
            title = "Telegram",
            subtitle = "\u2066$LUMIX_TELEGRAM_HANDLE\u2069 — ${s.tgSubtitle}",
            icon = Icons.AutoMirrored.Rounded.Send,
            watermark = TileWatermarkKind.ARCH,
            onClick = { openOrCopy(LUMIX_TELEGRAM_URL, "Telegram") },
        )
        AboutLinkBentoTile(
            title = when (language) {
                DesktopAppLanguage.EN -> "Lumix Support (bot)"
                DesktopAppLanguage.ZH -> "Lumix 客服机器人"
                DesktopAppLanguage.AR -> "دعم Lumix (بوت)"
                DesktopAppLanguage.RU -> "Поддержка Lumix (бот)"
            },
            subtitle = "\u2066$LUMIX_SUPPORT_BOT_HANDLE\u2069 — ${
                when (language) {
                    DesktopAppLanguage.EN -> "questions, bugs, and help"
                    DesktopAppLanguage.ZH -> "问题咨询、故障反馈与帮助"
                    DesktopAppLanguage.AR -> "الأسئلة والأعطال والمساعدة"
                    DesktopAppLanguage.RU -> "вопросы, баги и помощь"
                }
            }",
            icon = Icons.Rounded.BugReport,
            watermark = TileWatermarkKind.BUN,
            onClick = { openOrCopy(LUMIX_SUPPORT_BOT_URL, "Support") },
        )
        AboutLinkBentoTile(
            title = "GitHub",
            subtitle = LUMIX_GITHUB_LABEL,
            icon = GitHubMarkVector,
            watermark = TileWatermarkKind.GEM,
            onClick = { openOrCopy(LUMIX_GITHUB_URL, "GitHub") },
        )
        AboutLinkBentoTile(
            title = s.supportDonationTitle,
            subtitle = LUMIX_DONATION_LABEL,
            icon = Icons.Rounded.Favorite,
            watermark = TileWatermarkKind.CLOVER_8,
            onClick = { openOrCopy(LUMIX_DONATION_URL, "DonationAlerts") },
        )

        Spacer(modifier = Modifier.height(4.dp))

        TactilePressable(
            onClick = onReplayOnboarding,
            modifier = Modifier.fillMaxWidth(),
            watermark = TileWatermarkKind.SQUIRCLE_TILTED,
            watermarkColor = MaterialTheme.colorScheme.primary,
            phaseKey = "replay_onboarding",
            watermarkSize = 64.dp,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TactileIconBadge(icon = Icons.Rounded.PlayArrow)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.replayOnboarding, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(s.replayOnboardingDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun AboutLinkBentoTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    watermark: TileWatermarkKind = TileWatermarkKind.NONE,
    onClick: () -> Unit,
) {
    TactilePressable(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        watermark = watermark,
        watermarkColor = MaterialTheme.colorScheme.primary,
        phaseKey = title,
        watermarkSize = 64.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TactileIconBadge(icon = icon)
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
private fun BentoSwitchRow(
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
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        AppleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
