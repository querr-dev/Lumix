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
    MACOS,
}

/**
 * Isolated OS abstraction layer for Lumix Desktop (`Windows`, `Linux`, and `macOS`).
 * Keeps all registry/WinAPI/PowerShell calls isolated on Windows while providing
 * native Linux (Arch/CachyOS + KDE Plasma) and macOS (networksetup/osascript/Cocoa) implementations.
 */
object DesktopPlatform {

    val os: DesktopOs = detectOs(System.getProperty("os.name").orEmpty())
    val isWindows: Boolean get() = os == DesktopOs.WINDOWS
    val isLinux: Boolean get() = os == DesktopOs.LINUX
    val isMacOs: Boolean get() = os == DesktopOs.MACOS

    val osDisplayName: String
        get() = when (os) {
            DesktopOs.WINDOWS -> "Windows"
            DesktopOs.LINUX -> "Linux"
            DesktopOs.MACOS -> "macOS"
        }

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

    val platformResourceFolder: String
        get() = when (os) {
            DesktopOs.WINDOWS -> "windows"
            DesktopOs.LINUX -> "linux"
            DesktopOs.MACOS -> "macos"
        }

    /**
     * Configuration directory (`state.json`, generated `sing-box-config.json` / `xray-config.json`):
     * - Windows: `%LOCALAPPDATA%\Querr\Lumix`
     * - Linux: `$XDG_CONFIG_HOME/lumix` (default `~/.config/lumix`)
     * - macOS: `~/Library/Application Support/Lumix`
     */
    val configDir: File
        get() = resolveConfigDir(os = os, env = System.getenv(), userHome = System.getProperty("user.home"))

    /**
     * Application data directory (`wallpapers/`, `core.log`, `updates/`, `bin/`, lock file):
     * - Windows: `%LOCALAPPDATA%\Querr\Lumix`
     * - Linux: `$XDG_DATA_HOME/lumix` (default `~/.local/share/lumix`)
     * - macOS: `~/Library/Application Support/Lumix`
     */
    val dataDir: File
        get() = resolveDataDir(os = os, env = System.getenv(), userHome = System.getProperty("user.home"))

    val storageDisplayPath: String
        get() = when (os) {
            DesktopOs.WINDOWS -> "%LOCALAPPDATA%\\Querr\\Lumix"
            DesktopOs.LINUX -> "~/.config/lumix"
            DesktopOs.MACOS -> "~/Library/Application Support/Lumix"
        }

    val popularSplitTunnelApps: List<String>
        get() = when (os) {
            DesktopOs.MACOS -> listOf(
                "Safari",
                "Google Chrome",
                "Firefox",
                "Arc",
                "Brave Browser",
                "Telegram",
                "Discord",
                "Steam",
                "Spotify",
                "Code",
                "qBittorrent",
            )
            DesktopOs.LINUX -> listOf(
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
            DesktopOs.WINDOWS -> listOf(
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
        return when {
            lower.contains("mac") || lower.contains("darwin") -> DesktopOs.MACOS
            lower.contains("linux") || lower.contains("nix") || lower.contains("nux") -> DesktopOs.LINUX
            else -> DesktopOs.WINDOWS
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
            DesktopOs.MACOS -> {
                File(userHome, "Library/Application Support/Lumix")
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
            DesktopOs.MACOS -> resolveConfigDir(os, env, userHome)
        }
    }

    fun executableFileName(baseName: String, targetOs: DesktopOs = os): String {
        val stripped = baseName.removeSuffix(".exe")
        return if (targetOs == DesktopOs.WINDOWS) "$stripped.exe" else stripped
    }

    fun normalizeSplitProcessName(raw: String, targetOs: DesktopOs = os): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return when (targetOs) {
            DesktopOs.WINDOWS -> {
                val lower = trimmed.lowercase()
                if (!lower.endsWith(".exe")) "$lower.exe" else lower
            }
            DesktopOs.MACOS -> {
                trimmed.substringAfterLast('/').removeSuffix(".app")
            }
            DesktopOs.LINUX -> {
                // Linux process names are case-sensitive in /proc, usually lowercase binary names without .exe
                trimmed.substringAfterLast('/')
            }
        }
    }

    fun ensureExecutable(file: File) {
        if (isWindows || !file.exists()) return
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
        val extraUnixDirs = when (os) {
            DesktopOs.LINUX -> listOf("/usr/bin", "/usr/local/bin", "/bin")
            DesktopOs.MACOS -> listOf("/opt/homebrew/bin", "/usr/local/bin", "/usr/bin", "/bin", "/usr/sbin", "/sbin")
            DesktopOs.WINDOWS -> emptyList()
        }
        for (dir in (pathDirs + extraUnixDirs).distinct()) {
            val candidate = File(dir, binaryName)
            if (candidate.exists() && candidate.isFile && (isWindows || candidate.canExecute())) {
                return candidate
            }
        }
        return null
    }

    fun commandExists(commandName: String): Boolean = findInSystemPath(commandName) != null

    fun isElevated(): Boolean = if (isLinux || isMacOs) {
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

    const val MACOS_TUN_HELPER_PATH = "/usr/local/libexec/lumix-tun-helper"
    private const val MACOS_SUDOERS_PATH = "/etc/sudoers.d/lumix-tun"

    /**
     * Checks whether the passwordless root helper (`/usr/local/libexec/lumix-tun-helper`)
     * is installed and authorized via `/etc/sudoers.d/lumix-tun`.
     */
    fun hasMacOsTunHelper(): Boolean {
        if (!isMacOs) return false
        val helper = File(MACOS_TUN_HELPER_PATH)
        if (!helper.exists() || !helper.canExecute()) return false
        return runCatching {
            val proc = ProcessBuilder("/usr/bin/sudo", "-n", MACOS_TUN_HELPER_PATH, "status")
                .redirectErrorStream(true)
                .start()
            val out = proc.inputStream.bufferedReader(StandardCharsets.UTF_8).readText().trim()
            proc.waitFor(3, TimeUnit.SECONDS) && proc.exitValue() == 0 && out == "ok"
        }.getOrDefault(false)
    }

    /**
     * One-time privileged installation of `/usr/local/libexec/lumix-tun-helper` and `/etc/sudoers.d/lumix-tun`
     * so future TUN connect/disconnect operations require zero password prompts.
     */
    fun installMacOsTunHelper(tempDir: File): Result<Unit> = runCatching {
        if (!isMacOs) return@runCatching
        if (hasMacOsTunHelper()) return@runCatching
        val userName = System.getProperty("user.name")?.trim().orEmpty()
        require(userName.matches(Regex("^[a-zA-Z0-9._-]+$"))) {
            "Некорректное имя пользователя macOS для настройки sudoers"
        }

        tempDir.mkdirs()
        val tmpHelper = File(tempDir, "lumix-tun-helper.sh")
        val tmpSudoers = File(tempDir, "lumix-tun.sudoers")

        val helperScript = """
            #!/bin/sh
            set -eu
            cmd="${'$'}{1:-}"
            case "${'$'}cmd" in
              status)
                echo "ok"
                exit 0
                ;;
              start)
                bin="${'$'}2"
                asset_dir="${'$'}3"
                app_data="${'$'}4"
                cfg="${'$'}5"
                pid_file="${'$'}6"
                log_file="${'$'}7"
                case "${'$'}(basename "${'$'}bin")" in
                  sing-box) ;;
                  *) echo "Refusing non-sing-box binary" >&2; exit 1 ;;
                esac
                cd "${'$'}asset_dir"
                trap '' HUP
                "${'$'}bin" --disable-color run -D "${'$'}app_data" -c "${'$'}cfg" >> "${'$'}log_file" 2>&1 </dev/null &
                child_pid=${'$'}!
                echo "${'$'}child_pid" > "${'$'}pid_file"
                chmod 666 "${'$'}pid_file" "${'$'}log_file" 2>/dev/null || true
                ;;
              stop)
                pid="${'$'}2"
                case "${'$'}pid" in
                  ''|*[!0-9]*) exit 1 ;;
                esac
                comm="${'$'}(ps -p "${'$'}pid" -o comm= 2>/dev/null || true)"
                case "${'$'}(basename "${'$'}comm")" in
                  sing-box)
                    kill -TERM "${'$'}pid" 2>/dev/null || true
                    i=0
                    while [ "${'$'}i" -lt 15 ] && kill -0 "${'$'}pid" 2>/dev/null; do
                      sleep 0.1
                      i=${'$'}((i + 1))
                    done
                    if kill -0 "${'$'}pid" 2>/dev/null; then
                      kill -KILL "${'$'}pid" 2>/dev/null || true
                    fi
                    ;;
                esac
                ;;
              *)
                exit 1
                ;;
            esac
        """.trimIndent() + "\n"

        val sudoersContent = "$userName ALL=(root) NOPASSWD: $MACOS_TUN_HELPER_PATH\n"
        tmpHelper.writeText(helperScript, StandardCharsets.UTF_8)
        tmpSudoers.writeText(sudoersContent, StandardCharsets.UTF_8)

        fun sq(v: String) = "'${v.replace("'", "'\"'\"'")}'"
        val shellCmd = buildString {
            append("mkdir -p /usr/local/libexec /etc/sudoers.d && ")
            append("cp -f ").append(sq(tmpHelper.absolutePath)).append(" ").append(sq(MACOS_TUN_HELPER_PATH)).append(" && ")
            append("chown root:wheel ").append(sq(MACOS_TUN_HELPER_PATH)).append(" && ")
            append("chmod 755 ").append(sq(MACOS_TUN_HELPER_PATH)).append(" && ")
            append("cp -f ").append(sq(tmpSudoers.absolutePath)).append(" ").append(sq(MACOS_SUDOERS_PATH)).append(" && ")
            append("chown root:wheel ").append(sq(MACOS_SUDOERS_PATH)).append(" && ")
            append("chmod 440 ").append(sq(MACOS_SUDOERS_PATH)).append(" && ")
            append("(/usr/sbin/visudo -cf ").append(sq(MACOS_SUDOERS_PATH))
            append(" || (rm -f ").append(sq(MACOS_SUDOERS_PATH)).append("; exit 1))")
        }
        val escaped = shellCmd.replace("\\", "\\\\").replace("\"", "\\\"")
        val appleScript = "do shell script \"$escaped\" with administrator privileges"
        try {
            val proc = ProcessBuilder("osascript", "-e", appleScript)
                .redirectErrorStream(true)
                .start()
            val out = proc.inputStream.bufferedReader(StandardCharsets.UTF_8).readText()
            if (proc.waitFor() != 0) {
                error(out.trim().ifBlank { "Установка помощника TUN отменена" })
            }
        } finally {
            runCatching { tmpHelper.delete() }
            runCatching { tmpSudoers.delete() }
        }
        check(hasMacOsTunHelper()) { "Помощник TUN установлен, но sudo -n не подтвердил доступ" }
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
        if (isMacOs) {
            if (ProcessHandle.of(pid).map { it.isAlive }.orElse(false)) return true
            return runCatching {
                val proc = ProcessBuilder("ps", "-p", pid.toString(), "-o", "pid=")
                    .redirectErrorStream(true)
                    .start()
                val out = proc.inputStream.bufferedReader().readText().trim()
                proc.waitFor(2, TimeUnit.SECONDS)
                out == pid.toString()
            }.getOrDefault(false)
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
        if (isLinux || isMacOs) {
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
            if (elevatedFallback && isPidRunning(pid)) {
                if (isLinux && commandExists("pkexec")) {
                    runCatching {
                        ProcessBuilder("pkexec", "kill", "-TERM", pid.toString()).redirectErrorStream(true).start().waitFor(5, TimeUnit.SECONDS)
                    }
                } else if (isMacOs) {
                    if (hasMacOsTunHelper()) {
                        runCatching {
                            ProcessBuilder("/usr/bin/sudo", "-n", MACOS_TUN_HELPER_PATH, "stop", pid.toString())
                                .redirectErrorStream(true)
                                .start()
                                .waitFor(5, TimeUnit.SECONDS)
                        }
                    }
                    if (isPidRunning(pid)) {
                        runCatching {
                            ProcessBuilder(
                                "osascript", "-e",
                                "do shell script \"kill -TERM $pid 2>/dev/null || true; sleep 0.3; kill -KILL $pid 2>/dev/null || true\" with administrator privileges",
                            ).redirectErrorStream(true).start().waitFor(15, TimeUnit.SECONDS)
                        }
                    }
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
        when (os) {
            DesktopOs.MACOS -> {
                val names = mutableSetOf<String>()
                runCatching {
                    val proc = ProcessBuilder("ps", "-axo", "comm=").redirectErrorStream(true).start()
                    val text = proc.inputStream.bufferedReader(StandardCharsets.UTF_8).readText()
                    proc.waitFor(3, TimeUnit.SECONDS)
                    text.lineSequence().forEach { raw ->
                        val line = raw.trim()
                        if (line.isBlank()) return@forEach
                        val name = File(line).name.trim()
                        if (name.isNotBlank() && !name.startsWith("-") && !name.startsWith("(")) {
                            names.add(name)
                        }
                    }
                }
                if (names.isEmpty()) {
                    ProcessHandle.allProcesses().toList()
                        .mapNotNull { ph -> ph.info().command().orElse(null)?.let { File(it).name } }
                        .filter { it.isNotBlank() }
                        .forEach { names.add(it) }
                }
                names.sortedWith(String.CASE_INSENSITIVE_ORDER)
            }
            DesktopOs.LINUX -> {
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
            }
            DesktopOs.WINDOWS -> {
                ProcessHandle.allProcesses()
                    .toList()
                    .mapNotNull { ph -> ph.info().command().orElse(null)?.let { File(it).name } }
                    .filter { it.endsWith(".exe", ignoreCase = true) }
                    .map { it.lowercase() }
                    .distinct()
                    .sorted()
            }
        }
    }.getOrDefault(emptyList())

    fun readMachineIdSeed(): String? = when (os) {
        DesktopOs.MACOS -> runCatching {
            val proc = ProcessBuilder("ioreg", "-rd1", "-c", "IOPlatformExpertDevice")
                .redirectErrorStream(true)
                .start()
            val out = proc.inputStream.bufferedReader(StandardCharsets.UTF_8).readText()
            proc.waitFor(3, TimeUnit.SECONDS)
            Regex("\"IOPlatformUUID\"\\s*=\\s*\"([^\"]+)\"").find(out)?.groupValues?.get(1)
        }.getOrNull()
        DesktopOs.LINUX -> listOf("/etc/machine-id", "/var/lib/dbus/machine-id")
            .map(::File)
            .firstOrNull { it.exists() && it.isFile }
            ?.let { file -> runCatching { file.readText(StandardCharsets.UTF_8).trim() }.getOrNull() }
            ?.takeIf { it.isNotBlank() }
        DesktopOs.WINDOWS -> runCatching {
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

    fun getHostDisplayName(): String = when (os) {
        DesktopOs.MACOS -> runCatching {
            val proc = ProcessBuilder("scutil", "--get", "LocalHostName").redirectErrorStream(true).start()
            val out = proc.inputStream.bufferedReader(StandardCharsets.UTF_8).readText().trim()
            proc.waitFor(2, TimeUnit.SECONDS)
            sanitizeHttpHeaderValue(out)
        }.getOrNull()
            ?: runCatching {
                val proc = ProcessBuilder("scutil", "--get", "ComputerName").redirectErrorStream(true).start()
                val out = proc.inputStream.bufferedReader(StandardCharsets.UTF_8).readText().trim()
                proc.waitFor(2, TimeUnit.SECONDS)
                sanitizeHttpHeaderValue(out)
            }.getOrNull()
            ?: System.getenv("HOSTNAME")?.let(::sanitizeHttpHeaderValue)
            ?: "Mac"
        DesktopOs.LINUX -> System.getenv("HOSTNAME")?.let(::sanitizeHttpHeaderValue)
            ?: runCatching { File("/etc/hostname").readText(StandardCharsets.UTF_8).trim() }.getOrNull()?.let(::sanitizeHttpHeaderValue)
            ?: "Linux-PC"
        DesktopOs.WINDOWS -> System.getenv("COMPUTERNAME")?.let(::sanitizeHttpHeaderValue) ?: "Windows-PC"
    }

    /**
     * OkHttp requires HTTP header values to contain only printable ASCII (`0x20..0x7E`).
     * macOS ComputerName frequently contains NBSP (`\u00A0`), em-dash (`—`), or Cyrillic characters.
     */
    internal fun sanitizeHttpHeaderValue(raw: String): String? {
        val normalized = raw
            .replace('\u00A0', ' ')
            .replace('\u2014', '-')
            .replace('\u2013', '-')
            .replace('\u2019', '\'')
            .replace('\u2018', '\'')
            .filter { it.code in 0x20..0x7E }
            .replace(Regex("\\s+"), " ")
            .trim()
        return normalized.takeIf { it.isNotBlank() }
    }

    fun readSystemNetBytes(): Pair<Long, Long>? = when (os) {
        DesktopOs.MACOS -> runCatching {
            val proc = ProcessBuilder("netstat", "-ibn").redirectErrorStream(true).start()
            val content = proc.inputStream.bufferedReader(StandardCharsets.UTF_8).readText()
            proc.waitFor(3, TimeUnit.SECONDS)
            parseMacOsNetstatIbn(content)
        }.getOrNull()
        DesktopOs.LINUX -> runCatching {
            val content = File("/proc/net/dev").readText(StandardCharsets.UTF_8)
            parseLinuxProcNetDev(content)
        }.getOrNull()
        DesktopOs.WINDOWS -> runCatching {
            val proc = ProcessBuilder("netstat", "-e").redirectErrorStream(true).start()
            val text = proc.inputStream.bufferedReader().readText()
            proc.waitFor()
            val nums = text.lineSequence()
                .firstOrNull { it.contains("Bytes", ignoreCase = true) || it.contains("Байт", ignoreCase = true) }
                ?.let { line -> Regex("\\d+").findAll(line).map { it.value.toLong() }.toList() }
            if (nums != null && nums.size >= 2) nums[0] to nums[1] else null
        }.getOrNull()
    }

    internal fun parseMacOsNetstatIbn(content: String): Pair<Long, Long>? {
        var totalRx = 0L
        var totalTx = 0L
        var matched = false
        content.lineSequence().drop(1).forEach { rawLine ->
            val cols = rawLine.trim().split(Regex("\\s+"))
            if (cols.size < 10) return@forEach
            val iface = cols[0].trimEnd('*')
            val network = cols[2]
            if (!network.startsWith("<Link#")) return@forEach
            if (iface.startsWith("lo") ||
                iface.startsWith("gif") ||
                iface.startsWith("stf") ||
                iface.startsWith("awdl") ||
                iface.startsWith("llw") ||
                iface.startsWith("anpi") ||
                iface.startsWith("XHC") ||
                iface.startsWith("bridge") ||
                iface.startsWith("utun")
            ) {
                return@forEach
            }
            val rx = cols[cols.size - 5].toLongOrNull() ?: return@forEach
            val tx = cols[cols.size - 2].toLongOrNull() ?: return@forEach
            totalRx += rx
            totalTx += tx
            matched = true
        }
        return if (matched) totalRx to totalTx else null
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
     * - macOS: `networksetup` (Web, Secure Web, SOCKS Firewall proxy across all active network services)
     * - Linux (KDE Plasma 6/5): `kwriteconfig6`/`kwriteconfig5` (`kioslaverc`) + D-Bus KIO Scheduler reload
     * - Linux (GNOME fallback): `gsettings set org.gnome.system.proxy ...`
     */
    fun setSystemProxy(enabled: Boolean, port: Int): String {
        if (isWindows) {
            setWindowsSystemProxy(enabled, port)
            return if (enabled) "Системный прокси Windows включён (127.0.0.1:$port)" else "Системный прокси Windows отключён"
        }
        if (isMacOs) {
            return setMacOsSystemProxy(enabled, port)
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

    private fun setMacOsSystemProxy(enabled: Boolean, port: Int): String {
        val networksetup = findInSystemPath("networksetup")?.absolutePath ?: "/usr/sbin/networksetup"
        val services = runCatching {
            val proc = ProcessBuilder(networksetup, "-listallnetworkservices")
                .redirectErrorStream(true)
                .start()
            val out = proc.inputStream.bufferedReader(StandardCharsets.UTF_8).readText()
            proc.waitFor(3, TimeUnit.SECONDS)
            out.lineSequence()
                .drop(1) // "An asterisk (*) denotes that a network service is disabled."
                .map { it.trim() }
                .filter { it.isNotBlank() && !it.startsWith("*") }
                .toList()
        }.getOrDefault(emptyList())

        val configured = mutableListOf<String>()
        for (service in services) {
            val ok = runCatching {
                if (enabled) {
                    runQuiet(networksetup, "-setwebproxy", service, "127.0.0.1", port.toString())
                    runQuiet(networksetup, "-setsecurewebproxy", service, "127.0.0.1", port.toString())
                    runQuiet(networksetup, "-setsocksfirewallproxy", service, "127.0.0.1", port.toString())
                    runQuiet(
                        networksetup, "-setproxybypassdomains", service,
                        "localhost", "127.0.0.1", "10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16", "*.local",
                    )
                } else {
                    runQuiet(networksetup, "-setwebproxystate", service, "off")
                    runQuiet(networksetup, "-setsecurewebproxystate", service, "off")
                    runQuiet(networksetup, "-setsocksfirewallproxystate", service, "off")
                }
                true
            }.getOrDefault(false)
            if (ok) configured += service
        }
        val label = if (configured.isNotEmpty()) "macOS (${configured.joinToString(", ")})" else "macOS"
        return if (enabled) {
            "Системный прокси $label включён (127.0.0.1:$port)"
        } else {
            "Системный прокси $label отключён"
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

    fun isSystemDarkMode(): Boolean = when (os) {
        DesktopOs.MACOS -> readMacOsDarkMode()
        DesktopOs.LINUX -> readLinuxDarkMode()
        DesktopOs.WINDOWS -> runCatching {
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

    fun readSystemAccentColor(defaultSeed: Long): Long = when (os) {
        DesktopOs.MACOS -> readMacOsAccentColor(defaultSeed)
        DesktopOs.LINUX -> readLinuxAccentColor(defaultSeed)
        DesktopOs.WINDOWS -> runCatching {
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

    private fun readMacOsDarkMode(): Boolean = runCatching {
        val proc = ProcessBuilder("defaults", "read", "-g", "AppleInterfaceStyle")
            .redirectErrorStream(true)
            .start()
        val out = proc.inputStream.bufferedReader(StandardCharsets.UTF_8).readText().trim()
        proc.waitFor(2, TimeUnit.SECONDS)
        out.equals("Dark", ignoreCase = true)
    }.getOrDefault(false)

    private fun readMacOsAccentColor(defaultSeed: Long): Long = runCatching {
        val proc = ProcessBuilder("defaults", "read", "-g", "AppleAccentColor")
            .redirectErrorStream(true)
            .start()
        val out = proc.inputStream.bufferedReader(StandardCharsets.UTF_8).readText().trim()
        val code = proc.waitFor()
        if (code == 0) {
            parseMacOsAccentCode(out.toIntOrNull())?.let { return@runCatching it }
        }
        // When macOS is set to default Multicolor/Blue, AppleAccentColor is unset; read AppleHighlightColor or use macOS System Blue
        val hlProc = ProcessBuilder("defaults", "read", "-g", "AppleHighlightColor")
            .redirectErrorStream(true)
            .start()
        val hlOut = hlProc.inputStream.bufferedReader(StandardCharsets.UTF_8).readText().trim()
        if (hlProc.waitFor() == 0) {
            val parts = hlOut.split(Regex("\\s+"))
            if (parts.size >= 3) {
                val r = parts[0].toFloatOrNull()
                val g = parts[1].toFloatOrNull()
                val b = parts[2].toFloatOrNull()
                if (r != null && g != null && b != null) {
                    val ri = (r.coerceIn(0f, 1f) * 255f).toInt()
                    val gi = (g.coerceIn(0f, 1f) * 255f).toInt()
                    val bi = (b.coerceIn(0f, 1f) * 255f).toInt()
                    return@runCatching (0xFFL shl 24) or (ri.toLong() shl 16) or (gi.toLong() shl 8) or bi.toLong()
                }
            }
        }
        0xFF007AFFL // macOS default System Blue
    }.getOrDefault(0xFF007AFFL)

    internal fun parseMacOsAccentCode(code: Int?): Long? = when (code) {
        -1 -> 0xFF8E8E93L // Graphite
        0 -> 0xFFFF3B30L  // Red
        1 -> 0xFFFF9500L  // Orange
        2 -> 0xFFFFCC00L  // Yellow
        3 -> 0xFF34C759L  // Green
        4 -> 0xFF007AFFL  // Blue
        5 -> 0xFFAF52DEL  // Purple
        6 -> 0xFFFF2D55L  // Pink
        else -> null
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
        if (isMacOs) {
            val opened = runCatching {
                ProcessBuilder("open", url).start()
                true
            }.getOrDefault(false)
            if (opened) return
        }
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
     * - macOS: AWT `FileDialog` (native Cocoa NSOpenPanel / NSSavePanel)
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
                if (isMacOs) {
                    val allowed = setOf("png", "jpg", "jpeg", "webp", "bmp", "gif")
                    dialog.setFilenameFilter { _, name ->
                        name.substringAfterLast('.', "").lowercase() in allowed
                    }
                } else {
                    dialog.file = "*.png;*.jpg;*.jpeg;*.webp;*.bmp;*.gif"
                }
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

    /**
     * Adds or removes the Windows Firewall inbound rule for Allow LAN proxy sharing.
     * Runs silently inside the already-elevated Windows process (no UAC popup).
     */
    fun setWindowsAllowLanFirewallRule(enabled: Boolean, port: Int): Boolean {
        if (!isWindows) return false
        val ruleName = "Lumix Allow LAN"
        return runCatching {
            // Always clean up existing rule first so port changes don't accumulate stale rules
            runQuiet("netsh", "advfirewall", "firewall", "delete", "rule", "name=$ruleName")
            if (enabled) {
                val proc = ProcessBuilder(
                    "netsh", "advfirewall", "firewall", "add", "rule",
                    "name=$ruleName",
                    "dir=in",
                    "action=allow",
                    "protocol=TCP",
                    "localport=$port",
                    "profile=private,domain",
                ).redirectErrorStream(true).start()
                proc.waitFor(5, TimeUnit.SECONDS) && proc.exitValue() == 0
            } else {
                true
            }
        }.getOrDefault(false)
    }

    /**
     * Generates ready-to-use Apple Shortcuts / AppleScript helpers on macOS
     * (Connect, Connect Profile, Disconnect, Toggle) backed by the `lumix://` URL scheme.
     */
    fun exportMacOsShortcutScripts(baseDir: File): Result<File> = runCatching {
        val shortcutsDir = File(baseDir, "Shortcuts").apply { mkdirs() }
        val scripts = mapOf(
            "Lumix-Connect.command" to "#!/bin/sh\nopen \"lumix://connect\"\n",
            "Lumix-Disconnect.command" to "#!/bin/sh\nopen \"lumix://disconnect\"\n",
            "Lumix-Toggle.command" to "#!/bin/sh\nopen \"lumix://toggle\"\n",
            "README-Shortcuts.txt" to """
                Apple Shortcuts (Команды) для Lumix на macOS
                ============================================
                Используйте действие «Открыть URL» (Open URLs) в приложении «Команды» с адресами:
                  • Подключить:            lumix://connect
                  • Подключить профиль:    lumix://connect?profile=НазваниеПрофиля
                  • Отключить:             lumix://disconnect
                  • Переключить (Toggle):  lumix://toggle
                  • Режим TUN / Proxy:     lumix://mode?type=tun  или  lumix://mode?type=proxy
            """.trimIndent() + "\n",
        )
        scripts.forEach { (name, content) ->
            val file = File(shortcutsDir, name)
            file.writeText(content, StandardCharsets.UTF_8)
            if (name.endsWith(".command")) {
                ensureExecutable(file)
            }
        }
        shortcutsDir
    }

    fun openMacOsShortcutsApp() {
        if (!isMacOs) return
        runCatching { ProcessBuilder("open", "-a", "Shortcuts").start() }
    }

    /**
     * Registers `lumix://` custom URL scheme in HKCU\Software\Classes\lumix on Windows
     * (no administrator privileges required).
     */
    fun registerWindowsUrlScheme() {
        if (!isWindows) return
        val currentExe = runCatching { ProcessHandle.current().info().command().orElse(null) }
            .getOrNull()
            ?.takeIf { it.endsWith(".exe", ignoreCase = true) }
            ?: return
        runCatching {
            val baseKey = "HKCU\\Software\\Classes\\lumix"
            runQuiet("reg", "add", baseKey, "/ve", "/t", "REG_SZ", "/d", "URL:Lumix Protocol", "/f")
            runQuiet("reg", "add", baseKey, "/v", "URL Protocol", "/t", "REG_SZ", "/d", "", "/f")
            runQuiet("reg", "add", "$baseKey\\DefaultIcon", "/ve", "/t", "REG_SZ", "/d", "\"$currentExe\",0", "/f")
            runQuiet("reg", "add", "$baseKey\\shell\\open\\command", "/ve", "/t", "REG_SZ", "/d", "\"$currentExe\" \"%1\"", "/f")
        }
    }
}
