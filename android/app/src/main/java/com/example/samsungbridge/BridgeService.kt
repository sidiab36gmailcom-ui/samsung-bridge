package com.example.samsungbridge

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.IBinder
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class BridgeService : Service() {
    private var scheduler = Executors.newSingleThreadScheduledExecutor()
    private var baseUrl: String = "https://samsung-bridge-ahip.vercel.app"
    private var token: String = ""

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val incomingUrl = intent?.getStringExtra("url")?.trim()
        val incomingToken = intent?.getStringExtra("token")?.trim()
        if (!incomingUrl.isNullOrEmpty()) baseUrl = incomingUrl
        if (!incomingToken.isNullOrEmpty()) token = incomingToken

        createNotificationChannel()
        val notification = Notification.Builder(this, "bridge_channel")
            .setContentTitle("Samsung Bridge")
            .setContentText("مزامنة الحالة والأوامر")
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .build()

        try {
            startForeground(1, notification)
        } catch (_: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }

        scheduler.shutdownNow()
        scheduler = Executors.newSingleThreadScheduledExecutor()
        scheduler.scheduleAtFixedRate({
            try {
                if (token.isBlank()) return@scheduleAtFixedRate
                val battery = readBatteryPercent()
                postJson(
                    "$baseUrl/api/report",
                    """{"battery":"$battery%","notice":"Service active"}"""
                )
                getCommand("$baseUrl/api/command")
            } catch (_: Exception) {
            }
        }, 0, 30, TimeUnit.SECONDS)

        return START_STICKY
    }

    private fun readBatteryPercent(): Int {
        val intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        return if (level >= 0 && scale > 0) (level * 100) / scale else -1
    }

    private fun postJson(endpoint: String, jsonBody: String) {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8000
            readTimeout = 8000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-bridge-token", token)
        }
        OutputStreamWriter(conn.outputStream).use { it.write(jsonBody) }
        conn.responseCode
        conn.disconnect()
    }

    private fun getCommand(endpoint: String) {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("x-bridge-token", token)
        }
        conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            "bridge_channel",
            "Samsung Bridge",
            NotificationManager.IMPORTANCE_LOW
        )
        manager.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        scheduler.shutdownNow()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
