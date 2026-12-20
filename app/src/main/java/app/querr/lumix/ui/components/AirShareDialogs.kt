package app.querr.lumix.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.querr.lumix.core.network.AirSharePayload
import app.querr.lumix.core.network.AndroidAirShareManager
import app.querr.lumix.ui.theme.LumixTheme
import app.querr.lumix.ui.theme.lumixTr
import kotlinx.coroutines.launch

@Composable
fun AirShareSendDialog(
    title: String,
    data: String,
    type: String = "subscription",
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val manager = remember { AndroidAirShareManager(context.applicationContext) }
    val peers by manager.peers.collectAsStateWithLifecycle()
    val localIp by manager.localIp.collectAsStateWithLifecycle()
    val probesSent by manager.probesSent.collectAsStateWithLifecycle()
    val statusError by manager.statusError.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var sendingPeerId by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var delivered by remember { mutableStateOf(false) }
    var showDirectInput by remember { mutableStateOf(false) }
    var directEndpoint by remember { mutableStateOf("") }
    var directToken by remember { mutableStateOf("") }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            manager.reportError("Нет разрешения NEARBY_WIFI_DEVICES")
        }
        manager.startDiscovery()
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.NEARBY_WIFI_DEVICES) != PackageManager.PERMISSION_GRANTED
        ) {
            permLauncher.launch(Manifest.permission.NEARBY_WIFI_DEVICES)
        } else {
            manager.startDiscovery()
        }
    }

    DisposableEffect(Unit) {
        onDispose { manager.stopAll() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiTethering,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(lumixTr("Отправить по воздуху", "Send via AirShare", "隔空发送", "الإرسال عبر الشبكة المحلية"), fontWeight = FontWeight.SemiBold)
                }
                IconButton(
                    onClick = {
                        statusMessage = null
                        delivered = false
                        manager.startDiscovery()
                    },
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Обновить",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = lumixTr(
                        "Откройте «Добавить → По воздуху» на принимающем устройстве в той же сети Wi-Fi.",
                        "Open \"Add → AirShare\" on the receiving device on the same Wi-Fi network.",
                        "请在同一个 Wi-Fi 网络下的接收设备上打开「添加 → 隔空传输」。",
                        "افتح «إضافة ← النقل عبر الشبكة المحلية» على الجهاز المستلم المتصل بنفس شبكة Wi-Fi.",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (peers.isEmpty()) {
                    TactileCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = LumixTheme.extendedColors.surfaceAlt,
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )
                            Text(
                                text = lumixTr(
                                    "Поиск устройств в локальной сети…",
                                    "Searching for devices on the local network…",
                                    "正在搜索局域网内的设备…",
                                    "جارٍ البحث عن أجهزة في الشبكة المحلية…",
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    Text(
                        text = lumixTr(
                            "Не видите устройство? Проверьте, что оба устройства в одной сети Wi-Fi (без AP Isolation), или используйте подключение по IP / QR-код.",
                            "Can't see the device? Check that both devices are on the same Wi-Fi (with AP Isolation disabled), or use connect by IP / QR code.",
                            "看不到设备？请确认两台设备在同一个 Wi-Fi 下（未开启 AP 隔离），或使用按 IP 连接 / 二维码。",
                            "لا يظهر الجهاز؟ تأكد من اتصال الجهازين بنفس شبكة Wi-Fi (بدون عزل AP) أو استخدم الاتصال عبر IP / رمز QR.",
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        peers.forEach { peer ->
                            val isSending = sendingPeerId == peer.id
                            TactilePressable(
                                onClick = {
                                    if (sendingPeerId != null) return@TactilePressable
                                    sendingPeerId = peer.id
                                    statusMessage = null
                                    scope.launch {
                                        manager.sendToPeer(peer, type, title, data)
                                            .onSuccess {
                                                delivered = true
                                                statusMessage = "Отправлено на ${peer.name} (подтвердите на получателе)"
                                            }
                                            .onFailure { err ->
                                                statusMessage = "Ошибка: ${err.message ?: "нет ответа"}"
                                            }
                                        sendingPeerId = null
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = LumixTheme.extendedColors.surfaceAlt,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = platformIcon(peer.platform),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = peer.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${peer.platform.uppercase()} · ${peer.host}:${peer.port}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (isSending) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Direct IP fallback (bypasses router multicast/broadcast isolation)
                TextButton(
                    onClick = { showDirectInput = !showDirectInput },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                ) {
                    Text(
                        text = if (showDirectInput) {
                            lumixTr("Скрыть подключение по IP", "Hide connect by IP", "隐藏按 IP 连接", "إخفاء الاتصال عبر IP")
                        } else {
                            lumixTr("Подключиться по IP", "Connect by IP", "按 IP 连接", "الاتصال عبر IP")
                        },
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                AnimatedVisibility(visible = showDirectInput) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = directEndpoint,
                            onValueChange = { directEndpoint = it },
                            label = { Text(lumixTr("IP:порт получателя", "Receiver IP:port", "接收端 IP:端口", "IP:منفذ المستلم")) },
                            placeholder = { Text("192.168.1.42:54321") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = directToken,
                            onValueChange = { directToken = it },
                            label = { Text(lumixTr("Токен (необязательно)", "Token (optional)", "令牌（可选）", "الرمز (اختياري)")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                val parts = directEndpoint.trim().split(":")
                                val host = parts.getOrNull(0)?.trim().orEmpty()
                                val port = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 0
                                if (host.isBlank() || port <= 0 || sendingPeerId != null) {
                                    statusMessage = "Укажите адрес в формате IP:порт"
                                    return@Button
                                }
                                sendingPeerId = "direct"
                                statusMessage = null
                                delivered = false
                                scope.launch {
                                    manager.sendToDirect(host, port, directToken, type, title, data)
                                        .onSuccess {
                                            delivered = true
                                            statusMessage = "Отправлено на $host:$port"
                                        }
                                        .onFailure { err ->
                                            statusMessage = "Ошибка: ${err.message ?: "нет ответа"}"
                                        }
                                    sendingPeerId = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(lumixTr("Отправить по IP", "Send by IP", "按 IP 发送", "إرسال عبر IP"))
                        }
                    }
                }

                statusMessage?.let { msg ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (delivered) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = LumixTheme.extendedColors.connected,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (delivered) LumixTheme.extendedColors.connected else MaterialTheme.colorScheme.error,
                        )
                    }
                }

                // Compact diagnostic line
                Text(
                    text = buildString {
                        append("IP: ${localIp ?: "—"} · PROBE: $probesSent")
                        if (!statusError.isNullOrBlank()) append(" · $statusError")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = if (statusError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(lumixTr("Закрыть", "Close", "关闭", "إغلاق"))
            }
        },
    )
}

@Composable
fun AirShareReceiveDialog(
    onAccepted: (AirSharePayload) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val manager = remember { AndroidAirShareManager(context.applicationContext) }
    val incoming by manager.incomingPayload.collectAsStateWithLifecycle()
    val localIp by manager.localIp.collectAsStateWithLifecycle()
    val listenPort by manager.listenPort.collectAsStateWithLifecycle()
    val activeMode by manager.activeMode.collectAsStateWithLifecycle()
    val statusError by manager.statusError.collectAsStateWithLifecycle()

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            manager.reportError("Нет разрешения NEARBY_WIFI_DEVICES")
        }
        manager.startReceiver()
    }

    // Advertise ONLY while this receiver dialog is open!
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.NEARBY_WIFI_DEVICES) != PackageManager.PERMISSION_GRANTED
        ) {
            permLauncher.launch(Manifest.permission.NEARBY_WIFI_DEVICES)
        } else {
            manager.startReceiver()
        }
    }

    DisposableEffect(Unit) {
        onDispose { manager.stopAll() }
    }

    val payload = incoming
    if (payload != null) {
        AlertDialog(
            onDismissRequest = {
                manager.dismissIncoming()
            },
            shape = RoundedCornerShape(26.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(lumixTr("Входящая передача", "Incoming transfer", "收到传入共享", "نقل وارد"), fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${lumixTr("Отправитель", "Sender", "发送者", "المرسل")}: ${payload.senderName}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "${lumixTr("Тип", "Type", "类型", "النوع")}: ${
                            when (payload.type) {
                                "subscription" -> lumixTr("Подписка", "Subscription", "订阅", "اشتراك")
                                "json" -> lumixTr("JSON-конфигурация", "JSON configuration", "JSON 配置", "إعدادات JSON")
                                else -> lumixTr("Ссылка / ключ", "Link / key", "链接 / 密钥", "رابط / مفتاح")
                            }
                        }",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (payload.title.isNotBlank()) {
                        Text(
                            text = "Название: ${payload.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Text(
                        text = payload.data.take(160),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        manager.dismissIncoming()
                        onAccepted(payload)
                    },
                ) {
                    Text(lumixTr("Принять", "Accept", "接收", "قبول"))
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { manager.dismissIncoming() },
                ) {
                    Text(lumixTr("Отклонить", "Decline", "拒绝", "رفض"))
                }
            },
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            shape = RoundedCornerShape(26.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiTethering,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(lumixTr("Приём по воздуху", "Receive via AirShare", "隔空接收", "الاستقبال عبر الشبكة المحلية"), fontWeight = FontWeight.SemiBold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TactileCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = LumixTheme.extendedColors.surfaceAlt,
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                            )
                            Column {
                                Text(
                                    text = lumixTr(
                                        "Устройство видно в локальной сети",
                                        "This device is visible on the local network",
                                        "设备已在局域网中可见",
                                        "الجهاز مرئي على الشبكة المحلية",
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = lumixTr(
                                        "Зашифрованный канал ECDH + AES-GCM активен, пока открыто это окно.",
                                        "An encrypted ECDH + AES-GCM channel is active while this window is open.",
                                        "此窗口打开期间，ECDH + AES-GCM 加密通道保持开启。",
                                        "القناة المشفرة ECDH + AES-GCM نشطة طالما هذه النافذة مفتوحة.",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Text(
                        text = lumixTr(
                            "На втором устройстве нажмите «Поделиться QR → По воздуху» и выберите это устройство. Если устройства не видят друг друга — проверьте Wi-Fi (AP Isolation) или используйте прямой IP / QR-код.",
                            "On the other device, tap \"Share QR → AirShare\" and select this device. If devices cannot see each other, check Wi-Fi (AP Isolation) or use direct IP / QR code.",
                            "在另一台设备上点击「分享二维码 → 隔空传输」并选择此设备。如果无法互相发现，请检查 Wi-Fi（AP 隔离）或使用直连 IP / 二维码。",
                            "على الجهاز الآخر اضغط «مشاركة QR ← النقل عبر الشبكة المحلية» واختر هذا الجهاز. إذا لم يتعرف الجهازان على بعضهما، تحقق من Wi-Fi (عزل AP) أو استخدم IP مباشر / رمز QR.",
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    // Compact diagnostic line
                    Text(
                        text = buildString {
                            if (!localIp.isNullOrBlank() && listenPort > 0) {
                                append("$localIp:$listenPort")
                            } else {
                                append("IP: —")
                            }
                            if (activeMode.isNotBlank()) append(" · $activeMode")
                            if (!statusError.isNullOrBlank()) append(" · $statusError")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = if (statusError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text(lumixTr("Отмена", "Cancel", "取消", "إلغاء"))
                }
            },
        )
    }
}

private fun platformIcon(platform: String) = when (platform.lowercase()) {
    "android" -> Icons.Rounded.PhoneAndroid
    "tv", "android_tv" -> Icons.Rounded.Tv
    "macos", "darwin" -> Icons.Rounded.LaptopMac
    else -> Icons.Rounded.Computer
}
