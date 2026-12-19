package app.querr.lumix.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.querr.lumix.core.network.AirSharePayload
import app.querr.lumix.core.network.AirSharePeer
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
    val scope = rememberCoroutineScope()

    var sendingPeerId by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var delivered by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        manager.startDiscovery()
        onDispose { manager.stopAll() }
    }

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
                Text("Отправить по воздуху", fontWeight = FontWeight.SemiBold)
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
                        text = "Не видите устройство? Проверьте, что оба устройства в одной сети Wi-Fi (без AP Isolation), или используйте QR-код.",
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
                                            text = "${peer.platform.uppercase()} · ${peer.host}",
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

    // Advertise ONLY while this receiver dialog is open!
    DisposableEffect(Unit) {
        manager.startReceiver()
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
                        text = "На втором устройстве нажмите «Поделиться QR → По воздуху» и выберите это устройство. Если устройства не видят друг друга — проверьте Wi-Fi (AP Isolation) или используйте QR-код.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
