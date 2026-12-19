package app.querr.lumix.ui.screens.onboarding

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.querr.lumix.data.local.datastore.SettingsDataStore
import app.querr.lumix.domain.model.AppLanguage
import app.querr.lumix.domain.model.RoutingMode
import app.querr.lumix.domain.model.SystemThemes
import app.querr.lumix.ui.components.AirShareReceiveDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import app.querr.lumix.ui.components.AndroidThemePreviewCategoryGrid
import app.querr.lumix.ui.components.TactileLargeSquircleShape
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import app.querr.lumix.ui.components.AppleSwitch
import app.querr.lumix.ui.components.TactileCard
import app.querr.lumix.ui.components.TactilePillShape
import app.querr.lumix.ui.components.TactilePressable
import app.querr.lumix.ui.theme.ColorSchemeGenerator
import app.querr.lumix.ui.theme.LumixTheme
import app.querr.lumix.ui.theme.LumixUiStrings
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    settingsDataStore: SettingsDataStore,
    activeThemeId: String,
    activeLanguage: AppLanguage,
    onImportRawPayload: (String) -> Unit,
    onOpenQrScanner: () -> Unit,
    onFinished: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var step by rememberSaveable { mutableIntStateOf(0) }
    val totalSteps = 6

    var selectedRegion by rememberSaveable { mutableStateOf("RU") }
    var importedBanner by rememberSaveable { mutableStateOf<String?>(null) }
    val themeStepScrollState = rememberScrollState()
    var showAirShare by remember { mutableStateOf(false) }

    var autoBoot by rememberSaveable { mutableStateOf(false) }
    var connectOnOpen by rememberSaveable { mutableStateOf(false) }
    var killSwitch by rememberSaveable { mutableStateOf(false) }
    var haptics by rememberSaveable { mutableStateOf(true) }
    var diagnosticsOptIn by rememberSaveable { mutableStateOf(true) }

    val availableThemes = remember {
        SystemThemes.availableFor(ColorSchemeGenerator.isMonetSupported())
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        shape = TactilePillShape,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Назад")
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }

                Button(
                    onClick = {
                        if (step < totalSteps - 1) {
                            step += 1
                        } else {
                            scope.launch {
                                settingsDataStore.setAutoConnectOnBoot(autoBoot)
                                settingsDataStore.setConnectOnAppOpen(connectOnOpen)
                                settingsDataStore.setKillSwitchEnabled(killSwitch)
                                settingsDataStore.setHapticsEnabled(haptics)
                                settingsDataStore.setDiagnosticsOptIn(diagnosticsOptIn)
                                settingsDataStore.setOnboardingCompleted(true)
                                onFinished()
                            }
                        }
                    },
                    shape = TactilePillShape,
                ) {
                    Text(if (step < totalSteps - 1) "Далее" else "Начать работу")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = if (step < totalSteps - 1) {
                            Icons.AutoMirrored.Rounded.ArrowForward
                        } else {
                            Icons.Rounded.Check
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            // Step indicator pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(totalSteps) { index ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(TactilePillShape)
                            .background(
                                if (index <= step) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    LumixTheme.extendedColors.surfaceAlt
                                },
                            ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val dir = if (targetState >= initialState) 1 else -1
                    (slideInHorizontally(tween(240)) { it / 4 * dir } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(200)) { -it / 4 * dir } + fadeOut(tween(180)))
                },
                label = "onboardingStep",
            ) { currentStep ->
                when (currentStep) {
                    0 -> StepLanguage(
                        selected = activeLanguage,
                        onSelect = { lang ->
                            scope.launch { settingsDataStore.setAppLanguage(lang) }
                        },
                    )
                    1 -> StepRegion(
                        selectedRegion = selectedRegion,
                        onSelectRegion = { code, mode ->
                            selectedRegion = code
                            scope.launch { settingsDataStore.setRoutingMode(mode) }
                        },
                    )
                    2 -> StepTheme(
                        scrollState = themeStepScrollState,
                        activeThemeId = activeThemeId,
                        onSelectTheme = { id ->
                            scope.launch { settingsDataStore.setActiveThemeId(id) }
                        },
                    )
                    3 -> StepAddKey(
                        importedBanner = importedBanner,
                        onImportPayload = { raw, customName ->
                            onImportRawPayload(raw)
                            importedBanner = customName?.takeIf { it.isNotBlank() }?.let { "Добавлено: $it" }
                                ?: "Подписка или конфиг добавлены"
                        },
                        onScanQrCamera = onOpenQrScanner,
                        onOpenAirShare = { showAirShare = true },
                        onSkip = { step = 4 },
                    )
                    4 -> StepUsefulFeatures(
                        autoBoot = autoBoot,
                        onAutoBootChange = { autoBoot = it },
                        connectOnOpen = connectOnOpen,
                        onConnectOnOpenChange = { connectOnOpen = it },
                        killSwitch = killSwitch,
                        onKillSwitchChange = { killSwitch = it },
                        haptics = haptics,
                        onHapticsChange = { haptics = it },
                        onOpenAlwaysOnSettings = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_VPN_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        },
                    )
                    else -> StepDiagnostics(
                        optIn = diagnosticsOptIn,
                        onOptInChange = { diagnosticsOptIn = it },
                    )
                }
            }
        }
    }

    if (showAirShare) {
        AirShareReceiveDialog(
            onAccepted = { payload ->
                showAirShare = false
                onImportRawPayload(payload.data)
                step = 4
            },
            onDismiss = { showAirShare = false },
        )
    }
}

@Composable
private fun StepHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StepLanguage(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StepHeader(
            icon = Icons.Rounded.Language,
            title = "Язык интерфейса",
            subtitle = "Выберите удобный язык (для арабского автоматически включится RTL)",
        )
        Spacer(modifier = Modifier.height(6.dp))
        AppLanguage.entries.forEach { lang ->
            val isSelected = lang == selected
            TactilePressable(
                onClick = { onSelect(lang) },
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                borderColor = if (isSelected) MaterialTheme.colorScheme.primary else LumixTheme.extendedColors.border,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = lang.nativeName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = lang.code.uppercase() + if (lang.isRtl) " · RTL" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepRegion(
    selectedRegion: String,
    onSelectRegion: (String, RoutingMode) -> Unit,
) {
    val regions = listOf(
        Triple("RU", "Россия", "Обход российских сайтов и локальной сети (рекомендуется)") to RoutingMode.BYPASS_RU_AND_LAN,
        Triple("CN", "Китай", "Региональный обход локальных адресов и LAN") to RoutingMode.BYPASS_RU_AND_LAN,
        Triple("IR", "Иран", "Глобальный туннель для всего трафика") to RoutingMode.ALL_TRAFFIC,
        Triple("OTHER", "Другая страна", "Весь трафик через VPN") to RoutingMode.ALL_TRAFFIC,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StepHeader(
            icon = Icons.Rounded.Public,
            title = "Страна и маршрутизация",
            subtitle = "Подберём оптимальные правила. Всегда можно изменить в Настройки → Маршрутизация",
        )
        Spacer(modifier = Modifier.height(6.dp))
        regions.forEach { (info, mode) ->
            val (code, title, desc) = info
            val isSelected = selectedRegion == code
            TactilePressable(
                onClick = { onSelectRegion(code, mode) },
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                borderColor = if (isSelected) MaterialTheme.colorScheme.primary else LumixTheme.extendedColors.border,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 15.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (isSelected) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun StepTheme(
    scrollState: androidx.compose.foundation.ScrollState,
    activeThemeId: String,
    onSelectTheme: (String) -> Unit,
) {
    val s = LumixUiStrings
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StepHeader(
            icon = Icons.Rounded.Palette,
            title = s.onbThemeTitle,
            subtitle = s.onbThemeSub,
        )
        AndroidThemePreviewCategoryGrid(
            activeThemeId = activeThemeId,
            onSelectTheme = onSelectTheme,
        )
    }
}

@Composable
private fun StepAddKey(
    importedBanner: String?,
    onImportPayload: (raw: String, customName: String?) -> Unit,
    onScanQrCamera: () -> Unit,
    onOpenAirShare: () -> Unit,
    onSkip: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showLinkDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var qrInlineError by remember { mutableStateOf<String?>(null) }

    val qrGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val image = InputImage.fromFilePath(context, uri)
            val opts = BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
            BarcodeScanning.getClient(opts).process(image)
                .addOnSuccessListener { barcodes ->
                    val raw = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue?.trim()
                    if (raw.isNullOrBlank()) {
                        qrInlineError = "QR-код на изображении не найден"
                    } else {
                        qrInlineError = null
                        showQrDialog = false
                        onImportPayload(raw, null)
                    }
                }
                .addOnFailureListener {
                    qrInlineError = "Не удалось прочитать изображение"
                }
        }.onFailure {
            qrInlineError = "Не удалось открыть файл"
        }
    }

    val s = LumixUiStrings
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StepHeader(
            icon = Icons.Rounded.ContentPaste,
            title = s.onbAddTitle,
            subtitle = s.onbAddSub,
        )

        if (importedBanner != null) {
            TactileCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = LumixTheme.extendedColors.connectedContainer.copy(alpha = 0.25f),
                borderColor = LumixTheme.extendedColors.connected,
                contentPadding = PaddingValues(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = LumixTheme.extendedColors.connected,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = importedBanner,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        AndroidOnboardingImportTile(
            icon = Icons.Rounded.ContentPaste,
            title = s.onbPasteTitle,
            subtitle = s.onbPasteSub,
            onClick = { showLinkDialog = true },
        )

        AndroidOnboardingImportTile(
            icon = Icons.Rounded.QrCodeScanner,
            title = s.onbQrTitle,
            subtitle = s.onbQrSub,
            onClick = {
                qrInlineError = null
                showQrDialog = true
            },
        )

        AndroidOnboardingImportTile(
            icon = Icons.Rounded.WifiTethering,
            title = s.onbAirShareTitle,
            subtitle = s.onbAirShareSub,
            onClick = onOpenAirShare,
        )

        TextButton(
            onClick = onSkip,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            Text(s.skip)
        }
    }

    if (showLinkDialog) {
        var nameInput by remember { mutableStateOf("") }
        var linkInput by remember { mutableStateOf("") }
        var inlineError by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { showLinkDialog = false }) {
            Surface(
                shape = TactileLargeSquircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, LumixTheme.extendedColors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Добавить подписку или ключ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Название (необязательно)") },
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
                        label = { Text("Ссылка подписки, ключ или JSON") },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TactilePressable(
                        onClick = {
                            val clip = clipboard.getText()?.text?.trim()
                            if (clip.isNullOrBlank()) {
                                inlineError = "Буфер обмена пуст или не содержит текста"
                            } else {
                                linkInput = clip
                                inlineError = null
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        containerColor = LumixTheme.extendedColors.surfaceAlt,
                        contentPadding = PaddingValues(vertical = 11.dp, horizontal = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Вставить из буфера обмена", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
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
                            onClick = { showLinkDialog = false },
                            modifier = Modifier.weight(1f),
                            shape = TactilePillShape,
                            containerColor = LumixTheme.extendedColors.surfaceAlt,
                            contentPadding = PaddingValues(vertical = 12.dp),
                        ) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text("Отмена", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                            }
                        }
                        TactilePressable(
                            onClick = {
                                if (linkInput.isBlank()) {
                                    inlineError = "Введите ссылку подписки или ключ"
                                } else {
                                    showLinkDialog = false
                                    onImportPayload(linkInput.trim(), nameInput.ifBlank { null })
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = TactilePillShape,
                            containerColor = MaterialTheme.colorScheme.primary,
                            borderColor = MaterialTheme.colorScheme.primary,
                            contentPadding = PaddingValues(vertical = 12.dp),
                        ) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text("Добавить", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQrDialog) {
        Dialog(onDismissRequest = { showQrDialog = false }) {
            Surface(
                shape = TactileLargeSquircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, LumixTheme.extendedColors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Добавить по QR-коду", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    AndroidOnboardingImportTile(
                        icon = Icons.Rounded.QrCodeScanner,
                        title = "Сканировать камерой",
                        subtitle = "Навести камеру на QR-код подписки",
                        onClick = {
                            showQrDialog = false
                            onScanQrCamera()
                        },
                    )
                    AndroidOnboardingImportTile(
                        icon = Icons.Rounded.Image,
                        title = "QR из галереи / файла",
                        subtitle = "Выбрать скриншот или фото с QR-кодом",
                        onClick = { qrGalleryLauncher.launch("image/*") },
                    )
                    AndroidOnboardingImportTile(
                        icon = Icons.Rounded.ContentPaste,
                        title = "QR / ссылка из буфера",
                        subtitle = "Импортировать скопированную ссылку",
                        onClick = {
                            val clip = clipboard.getText()?.text?.trim()
                            if (clip.isNullOrBlank()) {
                                qrInlineError = "Буфер обмена пуст"
                            } else {
                                showQrDialog = false
                                onImportPayload(clip, null)
                            }
                        },
                    )
                    if (qrInlineError != null) {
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
                            Text(qrInlineError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    TactilePressable(
                        onClick = { showQrDialog = false },
                        modifier = Modifier.fillMaxWidth(),
                        shape = TactilePillShape,
                        containerColor = LumixTheme.extendedColors.surfaceAlt,
                        contentPadding = PaddingValues(vertical = 11.dp),
                    ) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("Закрыть", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AndroidOnboardingImportTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    TactilePressable(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun StepUsefulFeatures(
    autoBoot: Boolean,
    onAutoBootChange: (Boolean) -> Unit,
    connectOnOpen: Boolean,
    onConnectOnOpenChange: (Boolean) -> Unit,
    killSwitch: Boolean,
    onKillSwitchChange: (Boolean) -> Unit,
    haptics: Boolean,
    onHapticsChange: (Boolean) -> Unit,
    onOpenAlwaysOnSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StepHeader(
            icon = Icons.Rounded.Tune,
            title = "Полезные функции",
            subtitle = "Настройте поведение приложения под себя",
        )
        Spacer(modifier = Modifier.height(4.dp))
        OnboardingSwitchRow("Автозапуск при загрузке", "Запускать VPN после перезагрузки устройства", autoBoot, onAutoBootChange)
        OnboardingSwitchRow("Подключаться при открытии", "Автоматически поднимать туннель при старте Lumix", connectOnOpen, onConnectOnOpenChange)
        OnboardingSwitchRow("Kill Switch", "Блокировать трафик при внезапном разрыве туннеля", killSwitch, onKillSwitchChange)
        OnboardingSwitchRow("Виброотклик", "Тактильные щелчки кнопок, тумблеров и подключения", haptics, onHapticsChange)

        TactilePressable(
            onClick = onOpenAlwaysOnSettings,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Постоянный VPN (Always-on)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("Открыть системные настройки VPN Android", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun OnboardingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    TactileCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AppleSwitch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun StepDiagnostics(
    optIn: Boolean,
    onOptInChange: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        StepHeader(
            icon = Icons.Rounded.BugReport,
            title = "Анонимная диагностика",
            subtitle = "Помогает быстрее находить и исправлять баги",
        )
        TactileCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Отчёты отправляются ТОЛЬКО если произойдёт сбой или краш приложения.",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Перед отправкой из логов строго вырезаются любые ключи, ссылки подписок, IP-адреса серверов, пароли и персональные данные. По умолчанию отключено.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        OnboardingSwitchRow(
            title = "Отправлять отчёты о сбоях",
            subtitle = "Добровольное участие (можно отключить в любой момент)",
            checked = optIn,
            onCheckedChange = onOptInChange,
        )
    }
}
