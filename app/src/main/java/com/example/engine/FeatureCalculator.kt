package com.example.engine

import kotlin.math.sqrt

object FeatureCalculator {

    /**
     * Order Book Imbalance (OBI) using the top 5 book depths:
     * OBI = (Bid Volume - Ask Volume) / (Bid Volume + Ask Volume)
     */
    fun calculateOBI(bids: List<BookLevel>, asks: List<BookLevel>): Double {
        val topSize = 5
        val bidVol = bids.take(topSize).sumOf { it.volume }
        val askVol = asks.take(topSize).sumOf { it.volume }
        val total = bidVol + askVol
        return if (total == 0.0) 0.0 else (bidVol - askVol) / total
    }

    /**
     * Micro-Momentum Z-Score:
     * The standard deviation distance of the current price relative to a rolling window.
     */
    fun calculateZScore(currentPrice: Double, rollingPrices: List<Double>): Double {
        if (rollingPrices.size < 2) return 0.0
        val mean = rollingPrices.average()
        val variance = rollingPrices.sumOf { (it - mean) * (it - mean) } / rollingPrices.size
        val stdDev = sqrt(variance)
        return if (stdDev == 0.0) 0.0 else (currentPrice - mean) / stdDev
    }

    /**
     * Volume Delta Acceleration over the past 30 seconds:
     * We divide the past 30 seconds into two halves (current 15s vs previous 15s).
     * Inside each bucket, we compute the volume delta (Buy volume - Sell volume).
     * Acceleration is the rate of change between the current 15s delta and the previous 15s delta:
     * Acceleration = Current 15s Delta - Previous 15s Delta
     */
    fun calculateVolumeDeltaAcceleration(ticks: List<Tick>, currentTimeMs: Long): Double {
        val windowMs = 30_000L
        val halfMs = 15_000L
        val cutoffMs = currentTimeMs - windowMs
        
        // Filter ticks from last 30s
        val recentTicks = ticks.filter { it.timestamp >= cutoffMs }
        if (recentTicks.isEmpty()) return 0.0

        val midTimeMs = currentTimeMs - halfMs

        var currentHalfDelta = 0.0
        var previousHalfDelta = 0.0

        for (tick in recentTicks) {
            val delta = if (tick.side == "BUY") tick.size else -tick.size
            if (tick.timestamp >= midTimeMs) {
                currentHalfDelta += delta
            } else {
                previousHalfDelta += delta
            }
        }

        // Acceleration is simply the velocity update: change in delta flow
        return currentHalfDelta - previousHalfDelta
    }
}
