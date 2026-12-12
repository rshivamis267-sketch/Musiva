package com.musiva.music

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView

class FloatingLyricsService : Service() {

    private lateinit var windowManager: WindowManager
    private var lyricsView: TextView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 140
        }

        lyricsView = TextView(this).apply {
            text = "♪ Musiva Live Lyrics ♪"
            setTextColor(Color.WHITE)
            textSize = 14f
            setPadding(28, 14, 28, 14)
            setBackgroundColor(Color.parseColor("#88000000")) // पारदर्शी काली पट्टी
            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_MOVE) {
                    params.y = event.rawY.toInt() - 60
                    windowManager.updateViewLayout(this, params)
                }
                true
            }
        }
        windowManager.addView(lyricsView, params)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val currentLine = intent?.getStringExtra("lyric_line")
        if (!currentLine.isNullOrEmpty()) {
            lyricsView?.text = "♪ $currentLine"
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        lyricsView?.let { windowManager.removeView(it) }
    }
}
