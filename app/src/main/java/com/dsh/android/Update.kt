package com.dsh.android

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

internal data class UpdateInfo(val version: String, val url: String, val force: Boolean = false, val minVersion: String = "")

internal fun shouldForceUpdate(info: UpdateInfo, current: String): Boolean =
    info.force || (info.minVersion.isNotEmpty() && isNewerVersion(info.minVersion, current))

private val UPDATE_FEEDS = listOf(
    "https://cnb.cool/tintin1986/DSHGO/-/git/raw/main/latest.json",
    "https://gitcode.com/tintin1986/DSHGO/-/raw/main/latest.json",
    "https://raw.githubusercontent.com/bjtintin1986/DSHGO/main/latest.json"
)

private fun httpGet(url: String, timeoutMs: Int = 10000): String {
    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = timeoutMs
        readTimeout = timeoutMs
        requestMethod = "GET"
    }
    return try {
        conn.inputStream.bufferedReader().use { it.readText() }
    } finally {
        conn.disconnect()
    }
}

internal fun isNewerVersion(remote: String, current: String): Boolean {
    fun parts(v: String) = v.trim().trimStart('v').split('.').map { it.toIntOrNull() ?: 0 }
    val a = parts(remote)
    val b = parts(current)
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
    }
    return false
}

internal fun currentVersion(ctx: Context): String =
    try {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "0"
    } catch (_: Exception) {
        "0"
    }

internal fun fetchLatestUpdate(): UpdateInfo? {
    for (feed in UPDATE_FEEDS) {
        try {
            val json = JSONObject(httpGet(feed)).optJSONObject("app") ?: continue
            val version = json.optString("version", "")
            val urls = json.optJSONObject("urls") ?: continue
            val url = listOf("cnb", "gitcode", "gitee", "github")
                .mapNotNull { urls.optString(it, "").takeIf { u -> u.startsWith("http") } }
                .firstOrNull() ?: continue
            if (version.isNotEmpty()) {
                return UpdateInfo(
                    version = version,
                    url = url,
                    force = json.optBoolean("force", false),
                    minVersion = json.optString("minVersion", "")
                )
            }
        } catch (_: Exception) {
        }
    }
    return null
}

internal fun downloadUpdate(ctx: Context, info: UpdateInfo): File? {
    return try {
        val conn = (URL(info.url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 30000
            requestMethod = "GET"
            instanceFollowRedirects = true
        }
        val target = File(ctx.filesDir, "update.apk")
        conn.inputStream.use { input ->
            target.outputStream().use { out -> input.copyTo(out) }
        }
        conn.disconnect()
        if (target.length() > 1024 * 1024) target else null
    } catch (_: Exception) {
        null
    }
}

internal fun installUpdate(ctx: Context, file: File) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !ctx.packageManager.canRequestPackageInstalls()) {
        try {
            ctx.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
        }
        return
    }
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, "application/vnd.android.package-archive")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    ctx.startActivity(intent)
}
