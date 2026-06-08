package com.example.engine

class LeakyBucket(
    val capacity: Double = 10.0,
    val leakRatePerSec: Double = 2.0 // Leak/Recover 2 tokens per second
) {
    private var lastLeakTimeMs = System.currentTimeMillis()
    private var currentWaterLevel = 0.0 // Start empty, fills with requests

    @Synchronized
    fun tryAcquire(): Boolean {
        val now = System.currentTimeMillis()
        val elapsedSec = (now - lastLeakTimeMs) / 1000.0
        lastLeakTimeMs = now

        // Leak some water (reduce current height representing token accumulation/rate-recovery)
        currentWaterLevel = (currentWaterLevel - (elapsedSec * leakRatePerSec)).coerceAtLeast(0.0)

        // Can we fit this request inside the bucket?
        return if (currentWaterLevel + 1.0 <= capacity) {
            currentWaterLevel += 1.0
            true
        } else {
            false // Throttled! Leaky bucket is full.
        }
    }

    @Synchronized
    fun getAvailableTokens(): Double {
        val now = System.currentTimeMillis()
        val elapsedSec = (now - lastLeakTimeMs) / 1000.0
        val tempLevel = (currentWaterLevel - (elapsedSec * leakRatePerSec)).coerceAtLeast(0.0)
        return capacity - tempLevel
    }
}
