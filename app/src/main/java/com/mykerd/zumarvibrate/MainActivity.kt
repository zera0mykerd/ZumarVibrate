package com.mykerd.zumarvibrate

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private val BLACK = Color.parseColor("#0A0A0A")
    private val GREEN_NEON = Color.parseColor("#39FF14")
    private val GREEN_DARK = Color.parseColor("#1B5E20")

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        checkPermissions()
        val prefs = getSharedPreferences("zumar_prefs", Context.MODE_PRIVATE)
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(BLACK)
            setPadding(60, 60, 60, 60)
        }
        val title = TextView(this).apply {
            text = "> ZUMAR_VIBRATE_V1.0"
            setTextColor(GREEN_NEON)
            typeface = Typeface.MONOSPACE
            textSize = 22f
            setPadding(0, 0, 0, 80)
        }
        val editIp = createHackerInput("IP_ADDRESS_TARGET").apply {
            setText(prefs.getString("last_ip", ""))
        }
        val editPort = createHackerInput("HOST_PORT").apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(prefs.getString("last_port", "8080"))
        }
        val btnVibrate = Button(this).apply {
            text = "TRIGGER"
            setTextColor(BLACK)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = 18f
            background = createCircularButtonDrawable()
            layoutParams = LinearLayout.LayoutParams(400, 400).apply {
                topMargin = 100
            }
        }
        mainLayout.addView(title)
        mainLayout.addView(editIp)
        mainLayout.addView(editPort)
        mainLayout.addView(btnVibrate)
        setContentView(mainLayout)
        btnVibrate.setOnTouchListener { v, event ->
            val ip = editIp.text.toString().trim()
            val portStr = editPort.text.toString().trim()
            val port = if (portStr.isEmpty()) 8080 else portStr.toInt()
            if (ip.isNotEmpty()) {
                prefs.edit().apply {
                    putString("last_ip", ip)
                    putString("last_port", portStr)
                    apply()
                }
                val intent = Intent(this, VibrateService::class.java).apply {
                    putExtra("IP", ip)
                    putExtra("PORT", port)
                }
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        v.scaleX = 0.95f
                        v.scaleY = 0.95f
                        intent.action = "START_VIBRATE"
                        startService(intent)
                        Toast.makeText(this, "INITIALIZING LINK TO $ip...", Toast.LENGTH_SHORT).show()
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.scaleX = 1.0f
                        v.scaleY = 1.0f
                        intent.action = "STOP_VIBRATE"
                        startService(intent)
                        Toast.makeText(this, "SIGNAL TERMINATED", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                if (event.action == MotionEvent.ACTION_DOWN) {
                    Toast.makeText(this, "ERROR: TARGET IP REQUIRED", Toast.LENGTH_SHORT).show()
                }
            }
            true
        }
    }
    private fun checkPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }
    private fun createHackerInput(hintText: String): EditText {
        val gd = GradientDrawable().apply {
            setColor(Color.TRANSPARENT)
            setStroke(3, GREEN_NEON)
            cornerRadius = 10f
        }
        return EditText(this).apply {
            hint = hintText
            setHintTextColor(GREEN_DARK)
            setTextColor(GREEN_NEON)
            typeface = Typeface.MONOSPACE
            background = gd
            setPadding(40, 30, 40, 30)
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 20, 0, 20)
            layoutParams = params
        }
    }

    private fun createCircularButtonDrawable(): StateListDrawable {
        val normal = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(GREEN_NEON)
            setStroke(10, GREEN_DARK)
        }
        val pressed = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(GREEN_DARK)
            setStroke(10, GREEN_NEON)
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), pressed)
            addState(intArrayOf(), normal)
        }
    }
}