package app.querr.lumix.desktop.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.querr.lumix.desktop.platform.DesktopPlatform

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DesktopSplitTunnelingScreen(
    selectedApps: Set<String>,
    allowListMode: Boolean,
    loadRunningProcesses: () -> List<String>,
    onAllowListModeChange: (Boolean) -> Unit,
    onToggleApp: (String) -> Unit,
    onBack: () -> Unit,
) {
    var runningProcesses by remember { mutableStateOf(loadRunningProcesses()) }
    var searchQuery by remember { mutableStateOf("") }
    var manualExe by remember { mutableStateOf("") }
    val corner = if (LumixDesktopStyle.isExpressive) 20.dp else 12.dp

    val allApps = remember(selectedApps, runningProcesses, searchQuery) {
        val merged = (selectedApps + DesktopPlatform.popularSplitTunnelApps + runningProcesses)
            .map { if (DesktopPlatform.isWindows) it.lowercase() else it }
            .distinct()
            .sortedWith(compareByDescending<String> { it in selectedApps }.thenBy { it.lowercase() })
        if (searchQuery.isBlank()) merged
        else merged.filter { it.contains(searchQuery, ignoreCase = true) }
    }

    val s = LumixDesktopStrings
    val isEn = s === DesktopStringsEn
    val isZh = s === DesktopStringsZh
    val isAr = s === DesktopStringsAr
    Scaffold(
        containerColor = if (LumixDesktopStyle.hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = { Text(s.splitTunneling, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back)
                    }
                },
                actions = {
                    IconButton(onClick = { runningProcesses = loadRunningProcesses() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = s.refresh)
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
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SegmentedPillControl(
                items = listOf(true, false),
                selectedItem = allowListMode,
                itemLabel = { if (it) s.splitTunnelOnlySelected else s.splitTunnelExclude },
                onItemSelected = onAllowListModeChange,
            )

            // Manual process input
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = manualExe,
                    onValueChange = { manualExe = it },
                    placeholder = {
                        val example = when {
                            DesktopPlatform.isMacOs -> "Safari"
                            DesktopPlatform.isLinux -> "firefox"
                            else -> "game.exe"
                        }
                        val ph = when {
                            isEn -> "Add manually (e.g. $example)"
                            isZh -> "手动添加（例如 $example）"
                            isAr -> "إضافة يدوياً (مثل $example)"
                            else -> "Добавить вручную (например, $example)"
                        }
                        Text(ph)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                FilledTonalIconButton(
                    onClick = {
                        val cleaned = DesktopPlatform.normalizeSplitProcessName(manualExe)
                        if (cleaned.isNotEmpty()) {
                            if (cleaned !in selectedApps) onToggleApp(cleaned)
                            manualExe = ""
                        }
                    },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = s.add)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    val searchPh = when {
                        isEn -> "Search processes…"
                        isZh -> "搜索进程…"
                        isAr -> "البحث عن عملية…"
                        else -> "Поиск процесса…"
                    }
                    Text(searchPh)
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            val selectedHint = when {
                isEn -> "Selected: ${selectedApps.size} · Active in \"${s.routingApps}\" routing mode"
                isZh -> "已选：${selectedApps.size} · 仅在「${s.routingApps}」路由模式下生效"
                isAr -> "المحدد: ${selectedApps.size} · يعمل في وضع «${s.routingApps}»"
                else -> "Выбрано: ${selectedApps.size} · Работает при режиме маршрутизации «${s.routingApps}»"
            }
            Text(
                text = selectedHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp),
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(allApps, key = { it }) { exeName ->
                    val checked = exeName in selectedApps
                    Surface(
                        onClick = { onToggleApp(exeName) },
                        shape = RoundedCornerShape(corner),
                        color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = null,
                                tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = exeName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Checkbox(checked = checked, onCheckedChange = { onToggleApp(exeName) })
                        }
                    }
                }
            }
        }
    }
}
