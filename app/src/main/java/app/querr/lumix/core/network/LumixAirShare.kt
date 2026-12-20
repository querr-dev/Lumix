package app.querr.lumix.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.MulticastSocket
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

@Serializable
data class AirSharePayload(
    val version: Int = 1,
    val senderName: String,
    val type: String, // "subscription" | "uri" | "json"
    val title: String,
    val data: String,
)

@Serializable
data class AirShareAnnouncement(
    val v: Int = 1,
    val kind: String = "beacon", // "beacon" | "probe" | "reply"
    val id: String,
    val name: String = "",
    val platform: String = "",
    val port: Int = 0,
    val token: String = "",
)

data class AirSharePeer(
    val id: String,
    val name: String,
    val platform: String,
    val host: String,
    val port: Int,
    val token: String,
    val lastSeenMs: Long = System.currentTimeMillis(),
)

private data class AndroidLanInterface(
    val name: String,
    val nif: NetworkInterface,
    val localIpv4: Inet4Address,
    val broadcast: InetAddress?,
)

@Serializable
private data class HandshakeClientHello(val token: String, val pubKey: String)

@Serializable
private data class HandshakeServerHello(val ok: Boolean, val pubKey: String = "")

@Serializable
private data class EncryptedEnvelope(val iv: String, val ct: String)

@Serializable
private data class TransferAck(val status: String)

object AirShareCrypto {
    private val rng = SecureRandom()

    fun generateEphemeralKeyPair(): KeyPair {
        val kpg = KeyPairGenerator.getInstance("EC")
        kpg.initialize(ECGenParameterSpec("secp256r1"), rng)
        return kpg.generateKeyPair()
    }

    fun deriveAesKey(privateKeyPair: KeyPair, peerPubKeyBase64: String): SecretKeySpec {
        val peerPubBytes = Base64.decode(peerPubKeyBase64, Base64.NO_WRAP)
        val peerPub = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(peerPubBytes))
        val ka = KeyAgreement.getInstance("ECDH")
        ka.init(privateKeyPair.private)
        ka.doPhase(peerPub, true)
        val shared = ka.generateSecret()
        val digest = MessageDigest.getInstance("SHA-256").digest(shared)
        return SecretKeySpec(digest, "AES")
    }

    fun encrypt(key: SecretKeySpec, plaintext: ByteArray): Pair<String, String> {
        val iv = ByteArray(12).also { rng.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ct = cipher.doFinal(plaintext)
        return Base64.encodeToString(iv, Base64.NO_WRAP) to Base64.encodeToString(ct, Base64.NO_WRAP)
    }

    fun decrypt(key: SecretKeySpec, ivBase64: String, ctBase64: String): ByteArray {
        val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
        val ct = Base64.decode(ctBase64, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return cipher.doFinal(ct)
    }

    fun encodePubKey(kp: KeyPair): String = Base64.encodeToString(kp.public.encoded, Base64.NO_WRAP)
}

/**
 * Cross-platform LAN "По воздуху" discovery & ECDH+AES-GCM encrypted transfer engine for Android.
 * Wire-compatible with Desktop (`DesktopAirShare.kt`):
 * - mDNS service type `_lumix-share._tcp.` (Android 14+ `registerServiceInfoCallback`)
 * - UDP port `45454` with interface-bound subnet broadcast + multicast `239.255.45.54`
 * - Symmetric active `PROBE` + direct unicast reply
 * - Acquires WifiManager.MulticastLock strictly while active and releases immediately in [stopAll]
 */
class AndroidAirShareManager(private val context: Context) {

    companion object {
        const val SERVICE_TYPE = "_lumix-share._tcp."
        const val UDP_DISCOVERY_PORT = 45454
        const val MULTICAST_GROUP = "239.255.45.54"
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    }

    private val deviceId = UUID.randomUUID().toString().take(8)
    private val deviceName: String = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android" }
    private val nsdExecutor = Executors.newSingleThreadExecutor()

    private var scope: CoroutineScope? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var serverSocket: ServerSocket? = null
    private var udpListenSocket: DatagramSocket? = null
    private var multicastSocket: MulticastSocket? = null
    private var nsdManager: NsdManager? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null

    private val peerMap = ConcurrentHashMap<String, AirSharePeer>()
    private val _peers = MutableStateFlow<List<AirSharePeer>>(emptyList())
    val peers: StateFlow<List<AirSharePeer>> = _peers.asStateFlow()

    private val _incomingPayload = MutableStateFlow<AirSharePayload?>(null)
    val incomingPayload: StateFlow<AirSharePayload?> = _incomingPayload.asStateFlow()

    private val _isReceiving = MutableStateFlow(false)
    val isReceiving: StateFlow<Boolean> = _isReceiving.asStateFlow()

    private val _isDiscovering = MutableStateFlow(false)
    val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

    private val _statusError = MutableStateFlow<String?>(null)
    val statusError: StateFlow<String?> = _statusError.asStateFlow()

    private val _localIp = MutableStateFlow<String?>(null)
    val localIp: StateFlow<String?> = _localIp.asStateFlow()

    private val _listenPort = MutableStateFlow(0)
    val listenPort: StateFlow<Int> = _listenPort.asStateFlow()

    private val _pairingToken = MutableStateFlow("")
    val pairingToken: StateFlow<String> = _pairingToken.asStateFlow()

    private val _probesSent = MutableStateFlow(0)
    val probesSent: StateFlow<Int> = _probesSent.asStateFlow()

    private val _activeMode = MutableStateFlow("")
    val activeMode: StateFlow<String> = _activeMode.asStateFlow()

    private fun log(msg: String) {
        Log.i("LumixAirShare", "[AirShare] $msg")
    }

    private fun findPhysicalWifiNetwork(): Network? = runCatching {
        val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return@runCatching null
        cm.allNetworks.firstOrNull { net ->
            val caps = cm.getNetworkCapabilities(net) ?: return@firstOrNull false
            (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) &&
                !caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        }
    }.getOrNull()

    private fun isLanInterface(nif: NetworkInterface): Boolean {
        val name = nif.name.orEmpty().lowercase()
        if (!nif.isUp || nif.isLoopback || nif.isPointToPoint) return false
        val excluded = listOf("tun", "utun", "tap", "wg", "p2p", "docker", "br-", "veth", "rmnet", "ccmni", "dummy", "bridge")
        return excluded.none { name.startsWith(it) }
    }

    private fun collectLanInterfaces(): List<AndroidLanInterface> {
        val result = mutableListOf<AndroidLanInterface>()
        runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces()
            while (ifaces != null && ifaces.hasMoreElements()) {
                val nif = ifaces.nextElement()
                if (!isLanInterface(nif)) continue
                for (ia in nif.interfaceAddresses) {
                    val addr = ia.address
                    if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
                        result.add(AndroidLanInterface(nif.name, nif, addr, ia.broadcast))
                    }
                }
            }
        }
        return result
    }

    private fun sendUdpAcrossLan(
        bytes: ByteArray,
        lanIfaces: List<AndroidLanInterface>,
        wifiNet: Network?,
        targetPort: Int = UDP_DISCOVERY_PORT,
        reuseSocket: DatagramSocket? = null,
    ): Boolean {
        var sentAny = false
        val mcast = runCatching { InetAddress.getByName(MULTICAST_GROUP) }.getOrNull()
        val globalBcast = runCatching { InetAddress.getByName("255.255.255.255") }.getOrNull()

        if (lanIfaces.isNotEmpty()) {
            for (li in lanIfaces) {
                runCatching {
                    val sock = reuseSocket
                    if (sock != null && !sock.isClosed) {
                        sock.broadcast = true
                        li.broadcast?.let { bcast ->
                            runCatching {
                                sock.send(DatagramPacket(bytes, bytes.size, bcast, targetPort))
                                sentAny = true
                            }
                        }
                        mcast?.let { mg ->
                            runCatching {
                                sock.send(DatagramPacket(bytes, bytes.size, mg, targetPort))
                                sentAny = true
                            }
                        }
                    } else {
                        DatagramSocket(InetSocketAddress(li.localIpv4, 0)).use { ds ->
                            ds.broadcast = true
                            runCatching { wifiNet?.bindSocket(ds) }
                            li.broadcast?.let { bcast ->
                                runCatching {
                                    ds.send(DatagramPacket(bytes, bytes.size, bcast, targetPort))
                                    sentAny = true
                                }
                            }
                            mcast?.let { mg ->
                                runCatching {
                                    ds.send(DatagramPacket(bytes, bytes.size, mg, targetPort))
                                    sentAny = true
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!sentAny && globalBcast != null) {
            runCatching {
                DatagramSocket().use { ds ->
                    ds.broadcast = true
                    runCatching { wifiNet?.bindSocket(ds) }
                    ds.send(DatagramPacket(bytes, bytes.size, globalBcast, targetPort))
                    sentAny = true
                }
            }
        }
        return sentAny
    }

    fun dismissIncoming() {
        _incomingPayload.value = null
    }

    fun reportError(message: String) {
        _statusError.value = message
        log("uiError=$message")
    }

    private fun acquireMulticastLock() {
        if (multicastLock?.isHeld == true) return
        runCatching {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            multicastLock = wm?.createMulticastLock("lumix_airshare_lock")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            if (multicastLock?.isHeld == true) multicastLock?.release()
        }
        multicastLock = null
    }

    /**
     * Starts publishing this device as an active receiver ONLY while the "По воздуху" receiver UI is open.
     */
    fun startReceiver() {
        stopAll()
        acquireMulticastLock()
        _statusError.value = null
        val newScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = newScope
        _isReceiving.value = true

        val oneTimeToken = UUID.randomUUID().toString().replace("-", "").take(16)
        _pairingToken.value = oneTimeToken

        newScope.launch {
            val wifiNet = findPhysicalWifiNetwork()
            val lanIfaces = collectLanInterfaces()
            _localIp.value = lanIfaces.firstOrNull()?.localIpv4?.hostAddress
            if (lanIfaces.isEmpty()) {
                _statusError.value = "Нет активного Wi-Fi подключения"
            }

            val ss = runCatching {
                ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(InetAddress.getByName("0.0.0.0"), 0))
                }
            }.onFailure { err ->
                log("listen=err (${err.message ?: err.javaClass.simpleName})")
                _statusError.value = err.message ?: err.javaClass.simpleName
            }.getOrNull() ?: return@launch

            serverSocket = ss
            val port = ss.localPort
            _listenPort.value = port
            _activeMode.value = "mDNS / UDP · ожидание"
            log("listen=0.0.0.0:$port ip=${_localIp.value ?: "?"} multicastLock=${multicastLock?.isHeld == true} wifiNet=${wifiNet != null}")

            // 1. Register mDNS via NsdManager
            runCatching {
                val mgr = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
                nsdManager = mgr
                val info = NsdServiceInfo().apply {
                    serviceName = "Lumix-$deviceId"
                    serviceType = SERVICE_TYPE
                    setPort(port)
                    setAttribute("name", deviceName)
                    setAttribute("platform", "android")
                    setAttribute("protocolVersion", "1")
                    setAttribute("id", deviceId)
                    setAttribute("token", oneTimeToken)
                }
                val listener = object : NsdManager.RegistrationListener {
                    override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {
                        log("nsd registered=${serviceInfo.serviceName}")
                    }
                    override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                        log("nsd register failed code=$errorCode")
                    }
                    override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit
                    override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                }
                registrationListener = listener
                mgr?.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
            }

            val beaconBytes = json.encodeToString(
                AirShareAnnouncement(
                    kind = "beacon",
                    id = deviceId,
                    name = deviceName,
                    platform = "android",
                    port = port,
                    token = oneTimeToken,
                ),
            ).toByteArray(Charsets.UTF_8)

            val replyBytes = json.encodeToString(
                AirShareAnnouncement(
                    kind = "reply",
                    id = deviceId,
                    name = deviceName,
                    platform = "android",
                    port = port,
                    token = oneTimeToken,
                ),
            ).toByteArray(Charsets.UTF_8)

            // 2. Periodic UDP beacon every 1.0s on interface-bound subnet broadcast + multicast
            launch {
                while (isActive && !ss.isClosed) {
                    val ifacesNow = collectLanInterfaces()
                    _localIp.value = ifacesNow.firstOrNull()?.localIpv4?.hostAddress
                    sendUdpAcrossLan(beaconBytes, ifacesNow, wifiNet)
                    delay(1_000L)
                }
            }

            // 3. Listen for incoming UDP PROBE packets and answer directly via UNICAST
            launch {
                runCatching {
                    val ds = DatagramSocket(null).apply {
                        reuseAddress = true
                        bind(InetSocketAddress(InetAddress.getByName("0.0.0.0"), UDP_DISCOVERY_PORT))
                        soTimeout = 1_000
                    }
                    runCatching { wifiNet?.bindSocket(ds) }
                    udpListenSocket = ds

                    val mcast = runCatching {
                        val group = InetAddress.getByName(MULTICAST_GROUP)
                        MulticastSocket(null).apply {
                            reuseAddress = true
                            soTimeout = 1_000
                            bind(InetSocketAddress(InetAddress.getByName("0.0.0.0"), UDP_DISCOVERY_PORT))
                            lanIfaces.forEach { li ->
                                runCatching { joinGroup(InetSocketAddress(group, UDP_DISCOVERY_PORT), li.nif) }
                            }
                        }
                    }.getOrNull()
                    multicastSocket = mcast

                    val buf = ByteArray(2048)
                    while (isActive && !ds.isClosed && !ss.isClosed) {
                        val pkt = DatagramPacket(buf, buf.size)
                        val got = runCatching { ds.receive(pkt); true }.getOrDefault(false)
                        if (got) {
                            val raw = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                            val msg = runCatching { json.decodeFromString<AirShareAnnouncement>(raw) }.getOrNull()
                            if (msg != null && msg.id != deviceId && msg.kind == "probe") {
                                val srcAddr = pkt.address ?: continue
                                val srcPort = pkt.port
                                runCatching {
                                    DatagramSocket().use { rs ->
                                        runCatching { wifiNet?.bindSocket(rs) }
                                        rs.send(DatagramPacket(replyBytes, replyBytes.size, srcAddr, srcPort))
                                        if (srcPort != UDP_DISCOVERY_PORT) {
                                            rs.send(DatagramPacket(replyBytes, replyBytes.size, srcAddr, UDP_DISCOVERY_PORT))
                                        }
                                    }
                                    log("probe from ${srcAddr.hostAddress}:$srcPort -> unicast reply sent")
                                }
                            }
                        }
                    }
                }
            }

            // 4. Accept incoming encrypted TCP transfers
            while (isActive && !ss.isClosed) {
                val client = runCatching { ss.accept() }.getOrNull() ?: break
                log("tcp accept from ${client.inetAddress?.hostAddress}:${client.port}")
                launch { handleIncomingClient(client, oneTimeToken) }
            }
        }
    }

    private fun handleIncomingClient(socket: Socket, expectedToken: String) {
        socket.use { s ->
            s.soTimeout = 10_000
            val reader = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8))
            val writer = BufferedWriter(OutputStreamWriter(s.getOutputStream(), Charsets.UTF_8))

            val helloRaw = reader.readLine() ?: return
            val hello = runCatching { json.decodeFromString<HandshakeClientHello>(helloRaw) }.getOrNull() ?: return
            if (expectedToken.isNotBlank() && hello.token.isNotBlank() && hello.token != expectedToken) {
                writer.write(json.encodeToString(HandshakeServerHello(ok = false)) + "\n")
                writer.flush()
                return
            }

            val kp = AirShareCrypto.generateEphemeralKeyPair()
            val aesKey = AirShareCrypto.deriveAesKey(kp, hello.pubKey)
            writer.write(json.encodeToString(HandshakeServerHello(ok = true, pubKey = AirShareCrypto.encodePubKey(kp))) + "\n")
            writer.flush()

            val envRaw = reader.readLine() ?: return
            val env = runCatching { json.decodeFromString<EncryptedEnvelope>(envRaw) }.getOrNull() ?: return
            val plain = runCatching { AirShareCrypto.decrypt(aesKey, env.iv, env.ct) }.getOrNull() ?: return
            val payload = runCatching {
                json.decodeFromString<AirSharePayload>(String(plain, Charsets.UTF_8))
            }.getOrNull() ?: return

            writer.write(json.encodeToString(TransferAck(status = "delivered")) + "\n")
            writer.flush()

            _incomingPayload.value = payload
        }
    }

    /**
     * Discovers active Lumix AirShare receivers via mDNS (Android 14+ safe API) + active UDP PROBE/unicast.
     */
    fun startDiscovery() {
        stopAll()
        acquireMulticastLock()
        peerMap.clear()
        _peers.value = emptyList()
        _statusError.value = null
        _probesSent.value = 0
        val newScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = newScope
        _isDiscovering.value = true
        _activeMode.value = "mDNS / UDP PROBE"

        // 1. mDNS discovery
        runCatching {
            val mgr = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
            nsdManager = mgr
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {
                    log("nsd discovery started: $regType")
                }

                override fun onServiceFound(service: NsdServiceInfo) {
                    if (!service.serviceType.contains("lumix-share")) return
                    log("nsd found: ${service.serviceName}")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        runCatching {
                            mgr?.registerServiceInfoCallback(
                                service,
                                nsdExecutor,
                                object : NsdManager.ServiceInfoCallback {
                                    override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {
                                        log("nsd callback failed code=$errorCode")
                                    }
                                    override fun onServiceUpdated(serviceInfo: NsdServiceInfo) {
                                        handleResolvedService(serviceInfo)
                                    }
                                    override fun onServiceLost() = Unit
                                    override fun onServiceInfoCallbackUnregistered() = Unit
                                },
                            )
                        }
                    } else {
                        runCatching {
                            @Suppress("DEPRECATION")
                            mgr?.resolveService(
                                service,
                                object : NsdManager.ResolveListener {
                                    override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                                        log("nsd resolve failed code=$errorCode")
                                    }
                                    override fun onServiceResolved(resolved: NsdServiceInfo) {
                                        handleResolvedService(resolved)
                                    }
                                },
                            )
                        }
                    }
                }

                override fun onServiceLost(service: NsdServiceInfo) = Unit
                override fun onDiscoveryStopped(serviceType: String) = Unit
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                    log("nsd start discovery failed code=$errorCode")
                }
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            }
            discoveryListener = listener
            mgr?.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }

        // 2. Active UDP PROBE + listener (subnet broadcast + multicast + direct unicast reply)
        newScope.launch {
            val wifiNet = findPhysicalWifiNetwork()
            val lanIfaces = collectLanInterfaces()
            _localIp.value = lanIfaces.firstOrNull()?.localIpv4?.hostAddress
            if (lanIfaces.isEmpty()) {
                _statusError.value = "Нет активного Wi-Fi подключения"
            }

            val probeBytes = json.encodeToString(
                AirShareAnnouncement(
                    kind = "probe",
                    id = deviceId,
                    name = deviceName,
                    platform = "android",
                ),
            ).toByteArray(Charsets.UTF_8)

            // Probe socket receives direct unicast replies even if UDP 45454 is busy
            launch {
                val ps = runCatching {
                    val li = lanIfaces.firstOrNull()
                    val sock = if (li != null) {
                        DatagramSocket(InetSocketAddress(li.localIpv4, 0))
                    } else {
                        DatagramSocket()
                    }
                    sock.broadcast = true
                    sock.soTimeout = 500
                    runCatching { wifiNet?.bindSocket(sock) }
                    sock
                }.getOrNull()

                if (ps != null) {
                    launch {
                        val buf = ByteArray(2048)
                        while (isActive && !ps.isClosed) {
                            val pkt = DatagramPacket(buf, buf.size)
                            val got = runCatching { ps.receive(pkt); true }.getOrDefault(false)
                            if (got) handleIncomingAnnouncement(pkt)
                        }
                    }
                }

                try {
                    while (isActive) {
                        val ifacesNow = collectLanInterfaces()
                        _localIp.value = ifacesNow.firstOrNull()?.localIpv4?.hostAddress
                        val sent = sendUdpAcrossLan(probeBytes, ifacesNow, wifiNet, UDP_DISCOVERY_PORT, ps)
                        if (sent) {
                            _probesSent.value = _probesSent.value + 1
                        }
                        delay(1_200L)
                    }
                } finally {
                    runCatching { ps?.close() }
                }
            }

            runCatching {
                val ds = DatagramSocket(null).apply {
                    reuseAddress = true
                    bind(InetSocketAddress(InetAddress.getByName("0.0.0.0"), UDP_DISCOVERY_PORT))
                    soTimeout = 1_000
                }
                runCatching { wifiNet?.bindSocket(ds) }
                udpListenSocket = ds
                log("discover=udp:0.0.0.0:$UDP_DISCOVERY_PORT ip=${_localIp.value ?: "?"} multicastLock=${multicastLock?.isHeld == true} wifiNet=${wifiNet != null}")
                val buf = ByteArray(2048)
                while (isActive && !ds.isClosed) {
                    val pkt = DatagramPacket(buf, buf.size)
                    val got = runCatching { ds.receive(pkt); true }.getOrDefault(false)
                    if (got) handleIncomingAnnouncement(pkt)
                    pruneStalePeers()
                }
            }.onFailure { err ->
                log("udp discover err=${err.message ?: err.javaClass.simpleName}")
                _statusError.value = err.message ?: err.javaClass.simpleName
            }
        }
    }

    private fun handleResolvedService(resolved: NsdServiceInfo) {
        val hostAddr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            resolved.hostAddresses.firstOrNull { it is Inet4Address }?.hostAddress
                ?: resolved.hostAddresses.firstOrNull()?.hostAddress
        } else {
            @Suppress("DEPRECATION")
            resolved.host?.hostAddress
        } ?: return
        val attrs = resolved.attributes
        val id = attrs["id"]?.toString(Charsets.UTF_8) ?: resolved.serviceName
        if (id == deviceId) return
        val name = attrs["name"]?.toString(Charsets.UTF_8)?.replace("_", " ") ?: resolved.serviceName
        val platform = attrs["platform"]?.toString(Charsets.UTF_8) ?: "unknown"
        val token = attrs["token"]?.toString(Charsets.UTF_8) ?: ""
        recordPeer(AirSharePeer(id, name, platform, hostAddr, resolved.port, token))
    }

    private fun handleIncomingAnnouncement(pkt: DatagramPacket) {
        val raw = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
        val ann = runCatching { json.decodeFromString<AirShareAnnouncement>(raw) }.getOrNull() ?: return
        if (ann.id == deviceId || ann.port <= 0 || ann.kind == "probe") return
        val host = pkt.address?.hostAddress ?: return
        recordPeer(AirSharePeer(ann.id, ann.name, ann.platform, host, ann.port, ann.token))
    }

    private fun recordPeer(peer: AirSharePeer) {
        peerMap[peer.id] = peer.copy(lastSeenMs = System.currentTimeMillis())
        _peers.value = peerMap.values.sortedBy { it.name.lowercase() }
    }

    private fun pruneStalePeers() {
        val now = System.currentTimeMillis()
        val removed = peerMap.entries.removeIf { now - it.value.lastSeenMs > 6_000L }
        if (removed) {
            _peers.value = peerMap.values.sortedBy { it.name.lowercase() }
        }
    }

    suspend fun sendToDirect(
        host: String,
        port: Int,
        token: String,
        type: String,
        title: String,
        data: String,
    ): Result<Unit> = sendToPeer(
        AirSharePeer(
            id = "direct-$host-$port",
            name = "$host:$port",
            platform = "unknown",
            host = host.trim(),
            port = port,
            token = token.trim(),
        ),
        type,
        title,
        data,
    )

    /**
     * Encrypts and sends [payload] to [peer] over a one-time ECDH + AES-256-GCM TCP session.
     */
    suspend fun sendToPeer(peer: AirSharePeer, type: String, title: String, data: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val kp = AirShareCrypto.generateEphemeralKeyPair()
                val wifiNet = findPhysicalWifiNetwork()
                Socket().use { s ->
                    runCatching { wifiNet?.bindSocket(s) }
                    s.connect(InetSocketAddress(peer.host, peer.port), 5_000)
                    log("connect=${peer.host}:${peer.port} ok")
                    s.soTimeout = 10_000
                    val writer = BufferedWriter(OutputStreamWriter(s.getOutputStream(), Charsets.UTF_8))
                    val reader = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8))

                    writer.write(
                        json.encodeToString(
                            HandshakeClientHello(token = peer.token, pubKey = AirShareCrypto.encodePubKey(kp)),
                        ) + "\n",
                    )
                    writer.flush()

                    val serverHelloRaw = reader.readLine() ?: error("Нет ответа от получателя")
                    val serverHello = json.decodeFromString<HandshakeServerHello>(serverHelloRaw)
                    if (!serverHello.ok || serverHello.pubKey.isBlank()) {
                        error("Получатель отклонил соединение")
                    }

                    val aesKey = AirShareCrypto.deriveAesKey(kp, serverHello.pubKey)
                    val payloadBytes = json.encodeToString(
                        AirSharePayload(
                            senderName = deviceName,
                            type = type,
                            title = title,
                            data = data,
                        ),
                    ).toByteArray(Charsets.UTF_8)

                    val (iv, ct) = AirShareCrypto.encrypt(aesKey, payloadBytes)
                    writer.write(json.encodeToString(EncryptedEnvelope(iv = iv, ct = ct)) + "\n")
                    writer.flush()

                    val ackRaw = reader.readLine() ?: error("Нет подтверждения доставки")
                    val ack = json.decodeFromString<TransferAck>(ackRaw)
                    if (ack.status != "delivered") error("Ошибка доставки")
                }
            }
        }

    fun stopAll() {
        _isReceiving.value = false
        _isDiscovering.value = false
        runCatching { registrationListener?.let { nsdManager?.unregisterService(it) } }
        runCatching { discoveryListener?.let { nsdManager?.stopServiceDiscovery(it) } }
        registrationListener = null
        discoveryListener = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        runCatching { udpListenSocket?.close() }
        udpListenSocket = null
        runCatching { multicastSocket?.close() }
        multicastSocket = null
        scope?.cancel()
        scope = null
        releaseMulticastLock()
    }
}
