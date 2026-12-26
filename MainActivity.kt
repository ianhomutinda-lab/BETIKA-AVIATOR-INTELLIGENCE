package com.example.aviatorpredictor

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import java.util.Locale

class MainActivity : Activity() {
    private val captureRequest = 4102
    private lateinit var status: TextView
    private lateinit var historyText: TextView
    private lateinit var input: EditText
    private lateinit var store: HistoryStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = HistoryStore(this)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(28, 30, 28, 28); setBackgroundColor(0xFF101827.toInt()) }
        fun label(text: String, size: Float = 15f) = TextView(this).apply { this.text = text; textSize = size; setTextColor(0xFFFFFFFF.toInt()); setPadding(0, 10, 0, 10) }
        root.addView(label("BETIKA AVIATOR INTELLIGENCE", 22f))
        root.addView(label("Statistical tracker • Local history • OCR assistant"))
        root.addView(label("Important: Aviator outcomes are designed to be unpredictable. Past rounds cannot reliably reveal the next crash point. This app reports observations, not guaranteed predictions."))
        input = EditText(this).apply { hint = "Enter verified result, e.g. 2.45"; inputType = 8194; setTextColor(0xFFFFFFFF.toInt()); setHintTextColor(0xFFAAAAAA.toInt()) }
        root.addView(input)
        root.addView(Button(this).apply { text = "Add verified result"; setOnClickListener { addResult() } })
        root.addView(Button(this).apply { text = "Allow floating window"; setOnClickListener {
            if (!Settings.canDrawOverlays(this@MainActivity)) startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            else toast("Floating-window permission is enabled")
        } })
        root.addView(Button(this).apply { text = "Start screen reading (OCR suggestions)"; setOnClickListener { startCapture() } })
        root.addView(Button(this).apply { text = "Stop screen reading"; setOnClickListener { stopService(Intent(this@MainActivity, CaptureService::class.java)); toast("Screen reading stopped") } })
        root.addView(Button(this).apply { text = "Export history as CSV"; setOnClickListener { exportCsv() } })
        root.addView(Button(this).apply { text = "Clear saved history"; setOnClickListener {
            android.app.AlertDialog.Builder(this@MainActivity).setMessage("Delete all locally saved results?").setNegativeButton("Cancel", null).setPositiveButton("Delete") { _, _ -> store.clear(); refresh() }.show()
        } })
        status = label("")
        historyText = label("")
        root.addView(status); root.addView(label("STATISTICAL SUMMARY", 18f)); root.addView(historyText)
        val scroll = ScrollView(this); scroll.addView(root); setContentView(scroll)
        refresh()
    }

    private fun addResult() {
        val value = input.text.toString().trim().replace(',', '.').toDoubleOrNull()
        if (value == null || !value.isFinite() || value !in 1.0..10000.0) { toast("Enter a valid multiplier from 1.00 to 10000.00"); return }
        store.add(value); input.text.clear(); status.text = "Saved verified result: %.2fx".format(value); refresh()
    }

    private fun refresh() {
        val values = store.all(); val a = StatisticsEngine.analyse(values)
        historyText.text = if (a == null) "No results saved yet. Add a few verified multipliers to begin."
        else "Saved observations: ${a.count}\nMean: %.2fx\nMedian: %.2fx\nMiddle 50%% (Q1–Q3): %.2fx – %.2fx\nSample standard deviation: %.2f\nBelow 2.00x: ${a.belowTwo} (%.1f%%)\n2.00x–4.99x: ${a.twoToFive} (%.1f%%)\n5.00x and above: ${a.fivePlus} (%.1f%%)\nLast 20 median: ${a.recentMedian?.let { "%.2fx".format(it) } ?: "—"}\n\nThese are historical descriptions, not odds for the next round.".format(a.mean, a.median, a.q1, a.q3, a.standardDeviation, 100.0*a.belowTwo/a.count, 100.0*a.twoToFive/a.count, 100.0*a.fivePlus/a.count)
    }

    private fun startCapture() {
        if (!Settings.canDrawOverlays(this)) { toast("Allow Display over other apps first"); return }
        val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(mgr.createScreenCaptureIntent(), captureRequest)
    }

    @Deprecated("Legacy callback retained for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == captureRequest && resultCode == RESULT_OK && data != null) {
            val service = Intent(this, CaptureService::class.java).apply { putExtra("resultCode", resultCode); putExtra("data", data) }
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(service) else startService(service)
            status.text = "OCR is checking visible text. Verify every suggestion before manually adding it."
        } else status.text = "Screen capture was not approved."
    }

    private fun exportCsv() {
        val lines = listOf("multiplier,recorded_at") + store.all().mapIndexed { i, v -> "${"%.2f".format(Locale.US, v)},${i+1}" }
        val file = java.io.File(cacheDir, "aviator-history.csv")
        file.writeText(lines.joinToString("\n"))
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, androidx.core.content.FileProvider.getUriForFile(this@MainActivity, "$packageName.provider", file))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(share, "Export history"))
    }
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
