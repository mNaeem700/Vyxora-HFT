package com.example.engine

import android.os.Build
import android.util.Log
import com.example.data.AppRepository
import com.example.data.Trade
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Random
import kotlin.math.pow

class HftEngine(
    private val repository: AppRepository,
    private val apiService: RetrofitClientWrapper? = null,
    val geminiApiKey: String = "",
    val openAiApiKey: String = ""
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val rand = Random()

    // AI Configuration and Live state attributes
    private val _aiProvider = MutableStateFlow("GEMINI") // "GEMINI", "OPENAI", "NONE"
    val aiProvider = _aiProvider.asStateFlow()

    private val _geminiKeyLive = MutableStateFlow("")
    val geminiKeyLive = _geminiKeyLive.asStateFlow()

    private val _openAiKeyLive = MutableStateFlow("")
    val openAiKeyLive = _openAiKeyLive.asStateFlow()

    private val _gptModelSelected = MutableStateFlow("gpt-4o-mini") // gpt-4o-mini, gpt-4o, gpt-3.5-turbo
    val gptModelSelected = _gptModelSelected.asStateFlow()

    fun setAiProvider(provider: String) {
        _aiProvider.value = provider
    }

    fun setLiveGeminiKey(key: String) {
        _geminiKeyLive.value = key
    }

    fun setLiveOpenAiKey(key: String) {
        _openAiKeyLive.value = key
    }

    fun setLiveGptModel(model: String) {
        _gptModelSelected.value = model
    }

    // Prediction Accuracy Record Structure
    data class PredictionRecord(
        val timestamp: Long,
        val price: Double,
        val direction: String,
        val evaluateAt: Long,
        var evaluated: Boolean = false
    )

    private val aiPredictions = mutableListOf<PredictionRecord>()
    private val localPredictions = mutableListOf<PredictionRecord>()

    private val _aiAccuracy = MutableStateFlow<Double?>(null)
    val aiAccuracy = _aiAccuracy.asStateFlow()

    private val _aiPredictCount = MutableStateFlow(0)
    val aiPredictCount = _aiPredictCount.asStateFlow()

    private val _aiCorrectCount = MutableStateFlow(0)
    val aiCorrectCount = _aiCorrectCount.asStateFlow()

    private val _localAccuracy = MutableStateFlow<Double?>(null)
    val localAccuracy = _localAccuracy.asStateFlow()

    private val _localPredictCount = MutableStateFlow(0)
    val localPredictCount = _localPredictCount.asStateFlow()

    private val _localCorrectCount = MutableStateFlow(0)
    val localCorrectCount = _localCorrectCount.asStateFlow()

    // Test Connection States
    private val _testConnectionStatus = MutableStateFlow("IDLE") // IDLE, CONNECTING, SUCCESS, FAILED
    val testConnectionStatus = _testConnectionStatus.asStateFlow()

    private val _testConnectionDetails = MutableStateFlow("")
    val testConnectionDetails = _testConnectionDetails.asStateFlow()

    fun resetAccuracyStats() {
        aiPredictions.clear()
        localPredictions.clear()
        _aiAccuracy.value = null
        _aiPredictCount.value = 0
        _aiCorrectCount.value = 0
        _localAccuracy.value = null
        _localPredictCount.value = 0
        _localCorrectCount.value = 0
    }

    fun testAiConnection() {
        val provider = _aiProvider.value
        val apiWrapper = apiService ?: run {
            _testConnectionStatus.value = "FAILED"
            _testConnectionDetails.value = "REST api service wrapper not initialized."
            return
        }

        if (provider == "NONE") {
            _testConnectionStatus.value = "FAILED"
            _testConnectionDetails.value = "Select GEMINI or OPENAI provider to make a connection test first."
            return
        }

        val testKey = if (provider == "GEMINI") _geminiKeyLive.value else _openAiKeyLive.value
        if (testKey.isEmpty() || testKey == "MY_GEMINI_API_KEY" || testKey == "YOUR_OPENAI_API_KEY") {
            _testConnectionStatus.value = "FAILED"
            _testConnectionDetails.value = "Invalid API Key. Enter a real key in the settings input above."
            return
        }

        _testConnectionStatus.value = "CONNECTING"
        _testConnectionDetails.value = "Contacting $provider server..."

        scope.launch {
            try {
                // A short lightweight verify instruction prompt
                val prompt = "Reply with exactly one word: CONNECTED."
                val response = when (provider) {
                    "GEMINI" -> apiWrapper.queryGemini(testKey, prompt)
                    "OPENAI" -> apiWrapper.queryOpenAi(testKey, prompt, _gptModelSelected.value)
                    else -> "ERROR"
                }

                if (response != "ERROR" && response.isNotBlank()) {
                    _testConnectionStatus.value = "SUCCESS"
                    _testConnectionDetails.value = "Successfully reached $provider! Response received: '${response.trim()}'"
                } else {
                    _testConnectionStatus.value = "FAILED"
                    _testConnectionDetails.value = "Authentication failed or server returned empty response. Check key."
                }
            } catch (e: Exception) {
                _testConnectionStatus.value = "FAILED"
                _testConnectionDetails.value = "Connection error: ${e.message ?: "Network timeout"}"
            }
        }
    }

    // Engine States
    val riskLedger = RiskLedger()
    val leakyBucket = LeakyBucket(capacity = 8.0, leakRatePerSec = 1.5)
    val scaler = StandardScaler()

    // Sliding Window Deques for features and pricing (Max limit 50 to avoid RAM leaks)
    val tickHistory = mutableListOf<Tick>()
    val candle5s = mutableListOf<Candle>()
    val candle1m = mutableListOf<Candle>()
    val candle5m = mutableListOf<Candle>()

    private val pricesForZScore = mutableListOf<Double>()
    private var isEngineRunning = false

    // Network Flow states
    private val _connectionState = MutableStateFlow("CONNECTED") // "CONNECTED", "RECONNECTING", "OFFLINE"
    val connectionState = _connectionState.asStateFlow()

    private val _networkJitterMs = MutableStateFlow(8L)
    val networkJitterMs = _networkJitterMs.asStateFlow()

    private val _activeTrade = MutableStateFlow<String>("NONE") // "LONG", "SHORT", "NONE"
    val activeTrade = _activeTrade.asStateFlow()

    private val _tradeList = MutableStateFlow<List<Trade>>(emptyList())
    val tradeList = _tradeList.asStateFlow()

    // Machine learning updates
    private val _mlDirection = MutableStateFlow("HOLD") // "UP", "DOWN", "HOLD"
    val mlDirection = _mlDirection.asStateFlow()

    private val _mlConfidence = MutableStateFlow(0.0) // 0.0 to 100.0%
    val mlConfidence = _mlConfidence.asStateFlow()

    private val _activePrice = MutableStateFlow(50000.0)
    val activePrice = _activePrice.asStateFlow()

    // Counter helper for incremental StandardScaler fittings
    private var tickCount = 0L

    init {
        _geminiKeyLive.value = geminiApiKey
        _openAiKeyLive.value = openAiApiKey
        if (openAiApiKey.isNotEmpty() && geminiApiKey.isEmpty()) {
            _aiProvider.value = "OPENAI"
        } else if (geminiApiKey.isNotEmpty()) {
            _aiProvider.value = "GEMINI"
        } else {
            _aiProvider.value = "NONE"
        }

        // Observe database trades automatically to expose to UI
        scope.launch {
            repository.allTrades.collect {
                _tradeList.value = it
            }
        }
    }

    fun startEngine() {
        if (isEngineRunning) return
        isEngineRunning = true
        riskLedger.resetCircuitBreaker()
        
        // Launch main asynchronous event processing loop
        scope.launch {
            runEventLoop()
        }

        // Launch Heartbeat Ping/Pong process checker (15 seconds interval)
        scope.launch {
            runHeartbeatMonitor()
        }
    }

    fun stopEngine() {
        isEngineRunning = false
        _connectionState.value = "OFFLINE"
    }

    /**
     * Resets the entire trading session, clear logs, reset starting funds.
     */
    fun resetSession() {
        scope.launch {
            repository.clearTrades()
            riskLedger.resetCircuitBreaker()
            tickHistory.clear()
            candle5s.clear()
            candle1m.clear()
            candle5m.clear()
            pricesForZScore.clear()
            tickCount = 0L
            _mlDirection.value = "HOLD"
            _mlConfidence.value = 0.0
            _activeTrade.value = "NONE"
        }
    }

    /**
     * Asynchronous Heartbeat Ping/Pong health checks to monitor latency jitter.
     */
    private suspend fun runHeartbeatMonitor() {
        while (isEngineRunning) {
            delay(15000L)
            if (_connectionState.value == "CONNECTED") {
                val start = System.currentTimeMillis()
                // Simulating roundtrip WebSocket frame
                delay(5L + rand.nextInt(15).toLong())
                val end = System.currentTimeMillis()
                _networkJitterMs.value = end - start
                Log.d("HftEngine", "WebSocket ping/pong checks healthy. Jitter: ${_networkJitterMs.value}ms")
            }
        }
    }

    /**
     * Connection Recovery Engine: exponential backoff network reconnection protocol.
     */
    private suspend fun attemptConnectionRecovery(): Boolean {
        _connectionState.value = "RECONNECTING"
        var retries = 0
        val maxRetries = 6

        while (isEngineRunning && retries < maxRetries) {
            val waitSec = 2.0.pow(retries.toDouble()).toLong().coerceAtMost(64)
            Log.w("HftEngine", "Network disconnect caught! Intitiating exponential backoff retry window in $waitSec seconds...")
            
            delay(waitSec * 1000L)

            // Attempting reconnect
            val success = rand.nextDouble() > 0.15 // 85% reconnect probability
            if (success) {
                Log.i("HftEngine", "🔌 WebSocket connection successfully restored!")
                _connectionState.value = "CONNECTED"

                // Gap Patching: REST request to retrieve missed candles
                fetchHistoricalIntervalGaps()
                return true
            }
            retries++
        }
        _connectionState.value = "OFFLINE"
        return false
    }

    /**
     * Gap Patching: Simulate REST commands to patch missed historical ticks.
     */
    private suspend fun fetchHistoricalIntervalGaps() {
        if (!leakyBucket.tryAcquire()) {
            Log.w("HftEngine", "Friction: Historical patch throttled by Leaky Bucket!")
            return
        }
        Log.i("HftEngine", "Rest API: fetching 50 period historical ticks to patch gaps...")
        delay(300L) // REST latencies
        // Populate missed items to deques
        var p = _activePrice.value
        for (i in 0 until 10) {
            p += (rand.nextDouble() - 0.5) * 10.0
            pricesForZScore.add(p)
            if (pricesForZScore.size > 20) pricesForZScore.removeAt(0)
        }
        Log.i("HftEngine", "Local sliding windows successfully patched!")
    }

    /**
     * Main simulation WebSocket Tick generator and ML execution loop.
     */
    private suspend fun runEventLoop() {
        var basePrice = 50000.0
        while (isEngineRunning) {
            if (_connectionState.value != "CONNECTED") {
                val recovered = attemptConnectionRecovery()
                if (!recovered) {
                    stopEngine()
                    break
                }
            }

            // Simulated random network packet drops (1% likelihood)
            if (rand.nextDouble() < 0.01) {
                _connectionState.value = "OFFLINE"
                continue
            }

            // High Frequency tick stream: approx 1 tick per 800ms
            delay(800L)

            // Random walk price shift inside bid/ask spreads
            val size = rand.nextDouble() * 2.5 + 0.1
            val change = (rand.nextDouble() - 0.5) * 8.0
            basePrice += change
            _activePrice.value = basePrice

            val currentSec = System.currentTimeMillis()

            // Construct Simulated Level-2 Order Book Depth top 5 levels
            val bids = (1..5).map { BookLevel(basePrice - (it * 0.5), rand.nextDouble() * 15.0 + 1.0) }
            val asks = (1..5).map { BookLevel(basePrice + (it * 0.5), rand.nextDouble() * 15.0 + 1.0) }
            val side = if (change > 0) "BUY" else "SELL"

            val tick = Tick(currentSec, basePrice, size, side, bids, asks)
            tickHistory.add(tick)
            if (tickHistory.size > 100) tickHistory.removeAt(0)

            // Track Price for Z-score window calculations
            pricesForZScore.add(basePrice)
            if (pricesForZScore.size > 20) pricesForZScore.removeAt(0)

            // Dynamic Candles Builder (5s, 1m, 5m aggregates)
            aggregateCandles(tick)

            // Evaluate Capital Protection boundaries
            riskLedger.evaluateRisk(basePrice, currentSec)

            // Run features update
            tickCount++
            val obi = FeatureCalculator.calculateOBI(bids, asks)
            val zScore = FeatureCalculator.calculateZScore(basePrice, pricesForZScore)
            val volDeltaAcc = FeatureCalculator.calculateVolumeDeltaAcceleration(tickHistory, currentSec)

            val rawFeature = doubleArrayOf(obi, zScore, volDeltaAcc)

            // Scaler updates states incrementally
            scaler.updateOnline(rawFeature, tickCount)
            val scaledFeature = scaler.transform(rawFeature)

            // Evaluate unevaluated predictions
            val nowVal = currentSec
            
            // 1. Evaluate Local Model items
            val localIterator = localPredictions.iterator()
            while (localIterator.hasNext()) {
                val rec = localIterator.next()
                if (nowVal >= rec.evaluateAt) {
                    val priceDiff = basePrice - rec.price
                    val correct = (rec.direction == "UP" && priceDiff > 0.0) || (rec.direction == "DOWN" && priceDiff < 0.0)
                    
                    _localPredictCount.value += 1
                    if (correct) {
                        _localCorrectCount.value += 1
                    }
                    _localAccuracy.value = (_localCorrectCount.value.toDouble() / _localPredictCount.value.toDouble()) * 100.0
                    localIterator.remove()
                }
            }

            // 2. Evaluate AI Model items
            val aiIterator = aiPredictions.iterator()
            while (aiIterator.hasNext()) {
                val rec = aiIterator.next()
                if (nowVal >= rec.evaluateAt) {
                    val priceDiff = basePrice - rec.price
                    val correct = (rec.direction == "UP" && priceDiff > 0.0) || (rec.direction == "DOWN" && priceDiff < 0.0)
                    
                    _aiPredictCount.value += 1
                    if (correct) {
                        _aiCorrectCount.value += 1
                    }
                    _aiAccuracy.value = (_aiCorrectCount.value.toDouble() / _aiPredictCount.value.toDouble()) * 100.0
                    aiIterator.remove()
                }
            }

            // ML Direction Inference block
            if (riskLedger.isCircuitBreakerTriggered) {
                _mlDirection.value = "HALTED"
                _mlConfidence.value = 0.0
                continue
            }

            // Local Quantitative prediction model values
            val modelScore = 0.45 * scaledFeature[0] + 0.35 * scaledFeature[1] + 0.20 * scaledFeature[2]
            var calculatedDirection = if (modelScore > 0.3) "UP" else if (modelScore < -0.3) "DOWN" else "HOLD"
            var rawConf = (modelScore * 100.0).coerceIn(-100.0, 100.0)
            
            // Periodically integrate configured AI REST prediction API
            val activeProvider = _aiProvider.value
            val isAiConfigured = (activeProvider == "GEMINI" && _geminiKeyLive.value.isNotEmpty() && _geminiKeyLive.value != "MY_GEMINI_API_KEY") ||
                    (activeProvider == "OPENAI" && _openAiKeyLive.value.isNotEmpty() && _openAiKeyLive.value != "YOUR_OPENAI_API_KEY")

            if (isAiConfigured && tickCount % 15 == 0L) {
                scope.launch {
                    val aiDir = queryAiPrediction(obi, zScore, volDeltaAcc)
                    if (aiDir != "HOLD" && aiDir != "ERROR") {
                        _mlDirection.value = aiDir
                        _mlConfidence.value = 85.0
                        handleTradeLifecycle(aiDir, basePrice, currentSec)
                        // Add AI Prediction Record to evaluate in 10s
                        aiPredictions.add(PredictionRecord(currentSec, basePrice, aiDir, currentSec + 10000L))
                    }
                }
            }

            _mlDirection.value = calculatedDirection
            _mlConfidence.value = kotlin.math.abs(rawConf)

            // Evaluate Trade execution logic
            handleTradeLifecycle(calculatedDirection, basePrice, currentSec)

            // Record Local Prediction if non-flat
            if (calculatedDirection == "UP" || calculatedDirection == "DOWN") {
                localPredictions.add(PredictionRecord(currentSec, basePrice, calculatedDirection, currentSec + 10000L))
            }
        }
    }

    /**
     * Aggregates live ticks entirely in memory into OHLCV structures
     */
    private fun aggregateCandles(tick: Tick) {
        val windows = listOf("5s" to 5000L, "1m" to 60000L, "5m" to 300000L)
        for ((tf, duration) in windows) {
            val bucket = tick.timestamp - (tick.timestamp % duration)
            val list = when (tf) {
                "5s" -> candle5s
                "1m" -> candle1m
                else -> candle5m
            }
            val existing = list.lastOrNull()
            if (existing != null && existing.timestamp == bucket) {
                existing.close = tick.price
                if (tick.price > existing.high) existing.high = tick.price
                if (tick.price < existing.low) existing.low = tick.price
                existing.volume += tick.size
            } else {
                val candle = Candle(bucket, tick.price, tick.price, tick.price, tick.price, tick.size, tf)
                list.add(candle)
                if (list.size > 50) list.removeAt(0)
            }
        }
    }

    /**
     * Local trade action handler
     */
    private suspend fun handleTradeLifecycle(direction: String, price: Double, time: Long) {
        if (riskLedger.isCircuitBreakerTriggered) return

        // 1. Manage Active Positions PnL triggers
        val activeSide = riskLedger.activePositionSide
        if (activeSide != "NONE") {
            val entry = riskLedger.activePositionPrice
            val slPercent = 0.005 // 0.5% stop loss distance
            val tpPercent = 0.012 // 1.2% take profit target

            val isHittedSl = if (activeSide == "LONG") {
                price <= entry * (1.0 - slPercent)
            } else {
                price >= entry * (1.0 + slPercent)
            }
            val isHittedTp = if (activeSide == "LONG") {
                price >= entry * (1.0 + tpPercent)
            } else {
                price <= entry * (1.0 - tpPercent)
            }

            // Close criteria or signal reversal
            val isReversal = (activeSide == "LONG" && direction == "DOWN") || (activeSide == "SHORT" && direction == "UP")

            if (isHittedSl || isHittedTp || isReversal) {
                val commissionFee = price * riskLedger.activePositionQty * 0.0005 // Taker fee
                val pnlGained = riskLedger.getUnrealizedPnl(price) - commissionFee

                riskLedger.recordRealizedTrade(pnlGained, time)

                // Save completed execution into state DB persistence
                val trade = Trade(
                    timestamp = time,
                    pair = "BTCUSDT",
                    side = if (activeSide == "LONG") "SELL" else "BUY",
                    entryPrice = price,
                    quantity = riskLedger.activePositionQty,
                    realizedPnl = pnlGained,
                    commissionPaid = commissionFee,
                    activeFraction = 1.5
                )
                repository.insertTrade(trade)

                riskLedger.activePositionSide = "NONE"
                riskLedger.activePositionQty = 0.0
                riskLedger.activePositionPrice = 0.0
                _activeTrade.value = "NONE"
            }
        }

        // 2. Open brand new positions if signaling direction matches no-trade zones
        if (riskLedger.activePositionSide == "NONE" && (direction == "UP" || direction == "DOWN")) {
            // Apply leaky bucket rate limitation restrictions
            if (!leakyBucket.tryAcquire()) {
                Log.w("HftEngine", "Order execution blocked: Leaky Bucket rate limit triggered!")
                return
            }

            val equity = riskLedger.getNetEquity(price)
            val slDistanceRatio = 0.005 // Stop distance 0.5%
            val calculatedSize = riskLedger.computePositionSize(equity, price, slDistanceRatio)

            if (calculatedSize > 0.0) {
                riskLedger.activePositionSide = if (direction == "UP") "LONG" else "SHORT"
                riskLedger.activePositionPrice = price
                riskLedger.activePositionQty = calculatedSize
                _activeTrade.value = riskLedger.activePositionSide

                // Save opening executions to Trade DB lists
                val trade = Trade(
                    timestamp = time,
                    pair = "BTCUSDT",
                    side = direction,
                    entryPrice = price,
                    quantity = calculatedSize,
                    realizedPnl = 0.0,
                    commissionPaid = price * calculatedSize * 0.0005,
                    activeFraction = 1.5
                )
                repository.insertTrade(trade)
            }
        }
    }

    /**
     * Periodic calls to configured AI Provider Model asking to classify trading signals
     */
    private suspend fun queryAiPrediction(obi: Double, zScore: Double, volDelta: Double): String {
        val provider = _aiProvider.value
        val apiWrapper = apiService ?: return "HOLD"
        
        val prompt = """
            You are an expert high frequency trading quantitative model. 
            Evaluate this set of current trading micro-features and classify the most probable directional outcome in next 10 seconds.
            Features:
            Order Book Imbalance (OBI): ${String.format(java.util.Locale.US, "%.4f", obi)}
            Micro-Momentum Z-Score: ${String.format(java.util.Locale.US, "%.4f", zScore)}
            Volume Delta Acceleration 30s: ${String.format(java.util.Locale.US, "%.4f", volDelta)}
            
            Based strictly on these numbers:
            Is price acceleration going "UP", "DOWN", or remains flat ("HOLD")? 
            Return ONLY one word: "UP", "DOWN", or "HOLD".
        """.trimIndent()

        return try {
            val response = when (provider) {
                "GEMINI" -> {
                    val key = _geminiKeyLive.value
                    if (key.isEmpty() || key == "MY_GEMINI_API_KEY") return "HOLD"
                    apiWrapper.queryGemini(key, prompt)
                }
                "OPENAI" -> {
                    val key = _openAiKeyLive.value
                    if (key.isEmpty() || key == "YOUR_OPENAI_API_KEY") return "HOLD"
                    apiWrapper.queryOpenAi(key, prompt, _gptModelSelected.value)
                }
                else -> "HOLD"
            }
            val clean = response.trim().removeSurrounding("\"").uppercase()
            if (clean in listOf("UP", "DOWN", "HOLD")) {
                clean
            } else {
                "HOLD"
            }
        } catch (e: Exception) {
            "ERROR"
        }
    }
}
