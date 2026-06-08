package com.example.engine

data class Tick(
    val timestamp: Long,
    val price: Double,
    val size: Double,
    val side: String, // "BUY" or "SELL" (indicates market initiator)
    val bids: List<BookLevel>, // Top 5 bits
    val asks: List<BookLevel>  // Top 5 asks
)

data class BookLevel(
    val price: Double,
    val volume: Double
)

data class Candle(
    val timestamp: Long,
    var open: Double,
    var high: Double,
    var low: Double,
    var close: Double,
    var volume: Double,
    var timeframe: String // "5s", "1m", "5m"
)
