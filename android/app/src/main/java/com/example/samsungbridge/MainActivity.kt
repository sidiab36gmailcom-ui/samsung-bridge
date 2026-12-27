package com.example.samsungbridge

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("bridge_prefs", MODE_PRIVATE)

        val urlInput = EditText(this).apply {
            hint = "https://bridge-ahip.vercel.app"
            setText(prefs.getString("url", "https://bridge-ahip.vercel.app"))
            setTextColor(Color.BLACK)
        }

        val tokenInput = EditText(this).apply {
            hint = "BRIDGE_TOKEN"
            setText(prefs.getString("token", ""))
            setTextColor(Color.BLACK)
        }

        val statusText = TextView(this).apply {
            text = "الحالة: متوقف"
            textSize = 16f
            setTextColor(Color.BLACK)
        }

        val startBtn = Button(this).apply {
            text = "تشغيل الربط"
            setOnClickListener {
                val url = urlInput.text.toString().trim()
                val token = tokenInput.text.toString().trim()
                prefs.edit()
                    .putString("url", url)
                    .putString("token", token)
                    .apply()

                try {
                    val intent = Intent(this@MainActivity, BridgeService::class.java).apply {
                        putExtra("url", url)
                        putExtra("token", token)
                    }
                    ContextCompat.startForegroundService(this@MainActivity, intent)
                    statusText.text = "الحالة: يعمل في الخلفية"
                } catch (e: Exception) {
                    statusText.text = "تعذر التشغيل: ${e.message ?: "خطأ"}"
                }
            }
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
            setBackgroundColor(Color.WHITE)
            addView(urlInput)
            addView(tokenInput)
            addView(statusText)
            addView(startBtn)
        }

        setContentView(root)
    }
}