package app.querr.lumix.desktop.core

import app.querr.lumix.desktop.platform.DesktopPlatform
import app.querr.lumix.desktop.ui.LUMIX_GITHUB_URL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

val LUMIX_DESKTOP_VERSION: String =
    System.getProperty("jpackage.app-version")?.takeIf { it.isNotBlank() }
        ?: System.getProperty("lumix.version")?.takeIf { it.isNotBlank() }
        ?: "2.1.1"
private const val DESKTOP_UPDATE_MANIFEST_URL = "https://raw.githubusercontent.com/querr-dev/Lumix/main/update.json"
private const val DESKTOP_UPDATE_MANIFEST_FALLBACK_URL = "https://raw.githubusercontent.com/querr-dev/Lumix/master/update.json"

@Serializable
data class DesktopUpdatePlatformAsset(
    val versionName: String? = null,
    val url: String = "",
    val sha256: String = "",
    val sizeBytes: Long = 0L,
)

@Serializable
data class DesktopUpdateManifestDto(
    val versionName: String,
    val minSupportedVersion: String = "1.0.0",
    val publishedAt: String = "",
    val releasePageUrl: String = LUMIX_GITHUB_URL,
    val changelog: String = "",
    val windows: DesktopUpdatePlatformAsset? = null,
    val linux: DesktopUpdatePlatformAsset? = null,
    val macos: DesktopUpdatePlatformAsset? = null,
)

data class DesktopAvailableUpdate(
    val currentVersion: String,
    val latestVersion: String,
    val changelog: String,
    val downloadUrl: String,
    val sha256: String,
    val sizeBytes: Long,
    val releasePageUrl: String,
    val isMandatory: Boolean,
)

sealed interface DesktopAppUpdateState {
    data object Idle : DesktopAppUpdateState
    data class Checking(val manual: Boolean) : DesktopAppUpdateState
    data class Available(val update: DesktopAvailableUpdate, val dismissed: Boolean = false) : DesktopAppUpdateState
    data class Downloading(
        val update: DesktopAvailableUpdate,
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : DesktopAppUpdateState
    data class Installing(val update: DesktopAvailableUpdate) : DesktopAppUpdateState
    data class Error(val message: String, val update: DesktopAvailableUpdate? = null) : DesktopAppUpdateState
}

object DesktopSemanticVersion {
    private fun parseParts(raw: String): List<Int> {
        val cleaned = raw.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        if (cleaned.isEmpty()) return listOf(0)
        return cleaned.split('.').map { it.toIntOrNull() ?: 0 }
    }

    fun compare(a: String, b: String): Int {
        val pa = parseParts(a)
        val pb = parseParts(b)
        val maxLen = maxOf(pa.size, pb.size)
        for (i in 0 until maxLen) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}

class DesktopUpdateManager(
    private val appDataDir: File,
    private val onStopEngineBeforeInstall: () -> Unit,
    private val onMessage: (String) -> Unit,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }
    private var downloadJob: Job? = null

    private val checkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val downloadHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val _state = MutableStateFlow<DesktopAppUpdateState>(DesktopAppUpdateState.Idle)
    val state: StateFlow<DesktopAppUpdateState> = _state.asStateFlow()

    fun checkForUpdates(manual: Boolean = true) {
        val cur = _state.value
        if (cur is DesktopAppUpdateState.Checking || cur is DesktopAppUpdateState.Downloading || cur is DesktopAppUpdateState.Installing) return
        if (manual && cur is DesktopAppUpdateState.Available && cur.dismissed) {
            _state.value = cur.copy(dismissed = false)
            return
        }

        scope.launch {
            _state.value = DesktopAppUpdateState.Checking(manual = manual)
            val result = fetchManifest()

            result.fold(
                onSuccess = { manifest ->
                    if (manifest == null) {
                        _state.value = DesktopAppUpdateState.Idle
                        if (manual) {
                            onMessage("Установлена актуальная версия Lumix $LUMIX_DESKTOP_VERSION")
                        }
                        return@fold
                    }

                    val platformAsset = when {
                        DesktopPlatform.isMacOs -> manifest.macos
                        DesktopPlatform.isLinux -> manifest.linux
                        else -> manifest.windows
                    }
                    val targetVersion = platformAsset?.versionName?.takeIf { it.isNotBlank() } ?: manifest.versionName
                    val isNewer = DesktopSemanticVersion.compare(targetVersion, LUMIX_DESKTOP_VERSION) > 0
                    if (!isNewer) {
                        _state.value = DesktopAppUpdateState.Idle
                        if (manual) {
                            onMessage("Установлена последняя версия Lumix $LUMIX_DESKTOP_VERSION")
                        }
                        return@fold
                    }

                    val url = platformAsset?.url?.takeIf { it.isNotBlank() }
                    if (url == null) {
                        _state.value = DesktopAppUpdateState.Idle
                        if (manual) {
                            onMessage("Найдена версия $targetVersion, но пакет для ${DesktopPlatform.osDisplayName} ещё не опубликован")
                        }
                        return@fold
                    }

                    val mandatory = DesktopSemanticVersion.compare(manifest.minSupportedVersion, LUMIX_DESKTOP_VERSION) > 0
                    val available = DesktopAvailableUpdate(
                        currentVersion = LUMIX_DESKTOP_VERSION,
                        latestVersion = targetVersion,
                        changelog = manifest.changelog.ifBlank { "Доступна новая версия Lumix $targetVersion для ${DesktopPlatform.osDisplayName}." },
                        downloadUrl = url,
                        sha256 = platformAsset.sha256.trim(),
                        sizeBytes = platformAsset.sizeBytes,
                        releasePageUrl = manifest.releasePageUrl.ifBlank { LUMIX_GITHUB_URL },
                        isMandatory = mandatory,
                    )
                    _state.value = DesktopAppUpdateState.Available(update = available, dismissed = false)
                },
                onFailure = { err ->
                    _state.value = DesktopAppUpdateState.Idle
                    if (manual) {
                        onMessage(err.message ?: "Не удалось проверить обновления")
                    }
                },
            )
        }
    }

    fun dismissDialog() {
        when (val cur = _state.value) {
            is DesktopAppUpdateState.Available -> if (!cur.update.isMandatory) {
                _state.value = cur.copy(dismissed = true)
            }
            is DesktopAppUpdateState.Error -> {
                val u = cur.update
                _state.value = if (u != null && !u.isMandatory) {
                    DesktopAppUpdateState.Available(u, dismissed = true)
                } else {
                    DesktopAppUpdateState.Idle
                }
            }
            else -> Unit
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        val cur = _state.value
        if (cur is DesktopAppUpdateState.Downloading) {
            _state.value = DesktopAppUpdateState.Available(cur.update, dismissed = false)
        }
    }

    fun startDownloadAndSilentInstall(update: DesktopAvailableUpdate) {
        if (_state.value is DesktopAppUpdateState.Downloading || _state.value is DesktopAppUpdateState.Installing) return
        downloadJob?.cancel()
        downloadJob = scope.launch {
            _state.value = DesktopAppUpdateState.Downloading(
                update = update,
                progress = 0f,
                downloadedBytes = 0L,
                totalBytes = update.sizeBytes,
            )

            val downloadResult = runCatching {
                val updatesDir = File(appDataDir, "updates").apply { mkdirs() }
                val fileName = when {
                    DesktopPlatform.isMacOs -> {
                        val urlName = update.downloadUrl.substringAfterLast('/').substringBefore('?').takeIf { it.isNotBlank() }
                        urlName ?: "Lumix-macOS-${update.latestVersion}.dmg"
                    }
                    DesktopPlatform.isLinux -> {
                        val urlName = update.downloadUrl.substringAfterLast('/').substringBefore('?').takeIf { it.isNotBlank() }
                        urlName ?: "Lumix-Linux-${update.latestVersion}.AppImage"
                    }
                    else -> "Lumix-Windows-Setup-${update.latestVersion}.exe"
                }
                val targetFile = File(updatesDir, fileName)
                updatesDir.listFiles()?.forEach { old ->
                    if (old != targetFile) runCatching { old.delete() }
                }

                val req = Request.Builder()
                    .url(update.downloadUrl)
                    .header("User-Agent", "Lumix-Desktop-Updater/$LUMIX_DESKTOP_VERSION")
                    .build()

                downloadHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        error("Ошибка скачивания установщика: HTTP ${resp.code}")
                    }
                    val body = resp.body ?: error("Пустой ответ при скачивании установщика")
                    val total = body.contentLength().takeIf { it > 0L } ?: update.sizeBytes
                    val digest = MessageDigest.getInstance("SHA-256")
                    var downloaded = 0L
                    var lastEmitMs = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(targetFile).use { output ->
                            val buf = ByteArray(64 * 1024)
                            while (isActive) {
                                val read = input.read(buf)
                                if (read <= 0) break
                                output.write(buf, 0, read)
                                digest.update(buf, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastEmitMs >= 80L) {
                                    lastEmitMs = now
                                    val pct = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                                    _state.value = DesktopAppUpdateState.Downloading(
                                        update = update,
                                        progress = pct,
                                        downloadedBytes = downloaded,
                                        totalBytes = total,
                                    )
                                }
                            }
                            output.flush()
                        }
                    }

                    if (!isActive) {
                        targetFile.delete()
                        error("Скачивание отменено")
                    }

                    if (DesktopPlatform.isMacOs) {
                        if (targetFile.length() < 4096L || !hasMacOsPackageMagic(targetFile)) {
                            targetFile.delete()
                            error("Скачанный файл не является корректным пакетом macOS (.dmg / .pkg / .zip)")
                        }
                    } else if (DesktopPlatform.isLinux) {
                        if (targetFile.length() < 4096L || !hasLinuxPackageMagic(targetFile)) {
                            targetFile.delete()
                            error("Скачанный файл не является корректным пакетом Linux (AppImage / tar.gz)")
                        }
                        DesktopPlatform.ensureExecutable(targetFile)
                    } else {
                        // Verify Windows PE 'MZ' header
                        if (targetFile.length() < 4096L || !hasWindowsPeMagic(targetFile)) {
                            targetFile.delete()
                            error("Скачанный файл не является корректным установщиком Windows (.exe)")
                        }
                    }

                    if (update.sha256.isNotBlank()) {
                        val actualHex = digest.digest().joinToString("") { "%02x".format(it) }
                        if (!actualHex.equals(update.sha256, ignoreCase = true)) {
                            targetFile.delete()
                            error("Контрольная сумма SHA-256 установщика не совпала")
                        }
                    }
                    targetFile
                }
            }

            downloadResult.fold(
                onSuccess = { downloadedPkg ->
                    _state.value = DesktopAppUpdateState.Installing(update)
                    runCatching {
                        onStopEngineBeforeInstall()
                        if (DesktopPlatform.isMacOs) {
                            ProcessBuilder("open", downloadedPkg.absolutePath).start()
                            _state.value = DesktopAppUpdateState.Idle
                            onMessage("Открыт образ обновления: ${downloadedPkg.name}")
                        } else if (DesktopPlatform.isLinux) {
                            if (downloadedPkg.name.endsWith(".AppImage", ignoreCase = true)) {
                                ProcessBuilder(downloadedPkg.absolutePath).start()
                                exitProcess(0)
                            } else {
                                DesktopPlatform.openExternalUrl(downloadedPkg.parentFile.toURI().toString())
                                _state.value = DesktopAppUpdateState.Idle
                                onMessage("Обновление сохранено в ${downloadedPkg.absolutePath}")
                            }
                        } else {
                            ProcessBuilder(
                                downloadedPkg.absolutePath,
                                "/VERYSILENT",
                                "/SUPPRESSMSGBOXES",
                                "/NORESTART",
                            ).start()
                            exitProcess(0)
                        }
                    }.onFailure { err ->
                        _state.value = DesktopAppUpdateState.Error(
                            message = "Не удалось запустить установщик: ${err.message ?: "ошибка"}",
                            update = update,
                        )
                    }
                },
                onFailure = { err ->
                    if (err.message != "Скачивание отменено") {
                        _state.value = DesktopAppUpdateState.Error(
                            message = err.message ?: "Ошибка загрузки обновления",
                            update = update,
                        )
                    }
                },
            )
        }
    }

    private fun hasWindowsPeMagic(file: File): Boolean = runCatching {
        RandomAccessFile(file, "r").use { raf ->
            val b0 = raf.read()
            val b1 = raf.read()
            b0 == 'M'.code && b1 == 'Z'.code
        }
    }.getOrDefault(false)

    private fun hasMacOsPackageMagic(file: File): Boolean = runCatching {
        val len = file.length()
        if (len < 512L) return@runCatching false
        RandomAccessFile(file, "r").use { raf ->
            val b0 = raf.read()
            val b1 = raf.read()
            val b2 = raf.read()
            val b3 = raf.read()
            val isZip = b0 == 'P'.code && b1 == 'K'.code && b2 == 0x03 && b3 == 0x04
            val isXarPkg = b0 == 'x'.code && b1 == 'a'.code && b2 == 'r'.code && b3 == '!'.code
            val isGzip = b0 == 0x1F && b1 == 0x8B
            // UDIF .dmg trailer has 'koly' signature at (length - 512)
            raf.seek(len - 512L)
            val k0 = raf.read()
            val k1 = raf.read()
            val k2 = raf.read()
            val k3 = raf.read()
            val isDmg = k0 == 'k'.code && k1 == 'o'.code && k2 == 'l'.code && k3 == 'y'.code
            isDmg || isXarPkg || isZip || isGzip
        }
    }.getOrDefault(false)

    private fun hasLinuxPackageMagic(file: File): Boolean = runCatching {
        RandomAccessFile(file, "r").use { raf ->
            val b0 = raf.read()
            val b1 = raf.read()
            val b2 = raf.read()
            val b3 = raf.read()
            val isElf = b0 == 0x7F && b1 == 'E'.code && b2 == 'L'.code && b3 == 'F'.code
            val isGzip = b0 == 0x1F && b1 == 0x8B
            val isXz = b0 == 0xFD && b1 == '7'.code && b2 == 'z'.code && b3 == 'X'.code
            val isZstd = b0 == 0x28 && b1 == 0xB5 && b2 == 0x2F && b3 == 0xFD
            isElf || isGzip || isXz || isZstd
        }
    }.getOrDefault(false)

    private suspend fun fetchManifest(): Result<DesktopUpdateManifestDto?> = withContext(Dispatchers.IO) {
        runCatching {
            val urls = listOf(DESKTOP_UPDATE_MANIFEST_URL, DESKTOP_UPDATE_MANIFEST_FALLBACK_URL)
            var lastError: Throwable? = null
            for (url in urls) {
                try {
                    val req = Request.Builder()
                        .url("$url?t=${System.currentTimeMillis() / 60_000L}")
                        .header("User-Agent", "Lumix-Desktop-Updater/$LUMIX_DESKTOP_VERSION")
                        .header("Cache-Control", "no-cache")
                        .build()
                    val parsed = checkHttpClient.newCall(req).execute().use { resp ->
                        if (resp.code == 404) {
                            null
                        } else {
                            if (!resp.isSuccessful) error("Сервер обновлений вернул HTTP ${resp.code}")
                            val raw = resp.body?.string()?.trim().orEmpty()
                            if (raw.isEmpty()) null else json.decodeFromString(DesktopUpdateManifestDto.serializer(), raw)
                        }
                    }
                    if (parsed != null) return@runCatching parsed
                } catch (t: Throwable) {
                    lastError = t
                }
            }
            if (lastError != null) throw lastError
            null
        }
    }
}
