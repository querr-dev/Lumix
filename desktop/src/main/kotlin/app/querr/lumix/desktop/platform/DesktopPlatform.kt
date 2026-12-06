package app.querr.lumix.desktop.platform

import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.net.URI
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission
import java.util.concurrent.TimeUnit
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

enum class DesktopOs {
    WINDOWS,
    LINUX,
}

/**
 * Isolated OS abstraction layer for Lumix Desktop (`Windows` and `Linux`).
 * Keeps all registry/WinAPI/PowerShell calls isolated on Windows while providing
 * native Arch/CachyOS + KDE Plasma (Wayland/X11) implementations on Linux.
 */
object DesktopPlatform {

    val os: DesktopOs = detectOs(System.getProperty("os.name").orEmpty())
    val isWindows: Boolean get() = os == DesktopOs.WINDOWS
    val isLinux: Boolean get() = os == DesktopOs.LINUX

    val osDisplayName: String get() = if (isLinux) "Linux" else "Windows"

    val osArchBadge: String
        get() {
            val arch = System.getProperty("os.arch").orEmpty().lowercase()
            val normArch = when {
                "aarch64" in arch || "arm64" in arch -> "arm64"
                "64" in arch -> "x64"
                else -> arch.ifBlank { "x64" }
            }
            return "$osDisplayName $normArch"
        }

    val platformResourceFolder: String get() = if (isLinux) "linux" else "windows"

    /**
     * Configuration directory (`state.json`, generated `sing-box-config.json` / `xray-config.json`):
     * - Windows: `%LOCALAPPDATA%\Querr\Lumix`
     * - Linux: `$XDG_CONFIG_HOME/lumix` (default `~/.config/lumix`)
     */
    val configDir: File
        get() = resolveConfigDir(os = os, env = System.getenv(), userHome = System.getProperty("user.home"))

    /**
     * Application data directory (`wallpapers/`, `core.log`, `updates/`, `bin/`, lock file):
     * - Windows: `%LOCALAPPDATA%\Querr\Lumix`
     * - Linux: `$XDG_DATA_HOME/lumix` (default `~/.local/share/lumix`)
     */
    val dataDir: File
        get() = resolveDataDir(os = os, env = System.getenv(), userHome = System.getProperty("user.home"))

    val storageDisplayPath: String
        get() = if (isLinux) "~/.config/lumix" else "%LOCALAPPDATA%\\Querr\\Lumix"

    val popularSplitTunnelApps: List<String>
        get() = if (isLinux) {
            listOf(
                "firefox",
                "chromium",
                "google-chrome",
                "brave",
                "vivaldi-bin",
                "zen-bin",
                "telegram-desktop",
                "discord",
                "vesktop",
                "steam",
                "spotify",
                "code",
                "qbittorrent",
            )
        } else {
            listOf(
                "chrome.exe",
                "msedge.exe",
                "firefox.exe",
                "opera.exe",
                "brave.exe",
                "yandex.exe",
                "telegram.exe",
                "discord.exe",
                "steam.exe",
                "spotify.exe",
                "code.exe",
                "qbittorrent.exe",
            )
        }

    internal fun detectOs(osName: String): DesktopOs {
        val lower = osName.lowercase()
        return if (lower.contains("linux") || lower.contains("nix") || lower.contains("nux")) {
            DesktopOs.LINUX
        } else {
            DesktopOs.WINDOWS
        }
    }

    internal fun resolveConfigDir(os: DesktopOs, env: Map<String, String>, userHome: String): File {
        return when (os) {
            DesktopOs.WINDOWS -> {
                val localAppData = env["LOCALAPPDATA"]?.takeIf { it.isNotBlank() } ?: userHome
                File(localAppData, "Querr${File.separator}Lumix")
            }
            DesktopOs.LINUX -> {
                val xdgConfig = env["XDG_CONFIG_HOME"]?.takeIf { it.isNotBlank() }
                if (xdgConfig != null) File(xdgConfig, "lumix") else File(userHome, ".config/lumix")
            }
        }
    }

    internal fun resolveDataDir(os: DesktopOs, env: Map<String, String>, userHome: String): File {
        return when (os) {
            DesktopOs.WINDOWS -> resolveConfigDir(os, env, userHome)
            DesktopOs.LINUX -> {
                val xdgData = env["XDG_DATA_HOME"]?.takeIf { it.isNotBlank() }
                if (xdgData != null) File(xdgData, "lumix") else File(userHome, ".local/share/lumix")
            }
        }
    }

    fun executableFileName(baseName: String, targetOs: DesktopOs = os): String {
        val stripped = baseName.removeSuffix(".exe")
        return if (targetOs == DesktopOs.WINDOWS) "$stripped.exe" else stripped
    }

    fun normalizeSplitProcessName(raw: String, targetOs: DesktopOs = os): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (targetOs == DesktopOs.WINDOWS) {
            val lower = trimmed.lowercase()
            if (!lower.endsWith(".exe")) "$lower.exe" else lower
        } else {
            // Linux process names are case-sensitive in /proc, usually lowercase binary names without .exe
            trimmed.substringAfterLast('/')
        }
    }

    fun ensureExecutable(file: File) {
        if (!isLinux || !file.exists()) return
        runCatching { file.setExecutable(true, false) }
        runCatching {
            val perms = setOf(
                PosixFilePermission.OWNER_READ,
                PosixFilePermission.OWNER_WRITE,
                PosixFilePermission.OWNER_EXECUTE,
                PosixFilePermission.GROUP_READ,
                PosixFilePermission.GROUP_EXECUTE,
                PosixFilePermission.OTHERS_READ,
                PosixFilePermission.OTHERS_EXECUTE,
            )
            Files.setPosixFilePermissions(file.toPath(), perms)
        }
    }

    fun findInSystemPath(binaryName: String): File? {
        val pathDirs = System.getenv("PATH")
            ?.split(File.pathSeparatorChar)
            ?.filter { it.isNotBlank() }
            .orEmpty()
        val extraLinuxDirs = if (isLinux) listOf("/usr/bin", "/usr/local/bin", "/bin") else emptyList()
        for (dir in (pathDirs + extraLinuxDirs).distinct()) {
            val candidate = File(dir, binaryName)
            if (candidate.exists() && candidate.isFile && (isWindows || candidate.canExecute())) {
                return candidate
            }
        }
        return null
    }

    fun commandExists(commandName: String): Boolean = findInSystemPath(commandName) != null

    fun isElevated(): Boolean = if (isLinux) {
        runCatching {
            val proc = ProcessBuilder("id", "-u").redirectErrorStream(true).start()
            val out = proc.inputStream.bufferedReader().readText().trim()
            proc.waitFor(3, TimeUnit.SECONDS)
            out == "0"
        }.getOrDefault(false)
    } else {
        runCatching {
            ProcessBuilder("cmd", "/c", "net session >nul 2>&1").start().waitFor() == 0
        }.getOrDefault(false)
    }

    /**
     * On Linux, `sing-box` can open `/dev/net/tun` and configure routes without running as root
     * if `cap_net_admin` is granted via `sudo setcap cap_net_admin,cap_net_bind_service=+ep /path/to/sing-box`.
     */
    fun hasTunCapability(singBoxBinary: File): Boolean {
        if (isElevated()) return true
        if (!isLinux) return false
        return runCatching {
            val getcap = findInSystemPath("getcap")?.absolutePath ?: "/usr/bin/getcap"
            if (!File(getcap).exists()) return@runCatching false
            val proc = ProcessBuilder(getcap, singBoxBinary.absolutePath).redirectErrorStream(true).start()
            val out = proc.inputStream.bufferedReader().readText().lowercase()
            proc.waitFor(3, TimeUnit.SECONDS)
            "cap_net_admin" in out
        }.getOrDefault(false)
    }

    fun isPidRunning(pid: Long): Boolean {
        if (pid <= 0L) return false
        if (isLinux) {
            if (File("/proc/$pid").exists()) return true
            return ProcessHandle.of(pid).map { it.isAlive }.orElse(false)
        }
        return runCatching {
            val proc = ProcessBuilder("tasklist", "/NH", "/FI", "PID eq $pid").redirectErrorStream(true).start()
            val out = proc.inputStream.bufferedReader().readText()
            proc.waitFor()
            out.contains(pid.toString())
        }.getOrDefault(false)
    }

    fun terminatePid(pid: Long, elevatedFallback: Boolean = false) {
        if (pid <= 0L) return
        if (isLinux) {
            runCatching {
                ProcessHandle.of(pid).ifPresent { ph ->
                    ph.descendants().forEach { child -> runCatching { child.destroy() } }
                    runCatching { ph.destroy() }
                }
            }
            runCatching { ProcessBuilder("kill", "-TERM", pid.toString()).redirectErrorStream(true).start().waitFor(1, TimeUnit.SECONDS) }
            val deadline = System.currentTimeMillis() + 600L
            while (System.currentTimeMillis() < deadline && isPidRunning(pid)) {
                Thread.sleep(50)
            }
            if (isPidRunning(pid)) {
                runCatching { ProcessBuilder("kill", "-KILL", pid.toString()).redirectErrorStream(true).start().waitFor(1, TimeUnit.SECONDS) }
                runCatching {
                    ProcessHandle.of(pid).ifPresent { ph ->
                        ph.descendants().forEach { child -> runCatching { child.destroyForcibly() } }
                        ph.destroyForcibly()
                    }
                }
            }
            if (elevatedFallback && isPidRunning(pid) && commandExists("pkexec")) {
                runCatching {
                    ProcessBuilder("pkexec", "kill", "-TERM", pid.toString()).redirectErrorStream(true).start().waitFor(5, TimeUnit.SECONDS)
                }
            }
        } else {
            runCatching {
                ProcessBuilder("taskkill", "/F", "/T", "/PID", pid.toString())
                    .redirectErrorStream(true).start().waitFor()
            }
        }
    }

    fun listRunningProcessNames(): List<String> = runCatching {
        if (isLinux) {
            val procDir = File("/proc")
            val names = mutableSetOf<String>()
            if (procDir.isDirectory) {
                procDir.listFiles()?.forEach { entry ->
                    if (entry.isDirectory && entry.name.all { it.isDigit() }) {
                        val commFile = File(entry, "comm")
                        val cmdlineFile = File(entry, "cmdline")
                        // Skip kernel threads (empty cmdline)
                        val hasCmdline = runCatching { cmdlineFile.exists() && cmdlineFile.length() > 0L }.getOrDefault(false)
                        if (hasCmdline) {
                            runCatching { commFile.readText(StandardCharsets.UTF_8).trim() }
                                .getOrNull()
                                ?.takeIf { it.isNotBlank() && !it.startsWith("kworker") }
                                ?.let { names.add(it) }
                        }
                    }
                }
            }
            if (names.isEmpty()) {
                ProcessHandle.allProcesses().toList()
                    .mapNotNull { ph -> ph.info().command().orElse(null)?.let { File(it).name } }
                    .filter { it.isNotBlank() }
                    .forEach { names.add(it) }
            }
            names.sorted()
        } else {
            ProcessHandle.allProcesses()
                .toList()
                .mapNotNull { ph -> ph.info().command().orElse(null)?.let { File(it).name } }
                .filter { it.endsWith(".exe", ignoreCase = true) }
                .map { it.lowercase() }
                .distinct()
                .sorted()
        }
    }.getOrDefault(emptyList())

    fun readMachineIdSeed(): String? = if (isLinux) {
        listOf("/etc/machine-id", "/var/lib/dbus/machine-id")
            .map(::File)
            .firstOrNull { it.exists() && it.isFile }
            ?.let { file -> runCatching { file.readText(StandardCharsets.UTF_8).trim() }.getOrNull() }
            ?.takeIf { it.isNotBlank() }
    } else {
        runCatching {
            val proc = ProcessBuilder(
                "reg", "query",
                "HKLM\\SOFTWARE\\Microsoft\\Cryptography",
                "/v", "MachineGuid",
            ).redirectErrorStream(true).start()
            val out = proc.inputStream.bufferedReader().readText()
            proc.waitFor()
            Regex("MachineGuid\\s+REG_SZ\\s+([\\w-]+)").find(out)?.groupValues?.get(1)
        }.getOrNull()
    }

    fun getHostDisplayName(): String = if (isLinux) {
        System.getenv("HOSTNAME")?.takeIf { it.isNotBlank() }
            ?: runCatching { File("/etc/hostname").readText(StandardCharsets.UTF_8).trim() }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: "Linux-PC"
    } else {
        System.getenv("COMPUTERNAME")?.takeIf { it.isNotBlank() } ?: "Windows-PC"
    }

    fun readSystemNetBytes(): Pair<Long, Long>? = if (isLinux) {
        runCatching {
            val content = File("/proc/net/dev").readText(StandardCharsets.UTF_8)
            parseLinuxProcNetDev(content)
        }.getOrNull()
    } else {
        runCatching {
            val proc = ProcessBuilder("netstat", "-e").redirectErrorStream(true).start()
            val text = proc.inputStream.bufferedReader().readText()
            proc.waitFor()
            val nums = text.lineSequence()
                .firstOrNull { it.contains("Bytes", ignoreCase = true) || it.contains("Байт", ignoreCase = true) }
                ?.let { line -> Regex("\\d+").findAll(line).map { it.value.toLong() }.toList() }
            if (nums != null && nums.size >= 2) nums[0] to nums[1] else null
        }.getOrNull()
    }

    internal fun parseLinuxProcNetDev(content: String): Pair<Long, Long>? {
        var totalRx = 0L
        var totalTx = 0L
        var matched = false
        content.lineSequence().drop(2).forEach { rawLine ->
            val colon = rawLine.indexOf(':')
            if (colon <= 0) return@forEach
            val iface = rawLine.substring(0, colon).trim()
            if (iface == "lo" || iface.startsWith("docker") || iface.startsWith("veth") || iface.startsWith("virbr")) {
                return@forEach
            }
            val cols = rawLine.substring(colon + 1).trim().split(Regex("\\s+"))
            if (cols.size >= 10) {
                val rx = cols[0].toLongOrNull() ?: return@forEach
                val tx = cols[8].toLongOrNull() ?: return@forEach
                totalRx += rx
                totalTx += tx
                matched = true
            }
        }
        return if (matched) totalRx to totalTx else null
    }

    /**
     * Configures OS system proxy:
     * - Windows: `HKCU\...\Internet Settings` + WinINet notification
     * - Linux (KDE Plasma 6/5): `kwriteconfig6`/`kwriteconfig5` (`kioslaverc`) + D-Bus KIO Scheduler reload
     * - Linux (GNOME fallback): `gsettings set org.gnome.system.proxy ...`
     */
    fun setSystemProxy(enabled: Boolean, port: Int): String {
        if (!isLinux) {
            setWindowsSystemProxy(enabled, port)
            return if (enabled) "Системный прокси Windows включён (127.0.0.1:$port)" else "Системный прокси Windows отключён"
        }

        val desktop = System.getenv("XDG_CURRENT_DESKTOP").orEmpty().lowercase()
        val appliedTargets = mutableListOf<String>()

        // 1. KDE Plasma 6 / 5 (`kioslaverc`)
        val kwrite = findInSystemPath("kwriteconfig6")?.absolutePath
            ?: findInSystemPath("kwriteconfig5")?.absolutePath
        if (kwrite != null && ("kde" in desktop || "plasma" in desktop || desktop.isBlank() || File(System.getProperty("user.home"), ".config/kioslaverc").exists())) {
            runCatching {
                val noProxy = "localhost,127.0.0.0/8,10.0.0.0/8,172.16.0.0/12,192.168.0.0/16,*.local"
                if (enabled) {
                    runQuiet(kwrite, "--file", "kioslaverc", "--group", "Proxy Settings", "--key", "ProxyType", "1")
                    runQuiet(kwrite, "--file", "kioslaverc", "--group", "Proxy Settings", "--key", "httpProxy", "http://127.0.0.1:$port")
                    runQuiet(kwrite, "--file", "kioslaverc", "--group", "Proxy Settings", "--key", "httpsProxy", "http://127.0.0.1:$port")
                    runQuiet(kwrite, "--file", "kioslaverc", "--group", "Proxy Settings", "--key", "ftpProxy", "http://127.0.0.1:$port")
                    runQuiet(kwrite, "--file", "kioslaverc", "--group", "Proxy Settings", "--key", "socksProxy", "socks://127.0.0.1:$port")
                    runQuiet(kwrite, "--file", "kioslaverc", "--group", "Proxy Settings", "--key", "NoProxyFor", noProxy)
                    runQuiet(kwrite, "--file", "kioslaverc", "--group", "Proxy Settings", "--key", "ReversedException", "false")
                } else {
                    runQuiet(kwrite, "--file", "kioslaverc", "--group", "Proxy Settings", "--key", "ProxyType", "0")
                }
                val qdbus = findInSystemPath("qdbus6")?.absolutePath
                    ?: findInSystemPath("qdbus")?.absolutePath
                    ?: findInSystemPath("dbus-send")?.absolutePath
                if (qdbus != null) {
                    if (qdbus.endsWith("dbus-send")) {
                        runQuiet(qdbus, "--type=signal", "/KIO/Scheduler", "org.kde.KIO.Scheduler.reparseSlaveConfiguration", "string:")
                    } else {
                        runQuiet(qdbus, "org.kde.KIO.Scheduler", "/KIO/Scheduler", "org.kde.KIO.Scheduler.reparseSlaveConfiguration", "")
                    }
                }
                appliedTargets += "KDE Plasma"
            }
        }

        // 2. GNOME / GTK / Chromium fallback via gsettings
        val gsettings = findInSystemPath("gsettings")?.absolutePath
        if (gsettings != null && ("gnome" in desktop || "cinnamon" in desktop || "xfce" in desktop || appliedTargets.isEmpty())) {
            runCatching {
                if (enabled) {
                    runQuiet(gsettings, "set", "org.gnome.system.proxy", "mode", "manual")
                    runQuiet(gsettings, "set", "org.gnome.system.proxy.http", "host", "127.0.0.1")
                    runQuiet(gsettings, "set", "org.gnome.system.proxy.http", "port", port.toString())
                    runQuiet(gsettings, "set", "org.gnome.system.proxy.https", "host", "127.0.0.1")
                    runQuiet(gsettings, "set", "org.gnome.system.proxy.https", "port", port.toString())
                    runQuiet(gsettings, "set", "org.gnome.system.proxy.socks", "host", "127.0.0.1")
                    runQuiet(gsettings, "set", "org.gnome.system.proxy.socks", "port", port.toString())
                } else {
                    runQuiet(gsettings, "set", "org.gnome.system.proxy", "mode", "none")
                }
                appliedTargets += "GSettings"
            }
        }

        val targetLabel = if (appliedTargets.isNotEmpty()) appliedTargets.joinToString(" + ") else "Linux"
        return if (enabled) {
            "Системный прокси $targetLabel включён (127.0.0.1:$port)"
        } else {
            "Системный прокси $targetLabel отключён"
        }
    }

    private fun setWindowsSystemProxy(enabled: Boolean, port: Int) {
        val regPath = "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Internet Settings"
        runCatching {
            if (enabled) {
                ProcessBuilder("reg", "add", regPath, "/v", "ProxyEnable", "/t", "REG_DWORD", "/d", "1", "/f").start().waitFor()
                ProcessBuilder("reg", "add", regPath, "/v", "ProxyServer", "/t", "REG_SZ", "/d", "127.0.0.1:$port", "/f").start().waitFor()
                ProcessBuilder(
                    "reg", "add", regPath, "/v", "ProxyOverride", "/t", "REG_SZ",
                    "/d", "localhost;127.*;10.*;172.16.*;192.168.*;*.local;<local>", "/f",
                ).start().waitFor()
            } else {
                ProcessBuilder("reg", "add", regPath, "/v", "ProxyEnable", "/t", "REG_DWORD", "/d", "0", "/f").start().waitFor()
            }
            val ps = """
                Add-Type -TypeDefinition 'using System; using System.Runtime.InteropServices; public class WinInet { [DllImport("wininet.dll", SetLastError=true)] public static extern bool InternetSetOption(IntPtr hInternet, int dwOption, IntPtr lpBuffer, int dwBufferLength); }'
                [WinInet]::InternetSetOption([IntPtr]::Zero, 39, [IntPtr]::Zero, 0) | Out-Null
                [WinInet]::InternetSetOption([IntPtr]::Zero, 37, [IntPtr]::Zero, 0) | Out-Null
            """.trimIndent()
            ProcessBuilder("powershell", "-NoProfile", "-WindowStyle", "Hidden", "-Command", ps).start().waitFor()
        }
    }

    fun isSystemDarkMode(): Boolean = if (isLinux) {
        readLinuxDarkMode()
    } else {
        runCatching {
            val proc = ProcessBuilder(
                "reg", "query",
                "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                "/v", "AppsUseLightTheme",
            ).redirectErrorStream(true).start()
            val out = proc.inputStream.bufferedReader().readText()
            proc.waitFor()
            !out.contains("0x1")
        }.getOrDefault(true)
    }

    fun readSystemAccentColor(defaultSeed: Long): Long = if (isLinux) {
        readLinuxAccentColor(defaultSeed)
    } else {
        runCatching {
            val proc = ProcessBuilder(
                "reg", "query",
                "HKCU\\Software\\Microsoft\\Windows\\DWM",
                "/v", "AccentColor",
            ).redirectErrorStream(true).start()
            val out = proc.inputStream.bufferedReader().readText()
            proc.waitFor()
            val hex = Regex("0x([0-9a-fA-F]{6,8})").find(out)?.groupValues?.get(1) ?: return@runCatching defaultSeed
            val abgr = hex.toLong(16)
            val r = (abgr and 0xFF)
            val g = ((abgr shr 8) and 0xFF)
            val b = ((abgr shr 16) and 0xFF)
            (0xFFL shl 24) or (r shl 16) or (g shl 8) or b
        }.getOrDefault(defaultSeed)
    }

    private fun readLinuxDarkMode(): Boolean {
        // 1. KDE Plasma `~/.config/kdeglobals`
        val kdeGlobals = File(System.getProperty("user.home"), ".config/kdeglobals")
        if (kdeGlobals.exists()) {
            runCatching { parseKdeDarkMode(kdeGlobals.readText(StandardCharsets.UTF_8)) }.getOrNull()?.let { return it }
        }
        // 2. XDG Desktop Portal (`org.freedesktop.appearance color-scheme`: 1 = prefer dark, 2 = prefer light)
        findInSystemPath("gdbus")?.let { gdbus ->
            runCatching {
                val proc = ProcessBuilder(
                    gdbus.absolutePath, "call", "--session",
                    "--dest", "org.freedesktop.portal.Desktop",
                    "--object-path", "/org/freedesktop/portal/desktop",
                    "--method", "org.freedesktop.portal.Settings.Read",
                    "org.freedesktop.appearance", "color-scheme",
                ).redirectErrorStream(true).start()
                val out = proc.inputStream.bufferedReader().readText()
                proc.waitFor(2, TimeUnit.SECONDS)
                if ("uint32 2" in out) return false
                if ("uint32 1" in out) return true
            }
        }
        return true
    }

    private fun readLinuxAccentColor(defaultSeed: Long): Long {
        val kdeGlobals = File(System.getProperty("user.home"), ".config/kdeglobals")
        if (kdeGlobals.exists()) {
            runCatching { parseKdeAccentColor(kdeGlobals.readText(StandardCharsets.UTF_8)) }.getOrNull()?.let { return it }
        }
        return defaultSeed
    }

    internal fun parseKdeDarkMode(kdeGlobalsContent: String): Boolean? {
        var currentSection = ""
        var bgNormal: String? = null
        var colorSchemeName: String? = null
        kdeGlobalsContent.lineSequence().forEach { raw ->
            val line = raw.trim()
            if (line.startsWith("[") && line.endsWith("]")) {
                currentSection = line.substring(1, line.length - 1).trim()
            } else if (line.contains("=")) {
                val key = line.substringBefore("=").trim()
                val value = line.substringAfter("=").trim()
                if (currentSection.equals("General", ignoreCase = true) && key.equals("ColorScheme", ignoreCase = true)) {
                    colorSchemeName = value
                } else if (currentSection.equals("Colors:Window", ignoreCase = true) && key.equals("BackgroundNormal", ignoreCase = true)) {
                    bgNormal = value
                }
            }
        }
        bgNormal?.let { rgbStr ->
            val parts = rgbStr.split(",").mapNotNull { it.trim().toIntOrNull() }
            if (parts.size >= 3) {
                val luma = 0.299 * parts[0] + 0.587 * parts[1] + 0.114 * parts[2]
                return luma < 128.0
            }
        }
        colorSchemeName?.let { name ->
            val lower = name.lowercase()
            if ("dark" in lower || "night" in lower || "dracula" in lower || "nord" in lower) return true
            if ("light" in lower || "day" in lower) return false
        }
        return null
    }

    internal fun parseKdeAccentColor(kdeGlobalsContent: String): Long? {
        var currentSection = ""
        var explicitAccent: String? = null
        var selectionBg: String? = null
        kdeGlobalsContent.lineSequence().forEach { raw ->
            val line = raw.trim()
            if (line.startsWith("[") && line.endsWith("]")) {
                currentSection = line.substring(1, line.length - 1).trim()
            } else if (line.contains("=")) {
                val key = line.substringBefore("=").trim()
                val value = line.substringAfter("=").trim()
                if (currentSection.equals("General", ignoreCase = true) && key.equals("AccentColor", ignoreCase = true)) {
                    explicitAccent = value
                } else if (currentSection.equals("Colors:Selection", ignoreCase = true) && key.equals("BackgroundNormal", ignoreCase = true)) {
                    selectionBg = value
                }
            }
        }
        val chosen = explicitAccent?.takeIf { it.isNotBlank() } ?: selectionBg ?: return null
        val parts = chosen.split(",").mapNotNull { it.trim().toIntOrNull() }
        if (parts.size < 3) return null
        val r = parts[0].coerceIn(0, 255).toLong()
        val g = parts[1].coerceIn(0, 255).toLong()
        val b = parts[2].coerceIn(0, 255).toLong()
        return (0xFFL shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun openExternalUrl(url: String) {
        if (isLinux) {
            val opened = runCatching {
                val xdgOpen = findInSystemPath("xdg-open")?.absolutePath ?: "xdg-open"
                ProcessBuilder(xdgOpen, url).start()
                true
            }.getOrDefault(false)
            if (opened) return
        }
        runCatching {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI(url))
                return
            }
        }
        if (isWindows) {
            runCatching { ProcessBuilder("cmd", "/c", "start", "", url).start() }
        }
    }

    /**
     * Native file chooser:
     * - Windows: AWT `FileDialog` (native Win32 dialog)
     * - Linux: `kdialog` (native KDE Plasma portal dialog, works on Wayland & X11)
     *   -> fallback `zenity` -> fallback Swing `JFileChooser`
     */
    fun pickFile(
        title: String,
        saveMode: Boolean = false,
        defaultFile: String? = null,
        imageFilter: Boolean = false,
    ): File? {
        if (!isLinux) {
            val dialog = FileDialog(null as Frame?, title, if (saveMode) FileDialog.SAVE else FileDialog.LOAD)
            if (defaultFile != null) {
                dialog.file = defaultFile
            } else if (imageFilter && !saveMode) {
                dialog.file = "*.png;*.jpg;*.jpeg;*.webp;*.bmp;*.gif"
            }
            dialog.isVisible = true
            val dir = dialog.directory
            val file = dialog.file
            return if (dir != null && file != null) File(dir, file) else null
        }

        val startPath = if (defaultFile != null) {
            File(System.getProperty("user.home"), defaultFile).absolutePath
        } else {
            System.getProperty("user.home")
        }

        // 1. KDE Plasma native kdialog
        findInSystemPath("kdialog")?.let { kdialog ->
            val filter = when {
                imageFilter -> "Images (*.png *.jpg *.jpeg *.webp *.bmp *.gif)"
                defaultFile?.endsWith(".json", ignoreCase = true) == true -> "Lumix Theme (*.json)"
                else -> "All Files (*)"
            }
            val cmd = if (saveMode) {
                listOf(kdialog.absolutePath, "--title", title, "--getsavefilename", startPath, filter)
            } else {
                listOf(kdialog.absolutePath, "--title", title, "--getopenfilename", startPath, filter)
            }
            val result = runCatching {
                val proc = ProcessBuilder(cmd).redirectErrorStream(false).start()
                val out = proc.inputStream.bufferedReader(StandardCharsets.UTF_8).readText().trim()
                if (proc.waitFor() == 0 && out.isNotBlank()) File(out) else null
            }.getOrNull()
            return result
        }

        // 2. Zenity fallback
        findInSystemPath("zenity")?.let { zenity ->
            val cmd = buildList {
                add(zenity.absolutePath)
                add("--file-selection")
                add("--title=$title")
                if (saveMode) {
                    add("--save")
                    add("--confirm-overwrite")
                }
                add("--filename=$startPath")
                if (imageFilter && !saveMode) {
                    add("--file-filter=Images | *.png *.jpg *.jpeg *.webp *.bmp *.gif")
                }
            }
            val result = runCatching {
                val proc = ProcessBuilder(cmd).redirectErrorStream(false).start()
                val out = proc.inputStream.bufferedReader(StandardCharsets.UTF_8).readText().trim()
                if (proc.waitFor() == 0 && out.isNotBlank()) File(out) else null
            }.getOrNull()
            return result
        }

        // 3. Pure JVM Swing fallback
        val chooser = JFileChooser(System.getProperty("user.home")).apply {
            dialogTitle = title
            if (defaultFile != null) selectedFile = File(System.getProperty("user.home"), defaultFile)
            if (imageFilter && !saveMode) {
                fileFilter = FileNameExtensionFilter("Images (PNG, JPG, WebP, BMP, GIF)", "png", "jpg", "jpeg", "webp", "bmp", "gif")
            }
        }
        val status = if (saveMode) chooser.showSaveDialog(null) else chooser.showOpenDialog(null)
        return if (status == JFileChooser.APPROVE_OPTION) chooser.selectedFile else null
    }

    private fun runQuiet(vararg cmd: String) {
        runCatching {
            ProcessBuilder(*cmd).redirectErrorStream(true).start().waitFor(3, TimeUnit.SECONDS)
        }
    }
}
