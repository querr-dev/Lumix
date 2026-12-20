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
    val id: String,
    val name: String,
    val platform: String,
    val port: Int,
    val token: String,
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
 * 100% wire-compatible with Android's `AndroidAirShareManager` (UDP 45454 + ECDH P-256 + AES-256-GCM).
 */
class DesktopAirShareManager {
    companion object {
        const val UDP_DISCOVERY_PORT = 45454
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
    private var udpSocket: DatagramSocket? = null

    private val peerMap = ConcurrentHashMap<String, DesktopAirSharePeer>()
    private val _peers = MutableStateFlow<List<DesktopAirSharePeer>>(emptyList())
    val peers: StateFlow<List<DesktopAirSharePeer>> = _peers.asStateFlow()

    private val _incoming = MutableStateFlow<DesktopAirSharePayload?>(null)
    val incoming: StateFlow<DesktopAirSharePayload?> = _incoming.asStateFlow()

    private val _statusError = MutableStateFlow<String?>(null)
    val statusError: StateFlow<String?> = _statusError.asStateFlow()

    private fun log(msg: String) {
        println("[AirShare] $msg")
    }

    private fun isLanInterface(nif: NetworkInterface): Boolean {
        val name = nif.name.orEmpty().lowercase()
        if (!nif.isUp || nif.isLoopback || nif.isPointToPoint) return false
        val excluded = listOf("tun", "utun", "tap", "wg", "p2p", "docker", "br-", "veth", "virbr", "vmnet", "awdl", "llw")
        return excluded.none { name.startsWith(it) }
    }

    private fun collectBroadcastTargets(): Set<InetAddress> = buildSet {
        runCatching { add(InetAddress.getByName("255.255.255.255")) }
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

    fun dismissIncoming() {
        _incoming.value = null
    }

    fun startReceiver() {
        stopAll()
        _statusError.value = null
        val s = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = s
        val token = UUID.randomUUID().toString().replace("-", "").take(16)

        s.launch {
            val ss = runCatching {
                ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(InetAddress.getByName("0.0.0.0"), 0))
                }
            }.onFailure { err ->
                val msg = "listen=err (${err.message ?: err.javaClass.simpleName})"
                log(msg)
                _statusError.value = err.message ?: err.javaClass.simpleName
            }.getOrNull() ?: return@launch
            serverSocket = ss
            val port = ss.localPort
            log("listen=0.0.0.0:$port advertise=udp:$UDP_DISCOVERY_PORT")

            // UDP broadcast announcements every 1.5s across all active LAN subnet broadcasts + 255.255.255.255
            launch {
                val data = json.encodeToString(
                    DesktopAirShareAnnouncement(
                        id = deviceId,
                        name = deviceName,
                        platform = platformTag,
                        port = port,
                        token = token,
                    ),
                ).toByteArray(Charsets.UTF_8)
                runCatching {
                    DatagramSocket().use { ds ->
                        ds.broadcast = true
                        while (isActive && !ss.isClosed) {
                            val targets = collectBroadcastTargets()
                            targets.forEach { addr ->
                                runCatching { ds.send(DatagramPacket(data, data.size, addr, UDP_DISCOVERY_PORT)) }
                            }
                            delay(1_500L)
                        }
                    }
                }
            }

            while (isActive && !ss.isClosed) {
                val client = runCatching { ss.accept() }.getOrNull() ?: break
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
            if (hello.token != expectedToken) {
                writer.write(json.encodeToString(DesktopHandshakeReply(ok = false)) + "\n")
                writer.flush()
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
            _incoming.value = payload
        }
    }

    fun startDiscovery() {
        stopAll()
        peerMap.clear()
        _peers.value = emptyList()
        val s = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = s

        s.launch {
            runCatching {
                val ds = DatagramSocket(null).apply {
                    reuseAddress = true
                    bind(InetSocketAddress(InetAddress.getByName("0.0.0.0"), UDP_DISCOVERY_PORT))
                    soTimeout = 1_500
                }
                udpSocket = ds
                log("discover=udp:0.0.0.0:$UDP_DISCOVERY_PORT")
                val buf = ByteArray(2048)
                while (isActive && !ds.isClosed) {
                    val pkt = DatagramPacket(buf, buf.size)
                    val ok = runCatching { ds.receive(pkt); true }.getOrDefault(false)
                    if (ok) {
                        val raw = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                        val ann = runCatching { json.decodeFromString<DesktopAirShareAnnouncement>(raw) }.getOrNull()
                        if (ann != null && ann.id != deviceId && ann.port > 0) {
                            val host = pkt.address?.hostAddress ?: continue
                            peerMap[ann.id] = DesktopAirSharePeer(ann.id, ann.name, ann.platform, host, ann.port, ann.token)
                            _peers.value = peerMap.values.sortedBy { it.name.lowercase() }
                        }
                    }
                    val now = System.currentTimeMillis()
                    if (peerMap.entries.removeIf { now - it.value.lastSeenMs > 6_000L }) {
                        _peers.value = peerMap.values.sortedBy { it.name.lowercase() }
                    }
                }
            }
        }
    }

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
                }
            }
        }

    fun stopAll() {
        runCatching { serverSocket?.close() }
        serverSocket = null
        runCatching { udpSocket?.close() }
        udpSocket = null
        scope?.cancel()
        scope = null
    }
}
