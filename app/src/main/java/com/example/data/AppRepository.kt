package com.example.data

import kotlinx.coroutines.flow.Flow

class AppRepository(private val appDao: AppDao) {
    val allTrades: Flow<List<Trade>> = appDao.getAllTradesFlow()
    val allBacktestResults: Flow<List<BacktestResult>> = appDao.getAllBacktestResultsFlow()

    suspend fun insertTrade(trade: Trade) {
        appDao.insertTrade(trade)
    }

    suspend fun clearTrades() {
        appDao.clearTrades()
    }

    suspend fun insertBacktestResult(result: BacktestResult) {
        appDao.insertBacktestResult(result)
    }

    suspend fun clearBacktestResults() {
        appDao.clearBacktestResults()
    }
}
