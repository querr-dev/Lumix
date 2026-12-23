package app.querr.lumix.ui.tv

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

enum class StreamingVerdict(val label: String) {
    UHD_HDR("4K HDR готов"),
    UHD_4K("Потянет 4K"),
    FULL_HD("Потянет 1080p"),
    WEAK("Слабое соединение"),
}

data class TvStreamingTestResult(
    val downloadMbps: Double,
    val verdict: StreamingVerdict,
    val youtubeAvailable: Boolean,
    val youtubePingMs: Int?,
    val errorMessage: String? = null,
)

object TvSpeedTestEngine {

    private const val TAG = "TvSpeedTestEngine"
    private const val CLOUDFLARE_TEST_URL = "https://speed.cloudflare.com/__down?bytes=10000000"
    private const val MAX_DOWNLOAD_DURATION_MS = 3_200L
    private const val BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 12; Android TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    private data class ProbeTarget(val url: String, val useHead: Boolean = false)

    private val YOUTUBE_PROBES = listOf(
        ProbeTarget("https://www.youtube.com/generate_204"),
        ProbeTarget("https://i.ytimg.com/generate_204"),
        ProbeTarget("https://m.youtube.com/generate_204"),
        ProbeTarget("https://www.youtube.com/favicon.ico", useHead = true),
    )

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .callTimeout(5, TimeUnit.SECONDS)
        .followRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val probeClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .callTimeout(6, TimeUnit.SECONDS)
        .followRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    fun classifyVerdict(mbps: Double): StreamingVerdict = when {
        mbps >= 35.0 -> StreamingVerdict.UHD_HDR
        mbps >= 20.0 -> StreamingVerdict.UHD_4K
        mbps >= 8.0 -> StreamingVerdict.FULL_HD
        else -> StreamingVerdict.WEAK
    }

    suspend fun runStreamingTest(): TvStreamingTestResult = withContext(Dispatchers.IO) {
        // Probe YouTube BEFORE saturating the tunnel with the 10 MB download test
        // so slow Wi-Fi / high-ping VPN links never starve the YouTube TLS handshake.
        val (ytOk, ytPing) = probeYouTube()
        val speedResult = measureDownloadMbps()

        val mbps = speedResult.getOrDefault(0.0).coerceAtLeast(0.0)
        TvStreamingTestResult(
            downloadMbps = mbps,
            verdict = classifyVerdict(mbps),
            youtubeAvailable = ytOk,
            youtubePingMs = ytPing,
            errorMessage = speedResult.exceptionOrNull()?.message,
        )
    }

    private fun measureDownloadMbps(): Result<Double> = runCatching {
        val req = Request.Builder()
            .url(CLOUDFLARE_TEST_URL)
            .header("User-Agent", BROWSER_UA)
            .header("Cache-Control", "no-cache")
            .get()
            .build()

        downloadClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val body = resp.body ?: error("Пустой ответ CDN")
            val buffer = ByteArray(64 * 1024)
            var totalBytes = 0L
            val startNs = System.nanoTime()
            body.byteStream().use { stream ->
                while (true) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    totalBytes += read
                    val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L
                    if (elapsedMs >= MAX_DOWNLOAD_DURATION_MS) break
                }
            }
            val elapsedSec = ((System.nanoTime() - startNs) / 1_000_000_000.0).coerceAtLeast(0.05)
            (totalBytes * 8.0) / (elapsedSec * 1_000_000.0)
        }
    }

    private fun probeYouTube(): Pair<Boolean, Int?> {
        for (target in YOUTUBE_PROBES) {
            val result = runCatching {
                val builder = Request.Builder()
                    .url(target.url)
                    .header("User-Agent", BROWSER_UA)
                    .header("Cache-Control", "no-cache")
                val req = if (target.useHead) builder.head().build() else builder.get().build()

                val startNs = System.nanoTime()
                probeClient.newCall(req).execute().use { resp ->
                    val rttMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
                    val ok = resp.code == 204 || resp.code in 200..399
                    if (ok) {
                        true to rttMs
                    } else {
                        Log.w(TAG, "YouTube probe ${target.url} returned HTTP ${resp.code}")
                        false to null
                    }
                }
            }.onFailure { e ->
                Log.w(TAG, "YouTube probe ${target.url} failed: ${e.message}")
            }.getOrDefault(false to null)

            if (result.first) return result
        }
        return false to null
    }
}
