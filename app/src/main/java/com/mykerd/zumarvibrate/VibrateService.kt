package com.mykerd.zumarvibrate

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.*
import android.widget.Toast
import androidx.core.app.NotificationCompat
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket

class VibrateService : Service() {
    private var vibrator: Vibrator? = null
    private var socket: Socket? = null
    private var outputStream: OutputStream? = null
    private var isRunning = false
    private val handler = Handler(Looper.getMainLooper())

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        val ip = intent?.getStringExtra("IP") ?: "127.0.0.1"
        val port = intent?.getIntExtra("PORT", 8080) ?: 8080
        when (action) {
            "START_VIBRATE" -> {
                if (!isRunning) {
                    val notification = createHackerNotification(ip)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
                    } else {
                        startForeground(1, notification)
                    }
                    isRunning = true
                    connectToServer(ip, port)
                } else {
                    sendData("VIBRATE_ON")
                    vibrateLocal()
                }
            }
            "STOP_VIBRATE" -> {
                sendData("VIBRATE_OFF")
                vibrator?.cancel()
            }
            "KILL_SERVICE" -> stopEverything()
        }
        return START_STICKY
    }
    private fun showToast(message: String) {
        handler.post {
            Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
        }
    }
    private fun createHackerNotification(ip: String): Notification {
        createNotificationChannel()
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, "vibrate_channel")
            .setContentTitle("> ZUMAR_VIBRATE")
            .setContentText("STATUS: LINK_ACTIVE -> $ip")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setContentIntent(pendingIntent)
            .build()
    }
    private fun connectToServer(ip: String, port: Int) {
        Thread {
            while (isRunning) {
                try {
                    showToast("Attempting to link: $ip:$port...")
                    socket = Socket()
                    socket?.connect(InetSocketAddress(ip, port), 5000)
                    outputStream = socket?.getOutputStream()
                    val inputStream = socket?.getInputStream()
                    showToast("LINK ESTABLISHED")
                    sendData("VIBRATE_ON")
                    vibrateLocal()
                    val buffer = ByteArray(1024)
                    while (isRunning) {
                        val bytesRead = inputStream?.read(buffer) ?: -1
                        if (bytesRead == -1) break

                        val message = String(buffer, 0, bytesRead).trim()
                        if (message.contains("VIBRATE_ON")) {
                            vibrateLocal()
                        } else if (message.contains("VIBRATE_OFF")) {
                            vibrator?.cancel()
                        }
                    }
                } catch (e: Exception) {
                    showToast("LINK LOST: Retrying in 5s...")
                } finally {
                    try { socket?.close() } catch (e: Exception) {}
                }
                if (isRunning) {
                    SystemClock.sleep(5000)
                }
            }
        }.start()
    }
    private fun sendData(msg: String) {
        Thread {
            try {
                outputStream?.write(msg.toByteArray())
                outputStream?.flush()
            } catch (e: Exception) {
            }
        }.start()
    }

    private fun vibrateLocal() {
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 1000), 0))
        } else {
            vibrator?.vibrate(longArrayOf(0, 1000), 0)
        }
    }
    private fun stopEverything() {
        isRunning = false
        showToast("ZUMAR SERVICE TERMINATED")
        vibrator?.cancel()
        Thread {
            try { socket?.close() } catch (e: Exception) {}
            stopForeground(true)
            stopSelf()
        }.start()
    }
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val chan = NotificationChannel(
                "vibrate_channel",
                "Zumar Vibrate Core",
                NotificationManager.IMPORTANCE_HIGH
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(chan)
        }
    }
    override fun onBind(intent: Intent?) = null
}