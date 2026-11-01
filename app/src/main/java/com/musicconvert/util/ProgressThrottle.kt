package com.musicconvert.util

/** 限制后台任务更新 UI 的频率；按百分比限流无法阻止短任务瞬间发送上百次更新。 */
class ProgressThrottle(private val intervalNanos: Long = 100_000_000L) {
    private var lastTime: Long? = null
    private var lastPercent = -1

    @Synchronized
    fun shouldReport(progress: Float, now: Long = System.nanoTime()): Boolean {
        val percent = (progress.coerceIn(0f, 1f) * 100).toInt()
        if (percent <= lastPercent) return false
        val previous = lastTime
        if (percent < 100 && previous != null && now - previous < intervalNanos) return false
        lastTime = now
        lastPercent = percent
        return true
    }
}
