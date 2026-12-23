package app.querr.lumix.desktop.model

import app.querr.lumix.desktop.platform.DesktopPlatform
import kotlinx.serialization.Serializable

@Serializable
enum class DesktopCoreEngine(
    val title: String,
    private val baseBinaryName: String,
    val isBeta: Boolean,
    val subtitle: String,
) {
    SING_BOX(
        title = "sing-box",
        baseBinaryName = "sing-box",
        isBeta = false,
        subtitle = "Основной рекомендуемый движок (VLESS, Hysteria / Hysteria 2, TUIC, WireGuard, Trojan, VMess, SS)",
    ),
    XRAY(
        title = "Xray",
        baseBinaryName = "xray",
        isBeta = true,
        subtitle = "Альтернативный движок Xray-core (VLESS, VMess, Trojan, Shadowsocks)",
    );

    val binaryName: String
        get() = DesktopPlatform.executableFileName(baseBinaryName)

    fun supportsNatively(protocol: String): Boolean = when (this) {
        SING_BOX -> true
        XRAY -> protocol.lowercase() !in setOf("hysteria", "hysteria2", "hy2", "tuic", "wireguard", "wg")
    }
}

/**
 * 1:1 with Android's `AutoSelectExclusionRules`:
 * Automatic name-keyword rules (`обход`, `lte`, `белые списки`, `белый список`) combined with manual button overrides.
 */
object DesktopAutoSelectExclusionRules {
    private val autoExcludeKeywords = listOf(
        "обход",
        "lte",
        "белые списки",
        "белый список",
    )

    fun matchesAutoExcludeKeyword(profileName: String): Boolean {
        val lower = profileName.lowercase()
        return autoExcludeKeywords.any { keyword -> lower.contains(keyword) }
    }

    fun isExcluded(
        profileId: String,
        profileName: String,
        excludedIds: Set<String>,
        forceIncludedIds: Set<String>,
    ): Boolean = when {
        profileId in excludedIds -> true
        profileId in forceIncludedIds -> false
        else -> matchesAutoExcludeKeyword(profileName)
    }
}

@Serializable
enum class DesktopRoutingMode(val title: String, val shortTitle: String, private val rawSubtitle: String) {
    ALL_TRAFFIC("Весь трафик", "Весь трафик", "Весь трафик направляется через VPN-туннель"),
    BYPASS_RU_AND_LAN("Обход РФ и LAN", "РФ", "Российские и локальные адреса идут напрямую"),
    PER_APP("Приложения", "Приложения", "Раздельное туннелирование по выбранным приложениям");

    val subtitle: String
        get() = if (this == PER_APP && DesktopPlatform.isWindows) {
            "Раздельное туннелирование по выбранным .exe"
        } else {
            rawSubtitle
        }
}

@Serializable
enum class DesktopPingType(val title: String) {
    TCP("TCP"),
    URL_TEST("HTTP / URL-test"),
}

@Serializable
enum class DesktopTunnelMode(
    val title: String,
    private val winSubtitle: String,
    private val linuxSubtitle: String,
    private val macSubtitle: String,
) {
    SYSTEM_PROXY(
        title = "Системный прокси",
        winSubtitle = "Настройка системного прокси Windows (127.0.0.1:2080), без виртуального адаптера",
        linuxSubtitle = "Настройка системного прокси KDE / Linux (127.0.0.1:2080), без виртуального адаптера",
        macSubtitle = "Настройка системного прокси macOS (127.0.0.1:2080), без виртуального адаптера",
    ),
    TUN(
        title = "TUN-интерфейс",
        winSubtitle = "Системный виртуальный сетевой адаптер Wintun (весь TCP/UDP/QUIC трафик)",
        linuxSubtitle = "Системный виртуальный интерфейс /dev/net/tun (весь TCP/UDP/QUIC трафик)",
        macSubtitle = "Системный виртуальный интерфейс utun (весь TCP/UDP/QUIC трафик)",
    );

    val subtitle: String
        get() = when {
            DesktopPlatform.isMacOs -> macSubtitle
            DesktopPlatform.isLinux -> linuxSubtitle
            else -> winSubtitle
        }
}

sealed interface DesktopVpnState {
    data object Disconnected : DesktopVpnState
    data class Connecting(val profileId: String) : DesktopVpnState
    data class Connected(val profileId: String, val connectedSinceMs: Long) : DesktopVpnState
    data class Error(val message: String) : DesktopVpnState
}

data class DesktopTrafficStats(
    val downloadSpeedBps: Long = 0L,
    val uploadSpeedBps: Long = 0L,
    val sessionDownloadBytes: Long = 0L,
    val sessionUploadBytes: Long = 0L,
)

@Serializable
data class DesktopThemeTokens(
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

@Serializable
enum class DesktopHomeLayoutStyle(val title: String, val description: String) {
    CENTER_BUTTON("Кнопка по центру", "Крупная тактильная кнопка по центру, статус и таймер ниже, скорость под временем"),
    CLASSIC("Слева", "Кнопка слева, статус и таймер справа, панель сервера ниже"),
    DOCK_MINIMAL("Кнопка в док-панели", "Минимализм: кнопка питания встроена в док, два компактных блока снизу"),
}

@Serializable
enum class DesktopAppLanguage(val code: String, val nativeName: String, val isRtl: Boolean = false) {
    RU("ru", "Русский", false),
    EN("en", "English", false),
    ZH("zh", "中文", false),
    AR("ar", "العربية", true),
}

@Serializable
data class DesktopLumixTheme(
    val id: String,
    val name: String,
    val description: String = "",
    val isDynamic: Boolean = false,
    val seedColor: Long = DEFAULT_SEED_COLOR,
    val isDark: Boolean = true,
    val followSystemDark: Boolean = false,
    val isExpressiveMaterialYou: Boolean = true,
    val tokens: DesktopThemeTokens? = null,
    val wallpaperPath: String? = null,
    val wallpaperAlpha: Float = 0.22f,
    val isSystemPreset: Boolean = false,
) {
    companion object {
        const val DEFAULT_SEED_COLOR: Long = 0xFF7C5CFFL
        const val DEFAULT_THEME_ID: String = "sys_system"
    }
}

object DesktopSystemThemes {
    val systemAuto = DesktopLumixTheme(
        id = "sys_system",
        name = "Системная",
        description = "Автоматически переключается между Lumix Light и Lumix Dark",
        isDynamic = false,
        isDark = true,
        followSystemDark = true,
        isExpressiveMaterialYou = true,
        isSystemPreset = true,
    )
    val lumixLight = DesktopLumixTheme(
        id = "sys_lumix_light", name = "Lumix Light", description = "Фирменная светлая для дневного использования",
        isDark = false, seedColor = 0xFF6B628FL, isSystemPreset = true,
        tokens = DesktopThemeTokens(0xFFF4F2F7L, 0xFFFFFFFFL, 0xFFEAE6F2L, 0xFFD9D3E6L, 0xFF1B1726L, 0xFF635B75L, 0xFF6B628FL, 0xFFFFFFFFL, 0xFF10B981L, 0xFFF59E0BL, 0xFFEF4444L),
    )
    val lumixDark = DesktopLumixTheme(
        id = "sys_lumix_dark", name = "Lumix Dark", description = "Фирменная тёмная по умолчанию",
        isDark = true, seedColor = 0xFFBCB3DBL, isSystemPreset = true,
        tokens = DesktopThemeTokens(0xFF14111CL, 0xFF1D1928L, 0xFF282336L, 0xFF362F48L, 0xFFF2EFF7L, 0xFFA29BB5L, 0xFFBCB3DBL, 0xFF1D182BL, 0xFF4ADE80L, 0xFFF59E0BL, 0xFFEF4444L),
    )
    val voidBlack = DesktopLumixTheme(
        id = "sys_void_black", name = "Void Black", description = "Чистый чёрный #000000 для OLED-экранов",
        isDark = true, seedColor = 0xFFBCB3DBL, isSystemPreset = true,
        tokens = DesktopThemeTokens(0xFF000000L, 0xFF0D0B12L, 0xFF171420L, 0xFF282336L, 0xFFF5F3F9L, 0xFF968FA8L, 0xFFBCB3DBL, 0xFF1D182BL, 0xFF4ADE80L, 0xFFF59E0BL, 0xFFEF4444L),
    )
    val scarlet = DesktopLumixTheme(
        id = "sys_scarlet", name = "Scarlet", description = "Тёмный фон с красно-алым акцентом",
        isDark = true, seedColor = 0xFFEF4444L, isSystemPreset = true,
        tokens = DesktopThemeTokens(0xFF140B0DL, 0xFF201215L, 0xFF2B181CL, 0xFF3D2227L, 0xFFFDF2F4L, 0xFFB9979DL, 0xFFEF4444L, 0xFFFFFFFFL, 0xFF22C55EL, 0xFFF59E0BL, 0xFFFB7185L),
    )
    val ultraviolet = DesktopLumixTheme(
        id = "sys_ultraviolet", name = "Ultraviolet", description = "Глубокий тёмно-фиолетовый с ярким акцентом",
        isDark = true, seedColor = 0xFFA855F7L, isSystemPreset = true,
        tokens = DesktopThemeTokens(0xFF110B1BL, 0xFF1C132BL, 0xFF261A3AL, 0xFF372652L, 0xFFF6F2FFL, 0xFFA89AC4L, 0xFFA855F7L, 0xFFFFFFFFL, 0xFF34D399L, 0xFFFBBF24L, 0xFFF43F5EL),
    )
    val cobalt = DesktopLumixTheme(
        id = "sys_cobalt", name = "Cobalt", description = "Тёмно-синий с голубым акцентом",
        isDark = true, seedColor = 0xFF3B82F6L, isSystemPreset = true,
        tokens = DesktopThemeTokens(0xFF0B1220L, 0xFF131E33L, 0xFF1B2A47L, 0xFF273B61L, 0xFFEFF6FFL, 0xFF93ACC9L, 0xFF3B82F6L, 0xFFFFFFFFL, 0xFF22C55EL, 0xFFF59E0BL, 0xFFEF4444L),
    )
    val jade = DesktopLumixTheme(
        id = "sys_jade", name = "Jade", description = "Тёмный с изумрудно-зелёным акцентом",
        isDark = true, seedColor = 0xFF10B981L, isSystemPreset = true,
        tokens = DesktopThemeTokens(0xFF0A1512L, 0xFF11221DL, 0xFF183029L, 0xFF23453BL, 0xFFECFDF5L, 0xFF8DB3A5L, 0xFF10B981L, 0xFF06281CL, 0xFF34D399L, 0xFFFBBF24L, 0xFFF43F5EL),
    )
    val velvetRose = DesktopLumixTheme(
        id = "sys_velvet_rose", name = "Velvet Rose", description = "Тёмный бордово-сливовый с розовым акцентом",
        isDark = true, seedColor = 0xFFEC4899L, isSystemPreset = true,
        tokens = DesktopThemeTokens(0xFF160C12L, 0xFF24141DL, 0xFF301B27L, 0xFF442737L, 0xFFFFF1F6L, 0xFFBC96AAL, 0xFFEC4899L, 0xFFFFFFFFL, 0xFF34D399L, 0xFFFBBF24L, 0xFFFB7185L),
    )
    val solar = DesktopLumixTheme(
        id = "sys_solar", name = "Solar", description = "Тёплый тёмный с янтарно-оранжевым акцентом",
        isDark = true, seedColor = 0xFFF59E0BL, isSystemPreset = true,
        tokens = DesktopThemeTokens(0xFF161009L, 0xFF241A0FL, 0xFF312314L, 0xFF47331EL, 0xFFFFF8EBL, 0xFFBFA88BL, 0xFFF59E0BL, 0xFF1F1304L, 0xFF4ADE80L, 0xFFFBBF24L, 0xFFF87171L),
    )
    val nocturne = DesktopLumixTheme(
        id = "sys_nocturne", name = "Nocturne", description = "Сумрачные фиолетовые тона",
        isDark = true, seedColor = 0xFFB58BFFL, isSystemPreset = true,
        tokens = DesktopThemeTokens(0xFF191A24L, 0xFF232533L, 0xFF2C2F40L, 0xFF3C4057L, 0xFFF0EFF7L, 0xFF9A98B5L, 0xFFB58BFFL, 0xFF1B102EL, 0xFF4ADE80L, 0xFFFBBF24L, 0xFFFF6B8AL),
    )
    val softHaze = DesktopLumixTheme(
        id = "sys_soft_haze", name = "Soft Haze", description = "Мягкие пастельные акценты на приглушённом фоне",
        isDark = true, seedColor = 0xFFC3A6F9L, isSystemPreset = true,
        tokens = DesktopThemeTokens(0xFF1C1B29L, 0xFF262538L, 0xFF313048L, 0xFF43415FL, 0xFFECEAF6L, 0xFFA3A0C2L, 0xFFC3A6F9L, 0xFF1E1630L, 0xFF94E2B8L, 0xFFF9DCA4L, 0xFFF38BA8L),
    )
    val arctic = DesktopLumixTheme(
        id = "sys_arctic", name = "Arctic", description = "Холодный северный серо-синий",
        isDark = true, seedColor = 0xFF7DC4D9L, isSystemPreset = true,
        tokens = DesktopThemeTokens(0xFF1E242EL, 0xFF28303DL, 0xFF333D4EL, 0xFF455268L, 0xFFE8EFF7L, 0xFF99AABFL, 0xFF7DC4D9L, 0xFF0E242BL, 0xFF8FBC8FL, 0xFFE5C77BL, 0xFFD4727AL),
    )
    val steel = DesktopLumixTheme(
        id = "sys_steel", name = "Steel", description = "Строгий графит и спокойный синий",
        isDark = true, seedColor = 0xFF58A6FFL, isSystemPreset = true,
        tokens = DesktopThemeTokens(0xFF0E1116L, 0xFF171B22L, 0xFF202630L, 0xFF303846L, 0xFFE6EDF5L, 0xFF8B98ABL, 0xFF58A6FFL, 0xFF09192CL, 0xFF3FB950L, 0xFFD29922L, 0xFFF85149L),
    )
    val espresso = DesktopLumixTheme(
        id = "sys_espresso", name = "Espresso", description = "Тёплый кофейный ретро-контраст",
        isDark = true, seedColor = 0xFFE0A458L, isSystemPreset = true,
        tokens = DesktopThemeTokens(0xFF1B1715L, 0xFF27211EL, 0xFF342C28L, 0xFF4A3E38L, 0xFFF3E9DCL, 0xFFB09D8BL, 0xFFE0A458L, 0xFF211507L, 0xFF98B86AL, 0xFFF0B95BL, 0xFFDF6A5AL),
    )
    val skyline = DesktopLumixTheme(
        id = "sys_skyline", name = "Skyline", description = "Ночной синий с неоновыми акцентами",
        isDark = true, seedColor = 0xFF70A1FFL, isSystemPreset = true,
        tokens = DesktopThemeTokens(0xFF121521L, 0xFF1B2033L, 0xFF242B42L, 0xFF343E5EL, 0xFFDCE4F8L, 0xFF8D9BC2L, 0xFF70A1FFL, 0xFF0B1730L, 0xFF56E0B4L, 0xFFFFD166L, 0xFFFF6B8BL),
    )
    val neonBerry = DesktopLumixTheme(
        id = "sys_neon_berry", name = "Neon Berry", description = "Контрастный тёмный с малиновым акцентом",
        isDark = true, seedColor = 0xFFFF3D7FL, isSystemPreset = true,
        tokens = DesktopThemeTokens(0xFF151417L, 0xFF211F25L, 0xFF2D2932L, 0xFF403A47L, 0xFFF5F2F7L, 0xFFA69EADL, 0xFFFF3D7FL, 0xFFFFFFFFL, 0xFF7CE065L, 0xFFFFC857L, 0xFFFF5C5CL),
    )
    val lagoon = DesktopLumixTheme(
        id = "sys_lagoon", name = "Lagoon", description = "Глубокие бирюзовые тона",
        isDark = true, seedColor = 0xFF22B8CFL, isSystemPreset = true,
        tokens = DesktopThemeTokens(0xFF071E24L, 0xFF0D2C34L, 0xFF143B46L, 0xFF1F515FL, 0xFFE2F4F7L, 0xFF82B2BDL, 0xFF22B8CFL, 0xFF042026L, 0xFF38D9A9L, 0xFFFCC419L, 0xFFFF6B6BL),
    )
    val twilight = DesktopLumixTheme(
        id = "sys_twilight", name = "Twilight", description = "Мягкий приглушённый сливовый",
        isDark = true, seedColor = 0xFFCF95B8L, isSystemPreset = true,
        tokens = DesktopThemeTokens(0xFF181421L, 0xFF231E30L, 0xFF2F2840L, 0xFF433A5AL, 0xFFEFEBF5L, 0xFFA197B5L, 0xFFCF95B8L, 0xFF24111DL, 0xFF6CCFB5L, 0xFFE8BC80L, 0xFFE06C82L),
    )

    // Legacy aliases (Monet is strictly hidden on Desktop; falls back to Lumix Dark/Light)
    val materialYouSystem: DesktopLumixTheme get() = systemAuto
    val materialYouDark: DesktopLumixTheme get() = lumixDark
    val materialYouLight: DesktopLumixTheme get() = lumixLight
    val classicSystem: DesktopLumixTheme get() = systemAuto
    val classicDark: DesktopLumixTheme get() = lumixDark
    val classicLight: DesktopLumixTheme get() = lumixLight

    val all: List<DesktopLumixTheme> = listOf(
        systemAuto,
        lumixLight, lumixDark, voidBlack,
        scarlet, ultraviolet, cobalt, jade, velvetRose, solar,
        nocturne, softHaze, arctic, steel, espresso, skyline,
        neonBerry, lagoon, twilight,
    )

    fun findById(id: String): DesktopLumixTheme? = when (id) {
        "material_you_system", "classic_system", "sys_system" -> systemAuto
        "material_you_dark", "classic_dark", "sys_monet_dark", "sys_lumix_dark" -> lumixDark
        "material_you_light", "classic_light", "sys_monet_light", "sys_lumix_light" -> lumixLight
        "sys_monet_amoled", "sys_void_black" -> voidBlack
        else -> all.firstOrNull { it.id == id }
    }
}

@Serializable
data class DesktopUserInfo(
    val uploadBytes: Long = 0L,
    val downloadBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val expireTimestampSec: Long = 0L,
) {
    val usedBytes: Long get() = (uploadBytes + downloadBytes).coerceAtLeast(0L)
    val isUnlimited: Boolean get() = totalBytes <= 0L
    val usageFraction: Float
        get() = if (isUnlimited) 0f else (usedBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)

    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
        expireTimestampSec > 0L && nowMillis >= expireTimestampSec * 1000L
}

@Serializable
data class DesktopSubscription(
    val id: String,
    val name: String,
    val url: String,
    val description: String? = null,
    val webPageUrl: String? = null,
    val supportUrl: String? = null,
    val userInfo: DesktopUserInfo? = null,
    val updateIntervalHours: Int? = null,
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Serializable
data class DesktopServerProfile(
    val id: String,
    val subscriptionId: String? = null,
    val name: String,
    val protocol: String,
    val serverAddress: String,
    val serverPort: Int,
    val rawUri: String,
    val countryFlag: String? = null,
    val latencyMs: Int? = null,
    val credential: String = "",
    val encryption: String = "none",
    val flow: String? = null,
    val alterId: Int = 0,
    val network: String = "tcp",
    val headerType: String? = null,
    val host: String? = null,
    val path: String? = null,
    val grpcServiceName: String? = null,
    val grpcMode: String? = null,
    val security: String = "none",
    val sni: String? = null,
    val fingerprint: String? = null,
    val alpn: List<String> = emptyList(),
    val allowInsecure: Boolean = false,
    val realityPublicKey: String? = null,
    val realityShortId: String? = null,
    val realitySpiderX: String? = null,
    val extraParams: Map<String, String> = emptyMap(),
    val rawOutboundJson: String? = null,
) {
    val protocolBadge: String
        get() = if (requiresXrayTransport) "${protocol.uppercase()} · XHTTP" else protocol.uppercase()

    val isInfoBanner: Boolean
        get() = serverAddress == "127.0.0.1" || serverAddress == "0.0.0.0" || serverPort <= 1

    val isUdpQuicProtocol: Boolean
        get() = protocol.lowercase() in setOf("hysteria2", "hy2", "hysteria", "tuic", "wireguard", "wg")

    val requiresXrayTransport: Boolean
        get() = network.lowercase() in setOf("xhttp", "splithttp")
}

@Serializable
enum class DesktopAppearanceMode {
    SYSTEM,
    LIGHT,
    DARK,
}

@Serializable
enum class DesktopDynamicSource(val title: String) {
    OS_ACCENT("Акцент ОС"),
    WALLPAPER_IMAGE("Из изображения"),
}

@Serializable
data class DesktopSettings(
    val selectedProfileId: String? = null,
    val coreEngine: DesktopCoreEngine = DesktopCoreEngine.SING_BOX,
    val routingMode: DesktopRoutingMode = DesktopRoutingMode.BYPASS_RU_AND_LAN,
    val tunnelMode: DesktopTunnelMode = DesktopTunnelMode.SYSTEM_PROXY,
    val autoSelectFastest: Boolean = false,
    val excludedFromAutoSelect: Set<String> = emptySet(),
    val forceIncludedInAutoSelect: Set<String> = emptySet(),
    val activeThemeId: String = DesktopLumixTheme.DEFAULT_THEME_ID,
    val appearanceMode: DesktopAppearanceMode = DesktopAppearanceMode.SYSTEM,
    val voidBlackEnabled: Boolean = false,
    val useMonet: Boolean = false,
    val dynamicSource: DesktopDynamicSource = DesktopDynamicSource.OS_ACCENT,
    val dynamicWallpaperPath: String? = null,
    val homeLayoutStyle: DesktopHomeLayoutStyle = DesktopHomeLayoutStyle.CENTER_BUTTON,
    val appLanguage: DesktopAppLanguage = DesktopAppLanguage.RU,
    val onboardingCompleted: Boolean = false,
    val killSwitchEnabled: Boolean = false,
    val diagnosticsOptIn: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val appleTactileUi: Boolean = true,
    val customThemes: List<DesktopLumixTheme> = emptyList(),
    val globalWallpaperPath: String? = null,
    val globalWallpaperAlpha: Float = 0.22f,
    val mixedPort: Int = 2080,
    // Windows-only LAN proxy sharing (off by default)
    val allowLan: Boolean = false,
    // HWID & Device Info
    val deviceHwid: String? = null,
    val sendDeviceInfo: Boolean = true,
    // Ping settings
    val pingType: DesktopPingType = DesktopPingType.TCP,
    val pingTimeoutSeconds: Int = 7,
    val pingTestUrl: String = "https://www.gstatic.com/generate_204",
    val pingOnAppOpen: Boolean = false,
    // Subscription settings
    val subAutoUpdate: Boolean = false,
    val subUpdateIntervalHours: Int = 12,
    val updateSubOnLaunch: Boolean = false,
    val connectOnAppOpen: Boolean = false,
    val subRequestTimeoutSeconds: Int = 7,
    // Split Tunneling (Per-App)
    val splitTunnelApps: Set<String> = emptySet(),
    val splitTunnelAllowListMode: Boolean = true,
    // App Auto-Updates
    val autoCheckAppUpdates: Boolean = true,
)

@Serializable
data class DesktopStorageState(
    val subscriptions: List<DesktopSubscription> = emptyList(),
    val profiles: List<DesktopServerProfile> = emptyList(),
    val settings: DesktopSettings = DesktopSettings(),
)
