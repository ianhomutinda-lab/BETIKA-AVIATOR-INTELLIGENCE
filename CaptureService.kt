package com.example.aviatorpredictor

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.atomic.AtomicBoolean

class CaptureService : Service() {
    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var display: VirtualDisplay? = null
    private var bubble: TextView? = null
    private val busy = AtomicBoolean(false)
    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    @Volatile private var lastCandidate = ""
    @Volatile private var lastCandidateAt = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        val notification = NotificationCompat.Builder(this, "capture")
            .setSmallIcon(android.R.drawable.ic_menu_view).setContentTitle("Aviator Intelligence · Screen reader")
            .setContentText("OCR suggestions only. Verify results in the app.").setOngoing(true).build()
        startForeground(7, notification)
        val code = intent?.getIntExtra("resultCode", Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
        val data = if (Build.VERSION.SDK_INT >= 33) intent?.getParcelableExtra("data", Intent::class.java)
                   else @Suppress("DEPRECATION") intent?.getParcelableExtra("data") as? Intent
        if (code != Activity.RESULT_OK || data == null) { stopSelf(); return START_NOT_STICKY }
        val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = mgr.getMediaProjection(code, data)
        projection?.registerCallback(object : MediaProjection.Callback() { override fun onStop() { stopSelf() } }, null)
        val metrics = resources.displayMetrics
        reader = ImageReader.newInstance(metrics.widthPixels, metrics.heightPixels, PixelFormat.RGBA_8888, 2)
        display = projection?.createVirtualDisplay("AviatorReader", metrics.widthPixels, metrics.heightPixels,
            metrics.densityDpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader?.surface, null, null)
        reader?.setOnImageAvailableListener({ ir ->
            val image = ir.acquireLatestImage() ?: return@setOnImageAvailableListener
            if (busy.compareAndSet(false, true)) process(image) else image.close()
        }, null)
        if (Settings.canDrawOverlays(this)) showBubble()
        return START_NOT_STICKY
    }

    private fun process(image: Image) {
        try {
            recognizer.process(InputImage.fromMediaImage(image, 0)).addOnSuccessListener { result ->
                val regex = Regex("(?<![A-Za-z0-9])([0-9]{1,4}(?:\\.[0-9]{1,2})?)\\s*[xX×]")
                val candidates = regex.findAll(result.text).mapNotNull { match ->
                    match.groupValues[1].toDoubleOrNull()?.takeIf { it in 1.0..10000.0 }?.let { "%.2fx".format(java.util.Locale.US, it) }
                }.distinct().take(5)
                if (candidates.isNotEmpty()) {
                    val signature = candidates.joinToString(" · ")
                    val now = System.currentTimeMillis()
                    if (signature != lastCandidate || now - lastCandidateAt > 8000) {
                        lastCandidate = signature; lastCandidateAt = now
                        showCandidate(signature)
                    }
                }
            }.addOnCompleteListener { image.close(); busy.set(false) }
        } catch (_: Exception) { image.close(); busy.set(false) }
    }

    private fun showBubble() {
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        bubble = TextView(this).apply {
            text = "AVIATOR INTELLIGENCE\nScanning visible text…\nOCR is not guaranteed accurate"
            textSize = 12f; setTextColor(0xFFFFFFFF.toInt()); setPadding(18, 14, 18, 14); setBackgroundColor(0xEE14263A.toInt())
        }
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT)
            .apply { gravity = Gravity.TOP or Gravity.END; x = 18; y = 180 }
        try { wm.addView(bubble, params) } catch (_: Exception) { }
    }

    private fun showCandidate(candidate: String) {
        val values = HistoryStore(this).all()
        val analysis = StatisticsEngine.analyse(values)
        val message = buildString {
            append("OCR SUGGESTION — VERIFY\n$candidate\nNot saved automatically\n")
            if (analysis != null) append("Your saved history: ${analysis.count} rounds · median %.2fx".format(analysis.median))
            else append("Add verified results in the app to build history")
            append("\nNo next-round prediction")
        }
        bubble?.post { bubble?.text = message }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel("capture", "Screen reading", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        try { bubble?.let { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) } } catch (_: Exception) { }
        display?.release(); reader?.close(); projection?.stop(); recognizer.close()
        super.onDestroy()
    }
}
