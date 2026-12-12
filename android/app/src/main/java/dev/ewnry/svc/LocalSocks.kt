package dev.ewnry.svc

import org.json.JSONArray
import org.json.JSONObject

internal object LocalSocks {
    fun configure(source: String, proxyOnly: Boolean): String {
        val config = JSONObject(source)
        val inbounds = if (proxyOnly) JSONArray() else config.getJSONArray("inbounds")
        val tag = if (proxyOnly) "svc-tun" else "svc-local-socks"
        inbounds.put(JSONObject().put("tag", tag).put("listen", "127.0.0.1")
            .put("port", 10808).put("protocol", "socks")
            .put("settings", JSONObject().put("auth", "noauth").put("udp", true).put("ip", "127.0.0.1"))
            .put("sniffing", JSONObject().put("enabled", true).put("routeOnly", true)
                .put("destOverride", JSONArray(listOf("http", "tls", "quic")))))
        return config.put("inbounds", inbounds).toString()
    }
}
