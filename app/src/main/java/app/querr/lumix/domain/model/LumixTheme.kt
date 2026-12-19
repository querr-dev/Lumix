package app.querr.lumix.domain.model

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Immutable
@Serializable
data class LumixThemeTokens(
    val bg: Long,
    val surface: Long,
    val surfaceAlt: Long,
    val border: Long,
    val textPrimary: Long,
    val textSecondary: Long,
    val accent: Long,
    val onAccent: Long,
    val connected: Long,
    val connecting: Long,
    val error: Long,
)

enum class HomeLayoutStyle(
    val title: String,
    val description: String,
) {
    CLASSIC(
        title = "Классическая панель",
        description = "Кнопка слева, статус и таймер справа, панель сервера ниже",
    ),
    CENTER_BUTTON(
        title = "Кнопка по центру",
        description = "Крупная тактильная кнопка по центру, статус и таймер ниже, скорость рядом с пингом",
    ),
    DOCK_MINIMAL(
        title = "Кнопка в док-панели",
        description = "Минимализм: кнопка питания встроена в док, два компактных блока снизу",
    ),
}

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val isRtl: Boolean = false,
) {
    RU("ru", "Русский", false),
    EN("en", "English", false),
    ZH("zh", "中文", false),
    AR("ar", "العربية", true),
    ;

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: RU
    }
}

@Immutable
@Serializable
data class LumixTheme(
    val id: String,
    val name: String,
    val description: String = "",
    val isDynamic: Boolean = false,
    val isAmoled: Boolean = false,
    val seedColor: Long = DEFAULT_SEED_COLOR,
    val isDark: Boolean = true,
    val followSystemDark: Boolean = false,
    val isExpressiveMaterialYou: Boolean = true,
    val tokens: LumixThemeTokens? = null,
    val wallpaperPath: String? = null,
    val wallpaperAlpha: Float = 0.22f,
    val wallpaperBlurRadius: Float = 0f,
    @Transient
    val palette: ColorScheme? = null,
) {
    val isSystemPreset: Boolean
        get() = id.startsWith(SYSTEM_PREFIX)

    companion object {
        const val SYSTEM_PREFIX = "sys_"
        const val DEFAULT_SEED_COLOR = 0xFF7C5CFFL
        const val DEFAULT_THEME_ID = "sys_system"
    }
}

object SystemThemes {

    val systemAuto = LumixTheme(
        id = "sys_system",
        name = "Системная",
        description = "Автоматически переключается между Lumix Light и Lumix Dark",
        isDynamic = false,
        seedColor = 0xFF7C5CFFL,
        isDark = false,
        followSystemDark = true,
        isExpressiveMaterialYou = true,
    )

    val lumixLight = LumixTheme(
        id = "sys_lumix_light",
        name = "Lumix Light",
        description = "Фирменная светлая для дневного использования",
        isDynamic = false,
        seedColor = 0xFF4F46E5L,
        isDark = false,
        tokens = LumixThemeTokens(
            bg = 0xFFF3F5F9L,
            surface = 0xFFFFFFFFL,
            surfaceAlt = 0xFFE8ECF4L,
            border = 0xFFD7DFECL,
            textPrimary = 0xFF101623L,
            textSecondary = 0xFF5B667AL,
            accent = 0xFF4F46E5L,
            onAccent = 0xFFFFFFFFL,
            connected = 0xFF10B981L,
            connecting = 0xFFF59E0BL,
            error = 0xFFEF4444L,
        ),
    )

    val lumixDark = LumixTheme(
        id = "sys_lumix_dark",
        name = "Lumix Dark",
        description = "Фирменная тёмная по умолчанию",
        isDynamic = false,
        seedColor = 0xFF7C5CFFL,
        isDark = true,
        tokens = LumixThemeTokens(
            bg = 0xFF0F1117L,
            surface = 0xFF181B24L,
            surfaceAlt = 0xFF212635L,
            border = 0xFF2B3142L,
            textPrimary = 0xFFF1F5F9L,
            textSecondary = 0xFF94A3B8L,
            accent = 0xFF7C5CFFL,
            onAccent = 0xFFFFFFFFL,
            connected = 0xFF22C55EL,
            connecting = 0xFFF59E0BL,
            error = 0xFFEF4444L,
        ),
    )

    val voidBlack = LumixTheme(
        id = "sys_void_black",
        name = "Void Black",
        description = "Чистый чёрный #000000 для OLED-экранов",
        isDynamic = false,
        isAmoled = true,
        seedColor = 0xFF7C5CFFL,
        isDark = true,
        tokens = LumixThemeTokens(
            bg = 0xFF000000L,
            surface = 0xFF0B0D12L,
            surfaceAlt = 0xFF141720L,
            border = 0xFF232836L,
            textPrimary = 0xFFF5F7FAL,
            textSecondary = 0xFF8B95A7L,
            accent = 0xFF7C5CFFL,
            onAccent = 0xFFFFFFFFL,
            connected = 0xFF22C55EL,
            connecting = 0xFFF59E0BL,
            error = 0xFFEF4444L,
        ),
    )

    // Dynamic Monet presets (Android 12+ / API 31+ ONLY)
    val monetDark = LumixTheme(
        id = "sys_monet_dark",
        name = "Monet Dark",
        description = "Тёмная тема с динамическими цветами Material You из обоев",
        isDynamic = true,
        isDark = true,
        seedColor = 0xFF7C5CFFL,
    )

    val monetLight = LumixTheme(
        id = "sys_monet_light",
        name = "Monet Light",
        description = "Светлая тема с динамическими цветами Material You из обоев",
        isDynamic = true,
        isDark = false,
        seedColor = 0xFF4F46E5L,
    )

    val monetAmoled = LumixTheme(
        id = "sys_monet_amoled",
        name = "Monet AMOLED",
        description = "Чистый чёрный #000000 + динамические акценты из обоев",
        isDynamic = true,
        isAmoled = true,
        isDark = true,
        seedColor = 0xFF7C5CFFL,
    )

    val scarlet = LumixTheme(
        id = "sys_scarlet",
        name = "Scarlet",
        description = "Тёмный фон с красно-алым акцентом",
        seedColor = 0xFFEF4444L,
        isDark = true,
        tokens = LumixThemeTokens(
            bg = 0xFF140B0DL, surface = 0xFF201215L, surfaceAlt = 0xFF2B181CL, border = 0xFF3D2227L,
            textPrimary = 0xFFFDF2F4L, textSecondary = 0xFFB9979DL, accent = 0xFFEF4444L, onAccent = 0xFFFFFFFFL,
            connected = 0xFF22C55EL, connecting = 0xFFF59E0BL, error = 0xFFFB7185L,
        ),
    )

    val ultraviolet = LumixTheme(
        id = "sys_ultraviolet",
        name = "Ultraviolet",
        description = "Глубокий тёмно-фиолетовый с ярким акцентом",
        seedColor = 0xFFA855F7L,
        isDark = true,
        tokens = LumixThemeTokens(
            bg = 0xFF110B1BL, surface = 0xFF1C132BL, surfaceAlt = 0xFF261A3AL, border = 0xFF372652L,
            textPrimary = 0xFFF6F2FFL, textSecondary = 0xFFA89AC4L, accent = 0xFFA855F7L, onAccent = 0xFFFFFFFFL,
            connected = 0xFF34D399L, connecting = 0xFFFBBF24L, error = 0xFFF43F5EL,
        ),
    )

    val cobalt = LumixTheme(
        id = "sys_cobalt",
        name = "Cobalt",
        description = "Тёмно-синий с голубым акцентом",
        seedColor = 0xFF3B82F6L,
        isDark = true,
        tokens = LumixThemeTokens(
            bg = 0xFF0B1220L, surface = 0xFF131E33L, surfaceAlt = 0xFF1B2A47L, border = 0xFF273B61L,
            textPrimary = 0xFFEFF6FFL, textSecondary = 0xFF93ACC9L, accent = 0xFF3B82F6L, onAccent = 0xFFFFFFFFL,
            connected = 0xFF22C55EL, connecting = 0xFFF59E0BL, error = 0xFFEF4444L,
        ),
    )

    val jade = LumixTheme(
        id = "sys_jade",
        name = "Jade",
        description = "Тёмный с изумрудно-зелёным акцентом",
        seedColor = 0xFF10B981L,
        isDark = true,
        tokens = LumixThemeTokens(
            bg = 0xFF0A1512L, surface = 0xFF11221DL, surfaceAlt = 0xFF183029L, border = 0xFF23453BL,
            textPrimary = 0xFFECFDF5L, textSecondary = 0xFF8DB3A5L, accent = 0xFF10B981L, onAccent = 0xFF06281CL,
            connected = 0xFF34D399L, connecting = 0xFFFBBF24L, error = 0xFFF43F5EL,
        ),
    )

    val velvetRose = LumixTheme(
        id = "sys_velvet_rose",
        name = "Velvet Rose",
        description = "Тёмный бордово-сливовый с розовым акцентом",
        seedColor = 0xFFEC4899L,
        isDark = true,
        tokens = LumixThemeTokens(
            bg = 0xFF160C12L, surface = 0xFF24141DL, surfaceAlt = 0xFF301B27L, border = 0xFF442737L,
            textPrimary = 0xFFFFF1F6L, textSecondary = 0xFFBC96AAL, accent = 0xFFEC4899L, onAccent = 0xFFFFFFFFL,
            connected = 0xFF34D399L, connecting = 0xFFFBBF24L, error = 0xFFFB7185L,
        ),
    )

    val solar = LumixTheme(
        id = "sys_solar",
        name = "Solar",
        description = "Тёплый тёмный с янтарно-оранжевым акцентом",
        seedColor = 0xFFF59E0BL,
        isDark = true,
        tokens = LumixThemeTokens(
            bg = 0xFF161009L, surface = 0xFF241A0FL, surfaceAlt = 0xFF312314L, border = 0xFF47331EL,
            textPrimary = 0xFFFFF8EBL, textSecondary = 0xFFBFA88BL, accent = 0xFFF59E0BL, onAccent = 0xFF1F1304L,
            connected = 0xFF4ADE80L, connecting = 0xFFFBBF24L, error = 0xFFF87171L,
        ),
    )

    val nocturne = LumixTheme(
        id = "sys_nocturne",
        name = "Nocturne",
        description = "Сумрачные фиолетовые тона",
        seedColor = 0xFFB58BFFL,
        isDark = true,
        tokens = LumixThemeTokens(
            bg = 0xFF191A24L, surface = 0xFF232533L, surfaceAlt = 0xFF2C2F40L, border = 0xFF3C4057L,
            textPrimary = 0xFFF0EFF7L, textSecondary = 0xFF9A98B5L, accent = 0xFFB58BFFL, onAccent = 0xFF1B102EL,
            connected = 0xFF4ADE80L, connecting = 0xFFFBBF24L, error = 0xFFFF6B8AL,
        ),
    )

    val softHaze = LumixTheme(
        id = "sys_soft_haze",
        name = "Soft Haze",
        description = "Мягкие пастельные акценты на приглушённом фоне",
        seedColor = 0xFFC3A6F9L,
        isDark = true,
        tokens = LumixThemeTokens(
            bg = 0xFF1C1B29L, surface = 0xFF262538L, surfaceAlt = 0xFF313048L, border = 0xFF43415FL,
            textPrimary = 0xFFECEAF6L, textSecondary = 0xFFA3A0C2L, accent = 0xFFC3A6F9L, onAccent = 0xFF1E1630L,
            connected = 0xFF94E2B8L, connecting = 0xFFF9DCA4L, error = 0xFFF38BA8L,
        ),
    )

    val arctic = LumixTheme(
        id = "sys_arctic",
        name = "Arctic",
        description = "Холодный северный серо-синий",
        seedColor = 0xFF7DC4D9L,
        isDark = true,
        tokens = LumixThemeTokens(
            bg = 0xFF1E242EL, surface = 0xFF28303DL, surfaceAlt = 0xFF333D4EL, border = 0xFF455268L,
            textPrimary = 0xFFE8EFF7L, textSecondary = 0xFF99AABFL, accent = 0xFF7DC4D9L, onAccent = 0xFF0E242BL,
            connected = 0xFF8FBC8FL, connecting = 0xFFE5C77BL, error = 0xFFD4727AL,
        ),
    )

    val steel = LumixTheme(
        id = "sys_steel",
        name = "Steel",
        description = "Строгий графит и спокойный синий",
        seedColor = 0xFF58A6FFL,
        isDark = true,
        tokens = LumixThemeTokens(
            bg = 0xFF0E1116L, surface = 0xFF171B22L, surfaceAlt = 0xFF202630L, border = 0xFF303846L,
            textPrimary = 0xFFE6EDF5L, textSecondary = 0xFF8B98ABL, accent = 0xFF58A6FFL, onAccent = 0xFF09192CL,
            connected = 0xFF3FB950L, connecting = 0xFFD29922L, error = 0xFFF85149L,
        ),
    )

    val espresso = LumixTheme(
        id = "sys_espresso",
        name = "Espresso",
        description = "Тёплый кофейный ретро-контраст",
        seedColor = 0xFFE0A458L,
        isDark = true,
        tokens = LumixThemeTokens(
            bg = 0xFF1B1715L, surface = 0xFF27211EL, surfaceAlt = 0xFF342C28L, border = 0xFF4A3E38L,
            textPrimary = 0xFFF3E9DCL, textSecondary = 0xFFB09D8BL, accent = 0xFFE0A458L, onAccent = 0xFF211507L,
            connected = 0xFF98B86AL, connecting = 0xFFF0B95BL, error = 0xFFDF6A5AL,
        ),
    )

    val skyline = LumixTheme(
        id = "sys_skyline",
        name = "Skyline",
        description = "Ночной синий с неоновыми акцентами",
        seedColor = 0xFF70A1FFL,
        isDark = true,
        tokens = LumixThemeTokens(
            bg = 0xFF121521L, surface = 0xFF1B2033L, surfaceAlt = 0xFF242B42L, border = 0xFF343E5EL,
            textPrimary = 0xFFDCE4F8L, textSecondary = 0xFF8D9BC2L, accent = 0xFF70A1FFL, onAccent = 0xFF0B1730L,
            connected = 0xFF56E0B4L, connecting = 0xFFFFD166L, error = 0xFFFF6B8BL,
        ),
    )

    val neonBerry = LumixTheme(
        id = "sys_neon_berry",
        name = "Neon Berry",
        description = "Контрастный тёмный с малиновым акцентом",
        seedColor = 0xFFFF3D7FL,
        isDark = true,
        tokens = LumixThemeTokens(
            bg = 0xFF151417L, surface = 0xFF211F25L, surfaceAlt = 0xFF2D2932L, border = 0xFF403A47L,
            textPrimary = 0xFFF5F2F7L, textSecondary = 0xFFA69EADL, accent = 0xFFFF3D7FL, onAccent = 0xFFFFFFFFL,
            connected = 0xFF7CE065L, connecting = 0xFFFFC857L, error = 0xFFFF5C5CL,
        ),
    )

    val lagoon = LumixTheme(
        id = "sys_lagoon",
        name = "Lagoon",
        description = "Глубокие бирюзовые тона",
        seedColor = 0xFF22B8CFL,
        isDark = true,
        tokens = LumixThemeTokens(
            bg = 0xFF071E24L, surface = 0xFF0D2C34L, surfaceAlt = 0xFF143B46L, border = 0xFF1F515FL,
            textPrimary = 0xFFE2F4F7L, textSecondary = 0xFF82B2BDL, accent = 0xFF22B8CFL, onAccent = 0xFF042026L,
            connected = 0xFF38D9A9L, connecting = 0xFFFCC419L, error = 0xFFFF6B6BL,
        ),
    )

    val twilight = LumixTheme(
        id = "sys_twilight",
        name = "Twilight",
        description = "Мягкий приглушённый сливовый",
        seedColor = 0xFFCF95B8L,
        isDark = true,
        tokens = LumixThemeTokens(
            bg = 0xFF181421L, surface = 0xFF231E30L, surfaceAlt = 0xFF2F2840L, border = 0xFF433A5AL,
            textPrimary = 0xFFEFEBF5L, textSecondary = 0xFFA197B5L, accent = 0xFFCF95B8L, onAccent = 0xFF24111DL,
            connected = 0xFF6CCFB5L, connecting = 0xFFE8BC80L, error = 0xFFE06C82L,
        ),
    )

    // Backwards-compatible aliases for legacy code/tests
    val materialYouSystem: LumixTheme get() = systemAuto
    val materialYouDark: LumixTheme get() = monetDark
    val materialYouLight: LumixTheme get() = monetLight
    val classicSystem: LumixTheme get() = systemAuto
    val classicDark: LumixTheme get() = lumixDark
    val classicLight: LumixTheme get() = lumixLight

    val monetPresets: List<LumixTheme> = listOf(monetDark, monetLight, monetAmoled)

    val fixedPresets: List<LumixTheme> = listOf(
        lumixLight, lumixDark, voidBlack,
        scarlet, ultraviolet, cobalt, jade, velvetRose, solar,
        nocturne, softHaze, arctic, steel, espresso, skyline,
        neonBerry, lagoon, twilight,
    )

    val all: List<LumixTheme> = buildList {
        add(systemAuto)
        addAll(monetPresets)
        addAll(fixedPresets)
    }

    fun availableFor(monetSupported: Boolean): List<LumixTheme> = buildList {
        add(systemAuto)
        if (monetSupported) addAll(monetPresets)
        addAll(fixedPresets)
    }

    fun findById(id: String): LumixTheme? = when (id) {
        "sys_material_you_system", "sys_classic_system", "sys_system" -> systemAuto
        "sys_material_you_dark", "sys_monet_dark" -> monetDark
        "sys_material_you_light", "sys_monet_light" -> monetLight
        "sys_monet_amoled" -> monetAmoled
        "sys_classic_dark", "sys_lumix_dark" -> lumixDark
        "sys_classic_light", "sys_lumix_light" -> lumixLight
        else -> all.firstOrNull { it.id == id }
    }
}
