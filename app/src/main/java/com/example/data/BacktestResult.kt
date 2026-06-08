package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "backtest_results")
data class BacktestResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val windowName: String,
    val precision: Double,
    val recall: Double,
    val f1Score: Double,
    val maxDrawdown: Double,
    val sharpeRatio: Double
)
