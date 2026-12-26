package com.example.aviatorpredictor

import android.content.Context
import org.json.JSONArray

/** Local-only history. Values are user-confirmed observations, not betting signals. */
class HistoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("aviator_history", Context.MODE_PRIVATE)
    @Synchronized fun all(): List<Double> {
        val json = prefs.getString("values", "[]") ?: "[]"
        val array = JSONArray(json)
        return (0 until array.length()).mapNotNull { array.optDouble(it).takeIf { v -> v.isFinite() && v >= 1.0 && v <= 10000.0 } }
    }
    @Synchronized fun add(value: Double) {
        require(value.isFinite() && value in 1.0..10000.0)
        val values = (all() + value).takeLast(5000)
        val array = JSONArray(); values.forEach { array.put(it) }
        prefs.edit().putString("values", array.toString()).apply()
    }
    @Synchronized fun clear() { prefs.edit().remove("values").apply() }
}
