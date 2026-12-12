package com.vyron.vpn

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.net.URLDecoder

object XrayConfig {

    private const val SOCKS_PORT = 10808

    fun build(link: String): String {
        val value = link.trim()
        val scheme = value.substringBefore("://").lowercase()

        val outbound = when (scheme) {
            "vmess" -> vmess(value)
            "vless" -> vless(value)
            "trojan" -> trojan(value)
            "ss", "shadowsocks" -> shadowsocks(value)
            else -> throw IllegalArgumentException(
                "Protocol tidak didukung: $scheme"
            )
        }

        val inbounds = JSONArray().put(
            JSONObject()
                .put("tag", "socks-in")
                .put("listen", "127.0.0.1")
                .put("port", SOCKS_PORT)
                .put("protocol", "socks")
                .put(
                    "settings",
                    JSONObject()
                        .put("auth", "noauth")
                        .put("udp", true)
                )
        )

        val outbounds = JSONArray()
            .put(outbound)
            .put(
                JSONObject()
                    .put("tag", "direct")
                    .put("protocol", "freedom")
            )
            .put(
                JSONObject()
                    .put("tag", "block")
                    .put("protocol", "blackhole")
            )

        return JSONObject()
            .put("log", JSONObject().put("loglevel", "warning"))
            .put("inbounds", inbounds)
            .put("outbounds", outbounds)
            .put(
                "routing",
                JSONObject()
                    .put("domainStrategy", "AsIs")
                    .put(
                        "rules",
                        JSONArray().put(
                            JSONObject()
                                .put("type", "field")
                                .put("inboundTag", JSONArray().put("socks-in"))
                                .put("outboundTag", "proxy")
                        )
                    )
            )
            .toString(2)
    }

    private fun vmess(link: String): JSONObject {
        val payload = link.substringAfter("://").substringBefore("#")
        val json = JSONObject(decodeBase64(payload))

        val server = json.getString("add")
        val port = json.getInt("port")
        val id = json.getString("id")

        val user = JSONObject()
            .put("id", id)
            .put("alterId", json.optInt("aid", 0))
            .put("security", json.optString("scy", "auto"))

        val stream = streamSettings(
            network = json.optString("net", "tcp"),
            security = json.optString("tls", ""),
            serverName = json.optString("sni", ""),
            host = json.optString("host", ""),
            path = json.optString("path", ""),
            serviceName = json.optString("path", ""),
            fingerprint = json.optString("fp", "")
        )

        return JSONObject()
            .put("tag", "proxy")
            .put("protocol", "vmess")
            .put(
                "settings",
                JSONObject().put(
                    "vnext",
                    JSONArray().put(
                        JSONObject()
                            .put("address", server)
                            .put("port", port)
                            .put("users", JSONArray().put(user))
                    )
                )
            )
            .put("streamSettings", stream)
    }

    private fun vless(link: String): JSONObject {
        val uri = URI(link)
        val query = query(uri.rawQuery)

        val user = JSONObject()
            .put("id", uri.rawUserInfo ?: "")
            .put("encryption", query["encryption"] ?: "none")

        query["flow"]?.takeIf { it.isNotBlank() }?.let {
            user.put("flow", it)
        }

        val stream = streamSettings(
            network = query["type"] ?: "tcp",
            security = query["security"] ?: "",
            serverName = query["sni"] ?: "",
            host = query["host"] ?: "",
            path = query["path"] ?: "",
            serviceName = query["serviceName"] ?: "",
            fingerprint = query["fp"] ?: "",
            publicKey = query["pbk"] ?: "",
            shortId = query["sid"] ?: "",
            spiderX = query["spx"] ?: ""
        )

        return JSONObject()
            .put("tag", "proxy")
            .put("protocol", "vless")
            .put(
                "settings",
                JSONObject().put(
                    "vnext",
                    JSONArray().put(
                        JSONObject()
                            .put("address", uri.host)
                            .put("port", uri.port)
                            .put("users", JSONArray().put(user))
                    )
                )
            )
            .put("streamSettings", stream)
    }

    private fun trojan(link: String): JSONObject {
        val uri = URI(link)
        val query = query(uri.rawQuery)

        val stream = streamSettings(
            network = query["type"] ?: "tcp",
            security = query["security"] ?: "tls",
            serverName = query["sni"] ?: "",
            host = query["host"] ?: "",
            path = query["path"] ?: "",
            serviceName = query["serviceName"] ?: "",
            fingerprint = query["fp"] ?: ""
        )

        return JSONObject()
            .put("tag", "proxy")
            .put("protocol", "trojan")
            .put(
                "settings",
                JSONObject().put(
                    "servers",
                    JSONArray().put(
                        JSONObject()
                            .put("address", uri.host)
                            .put("port", uri.port)
                            .put("password", uri.rawUserInfo ?: "")
                    )
                )
            )
            .put("streamSettings", stream)
    }

    private fun shadowsocks(link: String): JSONObject {
        var body = link.substringAfter("://").substringBefore("#")
        body = body.substringBefore("?")

        val fragment = link.substringAfter("#", "")
        var name = decode(fragment)

        val method: String
        val password: String
        val server: String
        val port: Int

        if (body.contains("@")) {
            val parts = body.split("@", limit = 2)
            val credentials = decodeBase64IfNeeded(parts[0])
            val auth = credentials.split(":", limit = 2)

            require(auth.size == 2) {
                "Format Shadowsocks tidak valid"
            }

            method = auth[0]
            password = auth[1]

            val address = URI("ss://${parts[1]}")
            server = address.host ?: ""
            port = address.port

        } else {
            val decoded = decodeBase64(body)
            val parts = decoded.substringBefore("#").split("@", limit = 2)
            val auth = parts[0].split(":", limit = 2)

            require(parts.size == 2 && auth.size == 2) {
                "Format Shadowsocks tidak valid"
            }

            method = auth[0]
            password = auth[1]

            val address = URI("ss://${parts[1]}")
            server = address.host ?: ""
            port = address.port
        }

        require(server.isNotBlank() && port in 1..65535) {
            "Server Shadowsocks tidak valid"
        }

        if (name.isBlank()) name = "Shadowsocks"

        return JSONObject()
            .put("tag", "proxy")
            .put("protocol", "shadowsocks")
            .put(
                "settings",
                JSONObject().put(
                    "servers",
                    JSONArray().put(
                        JSONObject()
                            .put("address", server)
                            .put("port", port)
                            .put("method", method)
                            .put("password", password)
                    )
                )
            )
    }

    private fun streamSettings(
        network: String,
        security: String,
        serverName: String,
        host: String,
        path: String,
        serviceName: String,
        fingerprint: String,
        publicKey: String = "",
        shortId: String = "",
        spiderX: String = ""
    ): JSONObject {

        val result = JSONObject()
            .put("network", network)

        when (network) {
            "ws" -> {
                result.put(
                    "wsSettings",
                    JSONObject()
                        .put("path", path.ifBlank { "/" })
                        .put(
                            "headers",
                            JSONObject().put("Host", host)
                        )
                )
            }

            "grpc" -> {
                result.put(
                    "grpcSettings",
                    JSONObject()
                        .put("serviceName", serviceName)
                        .put("multiMode", false)
                )
            }
        }

        when (security.lowercase()) {
            "tls" -> {
                val tls = JSONObject()
                    .put("allowInsecure", false)

                if (serverName.isNotBlank()) {
                    tls.put("serverName", serverName)
                }

                if (fingerprint.isNotBlank()) {
                    tls.put("fingerprint", fingerprint)
                }

                result.put("security", "tls")
                    .put("tlsSettings", tls)
            }

            "reality" -> {
                val reality = JSONObject()
                    .put("show", false)
                    .put("fingerprint", fingerprint.ifBlank { "chrome" })
                    .put("serverName", serverName)
                    .put("publicKey", publicKey)
                    .put("shortId", shortId)
                    .put("spiderX", spiderX)

                result.put("security", "reality")
                    .put("realitySettings", reality)
            }

            else -> result.put("security", "none")
        }

        return result
    }

    private fun query(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()

        return raw.split("&").associate { item ->
            val parts = item.split("=", limit = 2)
            decode(parts[0]) to decode(parts.getOrElse(1) { "" })
        }
    }

    private fun decode(value: String): String {
        return URLDecoder.decode(
            value.replace("+", "%2B"),
            "UTF-8"
        )
    }

    private fun decodeBase64(value: String): String {
        val clean = value.trim()
            .replace('-', '+')
            .replace('_', '/')

        return String(
            Base64.decode(
                clean,
                Base64.DEFAULT
            ),
            Charsets.UTF_8
        )
    }

    private fun decodeBase64IfNeeded(value: String): String {
        return try {
            decodeBase64(value)
        } catch (_: Exception) {
            value
        }
    }
}
