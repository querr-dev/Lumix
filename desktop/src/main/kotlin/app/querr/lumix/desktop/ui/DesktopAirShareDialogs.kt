package app.querr.lumix.desktop.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.querr.lumix.desktop.core.DesktopAirShareManager
import app.querr.lumix.desktop.core.DesktopAirSharePayload
import app.querr.lumix.desktop.platform.DesktopPlatform
import kotlinx.coroutines.launch

private val DesktopPressSpring = spring<Float>(dampingRatio = 0.68f, stiffness = 400f)

/**
 * Tactile Apple-style pressable surface for Desktop (solid fill, 1px border, spring press, hover highlight, NO blur).
 */
@Composable
fun DesktopTactilePressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = DesktopSquircleShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.955f else 1f,
        animationSpec = DesktopPressSpring,
        label = "desktopTactileScale",
    )

    val bg by animateColorAsState(
        targetValue = when {
            !enabled -> containerColor.copy(alpha = 0.6f)
            isPressed -> lerp(containerColor, MaterialTheme.colorScheme.onSurface, 0.08f)
            isHovered -> lerp(containerColor, MaterialTheme.colorScheme.onSurface, 0.04f)
            else -> containerColor
        },
        animationSpec = tween(120),
        label = "desktopTactileBg",
    )

    val effectiveBorder = if (isHovered && enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.75f) else borderColor

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bg)
            .border(BorderStroke(1.dp, effectiveBorder), shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun DesktopAirShareSendDialog(
    title: String,
    data: String,
    type: String = "subscription",
    isTunActive: Boolean = false,
    onDismiss: () -> Unit,
) {
    val manager = remember { DesktopAirShareManager() }
    val peers by manager.peers.collectAsState()
    val localIp by manager.localIp.collectAsState()
    val probesSent by manager.probesSent.collectAsState()
    val statusError by manager.statusError.collectAsState()
    val scope = rememberCoroutineScope()
    val s = LumixDesktopStrings
    val isEn = s === DesktopStringsEn
    val isZh = s === DesktopStringsZh
    val isAr = s === DesktopStringsAr

    var sendingPeerId by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var delivered by remember { mutableStateOf(false) }
    var showDirectInput by remember { mutableStateOf(false) }
    var directEndpoint by remember { mutableStateOf("") }
    var directToken by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        manager.startDiscovery()
        onDispose { manager.stopAll() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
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
                    Text(
                        when {
                            isEn -> "Send via AirShare"
                            isZh -> "隔空发送"
                            isAr -> "الإرسال عبر الشبكة المحلية"
                            else -> "Отправить по воздуху"
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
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
                        contentDescription = when {
                            isEn -> "Refresh discovery"
                            isZh -> "刷新搜索"
                            isAr -> "تحديث البحث"
                            else -> "Обновить поиск"
                        },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = when {
                        isEn -> "Open \"Add → AirShare\" on the receiving device on the same Wi-Fi network."
                        isZh -> "请在同一个 Wi-Fi 网络下的接收设备上打开「添加 → 隔空传输」。"
                        isAr -> "افتح «إضافة ← النقل عبر الشبكة المحلية» على الجهاز المستلم المتصل بنفس شبكة Wi-Fi."
                        else -> "Откройте «Добавить → По воздуху» на принимающем устройстве в той же сети Wi-Fi."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (isTunActive) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = when {
                                isEn -> "TUN mode is active: make sure local network (LAN) bypasses the tunnel."
                                isZh -> "TUN 模式已开启：请确保局域网 (LAN) 流量绕过隧道。"
                                isAr -> "وضع TUN مفعّل: تأكد من تجاوز الشبكة المحلية (LAN) للنفق."
                                else -> "Включён TUN-режим: убедитесь, что локальная сеть (LAN) идёт в обход туннеля."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (peers.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(DesktopSquircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, DesktopSquircleShape)
                            .padding(16.dp),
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
                                text = when {
                                    isEn -> "Searching for devices on the local network…"
                                    isZh -> "正在搜索局域网内的设备…"
                                    isAr -> "جارٍ البحث عن أجهزة في الشبكة المحلية…"
                                    else -> "Поиск устройств в локальной сети…"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }

                    Text(
                        text = buildString {
                            append(
                                when {
                                    isEn -> "Can't see the device? Check that both devices are on the same Wi-Fi network (with AP Isolation disabled), or use a QR code."
                                    isZh -> "看不到设备？请确认两台设备在同一个 Wi-Fi 下（未开启 AP 隔离），或改用二维码。"
                                    isAr -> "لا يظهر الجهاز؟ تأكد من اتصال الجهازين بنفس شبكة Wi-Fi (بدون عزل AP) أو استخدم رمز QR."
                                    else -> "Не видите устройство? Проверьте, что оба устройства в одной сети Wi-Fi (без изоляции клиентов / AP Isolation), или используйте QR-код."
                                },
                            )
                            if (DesktopPlatform.isWindows) {
                                append(
                                    when {
                                        isEn -> " On Windows, make sure Firewall allows Lumix on private networks (UDP port 45454)."
                                        isZh -> " 在 Windows 上，请确保防火墙允许 Lumix 访问专用网络（UDP 端口 45454）。"
                                        isAr -> " على Windows، تأكد من أن جدار الحماية يسمح لـ Lumix بالوصول إلى الشبكة الخاصة (منفذ UDP 45454)."
                                        else -> " На Windows убедитесь, что Брандмауэр разрешает Lumix доступ к частной сети (порт UDP 45454)."
                                    },
                                )
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        peers.forEach { peer ->
                            val isSending = sendingPeerId == peer.id
                            DesktopTactilePressable(
                                onClick = {
                                    if (sendingPeerId != null) return@DesktopTactilePressable
                                    sendingPeerId = peer.id
                                    statusMessage = null
                                    scope.launch {
                                        manager.sendToPeer(peer, type, title, data)
                                            .onSuccess {
                                                delivered = true
                                                statusMessage = when {
                                                    isEn -> "Sent to ${peer.name} (confirm on receiver)"
                                                    isZh -> "已发送至 ${peer.name}（请在接收端确认）"
                                                    isAr -> "تم الإرسال إلى ${peer.name} (أكّد على الجهاز المستلم)"
                                                    else -> "Отправлено на ${peer.name} (подтвердите на получателе)"
                                                }
                                            }
                                            .onFailure { err ->
                                                val fallback = when {
                                                    isEn -> "no response"
                                                    isZh -> "无响应"
                                                    isAr -> "لا يوجد رد"
                                                    else -> "нет ответа"
                                                }
                                                statusMessage = when {
                                                    isEn -> "Send error: ${err.message ?: fallback}"
                                                    isZh -> "发送失败：${err.message ?: fallback}"
                                                    isAr -> "خطأ في الإرسال: ${err.message ?: fallback}"
                                                    else -> "Ошибка отправки: ${err.message ?: fallback}"
                                                }
                                            }
                                        sendingPeerId = null
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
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
                                            imageVector = desktopPlatformIcon(peer.platform),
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

                // Direct IP fallback (bypasses router multicast/broadcast isolation)
                TextButton(
                    onClick = { showDirectInput = !showDirectInput },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                ) {
                    Text(
                        text = when {
                            isEn -> if (showDirectInput) "Hide connect by IP" else "Connect by IP"
                            isZh -> if (showDirectInput) "隐藏按 IP 连接" else "按 IP 连接"
                            isAr -> if (showDirectInput) "إخفاء الاتصال عبر IP" else "الاتصال عبر IP"
                            else -> if (showDirectInput) "Скрыть подключение по IP" else "Подключиться по IP"
                        },
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                AnimatedVisibility(visible = showDirectInput) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = directEndpoint,
                            onValueChange = { directEndpoint = it },
                            label = { Text(if (isEn) "Receiver IP:port" else if (isZh) "接收端 IP:端口" else if (isAr) "IP:منفذ المستلم" else "IP:порт получателя") },
                            placeholder = { Text("192.168.1.42:54321") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = directToken,
                            onValueChange = { directToken = it },
                            label = { Text(if (isEn) "Token (optional)" else if (isZh) "令牌（可选）" else if (isAr) "الرمز (اختياري)" else "Токен (необязательно)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                val parts = directEndpoint.trim().split(":")
                                val host = parts.getOrNull(0)?.trim().orEmpty()
                                val port = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 0
                                if (host.isBlank() || port <= 0 || sendingPeerId != null) {
                                    statusMessage = if (isEn) "Enter address as IP:port" else "Укажите адрес в формате IP:порт"
                                    return@Button
                                }
                                sendingPeerId = "direct"
                                statusMessage = null
                                delivered = false
                                scope.launch {
                                    manager.sendToDirect(host, port, directToken, type, title, data)
                                        .onSuccess {
                                            delivered = true
                                            statusMessage = if (isEn) "Sent to $host:$port" else "Отправлено на $host:$port"
                                        }
                                        .onFailure { err ->
                                            statusMessage = "${if (isEn) "Error" else "Ошибка"}: ${err.message ?: "нет ответа"}"
                                        }
                                    sendingPeerId = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (isEn) "Send by IP" else if (isZh) "按 IP 发送" else if (isAr) "إرسال عبر IP" else "Отправить по IP")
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
                                tint = LumixDesktopStyle.extendedColors.connected,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (delivered) LumixDesktopStyle.extendedColors.connected else MaterialTheme.colorScheme.error,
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
                Text(s.close)
            }
        },
    )
}

@Composable
fun DesktopAirShareReceiveDialog(
    isTunActive: Boolean = false,
    onAccepted: (DesktopAirSharePayload) -> Unit,
    onDismiss: () -> Unit,
) {
    val manager = remember { DesktopAirShareManager() }
    val incoming by manager.incoming.collectAsState()
    val localIp by manager.localIp.collectAsState()
    val listenPort by manager.listenPort.collectAsState()
    val activeMode by manager.activeMode.collectAsState()
    val statusError by manager.statusError.collectAsState()
    val s = LumixDesktopStrings
    val isEn = s === DesktopStringsEn
    val isZh = s === DesktopStringsZh
    val isAr = s === DesktopStringsAr

    // Advertise ONLY while this receiver dialog is open!
    DisposableEffect(Unit) {
        manager.startReceiver()
        onDispose { manager.stopAll() }
    }

    val payload = incoming
    if (payload != null) {
        AlertDialog(
            onDismissRequest = { manager.dismissIncoming() },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = {
                Text(
                    when {
                        isEn -> "Incoming transfer"
                        isZh -> "收到传入共享"
                        isAr -> "نقل وارد"
                        else -> "Входящая передача"
                    },
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when {
                            isEn -> "Sender: ${payload.senderName}"
                            isZh -> "发送者：${payload.senderName}"
                            isAr -> "المرسل: ${payload.senderName}"
                            else -> "Отправитель: ${payload.senderName}"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    val typeLabel = when (payload.type) {
                        "subscription" -> when {
                            isEn -> "Subscription"
                            isZh -> "订阅"
                            isAr -> "اشتراك"
                            else -> "Подписка"
                        }
                        "json" -> when {
                            isEn -> "JSON configuration"
                            isZh -> "JSON 配置"
                            isAr -> "إعدادات JSON"
                            else -> "JSON-конфигурация"
                        }
                        else -> when {
                            isEn -> "Link / key"
                            isZh -> "链接 / 密钥"
                            isAr -> "رابط / مفتاح"
                            else -> "Ссылка / ключ"
                        }
                    }
                    Text(
                        text = when {
                            isEn -> "Type: $typeLabel"
                            isZh -> "类型：$typeLabel"
                            isAr -> "النوع: $typeLabel"
                            else -> "Тип: $typeLabel"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (payload.title.isNotBlank()) {
                        Text(
                            text = when {
                                isEn -> "Name: ${payload.title}"
                                isZh -> "名称：${payload.title}"
                                isAr -> "الاسم: ${payload.title}"
                                else -> "Название: ${payload.title}"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Text(
                        text = payload.data.take(180),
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
                    Text(
                        when {
                            isEn -> "Accept"
                            isZh -> "接收"
                            isAr -> "قبول"
                            else -> "Принять"
                        },
                    )
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { manager.dismissIncoming() }) {
                    Text(
                        when {
                            isEn -> "Decline"
                            isZh -> "拒绝"
                            isAr -> "رفض"
                            else -> "Отклонить"
                        },
                    )
                }
            },
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            shape = RoundedCornerShape(24.dp),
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
                    Text(
                        when {
                            isEn -> "Receive via AirShare"
                            isZh -> "隔空接收"
                            isAr -> "الاستقبال عبر الشبكة المحلية"
                            else -> "Приём по воздуху"
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(DesktopSquircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, DesktopSquircleShape)
                            .padding(16.dp),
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
                                    text = when {
                                        isEn -> "This device is visible on the local network"
                                        isZh -> "设备已在局域网中可见"
                                        isAr -> "الجهاز مرئي على الشبكة المحلية"
                                        else -> "Устройство видно в локальной сети"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = when {
                                        isEn -> "An encrypted ECDH + AES-GCM channel is active while this window is open."
                                        isZh -> "此窗口打开期间，ECDH + AES-GCM 加密通道保持开启。"
                                        isAr -> "القناة المشفرة \u2066ECDH + AES-GCM\u2069 نشطة طالما هذه النافذة مفتوحة."
                                        else -> "Зашифрованный канал ECDH + AES-GCM активен, пока открыто это окно."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (isTunActive) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = when {
                                    isEn -> "TUN mode is active: make sure local network bypasses VPN."
                                    isZh -> "TUN 模式已开启：请确保局域网流量绕过 VPN。"
                                    isAr -> "وضع TUN مفعّل: تأكد من تجاوز الشبكة المحلية لـ VPN."
                                    else -> "Включён TUN-режим: убедитесь, что локальная сеть доступна в обход VPN."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Text(
                        text = buildString {
                            append(
                                when {
                                    isEn -> "On the other device, click \"Share QR → AirShare\" and select this device. If devices cannot see each other, check Wi-Fi (AP Isolation) or use a QR code."
                                    isZh -> "在另一台设备上点击「分享二维码 → 隔空传输」并选择此设备。如果无法互相发现，请检查 Wi-Fi（AP 隔离）或改用二维码。"
                                    isAr -> "على الجهاز الآخر اضغط «مشاركة QR ← النقل عبر الشبكة المحلية» واختر هذا الجهاز. إذا لم يتعرف الجهازان على بعضهما، تحقق من Wi-Fi (عزل AP) أو استخدم رمز QR."
                                    else -> "На втором устройстве нажмите «Поделиться QR → По воздуху» и выберите это устройство. Если устройства не видят друг друга — проверьте Wi-Fi (изоляцию клиентов / AP Isolation) или используйте QR-код."
                                },
                            )
                            if (DesktopPlatform.isWindows) {
                                append(
                                    when {
                                        isEn -> " On Windows, allow access in Firewall for private networks."
                                        isZh -> " 在 Windows 上，请在防火墙中允许访问专用网络。"
                                        isAr -> " على Windows، اسمح بالوصول في جدار الحماية للشبكة الخاصة."
                                        else -> " На Windows разрешите доступ в Брандмауэре для частной сети."
                                    },
                                )
                            }
                        },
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
                    Text(s.cancel)
                }
            },
        )
    }
}

private fun desktopPlatformIcon(platform: String) = when (platform.lowercase()) {
    "android" -> Icons.Rounded.PhoneAndroid
    "tv", "android_tv" -> Icons.Rounded.Tv
    "macos", "darwin" -> Icons.Rounded.LaptopMac
    else -> Icons.Rounded.Computer
}
