package app.querr.lumix.core.diagnostics

import android.content.Context
import android.os.Build
import app.querr.lumix.BuildConfig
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

const val LUMIX_CRASH_ENDPOINT = "https://lumix-crash.vixel-off.workers.dev/crash"

@Serializable
data class LumixCrashRecord(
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

object LumixCrashReporter {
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

    private fun pendingFile(context: Context) = File(context.filesDir, "pending_crash.json")
    private fun lastCrashFile(context: Context) = File(context.filesDir, "last_crash.json")

    fun generateIncidentId(): String {
        val sb = StringBuilder("LX-")
        repeat(6) {
            sb.append(ALPHABET[random.nextInt(ALPHABET.length)])
        }
        return sb.toString()
    }

    fun sanitize(raw: String): String {
        var out = raw
        out = urlRegex.replace(out, "[URL_REDACTED]")
        out = secretParamRegex.replace(out) { "${it.groupValues[1]}=[REDACTED]" }
        out = uuidRegex.replace(out, "[UUID_REDACTED]")
        out = emailRegex.replace(out, "[EMAIL_REDACTED]")
        out = ipv4Regex.replace(out, "[IP_REDACTED]")
        out = ipv6Regex.replace(out) { match ->
            if (match.value.count { it == ':' } >= 3) "[IP6_REDACTED]" else match.value
        }
        return out
    }

    fun readLastCrash(context: Context): LumixCrashRecord? = runCatching {
        val file = lastCrashFile(context)
        if (!file.exists()) return null
        json.decodeFromString<LumixCrashRecord>(file.readText(Charsets.UTF_8))
    }.getOrNull()

    fun install(
        context: Context,
        isOptInProvider: () -> Boolean,
        coreEngineProvider: () -> String = { "sing-box" },
    ) {
        val appContext = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val record = buildRecord(
                    throwable = throwable,
                    coreEngine = runCatching { coreEngineProvider() }.getOrDefault("sing-box"),
                )
                lastCrashFile(appContext).writeText(json.encodeToString(record), Charsets.UTF_8)
                if (runCatching { isOptInProvider() }.getOrDefault(false)) {
                    pendingFile(appContext).writeText(json.encodeToString(record), Charsets.UTF_8)
                    // Try immediate background delivery in case the app stays alive
                    flushPendingAsync(appContext, isOptIn = true)
                }
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    fun reportNonFatal(context: Context, throwable: Throwable, coreEngine: String = "sing-box", isOptIn: Boolean) {
        if (!isOptIn) return
        val appContext = context.applicationContext
        val record = buildRecord(throwable, coreEngine)
        runCatching {
            lastCrashFile(appContext).writeText(json.encodeToString(record), Charsets.UTF_8)
            pendingFile(appContext).writeText(json.encodeToString(record), Charsets.UTF_8)
        }
        flushPendingAsync(appContext, isOptIn = true)
    }

    fun flushPendingAsync(context: Context, isOptIn: Boolean) {
        if (!isOptIn) return
        val file = pendingFile(context.applicationContext)
        if (!file.exists()) return

        thread(isDaemon = true, name = "lumix-crash-flush") {
            runCatching {
                val record = json.decodeFromString<LumixCrashRecord>(file.readText(Charsets.UTF_8))
                val sent = sendRecord(record)
                if (sent || record.attempts + 1 >= MAX_ATTEMPTS) {
                    file.delete()
                } else {
                    file.writeText(json.encodeToString(record.copy(attempts = record.attempts + 1)), Charsets.UTF_8)
                }
            }
        }
    }

    private fun sendRecord(record: LumixCrashRecord): Boolean = runCatching {
        val bodyJson = json.encodeToString(record)
        val request = Request.Builder()
            .url(LUMIX_CRASH_ENDPOINT)
            .header("User-Agent", "Lumix-Android/${BuildConfig.VERSION_NAME}")
            .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        httpClient.newCall(request).execute().use { it.isSuccessful }
    }.getOrDefault(false)

    private fun buildRecord(throwable: Throwable, coreEngine: String): LumixCrashRecord {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
        val isTv = BuildConfig.FLAVOR.equals("tv", ignoreCase = true)
        return LumixCrashRecord(
            incidentId = generateIncidentId(),
            appVersion = BuildConfig.VERSION_NAME,
            platform = if (isTv) "Android TV" else "Android",
            osVersion = "API ${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE})",
            arch = Build.SUPPORTED_ABIS.firstOrNull().orEmpty().take(20),
            coreEngine = coreEngine.take(24),
            exceptionClass = throwable.javaClass.name.take(120),
            message = sanitize(throwable.message.orEmpty()).take(400),
            stackTrace = sanitize(sw.toString()).take(MAX_STACK_CHARS),
            timestamp = iso,
        )
    }
}
