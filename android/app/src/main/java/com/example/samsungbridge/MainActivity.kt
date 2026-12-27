package com.example.samsungbridge

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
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
                text = "الحالة: جاهز (وضع آمن)"
                textSize = 16f
                setTextColor(Color.BLACK)
            }
            val saveBtn = Button(this).apply {
                text = "حفظ الإعدادات"
                setOnClickListener {
                    prefs.edit()
                        .putString("url", urlInput.text.toString().trim())
                        .putString("token", tokenInput.text.toString().trim())
                        .apply()
                    statusText.text = "الحالة: تم الحفظ"
                }
            }
            val root = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(32, 64, 32, 32)
                setBackgroundColor(Color.WHITE)
                addView(urlInput)
                addView(tokenInput)
                addView(statusText)
                addView(saveBtn)
            }
            setContentView(root)
        } catch (e: Throwable) {
            setContentView(TextView(this).apply {
                text = "خطأ: ${e.javaClass.simpleName}: ${e.message}"
                setTextColor(Color.RED)
                setPadding(32, 64, 32, 32)
            })
        }
    }
}