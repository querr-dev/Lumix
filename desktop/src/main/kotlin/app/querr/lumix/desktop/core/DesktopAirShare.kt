package app.querr.lumix.desktop.core

import app.querr.lumix.desktop.platform.DesktopPlatform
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
import java.net.StandardSocketOptions
import java.nio.channels.DatagramChannel
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

@Serializable
data class DesktopAirSharePayload(
    val version: Int = 1,
    val senderName: String,
    val type: String, // "subscription" | "uri" | "json"
    val title: String,
    val data: String,
)

@Serializable
private data class DesktopAirShareAnnouncement(
    val v: Int = 1,
    val kind: String = "beacon", // "beacon" | "probe" | "reply"
    val id: String,
    val name: String = "",
    val platform: String = "",
    val port: Int = 0,
    val token: String = "",
)

data class DesktopAirSharePeer(
    val id: String,
    val name: String,
    val platform: String,
    val host: String,
    val port: Int,
    val token: String,
    val lastSeenMs: Long = System.currentTimeMillis(),
)

private data class DesktopLanInterface(
    val name: String,
    val nif: NetworkInterface,
    val localIpv4: Inet4Address,
    val broadcast: InetAddress?,
)

@Serializable
private data class DesktopHandshakeHello(val token: String, val pubKey: String)

@Serializable
private data class DesktopHandshakeReply(val ok: Boolean, val pubKey: String = "")

@Serializable
private data class DesktopEncryptedEnvelope(val iv: String, val ct: String)

@Serializable
private data class DesktopTransferAck(val status: String)

object DesktopAirShareCrypto {
    private val rng = SecureRandom()

    fun generateKeyPair(): KeyPair {
        val kpg = KeyPairGenerator.getInstance("EC")
        kpg.initialize(ECGenParameterSpec("secp256r1"), rng)
        return kpg.generateKeyPair()
    }

    fun deriveAesKey(kp: KeyPair, peerPubKeyBase64: String): SecretKeySpec {
        val peerBytes = Base64.getDecoder().decode(peerPubKeyBase64)
        val peerPub = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(peerBytes))
        val ka = KeyAgreement.getInstance("ECDH")
        ka.init(kp.private)
        ka.doPhase(peerPub, true)
        val digest = MessageDigest.getInstance("SHA-256").digest(ka.generateSecret())
        return SecretKeySpec(digest, "AES")
    }

    fun encrypt(key: SecretKeySpec, plain: ByteArray): Pair<String, String> {
        val iv = ByteArray(12).also { rng.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ct = cipher.doFinal(plain)
        return Base64.getEncoder().encodeToString(iv) to Base64.getEncoder().encodeToString(ct)
    }

    fun decrypt(key: SecretKeySpec, ivB64: String, ctB64: String): ByteArray {
        val iv = Base64.getDecoder().decode(ivB64)
        val ct = Base64.getDecoder().decode(ctB64)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return cipher.doFinal(ct)
    }

    fun encodePub(kp: KeyPair): String = Base64.getEncoder().encodeToString(kp.public.encoded)
}

/**
 * Cross-platform LAN "По воздуху" engine for Windows, macOS & Linux.
 * Wire-compatible with Android's `AndroidAirShareManager`:
 * - mDNS `_lumix-share._tcp` (dns-sd on macOS)
 * - UDP port `45454` with interface-bound subnet broadcast + multicast `239.255.45.54`
 * - Symmetric active `PROBE` + direct unicast reply
 * - ECDH P-256 + AES-256-GCM TCP transport
 */
class DesktopAirShareManager {
    companion object {
        const val SERVICE_TYPE = "_lumix-share._tcp"
        const val UDP_DISCOVERY_PORT = 45454
        const val MULTICAST_GROUP = "239.255.45.54"
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    }

    private val deviceId = UUID.randomUUID().toString().take(8)
    private val platformTag = when {
        DesktopPlatform.isMacOs -> "macos"
        DesktopPlatform.isLinux -> "linux"
        else -> "windows"
    }
    private val deviceName = runCatching { InetAddress.getLocalHost().hostName }.getOrNull()
        ?.takeIf { it.isNotBlank() } ?: platformTag.replaceFirstChar { it.uppercase() }

    private var scope: CoroutineScope? = null
    private var serverSocket: ServerSocket? = null
    private var udpListenSocket: DatagramSocket? = null
    private var multicastSocket: MulticastSocket? = null
    private var dnsSdRegisterProc: Process? = null

    private val peerMap = ConcurrentHashMap<String, DesktopAirSharePeer>()
    private val _peers = MutableStateFlow<List<DesktopAirSharePeer>>(emptyList())
    val peers: StateFlow<List<DesktopAirSharePeer>> = _peers.asStateFlow()

    private val _incoming = MutableStateFlow<DesktopAirSharePayload?>(null)
    val incoming: StateFlow<DesktopAirSharePayload?> = _incoming.asStateFlow()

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
        println("[AirShare] $msg")
    }

    private fun isLanInterface(nif: NetworkInterface): Boolean {
        val name = nif.name.orEmpty().lowercase()
        if (!nif.isUp || nif.isLoopback || nif.isPointToPoint) return false
        val excluded = listOf("tun", "utun", "tap", "wg", "p2p", "docker", "br-", "veth", "virbr", "vmnet", "awdl", "llw", "bridge")
        return excluded.none { name.startsWith(it) }
    }

    private fun collectLanInterfaces(): List<DesktopLanInterface> {
        val result = mutableListOf<DesktopLanInterface>()
        runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces()
            while (ifaces != null && ifaces.hasMoreElements()) {
                val nif = ifaces.nextElement()
                if (!isLanInterface(nif)) continue
                for (ia in nif.interfaceAddresses) {
                    val addr = ia.address
                    if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
                        result.add(DesktopLanInterface(nif.name, nif, addr, ia.broadcast))
                    }
                }
            }
        }
        return result
    }

    private fun openUdpListener(): DatagramSocket? {
        return runCatching {
            val channel = DatagramChannel.open(java.net.StandardProtocolFamily.INET)
            channel.setOption(StandardSocketOptions.SO_REUSEADDR, true)
            runCatching { channel.setOption(StandardSocketOptions.SO_REUSEPORT, true) }
            channel.socket().apply {
                soTimeout = 1_000
                bind(InetSocketAddress(InetAddress.getByName("0.0.0.0"), UDP_DISCOVERY_PORT))
            }
        }.onFailure { err ->
            log("udpBind=err (${err.message ?: err.javaClass.simpleName})")
        }.getOrNull()
    }

    private fun openMulticastListener(lanIfaces: List<DesktopLanInterface>): MulticastSocket? {
        return runCatching {
            val group = InetAddress.getByName(MULTICAST_GROUP)
            MulticastSocket(null).apply {
                reuseAddress = true
                soTimeout = 1_000
                bind(InetSocketAddress(InetAddress.getByName("0.0.0.0"), UDP_DISCOVERY_PORT))
                lanIfaces.forEach { li ->
                    runCatching { joinGroup(InetSocketAddress(group, UDP_DISCOVERY_PORT), li.nif) }
                }
            }
        }.onFailure { err ->
            log("multicastBind=err (${err.message ?: err.javaClass.simpleName})")
        }.getOrNull()
    }

    private fun sendUdpAcrossLan(
        bytes: ByteArray,
        lanIfaces: List<DesktopLanInterface>,
        targetPort: Int = UDP_DISCOVERY_PORT,
        replySocket: DatagramSocket? = null,
    ): Boolean {
        var sentAny = false
        val mcast = runCatching { InetAddress.getByName(MULTICAST_GROUP) }.getOrNull()
        val globalBcast = runCatching { InetAddress.getByName("255.255.255.255") }.getOrNull()

        if (lanIfaces.isNotEmpty()) {
            for (li in lanIfaces) {
                runCatching {
                    val sock = replySocket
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
                            li.broadcast?.let { bcast ->
                                runCatching {
                                    ds.send(DatagramPacket(bytes, bytes.size, bcast, targetPort))
                                    sentAny = true
                                }.onFailure { err ->
                                    log("tx ${li.name} -> ${bcast.hostAddress}:$targetPort failed: ${err.message}")
                                }
                            }
                            mcast?.let { mg ->
                                runCatching {
                                    ds.send(DatagramPacket(bytes, bytes.size, mg, targetPort))
                                    sentAny = true
                                }.onFailure { err ->
                                    log("tx ${li.name} -> $MULTICAST_GROUP:$targetPort failed: ${err.message}")
                                }
                            }
                        }
                    }
                }.onFailure { err ->
                    log("txSocket ${li.name} (${li.localIpv4.hostAddress}) failed: ${err.message}")
                }
            }
        }
        // Best-effort global broadcast (may fail with EHOSTUNREACH when VPN TUN owns default route)
        if (!sentAny && globalBcast != null) {
            runCatching {
                DatagramSocket().use { ds ->
                    ds.broadcast = true
                    ds.send(DatagramPacket(bytes, bytes.size, globalBcast, targetPort))
                    sentAny = true
                }
            }
        }
        return sentAny
    }

    private fun startMacOsMdnsAdvertisement(port: Int, token: String): Boolean {
        if (!DesktopPlatform.isMacOs) return false
        return runCatching {
            val safeName = "Lumix-$deviceId"
            val proc = ProcessBuilder(
                "dns-sd", "-R",
                safeName,
                SERVICE_TYPE,
                "local",
                port.toString(),
                "name=${deviceName.replace(" ", "_")}",
                "platform=$platformTag",
                "protocolVersion=1",
                "id=$deviceId",
                "token=$token",
            )
                .redirectErrorStream(true)
                .start()
            dnsSdRegisterProc = proc
            log("mdns=dns-sd -R $safeName $SERVICE_TYPE local $port")
            true
        }.onFailure { err ->
            log("mdns=err (${err.message ?: err.javaClass.simpleName})")
        }.getOrDefault(false)
    }

    fun dismissIncoming() {
        _incoming.value = null
    }

    fun startReceiver() {
        stopAll()
        _statusError.value = null
        val s = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = s
        val token = UUID.randomUUID().toString().replace("-", "").take(16)
        _pairingToken.value = token

        s.launch {
            val lanIfaces = collectLanInterfaces()
            _localIp.value = lanIfaces.firstOrNull()?.localIpv4?.hostAddress
            if (lanIfaces.isEmpty()) {
                _statusError.value = "Нет активного Wi-Fi / LAN интерфейса"
                log("receiver=err no LAN IPv4 interface")
            }

            val ss = runCatching {
                ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(InetAddress.getByName("0.0.0.0"), 0))
                }
            }.onFailure { err ->
                val msg = err.message ?: err.javaClass.simpleName
                log("listen=err ($msg)")
                _statusError.value = msg
            }.getOrNull() ?: return@launch

            serverSocket = ss
            val port = ss.localPort
            _listenPort.value = port

            val mdnsOk = startMacOsMdnsAdvertisement(port, token)
            _activeMode.value = if (mdnsOk) "mDNS / UDP · ожидание" else "UDP · ожидание"
            log("listen=0.0.0.0:$port ip=${_localIp.value ?: "?"} ifaces=${lanIfaces.joinToString { "${it.name}:${it.localIpv4.hostAddress}" }} mdns=$mdnsOk")

            val beaconBytes = json.encodeToString(
                DesktopAirShareAnnouncement(
                    kind = "beacon",
                    id = deviceId,
                    name = deviceName,
                    platform = platformTag,
                    port = port,
                    token = token,
                ),
            ).toByteArray(Charsets.UTF_8)

            val replyBytes = json.encodeToString(
                DesktopAirShareAnnouncement(
                    kind = "reply",
                    id = deviceId,
                    name = deviceName,
                    platform = platformTag,
                    port = port,
                    token = token,
                ),
            ).toByteArray(Charsets.UTF_8)

            // 1. Periodic UDP beacon every 1.0s on interface-bound subnet broadcast + multicast
            launch {
                while (isActive && !ss.isClosed) {
                    val ifacesNow = collectLanInterfaces()
                    _localIp.value = ifacesNow.firstOrNull()?.localIpv4?.hostAddress
                    sendUdpAcrossLan(beaconBytes, ifacesNow)
                    delay(1_000L)
                }
            }

            // 2. Listen for incoming UDP PROBE packets and answer with direct UNICAST reply
            launch {
                val ds = openUdpListener() ?: return@launch
                udpListenSocket = ds
                val mcast = openMulticastListener(lanIfaces)
                multicastSocket = mcast
                val buf = ByteArray(2048)
                while (isActive && !ds.isClosed && !ss.isClosed) {
                    val pkt = DatagramPacket(buf, buf.size)
                    val ok = runCatching { ds.receive(pkt); true }.getOrDefault(false)
                    if (ok) {
                        val raw = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                        val msg = runCatching { json.decodeFromString<DesktopAirShareAnnouncement>(raw) }.getOrNull()
                        if (msg != null && msg.id != deviceId && msg.kind == "probe") {
                            val srcAddr = pkt.address ?: continue
                            val srcPort = pkt.port
                            runCatching {
                                DatagramSocket().use { rs ->
                                    rs.send(DatagramPacket(replyBytes, replyBytes.size, srcAddr, srcPort))
                                    if (srcPort != UDP_DISCOVERY_PORT) {
                                        rs.send(DatagramPacket(replyBytes, replyBytes.size, srcAddr, UDP_DISCOVERY_PORT))
                                    }
                                }
                                log("probe from ${srcAddr.hostAddress}:$srcPort -> unicast reply sent")
                            }.onFailure { err ->
                                log("reply to ${srcAddr.hostAddress}:$srcPort failed: ${err.message}")
                            }
                        }
                    }
                }
            }

            // 3. Accept incoming encrypted TCP transfers
            while (isActive && !ss.isClosed) {
                val client = runCatching { ss.accept() }.getOrNull() ?: break
                log("tcp accept from ${client.inetAddress?.hostAddress}:${client.port}")
                launch { handleClient(client, token) }
            }
        }
    }

    private fun handleClient(socket: Socket, expectedToken: String) {
        socket.use { s ->
            s.soTimeout = 10_000
            val reader = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8))
            val writer = BufferedWriter(OutputStreamWriter(s.getOutputStream(), Charsets.UTF_8))
            val helloRaw = reader.readLine() ?: return
            val hello = runCatching { json.decodeFromString<DesktopHandshakeHello>(helloRaw) }.getOrNull() ?: return
            if (expectedToken.isNotBlank() && hello.token.isNotBlank() && hello.token != expectedToken) {
                writer.write(json.encodeToString(DesktopHandshakeReply(ok = false)) + "\n")
                writer.flush()
                log("handshake rejected: token mismatch")
                return
            }
            val kp = DesktopAirShareCrypto.generateKeyPair()
            val aesKey = DesktopAirShareCrypto.deriveAesKey(kp, hello.pubKey)
            writer.write(json.encodeToString(DesktopHandshakeReply(ok = true, pubKey = DesktopAirShareCrypto.encodePub(kp))) + "\n")
            writer.flush()

            val envRaw = reader.readLine() ?: return
            val env = runCatching { json.decodeFromString<DesktopEncryptedEnvelope>(envRaw) }.getOrNull() ?: return
            val plain = runCatching { DesktopAirShareCrypto.decrypt(aesKey, env.iv, env.ct) }.getOrNull() ?: return
            val payload = runCatching { json.decodeFromString<DesktopAirSharePayload>(String(plain, Charsets.UTF_8)) }.getOrNull() ?: return
            writer.write(json.encodeToString(DesktopTransferAck("delivered")) + "\n")
            writer.flush()
            log("received payload '${payload.title}' from ${payload.senderName}")
            _incoming.value = payload
        }
    }

    fun startDiscovery() {
        stopAll()
        peerMap.clear()
        _peers.value = emptyList()
        _statusError.value = null
        _probesSent.value = 0
        val s = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = s

        s.launch {
            val lanIfaces = collectLanInterfaces()
            _localIp.value = lanIfaces.firstOrNull()?.localIpv4?.hostAddress
            if (lanIfaces.isEmpty()) {
                _statusError.value = "Нет активного Wi-Fi / LAN интерфейса"
            }

            val ds = openUdpListener()
            udpListenSocket = ds
            val mcast = openMulticastListener(lanIfaces)
            multicastSocket = mcast
            _activeMode.value = "UDP PROBE / unicast"
            log("discover=udp:0.0.0.0:$UDP_DISCOVERY_PORT ip=${_localIp.value ?: "?"} ifaces=${lanIfaces.joinToString { "${it.name}:${it.localIpv4.hostAddress}" }}")

            val probeBytes = json.encodeToString(
                DesktopAirShareAnnouncement(
                    kind = "probe",
                    id = deviceId,
                    name = deviceName,
                    platform = platformTag,
                ),
            ).toByteArray(Charsets.UTF_8)

            // Active PROBE loop every 1.2s (receivers answer directly via unicast!)
            launch {
                val probeSocket = runCatching {
                    val li = lanIfaces.firstOrNull()
                    if (li != null) {
                        DatagramSocket(InetSocketAddress(li.localIpv4, 0)).apply {
                            broadcast = true
                            soTimeout = 500
                        }
                    } else {
                        DatagramSocket().apply {
                            broadcast = true
                            soTimeout = 500
                        }
                    }
                }.getOrNull()

                // Listen for unicast replies directly on probeSocket
                if (probeSocket != null) {
                    launch {
                        val buf = ByteArray(2048)
                        while (isActive && !probeSocket.isClosed) {
                            val pkt = DatagramPacket(buf, buf.size)
                            val ok = runCatching { probeSocket.receive(pkt); true }.getOrDefault(false)
                            if (ok) handleIncomingAnnouncement(pkt)
                        }
                    }
                }

                try {
                    while (isActive) {
                        val ifacesNow = collectLanInterfaces()
                        _localIp.value = ifacesNow.firstOrNull()?.localIpv4?.hostAddress
                        val sent = sendUdpAcrossLan(probeBytes, ifacesNow, UDP_DISCOVERY_PORT, probeSocket)
                        if (sent) {
                            _probesSent.value = _probesSent.value + 1
                        } else if (_statusError.value == null) {
                            _statusError.value = "Ошибка отправки UDP PROBE"
                        }
                        delay(1_200L)
                    }
                } finally {
                    runCatching { probeSocket?.close() }
                }
            }

            if (ds != null) {
                val buf = ByteArray(2048)
                while (isActive && !ds.isClosed) {
                    val pkt = DatagramPacket(buf, buf.size)
                    val ok = runCatching { ds.receive(pkt); true }.getOrDefault(false)
                    if (ok) handleIncomingAnnouncement(pkt)
                    val now = System.currentTimeMillis()
                    if (peerMap.entries.removeIf { now - it.value.lastSeenMs > 6_000L }) {
                        _peers.value = peerMap.values.sortedBy { it.name.lowercase() }
                    }
                }
            }
        }
    }

    private fun handleIncomingAnnouncement(pkt: DatagramPacket) {
        val raw = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
        val ann = runCatching { json.decodeFromString<DesktopAirShareAnnouncement>(raw) }.getOrNull() ?: return
        if (ann.id == deviceId || ann.port <= 0 || ann.kind == "probe") return
        val host = pkt.address?.hostAddress ?: return
        peerMap[ann.id] = DesktopAirSharePeer(ann.id, ann.name, ann.platform, host, ann.port, ann.token)
        _peers.value = peerMap.values.sortedBy { it.name.lowercase() }
    }

    suspend fun sendToDirect(
        host: String,
        port: Int,
        token: String,
        type: String,
        title: String,
        data: String,
    ): Result<Unit> = sendToPeer(
        DesktopAirSharePeer(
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

    suspend fun sendToPeer(peer: DesktopAirSharePeer, type: String, title: String, data: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val kp = DesktopAirShareCrypto.generateKeyPair()
                Socket().use { s ->
                    s.connect(InetSocketAddress(peer.host, peer.port), 5_000)
                    s.soTimeout = 10_000
                    val writer = BufferedWriter(OutputStreamWriter(s.getOutputStream(), Charsets.UTF_8))
                    val reader = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8))

                    writer.write(json.encodeToString(DesktopHandshakeHello(peer.token, DesktopAirShareCrypto.encodePub(kp))) + "\n")
                    writer.flush()

                    val reply = json.decodeFromString<DesktopHandshakeReply>(reader.readLine() ?: error("Нет ответа"))
                    if (!reply.ok || reply.pubKey.isBlank()) error("Получатель отклонил соединение")

                    val aesKey = DesktopAirShareCrypto.deriveAesKey(kp, reply.pubKey)
                    val bytes = json.encodeToString(
                        DesktopAirSharePayload(senderName = deviceName, type = type, title = title, data = data),
                    ).toByteArray(Charsets.UTF_8)
                    val (iv, ct) = DesktopAirShareCrypto.encrypt(aesKey, bytes)
                    writer.write(json.encodeToString(DesktopEncryptedEnvelope(iv, ct)) + "\n")
                    writer.flush()

                    val ack = json.decodeFromString<DesktopTransferAck>(reader.readLine() ?: error("Нет подтверждения"))
                    if (ack.status != "delivered") error("Ошибка доставки")
                    log("sent payload '$title' to ${peer.host}:${peer.port}")
                }
            }
        }

    fun stopAll() {
        runCatching { dnsSdRegisterProc?.destroyForcibly() }
        dnsSdRegisterProc = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        runCatching { udpListenSocket?.close() }
        udpListenSocket = null
        runCatching { multicastSocket?.close() }
        multicastSocket = null
        scope?.cancel()
        scope = null
    }
}
