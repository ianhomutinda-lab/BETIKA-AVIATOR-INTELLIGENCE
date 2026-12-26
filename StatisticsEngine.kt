package com.example.aviatorpredictor

import kotlin.math.sqrt

 data class Analysis(
    val count: Int, val mean: Double, val median: Double, val q1: Double, val q3: Double,
    val standardDeviation: Double, val belowTwo: Int, val twoToFive: Int, val fivePlus: Int,
    val recentMedian: Double?
)

/** Descriptive statistics only. It intentionally does not forecast the next round. */
object StatisticsEngine {
    fun analyse(input: List<Double>): Analysis? {
        val values = input.filter { it.isFinite() && it in 1.0..10000.0 }
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        fun percentile(p: Double): Double {
            val position = p * (sorted.size - 1)
            val low = position.toInt(); val high = kotlin.math.ceil(position).toInt()
            return sorted[low] + (sorted[high] - sorted[low]) * (position - low)
        }
        val mean = values.average()
        val sd = if (values.size > 1) sqrt(values.sumOf { (it - mean) * (it - mean) } / (values.size - 1)) else 0.0
        val recent = values.takeLast(20).sorted()
        val recentMedian = if (recent.size % 2 == 0) (recent[recent.size/2-1] + recent[recent.size/2]) / 2 else recent[recent.size/2]
        return Analysis(values.size, mean, percentile(.5), percentile(.25), percentile(.75), sd,
            values.count { it < 2.0 }, values.count { it >= 2.0 && it < 5.0 }, values.count { it >= 5.0 }, recentMedian)
    }
}
