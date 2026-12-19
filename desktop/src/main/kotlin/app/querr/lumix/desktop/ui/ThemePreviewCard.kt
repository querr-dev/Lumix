package app.querr.lumix.desktop.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.querr.lumix.desktop.model.DesktopAppearanceMode
import app.querr.lumix.desktop.model.DesktopDynamicSource
import app.querr.lumix.desktop.model.DesktopLumixTheme
import app.querr.lumix.desktop.model.DesktopSystemThemes
import app.querr.lumix.desktop.platform.DesktopPlatform

data class DesktopPreviewPalette(
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val border: Color,
    val accent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
)

private fun DesktopLumixTheme.toPreviewPalette(
    effectiveDark: Boolean,
    voidBlackEnabled: Boolean,
): DesktopPreviewPalette {
    val cs = DesktopColorSchemeGenerator.resolveColorScheme(
        theme = this,
        effectiveDark = effectiveDark,
        windowsAccentColor = seedColor,
        useMonet = false,
        voidBlackEnabled = voidBlackEnabled,
    )
    return DesktopPreviewPalette(
        bg = cs.background,
        surface = cs.surfaceContainerLow,
        surfaceAlt = cs.surfaceContainerHigh,
        border = cs.outlineVariant,
        accent = cs.primary,
        textPrimary = cs.onSurface,
        textSecondary = cs.onSurfaceVariant,
    )
}

fun desktopThemeShortTag(theme: DesktopLumixTheme, s: DesktopStrings): String = when (theme.id) {
    DesktopSystemThemes.systemAuto.id -> s.themeTagSystem
    DesktopSystemThemes.lumixLight.id -> s.themeTagLight
    DesktopSystemThemes.lumixDark.id -> s.themeTagDark
    DesktopSystemThemes.voidBlack.id -> s.themeTagVoidBlack
    DesktopSystemThemes.scarlet.id -> s.themeTagScarlet
    DesktopSystemThemes.ultraviolet.id -> s.themeTagUltraviolet
    DesktopSystemThemes.cobalt.id -> s.themeTagCobalt
    DesktopSystemThemes.jade.id -> s.themeTagJade
    DesktopSystemThemes.velvetRose.id -> s.themeTagVelvetRose
    DesktopSystemThemes.solar.id -> s.themeTagSolar
    DesktopSystemThemes.nocturne.id -> s.themeTagNocturne
    DesktopSystemThemes.softHaze.id -> s.themeTagSoftHaze
    DesktopSystemThemes.arctic.id -> s.themeTagArctic
    DesktopSystemThemes.steel.id -> s.themeTagSteel
    DesktopSystemThemes.espresso.id -> s.themeTagEspresso
    DesktopSystemThemes.skyline.id -> s.themeTagSkyline
    DesktopSystemThemes.neonBerry.id -> s.themeTagNeonBerry
    DesktopSystemThemes.lagoon.id -> s.themeTagLagoon
    DesktopSystemThemes.twilight.id -> s.themeTagTwilight
    else -> if (theme.isDark) s.themeTagDarkPalette else s.themeTagLightPalette
}

/**
 * Shared Apple Tactile UI theme preview card used in BOTH Onboarding Step 3/6
 * and Settings -> Appearance -> Themes & Wallpapers.
 * Always renders the mini-preview strictly in the card's OWN tokens (never the active theme's).
 */
@Composable
fun ThemePreviewCard(
    title: String,
    subtitle: String,
    palette: DesktopPreviewPalette,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSystemSplit: Boolean = false,
    isDynamicBadge: Boolean = false,
) {
    val borderColor = if (isSelected) palette.accent else MaterialTheme.colorScheme.outlineVariant
    val borderWidth = if (isSelected) 2.dp else 1.dp

    TactilePressable(
        onClick = onClick,
        modifier = modifier,
        shape = DesktopSquircleShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        borderColor = borderColor,
        borderWidth = borderWidth,
        contentPadding = PaddingValues(8.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Top: Live Mini-Preview of Lumix rendered in THIS theme's own tokens
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(98.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, palette.border.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
            ) {
                if (isSystemSplit) {
                    val lightPal = remember { DesktopSystemThemes.lumixLight.toPreviewPalette(effectiveDark = false, voidBlackEnabled = false) }
                    val darkPal = remember { DesktopSystemThemes.lumixDark.toPreviewPalette(effectiveDark = true, voidBlackEnabled = false) }
                    Row(modifier = Modifier.fillMaxSize()) {
                        MiniPreviewHalf(palette = lightPal, isRight = false, modifier = Modifier.weight(1f).fillMaxHeight())
                        MiniPreviewHalf(palette = darkPal, isRight = true, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    MiniLumixScreenPreview(palette = palette)
                }

                // Dynamic indicator badge (top-left)
                if (isDynamicBadge) {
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

                // Selected checkmark badge (top-right, fixed slot so zero layout jump)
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

            // Bottom: Theme title + 3 mini swatches + short essence label
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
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
                        SwatchDot(palette.bg, palette.border)
                        SwatchDot(palette.surface, palette.border)
                        SwatchDot(palette.accent, palette.border)
                    }
                    Text(
                        text = subtitle,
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
private fun SwatchDot(color: Color, borderColor: Color) {
    Box(
        modifier = Modifier
            .size(9.dp)
            .clip(CircleShape)
            .background(color)
            .border(0.75.dp, borderColor.copy(alpha = 0.8f), CircleShape),
    )
}

@Composable
private fun MiniLumixScreenPreview(palette: DesktopPreviewPalette) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg),
    ) {
        // Subtle geometric Material You accent (8% alpha)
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
            // Top mini status bar placeholder
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(5.dp)
                    .clip(DesktopPillShape)
                    .background(palette.textPrimary.copy(alpha = 0.75f)),
            )

            // Mini hero/server card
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
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(palette.accent),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(DesktopPillShape)
                                .background(palette.textPrimary.copy(alpha = 0.82f)),
                        )
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height(3.dp)
                                .clip(DesktopPillShape)
                                .background(palette.textSecondary.copy(alpha = 0.65f)),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(palette.accent.copy(alpha = 0.8f)),
                )
            }

            // Tiny floating dock capsule at bottom
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .clip(DesktopPillShape)
                        .background(palette.surfaceAlt)
                        .border(1.dp, palette.border, DesktopPillShape)
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .height(6.dp)
                            .clip(DesktopPillShape)
                            .background(palette.accent),
                    )
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(palette.textSecondary.copy(alpha = 0.55f)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniPreviewHalf(
    palette: DesktopPreviewPalette,
    isRight: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.background(palette.bg).padding(6.dp)) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = if (isRight) Alignment.End else Alignment.Start,
        ) {
            Box(
                modifier = Modifier
                    .width(18.dp)
                    .height(4.dp)
                    .clip(DesktopPillShape)
                    .background(palette.textPrimary.copy(alpha = 0.75f)),
            )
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
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(8.dp)
                    .clip(DesktopPillShape)
                    .background(palette.surfaceAlt)
                    .border(1.dp, palette.border, DesktopPillShape),
            )
        }
    }
}

/**
 * Adaptive grouped 2..4 column theme preview grid used in BOTH Onboarding 3/6 and Appearance Settings.
 * Does NOT use a nested scrollable container so scroll position is preserved across live theme switches.
 */
@Composable
fun DesktopThemePreviewCategoryGrid(
    activeThemeId: String,
    appearanceMode: DesktopAppearanceMode,
    voidBlackEnabled: Boolean,
    useMonet: Boolean,
    dynamicSource: DesktopDynamicSource,
    dynamicWallpaperPath: String?,
    globalWallpaperPath: String?,
    onSelectTheme: (String) -> Unit,
    onSelectDynamic: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LumixDesktopStrings
    val isDarkOs = remember { WindowsSystemThemeReader.isWindowsDarkMode() }
    val effectiveDark = when (appearanceMode) {
        DesktopAppearanceMode.SYSTEM -> isDarkOs
        DesktopAppearanceMode.LIGHT -> false
        DesktopAppearanceMode.DARK -> true
    }
    val osAccent = remember { WindowsSystemThemeReader.readWindowsAccentColor() }
    val imageSeed = remember(dynamicWallpaperPath, globalWallpaperPath) {
        (dynamicWallpaperPath ?: globalWallpaperPath)?.let(::extractDesktopSeedColorFromImage)
    }
    val dynamicSeed = if (dynamicSource == DesktopDynamicSource.WALLPAPER_IMAGE) imageSeed ?: osAccent else osAccent
    val dynamicPalette = remember(dynamicSeed, effectiveDark, voidBlackEnabled) {
        val cs = DesktopColorSchemeGenerator.resolveColorScheme(
            theme = DesktopSystemThemes.lumixDark,
            effectiveDark = effectiveDark,
            windowsAccentColor = dynamicSeed,
            useMonet = true,
            voidBlackEnabled = voidBlackEnabled,
        )
        DesktopPreviewPalette(
            bg = cs.background,
            surface = cs.surfaceContainerLow,
            surfaceAlt = cs.surfaceContainerHigh,
            border = cs.outlineVariant,
            accent = cs.primary,
            textPrimary = cs.onSurface,
            textSecondary = cs.onSurfaceVariant,
        )
    }

    val colorfulThemes = remember {
        listOf(
            DesktopSystemThemes.scarlet,
            DesktopSystemThemes.ultraviolet,
            DesktopSystemThemes.cobalt,
            DesktopSystemThemes.jade,
            DesktopSystemThemes.velvetRose,
            DesktopSystemThemes.solar,
        )
    }
    val atmosphericThemes = remember {
        listOf(
            DesktopSystemThemes.nocturne,
            DesktopSystemThemes.softHaze,
            DesktopSystemThemes.arctic,
            DesktopSystemThemes.steel,
            DesktopSystemThemes.espresso,
            DesktopSystemThemes.skyline,
            DesktopSystemThemes.neonBerry,
            DesktopSystemThemes.lagoon,
            DesktopSystemThemes.twilight,
        )
    }

    val isDefaultSelected = !useMonet && (
        activeThemeId == DesktopSystemThemes.systemAuto.id ||
            activeThemeId == DesktopSystemThemes.lumixDark.id ||
            activeThemeId == DesktopSystemThemes.lumixLight.id ||
            activeThemeId == DesktopSystemThemes.voidBlack.id
        )
    val defaultPalette = remember(effectiveDark, voidBlackEnabled) {
        DesktopSystemThemes.lumixDark.toPreviewPalette(effectiveDark, voidBlackEnabled)
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val columns = when {
            maxWidth >= 700.dp -> 4
            maxWidth >= 500.dp -> 3
            else -> 2
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ThemeCategoryHeader(s.catBasic)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ThemePreviewCard(
                    title = "Lumix",
                    subtitle = if (effectiveDark) s.themeTagDark else s.themeTagLight,
                    palette = defaultPalette,
                    isSelected = isDefaultSelected,
                    onClick = { onSelectTheme(DesktopSystemThemes.systemAuto.id) },
                    modifier = Modifier.weight(1f),
                )
                ThemePreviewCard(
                    title = s.dynamicThemeName,
                    subtitle = if (dynamicSource == DesktopDynamicSource.WALLPAPER_IMAGE) s.dynamicSourceImage else DesktopPlatform.osDisplayName,
                    palette = dynamicPalette,
                    isSelected = useMonet,
                    isDynamicBadge = true,
                    onClick = onSelectDynamic,
                    modifier = Modifier.weight(1f),
                )
                repeat((columns - 2).coerceAtLeast(0)) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            ThemeCategoryHeader(s.catColorful)
            ThemeGridRows(
                themes = colorfulThemes,
                columns = columns,
                effectiveDark = effectiveDark,
                voidBlackEnabled = voidBlackEnabled,
                activeThemeId = activeThemeId,
                useMonet = useMonet,
                onSelectTheme = onSelectTheme,
            )

            ThemeCategoryHeader(s.catAtmospheric)
            ThemeGridRows(
                themes = atmosphericThemes,
                columns = columns,
                effectiveDark = effectiveDark,
                voidBlackEnabled = voidBlackEnabled,
                activeThemeId = activeThemeId,
                useMonet = useMonet,
                onSelectTheme = onSelectTheme,
            )
        }
    }
}

@Composable
private fun ThemeCategoryHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 2.dp),
    )
}

@Composable
private fun ThemeGridRows(
    themes: List<DesktopLumixTheme>,
    columns: Int,
    effectiveDark: Boolean,
    voidBlackEnabled: Boolean,
    activeThemeId: String,
    useMonet: Boolean,
    onSelectTheme: (String) -> Unit,
) {
    val s = LumixDesktopStrings
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        themes.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { theme ->
                    val palette = remember(theme.id, effectiveDark, voidBlackEnabled) {
                        theme.toPreviewPalette(effectiveDark, voidBlackEnabled)
                    }
                    ThemePreviewCard(
                        title = theme.name,
                        subtitle = desktopThemeShortTag(theme, s),
                        palette = palette,
                        isSelected = !useMonet && activeThemeId == theme.id,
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
