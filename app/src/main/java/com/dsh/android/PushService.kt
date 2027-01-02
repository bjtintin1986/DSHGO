package com.dsh.android

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.widget.RemoteViews
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class PushService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    @Volatile
    private var stopped = false
    @Volatile
    private var linkNotified = false
    @Volatile
    private var ticks = 0

    private val poll = object : Runnable {
        override fun run() {
            if (stopped) return
            Thread {
                try {
                    if (ticks % 20 == 0) RelayConfig.refresh(applicationContext)
                    ticks += 1
                    fetchOnce()
                } catch (_: Exception) {
                }
                if (!stopped) handler.postDelayed(this, POLL_INTERVAL_MS)
            }.start()
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannels()
        startForeground(FOREGROUND_ID, foregroundNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        stopped = false
        handler.removeCallbacks(poll)
        handler.post(poll)
        return START_STICKY
    }

    override fun onDestroy() {
        stopped = true
        handler.removeCallbacks(poll)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_EVENTS, "DSHGO 会话消息", NotificationManager.IMPORTANCE_HIGH)
            )
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_SERVICE, "DSHGO 后台服务", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    private fun builder(channel: String): Notification.Builder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(this, channel)
        else Notification.Builder(this)

    private fun openAppIntent(): PendingIntent {
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        else PendingIntent.FLAG_UPDATE_CURRENT
        return PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), flags)
    }

    private fun foregroundNotification(): Notification =
        builder(CHANNEL_SERVICE)
            .setContentTitle("DshGo 运行中")
            .setContentText("正在监听 DeepSeek Harness 会话信息")
            .setSmallIcon(R.drawable.ic_stat_dsh)
            .setContentIntent(openAppIntent())
            .setOngoing(true)
            .build()

    private fun fetchOnce() {
        val prefs = getSharedPreferences("dsh_prefs", MODE_PRIVATE)
        var lastId = prefs.getLong("push_last_id", 0L)
        val base = cloudEntryUrl().replace("/?k=", "/__pull?k=")
        val conn = URL(base + "&since=" + lastId).openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        val text = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        val nmLink = getSystemService(NotificationManager::class.java)
        if (!linkNotified) {
            linkNotified = true
            postCentered(nmLink, LINK_ID, "中继链路已连接", "")
        }
        val messages = JSONObject(text).optJSONArray("messages") ?: return
        val nm = getSystemService(NotificationManager::class.java)
        for (i in 0 until messages.length()) {
            val m = messages.getJSONObject(i)
            val id = m.optLong("id")
            if (id <= lastId) continue
            lastId = id
            val title = m.optString("title", "DSHGO")
            val body = m.optString("body", "")
            postCentered(nm, id.toInt(), title, body)
        }
        prefs.edit().putLong("push_last_id", lastId).apply()
    }

    private fun postCentered(nm: NotificationManager, id: Int, title: String, body: String) {
        val rv = RemoteViews(packageName, R.layout.notification_center)
        rv.setTextViewText(R.id.n_title, title)
        rv.setTextViewText(R.id.n_body, body)
        rv.setViewVisibility(R.id.n_body, if (body.isBlank()) android.view.View.GONE else android.view.View.VISIBLE)
        val n = builder(CHANNEL_EVENTS)
            .setSmallIcon(R.drawable.ic_stat_dsh)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent())
            .setCustomContentView(rv)
            .setCustomBigContentView(rv)
            .build()
        nm.notify(id, n)
    }

    companion object {
        const val CHANNEL_EVENTS = "capy_events"
        const val CHANNEL_SERVICE = "dshgo_service"
        const val FOREGROUND_ID = 1001
        const val LINK_ID = 1002
        const val POLL_INTERVAL_MS = 15000L
    }
}
