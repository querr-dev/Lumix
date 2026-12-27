package app.querr.lumix.vpn.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import app.querr.lumix.BuildConfig
import com.hiddify.core.libbox.AutoRedirectHandler
import com.hiddify.core.libbox.AutoRedirectSession
import com.hiddify.core.libbox.BridgeOptions
import com.hiddify.core.libbox.BridgeSession
import com.hiddify.core.libbox.CommandServer
import com.hiddify.core.libbox.CommandServerHandler
import com.hiddify.core.libbox.ConnectionOwner
import com.hiddify.core.libbox.InterfaceUpdateListener
import com.hiddify.core.libbox.Libbox
import com.hiddify.core.libbox.LocalDNSTransport
import com.hiddify.core.libbox.NeighborUpdateListener
import com.hiddify.core.libbox.NetworkInterface
import com.hiddify.core.libbox.NetworkInterfaceIterator
import com.hiddify.core.libbox.Notification
import com.hiddify.core.libbox.PlatformInterface
import com.hiddify.core.libbox.PlatformUser
import com.hiddify.core.libbox.SetupOptions
import com.hiddify.core.libbox.ShellSession
import com.hiddify.core.libbox.StringIterator
import com.hiddify.core.libbox.SystemProxyStatus
import com.hiddify.core.libbox.TunOptions
import com.hiddify.core.libbox.WIFIState
import java.io.File
import java.net.NetworkInterface as JavaNetworkInterface
import java.security.KeyStore
import java.security.cert.X509Certificate
import java.util.Base64
import java.util.concurrent.atomic.AtomicBoolean
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

/**
 * Shared initialization, Android platform bridge, and CommandServer lifecycle guard
 * between the active VPN tunnel ([SingBoxCoreEngine]) and headless proxy ping probes.
 *
 * `libbox` binds a single `command.sock` inside the configured `workingPath`, so
 * VPN and ping probe servers must never overlap.
 */
object LibboxRuntime {
    private const val TAG = "LibboxRuntime"

    private val initialized = AtomicBoolean(false)
    private val initLock = Any()
    private val lifecycleLock = Any()

    @Volatile
    private var vpnActive: Boolean = false
    private var activeProbeServer: CommandServer? = null

    private val cachedSystemCerts: List<String> by lazy { loadAndroidSystemCertificates() }

    fun ensureInitialized(context: Context): File {
        val workDir = File(context.filesDir, "sing-box").apply { mkdirs() }
        val tempDir = File(context.cacheDir, "sing-box-tmp").apply { mkdirs() }
        synchronized(initLock) {
            if (initialized.compareAndSet(false, true)) {
                val setupOptions = SetupOptions().apply {
                    basePath = workDir.absolutePath
                    workingPath = workDir.absolutePath
                    tempPath = tempDir.absolutePath
                    fixAndroidStack = true
                    debug = BuildConfig.DEBUG
                    appVersion = BuildConfig.VERSION_NAME
                }
                Libbox.setup(setupOptions)
                Log.i(TAG, "Libbox initialized, sing-box version=${Libbox.version()}")
            }
        }
        return workDir
    }

    fun isVpnActive(): Boolean = vpnActive

    /**
     * Marks VPN mode active and immediately closes any running headless ping probe
     * so `command.sock` is released without waiting for probe timeouts.
     */
    fun enterVpnMode() {
        val probeToClose: CommandServer?
        synchronized(lifecycleLock) {
            vpnActive = true
            probeToClose = activeProbeServer
            activeProbeServer = null
        }
        if (probeToClose != null) {
            closeServerQuietly(probeToClose, "preempted probe")
        }
    }

    fun exitVpnMode() {
        synchronized(lifecycleLock) {
            vpnActive = false
        }
    }

    /**
     * Attempts to register a headless probe [CommandServer].
     * Returns `false` if VPN is currently active (caller must close [server] without starting it).
     */
    fun tryRegisterProbeServer(server: CommandServer): Boolean {
        val previous: CommandServer?
        synchronized(lifecycleLock) {
            if (vpnActive) return false
            previous = activeProbeServer
            activeProbeServer = server
        }
        if (previous != null && previous !== server) {
            closeServerQuietly(previous, "previous probe")
        }
        return true
    }

    fun unregisterProbeServer(server: CommandServer) {
        synchronized(lifecycleLock) {
            if (activeProbeServer === server) {
                activeProbeServer = null
            }
        }
    }

    fun closeServerQuietly(server: CommandServer, label: String) {
        runCatching { server.closeService() }
            .onFailure { Log.w(TAG, "Error closing $label service", it) }
        runCatching { server.close() }
            .onFailure { Log.w(TAG, "Error closing $label server", it) }
    }

    fun createNoOpHandler(
        tag: String,
        onStop: () -> Unit = {},
    ): CommandServerHandler = object : CommandServerHandler {
        override fun connectSSHAgent(): Int = -1
        override fun getSystemProxyStatus(): SystemProxyStatus = SystemProxyStatus().apply {
            available = false
            enabled = false
        }
        override fun serviceReload() = Unit
        override fun serviceStop() = onStop()
        override fun setSystemProxyEnabled(isEnabled: Boolean) = Unit
        override fun triggerNativeCrash() = Unit
        override fun writeDebugMessage(message: String?) {
            if (!message.isNullOrBlank()) {
                Log.d(tag, message)
            }
        }
    }

    fun createPlatformInterface(
        tag: String,
        connectivityManager: ConnectivityManager,
        tunFd: ParcelFileDescriptor? = null,
        protectSocket: ((Int) -> Boolean)? = null,
        onNetworkCallbackChanged: (ConnectivityManager.NetworkCallback?) -> Unit = {},
    ): PlatformInterface = object : PlatformInterface {

        override fun openTun(options: TunOptions?): Int {
            val fd = tunFd?.fd ?: return -1
            Log.i(tag, "PlatformInterface.openTun -> returning fd=$fd")
            return fd
        }

        override fun usePlatformAutoDetectInterfaceControl(): Boolean =
            tunFd != null && protectSocket != null

        override fun autoDetectInterfaceControl(fd: Int) {
            protectSocket?.invoke(fd)
        }

        override fun startDefaultInterfaceMonitor(listener: InterfaceUpdateListener?) {
            if (listener == null) return

            notifyBestPhysicalNetwork(tag, connectivityManager, listener)

            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                .build()

            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    notifyNetworkInterface(tag, connectivityManager, network, listener)
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities,
                ) {
                    notifyNetworkInterface(tag, connectivityManager, network, listener)
                }

                override fun onLost(network: Network) {
                    if (!notifyBestPhysicalNetwork(tag, connectivityManager, listener)) {
                        listener.updateDefaultInterface("", -1, false, false)
                    }
                }
            }

            onNetworkCallbackChanged(callback)
            runCatching { connectivityManager.registerNetworkCallback(request, callback) }
        }

        override fun closeDefaultInterfaceMonitor(listener: InterfaceUpdateListener?) {
            onNetworkCallbackChanged(null)
        }

        @Suppress("DEPRECATION")
        override fun getInterfaces(): NetworkInterfaceIterator {
            val result = mutableListOf<NetworkInterface>()
            val seenNames = mutableSetOf<String>()

            // ConnectivityManager.allNetworks works reliably on Android 11–16 where JavaNetworkInterface is restricted.
            for (network in connectivityManager.allNetworks) {
                val caps = connectivityManager.getNetworkCapabilities(network) ?: continue
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) continue
                if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) continue
                val lp = connectivityManager.getLinkProperties(network) ?: continue
                val ifaceName = lp.interfaceName ?: continue
                if (!seenNames.add(ifaceName)) continue

                val addrs = lp.linkAddresses.mapNotNull { la ->
                    val host = la.address?.hostAddress?.substringBefore('%') ?: return@mapNotNull null
                    "$host/${la.prefixLength}"
                }
                if (addrs.isEmpty()) continue

                val dnsList = lp.dnsServers.mapNotNull { it.hostAddress?.substringBefore('%') }
                val ifaceIndex = resolveInterfaceIndex(ifaceName, fallback = result.size + 1)
                val ifaceMtu = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && lp.mtu > 0) {
                    lp.mtu
                } else {
                    runCatching { JavaNetworkInterface.getByName(ifaceName)?.mtu ?: 1500 }.getOrDefault(1500)
                }

                val ifaceType = when {
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Libbox.InterfaceTypeWIFI
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> Libbox.InterfaceTypeCellular
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> Libbox.InterfaceTypeEthernet
                    else -> Libbox.InterfaceTypeOther
                }

                result.add(
                    NetworkInterface().apply {
                        index = ifaceIndex
                        mtu = ifaceMtu
                        name = ifaceName
                        addresses = ListStringIterator(addrs)
                        dnsServer = ListStringIterator(dnsList)
                        type = ifaceType
                        metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
                        // IFF_UP (1) | IFF_BROADCAST (2) | IFF_RUNNING (64) | IFF_MULTICAST (4096)
                        flags = 1 or 2 or 64 or 4096
                    },
                )
            }

            if (tunFd != null) {
                Log.i(tag, "getInterfaces() -> ${result.joinToString { "${it.name}(idx=${it.index})" }}")
            }
            return ListNetworkInterfaceIterator(result)
        }

        override fun underNetworkExtension(): Boolean = false
        override fun includeAllNetworks(): Boolean = false
        override fun clearDNSCache() = Unit
        override fun readWIFIState(): WIFIState? = null
        override fun localDNSTransport(): LocalDNSTransport? = null
        override fun systemCertificates(): StringIterator = ListStringIterator(cachedSystemCerts)
        override fun findConnectionOwner(
            ipProtocol: Int,
            sourceAddress: String?,
            sourcePort: Int,
            destinationAddress: String?,
            destinationPort: Int,
        ): ConnectionOwner = ConnectionOwner()

        override fun registerMyInterface(name: String?) = Unit
        override fun sendNotification(notification: Notification?) = Unit
        override fun cancelNotification(identifier: String?, id: Int) = Unit
        override fun startNeighborMonitor(listener: NeighborUpdateListener?) = Unit
        override fun closeNeighborMonitor(listener: NeighborUpdateListener?) = Unit
        override fun usePlatformAutoRedirect(): Boolean = false
        override fun createAutoRedirect(
            config: ByteArray?,
            handler: AutoRedirectHandler?,
        ): AutoRedirectSession? = null

        override fun usePlatformBridge(): Boolean = false
        override fun createBridge(options: BridgeOptions?): BridgeSession? = null
        override fun usePlatformShell(): Boolean = false
        override fun checkPlatformShell() = Unit
        override fun lookupUser(name: String?): PlatformUser? = null
        override fun lookupSFTPServer(): String = ""
        override fun openShellSession(
            user: PlatformUser?,
            command: String?,
            args: StringIterator?,
            dir: String?,
            rows: Int,
            cols: Int,
        ): ShellSession? = null

        override fun readSystemSSHHostKey(): String = ""
        override fun tailscaleHostname(): String = "lumix-android"
    }

    @Suppress("DEPRECATION")
    private fun notifyBestPhysicalNetwork(
        tag: String,
        cm: ConnectivityManager,
        listener: InterfaceUpdateListener,
    ): Boolean {
        val candidates = cm.allNetworks.filter { net ->
            val caps = cm.getNetworkCapabilities(net) ?: return@filter false
            !caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }

        val best = candidates.firstOrNull { net ->
            val caps = cm.getNetworkCapabilities(net)
            caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true &&
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        } ?: candidates.firstOrNull { net ->
            cm.getNetworkCapabilities(net)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        } ?: candidates.firstOrNull()

        return if (best != null) {
            notifyNetworkInterface(tag, cm, best, listener)
        } else {
            false
        }
    }

    private fun notifyNetworkInterface(
        tag: String,
        cm: ConnectivityManager,
        network: Network,
        listener: InterfaceUpdateListener,
    ): Boolean = runCatching {
        val caps = cm.getNetworkCapabilities(network) ?: return false
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return false
        val linkProps = cm.getLinkProperties(network) ?: return false
        val ifaceName = linkProps.interfaceName ?: return false
        val index = resolveInterfaceIndex(ifaceName, fallback = 1)
        val isExpensive = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        Log.d(tag, "Default physical interface -> $ifaceName (index=$index, expensive=$isExpensive)")
        listener.updateDefaultInterface(ifaceName, index, isExpensive, false)
        true
    }.getOrDefault(false)

    private fun resolveInterfaceIndex(ifaceName: String, fallback: Int): Int =
        runCatching { JavaNetworkInterface.getByName(ifaceName)?.index?.takeIf { it > 0 } }
            .getOrNull() ?: fallback

    /**
     * Loads Android's trusted root CA certificates (including Android 14+ Conscrypt APEX certs)
     * in PEM format so sing-box can verify TLS certificates for Hysteria2, TUIC, Trojan, VLESS+TLS, VMess+TLS, and HTTPS.
     */
    private fun loadAndroidSystemCertificates(): List<String> = runCatching {
        val tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        tmf.init(null as KeyStore?)
        val certs = mutableListOf<String>()
        val encoder = Base64.getMimeEncoder(64, byteArrayOf('\n'.code.toByte()))
        for (tm in tmf.trustManagers) {
            if (tm is X509TrustManager) {
                for (cert: X509Certificate in tm.acceptedIssuers) {
                    val pem = buildString {
                        append("-----BEGIN CERTIFICATE-----\n")
                        append(encoder.encodeToString(cert.encoded))
                        append("\n-----END CERTIFICATE-----\n")
                    }
                    certs.add(pem)
                }
            }
        }
        Log.i(TAG, "Loaded ${certs.size} Android system root CA certificates for sing-box")
        certs
    }.getOrElse { error ->
        Log.w(TAG, "Failed to load Android system CA certificates", error)
        emptyList()
    }

    private class ListStringIterator(private val items: List<String>) : StringIterator {
        private var idx = 0
        override fun hasNext(): Boolean = idx < items.size
        override fun len(): Int = items.size
        override fun next(): String = items[idx++]
    }

    private class ListNetworkInterfaceIterator(
        private val items: List<NetworkInterface>,
    ) : NetworkInterfaceIterator {
        private var idx = 0
        override fun hasNext(): Boolean = idx < items.size
        override fun next(): NetworkInterface = items[idx++]
    }
}
