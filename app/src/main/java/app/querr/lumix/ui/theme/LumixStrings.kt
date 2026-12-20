package app.querr.lumix.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import app.querr.lumix.domain.model.AppLanguage

data class LumixStrings(
    val tabHome: String,
    val tabServers: String,
    val tabAdd: String,
    val tabSettings: String,
    val back: String,
    val next: String,
    val skip: String,
    val cancel: String,
    val close: String,
    val add: String,
    val startWorking: String,
    val connected: String,
    val connecting: String,
    val disconnected: String,
    val settingsTitle: String,
    val secAppearance: String,
    val secRouting: String,
    val secCore: String,
    val secPing: String,
    val secSubscriptions: String,
    val secLanguage: String,
    val secSystem: String,
    val secDiagnostics: String,
    val secAbout: String,
    val routingAllTraffic: String,
    val routingRu: String,
    val routingApps: String,
    val routingModeTitle: String,
    val regionPresetTitle: String,
    val splitTunneling: String,
    val catBasic: String,
    val catDynamic: String,
    val catColorful: String,
    val catAtmospheric: String,
    val socialAndSupport: String,
    val replayOnboarding: String,
    val replayOnboardingDesc: String,
    val updates: String,
    val onbLangTitle: String,
    val onbLangSub: String,
    val onbRegionTitle: String,
    val onbRegionSub: String,
    val onbThemeTitle: String,
    val onbThemeSub: String,
    val onbAddTitle: String,
    val onbAddSub: String,
    val onbPasteTitle: String,
    val onbPasteSub: String,
    val onbQrTitle: String,
    val onbQrSub: String,
    val onbAirShareTitle: String,
    val onbAirShareSub: String,
    val onbFeaturesTitle: String,
    val onbFeaturesSub: String,
    val onbDiagTitle: String,
    val onbDiagSub: String,
)

val LumixStringsRu = LumixStrings(
    tabHome = "Главная", tabServers = "Серверы", tabAdd = "Добавить", tabSettings = "Настройки",
    back = "Назад", next = "Далее", skip = "Пропустить", cancel = "Отмена", close = "Закрыть",
    add = "Добавить", startWorking = "Начать работу",
    connected = "Подключено", connecting = "Подключение…", disconnected = "Отключено",
    settingsTitle = "Настройки", secAppearance = "Оформление", secRouting = "Маршрутизация",
    secCore = "Ядро и сеть", secPing = "Пинг", secSubscriptions = "Подписки", secLanguage = "Язык",
    secSystem = "Система", secDiagnostics = "Диагностика", secAbout = "О Lumix",
    routingAllTraffic = "Весь трафик", routingRu = "Обход РФ", routingApps = "Приложения",
    routingModeTitle = "Режим маршрутизации", regionPresetTitle = "Регион / пресет правил",
    splitTunneling = "Раздельное туннелирование",
    catBasic = "Базовые", catDynamic = "Динамические (Monet)", catColorful = "Цветные", catAtmospheric = "Атмосферные",
    socialAndSupport = "Соцсети и поддержка автора",
    replayOnboarding = "Пройти первоначальную настройку заново",
    replayOnboardingDesc = "Запустить мастер настройки с первого шага",
    updates = "Обновления",
    onbLangTitle = "Выберите язык", onbLangSub = "Поддерживается автоматическое RTL-зеркалирование для арабского языка",
    onbRegionTitle = "Регион и маршрутизация", onbRegionSub = "Автоматически настроит правила обхода. Всегда можно изменить в Настройках",
    onbThemeTitle = "Тема оформления", onbThemeSub = "Нажмите на карточку — тема применится мгновенно",
    onbAddTitle = "Добавьте ключ или подписку", onbAddSub = "Lumix — клиент без собственных серверов. Добавьте подписку сейчас или пропустите шаг.",
    onbPasteTitle = "Вставить из буфера обмена", onbPasteSub = "Вставить ссылку или ввести вручную",
    onbQrTitle = "Добавить по QR-коду", onbQrSub = "Камера, фото или буфер",
    onbAirShareTitle = "Получить «По воздуху»", onbAirShareSub = "Принять подписку с устройства в локальной Wi-Fi сети",
    onbFeaturesTitle = "Полезные функции", onbFeaturesSub = "Настройте поведение приложения под себя",
    onbDiagTitle = "Анонимная диагностика", onbDiagSub = "Отправляет отчёт только при краше или баге — без ключей, ссылок и IP",
)

val LumixStringsEn = LumixStrings(
    tabHome = "Home", tabServers = "Servers", tabAdd = "Add", tabSettings = "Settings",
    back = "Back", next = "Next", skip = "Skip", cancel = "Cancel", close = "Close",
    add = "Add", startWorking = "Get Started",
    connected = "Connected", connecting = "Connecting…", disconnected = "Disconnected",
    settingsTitle = "Settings", secAppearance = "Appearance", secRouting = "Routing",
    secCore = "Core & Network", secPing = "Ping", secSubscriptions = "Subscriptions", secLanguage = "Language",
    secSystem = "System", secDiagnostics = "Diagnostics", secAbout = "About Lumix",
    routingAllTraffic = "All traffic", routingRu = "RU Bypass", routingApps = "Apps",
    routingModeTitle = "Routing mode", regionPresetTitle = "Region / rules preset",
    splitTunneling = "Split tunneling",
    catBasic = "Basic", catDynamic = "Dynamic (Monet)", catColorful = "Colorful", catAtmospheric = "Atmospheric",
    socialAndSupport = "Social & Support",
    replayOnboarding = "Run initial setup again",
    replayOnboardingDesc = "Restart the onboarding wizard from step 1",
    updates = "Updates",
    onbLangTitle = "Choose language", onbLangSub = "Automatic RTL layout mirroring is supported for Arabic",
    onbRegionTitle = "Region & Routing", onbRegionSub = "Applies matching bypass rules automatically. Change anytime in Settings",
    onbThemeTitle = "Theme", onbThemeSub = "Tap any card to preview the palette live",
    onbAddTitle = "Add key or subscription", onbAddSub = "Lumix is a VPN client with no built-in servers. Add your subscription now or skip.",
    onbPasteTitle = "Paste from clipboard", onbPasteSub = "Paste link or enter manually",
    onbQrTitle = "Add via QR code", onbQrSub = "Camera, photo, or clipboard",
    onbAirShareTitle = "Receive via AirShare", onbAirShareSub = "Receive subscription from a device on your local Wi-Fi",
    onbFeaturesTitle = "Useful features", onbFeaturesSub = "Configure app behavior to your liking",
    onbDiagTitle = "Anonymous diagnostics", onbDiagSub = "Sends reports only on crashes/bugs — no keys, links, or IPs",
)

val LumixStringsZh = LumixStrings(
    tabHome = "主页", tabServers = "服务器", tabAdd = "添加", tabSettings = "设置",
    back = "返回", next = "下一步", skip = "跳过", cancel = "取消", close = "关闭",
    add = "添加", startWorking = "开始使用",
    connected = "已连接", connecting = "连接中…", disconnected = "未连接",
    settingsTitle = "设置", secAppearance = "外观", secRouting = "路由",
    secCore = "核心与网络", secPing = "延迟测试", secSubscriptions = "订阅", secLanguage = "语言",
    secSystem = "系统", secDiagnostics = "诊断", secAbout = "关于 Lumix",
    routingAllTraffic = "全局流量", routingRu = "分流", routingApps = "按应用",
    routingModeTitle = "路由模式", regionPresetTitle = "地区 / 规则预设",
    splitTunneling = "分应用代理",
    catBasic = "基础", catDynamic = "动态 (Monet)", catColorful = "多彩", catAtmospheric = "氛围",
    socialAndSupport = "社区与支持作者",
    replayOnboarding = "重新运行初始向导",
    replayOnboardingDesc = "从第一步重新配置 Lumix",
    updates = "检查更新",
    onbLangTitle = "选择语言", onbLangSub = "支持阿拉伯语自动 RTL 镜像布局",
    onbRegionTitle = "地区与路由", onbRegionSub = "自动应用分流规则，随时可在设置中更改",
    onbThemeTitle = "外观主题", onbThemeSub = "点击任意卡片实时切换主题",
    onbAddTitle = "添加密钥或订阅", onbAddSub = "Lumix 仅是客户端，不提供自有服务器。立即导入或跳过此步骤。",
    onbPasteTitle = "从剪贴板粘贴", onbPasteSub = "粘贴链接或手动输入",
    onbQrTitle = "通过二维码添加", onbQrSub = "相机、相册或剪贴板",
    onbAirShareTitle = "通过「隔空传输」接收", onbAirShareSub = "从同一 Wi-Fi 下的设备接收订阅",
    onbFeaturesTitle = "实用功能", onbFeaturesSub = "根据习惯调整应用行为",
    onbDiagTitle = "匿名诊断", onbDiagSub = "仅在崩溃或异常时发送报告，不含密钥、链接与 IP",
)

val LumixStringsAr = LumixStrings(
    tabHome = "الرئيسية", tabServers = "الخوادم", tabAdd = "إضافة", tabSettings = "الإعدادات",
    back = "رجوع", next = "التالي", skip = "تخطي", cancel = "إلغاء", close = "إغلاق",
    add = "إضافة", startWorking = "ابدأ الآن",
    connected = "متصل", connecting = "جارٍ الاتصال…", disconnected = "غير متصل",
    settingsTitle = "الإعدادات", secAppearance = "المظهر", secRouting = "التوجيه",
    secCore = "النواة والشبكة", secPing = "البينغ", secSubscriptions = "الاشتراكات", secLanguage = "اللغة",
    secSystem = "النظام", secDiagnostics = "التشخيص", secAbout = "حول Lumix",
    routingAllTraffic = "كل الحركة", routingRu = "استثناء محلي", routingApps = "التطبيقات",
    routingModeTitle = "وضع التوجيه", regionPresetTitle = "المنطقة / قواعد التوجيه",
    splitTunneling = "النفق المقسم",
    catBasic = "أساسية", catDynamic = "ديناميكية (Monet)", catColorful = "ملونة", catAtmospheric = "أجواء",
    socialAndSupport = "التواصل ودعم المطور",
    replayOnboarding = "إعادة الإعداد الأولي",
    replayOnboardingDesc = "تشغيل معالج الإعداد من الخطوة الأولى",
    updates = "التحديثات",
    onbLangTitle = "اختر اللغة", onbLangSub = "يتم دعم اتجاه RTL تلقائياً للغة العربية",
    onbRegionTitle = "المنطقة والتوجيه", onbRegionSub = "تطبيق قواعد التوجيه تلقائياً، ويمكن تعديلها لاحقاً في الإعدادات",
    onbThemeTitle = "سمة المظهر", onbThemeSub = "اضغط على أي بطاقة لتطبيق السمة فوراً",
    onbAddTitle = "أضف مفتاحاً أو اشتراكاً", onbAddSub = "Lumix عميل VPN بدون خوادم خاصة. أضف اشتراكك الآن أو تخطَّ هذه الخطوة.",
    onbPasteTitle = "لصق من الحافظة", onbPasteSub = "لصق رابط أو إدخال يدوي",
    onbQrTitle = "إضافة عبر رمز QR", onbQrSub = "الكاميرا أو الصور أو الحافظة",
    onbAirShareTitle = "استقبال عبر الشبكة المحلية", onbAirShareSub = "استقبال اشتراك من جهاز على نفس شبكة Wi-Fi",
    onbFeaturesTitle = "ميزات مفيدة", onbFeaturesSub = "اضبط سلوك التطبيق حسب تفضيلك",
    onbDiagTitle = "التشخيص المجهول", onbDiagSub = "يرسل تقارير فقط عند الأعطال — بدون مفاتيح أو روابط أو IP",
)

fun lumixStringsFor(language: AppLanguage): LumixStrings = when (language) {
    AppLanguage.RU -> LumixStringsRu
    AppLanguage.EN -> LumixStringsEn
    AppLanguage.ZH -> LumixStringsZh
    AppLanguage.AR -> LumixStringsAr
}

val LocalLumixStrings = staticCompositionLocalOf { LumixStringsRu }

val LumixUiStrings: LumixStrings
    @Composable
    @ReadOnlyComposable
    get() = LocalLumixStrings.current

@Composable
@ReadOnlyComposable
fun lumixTr(ru: String, en: String, zh: String, ar: String): String = when (LocalLumixStrings.current) {
    LumixStringsEn -> en
    LumixStringsZh -> zh
    LumixStringsAr -> ar
    else -> ru
}
