package app.querr.lumix.desktop.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.querr.lumix.desktop.model.DesktopAppLanguage
import app.querr.lumix.desktop.model.DesktopAppearanceMode
import app.querr.lumix.desktop.model.DesktopDynamicSource
import app.querr.lumix.desktop.model.DesktopHomeLayoutStyle
import app.querr.lumix.desktop.model.DesktopLumixTheme
import app.querr.lumix.desktop.model.DesktopSystemThemes
import app.querr.lumix.desktop.platform.DesktopPlatform
import org.jetbrains.skia.Image as SkiaImage
import java.io.File
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Exact 8 presets from Android's `ThemeEditorScreen.kt` (`QuickSeedColors`).
 */
private val QuickSeedColors = listOf(
    0xFF4355B9L, // Indigo
    0xFF006A6AL, // Teal
    0xFF6750A4L, // Purple
    0xFF2E6B38L, // Forest Green
    0xFF9C4146L, // Rose
    0xFF9A4522L, // Terracotta
    0xFF0061A4L, // Ocean Blue
    0xFF6E5D00L, // Amber Gold
)

fun pickWindowsFile(
    title: String,
    saveMode: Boolean = false,
    defaultFile: String? = null,
    imageFilter: Boolean = false,
): File? = DesktopPlatform.pickFile(
    title = title,
    saveMode = saveMode,
    defaultFile = defaultFile,
    imageFilter = imageFilter,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DesktopThemesScreen(
    uiState: DesktopUiState,
    onBack: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onSetAppearanceMode: (DesktopAppearanceMode) -> Unit,
    onSetVoidBlackEnabled: (Boolean) -> Unit,
    onSetUseMonet: (Boolean) -> Unit,
    onSetDynamicSource: (DesktopDynamicSource) -> Unit,
    onPickDynamicImage: (File) -> Unit,
    onSetHomeLayoutStyle: (DesktopHomeLayoutStyle) -> Unit,
    onCreateTheme: () -> Unit,
    onEditTheme: (DesktopLumixTheme) -> Unit,
    onDeleteTheme: (String) -> Unit,
    onExportTheme: (DesktopLumixTheme, File) -> Unit,
    onImportTheme: (File) -> Unit,
    onSetWallpaper: (File) -> Unit,
    onClearWallpaper: () -> Unit,
    onWallpaperAlphaChange: (Float) -> Unit,
    onSetAppleTactileUi: (Boolean) -> Unit = {},
) {
    val s = LumixDesktopStrings
    val isExpressive = LumixDesktopStyle.isExpressive
    val cardCorner = if (isExpressive) 22.dp else 12.dp
    val bg = if (LumixDesktopStyle.hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.surface

    Scaffold(
        containerColor = bg,
        topBar = {
            TopAppBar(
                title = { Text(s.secAppearance, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = LumixDesktopStrings.back)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(cardCorner),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = s.homeStyleTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DesktopHomeLayoutStyle.entries.forEachIndexed { idx, style ->
                                val selected = uiState.settings.homeLayoutStyle == style
                                TactilePressable(
                                    onClick = { onSetHomeLayoutStyle(style) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp),
                                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    borderWidth = if (selected) 1.5.dp else 1.dp,
                                    contentPadding = PaddingValues(10.dp),
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        val styleTitle = when (style) {
                                            DesktopHomeLayoutStyle.CLASSIC -> s.homeStyleClassic
                                            DesktopHomeLayoutStyle.CENTER_BUTTON -> s.homeStyleCenter
                                            DesktopHomeLayoutStyle.DOCK_MINIMAL -> s.homeStyleDock
                                        }
                                        Text(
                                            text = "${s.variantPrefix} ${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = styleTitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Simple Appearance Mode selector: System / Light / Dark + OLED Void Black toggle
            item {
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(cardCorner),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = s.appearanceModeTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        SegmentedPillControl(
                            items = DesktopAppearanceMode.entries,
                            selectedItem = uiState.settings.appearanceMode,
                            itemLabel = { mode ->
                                when (mode) {
                                    DesktopAppearanceMode.SYSTEM -> s.modeSystem
                                    DesktopAppearanceMode.LIGHT -> s.modeLight
                                    DesktopAppearanceMode.DARK -> s.modeDark
                                }
                            },
                            onItemSelected = onSetAppearanceMode,
                        )
                        if (uiState.settings.appearanceMode != DesktopAppearanceMode.LIGHT) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(
                                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                        indication = null,
                                    ) { onSetVoidBlackEnabled(!uiState.settings.voidBlackEnabled) },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = s.voidBlackTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = s.voidBlackDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                AppleSwitch(
                                    checked = uiState.settings.voidBlackEnabled,
                                    onCheckedChange = onSetVoidBlackEnabled,
                                )
                            }
                        }
                    }
                }
            }

            item {
                val (appleTitle, appleDesc) = when (uiState.settings.appLanguage) {
                    DesktopAppLanguage.RU -> "Кнопки в стиле Apple" to "Объёмный блик и пружинное нажатие (выкл. — классические плоские)"
                    DesktopAppLanguage.EN -> "Apple-style tactile buttons" to "Bevel highlight and spring press (off for classic flat buttons)"
                    DesktopAppLanguage.ZH -> "Apple 质感按钮" to "立体高光与弹性按压（关闭后为经典扁平按钮）"
                    DesktopAppLanguage.AR -> "أزرار بأسلوب Apple" to "حافة لامعة وضغط مرن (إيقاف للأزرار المسطحة الكلاسيكية)"
                }
                TactileCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(cardCorner),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null,
                            ) { onSetAppleTactileUi(!uiState.settings.appleTactileUi) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = appleTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = appleDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        AppleSwitch(
                            checked = uiState.settings.appleTactileUi,
                            onCheckedChange = onSetAppleTactileUi,
                        )
                    }
                }
            }

            item(key = "desktop_theme_preview_grid") {
                DesktopThemePreviewCategoryGrid(
                    activeThemeId = uiState.activeTheme.id,
                    appearanceMode = uiState.settings.appearanceMode,
                    voidBlackEnabled = uiState.settings.voidBlackEnabled,
                    useMonet = uiState.settings.useMonet,
                    dynamicSource = uiState.settings.dynamicSource,
                    dynamicWallpaperPath = uiState.settings.dynamicWallpaperPath,
                    globalWallpaperPath = uiState.settings.globalWallpaperPath,
                    onSelectTheme = onSelectTheme,
                    onSelectDynamic = { onSetUseMonet(true) },
                )
            }

            // Dynamic options panel appears ONLY when the Dynamic theme card is selected (no separate Monet toggle!)
            item {
                AnimatedVisibility(visible = uiState.settings.useMonet) {
                    TactileCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(cardCorner),
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = s.dynamicOptionsTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = if (uiState.settings.dynamicSource == DesktopDynamicSource.WALLPAPER_IMAGE) {
                                        s.dynamicDescImage
                                    } else {
                                        val os = DesktopPlatform.osDisplayName
                                        when (uiState.settings.appLanguage) {
                                            app.querr.lumix.desktop.model.DesktopAppLanguage.EN -> "Palette generated from the $os system accent"
                                            app.querr.lumix.desktop.model.DesktopAppLanguage.ZH -> "根据 $os 系统强调色生成配色"
                                            app.querr.lumix.desktop.model.DesktopAppLanguage.AR -> "لوحة ألوان مشتقة من لون نظام \u2066$os\u2069"
                                            else -> "Палитра строится из системного акцента $os"
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            SegmentedPillControl(
                                items = DesktopDynamicSource.entries,
                                selectedItem = uiState.settings.dynamicSource,
                                itemLabel = {
                                    if (it == DesktopDynamicSource.OS_ACCENT) {
                                        val os = DesktopPlatform.osDisplayName
                                        when (uiState.settings.appLanguage) {
                                            app.querr.lumix.desktop.model.DesktopAppLanguage.ZH -> "${s.dynamicSourceOsAccent}（$os）"
                                            app.querr.lumix.desktop.model.DesktopAppLanguage.AR -> "لون نظام \u2066$os\u2069"
                                            else -> "${s.dynamicSourceOsAccent} ($os)"
                                        }
                                    } else {
                                        s.dynamicSourceImage
                                    }
                                },
                                onItemSelected = onSetDynamicSource,
                            )

                            TactilePressable(
                                onClick = {
                                    pickWindowsFile(s.pickWallpaperImage, imageFilter = true)?.let(onPickDynamicImage)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.Image,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = s.pickWallpaperImage,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }

                            // Live preview swatches of resolved dynamic palette
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val swatches = listOf(
                                    s.swatchBg to MaterialTheme.colorScheme.background,
                                    s.swatchSurface to MaterialTheme.colorScheme.surfaceContainerLow,
                                    s.swatchAccent to MaterialTheme.colorScheme.primary,
                                    s.swatchContainer to MaterialTheme.colorScheme.primaryContainer,
                                )
                                swatches.forEach { (label, color) ->
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(26.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(color)
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = s.customThemes,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                pickWindowsFile("Импорт темы (.json)")?.let(onImportTheme)
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(if (isExpressive) 14.dp else 8.dp),
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("JSON", style = MaterialTheme.typography.labelMedium)
                        }
                        FilledTonalButton(
                            onClick = onCreateTheme,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(if (isExpressive) 14.dp else 8.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(s.createTheme, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (uiState.settings.customThemes.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(cardCorner),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val customEmptyHint = when (uiState.settings.appLanguage) {
                            app.querr.lumix.desktop.model.DesktopAppLanguage.RU -> "Создайте свою тему с любым цветом акцента и обоями или импортируйте .json"
                            app.querr.lumix.desktop.model.DesktopAppLanguage.EN -> "Create a custom theme with any accent color and wallpaper, or import .json"
                            app.querr.lumix.desktop.model.DesktopAppLanguage.ZH -> "创建带有自定义强调色和壁纸的主题，或导入 .json 文件"
                            app.querr.lumix.desktop.model.DesktopAppLanguage.AR -> "أنشئ سمة مخصصة بأي لون وخلفية أو استورد ملف \u2066.json\u2069"
                        }
                        Text(
                            text = customEmptyHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(uiState.settings.customThemes, key = { it.id }) { theme ->
                    val selected = uiState.activeTheme.id == theme.id
                    ThemePresetRow(
                        theme = theme,
                        useMonet = uiState.settings.useMonet,
                        isSelected = selected,
                        corner = cardCorner,
                        onClick = { onSelectTheme(theme.id) },
                        trailingActions = {
                            IconButton(onClick = { onEditTheme(theme) }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Редактировать", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    pickWindowsFile("Экспорт темы", saveMode = true, defaultFile = "lumix_theme_${theme.id}.json")
                                        ?.let { onExportTheme(theme, it) }
                                },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(Icons.Rounded.FileUpload, contentDescription = "Экспорт JSON", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteTheme(theme.id) }, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Удалить",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = s.appWallpaper,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(cardCorner),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    pickWindowsFile("Выберите изображение для обоев", imageFilter = true)?.let(onSetWallpaper)
                                },
                                shape = RoundedCornerShape(if (isExpressive) 14.dp else 8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(s.pickWallpaper)
                            }
                            if (uiState.settings.globalWallpaperPath != null) {
                                OutlinedButton(
                                    onClick = onClearWallpaper,
                                    shape = RoundedCornerShape(if (isExpressive) 14.dp else 8.dp),
                                ) {
                                    Text(s.removeWallpaper)
                                }
                            }
                        }

                        if (uiState.effectiveWallpaperPath != null) {
                            Text(
                                text = "${s.wallpaperOpacity}: ${(uiState.settings.globalWallpaperAlpha * 100).toInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            AppleSlider(
                                value = uiState.settings.globalWallpaperAlpha,
                                onValueChange = onWallpaperAlphaChange,
                                valueRange = 0.08f..0.65f,
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun ThemePresetRow(
    theme: DesktopLumixTheme,
    useMonet: Boolean,
    isSelected: Boolean,
    corner: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    trailingActions: (@Composable () -> Unit)? = null,
) {
    val effectiveDynamic = useMonet
    TactilePressable(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        borderWidth = if (isSelected) 1.5.dp else 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val dotColor = when {
                theme.tokens != null -> Color(theme.tokens.accent)
                effectiveDynamic -> MaterialTheme.colorScheme.primary
                else -> Color(theme.seedColor.toInt())
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = theme.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subLabel = theme.description.ifBlank {
                    if (theme.isDark) "Пользовательская тёмная тема" else "Пользовательская светлая тема"
                }
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (trailingActions != null) {
                Row(verticalAlignment = Alignment.CenterVertically) { trailingActions() }
            }
        }
    }
}

/**
 * 1:1 port of Android's `ThemeEditorScreen.kt` (`app/src/main/java/app/querr/lumix/ui/screens/themes/ThemeEditorScreen.kt`):
 * - TopAppBar with `MoreVert` Export/Import menu
 * - Live `152.dp` `ThemePreviewer` mini-dashboard card with wallpaper & hero capsule
 * - Name & Style switches (`Стиль Material You Expressive`, `Тёмная тема`)
 * - Colors card (`Динамические цвета (Monet)`, 2D HSV Saturation/Brightness Canvas + Rainbow Hue bar + 8 `QuickSeedColors`)
 * - Wallpaper card (`Выбрать обои` / `Сменить`, `Убрать обои`, `Яркость обоев` slider)
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DesktopThemeEditorScreen(
    initialTheme: DesktopLumixTheme?,
    existingCustomCount: Int = 0,
    onBack: () -> Unit,
    onPickWallpaper: (File) -> String?,
    onExportDraft: (DesktopLumixTheme, File) -> Unit = { _, _ -> },
    onImportIntoDraft: (File) -> DesktopLumixTheme? = { null },
    onSave: (DesktopLumixTheme) -> Unit,
) {
    val themeId = remember(initialTheme?.id) { initialTheme?.id ?: UUID.randomUUID().toString() }
    var name by remember { mutableStateOf(initialTheme?.name ?: "Пользовательская ${existingCustomCount + 1}") }
    var isDynamic by remember { mutableStateOf(initialTheme?.isDynamic ?: false) }
    var isDark by remember { mutableStateOf(initialTheme?.isDark ?: true) }
    var isExpressive by remember { mutableStateOf(initialTheme?.isExpressiveMaterialYou ?: true) }
    var seedColor by remember { mutableLongStateOf(initialTheme?.seedColor ?: DesktopLumixTheme.DEFAULT_SEED_COLOR) }
    var wallpaperPath by remember { mutableStateOf(initialTheme?.wallpaperPath) }
    var wallpaperAlpha by remember { mutableFloatStateOf(initialTheme?.wallpaperAlpha ?: 0.25f) }
    var menuExpanded by remember { mutableStateOf(false) }

    val draftTheme = remember(name, isDynamic, isDark, isExpressive, seedColor, wallpaperPath, wallpaperAlpha) {
        DesktopLumixTheme(
            id = themeId,
            name = name.trim().ifEmpty { "Пользовательская тема" },
            isDynamic = isDynamic,
            seedColor = seedColor,
            isDark = isDark,
            followSystemDark = false,
            isExpressiveMaterialYou = isExpressive,
            wallpaperPath = wallpaperPath,
            wallpaperAlpha = wallpaperAlpha,
            isSystemPreset = false,
        )
    }

    val scaffoldBg = if (LumixDesktopStyle.hasWallpaper) Color.Transparent else MaterialTheme.colorScheme.surface
    val cardCorner = if (LumixDesktopStyle.isExpressive) 24.dp else 12.dp

    Scaffold(
        containerColor = scaffoldBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (initialTheme != null) "Редактировать тему" else "Новая тема",
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = LumixDesktopStrings.back)
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Опции")
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Экспортировать тему") },
                                onClick = {
                                    menuExpanded = false
                                    pickWindowsFile(
                                        title = "Экспортировать тему",
                                        saveMode = true,
                                        defaultFile = "lumix_theme_${draftTheme.id}.json",
                                    )?.let { dest -> onExportDraft(draftTheme, dest) }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Импортировать тему") },
                                onClick = {
                                    menuExpanded = false
                                    pickWindowsFile("Импортировать тему (.json)")?.let { src ->
                                        onImportIntoDraft(src)?.let { imported ->
                                            name = imported.name
                                            isDynamic = imported.isDynamic
                                            isDark = imported.isDark
                                            isExpressive = imported.isExpressiveMaterialYou
                                            seedColor = imported.seedColor
                                        }
                                    }
                                },
                            )
                        }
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Live ThemePreviewer (1:1 with Android)
            DesktopThemePreviewer(
                theme = draftTheme,
                modifier = Modifier.fillMaxWidth(),
            )

            // Name & Style card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(cardCorner),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Название темы") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    EditorSwitchRow(
                        title = "Стиль Material You Expressive",
                        subtitle = if (isExpressive) "Морфинг-кнопка, волна и док-островок" else "Классический строгий интерфейс",
                        checked = isExpressive,
                        onCheckedChange = { isExpressive = it },
                    )

                    EditorSwitchRow(
                        title = "Тёмная тема",
                        subtitle = "Тёмные поверхности и контрастный текст",
                        checked = isDark,
                        onCheckedChange = { isDark = it },
                    )
                }
            }

            // Colors section (Dynamic Color toggle + 2D HSV SeedColorPicker + QuickSeedColors)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(cardCorner),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Цвета",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    EditorSwitchRow(
                        title = "Динамические цвета (Monet)",
                        subtitle = "Брать палитру из системного акцента ${DesktopPlatform.osDisplayName}",
                        checked = isDynamic,
                        onCheckedChange = { isDynamic = it },
                    )

                    if (!isDynamic) {
                        DesktopSeedColorPicker(
                            selectedColor = Color(seedColor.toInt()),
                            onColorChanged = { newColor ->
                                seedColor = newColor.toArgb().toLong() and 0xFFFFFFFFL
                            },
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            QuickSeedColors.forEach { presetArgb ->
                                val selected = presetArgb == seedColor
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(presetArgb.toInt()))
                                        .then(
                                            if (selected) {
                                                Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable { seedColor = presetArgb },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Wallpaper section
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(cardCorner),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Обои темы",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = {
                                pickWindowsFile("Выберите обои для темы", imageFilter = true)?.let { file ->
                                    wallpaperPath = onPickWallpaper(file)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (wallpaperPath != null) "Сменить" else "Выбрать обои")
                        }
                        if (wallpaperPath != null) {
                            OutlinedButton(
                                onClick = { wallpaperPath = null },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Убрать обои")
                            }
                        }
                    }

                    if (wallpaperPath != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Яркость обоев",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${(wallpaperAlpha * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        AppleSlider(
                            value = wallpaperAlpha,
                            onValueChange = { wallpaperAlpha = it },
                            valueRange = 0.08f..0.60f,
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onSave(draftTheme)
                    onBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text("Сохранить тему", fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun DesktopThemePreviewer(
    theme: DesktopLumixTheme,
    modifier: Modifier = Modifier,
) {
    val windowsAccent = remember { WindowsSystemThemeReader.readWindowsAccentColor() }
    val previewScheme = remember(theme.isDynamic, theme.seedColor, theme.isDark, theme.isExpressiveMaterialYou, windowsAccent) {
        DesktopColorSchemeGenerator.resolveColorScheme(
            theme = theme,
            effectiveDark = theme.isDark,
            windowsAccentColor = windowsAccent,
        )
    }
    val previewWallpaper: ImageBitmap? = remember(theme.wallpaperPath) {
        theme.wallpaperPath?.let(::loadDesktopWallpaperBitmap)
    }
    val corner = if (theme.isExpressiveMaterialYou) 24.dp else 12.dp

    MaterialTheme(colorScheme = previewScheme) {
        Surface(
            modifier = modifier.height(152.dp),
            shape = RoundedCornerShape(corner),
            color = previewScheme.surface,
            border = BorderStroke(1.dp, previewScheme.outlineVariant.copy(alpha = 0.5f)),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (previewWallpaper != null) {
                    Image(
                        bitmap = previewWallpaper,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(previewScheme.surface.copy(alpha = (1f - theme.wallpaperAlpha).coerceIn(0.25f, 0.94f))),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Lumix",
                        style = MaterialTheme.typography.titleLarge,
                        color = previewScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                    )

                    Surface(
                        shape = RoundedCornerShape(if (theme.isExpressiveMaterialYou) 20.dp else 10.dp),
                        color = previewScheme.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(if (theme.isExpressiveMaterialYou) CircleShape else RoundedCornerShape(8.dp))
                                    .background(previewScheme.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = previewScheme.onPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Подключено",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = previewScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = "00:12:45 · 42 мс",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = previewScheme.onPrimaryContainer.copy(alpha = 0.78f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 1:1 port of Android's `SeedColorPicker` (`ThemeEditorScreen.kt`):
 * Interactive 2D Saturation/Value gradient box (`140.dp`) + Rainbow Hue bar (`26.dp`) with tap & drag gestures.
 */
@Composable
private fun DesktopSeedColorPicker(
    selectedColor: Color,
    onColorChanged: (Color) -> Unit,
) {
    val hsvInit = remember(selectedColor) { colorToHsv(selectedColor) }
    var hue by remember(selectedColor) { mutableFloatStateOf(hsvInit[0]) }
    var sat by remember(selectedColor) { mutableFloatStateOf(hsvInit[1].coerceIn(0.05f, 1f)) }
    var value by remember(selectedColor) { mutableFloatStateOf(hsvInit[2].coerceIn(0.15f, 1f)) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Saturation / Brightness 2D Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(16.dp))
                .pointerInput(hue) {
                    detectTapGestures { offset ->
                        sat = (offset.x / size.width).coerceIn(0.05f, 1f)
                        value = (1f - offset.y / size.height).coerceIn(0.15f, 1f)
                        onColorChanged(hsvToColor(hue, sat, value))
                    }
                }
                .pointerInput(hue) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        sat = (change.position.x / size.width).coerceIn(0.05f, 1f)
                        value = (1f - change.position.y / size.height).coerceIn(0.15f, 1f)
                        onColorChanged(hsvToColor(hue, sat, value))
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val hueColor = hsvToColor(hue, 1f, 1f)
                drawRect(brush = Brush.horizontalGradient(listOf(Color.White, hueColor)))
                drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                val cx = sat * size.width
                val cy = (1f - value) * size.height
                drawCircle(color = Color.White, radius = 10.dp.toPx(), center = Offset(cx, cy))
                drawCircle(
                    color = hsvToColor(hue, sat, value),
                    radius = 7.dp.toPx(),
                    center = Offset(cx, cy),
                )
            }
        }

        // Rainbow Hue Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(13.dp))
                .pointerInput(sat, value) {
                    detectTapGestures { offset ->
                        hue = ((offset.x / size.width) * 360f).coerceIn(0f, 359f)
                        onColorChanged(hsvToColor(hue, sat, value))
                    }
                }
                .pointerInput(sat, value) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        hue = ((change.position.x / size.width) * 360f).coerceIn(0f, 359f)
                        onColorChanged(hsvToColor(hue, sat, value))
                    }
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rainbow = listOf(
                    Color.Red,
                    Color.Yellow,
                    Color.Green,
                    Color.Cyan,
                    Color.Blue,
                    Color.Magenta,
                    Color.Red,
                )
                drawRect(brush = Brush.horizontalGradient(rainbow))
                val x = (hue / 360f) * size.width
                drawCircle(color = Color.White, radius = 11.dp.toPx(), center = Offset(x, size.height / 2f))
                drawCircle(
                    color = hsvToColor(hue, 1f, 1f),
                    radius = 8.dp.toPx(),
                    center = Offset(x, size.height / 2f),
                )
            }
        }
    }
}

@Composable
private fun EditorSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AppleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun colorToHsv(color: Color): FloatArray {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val d = max - min
    val s = if (max == 0f) 0f else d / max
    val h = if (d < 1e-5f) {
        0f
    } else {
        when (max) {
            r -> ((g - b) / d + (if (g < b) 6f else 0f)) * 60f
            g -> ((b - r) / d + 2f) * 60f
            else -> ((r - g) / d + 4f) * 60f
        }
    }
    return floatArrayOf(h % 360f, s.coerceIn(0f, 1f), max.coerceIn(0f, 1f))
}

private fun hsvToColor(h: Float, s: Float, v: Float): Color {
    val c = v * s
    val x = c * (1f - abs(((h / 60f) % 2f) - 1f))
    val m = v - c
    val (r1, g1, b1) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(
        red = (r1 + m).coerceIn(0f, 1f),
        green = (g1 + m).coerceIn(0f, 1f),
        blue = (b1 + m).coerceIn(0f, 1f),
        alpha = 1f,
    )
}
