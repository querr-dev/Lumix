package app.querr.lumix.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import app.querr.lumix.domain.model.LumixTheme
import app.querr.lumix.domain.model.LumixThemeTokens
import app.querr.lumix.domain.model.SystemThemes
import kotlin.math.abs

/**
 * Generates Material 3 [ColorScheme] and [LumixExtendedColors] palettes for:
 * 1. Exact 18 fixed HEX presets ([LumixThemeTokens])
 * 2. Dynamic Monet presets (Android 12+ / API 31+ ONLY, including Monet AMOLED)
 * 3. Custom user themes (seed-based fallback)
 */
object ColorSchemeGenerator {

    fun isMonetSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun resolveEffectiveTokens(
        theme: LumixTheme,
        effectiveDark: Boolean,
    ): LumixThemeTokens? = when {
        theme.id == SystemThemes.systemAuto.id -> {
            if (effectiveDark) SystemThemes.lumixDark.tokens else SystemThemes.lumixLight.tokens
        }
        theme.tokens != null -> theme.tokens
        theme.isDynamic && !isMonetSupported() -> {
            if (effectiveDark) SystemThemes.lumixDark.tokens else SystemThemes.lumixLight.tokens
        }
        else -> null
    }

    fun resolveColorScheme(
        context: Context,
        theme: LumixTheme,
        effectiveDark: Boolean,
    ): ColorScheme {
        // 1. Dynamic Monet presets strictly on Android 12+ (API 31+)
        if (theme.isDynamic && isMonetSupported()) {
            val base = if (effectiveDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            return if (theme.isAmoled && effectiveDark) {
                base.copy(
                    background = Color(0xFF000000),
                    surface = Color(0xFF000000),
                    surfaceContainerLowest = Color(0xFF000000),
                    surfaceContainerLow = Color(0xFF0A0C10),
                    surfaceContainer = Color(0xFF10131A),
                    surfaceContainerHigh = Color(0xFF161A24),
                    surfaceContainerHighest = Color(0xFF1E2430),
                )
            } else {
                base
            }
        }

        // 2. Exact HEX preset tokens (all 18 fixed themes + System auto + Android < 12 Monet fallback)
        val tokens = resolveEffectiveTokens(theme, effectiveDark)
        if (tokens != null) {
            return fromTokens(tokens, effectiveDark)
        }

        // 3. Custom seed-based theme
        return fixedColorScheme(theme.seedColor, effectiveDark)
    }

    fun resolveExtendedColors(
        theme: LumixTheme,
        effectiveDark: Boolean,
    ): LumixExtendedColors {
        val tokens = resolveEffectiveTokens(theme, effectiveDark)
        if (tokens != null) {
            val connected = Color(tokens.connected)
            val connecting = Color(tokens.connecting)
            val error = Color(tokens.error)
            val surface = Color(tokens.surface)
            return LumixExtendedColors(
                connected = connected,
                onConnected = if (effectiveDark) Color(0xFF041D11) else Color(0xFFFFFFFF),
                connectedContainer = lerp(surface, connected, if (effectiveDark) 0.22f else 0.16f),
                onConnectedContainer = connected,
                connecting = connecting,
                border = Color(tokens.border),
                surfaceAlt = Color(tokens.surfaceAlt),
                latencyGood = connected,
                latencyMedium = connecting,
                latencyPoor = error,
            )
        }
        return if (effectiveDark) DarkExtendedColors else LightExtendedColors
    }

    fun fromTokens(t: LumixThemeTokens, isDark: Boolean): ColorScheme {
        val bg = Color(t.bg)
        val surface = Color(t.surface)
        val surfaceAlt = Color(t.surfaceAlt)
        val border = Color(t.border)
        val textPrimary = Color(t.textPrimary)
        val textSecondary = Color(t.textSecondary)
        val accent = Color(t.accent)
        val onAccent = Color(t.onAccent)
        val error = Color(t.error)
        val connected = Color(t.connected)

        val primaryContainer = lerp(surface, accent, if (isDark) 0.24f else 0.16f)
        val onPrimaryContainer = if (isDark) lerp(accent, Color.White, 0.55f) else lerp(accent, Color.Black, 0.35f)
        val secondary = lerp(accent, textSecondary, 0.45f)
        val secondaryContainer = surfaceAlt
        val onSecondaryContainer = textPrimary
        val tertiary = connected
        val tertiaryContainer = lerp(surface, connected, if (isDark) 0.22f else 0.15f)
        val onTertiaryContainer = if (isDark) lerp(connected, Color.White, 0.50f) else lerp(connected, Color.Black, 0.40f)
        val errorContainer = lerp(surface, error, if (isDark) 0.25f else 0.14f)
        val onErrorContainer = if (isDark) lerp(error, Color.White, 0.45f) else lerp(error, Color.Black, 0.35f)

        return if (isDark) {
            darkColorScheme(
                primary = accent,
                onPrimary = onAccent,
                primaryContainer = primaryContainer,
                onPrimaryContainer = onPrimaryContainer,
                secondary = secondary,
                onSecondary = onAccent,
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = onSecondaryContainer,
                tertiary = tertiary,
                onTertiary = Color(0xFF042014),
                tertiaryContainer = tertiaryContainer,
                onTertiaryContainer = onTertiaryContainer,
                error = error,
                onError = Color.White,
                errorContainer = errorContainer,
                onErrorContainer = onErrorContainer,
                background = bg,
                onBackground = textPrimary,
                surface = bg,
                onSurface = textPrimary,
                surfaceVariant = surfaceAlt,
                onSurfaceVariant = textSecondary,
                outline = border,
                outlineVariant = border,
                surfaceContainerLowest = bg,
                surfaceContainerLow = surface,
                surfaceContainer = surface,
                surfaceContainerHigh = surfaceAlt,
                surfaceContainerHighest = lerp(surfaceAlt, border, 0.45f),
            )
        } else {
            lightColorScheme(
                primary = accent,
                onPrimary = onAccent,
                primaryContainer = primaryContainer,
                onPrimaryContainer = onPrimaryContainer,
                secondary = secondary,
                onSecondary = Color.White,
                secondaryContainer = secondaryContainer,
                onSecondaryContainer = onSecondaryContainer,
                tertiary = tertiary,
                onTertiary = Color.White,
                tertiaryContainer = tertiaryContainer,
                onTertiaryContainer = onTertiaryContainer,
                error = error,
                onError = Color.White,
                errorContainer = errorContainer,
                onErrorContainer = onErrorContainer,
                background = bg,
                onBackground = textPrimary,
                surface = bg,
                onSurface = textPrimary,
                surfaceVariant = surfaceAlt,
                onSurfaceVariant = textSecondary,
                outline = border,
                outlineVariant = border,
                surfaceContainerLowest = surface,
                surfaceContainerLow = surface,
                surfaceContainer = surface,
                surfaceContainerHigh = surfaceAlt,
                surfaceContainerHighest = lerp(surfaceAlt, border, 0.45f),
            )
        }
    }

    fun fixedColorScheme(seedColor: Long, isDark: Boolean): ColorScheme {
        val (h, s, _) = rgbToHsl(Color(seedColor.toInt()))
        val primaryHue = h
        val primarySat = s.coerceIn(0.32f, 0.85f)
        val secondarySat = (primarySat * 0.35f).coerceIn(0.10f, 0.30f)
        val tertiaryHue = (primaryHue + 52f) % 360f
        val tertiarySat = (primarySat * 0.72f).coerceIn(0.28f, 0.75f)
        val neutralSat = (primarySat * 0.14f).coerceIn(0.04f, 0.12f)

        return if (isDark) {
            darkColorScheme(
                primary = hslToColor(primaryHue, primarySat, 0.72f),
                onPrimary = hslToColor(primaryHue, primarySat, 0.14f),
                primaryContainer = hslToColor(primaryHue, primarySat * 0.85f, 0.28f),
                onPrimaryContainer = hslToColor(primaryHue, primarySat, 0.92f),
                secondary = hslToColor(primaryHue, secondarySat, 0.74f),
                onSecondary = hslToColor(primaryHue, secondarySat, 0.16f),
                secondaryContainer = hslToColor(primaryHue, secondarySat, 0.26f),
                onSecondaryContainer = hslToColor(primaryHue, secondarySat, 0.90f),
                tertiary = hslToColor(tertiaryHue, tertiarySat, 0.74f),
                onTertiary = hslToColor(tertiaryHue, tertiarySat, 0.16f),
                tertiaryContainer = hslToColor(tertiaryHue, tertiarySat * 0.85f, 0.26f),
                onTertiaryContainer = hslToColor(tertiaryHue, tertiarySat, 0.92f),
                error = Color(0xFFEF4444),
                onError = Color.White,
                errorContainer = Color(0xFF451218),
                onErrorContainer = Color(0xFFFCA5A5),
                background = hslToColor(primaryHue, neutralSat, 0.07f),
                onBackground = hslToColor(primaryHue, neutralSat, 0.92f),
                surface = hslToColor(primaryHue, neutralSat, 0.07f),
                onSurface = hslToColor(primaryHue, neutralSat, 0.92f),
                surfaceVariant = hslToColor(primaryHue, neutralSat * 1.4f, 0.22f),
                onSurfaceVariant = hslToColor(primaryHue, neutralSat * 1.2f, 0.72f),
                outline = hslToColor(primaryHue, neutralSat * 1.3f, 0.30f),
                outlineVariant = hslToColor(primaryHue, neutralSat * 1.3f, 0.25f),
                surfaceContainerLowest = hslToColor(primaryHue, neutralSat, 0.05f),
                surfaceContainerLow = hslToColor(primaryHue, neutralSat, 0.11f),
                surfaceContainer = hslToColor(primaryHue, neutralSat, 0.13f),
                surfaceContainerHigh = hslToColor(primaryHue, neutralSat, 0.17f),
                surfaceContainerHighest = hslToColor(primaryHue, neutralSat, 0.22f),
            )
        } else {
            lightColorScheme(
                primary = hslToColor(primaryHue, primarySat, 0.46f),
                onPrimary = Color.White,
                primaryContainer = hslToColor(primaryHue, primarySat * 0.9f, 0.90f),
                onPrimaryContainer = hslToColor(primaryHue, primarySat, 0.16f),
                secondary = hslToColor(primaryHue, secondarySat, 0.42f),
                onSecondary = Color.White,
                secondaryContainer = hslToColor(primaryHue, secondarySat, 0.90f),
                onSecondaryContainer = hslToColor(primaryHue, secondarySat, 0.16f),
                tertiary = hslToColor(tertiaryHue, tertiarySat, 0.40f),
                onTertiary = Color.White,
                tertiaryContainer = hslToColor(tertiaryHue, tertiarySat * 0.9f, 0.90f),
                onTertiaryContainer = hslToColor(tertiaryHue, tertiarySat, 0.14f),
                error = Color(0xFFEF4444),
                onError = Color.White,
                errorContainer = Color(0xFFFEE2E2),
                onErrorContainer = Color(0xFF7F1D1D),
                background = hslToColor(primaryHue, neutralSat, 0.96f),
                onBackground = hslToColor(primaryHue, neutralSat, 0.11f),
                surface = hslToColor(primaryHue, neutralSat, 0.96f),
                onSurface = hslToColor(primaryHue, neutralSat, 0.11f),
                surfaceVariant = hslToColor(primaryHue, neutralSat * 1.4f, 0.91f),
                onSurfaceVariant = hslToColor(primaryHue, neutralSat * 1.2f, 0.36f),
                outline = hslToColor(primaryHue, neutralSat * 1.3f, 0.82f),
                outlineVariant = hslToColor(primaryHue, neutralSat * 1.3f, 0.85f),
                surfaceContainerLowest = Color.White,
                surfaceContainerLow = Color.White,
                surfaceContainer = Color.White,
                surfaceContainerHigh = hslToColor(primaryHue, neutralSat, 0.92f),
                surfaceContainerHighest = hslToColor(primaryHue, neutralSat, 0.88f),
            )
        }
    }

    private fun rgbToHsl(color: Color): Triple<Float, Float, Float> {
        val r = color.red
        val g = color.green
        val b = color.blue
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val l = (max + min) / 2f
        val d = max - min
        if (d < 1e-5f) return Triple(230f, 0f, l)
        val s = if (l > 0.5f) d / (2f - max - min) else d / (max + min)
        val h = when (max) {
            r -> ((g - b) / d + (if (g < b) 6f else 0f)) * 60f
            g -> ((b - r) / d + 2f) * 60f
            else -> ((r - g) / d + 4f) * 60f
        }
        return Triple(h, s, l)
    }

    private fun hslToColor(h: Float, s: Float, l: Float): Color {
        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = l - c / 2f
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
}
