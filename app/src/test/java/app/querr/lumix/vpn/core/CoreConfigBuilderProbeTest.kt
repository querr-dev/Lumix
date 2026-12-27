package app.querr.lumix.vpn.core

import app.querr.lumix.domain.model.ProtocolType
import app.querr.lumix.domain.model.ServerProfile
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreConfigBuilderProbeTest {

    private val builder = CoreConfigBuilder()

    @Test
    fun `buildProbeConfig creates headless mixed inbounds without tun`() {
        val vless = ServerProfile(
            id = "v1",
            subscriptionId = null,
            name = "DE VLESS",
            protocol = ProtocolType.VLESS,
            serverAddress = "de.example.com",
            serverPort = 443,
            credential = "11111111-1111-1111-1111-111111111111",
            security = "reality",
            sni = "example.com",
            realityPublicKey = "pub",
            realityShortId = "abcd",
            rawUri = "vless://test",
        )
        val wg = ServerProfile(
            id = "w1",
            subscriptionId = null,
            name = "NL WG",
            protocol = ProtocolType.WIREGUARD,
            serverAddress = "nl.example.com",
            serverPort = 51820,
            credential = "privkey",
            extraParams = mapOf("peer_public_key" to "peerpub"),
            rawUri = "wireguard://test",
        )

        val raw = builder.buildProbeConfig(
            entries = listOf(
                CoreConfigBuilder.ProbeEntry(vless, tag = "p0", localPort = 39001),
                CoreConfigBuilder.ProbeEntry(wg, tag = "p1", localPort = 39002),
            ),
        )
        val root = Json.parseToJsonElement(raw).jsonObject

        val inbounds = root["inbounds"]!!.jsonArray
        assertEquals(2, inbounds.size)
        assertFalse(inbounds.any { it.jsonObject["type"]!!.jsonPrimitive.content == "tun" })
        assertTrue(inbounds.all { it.jsonObject["type"]!!.jsonPrimitive.content == "mixed" })
        assertTrue(inbounds.all { it.jsonObject["listen"]!!.jsonPrimitive.content == "127.0.0.1" })

        val outbounds = root["outbounds"]!!.jsonArray
        assertTrue(outbounds.any { it.jsonObject["tag"]!!.jsonPrimitive.content == "p0" })
        assertTrue(outbounds.any { it.jsonObject["tag"]!!.jsonPrimitive.content == "direct" })
        assertFalse(outbounds.any { it.jsonObject["tag"]!!.jsonPrimitive.content == "p1" })

        val endpoints = root["endpoints"]!!.jsonArray
        assertEquals(1, endpoints.size)
        assertEquals("p1", endpoints[0].jsonObject["tag"]!!.jsonPrimitive.content)

        val rules = root["route"]!!.jsonObject["rules"]!!.jsonArray
        assertEquals(2, rules.size)
        assertEquals("p0", rules[0].jsonObject["outbound"]!!.jsonPrimitive.content)
        assertEquals("p1", rules[1].jsonObject["outbound"]!!.jsonPrimitive.content)
        assertNotNull(root["route"]!!.jsonObject["default_domain_resolver"])
    }
}
