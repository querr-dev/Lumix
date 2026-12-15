package app.querr.lumix.desktop

import app.querr.lumix.desktop.core.DesktopDeepLinkCommand
import app.querr.lumix.desktop.core.DesktopDeepLinkParser
import app.querr.lumix.desktop.core.DesktopQrCode
import app.querr.lumix.desktop.core.DesktopRepository
import app.querr.lumix.desktop.core.DesktopSingBoxEngine
import app.querr.lumix.desktop.core.DesktopUpdateManifestDto
import app.querr.lumix.desktop.model.DesktopRoutingMode
import app.querr.lumix.desktop.model.DesktopServerProfile
import app.querr.lumix.desktop.model.DesktopSettings
import app.querr.lumix.desktop.model.DesktopTunnelMode
import app.querr.lumix.desktop.platform.DesktopOs
import app.querr.lumix.desktop.platform.DesktopPlatform
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class MacOsPortVerificationTest {

    @Test
    fun `detectOs distinguishes macOS, Linux, and Windows`() {
        assertEquals(DesktopOs.MACOS, DesktopPlatform.detectOs("Mac OS X"))
        assertEquals(DesktopOs.MACOS, DesktopPlatform.detectOs("Darwin"))
        assertEquals(DesktopOs.LINUX, DesktopPlatform.detectOs("Linux"))
        assertEquals(DesktopOs.WINDOWS, DesktopPlatform.detectOs("Windows 11"))
    }

    @Test
    fun `resolveConfigDir and resolveDataDir follow macOS Application Support convention`() {
        val cfg = DesktopPlatform.resolveConfigDir(DesktopOs.MACOS, emptyMap(), "/Users/alex")
        val data = DesktopPlatform.resolveDataDir(DesktopOs.MACOS, emptyMap(), "/Users/alex")
        assertTrue(cfg.path.replace('\\', '/').endsWith("/Users/alex/Library/Application Support/Lumix"))
        assertEquals(cfg, data)
    }

    @Test
    fun `executableFileName and normalizeSplitProcessName work for macOS`() {
        assertEquals("sing-box", DesktopPlatform.executableFileName("sing-box", DesktopOs.MACOS))
        assertEquals("xray", DesktopPlatform.executableFileName("xray.exe", DesktopOs.MACOS))
        assertEquals("Safari", DesktopPlatform.normalizeSplitProcessName("/Applications/Safari.app", DesktopOs.MACOS))
        assertEquals("Telegram", DesktopPlatform.normalizeSplitProcessName("Telegram.app", DesktopOs.MACOS))
    }

    @Test
    fun `parseMacOsAccentCode maps AppleAccentColor values`() {
        assertEquals(0xFF8E8E93L, DesktopPlatform.parseMacOsAccentCode(-1))
        assertEquals(0xFF007AFFL, DesktopPlatform.parseMacOsAccentCode(4))
        assertEquals(0xFFAF52DEL, DesktopPlatform.parseMacOsAccentCode(5))
        assertEquals(null, DesktopPlatform.parseMacOsAccentCode(null))
    }

    @Test
    fun `parseMacOsNetstatIbn sums physical Link rows and skips loopback and utun`() {
        val sample = """
            Name       Mtu   Network       Address            Ipkts Ierrs     Ibytes    Opkts Oerrs     Obytes  Coll
            lo0        16384 <Link#1>                          6521     0   12374600     6521     0   12374600     0
            lo0        16384 127           127.0.0.1           6521     -   12374600     6521     -   12374600     0
            en0        1500  <Link#5>    b7:42:68:83:e5:e8        0     0       1000        0     0       2000     0
            en1        1500  <Link#6>    42:28:a7:59:43:da    65888     0   19201568   106891     0  138444361     0
            en1        1500  10.143.193/24 10.143.193.135     65888     -   19201568   106891     -  138444361     -
            utun225    1500  <Link#11>                         9634     0    6178582     5799     0    4161090     0
        """.trimIndent()
        val parsed = DesktopPlatform.parseMacOsNetstatIbn(sample)
        assertNotNull(parsed)
        assertEquals(19202568L to 138446361L, parsed)
    }

    @Test
    fun `sing-box TUN config omits LumixTUN interface_name on macOS`() {
        val tmpRoot = Files.createTempDirectory("lumix-macos-engine-test").toFile()
        try {
            val engine = DesktopSingBoxEngine(
                configDir = File(tmpRoot, "config"),
                appDataDir = File(tmpRoot, "data"),
            )
            val profile = DesktopServerProfile(
                id = "test-mac",
                name = "NL Reality",
                protocol = "vless",
                serverAddress = "1.2.3.4",
                serverPort = 443,
                rawUri = "vless://11111111-1111-1111-1111-111111111111@1.2.3.4:443?security=reality&sni=example.com&pbk=abc&sid=01&fp=chrome#NL",
                credential = "11111111-1111-1111-1111-111111111111",
                security = "reality",
                sni = "example.com",
                realityPublicKey = "abc",
                realityShortId = "01",
                fingerprint = "chrome",
            )
            val sbJson = engine.buildSingBoxConfigJson(
                profile = profile,
                routingMode = DesktopRoutingMode.PER_APP,
                tunnelMode = DesktopTunnelMode.TUN,
                mixedPort = 2080,
                splitTunnelApps = setOf("Safari", "Telegram"),
                splitTunnelAllowListMode = true,
            )
            if (DesktopPlatform.isMacOs) {
                assertFalse("macOS utun must not use LumixTUN interface_name", sbJson.contains("LumixTUN"))
            }
            assertTrue(sbJson.contains("\"Safari\""))
            assertTrue(sbJson.contains("\"Telegram\""))

            val repo = DesktopRepository(configDir = File(tmpRoot, "cfg"), appDataDir = File(tmpRoot, "cfg"))
            assertNotNull(repo.getOrCreateDeviceHwid())
        } finally {
            tmpRoot.deleteRecursively()
        }
    }

    @Test
    fun `sanitizeHttpHeaderValue strips NBSP, em-dash, and non-ASCII from macOS computer names`() {
        assertEquals("MacBook Pro - alex", DesktopPlatform.sanitizeHttpHeaderValue("MacBook Pro\u00A0— alex"))
        assertEquals("Mac", DesktopPlatform.sanitizeHttpHeaderValue("Mac"))
        assertEquals(null, DesktopPlatform.sanitizeHttpHeaderValue("Макбук"))
    }

    @Test
    fun `lumix deep link parser handles import, connect, disconnect, toggle, and mode`() {
        val importUri = DesktopDeepLinkParser.buildImportUri("https://example.com/sub?a=1", "My Sub")
        val parsedImport = DesktopDeepLinkParser.parse(importUri) as? DesktopDeepLinkCommand.Import
        assertNotNull(parsedImport)
        assertEquals("https://example.com/sub?a=1", parsedImport!!.url)
        assertEquals("My Sub", parsedImport.name)

        assertEquals(DesktopDeepLinkCommand.Connect(null), DesktopDeepLinkParser.parse("lumix://connect"))
        assertEquals(DesktopDeepLinkCommand.Connect("DE Fast"), DesktopDeepLinkParser.parse("lumix://connect?profile=DE+Fast"))
        assertEquals(DesktopDeepLinkCommand.Disconnect, DesktopDeepLinkParser.parse("lumix://disconnect"))
        assertEquals(DesktopDeepLinkCommand.Toggle, DesktopDeepLinkParser.parse("lumix://toggle"))
        assertEquals(DesktopDeepLinkCommand.SetMode(DesktopTunnelMode.TUN), DesktopDeepLinkParser.parse("lumix://mode?type=tun"))
        assertEquals(DesktopDeepLinkCommand.SetMode(DesktopTunnelMode.SYSTEM_PROXY), DesktopDeepLinkParser.parse("lumix://mode?type=proxy"))
    }

    @Test
    fun `allowLan defaults to false and QR generator produces valid bitmap`() {
        assertFalse(DesktopSettings().allowLan)
        val qr = DesktopQrCode.generateQrBitmap("lumix://connect", sizePx = 256)
        assertNotNull(qr)
        assertEquals(256, qr!!.width)
    }

    @Test
    fun `update manifest parses macos asset`() {
        val raw = """
            {
              "versionName": "1.1.0",
              "minSupportedVersion": "1.0.0",
              "macos": {
                "url": "https://github.com/querr-dev/Lumix/releases/download/v1.1.0/Lumix-macOS-x64.dmg",
                "sha256": "cafebabe",
                "sizeBytes": 54321000
              }
            }
        """.trimIndent()
        val parsed = Json { ignoreUnknownKeys = true }.decodeFromString(DesktopUpdateManifestDto.serializer(), raw)
        assertNotNull(parsed.macos)
        assertTrue(parsed.macos!!.url.endsWith(".dmg"))
    }
}
