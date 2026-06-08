package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trades")
data class Trade(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val pair: String,
    val side: String, // "BUY" or "SELL"
    val entryPrice: Double,
    val quantity: Double,
    val realizedPnl: Double,
    val commissionPaid: Double,
    val activeFraction: Double
)
