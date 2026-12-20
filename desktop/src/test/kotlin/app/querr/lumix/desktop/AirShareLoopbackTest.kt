package app.querr.lumix.desktop

import app.querr.lumix.desktop.core.DesktopAirShareCrypto
import app.querr.lumix.desktop.core.DesktopAirShareManager
import app.querr.lumix.desktop.core.DesktopAirSharePeer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket

class AirShareLoopbackTest {

    @Test
    fun ecdhAesGcmRoundtripPreservesUnicodeAndUrls() {
        val alice = DesktopAirShareCrypto.generateKeyPair()
        val bob = DesktopAirShareCrypto.generateKeyPair()

        val alicePub = DesktopAirShareCrypto.encodePub(alice)
        val bobPub = DesktopAirShareCrypto.encodePub(bob)

        val aliceKey = DesktopAirShareCrypto.deriveAesKey(alice, bobPub)
        val bobKey = DesktopAirShareCrypto.deriveAesKey(bob, alicePub)

        assertTrue("Derived AES keys must match", aliceKey.encoded.contentEquals(bobKey.encoded))

        val secretPayload = "vless://12345678-1234-1234-1234-1234567890ab@example.com:443?security=reality#🇩🇪 Германия"
        val (iv, ct) = DesktopAirShareCrypto.encrypt(aliceKey, secretPayload.toByteArray(Charsets.UTF_8))
        val decrypted = String(DesktopAirShareCrypto.decrypt(bobKey, iv, ct), Charsets.UTF_8)

        assertEquals(secretPayload, decrypted)
    }

    @Test
    fun loopbackTcpTransferSucceedsEndToEnd() = runBlocking {
        val token = "TESTTOKEN1234567"
        val ss = ServerSocket(0, 4, InetAddress.getByName("127.0.0.1"))
        val port = ss.localPort
        var receivedLine: String? = null
        var decryptedPayload: String? = null

        val serverThread = Thread {
            ss.use { server ->
                server.accept().use { client ->
                    client.soTimeout = 5_000
                    val reader = BufferedReader(InputStreamReader(client.getInputStream(), Charsets.UTF_8))
                    val writer = BufferedWriter(OutputStreamWriter(client.getOutputStream(), Charsets.UTF_8))

                    val hello = reader.readLine()
                    assertNotNull(hello)
                    val peerPub = Regex("\"pubKey\":\"([^\"]+)\"").find(hello)?.groupValues?.get(1)
                    assertNotNull(peerPub)

                    val kp = DesktopAirShareCrypto.generateKeyPair()
                    val aesKey = DesktopAirShareCrypto.deriveAesKey(kp, peerPub!!)
                    writer.write("{\"ok\":true,\"pubKey\":\"${DesktopAirShareCrypto.encodePub(kp)}\"}\n")
                    writer.flush()

                    val env = reader.readLine()
                    receivedLine = env
                    val iv = Regex("\"iv\":\"([^\"]+)\"").find(env)?.groupValues?.get(1)!!
                    val ct = Regex("\"ct\":\"([^\"]+)\"").find(env)?.groupValues?.get(1)!!
                    decryptedPayload = String(DesktopAirShareCrypto.decrypt(aesKey, iv, ct), Charsets.UTF_8)

                    writer.write("{\"status\":\"delivered\"}\n")
                    writer.flush()
                }
            }
        }
        serverThread.start()

        val sender = DesktopAirShareManager()
        val peer = DesktopAirSharePeer(
            id = "loopback",
            name = "TestReceiver",
            platform = "android",
            host = "127.0.0.1",
            port = port,
            token = token,
        )
        val result = sender.sendToPeer(peer, "subscription", "Test Sub", "https://example.com/sub/abc")
        serverThread.join(5_000)

        assertTrue("sendToPeer should succeed: ${result.exceptionOrNull()}", result.isSuccess)
        assertNotNull(receivedLine)
        assertTrue(decryptedPayload?.contains("https://example.com/sub/abc") == true)
    }
}
