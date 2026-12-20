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
import kotlinx.coroutines.Job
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
import java.net.InetAddress
import java.net.InetSocketAddress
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
    val id: String,
    val name: String,
    val platform: String,
    val port: Int,
    val token: String,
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
 * - mDNS service type `_lumix-share._tcp.` + UDP broadcast fallback on port `45454`
 * - Acquires WifiManager.MulticastLock strictly while active and releases immediately in [stopAll]
 */
class AndroidAirShareManager(private val context: Context) {

    companion object {
        const val SERVICE_TYPE = "_lumix-share._tcp."
        const val UDP_DISCOVERY_PORT = 45454
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    }

    private val deviceId = UUID.randomUUID().toString().take(8)
    private val deviceName: String = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android" }

    private var scope: CoroutineScope? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var serverSocket: ServerSocket? = null
    private var udpListenSocket: DatagramSocket? = null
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
        val excluded = listOf("tun", "utun", "tap", "wg", "p2p", "docker", "br-", "veth", "rmnet", "ccmni", "dummy")
        return excluded.none { name.startsWith(it) }
    }

    fun dismissIncoming() {
        _incomingPayload.value = null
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
        val newScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = newScope
        _isReceiving.value = true

        val oneTimeToken = UUID.randomUUID().toString().replace("-", "").take(16)

        newScope.launch {
            val wifiNet = findPhysicalWifiNetwork()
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
            log("listen=0.0.0.0:$port multicastLock=${multicastLock?.isHeld == true} wifiNet=${wifiNet != null}")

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
                    override fun onServiceRegistered(serviceInfo: NsdServiceInfo) = Unit
                    override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                    override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit
                    override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                }
                registrationListener = listener
                mgr?.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
            }

            // 2. Periodic UDP broadcast fallback every 1.5s
            launch {
                val ann = json.encodeToString(
                    AirShareAnnouncement(
                        id = deviceId,
                        name = deviceName,
                        platform = "android",
                        port = port,
                        token = oneTimeToken,
                    ),
                ).toByteArray(Charsets.UTF_8)

                runCatching {
                    DatagramSocket().use { ds ->
                        ds.broadcast = true
                        runCatching { wifiNet?.bindSocket(ds) }
                        while (isActive && !ss.isClosed) {
                            val targets = buildSet {
                                add(InetAddress.getByName("255.255.255.255"))
                                runCatching {
                                    val ifaces = NetworkInterface.getNetworkInterfaces()
                                    while (ifaces != null && ifaces.hasMoreElements()) {
                                        val nif = ifaces.nextElement()
                                        if (!isLanInterface(nif)) continue
                                        nif.interfaceAddresses.forEach { ia ->
                                            ia.broadcast?.let { add(it) }
                                        }
                                    }
                                }
                            }
                            targets.forEach { addr ->
                                runCatching { ds.send(DatagramPacket(ann, ann.size, addr, UDP_DISCOVERY_PORT)) }
                            }
                            delay(1_500L)
                        }
                    }
                }
            }

            // 3. Accept incoming encrypted TCP transfers
            while (isActive && !ss.isClosed) {
                val client = runCatching { ss.accept() }.getOrNull() ?: break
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
            if (hello.token != expectedToken) {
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
     * Discovers active Lumix AirShare receivers on the local network via mDNS + UDP broadcast.
     */
    fun startDiscovery() {
        stopAll()
        acquireMulticastLock()
        peerMap.clear()
        _peers.value = emptyList()
        val newScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = newScope
        _isDiscovering.value = true

        // 1. mDNS discovery
        runCatching {
            val mgr = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
            nsdManager = mgr
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) = Unit
                override fun onServiceFound(service: NsdServiceInfo) {
                    if (!service.serviceType.contains("lumix-share")) return
                    runCatching {
                        mgr?.resolveService(service, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                            override fun onServiceResolved(resolved: NsdServiceInfo) {
                                val host = resolved.host?.hostAddress ?: return
                                val attrs = resolved.attributes
                                val id = attrs["id"]?.toString(Charsets.UTF_8) ?: resolved.serviceName
                                if (id == deviceId) return
                                val name = attrs["name"]?.toString(Charsets.UTF_8) ?: resolved.serviceName
                                val platform = attrs["platform"]?.toString(Charsets.UTF_8) ?: "unknown"
                                val token = attrs["token"]?.toString(Charsets.UTF_8) ?: return
                                recordPeer(AirSharePeer(id, name, platform, host, resolved.port, token))
                            }
                        })
                    }
                }
                override fun onServiceLost(service: NsdServiceInfo) = Unit
                override fun onDiscoveryStopped(serviceType: String) = Unit
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            }
            discoveryListener = listener
            mgr?.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }

        // 2. UDP broadcast listener fallback on port 45454
        newScope.launch {
            runCatching {
                val wifiNet = findPhysicalWifiNetwork()
                val ds = DatagramSocket(null).apply {
                    reuseAddress = true
                    bind(InetSocketAddress(InetAddress.getByName("0.0.0.0"), UDP_DISCOVERY_PORT))
                    soTimeout = 1_500
                }
                runCatching { wifiNet?.bindSocket(ds) }
                udpListenSocket = ds
                log("discover=udp:0.0.0.0:$UDP_DISCOVERY_PORT multicastLock=${multicastLock?.isHeld == true} wifiNet=${wifiNet != null}")
                val buf = ByteArray(2048)
                while (isActive && !ds.isClosed) {
                    val pkt = DatagramPacket(buf, buf.size)
                    val got = runCatching { ds.receive(pkt); true }.getOrDefault(false)
                    if (got) {
                        val raw = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                        val ann = runCatching { json.decodeFromString<AirShareAnnouncement>(raw) }.getOrNull()
                        if (ann != null && ann.id != deviceId && ann.port > 0) {
                            val host = pkt.address?.hostAddress ?: continue
                            recordPeer(AirSharePeer(ann.id, ann.name, ann.platform, host, ann.port, ann.token))
                        }
                    }
                    pruneStalePeers()
                }
            }
        }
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
        scope?.cancel()
        scope = null
        releaseMulticastLock()
    }
}
