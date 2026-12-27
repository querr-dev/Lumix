package app.querr.lumix.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.util.Log
import app.querr.lumix.data.local.datastore.LumixSettings
import app.querr.lumix.data.local.datastore.PingType
import app.querr.lumix.domain.model.ProtocolType
import app.querr.lumix.domain.model.ServerProfile
import app.querr.lumix.vpn.core.CoreConfigBuilder
import app.querr.lumix.vpn.core.LibboxRuntime
import com.hiddify.core.libbox.Libbox
import com.hiddify.core.libbox.OverrideOptions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class PingConfig(
    val type: PingType = PingType.PROXY_GET,
    val timeoutSeconds: Int = LumixSettings.DEFAULT_PING_TIMEOUT_SECONDS,
    val testUrl: String = LumixSettings.DEFAULT_PING_TEST_URL,
)

/**
 * Concurrent latency measurement engine supporting:
 * - [PingType.PROXY_GET] / [PingType.PROXY_HEAD]: real end-to-end HTTP GET/HEAD request through
 *   a headless `sing-box` instance (no `tun`), verifying handshake, auth, transport, and upstream.
 * - [PingType.TCP]: raw TCP connect to the configured host:port (UDP/QUIC protocols use real proxy probe).
 * - [PingType.ICMP]: ICMP reachability check with configured-port TCP fallback (or proxy probe for UDP/QUIC).
 */
@Singleton
class PingEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val baseOkHttpClient: OkHttpClient,
    private val configBuilder: CoreConfigBuilder,
) {
    private val probeMutex = Mutex()

    suspend fun pingProfile(
        profile: ServerProfile,
        config: PingConfig = PingConfig(),
    ): Int = pingAll(
        profiles = listOf(profile),
        config = config,
        concurrency = 1,
        onProfileMeasured = { _, _ -> },
    )[profile.id] ?: UNREACHABLE_LATENCY

    suspend fun pingAll(
        profiles: List<ServerProfile>,
        config: PingConfig = PingConfig(),
        concurrency: Int = MAX_CONCURRENCY,
        onProfileMeasured: suspend (profileId: String, latencyMs: Int) -> Unit,
    ): Map<String, Int> = coroutineScope {
        if (profiles.isEmpty()) return@coroutineScope emptyMap()

        val timeoutMs = config.timeoutSeconds.coerceIn(5, 15) * 1_000
        val validUrl = normalizeTestUrl(config.testUrl)
        val useProxyProbe = config.type == PingType.PROXY_GET || config.type == PingType.PROXY_HEAD
        val httpMethod = if (config.type == PingType.PROXY_HEAD) "HEAD" else "GET"

        val proxyTargets = if (useProxyProbe) {
            profiles
        } else {
            profiles.filter { it.protocol.isUdpQuic() }
        }
        val directTargets = if (useProxyProbe) {
            emptyList()
        } else {
            profiles.filterNot { it.protocol.isUdpQuic() }
        }

        val results = mutableMapOf<String, Int>()

        if (directTargets.isNotEmpty()) {
            val sem = Semaphore(concurrency.coerceAtLeast(1))
            val directPairs = directTargets.map { profile ->
                async(Dispatchers.IO) {
                    val latency = sem.withPermit {
                        when (config.type) {
                            PingType.ICMP -> pingIcmpOrTcp(profile, timeoutMs)
                            else -> pingTcp(profile.serverAddress, profile.serverPort, timeoutMs)
                        }
                    }
                    onProfileMeasured(profile.id, latency)
                    profile.id to latency
                }
            }.awaitAll()
            results.putAll(directPairs)
        }

        if (proxyTargets.isNotEmpty()) {
            val proxyResults = probeThroughSingBox(
                profiles = proxyTargets,
                testUrl = validUrl,
                method = httpMethod,
                timeoutMs = timeoutMs,
                concurrency = concurrency.coerceIn(1, MAX_PROXY_CONCURRENCY),
                onProfileMeasured = onProfileMeasured,
            )
            results.putAll(proxyResults)
        }

        results
    }

    private suspend fun pingTcp(host: String, port: Int, timeoutMs: Int): Int =
        withContext(Dispatchers.IO) {
            if (host.isBlank() || port !in 1..65535) return@withContext UNREACHABLE_LATENCY
            val startNanos = System.nanoTime()
            runCatching {
                Socket().use { socket ->
                    socket.soTimeout = timeoutMs
                    socket.connect(InetSocketAddress(host, port), timeoutMs)
                }
                elapsedMillis(startNanos)
            }.getOrDefault(UNREACHABLE_LATENCY)
        }

    private suspend fun pingIcmpOrTcp(profile: ServerProfile, timeoutMs: Int): Int =
        withContext(Dispatchers.IO) {
            val address = runCatching { InetAddress.getByName(profile.serverAddress) }.getOrNull()
                ?: return@withContext UNREACHABLE_LATENCY

            val startNanos = System.nanoTime()
            val reachable = runCatching { address.isReachable(timeoutMs) }.getOrDefault(false)
            if (reachable) {
                return@withContext elapsedMillis(startNanos)
            }
            // Fallback strictly to the configured TCP port (never probe unrelated ports or treat refused as alive).
            pingTcp(profile.serverAddress, profile.serverPort, timeoutMs)
        }

    /**
     * Runs real end-to-end HTTP probes through a headless `sing-box` CommandServer (no `tun` inbound).
     * Never falls back to direct (`proxy = null`) HTTP requests.
     */
    private suspend fun probeThroughSingBox(
        profiles: List<ServerProfile>,
        testUrl: String,
        method: String,
        timeoutMs: Int,
        concurrency: Int,
        onProfileMeasured: suspend (profileId: String, latencyMs: Int) -> Unit,
    ): Map<String, Int> = withContext(Dispatchers.IO) {
        val output = mutableMapOf<String, Int>()
        if (LibboxRuntime.isVpnActive()) {
            Log.i(TAG, "Skipping headless proxy probe while VPN tunnel is active")
            for (profile in profiles) {
                output[profile.id] = UNREACHABLE_LATENCY
            }
            return@withContext output
        }

        probeMutex.withLock {
            if (LibboxRuntime.isVpnActive()) {
                for (profile in profiles) {
                    output[profile.id] = UNREACHABLE_LATENCY
                }
                return@withLock
            }

            runCatching { LibboxRuntime.ensureInitialized(context) }
                .onFailure { error ->
                    Log.e(TAG, "Failed to initialize libbox for ping probe", error)
                    for (profile in profiles) {
                        output[profile.id] = UNREACHABLE_LATENCY
                        onProfileMeasured(profile.id, UNREACHABLE_LATENCY)
                    }
                    return@withLock
                }

            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

            for (chunk in profiles.chunked(PROBE_CHUNK_SIZE)) {
                if (LibboxRuntime.isVpnActive()) {
                    for (profile in chunk) {
                        output[profile.id] = UNREACHABLE_LATENCY
                    }
                    continue
                }

                val validChunk = filterValidProfiles(chunk)
                val invalidChunk = chunk.filterNot { p -> validChunk.any { it.id == p.id } }
                for (invalid in invalidChunk) {
                    output[invalid.id] = UNREACHABLE_LATENCY
                    onProfileMeasured(invalid.id, UNREACHABLE_LATENCY)
                }
                if (validChunk.isEmpty()) continue

                val chunkResults = runProbeChunk(
                    cm = cm,
                    profiles = validChunk,
                    testUrl = testUrl,
                    method = method,
                    timeoutMs = timeoutMs,
                    concurrency = concurrency,
                    onProfileMeasured = onProfileMeasured,
                )
                output.putAll(chunkResults)
            }
        }

        output
    }

    private fun filterValidProfiles(profiles: List<ServerProfile>): List<ServerProfile> {
        val candidateEntries = profiles.mapIndexed { idx, profile ->
            CoreConfigBuilder.ProbeEntry(
                profile = profile,
                tag = "p$idx",
                localPort = VALIDATION_BASE_PORT + idx,
            )
        }
        val batchCheck = runCatching {
            Libbox.checkConfig(configBuilder.buildProbeConfig(candidateEntries))
        }
        if (batchCheck.isSuccess) return profiles

        Log.w(TAG, "Batch probe config invalid, validating profiles individually", batchCheck.exceptionOrNull())
        return profiles.filter { profile ->
            val single = listOf(
                CoreConfigBuilder.ProbeEntry(
                    profile = profile,
                    tag = "p0",
                    localPort = VALIDATION_BASE_PORT,
                ),
            )
            runCatching {
                Libbox.checkConfig(configBuilder.buildProbeConfig(single))
            }.onFailure { err ->
                Log.w(TAG, "Skipping malformed profile '${profile.name}' during ping", err)
            }.isSuccess
        }
    }

    private suspend fun runProbeChunk(
        cm: ConnectivityManager,
        profiles: List<ServerProfile>,
        testUrl: String,
        method: String,
        timeoutMs: Int,
        concurrency: Int,
        onProfileMeasured: suspend (profileId: String, latencyMs: Int) -> Unit,
    ): Map<String, Int> {
        val ports = allocateFreeLocalPorts(profiles.size)
        if (ports.size < profiles.size) {
            Log.e(TAG, "Could not allocate ${profiles.size} local ports for ping probe")
            val failed = mutableMapOf<String, Int>()
            for (profile in profiles) {
                failed[profile.id] = UNREACHABLE_LATENCY
                onProfileMeasured(profile.id, UNREACHABLE_LATENCY)
            }
            return failed
        }

        val entries = profiles.mapIndexed { idx, profile ->
            CoreConfigBuilder.ProbeEntry(
                profile = profile,
                tag = "p$idx",
                localPort = ports[idx],
            )
        }
        val configJson = configBuilder.buildProbeConfig(entries)

        var probeNetworkCallback: ConnectivityManager.NetworkCallback? = null
        fun unregisterProbeCallback() {
            val cb = probeNetworkCallback
            probeNetworkCallback = null
            if (cb != null) {
                runCatching { cm.unregisterNetworkCallback(cb) }
            }
        }

        val handler = LibboxRuntime.createNoOpHandler(tag = TAG)
        val platformInterface = LibboxRuntime.createPlatformInterface(
            tag = TAG,
            connectivityManager = cm,
            tunFd = null,
            protectSocket = null,
            onNetworkCallbackChanged = { newCallback ->
                unregisterProbeCallback()
                probeNetworkCallback = newCallback
            },
        )

        val server = runCatching { Libbox.newCommandServer(handler, platformInterface) }
            .getOrElse { error ->
                Log.e(TAG, "Failed to create probe CommandServer", error)
                val failed = mutableMapOf<String, Int>()
                for (profile in profiles) {
                    failed[profile.id] = UNREACHABLE_LATENCY
                    onProfileMeasured(profile.id, UNREACHABLE_LATENCY)
                }
                return failed
            }

        if (!LibboxRuntime.tryRegisterProbeServer(server)) {
            LibboxRuntime.closeServerQuietly(server, "rejected probe")
            return profiles.associate { it.id to UNREACHABLE_LATENCY }
        }

        val results = mutableMapOf<String, Int>()
        try {
            server.start()
            server.startOrReloadService(configJson, OverrideOptions())

            val ready = waitForLocalPort(entries.first().localPort, maxWaitMs = 1_500)
            if (!ready) {
                Log.w(TAG, "Probe mixed inbound did not open on 127.0.0.1:${entries.first().localPort}")
                for (profile in profiles) {
                    results[profile.id] = UNREACHABLE_LATENCY
                    onProfileMeasured(profile.id, UNREACHABLE_LATENCY)
                }
                return results
            }

            val sem = Semaphore(concurrency)
            val measuredPairs = coroutineScope {
                entries.map { entry ->
                    async(Dispatchers.IO) {
                        val latency = sem.withPermit {
                            if (LibboxRuntime.isVpnActive()) {
                                UNREACHABLE_LATENCY
                            } else {
                                executeLocalProxyProbe(
                                    localPort = entry.localPort,
                                    url = testUrl,
                                    method = method,
                                    timeoutMs = timeoutMs,
                                )
                            }
                        }
                        onProfileMeasured(entry.profile.id, latency)
                        entry.profile.id to latency
                    }
                }.awaitAll()
            }
            results.putAll(measuredPairs)
        } catch (e: Exception) {
            Log.e(TAG, "Headless sing-box probe chunk failed", e)
            for (profile in profiles) {
                if (profile.id !in results) {
                    results[profile.id] = UNREACHABLE_LATENCY
                    onProfileMeasured(profile.id, UNREACHABLE_LATENCY)
                }
            }
        } finally {
            unregisterProbeCallback()
            LibboxRuntime.unregisterProbeServer(server)
            LibboxRuntime.closeServerQuietly(server, "probe")
        }

        return results
    }

    private fun executeLocalProxyProbe(
        localPort: Int,
        url: String,
        method: String,
        timeoutMs: Int,
    ): Int {
        val timeoutLong = timeoutMs.toLong()
        val client = baseOkHttpClient.newBuilder()
            .proxy(Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", localPort)))
            .connectTimeout(timeoutLong, TimeUnit.MILLISECONDS)
            .readTimeout(timeoutLong, TimeUnit.MILLISECONDS)
            .writeTimeout(timeoutLong, TimeUnit.MILLISECONDS)
            .callTimeout(timeoutLong + 500L, TimeUnit.MILLISECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()

        val request = Request.Builder()
            .url(url)
            .method(method, null)
            .header("Cache-Control", "no-cache")
            .header("Connection", "close")
            .build()

        val startNanos = System.nanoTime()
        return runCatching {
            client.newCall(request).execute().use { response ->
                if (response.code in 200..399) elapsedMillis(startNanos) else UNREACHABLE_LATENCY
            }
        }.getOrDefault(UNREACHABLE_LATENCY)
    }

    private fun allocateFreeLocalPorts(count: Int): List<Int> {
        val loopback = InetAddress.getByName("127.0.0.1")
        val sockets = mutableListOf<ServerSocket>()
        return try {
            repeat(count) {
                sockets += ServerSocket(0, 0, loopback).apply { reuseAddress = true }
            }
            sockets.map { it.localPort }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to allocate local probe ports", e)
            emptyList()
        } finally {
            sockets.forEach { runCatching { it.close() } }
        }
    }

    private suspend fun waitForLocalPort(port: Int, maxWaitMs: Long): Boolean {
        val deadline = System.currentTimeMillis() + maxWaitMs
        while (System.currentTimeMillis() < deadline) {
            if (LibboxRuntime.isVpnActive()) return false
            val open = runCatching {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress("127.0.0.1", port), 100)
                }
                true
            }.getOrDefault(false)
            if (open) return true
            delay(50)
        }
        return false
    }

    private fun normalizeTestUrl(raw: String): String =
        raw.trim().takeIf {
            it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)
        } ?: LumixSettings.DEFAULT_PING_TEST_URL

    private fun ProtocolType.isUdpQuic(): Boolean =
        this == ProtocolType.HYSTERIA2 ||
            this == ProtocolType.TUIC ||
            this == ProtocolType.WIREGUARD

    private fun elapsedMillis(startNanos: Long): Int =
        ((System.nanoTime() - startNanos) / 1_000_000L).toInt().coerceAtLeast(1)

    companion object {
        private const val TAG = "PingEngine"
        const val UNREACHABLE_LATENCY = -1
        private const val MAX_CONCURRENCY = 12
        private const val MAX_PROXY_CONCURRENCY = 6
        private const val PROBE_CHUNK_SIZE = 16
        private const val VALIDATION_BASE_PORT = 39100
    }
}
