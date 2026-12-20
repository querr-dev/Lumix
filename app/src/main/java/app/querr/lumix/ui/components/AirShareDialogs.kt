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
                    Text("Отправить по воздуху", fontWeight = FontWeight.SemiBold)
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
                    text = "Откройте «Добавить → По воздуху» на принимающем устройстве в той же сети Wi-Fi.",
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
                                text = "Поиск устройств в локальной сети…",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    Text(
                        text = "Не видите устройство? Проверьте, что оба устройства в одной сети Wi-Fi (без AP Isolation), или используйте подключение по IP / QR-код.",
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
                        text = if (showDirectInput) "Скрыть подключение по IP" else "Подключиться по IP",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                AnimatedVisibility(visible = showDirectInput) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = directEndpoint,
                            onValueChange = { directEndpoint = it },
                            label = { Text("IP:порт получателя") },
                            placeholder = { Text("192.168.1.42:54321") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = directToken,
                            onValueChange = { directToken = it },
                            label = { Text("Токен (необязательно)") },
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
                            Text("Отправить по IP")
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
                Text("Закрыть")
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
            title = { Text("Входящая передача", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Отправитель: ${payload.senderName}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Тип: ${
                            when (payload.type) {
                                "subscription" -> "Подписка"
                                "json" -> "JSON-конфигурация"
                                else -> "Ссылка / ключ"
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
                    Text("Принять")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { manager.dismissIncoming() },
                ) {
                    Text("Отклонить")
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
                    Text("Приём по воздуху", fontWeight = FontWeight.SemiBold)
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
                                    text = "Устройство видно в локальной сети",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Зашифрованный канал ECDH + AES-GCM активен, пока открыто это окно.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Text(
                        text = "На втором устройстве нажмите «Поделиться QR → По воздуху» и выберите это устройство. Если устройства не видят друг друга — проверьте Wi-Fi (AP Isolation) или используйте прямой IP / QR-код.",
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
                    Text("Отмена")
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
