package app.querr.lumix.desktop.core

import app.querr.lumix.desktop.platform.DesktopPlatform
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.security.SecureRandom
import java.time.Instant
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

const val LUMIX_CRASH_ENDPOINT = "https://lumix-crash.vixel-off.workers.dev/crash"

@Serializable
data class DesktopCrashRecord(
    val incidentId: String,
    val appVersion: String,
    val platform: String,
    val osVersion: String,
    val arch: String,
    val coreEngine: String,
    val exceptionClass: String,
    val message: String,
    val stackTrace: String,
    val timestamp: String,
    val attempts: Int = 0,
)

object DesktopCrashReporter {
    private const val MAX_STACK_CHARS = 2800
    private const val MAX_ATTEMPTS = 3
    private val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val random = SecureRandom()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    private val urlRegex = Regex("""(?i)\b(?:https?|vless|vmess|trojan|ssr?|hysteria2?|hy2|tuic|wg|wireguard|socks[45]?)://\S+""")
    private val ipv4Regex = Regex("""\b(?:\d{1,3}\.){3}\d{1,3}(?::\d{1,5})?\b""")
    private val ipv6Regex = Regex("""(?i)\b(?:[0-9a-f]{0,4}:){2,7}[0-9a-f]{0,4}\b""")
    private val uuidRegex = Regex("""(?i)\b[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\b""")
    private val emailRegex = Regex("""\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}\b""")
    private val secretParamRegex = Regex("""(?i)(password|passwd|pwd|token|secret|x-hwid|hwid|auth|api[_-]?key|private[_-]?key)\s*[:=]\s*[^\s,;'"&}]+""")
    private val macHomeRegex = Regex("""/Users/[^/\s]+""")
    private val linuxHomeRegex = Regex("""/home/[^/\s]+""")
    private val winHomeRegex = Regex("""(?i)[A-Z]:\\Users\\[^\\\s]+""")

    private val pendingFile: File
        get() = File(DesktopPlatform.dataDir.apply { mkdirs() }, "pending_crash.json")

    private val lastCrashFile: File
        get() = File(DesktopPlatform.dataDir.apply { mkdirs() }, "last_crash.json")

    fun generateIncidentId(): String {
        val sb = StringBuilder("LX-")
        repeat(6) {
            sb.append(ALPHABET[random.nextInt(ALPHABET.length)])
        }
        return sb.toString()
    }

    /**
     * Strictly removes URLs, VPN keys, IPs, UUIDs, HWIDs, tokens, emails, and user paths
     * BEFORE writing to disk or transmitting to the crash relay.
     */
    fun sanitize(raw: String): String {
        var out = raw
        out = urlRegex.replace(out, "[URL_REDACTED]")
        out = secretParamRegex.replace(out) { "${it.groupValues[1]}=[REDACTED]" }
        out = uuidRegex.replace(out, "[UUID_REDACTED]")
        out = emailRegex.replace(out, "[EMAIL_REDACTED]")
        out = ipv4Regex.replace(out, "[IP_REDACTED]")
        out = ipv6Regex.replace(out) { match ->
            // Avoid stripping simple Java/Kotlin time or method signatures
            if (match.value.count { it == ':' } >= 3) "[IP6_REDACTED]" else match.value
        }
        out = macHomeRegex.replace(out, "/Users/[USER]")
        out = linuxHomeRegex.replace(out, "/home/[USER]")
        out = winHomeRegex.replace(out, "C:\\Users\\[USER]")
        return out
    }

    fun readLastCrash(): DesktopCrashRecord? = runCatching {
        val file = lastCrashFile
        if (!file.exists()) return null
        json.decodeFromString<DesktopCrashRecord>(file.readText(Charsets.UTF_8))
    }.getOrNull()

    fun clearLastCrash() {
        runCatching { lastCrashFile.delete() }
    }

    fun install(
        isOptInProvider: () -> Boolean,
        coreEngineProvider: () -> String,
    ) {
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val record = buildRecord(
                    throwable = throwable,
                    coreEngine = runCatching { coreEngineProvider() }.getOrDefault("unknown"),
                )
                saveLastCrash(record)
                if (runCatching { isOptInProvider() }.getOrDefault(false)) {
                    savePending(record)
                    // Try immediate background delivery in case the app stays alive (non-fatal / worker thread)
                    flushPendingAsync(isOptIn = true)
                }
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    fun reportNonFatal(throwable: Throwable, coreEngine: String, isOptIn: Boolean) {
        if (!isOptIn) return
        val record = buildRecord(throwable, coreEngine)
        saveLastCrash(record)
        savePending(record)
        flushPendingAsync(isOptIn = true)
    }

    fun flushPendingAsync(isOptIn: Boolean) {
        if (!isOptIn) return
        val file = pendingFile
        if (!file.exists()) return

        thread(isDaemon = true, name = "lumix-crash-flush") {
            runCatching {
                val record = json.decodeFromString<DesktopCrashRecord>(file.readText(Charsets.UTF_8))
                val sent = sendRecord(record)
                if (sent || record.attempts + 1 >= MAX_ATTEMPTS) {
                    file.delete()
                } else {
                    savePending(record.copy(attempts = record.attempts + 1))
                }
            }.onFailure {
                // Keep quiet on offline / transient errors
            }
        }
    }

    fun sendRecord(record: DesktopCrashRecord): Boolean = runCatching {
        val bodyJson = json.encodeToString(record)
        val request = Request.Builder()
            .url(LUMIX_CRASH_ENDPOINT)
            .header("User-Agent", "Lumix-Desktop/$LUMIX_DESKTOP_VERSION")
            .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        httpClient.newCall(request).execute().use { response ->
            response.isSuccessful
        }
    }.getOrDefault(false)

    private fun buildRecord(throwable: Throwable, coreEngine: String): DesktopCrashRecord {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val sanitizedStack = sanitize(sw.toString()).take(MAX_STACK_CHARS)
        val sanitizedMsg = sanitize(throwable.message.orEmpty()).take(400)
        return DesktopCrashRecord(
            incidentId = generateIncidentId(),
            appVersion = LUMIX_DESKTOP_VERSION,
            platform = DesktopPlatform.osDisplayName,
            osVersion = System.getProperty("os.version").orEmpty().take(48),
            arch = System.getProperty("os.arch").orEmpty().take(20),
            coreEngine = coreEngine.take(24),
            exceptionClass = throwable.javaClass.name.take(120),
            message = sanitizedMsg,
            stackTrace = sanitizedStack,
            timestamp = Instant.now().toString(),
        )
    }

    private fun savePending(record: DesktopCrashRecord) {
        runCatching { pendingFile.writeText(json.encodeToString(record), Charsets.UTF_8) }
    }

    private fun saveLastCrash(record: DesktopCrashRecord) {
        runCatching { lastCrashFile.writeText(json.encodeToString(record), Charsets.UTF_8) }
    }
}
