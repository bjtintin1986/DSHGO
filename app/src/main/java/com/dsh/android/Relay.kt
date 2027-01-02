package com.dsh.android

import android.content.Context
import android.util.Log
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL

internal data class Relay(
    val host: String,
    val httpPort: Int,
    val gateKey: String,
    val sshUser: String,
    val sshPort: Int,
    val remotePort: Int
) {
    val entryUrl: String get() = "http://$host:$httpPort/?k=$gateKey"
}

internal object RelayConfig {
    private const val CACHE_KEY = "relay_cache"
    private const val PROBE_TIMEOUT_MS = 1200
    private val FEEDS = listOf(
        "http://dsh.hubgeek.top/dshgo-relays.json",
        "https://key.hubgeek.top/dshgo-relays.json"
    )

    @Volatile
    private var active: String? = null

    fun current(): String? = active

    private fun parse(text: String): List<Relay> {
        val root = JSONObject(text)
        val arr = root.optJSONArray("relays") ?: return emptyList()
        val defaultKey = root.optString("gateKey", "")
        val out = ArrayList<Relay>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val host = o.optString("host", "").trim()
            if (host.isEmpty()) continue
            out.add(
                Relay(
                    host = host,
                    httpPort = o.optInt("httpPort", 30001),
                    gateKey = o.optString("gateKey", defaultKey),
                    sshUser = o.optString("sshUser", "administrator"),
                    sshPort = o.optInt("sshPort", 22),
                    remotePort = o.optInt("remotePort", 20001)
                )
            )
        }
        return out
    }

    private fun fetch(ctx: Context): List<Relay> {
        val prefs = ctx.getSharedPreferences("dsh_prefs", Context.MODE_PRIVATE)
        for (feed in FEEDS) {
            try {
                val conn = (URL(feed).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 4000
                    readTimeout = 4000
                    requestMethod = "GET"
                }
                val text = try {
                    conn.inputStream.bufferedReader().use { it.readText() }
                } finally {
                    conn.disconnect()
                }
                val list = parse(text)
                if (list.isNotEmpty()) {
                    prefs.edit().putString(CACHE_KEY, text).apply()
                    return list
                }
            } catch (e: Exception) {
                Log.w("dshgo", "relay feed failed: $feed", e)
            }
        }
        val cached = prefs.getString(CACHE_KEY, null)
        if (cached != null) {
            try {
                return parse(cached)
            } catch (_: Exception) {
            }
        }
        return emptyList()
    }

    private fun reachable(host: String, port: Int): Boolean = try {
        Socket().use { it.connect(InetSocketAddress(host, port), PROBE_TIMEOUT_MS) }
        true
    } catch (_: Exception) {
        false
    }

    fun refresh(ctx: Context): String? {
        val list = fetch(ctx)
        for (r in list) {
            if (reachable(r.host, r.httpPort)) {
                active = r.entryUrl
                return active
            }
        }
        val fallback = list.firstOrNull()?.entryUrl
        if (fallback != null) active = fallback
        return active
    }
}
