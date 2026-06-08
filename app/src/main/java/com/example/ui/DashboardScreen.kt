package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.Candle
import com.example.data.Trade
import com.example.ui.components.CandlestickChart
import com.example.ui.components.ConfidenceGauge
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val activePrice by viewModel.activePrice.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()
    val jitter by viewModel.jitter.collectAsStateWithLifecycle()
    val activeTradePosition by viewModel.activeTradePosition.collectAsStateWithLifecycle()
    val mlDirection by viewModel.mlDirection.collectAsStateWithLifecycle()
    val mlConfidence by viewModel.mlConfidence.collectAsStateWithLifecycle()
    val tradeList by viewModel.tradeList.collectAsStateWithLifecycle()
    val isHalted by viewModel.isHalted.collectAsStateWithLifecycle()

    val isBacktesting by viewModel.isBacktesting.collectAsStateWithLifecycle()
    val latestBacktestReport by viewModel.latestBacktestReport.collectAsStateWithLifecycle()

    val aiProvider by viewModel.aiProvider.collectAsStateWithLifecycle()
    val geminiKeyLive by viewModel.geminiKeyLive.collectAsStateWithLifecycle()
    val openAiKeyLive by viewModel.openAiKeyLive.collectAsStateWithLifecycle()
    val gptModelSelected by viewModel.gptModelSelected.collectAsStateWithLifecycle()

    val aiAccuracy by viewModel.aiAccuracy.collectAsStateWithLifecycle()
    val aiPredictCount by viewModel.aiPredictCount.collectAsStateWithLifecycle()
    val aiCorrectCount by viewModel.aiCorrectCount.collectAsStateWithLifecycle()
    val localAccuracy by viewModel.localAccuracy.collectAsStateWithLifecycle()
    val localPredictCount by viewModel.localPredictCount.collectAsStateWithLifecycle()
    val localCorrectCount by viewModel.localCorrectCount.collectAsStateWithLifecycle()

    val testConnectionStatus by viewModel.testConnectionStatus.collectAsStateWithLifecycle()
    val testConnectionDetails by viewModel.testConnectionDetails.collectAsStateWithLifecycle()

    // Screen timeframe selector state matches HTML navigation style
    var selectedTimeframe by remember { mutableStateOf("5s") }

    // Fetch corresponding candle timeline
    val visibleCandlesList: List<Candle> = remember(selectedTimeframe, activePrice) {
        when (selectedTimeframe) {
            "5s" -> viewModel.engine.candle5s
            "1m" -> viewModel.engine.candle1m
            else -> viewModel.engine.candle5m
        }.toList()
    }

    // Modern Pulsing Glow Animation for the Header Status LED
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "led_pulse"
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(VyxoraBgDark),
        topBar = {
            // High-fidelity integrated header perfectly matching the Immersive UI design mockup
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VyxoraBgDark)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left Status & Node Brand Grouping
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Pulsing state indicator dot
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(VyxoraGreenBull.copy(alpha = dotAlpha))
                                .border(
                                    1.dp,
                                    VyxoraGreenBull.copy(alpha = 0.6f + (dotAlpha * 0.4f)),
                                    RoundedCornerShape(5.dp)
                                )
                        )

                        Column {
                            Text(
                                text = "VYXORA NETWORK",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = VyxoraTextSecondary,
                                letterSpacing = 2.sp
                            )
                            Text(
                                text = "HFT_CORE_V1",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                letterSpacing = (-0.5).sp
                            )
                        }
                    }

                    // Right Telemetry Metrics
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "NETWORK LATENCY",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = VyxoraTextSecondary,
                            letterSpacing = 1.2.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (connectionState == "CONNECTED") "${jitter}ms" else "DISCONNECTED",
                                fontSize = 14.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = if (connectionState == "CONNECTED") VyxoraGreenBull else VyxoraRedBear
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(VyxoraBgDark)
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. RISK & PORTFOLIO LEDGER STATS CARDS GRID (3 Columns in row layout)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("risk_ledger_summary")
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val currentEquity = viewModel.engine.riskLedger.getNetEquity(activePrice)
                    val realizedPnl = viewModel.engine.riskLedger.realizedPnl
                    val unrealizedPnl = viewModel.engine.riskLedger.getUnrealizedPnl(activePrice)
                    val tokenBucket = viewModel.engine.leakyBucket.getAvailableTokens()

                    // Card 1: Equity Node Core
                    ImmersiveStatsCard(
                        title = "EQUITY",
                        value = "$${String.format(Locale.US, "%,.1f", currentEquity / 1000.0)}k",
                        valueColor = Color.White,
                        modifier = Modifier.weight(1f)
                    )

                    // Card 2: 24H realized output
                    val pnlPercent = (realizedPnl / 100000.0) * 100.0
                    val formattedPnl = (if (realizedPnl >= 0.0) "+" else "") + String.format(Locale.US, "%.1f%%", pnlPercent)
                    ImmersiveStatsCard(
                        title = "24H P/L",
                        value = formattedPnl,
                        valueColor = if (realizedPnl >= 0) VyxoraGreenBull else VyxoraRedBear,
                        modifier = Modifier.weight(1f)
                    )

                    // Card 3: Dynamic limit rate active metric
                    val riskLimitRatio = (tokenBucket / 8.0) * 1.5
                    ImmersiveStatsCard(
                        title = "RISK (F)",
                        value = String.format(Locale.US, "%.2f%%", riskLimitRatio),
                        valueColor = VyxoraAccentBlue,
                    )
                }
            }

            // 1.2. UPCOMING CANDLE PREDICTOR AND ENGINE STATS RADAR (MAIN FOCUS HUB)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = VyxoraSurfaceDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, VyxoraGridLines, RoundedCornerShape(24.dp))
                        .testTag("upcoming_candle_prediction_hub_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        // Header with Title & Live Pulse State
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "LIVE CANDLE PREDICTION WINDOW",
                                    color = VyxoraTextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.5.sp
                                )
                                Text(
                                    text = "TARGET DIRECTION RADAR",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp
                                )
                            }
                            
                            // Dynamic pulsing state chip
                            val isRunning = (connectionState == "CONNECTED")
                            val isReconnecting = (connectionState == "RECONNECTING")
                            
                            val stateColor = if (isRunning) VyxoraGreenBull else if (isReconnecting) VyxoraAccentBlue else VyxoraRedBear
                            val stateText = if (isRunning) "ENGINE ONLINE" else if (isReconnecting) "CONNECTING..." else "CORE OFFLINE"
                            
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(stateColor.copy(alpha = 0.12f))
                                    .border(1.dp, stateColor.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(stateColor)
                                )
                                Text(
                                    text = stateText,
                                    color = stateColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Giant High-Visibility Prediction Display Display Screen Core
                        val displayColor = when (mlDirection) {
                            "UP" -> VyxoraGreenBull
                            "DOWN" -> VyxoraRedBear
                            else -> VyxoraAccentBlue
                        }
                        
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(displayColor.copy(alpha = 0.08f))
                                .border(2.dp, displayColor, RoundedCornerShape(20.dp))
                                .padding(20.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Subtitle
                                Text(
                                    text = "CURRENT LIVE CANDLE PREDICTION SIGNAL",
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )

                                // Huge Signal Status Icon & Value Line
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = when (mlDirection) {
                                            "UP" -> Icons.Default.KeyboardArrowUp
                                            "DOWN" -> Icons.Default.KeyboardArrowDown
                                            else -> Icons.Default.MoreVert
                                        },
                                        contentDescription = "Signal Icon",
                                        tint = displayColor,
                                        modifier = Modifier.size(52.dp)
                                    )
                                    
                                    Spacer(modifier = Modifier.width(8.dp))
                                    
                                    Text(
                                        text = when (mlDirection) {
                                            "UP" -> "UP / GREEN CANDLE 📈"
                                            "DOWN" -> "DOWN / RED CANDLE 📉"
                                            "HOLD" -> "HOLDING RANGE"
                                            else -> "OFFLINE / INACTIVE"
                                        },
                                        color = displayColor,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = (-0.5).sp
                                    )
                                }

                                // Quick, extremely simple status tag
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(displayColor.copy(alpha = 0.2f))
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = when (mlDirection) {
                                            "UP" -> "SIGNAL REASON: STRONG BULLISH VOLUMETRIC BUY PRESSURE"
                                            "DOWN" -> "SIGNAL REASON: STRONG BEARISH VOLUMETRIC SELL PRESSURE"
                                            "HOLD" -> "SIGNAL REASON: MARKET CONSOLIDATING IN BALANCED RANGE"
                                            else -> "PLEASE CLUSTER RUN COPROCESSOR"
                                        },
                                        color = displayColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                if (mlDirection == "UP" || mlDirection == "DOWN") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "DIAGNOSTIC PROBABILITY CONFIDENCE: ",
                                            color = Color.White.copy(alpha = 0.6f),
                                            fontSize = 11.sp
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.1f%% High Hit Rate", mlConfidence),
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(Color.White.copy(alpha = 0.1f))
                                )

                                // Simple, direct user guide text
                                Text(
                                    text = when (mlDirection) {
                                        "UP" -> "👉 NEXT ACTION DIRECTION: BUY (Targeting an Green Candle closure on the upcoming spot block)."
                                        "DOWN" -> "👉 NEXT ACTION DIRECTION: SELL (Targeting an Red Candle closure on the upcoming spot block)."
                                        "HOLD" -> "👉 NEXT ACTION DIRECTION: NO ACTION (Orderbook weights are neutral. Rest and avoid placing bids)."
                                        else -> "👉 TO DETECT PREDICTIONS: Scroll down, tap 'START ENGINE' to boot raw WebSocket ticks or AI scanner."
                                    },
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 15.sp
                                )
                            }
                        }

                        // Help flow checklist if engine is stopped
                        if (connectionState == "OFFLINE") {
                            Spacer(modifier = Modifier.height(16.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.02f))
                                    .border(1.dp, VyxoraGridLines, RoundedCornerShape(12.dp))
                                    .padding(14.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = "Help Guide",
                                            tint = VyxoraAccentBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "QUICK STARTUP ENGINE GUIDE",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp
                                        )
                                    }
                                    
                                    val stepStyle = androidx.compose.ui.text.TextStyle(color = VyxoraTextSecondary, fontSize = 11.sp, lineHeight = 15.sp)
                                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text("1️⃣ Tap the bright green 'START ENGINE' button at the bottom of the screen.", style = stepStyle)
                                        Text("2️⃣ Watch this HUD box turn into a flashing GREEN (UP) or RED (DOWN) card.", style = stepStyle)
                                        Text("3️⃣ Real-time predictions feed directly from live web socket price changes.", style = stepStyle)
                                        Text("4️⃣ Higher accuracy: Enter OpenAI or Gemini API Keys on the Settings tab to enrich signals.", style = stepStyle)
                                    }
                                }
                            }
                        }

                        // Compact High-Contrast Accuracy Scorecard Block
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(VyxoraGridLines))
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Local Model Score Column
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.02f))
                                    .border(1.dp, VyxoraGridLines, RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "LOCAL MODEL ACCURACY",
                                    color = VyxoraTextSecondary,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (localAccuracy != null) String.format(Locale.US, "%.1f%%", localAccuracy) else "N/A",
                                    color = VyxoraAccentBlue,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "${localCorrectCount}/${localPredictCount} predictions matched",
                                    color = VyxoraTextSecondary,
                                    fontSize = 9.sp
                                )
                            }

                            // AI Coprocessor Score Column
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.02f))
                                    .border(1.dp, VyxoraGridLines, RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "AI COPROCESSOR ACCURACY",
                                    color = VyxoraTextSecondary,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (aiAccuracy != null) String.format(Locale.US, "%.1f%%", aiAccuracy) else "N/A",
                                    color = if (aiAccuracy != null && aiAccuracy!! >= 60.0) VyxoraGreenBull else VyxoraTextSecondary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = "${aiCorrectCount}/${aiPredictCount} cognitive hits",
                                    color = VyxoraTextSecondary,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                }
            }

            // Circuit Breaker System warning
            if (isHalted) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = VyxoraRedBear.copy(alpha = 0.12f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, VyxoraRedBear.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                            .testTag("circuit_breaker_warning_card")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Alert Symbol",
                                tint = VyxoraRedBear,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    text = "GLOBAL CIRCUIT BREAKER TRIPPED",
                                    color = VyxoraRedBear,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Automated shutdown active: cumulative risk drawdown limit threshold breached. All execution threads halted.",
                                    color = Color.White.copy(alpha = 0.75f),
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }
            }

            // 1.5. DYNAMIC AI COPROCESSOR SETTINGS CONTROL PANEL
            item {
                var isExpanded by remember { mutableStateOf(false) }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, VyxoraGridLines, RoundedCornerShape(20.dp))
                        .testTag("ai_coprocessor_settings_card"),
                    colors = CardDefaults.cardColors(containerColor = VyxoraSurfaceDark)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isExpanded = !isExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "AI Settings",
                                    tint = VyxoraAccentBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "AI COPROCESSOR SETTINGS",
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        letterSpacing = 1.sp
                                    )
                                    Text(
                                        text = if (aiProvider == "NONE") "Direct local quant inference" else "Active: $aiProvider ($gptModelSelected)",
                                        color = VyxoraTextSecondary,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = "Expand Collapse Icon",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        if (isExpanded) {
                            Spacer(modifier = Modifier.height(16.dp))

                            // 1. Selector row for Provider (GEMINI, OPENAI, NONE)
                            Text(
                                text = "SELECT AI PREDICTION ENGINE",
                                color = VyxoraTextSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("GEMINI", "OPENAI", "NONE").forEach { provider ->
                                    val isSel = (aiProvider == provider)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSel) VyxoraAccentBlue.copy(alpha = 0.2f) else Color.Transparent)
                                            .border(
                                                1.dp,
                                                if (isSel) VyxoraAccentBlue else VyxoraGridLines,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { viewModel.setAiProvider(provider) }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (provider == "NONE") "OFF (LOCAL)" else provider,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            color = if (isSel) Color.White else VyxoraTextSecondary
                                        )
                                    }
                                }
                            }

                            // 2. Key Input Fields
                            if (aiProvider == "GEMINI") {
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "SECURE GEMINI API KEY",
                                    color = VyxoraTextSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                                OutlinedTextField(
                                    value = geminiKeyLive,
                                    onValueChange = { viewModel.setLiveGeminiKey(it) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("gemini_key_setting_input"),
                                    placeholder = { Text("Enter your Gemini API key (e.g. AIzaSy...)", fontSize = 11.sp, color = VyxoraTextSecondary) },
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = Color.White, fontFamily = FontFamily.Monospace),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = VyxoraAccentBlue,
                                        unfocusedBorderColor = VyxoraGridLines,
                                        cursorColor = VyxoraAccentBlue
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                )
                            } else if (aiProvider == "OPENAI") {
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "SECURE OPENAI API KEY",
                                    color = VyxoraTextSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                                OutlinedTextField(
                                    value = openAiKeyLive,
                                    onValueChange = { viewModel.setLiveOpenAiKey(it) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("openai_key_setting_input"),
                                    placeholder = { Text("Enter your OpenAI API key (e.g. sk-proj-...)", fontSize = 11.sp, color = VyxoraTextSecondary) },
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = Color.White, fontFamily = FontFamily.Monospace),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = VyxoraAccentBlue,
                                        unfocusedBorderColor = VyxoraGridLines,
                                        cursorColor = VyxoraAccentBlue
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                )

                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "GPT INFERENCE MODEL SELECTOR",
                                    color = VyxoraTextSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("gpt-4o-mini", "gpt-4o", "gpt-3.5-turbo").forEach { gptModel ->
                                        val isSel = (gptModelSelected == gptModel)
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isSel) VyxoraAccentBlue.copy(alpha = 0.2f) else Color.Transparent)
                                                .border(
                                                    1.dp,
                                                    if (isSel) VyxoraAccentBlue else VyxoraGridLines,
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .clickable { viewModel.setLiveGptModel(gptModel) }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = gptModel,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.sp,
                                                color = if (isSel) Color.White else VyxoraTextSecondary
                                            )
                                        }
                                    }
                                }
                            }

                            // 3. Connection Diagnostics Section
                        if (aiProvider != "NONE") {
                            Spacer(modifier = Modifier.height(16.dp))
                            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(VyxoraGridLines))
                            Spacer(modifier = Modifier.height(14.dp))
                            
                            Text(
                                text = "CONNECTION DIAGNOSTICS",
                                color = VyxoraTextSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.testAiConnection() },
                                    modifier = Modifier.weight(1.2f).height(38.dp).testTag("test_ai_connection_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (testConnectionStatus == "CONNECTING") VyxoraAccentBlue.copy(alpha = 0.5f) else VyxoraAccentBlue
                                    ),
                                    enabled = (testConnectionStatus != "CONNECTING"),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                ) {
                                    Text(
                                        text = if (testConnectionStatus == "CONNECTING") "TESTING..." else "TEST ENDPOINT",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                        )
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1.8f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(VyxoraSurfaceDark)
                                        .border(1.dp, VyxoraGridLines, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    val statusColor = when (testConnectionStatus) {
                                        "SUCCESS" -> Color(0xFF81C784)
                                        "FAILED" -> Color(0xFFE57373)
                                        "CONNECTING" -> VyxoraAccentBlue
                                        else -> VyxoraTextSecondary
                                    }
                                    Text(
                                        text = when (testConnectionStatus) {
                                            "IDLE" -> "Status: Unchecked"
                                            "CONNECTING" -> "Contacting servers..."
                                            "SUCCESS" -> "Success: Ping OK"
                                            "FAILED" -> "Failed: Bad Key"
                                            else -> "Status: Offline"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = statusColor
                                    )
                                }
                            }

                            if (testConnectionDetails.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = testConnectionDetails,
                                    fontSize = 10.sp,
                                    color = if (testConnectionStatus == "SUCCESS") Color(0xFF81C784) else Color(0xFFE57373),
                                    modifier = Modifier.fillMaxWidth(),
                                    lineHeight = 14.sp
                                )
                            }
                        }

                        // 4. Prediction Accuracy Scoring comparison dashboard
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(VyxoraGridLines))
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "PREDICTIVE REAL-TIME ACCURACY (10s WIN)",
                                color = VyxoraTextSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "RESET STATS",
                                color = VyxoraAccentBlue,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { viewModel.resetAccuracyStats() }
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        // Local quantitative model accuracy
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.03f))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Local Quant Engine", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Mathematical StandardScaler modeling", color = VyxoraTextSecondary, fontSize = 9.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (localAccuracy != null) String.format(java.util.Locale.US, "%.1f%%", localAccuracy) else "N/A",
                                    color = VyxoraAccentBlue,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text("${localCorrectCount}/${localPredictCount} hits", color = VyxoraTextSecondary, fontSize = 9.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // AI Coprocessor accuracy
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.03f))
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("AI Coprocessor (${aiProvider})", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("LLM high frequency cognitive analysis", color = VyxoraTextSecondary, fontSize = 9.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (aiAccuracy != null) String.format(java.util.Locale.US, "%.1f%%", aiAccuracy) else "N/A",
                                    color = if (aiAccuracy != null && aiAccuracy!! >= 60.0) Color(0xFF81C784) else VyxoraTextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text("${aiCorrectCount}/${aiPredictCount} hits", color = VyxoraTextSecondary, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }

            // 2. CENTRAL ADVANCED MODEL CONFIDENCE CARD WITH GLOW
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, VyxoraGridLines, RoundedCornerShape(24.dp))
                        .testTag("ml_prediction_monitor"),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        VyxoraSurfaceDark,
                                        Color.Black
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Circular dial confidence gauge representation
                            Box(
                                modifier = Modifier
                                    .size(140.dp)
                                    .testTag("confidence_gauge_card"),
                                contentAlignment = Alignment.Center
                            ) {
                                ConfidenceGauge(
                                    confidence = mlConfidence,
                                    direction = mlDirection,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Dynamic Status Indicator Pills
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val directionColor = when (mlDirection) {
                                        "UP" -> VyxoraGreenBull
                                        "DOWN" -> VyxoraRedBear
                                        else -> VyxoraAccentBlue
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(directionColor.copy(alpha = 0.12f))
                                        .border(
                                            1.dp,
                                            directionColor.copy(alpha = 0.25f),
                                            RoundedCornerShape(20.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "${mlDirection} BIAS",
                                        color = directionColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(VyxoraGridLines.copy(alpha = 0.6f))
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    val isAiConfigured = (aiProvider == "GEMINI" && geminiKeyLive.isNotEmpty() && geminiKeyLive != "MY_GEMINI_API_KEY") ||
                                            (aiProvider == "OPENAI" && openAiKeyLive.isNotEmpty() && openAiKeyLive != "YOUR_OPENAI_API_KEY")
                                    Text(
                                        text = if (isAiConfigured) "${aiProvider}_ACTIVE" else "ML_READY",
                                        color = if (isAiConfigured) VyxoraAccentBlue else Color.White.copy(alpha = 0.8f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp
                                    )
                                }
                            }

                            // Horizontal Sub-bars Telemetry Indicators
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Sub-bar 1: OBI (Book Imbalance)
                                val baseVal = mlConfidence / 100.0
                                val obiValue = if (mlDirection == "UP") baseVal * 0.8 else -baseVal * 0.8
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "OBI (Book)",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = VyxoraTextSecondary,
                                            letterSpacing = 0.8.sp
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%+.2f", obiValue),
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { baseVal.coerceIn(0.1, 0.9).toFloat() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp)),
                                        color = VyxoraGreenBull,
                                        trackColor = VyxoraGridLines
                                    )
                                }

                                // Sub-bar 2: Volume Delta
                                val volValue = 1.0 + (mlConfidence / 200.0)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Vol Delta",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = VyxoraTextSecondary,
                                            letterSpacing = 0.8.sp
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.1fx", volValue),
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { ((volValue - 1.0) / 0.5).coerceIn(0.1, 0.9).toFloat() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp)),
                                        color = VyxoraAccentBlue,
                                        trackColor = VyxoraGridLines
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. ACTIVE ORDER BOOK POSITION SUMMARY CARD
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = VyxoraSurfaceDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, VyxoraGridLines, RoundedCornerShape(16.dp))
                        .testTag("position_overview_card")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        when (activeTradePosition) {
                                            "LONG" -> VyxoraGreenBull.copy(alpha = 0.12f)
                                            "SHORT" -> VyxoraRedBear.copy(alpha = 0.12f)
                                            else -> VyxoraGridLines
                                        }
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = activeTradePosition,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = when (activeTradePosition) {
                                        "LONG" -> VyxoraGreenBull
                                        "SHORT" -> VyxoraRedBear
                                        else -> VyxoraTextSecondary
                                    },
                                    letterSpacing = 0.5.sp
                                )
                            }
                            Column {
                                Text(
                                    text = "BTCUSDT Core Position",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                if (activeTradePosition != "NONE") {
                                    val qty = viewModel.engine.riskLedger.activePositionQty
                                    val entry = viewModel.engine.riskLedger.activePositionPrice
                                    Text(
                                        text = "Size: ${String.format(Locale.US, "%.3f", qty)} BTC | Entry: ${String.format(Locale.US, "$%,.1f", entry)}",
                                        color = VyxoraTextSecondary,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                } else {
                                    Text(
                                        text = "Standing Order Book Flow Flat",
                                        color = VyxoraTextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        // Static spot feed column
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Spot Feed",
                                color = VyxoraTextSecondary,
                                fontSize = 9.sp,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = "$${String.format(Locale.US, "%,.1f", activePrice)}",
                                color = if (mlDirection == "UP") VyxoraGreenBull else if (mlDirection == "DOWN") VyxoraRedBear else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            // 4. MAIN L2 CHART VISUALIZER WINDOW
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = VyxoraSurfaceDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, VyxoraGridLines, RoundedCornerShape(20.dp))
                        .testTag("chart_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "L2 OHLCV Streaming Window",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Tick aggregate windows",
                                    color = VyxoraTextSecondary,
                                    fontSize = 10.sp
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(14.dp))

                        // High fidelity dynamic canvas chart
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        ) {
                            CandlestickChart(candles = visibleCandlesList)
                        }
                    }
                }
            }

            // 5. PURGED ROLLING VALIDATION BACKTEST ENGINE VIEW
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = VyxoraSurfaceDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, VyxoraGridLines, RoundedCornerShape(20.dp))
                        .testTag("backtest_orchestrator_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Rolling CV Core Backtester",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "Purged mathematical friction simulator",
                                    color = VyxoraTextSecondary,
                                    fontSize = 10.sp
                                )
                            }

                            Button(
                                onClick = { viewModel.runBacktestCrossValidation() },
                                colors = ButtonDefaults.buttonColors(containerColor = VyxoraAccentBlue),
                                shape = RoundedCornerShape(10.dp),
                                enabled = !isBacktesting,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("run_backtest_btn")
                            ) {
                                if (isBacktesting) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(14.dp))
                                } else {
                                    Icon(Icons.Default.History, "Record", modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(text = "Run CV", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (isBacktesting) {
                            LinearProgressIndicator(
                                color = VyxoraAccentBlue,
                                trackColor = VyxoraGridLines,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                        } else if (latestBacktestReport.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                latestBacktestReport.forEach { report ->
                                    BacktestReportItem(report = report)
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(VyxoraBgDark, RoundedCornerShape(12.dp))
                                    .border(1.dp, VyxoraGridLines, RoundedCornerShape(12.dp))
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Ready to simulate multi-window purged backtests.",
                                    color = VyxoraTextSecondary,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // 6. HISTORICAL TRADE LEDGER LAYOUT (Staged in transparent-card containers)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Active Trade Ledger",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 13.sp,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "${tradeList.size} logged executions",
                        color = VyxoraTextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            if (tradeList.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(VyxoraSurfaceDark.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .border(1.dp, VyxoraGridLines, RoundedCornerShape(16.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Awaiting trade logic execution. Start core cluster engine to aggregate live transactions.",
                            color = VyxoraTextSecondary,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        )
                    }
                }
            } else {
                items(tradeList.take(20)) { trade ->
                    TradeItemRow(trade = trade)
                }
            }

            // Added safe padding to offset bottom navigation constraints
            item {
                Spacer(modifier = Modifier.height(100.dp))
            }
        }

        // 7. FLOATING FOOTER NAVIGATION CONTROL DECK DECORATOR (Strictly matching HTML overlay style)
        Box(
            modifier = Modifier
                .fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VyxoraBgDark.copy(alpha = 0.85f))
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Timeframe Aggregate Selector Deck
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(VyxoraSurfaceDark, RoundedCornerShape(12.dp))
                            .border(1.dp, VyxoraGridLines, RoundedCornerShape(12.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("5s", "1m", "5m").forEach { tf ->
                            val isSel = tf == selectedTimeframe
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) VyxoraGridLines else Color.Transparent)
                                    .clickable { selectedTimeframe = tf }
                                    .testTag("timeframe_chip_$tf")
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tf,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = if (isSel) Color.White else VyxoraTextSecondary
                                )
                            }
                        }
                    }

                    // Direct Tactical Execution Control Deck
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Emergency Pause Button "Kill All" / "Halt Core" (Red Glowing Border matching HTML)
                        Button(
                            onClick = { viewModel.stopTradeEngine() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VyxoraRedBear.copy(alpha = 0.12f),
                                contentColor = VyxoraRedBear
                            ),
                            border = BorderStroke(1.dp, VyxoraRedBear.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("stop_engine_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(VyxoraRedBear)
                                )
                                Text(
                                    text = "HALT CORE",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }
                        }

                        // Standard Execution Entry Start Button
                        Button(
                            onClick = { viewModel.startTradeEngine() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VyxoraGreenBull,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(52.dp)
                                .testTag("start_engine_button")
                        ) {
                            Text(
                                text = "START ENGINE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    }

                    // Secondary Reset & Circuit Breaker Deck
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (isHalted) {
                                    viewModel.resetCircuitBreaker()
                                } else {
                                    viewModel.triggerCircuitBreakerForcefully()
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (isHalted) VyxoraGreenBull else VyxoraRedBear),
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("trip_cb_button")
                        ) {
                            Text(
                                text = if (isHalted) "Reset Circuit Breaker" else "Emergency Force Halt",
                                fontSize = 10.sp,
                                color = if (isHalted) VyxoraGreenBull else VyxoraRedBear
                            )
                        }

                        Button(
                            onClick = { viewModel.resetSession() },
                            colors = ButtonDefaults.buttonColors(containerColor = VyxoraGridLines),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reset_session_button")
                        ) {
                            Text(
                                text = "Clear Ledger",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

// Stats Metric item
@Composable
fun ImmersiveStatsCard(
    title: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = VyxoraSurfaceDark.copy(alpha = 0.5f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, VyxoraGridLines),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = title,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = VyxoraTextSecondary,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = valueColor
            )
        }
    }
}

// Generic backup support for existing code tags
@Composable
fun StatsMetricCard(
    title: String,
    value: String,
    subtext: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    ImmersiveStatsCard(
        title = title.uppercase(),
        value = value,
        valueColor = valueColor,
        modifier = modifier
    )
}

// Backtest output reporting visual rows
@Composable
fun BacktestReportItem(report: com.example.engine.BacktestWindowReport) {
    Surface(
        color = VyxoraBgDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, VyxoraGridLines),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = report.windowName,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                Text(
                    text = "${report.tradeCount} trades",
                    fontSize = 10.sp,
                    color = VyxoraTextSecondary,
                    fontFamily = FontFamily.Monospace
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "F1-Score", color = VyxoraTextSecondary, fontSize = 9.sp)
                    Text(
                        text = String.format(Locale.US, "%.2f%%", report.f1Score * 100.0),
                        color = VyxoraAccentBlue,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Column {
                    Text(text = "Precision", color = VyxoraTextSecondary, fontSize = 9.sp)
                    Text(
                        text = String.format(Locale.US, "%.2f%%", report.precision * 100.0),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Column {
                    Text(text = "Sharpe", color = VyxoraTextSecondary, fontSize = 9.sp)
                    Text(
                        text = String.format(Locale.US, "%.2f", report.sharpeRatio),
                        color = VyxoraGreenBull,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Column {
                    Text(text = "Max Drawdown", color = VyxoraTextSecondary, fontSize = 9.sp)
                    Text(
                        text = String.format(Locale.US, "%.2f%%", report.maxDrawdown * 100.0),
                        color = VyxoraRedBear,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

// Horizontal lists trade row item
@Composable
fun TradeItemRow(trade: Trade) {
    val dateStr = remember(trade.timestamp) {
        val formatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        formatter.format(Date(trade.timestamp))
    }

    Surface(
        color = VyxoraSurfaceDark.copy(alpha = 0.5f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, VyxoraGridLines.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .testTag("trade_row_item")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (trade.side in listOf("BUY", "LONG")) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                    contentDescription = "Side",
                    tint = if (trade.side in listOf("BUY", "LONG")) VyxoraGreenBull else VyxoraRedBear,
                    modifier = Modifier.size(14.dp)
                )

                Column {
                    Text(
                        text = "${trade.pair} ${trade.side} Filled",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 12.sp,
                        letterSpacing = 0.2.sp
                    )
                    Text(
                        text = "Time: $dateStr | Qty: ${String.format(Locale.US, "%.4f", trade.quantity)}",
                        color = VyxoraTextSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$${String.format(Locale.US, "%,.1f", trade.entryPrice)}",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace
                )
                
                if (trade.realizedPnl != 0.0) {
                    val pnlColor = if (trade.realizedPnl >= 0.0) VyxoraGreenBull else VyxoraRedBear
                    val sign = if (trade.realizedPnl >= 0.0) "+" else ""
                    Text(
                        text = "${sign}${String.format(Locale.US, "%.1f", trade.realizedPnl)} PnL",
                        color = pnlColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                } else {
                    Text(
                        text = "Holding", 
                        color = VyxoraTextSecondary, 
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}
