package app.querr.lumix.desktop.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import app.querr.lumix.desktop.core.DesktopDeepLinkCommand
import app.querr.lumix.desktop.core.DesktopDeepLinkParser
import app.querr.lumix.desktop.core.DesktopQrCode
import app.querr.lumix.desktop.model.DesktopAppLanguage
import app.querr.lumix.desktop.model.DesktopRoutingMode
import app.querr.lumix.desktop.model.DesktopTunnelMode
import app.querr.lumix.desktop.model.DesktopVpnState

@Composable
fun DesktopOnboardingScreen(
    uiState: DesktopUiState,
    onSelectLanguage: (DesktopAppLanguage) -> Unit,
    onSelectRoutingMode: (DesktopRoutingMode) -> Unit,
    onSelectTheme: (String) -> Unit,
    onSelectDynamicTheme: () -> Unit,
    onImportWithCallback: (rawText: String, customName: String?, onComplete: (Result<String>) -> Unit) -> Unit,
    onSetConnectOnOpen: (Boolean) -> Unit,
    onSetKillSwitch: (Boolean) -> Unit,
    onSetDiagnosticsOptIn: (Boolean) -> Unit,
    onFinished: () -> Unit,
) {
    val s = LumixDesktopStrings
    val totalSteps = 6
    var step by remember { mutableIntStateOf(0) }
    var selectedRegion by remember { mutableStateOf("Россия") }
    var showManualImportDialog by remember { mutableStateOf(false) }
    var showQrImportDialog by remember { mutableStateOf(false) }
    var showAirShareReceive by remember { mutableStateOf(false) }
    var importedBannerText by remember { mutableStateOf<String?>(null) }

    // Preserved across live theme re-compositions on step 3/6!
    val themeStepScrollState = rememberScrollState()
    val settings = uiState.settings

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Centered top & content area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                ) {
                    // Top progress & back button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (step > 0) {
                            IconButton(onClick = { step-- }, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Назад",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(36.dp))
                        }

                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            repeat(totalSteps) { i ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(4.dp)
                                        .clip(DesktopPillShape)
                                        .background(
                                            if (i <= step) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceContainerHighest,
                                        ),
                                )
                            }
                        }

                        Text(
                            text = "${step + 1}/$totalSteps",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    AnimatedContent(
                        targetState = step,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        modifier = Modifier.weight(1f),
                    ) { currentStep ->
                        val stepScroll = if (currentStep == 2) themeStepScrollState else rememberScrollState()
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(stepScroll)
                                .padding(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            when (currentStep) {
                                0 -> {
                                    OnboardingHeader(
                                        icon = Icons.Rounded.Language,
                                        title = s.onbLangTitle,
                                        subtitle = s.onbLangSub,
                                    )
                                    DesktopAppLanguage.entries.forEach { lang ->
                                        val selected = settings.appLanguage == lang
                                        TactilePressable(
                                            onClick = { onSelectLanguage(lang) },
                                            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                            borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            borderWidth = if (selected) 1.5.dp else 1.dp,
                                            modifier = Modifier.fillMaxWidth(),
                                            contentPadding = PaddingValues(16.dp),
                                        ) {
                                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(lang.nativeName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                    Text(if (lang.isRtl) "${lang.code.uppercase()} · RTL" else lang.code.uppercase(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }

                                1 -> {
                                    OnboardingHeader(
                                        icon = Icons.Rounded.Public,
                                        title = s.onbRegionTitle,
                                        subtitle = s.onbRegionSub,
                                    )
                                    val regions = listOf(
                                        Triple(s.regionRussia, s.routingRu, DesktopRoutingMode.BYPASS_RU_AND_LAN),
                                        Triple(s.regionChina, s.routingRu, DesktopRoutingMode.BYPASS_RU_AND_LAN),
                                        Triple(s.regionIran, s.routingRu, DesktopRoutingMode.BYPASS_RU_AND_LAN),
                                        Triple(s.regionOther, s.routingAllTraffic, DesktopRoutingMode.ALL_TRAFFIC),
                                    )
                                    regions.forEach { (name, desc, mode) ->
                                        val selected = selectedRegion == name
                                        TactilePressable(
                                            onClick = {
                                                selectedRegion = name
                                                onSelectRoutingMode(mode)
                                            },
                                            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                            borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            borderWidth = if (selected) 1.5.dp else 1.dp,
                                            modifier = Modifier.fillMaxWidth(),
                                            contentPadding = PaddingValues(16.dp),
                                        ) {
                                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                if (selected) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }

                                2 -> {
                                    OnboardingHeader(
                                        icon = Icons.Rounded.Palette,
                                        title = s.onbThemeTitle,
                                        subtitle = s.onbThemeSub,
                                    )
                                    DesktopThemePreviewCategoryGrid(
                                        activeThemeId = uiState.activeTheme.id,
                                        appearanceMode = settings.appearanceMode,
                                        voidBlackEnabled = settings.voidBlackEnabled,
                                        useMonet = settings.useMonet,
                                        dynamicSource = settings.dynamicSource,
                                        dynamicWallpaperPath = settings.dynamicWallpaperPath,
                                        globalWallpaperPath = settings.globalWallpaperPath,
                                        onSelectTheme = onSelectTheme,
                                        onSelectDynamic = onSelectDynamicTheme,
                                    )
                                }

                                3 -> {
                                    OnboardingHeader(
                                        icon = Icons.Rounded.Shield,
                                        title = s.onbAddTitle,
                                        subtitle = s.onbAddSub,
                                    )

                                    // Confirmation badge once anything is imported
                                    val banner = importedBannerText ?: uiState.subscriptions.firstOrNull()?.let { sub ->
                                        "Добавлено: ${sub.name} (${uiState.profiles.size} серв.)"
                                    }
                                    if (banner != null) {
                                        TactileCard(
                                            modifier = Modifier.fillMaxWidth(),
                                            containerColor = LumixDesktopStyle.extendedColors.connectedContainer.copy(alpha = 0.25f),
                                            borderColor = LumixDesktopStyle.extendedColors.connected,
                                            contentPadding = PaddingValues(14.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = LumixDesktopStyle.extendedColors.connected,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                                Text(
                                                    text = banner,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }

                                    // Tile 1: Paste / Manual Link Input Modal
                                    OnboardingImportTile(
                                        icon = Icons.Rounded.ContentPaste,
                                        title = s.onbPasteTitle,
                                        subtitle = s.onbPasteSub,
                                        watermark = TileWatermarkKind.CLOVER_4,
                                        onClick = { showManualImportDialog = true },
                                    )

                                    // Tile 2: QR Code Import Modal (Screen / File / Clipboard)
                                    OnboardingImportTile(
                                        icon = Icons.Rounded.QrCode2,
                                        title = s.onbQrTitle,
                                        subtitle = s.onbQrSub,
                                        watermark = TileWatermarkKind.COOKIE_7,
                                        onClick = { showQrImportDialog = true },
                                    )

                                    // Tile 3: AirShare Receive over LAN
                                    OnboardingImportTile(
                                        icon = Icons.Rounded.WifiTethering,
                                        title = s.onbAirShareTitle,
                                        subtitle = s.onbAirShareSub,
                                        watermark = TileWatermarkKind.COOKIE_12,
                                        onClick = { showAirShareReceive = true },
                                    )
                                }

                                4 -> {
                                    OnboardingHeader(
                                        icon = Icons.Rounded.Tune,
                                        title = s.onbFeaturesTitle,
                                        subtitle = s.onbFeaturesSub,
                                    )
                                    TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                            OnboardingSwitchRow(
                                                title = s.connectOnStart,
                                                subtitle = s.connectOnStartDesc,
                                                checked = settings.connectOnAppOpen,
                                                onCheckedChange = onSetConnectOnOpen,
                                            )
                                            OnboardingSwitchRow(
                                                title = s.killSwitch,
                                                subtitle = s.killSwitchDesc,
                                                checked = settings.killSwitchEnabled,
                                                onCheckedChange = onSetKillSwitch,
                                            )
                                        }
                                    }
                                }

                                else -> {
                                    OnboardingHeader(
                                        icon = Icons.Rounded.BugReport,
                                        title = s.onbDiagTitle,
                                        subtitle = s.onbDiagSub,
                                    )
                                    TactileCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                                        OnboardingSwitchRow(
                                            title = s.onbDiagToggleTitle,
                                            subtitle = s.onbDiagToggleSub,
                                            checked = settings.diagnosticsOptIn,
                                            onCheckedChange = onSetDiagnosticsOptIn,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pinned solid bottom bar with 1px top border (NO blur)
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (step == 3) {
                        TactilePressable(
                            onClick = { step++ },
                            modifier = Modifier.weight(1f),
                            shape = DesktopPillShape,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentPadding = PaddingValues(vertical = 13.dp),
                        ) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text(s.skip, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    TactilePressable(
                        onClick = {
                            if (step < totalSteps - 1) step++ else onFinished()
                        },
                        modifier = Modifier.weight(1f),
                        shape = DesktopPillShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        borderColor = MaterialTheme.colorScheme.primary,
                        contentPadding = PaddingValues(vertical = 13.dp),
                    ) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (step < totalSteps - 1) s.next else s.startWorking,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal 1: Manual / Clipboard Link Import Dialog
    if (showManualImportDialog) {
        DesktopOnboardingLinkImportDialog(
            isImporting = uiState.isImporting,
            onDismiss = { showManualImportDialog = false },
            onSubmit = { link, name, onInlineError ->
                val resolved = resolveLumixOrRaw(link, name)
                onImportWithCallback(resolved.first, resolved.second) { result ->
                    result
                        .onSuccess { summary ->
                            importedBannerText = summary
                            showManualImportDialog = false
                        }
                        .onFailure { err ->
                            onInlineError(err.message ?: "Не удалось импортировать ссылку")
                        }
                }
            },
        )
    }

    // Modal 2: Desktop QR Import Dialog (Screen / File / Clipboard)
    if (showQrImportDialog) {
        DesktopOnboardingQrImportDialog(
            isImporting = uiState.isImporting,
            onDismiss = { showQrImportDialog = false },
            onDecodedPayload = { decoded, onInlineError ->
                val resolved = resolveLumixOrRaw(decoded, null)
                onImportWithCallback(resolved.first, resolved.second) { result ->
                    result
                        .onSuccess { summary ->
                            importedBannerText = summary
                            showQrImportDialog = false
                        }
                        .onFailure { err ->
                            onInlineError(err.message ?: "Ошибка импорта из QR-кода")
                        }
                }
            },
        )
    }

    // Modal 3: LAN AirShare Receive Dialog
    if (showAirShareReceive) {
        val isTunActive = (uiState.vpnState is DesktopVpnState.Connected || uiState.vpnState is DesktopVpnState.Connecting) &&
            uiState.settings.tunnelMode == DesktopTunnelMode.TUN
        DesktopAirShareReceiveDialog(
            isTunActive = isTunActive,
            onAccepted = { payload ->
                showAirShareReceive = false
                onImportWithCallback(payload.data, payload.title.ifBlank { null }) { result ->
                    result.onSuccess { summary -> importedBannerText = summary }
                }
            },
            onDismiss = { showAirShareReceive = false },
        )
    }
}

private fun resolveLumixOrRaw(raw: String, customName: String?): Pair<String, String?> {
    val trimmed = raw.trim()
    val parsed = DesktopDeepLinkParser.parse(trimmed)
    return if (parsed is DesktopDeepLinkCommand.Import) {
        parsed.url to (customName?.takeIf { it.isNotBlank() } ?: parsed.name)
    } else {
        trimmed to customName?.takeIf { it.isNotBlank() }
    }
}

@Composable
private fun OnboardingImportTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    watermark: TileWatermarkKind = TileWatermarkKind.NONE,
) {
    TactilePressable(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        watermark = watermark,
        watermarkColor = MaterialTheme.colorScheme.primary,
        phaseKey = title,
        watermarkSize = 68.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TactileIconBadge(
                icon = icon,
                size = 40.dp,
                iconSize = 22.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun DesktopOnboardingLinkImportDialog(
    isImporting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (link: String, name: String?, onInlineError: (String) -> Unit) -> Unit,
) {
    val s = LumixDesktopStrings
    val clipboard = LocalClipboardManager.current
    var nameInput by remember { mutableStateOf("") }
    var linkInput by remember { mutableStateOf("") }
    var inlineError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = { if (!isImporting) onDismiss() }) {
        Surface(
            shape = DesktopLargeSquircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 12.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = s.modalAddTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(s.modalNameOptional) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = linkInput,
                    onValueChange = {
                        linkInput = it
                        inlineError = null
                    },
                    label = { Text(s.modalLinkField) },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                // Paste from clipboard button right below the fields
                TactilePressable(
                    onClick = {
                        val clip = runCatching { clipboard.getText()?.text?.trim() }.getOrNull()
                        if (clip.isNullOrBlank()) {
                            inlineError = s.modalClipboardEmpty
                        } else {
                            linkInput = clip
                            inlineError = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentPadding = PaddingValues(vertical = 11.dp, horizontal = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.modalPasteBtn, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (inlineError != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        Text(inlineError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TactilePressable(
                        onClick = onDismiss,
                        enabled = !isImporting,
                        modifier = Modifier.weight(1f),
                        shape = DesktopPillShape,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentPadding = PaddingValues(vertical = 12.dp),
                    ) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(s.cancel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                        }
                    }
                    TactilePressable(
                        onClick = {
                            if (linkInput.isBlank()) {
                                inlineError = s.modalEnterLink
                            } else {
                                inlineError = null
                                onSubmit(linkInput, nameInput.ifBlank { null }) { err -> inlineError = err }
                            }
                        },
                        enabled = !isImporting,
                        modifier = Modifier.weight(1f),
                        shape = DesktopPillShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        borderColor = MaterialTheme.colorScheme.primary,
                        contentPadding = PaddingValues(vertical = 12.dp),
                    ) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            if (isImporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            } else {
                                Text(s.add, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopOnboardingQrImportDialog(
    isImporting: Boolean,
    onDismiss: () -> Unit,
    onDecodedPayload: (decoded: String, onInlineError: (String) -> Unit) -> Unit,
) {
    val s = LumixDesktopStrings
    var inlineError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = { if (!isImporting) onDismiss() }) {
        Surface(
            shape = DesktopLargeSquircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 12.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = s.onbQrTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = s.modalQrDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OnboardingImportTile(
                    icon = Icons.Rounded.ScreenshotMonitor,
                    title = s.qrScreen,
                    subtitle = s.qrScreenSub,
                    onClick = {
                        inlineError = null
                        val decoded = DesktopQrCode.decodeFromScreen()
                        if (decoded.isNullOrBlank()) {
                            inlineError = when {
                                s === DesktopStringsEn -> "No QR code found on screen"
                                s === DesktopStringsZh -> "未在屏幕上检测到二维码"
                                s === DesktopStringsAr -> "لم يتم العثور على رمز QR على الشاشة"
                                else -> "QR-код на экране не найден"
                            }
                        } else {
                            onDecodedPayload(decoded) { err -> inlineError = err }
                        }
                    },
                )

                OnboardingImportTile(
                    icon = Icons.Rounded.Image,
                    title = s.qrFile,
                    subtitle = s.qrFileSub,
                    onClick = {
                        inlineError = null
                        val file = pickWindowsFile(s.qrFileSub, imageFilter = true)
                        if (file != null) {
                            val decoded = DesktopQrCode.decodeFromFile(file)
                            if (decoded.isNullOrBlank()) {
                                inlineError = when {
                                    s === DesktopStringsEn -> "Could not decode QR code from file"
                                    s === DesktopStringsZh -> "无法识别文件中的二维码"
                                    s === DesktopStringsAr -> "تعذر قراءة رمز QR من الملف"
                                    else -> "Не удалось распознать QR-код в файле"
                                }
                            } else {
                                onDecodedPayload(decoded) { err -> inlineError = err }
                            }
                        }
                    },
                )

                OnboardingImportTile(
                    icon = Icons.Rounded.ContentPaste,
                    title = s.qrClipboard,
                    subtitle = s.qrClipboardSub,
                    onClick = {
                        inlineError = null
                        val decoded = DesktopQrCode.decodeFromClipboard()
                        if (decoded.isNullOrBlank()) {
                            inlineError = when {
                                s === DesktopStringsEn -> "No QR image found in clipboard"
                                s === DesktopStringsZh -> "剪贴板中没有二维码图片"
                                s === DesktopStringsAr -> "لا توجد صورة QR في الحافظة"
                                else -> "В буфере обмена нет изображения с QR-кодом"
                            }
                        } else {
                            onDecodedPayload(decoded) { err -> inlineError = err }
                        }
                    },
                )

                if (isImporting) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(
                            when {
                                s === DesktopStringsEn -> "Importing configuration…"
                                s === DesktopStringsZh -> "正在导入配置…"
                                s === DesktopStringsAr -> "جارٍ استيراد الإعداد…"
                                else -> "Импорт конфигурации…"
                            },
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                if (inlineError != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        Text(inlineError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }

                TactilePressable(
                    onClick = onDismiss,
                    enabled = !isImporting,
                    modifier = Modifier.fillMaxWidth(),
                    shape = DesktopPillShape,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentPadding = PaddingValues(vertical = 11.dp),
                ) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(s.close, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        }
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun OnboardingSwitchRow(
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
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        AppleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
