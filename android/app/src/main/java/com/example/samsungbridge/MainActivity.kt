package com.example.samsungbridge

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("bridge_prefs", MODE_PRIVATE)

        val urlInput = EditText(this).apply {
            hint = "https://bridge-ahip.vercel.app"
            setText(prefs.getString("url", "https://bridge-ahip.vercel.app"))
        }

        val tokenInput = EditText(this).apply {
            hint = "BRIDGE_TOKEN"
            setText(prefs.getString("token", ""))
        }

        val statusText = TextView(this).apply {
            text = "الحالة: متوقف"
        }

        val startBtn = Button(this).apply {
            text = "تشغيل الربط"
            setOnClickListener {
                val url = urlInput.text.toString().trim().trimEnd('/')
                val token = tokenInput.text.toString().trim()
                prefs.edit().putString("url", url).putString("token", token).apply()

                val intent = Intent(this@MainActivity, BridgeService::class.java).apply {
                    putExtra("url", url)
                    putExtra("token", token)
                }
                startForegroundService(intent)
                statusText.text = "الحالة: يعمل في الخلفية"
            }
        }

        val stopBtn = Button(this).apply {
            text = "إيقاف الربط"
            setOnClickListener {
                stopService(Intent(this@MainActivity, BridgeService::class.java))
                statusText.text = "الحالة: متوقف"
            }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 80, 40, 40)
            addView(urlInput)
            addView(tokenInput)
            addView(startBtn)
            addView(stopBtn)
            addView(statusText)
        }

        setContentView(layout)
    }
}