package com.example.samsungbridge

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val ioExecutor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("bridge_prefs", Context.MODE_PRIVATE)
        val defaultUrl = "https://samsung-bridge-ahip.vercel.app"

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.WHITE)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(48, 72, 48, 48)
        }

        val title = TextView(this).apply {
            text = "Samsung Bridge"
            textSize = 22f
            setTextColor(Color.BLACK)
        }

        val urlInput = EditText(this).apply {
            hint = "https://samsung-bridge-ahip.vercel.app"
            setText(prefs.getString("url", defaultUrl) ?: defaultUrl)
            setTextColor(Color.BLACK)
        }

        val tokenInput = EditText(this).apply {
            hint = "BRIDGE_TOKEN"
            setText(prefs.getString("token", "") ?: "")
            setTextColor(Color.BLACK)
        }

        val photoUrlInput = EditText(this).apply {
            hint = "photoUrl (رابط صورة أو data:image/...)"
            setText(prefs.getString("photoUrl", "") ?: "")
            setTextColor(Color.BLACK)
        }

        val statusText = TextView(this).apply {
            text = "الحالة: جاهز (وضع آمن)"
            textSize = 16f
            setTextColor(Color.DKGRAY)
            setPadding(0, 24, 0, 24)
        }

        fun currentUrl(): String {
            val raw = urlInput.text.toString().trim()
            return if (raw.isEmpty()) defaultUrl else raw.trimEnd('/')
        }

        fun currentToken(): String = tokenInput.text.toString().trim()

        fun currentPhotoUrl(): String = photoUrlInput.text.toString().trim()

        fun escapeJson(value: String): String =
            value.replace("\\", "\\\\").replace("\"", "\\\"")

        val saveBtn = Button(this).apply {
            text = "حفظ الإعدادات"
            setOnClickListener {
                prefs.edit()
                    .putString("url", currentUrl())
                    .putString("token", currentToken())
                    .putString("photoUrl", currentPhotoUrl())
                    .apply()
                statusText.setTextColor(Color.BLACK)
                statusText.text = "الحالة: تم الحفظ"
            }
        }

        val sendOnceBtn = Button(this).apply {
            text = "إرسال تقرير / لقطة الآن"
            setOnClickListener {
                val url = currentUrl()
                val token = currentToken()
                val photoUrl = currentPhotoUrl()
                prefs.edit()
                    .putString("url", url)
                    .putString("token", token)
                    .putString("photoUrl", photoUrl)
                    .apply()

                if (token.isEmpty()) {
                    statusText.setTextColor(Color.RED)
                    statusText.text = "خطأ: أدخل BRIDGE_TOKEN أولاً"
                    return@setOnClickListener
                }

                statusText.setTextColor(Color.DKGRAY)
                statusText.text = "الحالة: جاري الإرسال..."

                ioExecutor.execute {
                    try {
                        val battery = readBatteryPercent()
                        val photoPart = if (photoUrl.isNotEmpty()) {
                            ""","photoUrl":"${escapeJson(photoUrl)}""""
                        } else {
                            ""
                        }
                        val body = """{"battery":"$battery%","notice":"Manual snapshot check"$photoPart}"""
                        val code = postReport("$url/api/report", token, body)
                        runOnUiThread {
                            if (code in 200..299) {
                                statusText.setTextColor(Color.BLACK)
                                statusText.text = "الحالة: تم الإرسال ($code)"
                            } else {
                                statusText.setTextColor(Color.RED)
                                statusText.text = "خطأ: رمز الاستجابة $code"
                            }
                        }
                    } catch (e: Exception) {
                        runOnUiThread {
                            statusText.setTextColor(Color.RED)
                            statusText.text = "خطأ: ${e.message ?: "فشل الاتصال"}"
                        }
                    }
                }
            }
        }

        val startServiceBtn = Button(this).apply {
            text = "تشغيل الخدمة"
            setOnClickListener {
                val url = currentUrl()
                val token = currentToken()
                prefs.edit()
                    .putString("url", url)
                    .putString("token", token)
                    .putString("photoUrl", currentPhotoUrl())
                    .apply()

                try {
                    val intent = Intent(this@MainActivity, BridgeService::class.java).apply {
                        putExtra("url", url)
                        putExtra("token", token)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        startForegroundService(intent)
                    } else {
                        startService(intent)
                    }
                    statusText.setTextColor(Color.BLACK)
                    statusText.text = "الحالة: تم تشغيل الخدمة"
                } catch (e: Exception) {
                    statusText.setTextColor(Color.RED)
                    statusText.text = "خطأ الخدمة: ${e.message ?: "تعذر البدء"}"
                }
            }
        }

        root.addView(title)
        root.addView(urlInput)
        root.addView(tokenInput)
        root.addView(photoUrlInput)
        root.addView(statusText)
        root.addView(saveBtn)
        root.addView(sendOnceBtn)
        root.addView(startServiceBtn)

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun readBatteryPercent(): Int {
        val intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        return if (level >= 0 && scale > 0) (level * 100) / scale else -1
    }

    private fun postReport(endpoint: String, token: String, jsonBody: String): Int {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8000
            readTimeout = 8000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-bridge-token", token)
        }
        OutputStreamWriter(conn.outputStream).use { it.write(jsonBody) }
        val code = conn.responseCode
        conn.disconnect()
        return code
    }

    override fun onDestroy() {
        ioExecutor.shutdownNow()
        super.onDestroy()
    }
}