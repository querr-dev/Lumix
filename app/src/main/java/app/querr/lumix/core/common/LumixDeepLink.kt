package app.querr.lumix.core.common

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed interface LumixDeepLinkCommand {
    data class Import(val url: String, val name: String? = null) : LumixDeepLinkCommand
    data class Connect(val profileName: String? = null) : LumixDeepLinkCommand
    data object Disconnect : LumixDeepLinkCommand
    data object Toggle : LumixDeepLinkCommand
    data class SetMode(val mode: String) : LumixDeepLinkCommand
}

object LumixDeepLinkParser {

    fun isLumixUri(raw: String?): Boolean =
        raw?.trim()?.startsWith("lumix://", ignoreCase = true) == true

    fun parse(rawUri: String): LumixDeepLinkCommand? {
        val trimmed = rawUri.trim()
        if (!trimmed.startsWith("lumix://", ignoreCase = true)) return null
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        val action = (uri.host?.takeIf { it.isNotBlank() } ?: uri.path?.trimStart('/'))
            ?.lowercase()
            .orEmpty()
        val params = parseQueryParams(uri.rawQuery.orEmpty())

        return when (action) {
            "import" -> {
                val targetUrl = params["url"]?.trim()?.takeIf { it.isNotBlank() } ?: return null
                val name = params["name"]?.trim()?.takeIf { it.isNotBlank() }
                LumixDeepLinkCommand.Import(url = targetUrl, name = name)
            }
            "connect" -> {
                val profile = params["profile"]?.trim()?.takeIf { it.isNotBlank() }
                LumixDeepLinkCommand.Connect(profileName = profile)
            }
            "disconnect" -> LumixDeepLinkCommand.Disconnect
            "toggle" -> LumixDeepLinkCommand.Toggle
            "mode" -> {
                val type = params["type"]?.trim()?.lowercase()
                if (type == "tun" || type == "proxy") LumixDeepLinkCommand.SetMode(type) else null
            }
            else -> null
        }
    }

    fun buildImportUri(url: String, name: String? = null): String {
        val encodedUrl = URLEncoder.encode(url.trim(), StandardCharsets.UTF_8.name())
        val encodedName = name?.trim()?.takeIf { it.isNotBlank() }?.let {
            "&name=${URLEncoder.encode(it, StandardCharsets.UTF_8.name())}"
        }.orEmpty()
        return "lumix://import?url=$encodedUrl$encodedName"
    }

    private fun parseQueryParams(rawQuery: String): Map<String, String> {
        if (rawQuery.isBlank()) return emptyMap()
        val result = linkedMapOf<String, String>()
        rawQuery.split('&').forEach { pair ->
            if (pair.isBlank()) return@forEach
            val idx = pair.indexOf('=')
            val key = if (idx >= 0) pair.substring(0, idx) else pair
            val value = if (idx >= 0) pair.substring(idx + 1) else ""
            val decodedKey = runCatching { URLDecoder.decode(key, StandardCharsets.UTF_8.name()) }.getOrDefault(key).lowercase()
            val decodedVal = runCatching { URLDecoder.decode(value, StandardCharsets.UTF_8.name()) }.getOrDefault(value)
            if (decodedKey.isNotBlank()) {
                result[decodedKey] = decodedVal
            }
        }
        return result
    }
}
