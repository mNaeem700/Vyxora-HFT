package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM trades ORDER BY timestamp DESC")
    fun getAllTradesFlow(): Flow<List<Trade>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrade(trade: Trade)

    @Query("DELETE FROM trades")
    suspend fun clearTrades()

    @Query("SELECT * FROM backtest_results ORDER BY timestamp DESC")
    fun getAllBacktestResultsFlow(): Flow<List<BacktestResult>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBacktestResult(result: BacktestResult)

    @Query("DELETE FROM backtest_results")
    suspend fun clearBacktestResults()
}
