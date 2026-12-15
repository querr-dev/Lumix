package app.querr.lumix.desktop

import app.querr.lumix.desktop.core.DesktopRepository
import app.querr.lumix.desktop.core.DesktopSemanticVersion
import app.querr.lumix.desktop.core.DesktopSingBoxEngine
import app.querr.lumix.desktop.core.DesktopUpdateManifestDto
import app.querr.lumix.desktop.model.DesktopRoutingMode
import app.querr.lumix.desktop.model.DesktopServerProfile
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

class LinuxPortVerificationTest {

    @Test
    fun `detectOs distinguishes Linux and Windows`() {
        assertEquals(DesktopOs.LINUX, DesktopPlatform.detectOs("Linux"))
        assertEquals(DesktopOs.LINUX, DesktopPlatform.detectOs("Arch Linux"))
        assertEquals(DesktopOs.WINDOWS, DesktopPlatform.detectOs("Windows 11"))
    }

    @Test
    fun `resolveConfigDir and resolveDataDir follow XDG spec on Linux`() {
        val defaultCfg = DesktopPlatform.resolveConfigDir(DesktopOs.LINUX, emptyMap(), "/home/querr")
        val defaultData = DesktopPlatform.resolveDataDir(DesktopOs.LINUX, emptyMap(), "/home/querr")
        assertTrue(defaultCfg.path.replace('\\', '/').endsWith("/home/querr/.config/lumix"))
        assertTrue(defaultData.path.replace('\\', '/').endsWith("/home/querr/.local/share/lumix"))

        val customEnv = mapOf(
            "XDG_CONFIG_HOME" to "/custom/cfg",
            "XDG_DATA_HOME" to "/custom/data",
        )
        val customCfg = DesktopPlatform.resolveConfigDir(DesktopOs.LINUX, customEnv, "/home/querr")
        val customData = DesktopPlatform.resolveDataDir(DesktopOs.LINUX, customEnv, "/home/querr")
        assertTrue(customCfg.path.replace('\\', '/').endsWith("/custom/cfg/lumix"))
        assertTrue(customData.path.replace('\\', '/').endsWith("/custom/data/lumix"))
    }

    @Test
    fun `executableFileName and normalizeSplitProcessName isolate OS extensions`() {
        assertEquals("sing-box", DesktopPlatform.executableFileName("sing-box", DesktopOs.LINUX))
        assertEquals("xray", DesktopPlatform.executableFileName("xray.exe", DesktopOs.LINUX))
        assertEquals("sing-box.exe", DesktopPlatform.executableFileName("sing-box", DesktopOs.WINDOWS))

        assertEquals("firefox", DesktopPlatform.normalizeSplitProcessName("firefox", DesktopOs.LINUX))
        assertEquals("telegram-desktop", DesktopPlatform.normalizeSplitProcessName("/usr/bin/telegram-desktop", DesktopOs.LINUX))
        assertEquals("firefox.exe", DesktopPlatform.normalizeSplitProcessName("firefox", DesktopOs.WINDOWS))
    }

    @Test
    fun `parseKdeDarkMode and parseKdeAccentColor read Plasma kdeglobals accurately`() {
        val darkKdeGlobals = """
            [General]
            ColorScheme=BreezeDark
            AccentColor=196,183,245

            [Colors:Window]
            BackgroundNormal=35,38,41

            [Colors:Selection]
            BackgroundNormal=61,174,233
        """.trimIndent()
        assertEquals(true, DesktopPlatform.parseKdeDarkMode(darkKdeGlobals))
        assertEquals(0xFFC4B7F5L, DesktopPlatform.parseKdeAccentColor(darkKdeGlobals))

        val lightKdeGlobals = """
            [General]
            ColorScheme=BreezeLight

            [Colors:Window]
            BackgroundNormal=239,240,241

            [Colors:Selection]
            BackgroundNormal=61,174,233
        """.trimIndent()
        assertEquals(false, DesktopPlatform.parseKdeDarkMode(lightKdeGlobals))
        assertEquals(0xFF3DAEE9L, DesktopPlatform.parseKdeAccentColor(lightKdeGlobals))
    }

    @Test
    fun `parseLinuxProcNetDev ignores loopback and virtual bridges`() {
        val sample = """
            Inter-|   Receive                                                |  Transmit
             face |bytes    packets errs drop fifo frame compressed multicast|bytes    packets errs drop fifo colls carrier compressed
                lo: 9999999   1000    0    0    0     0          0         0  9999999   1000    0    0    0     0       0          0
            enp3s0: 1234567    800    0    0    0     0          0         0   654321    500    0    0    0     0       0          0
            docker0: 555555    100    0    0    0     0          0         0   555555    100    0    0    0     0       0          0
             wlan0:  100000    200    0    0    0     0          0         0    50000    100    0    0    0     0       0          0
        """.trimIndent()
        val parsed = DesktopPlatform.parseLinuxProcNetDev(sample)
        assertNotNull(parsed)
        assertEquals(1334567L to 704321L, parsed)
    }

    @Test
    fun `repository stores state in configDir separately from appDataDir`() {
        val tmpRoot = Files.createTempDirectory("lumix-xdg-test").toFile()
        try {
            val cfgDir = File(tmpRoot, "config/lumix")
            val dataDir = File(tmpRoot, "data/lumix")
            val repo = DesktopRepository(configDir = cfgDir, appDataDir = dataDir)
            repo.updateSettings { it.copy(mixedPort = 2099, sendDeviceInfo = false) }

            val stateFile = File(cfgDir, "state.json")
            assertTrue("Expected state.json inside configDir", stateFile.exists())
            assertFalse("state.json must not be duplicated into dataDir", File(dataDir, "state.json").exists())

            val reloaded = DesktopRepository(configDir = cfgDir, appDataDir = dataDir)
            assertEquals(2099, reloaded.state.value.settings.mixedPort)
            assertFalse(reloaded.state.value.settings.sendDeviceInfo)
        } finally {
            tmpRoot.deleteRecursively()
        }
    }

    @Test
    fun `sing-box and xray config builders produce valid configs for Linux split tunneling`() {
        val tmpRoot = Files.createTempDirectory("lumix-engine-test").toFile()
        try {
            val engine = DesktopSingBoxEngine(
                configDir = File(tmpRoot, "config"),
                appDataDir = File(tmpRoot, "data"),
            )
            val profile = DesktopServerProfile(
                id = "test-1",
                name = "DE Reality",
                protocol = "vless",
                serverAddress = "1.2.3.4",
                serverPort = 443,
                rawUri = "vless://11111111-1111-1111-1111-111111111111@1.2.3.4:443?security=reality&sni=example.com&pbk=abc&sid=01&fp=chrome#DE",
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
                splitTunnelApps = setOf("firefox", "telegram-desktop"),
                splitTunnelAllowListMode = true,
            )
            if (DesktopPlatform.isMacOs) {
                assertFalse(sbJson.contains("\"LumixTUN\""))
            } else {
                assertTrue(sbJson.contains("\"interface_name\": \"LumixTUN\""))
            }
            assertTrue(sbJson.contains("\"firefox\""))
            assertTrue(sbJson.contains("\"telegram-desktop\""))

            val xrJson = engine.buildXrayConfigJson(
                profile = profile,
                routingMode = DesktopRoutingMode.BYPASS_RU_AND_LAN,
                httpPort = 2080,
                socksPort = 2081,
            )
            assertTrue(xrJson.contains("\"protocol\": \"vless\""))
            assertTrue(xrJson.contains("\"port\": 2080"))
        } finally {
            tmpRoot.deleteRecursively()
        }
    }

    @Test
    fun `update manifest parses linux asset and compares semver`() {
        val raw = """
            {
              "versionName": "1.1.0",
              "minSupportedVersion": "1.0.0",
              "linux": {
                "url": "https://github.com/querr-dev/Lumix/releases/download/v1.1.0/Lumix-x86_64.AppImage",
                "sha256": "deadbeef",
                "sizeBytes": 12345678
              }
            }
        """.trimIndent()
        val parsed = Json { ignoreUnknownKeys = true }.decodeFromString(DesktopUpdateManifestDto.serializer(), raw)
        assertNotNull(parsed.linux)
        assertTrue(parsed.linux!!.url.endsWith(".AppImage"))
        assertTrue(DesktopSemanticVersion.compare("1.1.0", "1.0.1") > 0)
    }
}
