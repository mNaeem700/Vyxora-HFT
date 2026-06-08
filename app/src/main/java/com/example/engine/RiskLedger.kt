package com.example.engine

import android.util.Log

class RiskLedger(
    var startingCapital: Double = 100000.00
) {
    var realizedPnl: Double = 0.0
    var activePositionPrice: Double = 0.0
    var activePositionQty: Double = 0.0
    var activePositionSide: String = "NONE" // "LONG", "SHORT", "NONE"
    
    // Track 24-hour rolling losses to trigger Circuit Breaker
    private val lossHistory = mutableListOf<Pair<Long, Double>>() // Pair(Timestamp, LossValue)
    
    var isCircuitBreakerTriggered: Boolean = false
        private set

    /**
     * Net Equity = Capital + Realized PnL + Unrealized PnL
     */
    fun getNetEquity(currentPrice: Double): Double {
        val unrealized = getUnrealizedPnl(currentPrice)
        return startingCapital + realizedPnl + unrealized
    }

    /**
     * Unrealized PnL based on active positions
     */
    fun getUnrealizedPnl(currentPrice: Double): Double {
        if (activePositionSide == "NONE" || activePositionQty == 0.0) return 0.0
        return if (activePositionSide == "LONG") {
            (currentPrice - activePositionPrice) * activePositionQty
        } else {
            (activePositionPrice - currentPrice) * activePositionQty
        }
    }

    /**
     * Compute position size utilizing the Fractional Risk Model (risking exactly 1.5% of total balance per trade)
     * Limit size based on Stop Loss distance:
     * Size = (Capital * 1.5%) / SL_Distance
     */
    fun computePositionSize(currentCapital: Double, entryPrice: Double, slPercent: Double): Double {
        val riskAmount = currentCapital * 0.015 // risk 1.5%
        val slDistance = entryPrice * slPercent
        if (slDistance <= 0.0) return 0.0
        return riskAmount / slDistance
    }

    /**
     * Evaluates circuit breaker threshold.
     * If total realized/unrealized losses within a rolling 24hr window hits 3% of starting capital,
     * the bot trips the breaker, closes positions and sets isCircuitBreakerTriggered.
     */
    fun evaluateRisk(currentPrice: Double, currentTimeMs: Long) {
        if (isCircuitBreakerTriggered) return

        // Prune loss history older than 24 hours
        val limit24h = currentTimeMs - 86_400_000L
        lossHistory.removeAll { it.first < limit24h }

        val unrealized = getUnrealizedPnl(currentPrice)
        
        // Sum total net negative outcomes in 24h
        val pastLosses = lossHistory.sumOf { it.second }
        val currentUnrealizedLoss = if (unrealized < 0.0) -unrealized else 0.0
        val totalLossInWindow = pastLosses + currentUnrealizedLoss

        val limitLossAmount = startingCapital * 0.03 // 3% of capital
        if (totalLossInWindow >= limitLossAmount) {
            triggerCircuitBreaker()
        }
    }

    fun recordRealizedTrade(pnl: Double, timestamp: Long) {
        realizedPnl += pnl
        if (pnl < 0.0) {
            // Record loss value as positive number in ledger
            lossHistory.add(Pair(timestamp, -pnl))
        }
        Log.d("RiskLedger", "Trade finalized. PnL: $pnl, Net Realized: $realizedPnl")
    }

    fun triggerCircuitBreaker() {
        isCircuitBreakerTriggered = true
        activePositionQty = 0.0
        activePositionSide = "NONE"
        activePositionPrice = 0.0
        Log.e("RiskLedger", "⚠️ GLOBAL CIRCUIT BREAKER TRIP: 24hr loss limits exceeded 3% starting capital!")
    }

    fun resetCircuitBreaker() {
        isCircuitBreakerTriggered = false
        lossHistory.clear()
        realizedPnl = 0.0
        activePositionQty = 0.0
        activePositionSide = "NONE"
        activePositionPrice = 0.0
        Log.i("RiskLedger", "Risk ledger and Circuit Breaker reset successfully.")
    }
}
