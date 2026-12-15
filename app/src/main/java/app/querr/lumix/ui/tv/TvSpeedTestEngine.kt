package app.querr.lumix.ui.tv

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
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

    private const val CLOUDFLARE_TEST_URL = "https://speed.cloudflare.com/__down?bytes=10000000"
    private const val YOUTUBE_PROBE_URL = "https://www.youtube.com/generate_204"
    private const val MAX_DOWNLOAD_DURATION_MS = 3_200L

    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3500, TimeUnit.MILLISECONDS)
        .callTimeout(4, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun classifyVerdict(mbps: Double): StreamingVerdict = when {
        mbps >= 35.0 -> StreamingVerdict.UHD_HDR
        mbps >= 20.0 -> StreamingVerdict.UHD_4K
        mbps >= 8.0 -> StreamingVerdict.FULL_HD
        else -> StreamingVerdict.WEAK
    }

    suspend fun runStreamingTest(): TvStreamingTestResult = withContext(Dispatchers.IO) {
        coroutineScope {
            val speedDeferred = async { measureDownloadMbps() }
            val ytDeferred = async { probeYouTube() }

            val speedResult = speedDeferred.await()
            val (ytOk, ytPing) = ytDeferred.await()

            val mbps = speedResult.getOrDefault(0.0).coerceAtLeast(0.0)
            TvStreamingTestResult(
                downloadMbps = mbps,
                verdict = classifyVerdict(mbps),
                youtubeAvailable = ytOk,
                youtubePingMs = ytPing,
                errorMessage = speedResult.exceptionOrNull()?.message,
            )
        }
    }

    private fun measureDownloadMbps(): Result<Double> = runCatching {
        val req = Request.Builder()
            .url(CLOUDFLARE_TEST_URL)
            .header("User-Agent", "Lumix-TV-SpeedTest/1.0")
            .header("Cache-Control", "no-cache")
            .get()
            .build()

        client.newCall(req).execute().use { resp ->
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

    private fun probeYouTube(): Pair<Boolean, Int?> = runCatching {
        val req = Request.Builder()
            .url(YOUTUBE_PROBE_URL)
            .header("User-Agent", "Lumix-TV-SpeedTest/1.0")
            .get()
            .build()
        val startNs = System.nanoTime()
        client.newCall(req).execute().use { resp ->
            val rttMs = ((System.nanoTime() - startNs) / 1_000_000L).toInt().coerceAtLeast(1)
            val ok = resp.code == 204 || resp.code in 200..399
            ok to if (ok) rttMs else null
        }
    }.getOrDefault(false to null)
}
