package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AppDatabase
import com.example.data.AppRepository
import com.example.data.BacktestResult
import com.example.data.Trade
import com.example.engine.Backtester
import com.example.engine.HftEngine
import com.example.engine.RetrofitClientWrapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: AppRepository
    val engine: HftEngine

    val tradeList: StateFlow<List<Trade>>
    val backtestHistory: StateFlow<List<BacktestResult>>

    // Backtest states
    private val _isBacktesting = MutableStateFlow(false)
    val isBacktesting = _isBacktesting.asStateFlow()

    private val _latestBacktestReport = MutableStateFlow<List<com.example.engine.BacktestWindowReport>>(emptyList())
    val latestBacktestReport = _latestBacktestReport.asStateFlow()

    // Configured states
    val activePrice: StateFlow<Double>
    val connectionState: StateFlow<String>
    val jitter: StateFlow<Long>
    val activeTradePosition: StateFlow<String>
    val mlDirection: StateFlow<String>
    val mlConfidence: StateFlow<Double>

    // Circuit Breaker triggers
    private val _isHalted = MutableStateFlow(false)
    val isHalted = _isHalted.asStateFlow()

    // AI Configuration State Flows
    val aiProvider: StateFlow<String>
    val geminiKeyLive: StateFlow<String>
    val openAiKeyLive: StateFlow<String>
    val gptModelSelected: StateFlow<String>

    // Accuracy Tracking flows
    val aiAccuracy: StateFlow<Double?>
    val aiPredictCount: StateFlow<Int>
    val aiCorrectCount: StateFlow<Int>
    val localAccuracy: StateFlow<Double?>
    val localPredictCount: StateFlow<Int>
    val localCorrectCount: StateFlow<Int>

    // Connection testing states
    val testConnectionStatus: StateFlow<String>
    val testConnectionDetails: StateFlow<String>

    init {
        val database = AppDatabase.getDatabase(application)
        repository = AppRepository(database.appDao)

        // Read API secrets from BuildConfig securely
        val geminiKey = BuildConfig.GEMINI_API_KEY
        val openAiKey = BuildConfig.OPENAI_API_KEY
        
        // Always provide RetrofitClientWrapper so we can make dynamic requests
        val networkClientWrapper = RetrofitClientWrapper()

        // Initialize Native HFT processing Core Engine
        engine = HftEngine(
            repository = repository,
            apiService = networkClientWrapper,
            geminiApiKey = if (geminiKey != "MY_GEMINI_API_KEY") geminiKey else "",
            openAiApiKey = if (openAiKey != "YOUR_OPENAI_API_KEY") openAiKey else ""
        )

        // Bind core engine streams to ViewModel
        activePrice = engine.activePrice
        connectionState = engine.connectionState
        jitter = engine.networkJitterMs
        activeTradePosition = engine.activeTrade
        mlDirection = engine.mlDirection
        mlConfidence = engine.mlConfidence
        tradeList = engine.tradeList

        aiProvider = engine.aiProvider
        geminiKeyLive = engine.geminiKeyLive
        openAiKeyLive = engine.openAiKeyLive
        gptModelSelected = engine.gptModelSelected

        aiAccuracy = engine.aiAccuracy
        aiPredictCount = engine.aiPredictCount
        aiCorrectCount = engine.aiCorrectCount
        localAccuracy = engine.localAccuracy
        localPredictCount = engine.localPredictCount
        localCorrectCount = engine.localCorrectCount

        testConnectionStatus = engine.testConnectionStatus
        testConnectionDetails = engine.testConnectionDetails

        backtestHistory = repository.allBacktestResults
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        // Monitor Circuit breaker states
        viewModelScope.launch {
            while (true) {
                _isHalted.value = engine.riskLedger.isCircuitBreakerTriggered
                kotlinx.coroutines.delay(500L)
            }
        }
    }

    fun setAiProvider(provider: String) {
        engine.setAiProvider(provider)
    }

    fun setLiveGeminiKey(key: String) {
        engine.setLiveGeminiKey(key)
    }

    fun setLiveOpenAiKey(key: String) {
        engine.setLiveOpenAiKey(key)
    }

    fun setLiveGptModel(model: String) {
        engine.setLiveGptModel(model)
    }

    fun testAiConnection() {
        engine.testAiConnection()
    }

    fun resetAccuracyStats() {
        engine.resetAccuracyStats()
    }

    fun startTradeEngine() {
        engine.startEngine()
    }

    fun stopTradeEngine() {
        engine.stopEngine()
    }

    fun resetSession() {
        engine.resetSession()
    }

    fun triggerCircuitBreakerForcefully() {
        engine.riskLedger.triggerCircuitBreaker()
    }

    fun resetCircuitBreaker() {
        engine.riskLedger.resetCircuitBreaker()
    }

    /**
     * Executes Rolling-Window Purged Cross-Validation in isolated background dispatchers.
     * Prevents UI lags and saves results persistently to SQLite.
     */
    fun runBacktestCrossValidation() {
        if (_isBacktesting.value) return
        _isBacktesting.value = true

        viewModelScope.launch(Dispatchers.Default) {
            try {
                val reports = Backtester.runPurgedCrossValidation()
                _latestBacktestReport.value = reports

                // Persist stats in App Dao Room Database
                val now = System.currentTimeMillis()
                for (rep in reports) {
                    val dbReport = BacktestResult(
                        timestamp = now,
                        windowName = rep.windowName,
                        precision = rep.precision,
                        recall = rep.recall,
                        f1Score = rep.f1Score,
                        maxDrawdown = rep.maxDrawdown,
                        sharpeRatio = rep.sharpeRatio
                    )
                    repository.insertBacktestResult(dbReport)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isBacktesting.value = false
            }
        }
    }

    fun clearBacktests() {
        viewModelScope.launch {
            repository.clearBacktestResults()
            _latestBacktestReport.value = emptyList()
        }
    }

    override fun onCleared() {
        super.onCleared()
        engine.stopEngine()
    }
}
