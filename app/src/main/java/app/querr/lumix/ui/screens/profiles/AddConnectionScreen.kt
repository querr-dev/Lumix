package app.querr.lumix.ui.screens.profiles

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.WifiTethering
import app.querr.lumix.ui.components.AirShareReceiveDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import app.querr.lumix.ui.components.LumixFloatingToastHost
import app.querr.lumix.ui.components.TactilePressable
import app.querr.lumix.ui.components.TileWatermarkKind
import app.querr.lumix.ui.components.rememberLumixToastState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.querr.lumix.ui.screens.dashboard.DashboardEvent
import app.querr.lumix.ui.screens.dashboard.DashboardViewModel
import app.querr.lumix.ui.theme.LumixTheme
import app.querr.lumix.ui.theme.lumixTr
import androidx.compose.ui.graphics.Color

/**
 * Dedicated Material 3 Expressive screen for adding subscriptions (URL) or proxy profiles
 * via Clipboard, QR-code scanner, or manual paste.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddConnectionScreen(
    viewModel: DashboardViewModel,
    onOpenQrScanner: () -> Unit,
    onImportCompleted: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val toastState = rememberLumixToastState()
    val clipboard = LocalClipboardManager.current

    var inputText by rememberSaveable { mutableStateOf("") }
    var customName by rememberSaveable { mutableStateOf("") }
    var showAirShareReceive by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is DashboardEvent.ShowMessage) {
                toastState.show(event.message)
                if (
                    event.message.startsWith("Подписка") ||
                    event.message.startsWith("Импортировано")
                ) {
                    inputText = ""
                    customName = ""
                    onImportCompleted()
                }
            }
        }
    }

    val scaffoldBg = if (LumixTheme.hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.surface

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = scaffoldBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = lumixTr("Добавить", "Add", "添加", "إضافة"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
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
            // Expressive quick action tiles (Clipboard + QR Scanner + AirShare "По воздуху")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickImportCard(
                    title = lumixTr("Из буфера", "Clipboard", "剪贴板", "من الحافظة"),
                    subtitle = lumixTr("Вставить ссылку", "Paste link", "粘贴链接", "لصق رابط"),
                    icon = Icons.Rounded.ContentPaste,
                    watermark = TileWatermarkKind.CLOVER_4,
                    onClick = {
                        val text = clipboard.getText()?.text?.trim()
                        if (!text.isNullOrBlank()) {
                            inputText = text
                            viewModel.onImportFromText(text)
                        }
                    },
                    modifier = Modifier.weight(1f),
                )

                QuickImportCard(
                    title = lumixTr("QR-код", "QR code", "二维码", "رمز QR"),
                    subtitle = lumixTr("Камера", "Camera", "相机", "الكاميرا"),
                    icon = Icons.Rounded.QrCodeScanner,
                    watermark = TileWatermarkKind.GEM,
                    onClick = onOpenQrScanner,
                    modifier = Modifier.weight(1f),
                )

                QuickImportCard(
                    title = lumixTr("По воздуху", "AirShare", "隔空传输", "عبر الشبكة"),
                    subtitle = lumixTr("По Wi-Fi", "Local Wi-Fi", "局域网", "Wi-Fi محلي"),
                    icon = Icons.Rounded.WifiTethering,
                    watermark = TileWatermarkKind.COOKIE_12,
                    onClick = { showAirShareReceive = true },
                    modifier = Modifier.weight(1f),
                )
            }

            if (showAirShareReceive) {
                AirShareReceiveDialog(
                    onAccepted = { payload ->
                        showAirShareReceive = false
                        viewModel.onImportFromText(
                            payload.data,
                            payload.title.takeIf { it.isNotBlank() },
                        )
                    },
                    onDismiss = { showAirShareReceive = false },
                )
            }

            // Manual URL / Key input card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    ),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = lumixTr("Ссылка подписки или конфиг", "Subscription URL or config", "订阅链接或配置", "رابط الاشتراك أو الإعداد"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = lumixTr(
                            "Поддерживаются URL подписок (https://...), а также VLESS, VMess, Trojan, Shadowsocks, Hysteria 2, TUIC, WireGuard (.conf), SOCKS5 и HTTP(S).",
                            "Supports subscription URLs (https://...), as well as VLESS, VMess, Trojan, Shadowsocks, Hysteria 2, TUIC, WireGuard (.conf), SOCKS5, and HTTP(S).",
                            "支持订阅链接 (https://...) 以及 VLESS、VMess、Trojan、Shadowsocks、Hysteria 2、TUIC、WireGuard (.conf)、SOCKS5 和 HTTP(S)。",
                            "يدعم روابط الاشتراك (https://...) بالإضافة إلى VLESS و VMess و Trojan و Shadowsocks و Hysteria 2 و TUIC و WireGuard (.conf) و SOCKS5 و HTTP(S).",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        label = { Text(lumixTr("URL подписки или ключ", "Subscription URL or key", "订阅链接或密钥", "رابط الاشتراك أو المفتاح")) },
                        singleLine = false,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                    )

                    if (inputText.trim().startsWith("http", ignoreCase = true)) {
                        OutlinedTextField(
                            value = customName,
                            onValueChange = { customName = it },
                            label = { Text(lumixTr("Название подписки (необязательно)", "Subscription name (optional)", "订阅名称（可选）", "اسم الاشتراك (اختياري)")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.onImportFromText(
                                inputText,
                                customName.takeIf { it.isNotBlank() },
                            )
                        },
                        enabled = inputText.isNotBlank() && !uiState.isImporting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        if (uiState.isImporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(lumixTr("Импортировать", "Import", "导入", "استيراد"))
                        }
                    }
                }
            }
        }
    }
    LumixFloatingToastHost(toastState = toastState)
    }
}

@Composable
private fun QuickImportCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    watermark: TileWatermarkKind = TileWatermarkKind.NONE,
) {
    TactilePressable(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        watermark = watermark,
        watermarkColor = MaterialTheme.colorScheme.onSecondaryContainer,
        phaseKey = title,
        watermarkSize = 68.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                modifier = Modifier.size(28.dp),
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f),
                )
            }
        }
    }
}
