package app.querr.lumix.ui.screens.profiles

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import app.querr.lumix.ui.components.LumixFloatingToastHost
import app.querr.lumix.ui.components.rememberLumixToastState
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.querr.lumix.domain.model.Subscription
import app.querr.lumix.ui.components.LatencyBadge
import app.querr.lumix.ui.components.SubscriptionSummaryCard
import app.querr.lumix.ui.screens.dashboard.DashboardEvent
import app.querr.lumix.ui.screens.dashboard.DashboardViewModel
import app.querr.lumix.ui.screens.dashboard.ServerProfileUiItem
import app.querr.lumix.ui.theme.LumixTheme
import app.querr.lumix.ui.theme.lumixTr
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import app.querr.lumix.core.common.LumixDeepLinkCommand
import app.querr.lumix.core.common.LumixDeepLinkParser
import app.querr.lumix.core.network.QrCodeGenerator
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import app.querr.lumix.ui.components.AirShareSendDialog
import app.querr.lumix.ui.components.TactileCard
import app.querr.lumix.ui.components.TactilePillShape
import app.querr.lumix.ui.components.TactilePressable
import app.querr.lumix.ui.components.TactileSquircleShape
import app.querr.lumix.ui.components.TileWatermarkKind
import app.querr.lumix.ui.components.TileWatermarkShape

private sealed interface ServersTab {
    val title: String
    data object All : ServersTab { override val title: String = "Все" }
    data class Sub(val subscription: Subscription) : ServersTab { override val title: String = subscription.name }
    data object Manual : ServersTab { override val title: String = "Вручную" }
}

private val ServerRowShape = RoundedCornerShape(18.dp)

/**
 * Full dedicated server & subscription selector screen with 60/120 FPS LazyColumn scrolling.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServersScreen(
    viewModel: DashboardViewModel,
    onServerSelected: () -> Unit,
    onOpenAddScreen: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val toastState = rememberLumixToastState()
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current

    val isListScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            if (event is DashboardEvent.ShowMessage) {
                toastState.show(event.message)
            }
        }
    }

    val hasManualProfiles = remember(uiState.profileItems) {
        uiState.profileItems.any { it.subscriptionId == null }
    }
    val tabs = remember(uiState.subscriptions, hasManualProfiles) {
        buildList {
            add(ServersTab.All)
            uiState.subscriptions.forEach { add(ServersTab.Sub(it)) }
            if (hasManualProfiles) add(ServersTab.Manual)
        }
    }

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortByPing by rememberSaveable { mutableStateOf(false) }
    var subCardExpanded by rememberSaveable { mutableStateOf(false) }
    var qrSharePayload by remember { mutableStateOf<Pair<String, String>?>(null) }
    var airSharePayload by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var renameSubTarget by remember { mutableStateOf<Subscription?>(null) }
    var renameSubDraft by remember { mutableStateOf("") }
    val safeTabIndex = selectedTabIndex.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))
    val activeTab = tabs.getOrElse(safeTabIndex) { ServersTab.All }

    val filteredItems = remember(uiState.profileItems, activeTab, searchQuery, sortByPing) {
        val base = when (activeTab) {
            ServersTab.All -> uiState.profileItems
            is ServersTab.Sub -> uiState.profileItems.filter { it.subscriptionId == activeTab.subscription.id }
            ServersTab.Manual -> uiState.profileItems.filter { it.subscriptionId == null }
        }
        val searched = if (searchQuery.isBlank()) {
            base
        } else {
            val q = searchQuery.trim().lowercase()
            base.filter { it.name.lowercase().contains(q) || it.subtitle.lowercase().contains(q) }
        }
        if (sortByPing) {
            searched.sortedBy { item ->
                val ms = item.latencyMs
                when {
                    ms == null -> Int.MAX_VALUE - 1
                    ms <= 0 -> Int.MAX_VALUE
                    else -> ms
                }
            }
        } else {
            searched
        }
    }

    val activeSubId = (activeTab as? ServersTab.Sub)?.subscription?.id

    val scaffoldBg = if (LumixTheme.hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.surface

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        containerColor = scaffoldBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = lumixTr("Серверы", "Servers", "服务器", "الخوادم"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                actions = {
                    TactilePressable(
                        onClick = { viewModel.onPingAll(activeSubId, autoSelectBest = false) },
                        enabled = !uiState.isPinging && filteredItems.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        containerColor = LumixTheme.extendedColors.surfaceAlt,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(modifier = Modifier.align(Alignment.Center)) {
                            if (uiState.isPinging) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = "Пинг всех серверов",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    TactilePressable(
                        onClick = onOpenAddScreen,
                        shape = RoundedCornerShape(14.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        borderColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(modifier = Modifier.align(Alignment.Center)) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Добавить",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))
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
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                ),
        ) {
            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(lumixTr("Поиск сервера или протокола…", "Search server or protocol…", "搜索服务器或协议…", "ابحث عن خادم أو بروتوكول…")) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Очистить", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = TactileSquircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            )

            // Single compact horizontally scrollable pill-chip filter row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { index, tab ->
                    FilterChip(
                        selected = index == safeTabIndex,
                        onClick = { selectedTabIndex = index },
                        shape = TactilePillShape,
                        label = {
                            Text(
                                text = tab.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
                FilterChip(
                    selected = sortByPing,
                    onClick = { sortByPing = !sortByPing },
                    shape = TactilePillShape,
                    leadingIcon = {
                        Icon(Icons.Rounded.Sort, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(lumixTr("По пингу", "By ping", "按延迟", "حسب البينغ")) },
                )
            }

            // Collapsible squircle subscription card
            if (activeTab is ServersTab.Sub) {
                val sub = activeTab.subscription
                TactileCard(
                    onClick = { subCardExpanded = !subCardExpanded },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        ),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sub.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${filteredItems.size} ${lumixTr("серверов", "servers", "个服务器", "خادم")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = if (subCardExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (subCardExpanded) {
                            SubscriptionSummaryCard(
                                subscription = sub,
                                isRefreshing = uiState.isRefreshing,
                                onRefresh = { viewModel.onRefreshSubscription(sub.id) },
                                onRename = {
                                    renameSubTarget = sub
                                    renameSubDraft = sub.name
                                },
                                onDelete = {
                                    viewModel.onDeleteSubscription(sub.id)
                                    selectedTabIndex = 0
                                },
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        qrSharePayload = "Подписка «${sub.name}»" to
                                            LumixDeepLinkParser.buildImportUri(sub.url, sub.name)
                                    },
                                    shape = TactilePillShape,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(lumixTr("Поделиться QR", "Share QR", "分享二维码", "مشاركة QR"))
                                }
                                Button(
                                    onClick = {
                                        airSharePayload = Triple(sub.name, sub.url, "subscription")
                                    },
                                    shape = TactilePillShape,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.WifiTethering, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(lumixTr("По воздуху", "AirShare", "隔空传输", "عبر الشبكة"))
                                }
                            }
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(4.dp))
            }

            if (isListScrolled) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                )
            }

            if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp, vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = lumixTr("Список серверов пуст", "Server list is empty", "服务器列表为空", "قائمة الخوادم فارغة"),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = lumixTr(
                                "Добавьте URL-подписку, вставьте ключ или отсканируйте QR-код",
                                "Add a subscription URL, paste a key, or scan a QR code",
                                "添加订阅链接、粘贴密钥或扫描二维码",
                                "أضف رابط اشتراك أو الصق مفتاحاً أو امسح رمز QR",
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = onOpenAddScreen) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(lumixTr("Добавить", "Add", "添加", "إضافة"))
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = 112.dp, // Clearance for Floating Dock Island
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(
                        key = "auto_select_fastest_row",
                        contentType = "auto_select_row",
                    ) {
                        AutoSelectServerRow(
                            isSelected = uiState.autoSelectFastest,
                            isPinging = uiState.isPinging,
                            activeProfileName = uiState.selectedProfile?.name,
                            activeLatencyMs = uiState.selectedProfile?.latencyMs,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.onEnableAutoSelectFastest()
                                onServerSelected()
                            },
                        )
                    }

                    items(
                        items = filteredItems,
                        key = { it.id },
                        contentType = { "server_row" },
                    ) { item ->
                        val isSelected = !uiState.autoSelectFastest && item.id == uiState.selectedProfile?.id
                        val onClick = remember(item.id) {
                            {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.onSelectProfileId(item.id)
                                onServerSelected()
                            }
                        }
                        val onDelete = remember(item.id) {
                            { viewModel.onDeleteProfile(item.id) }
                        }
                        val onToggleExclusion = remember(item.id, item.name) {
                            {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.onToggleAutoSelectExclusion(item.id, item.name)
                            }
                        }
                        SwipeableServerRow(
                            item = item,
                            isSelected = isSelected,
                            onClick = onClick,
                            onDelete = onDelete,
                            onToggleExclusion = onToggleExclusion,
                            onShareQr = {
                                if (item.rawUri.isNotBlank()) {
                                    qrSharePayload = item.name to
                                        LumixDeepLinkParser.buildImportUri(item.rawUri, item.name)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
    LumixFloatingToastHost(toastState = toastState)
    }

    renameSubTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameSubTarget = null },
            title = { Text(lumixTr("Переименовать подписку", "Rename subscription", "重命名订阅", "إعادة تسمية الاشتراك")) },
            text = {
                OutlinedTextField(
                    value = renameSubDraft,
                    onValueChange = { renameSubDraft = it },
                    singleLine = true,
                    label = { Text(lumixTr("Название", "Name", "名称", "الاسم")) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val newName = renameSubDraft.trim()
                        if (newName.isNotEmpty()) {
                            viewModel.onRenameSubscription(target.id, newName)
                        }
                        renameSubTarget = null
                    },
                    enabled = renameSubDraft.isNotBlank(),
                ) {
                    Text(lumixTr("Сохранить", "Save", "保存", "حفظ"))
                }
            },
            dismissButton = {
                TextButton(onClick = { renameSubTarget = null }) {
                    Text(lumixTr("Отмена", "Cancel", "取消", "إلغاء"))
                }
            },
        )
    }

    val activeQr = qrSharePayload
    if (activeQr != null) {
        val context = LocalContext.current
        val clipboard = LocalClipboardManager.current
        val qrBitmap = remember(activeQr.second) { QrCodeGenerator.generate(activeQr.second, sizePx = 512) }
        val sourceUrl = remember(activeQr.second) {
            (LumixDeepLinkParser.parse(activeQr.second) as? LumixDeepLinkCommand.Import)?.url ?: activeQr.second
        }
        val saveJsonLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json"),
        ) { uri ->
            if (uri != null) {
                runCatching {
                    fun esc(s: String) = s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
                    val jsonPayload = """
                        {
                          "lumixShare": true,
                          "version": "1.0.2",
                          "title": "${esc(activeQr.first)}",
                          "url": "${esc(sourceUrl)}",
                          "lumixUri": "${esc(activeQr.second)}"
                        }
                    """.trimIndent() + "\n"
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(jsonPayload.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    Toast.makeText(context, "Сохранено в JSON", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "Ошибка сохранения JSON", Toast.LENGTH_SHORT).show()
                }
            }
        }

        AlertDialog(
            onDismissRequest = { qrSharePayload = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text(activeQr.first, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (qrBitmap != null) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White,
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "QR-код",
                                modifier = Modifier
                                    .padding(12.dp)
                                    .size(200.dp),
                            )
                        }
                    }
                    Text(
                        text = lumixTr(
                            "Отсканируйте QR или нажмите на ссылку ниже, чтобы скопировать:",
                            "Scan the QR code or tap the link below to copy:",
                            "扫描二维码或点击下方链接复制：",
                            "امسح رمز QR أو اضغط على الرابط أدناه للنسخ:",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                clipboard.setText(AnnotatedString(sourceUrl))
                                Toast.makeText(context, "Ссылка скопирована", Toast.LENGTH_SHORT).show()
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = sourceUrl,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Копировать ссылку",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Button(
                        onClick = {
                            val isSub = sourceUrl.startsWith("http", ignoreCase = true)
                            qrSharePayload = null
                            airSharePayload = Triple(activeQr.first, sourceUrl, if (isSub) "subscription" else "uri")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.WifiTethering, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(lumixTr("По воздуху (Wi-Fi)", "AirShare (Wi-Fi)", "隔空传输 (Wi-Fi)", "عبر الشبكة (Wi-Fi)"))
                    }
                    OutlinedButton(
                        onClick = {
                            val safeName = activeQr.first.replace(Regex("[^a-zA-Z0-9а-яА-Я._-]"), "_").take(40).ifBlank { "lumix_share" }
                            saveJsonLauncher.launch("${safeName}.json")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(lumixTr("Сохранить как JSON", "Save as JSON", "保存为 JSON", "حفظ كـ JSON"))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(sourceUrl))
                        Toast.makeText(context, "Ссылка скопирована", Toast.LENGTH_SHORT).show()
                    },
                ) {
                    Text(lumixTr("Копировать", "Copy", "复制", "نسخ"))
                }
            },
            dismissButton = {
                TextButton(onClick = { qrSharePayload = null }) {
                    Text(lumixTr("Закрыть", "Close", "关闭", "إغلاق"))
                }
            },
        )
    }

    val activeAir = airSharePayload
    if (activeAir != null) {
        AirShareSendDialog(
            title = activeAir.first,
            data = activeAir.second,
            type = activeAir.third,
            onDismiss = { airSharePayload = null },
        )
    }
}

@Composable
private fun AutoSelectServerRow(
    isSelected: Boolean,
    isPinging: Boolean,
    activeProfileName: String?,
    activeLatencyMs: Int?,
    onClick: () -> Unit,
) {
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
    }
    val borderColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ServerRowShape)
            .background(containerColor)
            .then(
                if (isSelected) {
                    Modifier.border(width = 1.5.dp, color = borderColor, shape = ServerRowShape)
                } else {
                    Modifier
                },
            )
            .clickable(enabled = !isPinging, onClick = onClick),
    ) {
        TileWatermarkShape(
            kind = TileWatermarkKind.SOFT_STAR_5,
            color = MaterialTheme.colorScheme.primary,
            isAccent = isSelected,
            isActive = isSelected,
            phaseKey = "auto_select",
            watermarkSize = 84.dp,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(TactileSquircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                if (isPinging && isSelected) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Автовыбор",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lumixTr("Автовыбор", "Auto-select", "自动选择", "اختيار تلقائي"),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = if (isSelected && activeProfileName != null) {
                        "${lumixTr("Самый быстрый", "Fastest", "最快", "الأسرع")} · $activeProfileName"
                    } else {
                        lumixTr(
                            "Автоматически выбирать сервер с минимальным пингом",
                            "Automatically pick the server with the lowest ping",
                            "自动选择延迟最低的服务器",
                            "اختيار الخادم الأقل بينغ تلقائياً",
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isSelected && activeLatencyMs != null) {
                Spacer(modifier = Modifier.width(8.dp))
                LatencyBadge(latencyMs = activeLatencyMs)
            }

            if (isSelected) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Выбрано",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableServerRow(
    item: ServerProfileUiItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onToggleExclusion: () -> Unit,
    onShareQr: () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onToggleExclusion()
            }
            // Return false so the card springs back cleanly instead of dismissing from the list
            false
        },
        positionalThreshold = { totalDistance -> totalDistance * 0.28f },
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val bgColor = if (item.isExcludedFromAutoSelect) {
                MaterialTheme.colorScheme.tertiaryContainer
            } else {
                MaterialTheme.colorScheme.errorContainer
            }
            val fgColor = if (item.isExcludedFromAutoSelect) {
                MaterialTheme.colorScheme.onTertiaryContainer
            } else {
                MaterialTheme.colorScheme.onErrorContainer
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(ServerRowShape)
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (item.isExcludedFromAutoSelect) {
                        Icons.Rounded.AutoAwesome
                    } else {
                        Icons.Rounded.VisibilityOff
                    },
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (item.isExcludedFromAutoSelect) {
                        lumixTr("В автовыбор", "Include", "加入自动", "تضمين")
                    } else {
                        lumixTr("Исключить", "Exclude", "排除", "استبعاد")
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = fgColor,
                )
            }
        },
    ) {
        DedicatedServerRow(
            item = item,
            isSelected = isSelected,
            onClick = onClick,
            onDelete = onDelete,
            onShareQr = onShareQr,
        )
    }
}

@Composable
private fun DedicatedServerRow(
    item: ServerProfileUiItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onShareQr: () -> Unit,
) {
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderColor = MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ServerRowShape)
            .background(containerColor)
            .then(
                if (isSelected) {
                    Modifier.border(width = 1.5.dp, color = borderColor, shape = ServerRowShape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            if (item.countryFlag != null) {
                Text(text = item.countryFlag, style = MaterialTheme.typography.titleMedium)
            } else {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (item.isExcludedFromAutoSelect) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Text(
                            text = lumixTr("Без авто", "No auto", "不自动", "مستثنى"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        LatencyBadge(latencyMs = item.latencyMs)

        if (item.rawUri.isNotBlank()) {
            IconButton(
                onClick = onShareQr,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = "Поделиться QR",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp),
                )
            }
        }

        if (isSelected) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Выбрано",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        } else if (item.canDelete) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Удалить",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
