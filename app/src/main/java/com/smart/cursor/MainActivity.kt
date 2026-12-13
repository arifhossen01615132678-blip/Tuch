package com.smart.cursor

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0F172A"))
            setPadding(48, 48, 48, 48)
        }

        root.addView(TextView(this).apply {
            text = "🖱️ Smart Cursor Touchpad"
            setTextColor(Color.WHITE)
            textSize = 23f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 16)
        })

        tvStatus = TextView(this).apply {
            text = "Status: Checking Permissions..."
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 40)
        }
        root.addView(tvStatus)

        val btnOverlay = Button(this).apply {
            text = "1. Allow Floating Overlay"
            setBackgroundColor(Color.parseColor("#2563EB"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 24 }
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                    startActivity(intent)
                } else {
                    Toast.makeText(this@MainActivity, "Overlay Permission Already Granted!", Toast.LENGTH_SHORT).show()
                }
            }
        }
        root.addView(btnOverlay)

        val btnAccess = Button(this).apply {
            text = "2. Enable Cursor Service (Accessibility)"
            setBackgroundColor(Color.parseColor("#059669"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        root.addView(btnAccess)

        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        val hasOverlay = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)
        tvStatus.text = if (hasOverlay) {
            "Overlay: ON ✅ | Now turn ON Smart Cursor in Accessibility"
        } else {
            "Overlay: OFF ❌ | Please allow Step 1 first"
        }
    }
}
