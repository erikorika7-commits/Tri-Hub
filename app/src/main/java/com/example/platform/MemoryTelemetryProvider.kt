package com.example.platform

import android.app.ActivityManager
import android.content.Context
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.math.roundToInt

data class MemorySnapshot(
    val totalBytes: Long = 0L,
    val availableBytes: Long = 0L,
    val usedFraction: Float = 0f,
    val lowMemory: Boolean = false,
    val recommendedMaxInstances: Int = 1,
) {
    val totalGb: Float get() = totalBytes / (1024f * 1024f * 1024f)
    val availableGb: Float get() = availableBytes / (1024f * 1024f * 1024f)
    val usedGb: Float get() = (totalBytes - availableBytes).coerceAtLeast(0L) / (1024f * 1024f * 1024f)
    val usedPercent: Int get() = (usedFraction * 100f).roundToInt().coerceIn(0, 100)
}

class MemoryTelemetryProvider(private val context: Context) {

    fun snapshot(): MemorySnapshot {
        val am = context.getSystemService(ActivityManager::class.java) ?: return MemorySnapshot()
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val total = info.totalMem.coerceAtLeast(1L)
        val avail = info.availMem.coerceIn(0L, total)
        val usedFraction = ((total - avail).toFloat() / total.toFloat()).coerceIn(0f, 1f)
        val totalGb = total / (1024f * 1024f * 1024f)
        val safeMax = (((totalGb - 2.0f) / 1.8f).toInt()).coerceIn(1, 6)
        return MemorySnapshot(
            totalBytes = total,
            availableBytes = avail,
            usedFraction = usedFraction,
            lowMemory = info.lowMemory,
            recommendedMaxInstances = if (info.lowMemory) 1 else safeMax,
        )
    }

    fun observe(intervalMillis: Long = 2000L): Flow<MemorySnapshot> = flow {
        while (true) {
            emit(snapshot())
            delay(intervalMillis)
        }
    }
}
