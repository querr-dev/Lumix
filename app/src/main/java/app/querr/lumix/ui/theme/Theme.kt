package app.querr.lumix.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import app.querr.lumix.domain.model.AppLanguage
import app.querr.lumix.domain.model.HomeLayoutStyle
import app.querr.lumix.domain.model.SystemThemes
import app.querr.lumix.domain.model.LumixTheme as LumixThemeModel

val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

val ClassicShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

val LocalLumixExtendedColors = staticCompositionLocalOf { DarkExtendedColors }
val LocalIsExpressiveStyle = staticCompositionLocalOf { true }
val LocalIsMonetActive = staticCompositionLocalOf { false }
val LocalHasWallpaper = staticCompositionLocalOf { false }
val LocalHapticsEnabled = staticCompositionLocalOf { true }
val LocalAppleTactileUi = staticCompositionLocalOf { true }
val LocalHomeLayoutStyle = staticCompositionLocalOf { HomeLayoutStyle.CENTER_BUTTON }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.RU }

object LumixTheme {
    val extendedColors: LumixExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalLumixExtendedColors.current

    val isExpressive: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalIsExpressiveStyle.current

    val isMonetActive: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalIsMonetActive.current

    val hasWallpaper: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalHasWallpaper.current

    val hapticsEnabled: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalHapticsEnabled.current

    val appleTactileUi: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalAppleTactileUi.current

    val homeLayoutStyle: HomeLayoutStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalHomeLayoutStyle.current

    val language: AppLanguage
        @Composable
        @ReadOnlyComposable
        get() = LocalAppLanguage.current
}

@Composable
fun LumixTheme(
    activeTheme: LumixThemeModel = SystemThemes.systemAuto,
    hasWallpaper: Boolean = false,
    hapticsEnabled: Boolean = true,
    appleTactileUi: Boolean = true,
    homeLayoutStyle: HomeLayoutStyle = HomeLayoutStyle.CENTER_BUTTON,
    appLanguage: AppLanguage = AppLanguage.RU,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = if (activeTheme.followSystemDark) systemDark else activeTheme.isDark
    val effectiveMonet = activeTheme.isDynamic && ColorSchemeGenerator.isMonetSupported()

    val colorScheme = remember(
        activeTheme.id,
        activeTheme.isDynamic,
        activeTheme.isAmoled,
        activeTheme.seedColor,
        effectiveDark,
        configuration,
    ) {
        activeTheme.palette ?: ColorSchemeGenerator.resolveColorScheme(
            context = context,
            theme = activeTheme,
            effectiveDark = effectiveDark,
        )
    }

    val extendedColors = remember(activeTheme.id, effectiveDark) {
        ColorSchemeGenerator.resolveExtendedColors(
            theme = activeTheme,
            effectiveDark = effectiveDark,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !effectiveDark
                isAppearanceLightNavigationBars = !effectiveDark
            }
        }
    }

    val layoutDir = if (appLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalLumixExtendedColors provides extendedColors,
        LocalIsExpressiveStyle provides true,
        LocalIsMonetActive provides effectiveMonet,
        LocalHasWallpaper provides hasWallpaper,
        LocalHapticsEnabled provides hapticsEnabled,
        LocalAppleTactileUi provides appleTactileUi,
        LocalHomeLayoutStyle provides homeLayoutStyle,
        LocalAppLanguage provides appLanguage,
        LocalLumixStrings provides lumixStringsFor(appLanguage),
        LocalLayoutDirection provides layoutDir,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LumixTypography,
            shapes = ExpressiveShapes,
            content = content,
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
