package app.querr.lumix.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.querr.lumix.domain.model.LumixTheme as LumixThemeModel
import app.querr.lumix.domain.model.SystemThemes
import app.querr.lumix.ui.theme.ColorSchemeGenerator
import app.querr.lumix.ui.theme.LumixTheme
import app.querr.lumix.ui.theme.LumixUiStrings

data class AndroidPreviewPalette(
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val border: Color,
    val accent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
)

fun androidThemeShortTag(theme: LumixThemeModel): String = when (theme.id) {
    SystemThemes.systemAuto.id -> "Светлая / Тёмная"
    SystemThemes.lumixLight.id -> "Светлая дневная"
    SystemThemes.lumixDark.id -> "Тёмная по умолчанию"
    SystemThemes.voidBlack.id -> "OLED #000000"
    SystemThemes.monetDark.id -> "Обои · тёмная"
    SystemThemes.monetLight.id -> "Обои · светлая"
    SystemThemes.monetAmoled.id -> "Обои · #000000"
    SystemThemes.scarlet.id -> "Тёмная · алый"
    SystemThemes.ultraviolet.id -> "Фиолетовый неон"
    SystemThemes.cobalt.id -> "Синий · кобальт"
    SystemThemes.jade.id -> "Изумрудно-зелёный"
    SystemThemes.velvetRose.id -> "Бордо · розовый"
    SystemThemes.solar.id -> "Янтарный тёплый"
    SystemThemes.nocturne.id -> "Сумрачный фиолет"
    SystemThemes.softHaze.id -> "Мягкая пастель"
    SystemThemes.arctic.id -> "Северный лёд"
    SystemThemes.steel.id -> "Строгий графит"
    SystemThemes.espresso.id -> "Тёплый кофейный"
    SystemThemes.skyline.id -> "Ночной неон"
    SystemThemes.neonBerry.id -> "Малиновый акцент"
    SystemThemes.lagoon.id -> "Глубокая бирюза"
    SystemThemes.twilight.id -> "Приглушённый сливовый"
    else -> if (theme.isDark) "Тёмная палитра" else "Светлая палитра"
}

@Composable
private fun rememberPreviewPalette(theme: LumixThemeModel): AndroidPreviewPalette {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = if (theme.followSystemDark) systemDark else theme.isDark
    return remember(theme.id, effectiveDark) {
        val t = theme.tokens
        if (t != null && !theme.isDynamic) {
            AndroidPreviewPalette(
                bg = Color(t.bg),
                surface = Color(t.surface),
                surfaceAlt = Color(t.surfaceAlt),
                border = Color(t.border),
                accent = Color(t.accent),
                textPrimary = Color(t.textPrimary),
                textSecondary = Color(t.textSecondary),
            )
        } else {
            val cs = ColorSchemeGenerator.resolveColorScheme(context, theme, effectiveDark)
            AndroidPreviewPalette(
                bg = cs.background,
                surface = cs.surfaceContainerLow,
                surfaceAlt = cs.surfaceContainerHigh,
                border = cs.outlineVariant,
                accent = cs.primary,
                textPrimary = cs.onSurface,
                textSecondary = cs.onSurfaceVariant,
            )
        }
    }
}

/**
 * Shared Apple Tactile UI theme preview card for Android & Android TV,
 * used in BOTH Onboarding Step 3/6 and Settings -> Appearance -> Themes & Wallpapers.
 */
@Composable
fun ThemePreviewCard(
    theme: LumixThemeModel,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = rememberPreviewPalette(theme)
    val isSystemSplit = theme.id == SystemThemes.systemAuto.id
    val borderColor = if (isSelected) palette.accent else LumixTheme.extendedColors.border
    val borderWidth = if (isSelected) 2.dp else 1.dp

    TactilePressable(
        onClick = onClick,
        modifier = modifier,
        shape = TactileSquircleShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        borderColor = borderColor,
        borderWidth = borderWidth,
        contentPadding = PaddingValues(8.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(98.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, palette.border.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
            ) {
                if (isSystemSplit) {
                    val lightPal = rememberPreviewPalette(SystemThemes.lumixLight)
                    val darkPal = rememberPreviewPalette(SystemThemes.lumixDark)
                    Row(modifier = Modifier.fillMaxSize()) {
                        AndroidMiniPreviewHalf(lightPal, isRight = false, modifier = Modifier.weight(1f).fillMaxHeight())
                        AndroidMiniPreviewHalf(darkPal, isRight = true, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    AndroidMiniLumixPreview(palette)
                }

                if (theme.isDynamic) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(palette.accent.copy(alpha = 0.22f))
                            .border(1.dp, palette.accent.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(palette.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = theme.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        AndroidSwatchDot(palette.bg, palette.border)
                        AndroidSwatchDot(palette.surface, palette.border)
                        AndroidSwatchDot(palette.accent, palette.border)
                    }
                    Text(
                        text = androidThemeShortTag(theme),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun AndroidSwatchDot(color: Color, borderColor: Color) {
    Box(
        modifier = Modifier
            .size(9.dp)
            .clip(CircleShape)
            .background(color)
            .border(0.75.dp, borderColor.copy(alpha = 0.8f), CircleShape),
    )
}

@Composable
private fun AndroidMiniLumixPreview(palette: AndroidPreviewPalette) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val deco = palette.accent.copy(alpha = 0.09f)
            drawCircle(color = deco, radius = 34.dp.toPx(), center = Offset(size.width * 0.92f, size.height * 0.14f))
            drawCircle(color = deco, radius = 18.dp.toPx(), center = Offset(size.width * 0.12f, size.height * 0.85f))
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(5.dp)
                    .clip(TactilePillShape)
                    .background(palette.textPrimary.copy(alpha = 0.75f)),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(9.dp))
                    .padding(horizontal = 7.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(palette.accent))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(modifier = Modifier.width(36.dp).height(4.dp).clip(TactilePillShape).background(palette.textPrimary.copy(alpha = 0.82f)))
                        Box(modifier = Modifier.width(22.dp).height(3.dp).clip(TactilePillShape).background(palette.textSecondary.copy(alpha = 0.65f)))
                    }
                }
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(palette.accent.copy(alpha = 0.8f)))
            }
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(
                    modifier = Modifier
                        .clip(TactilePillShape)
                        .background(palette.surfaceAlt)
                        .border(1.dp, palette.border, TactilePillShape)
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.width(14.dp).height(6.dp).clip(TactilePillShape).background(palette.accent))
                    repeat(3) {
                        Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(palette.textSecondary.copy(alpha = 0.55f)))
                    }
                }
            }
        }
    }
}

@Composable
private fun AndroidMiniPreviewHalf(
    palette: AndroidPreviewPalette,
    isRight: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.background(palette.bg).padding(6.dp)) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = if (isRight) Alignment.End else Alignment.Start,
        ) {
            Box(modifier = Modifier.width(18.dp).height(4.dp).clip(TactilePillShape).background(palette.textPrimary.copy(alpha = 0.75f)))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(7.dp))
                    .padding(4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(palette.accent))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(8.dp)
                    .clip(TactilePillShape)
                    .background(palette.surfaceAlt)
                    .border(1.dp, palette.border, TactilePillShape),
            )
        }
    }
}

/**
 * Adaptive grouped theme preview grid for Android / Android TV (2 columns on phone, 3-4 on tablet/TV).
 */
@Composable
fun AndroidThemePreviewCategoryGrid(
    activeThemeId: String,
    onSelectTheme: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val monetSupported = remember { ColorSchemeGenerator.isMonetSupported() }
    val basicThemes = remember {
        listOf(SystemThemes.systemAuto, SystemThemes.lumixLight, SystemThemes.lumixDark, SystemThemes.voidBlack)
    }
    val monetThemes = remember(monetSupported) {
        if (monetSupported) listOf(SystemThemes.monetDark, SystemThemes.monetLight, SystemThemes.monetAmoled) else emptyList()
    }
    val colorfulThemes = remember {
        listOf(SystemThemes.scarlet, SystemThemes.ultraviolet, SystemThemes.cobalt, SystemThemes.jade, SystemThemes.velvetRose, SystemThemes.solar)
    }
    val atmosphericThemes = remember {
        listOf(
            SystemThemes.nocturne, SystemThemes.softHaze, SystemThemes.arctic, SystemThemes.steel,
            SystemThemes.espresso, SystemThemes.skyline, SystemThemes.neonBerry, SystemThemes.lagoon, SystemThemes.twilight,
        )
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val columns = when {
            maxWidth >= 700.dp -> 4
            maxWidth >= 500.dp -> 3
            else -> 2
        }

        val s = LumixUiStrings
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            AndroidThemeCategoryHeader(s.catBasic)
            AndroidThemeGridRows(basicThemes, columns, activeThemeId, onSelectTheme)

            if (monetThemes.isNotEmpty()) {
                AndroidThemeCategoryHeader(s.catDynamic)
                AndroidThemeGridRows(monetThemes, columns, activeThemeId, onSelectTheme)
            }

            AndroidThemeCategoryHeader(s.catColorful)
            AndroidThemeGridRows(colorfulThemes, columns, activeThemeId, onSelectTheme)

            AndroidThemeCategoryHeader(s.catAtmospheric)
            AndroidThemeGridRows(atmosphericThemes, columns, activeThemeId, onSelectTheme)
        }
    }
}

@Composable
private fun AndroidThemeCategoryHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 2.dp),
    )
}

@Composable
private fun AndroidThemeGridRows(
    themes: List<LumixThemeModel>,
    columns: Int,
    activeThemeId: String,
    onSelectTheme: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        themes.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { theme ->
                    ThemePreviewCard(
                        theme = theme,
                        isSelected = activeThemeId == theme.id,
                        onClick = { onSelectTheme(theme.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
