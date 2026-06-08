import 'dart:async';
import 'dart:math' as math;
import 'package:flutter/material.dart';

/// Vyxora Network High-Frequency Trading (HFT) Dashboard
/// Designed for ultra-high performance streaming, utilizing [RepaintBoundary] and
/// [StreamBuilder] to isolate updates and protect UI framerates from high-frequency spikes.
void main() {
  runApp(const VyxoraApp());
}

class VyxoraApp extends StatelessWidget {
  const VyxoraApp({Key? key}) : super(key: key);

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Vyxora HFT Engine',
      debugShowCheckedModeBanner: false,
      theme: ThemeData.dark().copyWith(
        scaffoldBackgroundColor: const Color(0xFF0D0E12),
        cardColor: const Color(0xFF141722),
        primaryColor: const Color(0xFF6200EE),
        colorScheme: const ColorScheme.dark(
          primary: Color(0xFF3B82F6),
          secondary: Color(0xFF10B981),
          error: Color(0xFFEF4444),
          surface: Color(0xFF141722),
        ),
      ),
      home: const VyxoraDashboardView(),
    );
  }
}

// Model representing real-time ticks
class TradeTick {
  final DateTime timestamp;
  final double price;
  final String side; // "BUY" | "SELL"
  final double size;

  TradeTick({
    required this.timestamp,
    required this.price,
    required this.side,
    required this.size,
  });
}

// BLoC-like State Stream Controller managing exchange feeds
class VyxoraStreamController {
  final _tickController = StreamController<TradeTick>.broadcast();
  final _candleTimeframeController = StreamController<String>.broadcast();
  
  Stream<TradeTick> get tickStream => _tickController.stream;
  Stream<String> get timeframeStream => _candleTimeframeController.stream;

  Timer? _simulatedFeedTimer;
  double _basePrice = 50250.00;
  final math.Random _random = math.Random();

  VyxoraStreamController() {
    // Start generating simulated Binance Level-2 ticks at 250ms latency intervals
    _simulatedFeedTimer = Timer.periodic(const Duration(milliseconds: 250), (timer) {
      final change = (_random.nextDouble() - 0.495) * 6.5;
      _basePrice += change;
      final size = _random.nextDouble() * 1.5 + 0.05;
      final side = change >= 0 ? "BUY" : "SELL";

      _tickController.add(
        TradeTick(
          timestamp: DateTime.now(),
          price: _basePrice,
          side: side,
          size: size,
        ),
      );
    });
  }

  void switchTimeFrame(String timeframe) {
    _candleTimeframeController.add(timeframe);
  }

  void dispose() {
    _simulatedFeedTimer?.cancel();
    _tickController.close();
    _candleTimeframeController.close();
  }
}

class VyxoraDashboardView extends StatefulWidget {
  const VyxoraDashboardView({Key? key}) : super(key: key);

  @override
  State<VyxoraDashboardView> createState() => _VyxoraDashboardViewState();
}

class _VyxoraDashboardViewState extends State<VyxoraDashboardView> {
  late VyxoraStreamController _streamCore;
  String _currentTimeframe = "5s";
  final List<TradeTick> _tradesHistory = [];

  @override
  void initState() {
    super.initState();
    _streamCore = VyxoraStreamController();
    
    // Process active trade log history
    _streamCore.tickStream.listen((tick) {
      if (mounted) {
        setState(() {
          _tradesHistory.insert(0, tick);
          if (_tradesHistory.length > 50) {
            _tradesHistory.removeLast();
          }
        });
      }
    });
  }

  @override
  void dispose() {
    _streamCore.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    return Scaffold(
      appBar: AppBar(
        title: Row(
          children: [
            const Icon(Icons.bolt, color: Color(0xFF3B82F6)),
            const SizedBox(width: 8),
            Text(
              "VYXORA NETWORK HFT Core v1.4.0",
              style: TextStyle(fontWeight: FontWeight.bold, fontSize: 16, color: theme.colorScheme.primary),
            ),
          ],
        ),
        actions: [
          Container(
            margin: const EdgeInsets.only(right: 16),
            child: Row(
              children: [
                const Badge(
                  backgroundColor: Colors.green,
                  child: Icon(Icons.circle, size: 8, color: Colors.green),
                ),
                const SizedBox(width: 8),
                Text("WS: CONNECTED", style: theme.textTheme.labelMedium?.copyWith(color: Colors.green)),
              ],
            ),
          )
        ],
        backgroundColor: Colors.transparent,
        elevation: 0,
      ),
      body: LayoutBuilder(
        builder: (context, constraints) {
          final isWide = constraints.maxWidth > 900;
          return Padding(
            padding: const EdgeInsets.all(16.0),
            child: GridView.count(
              crossAxisCount: isWide ? 3 : 1,
              mainAxisSpacing: 16,
              crossAxisSpacing: 16,
              childAspectRatio: isWide ? 1.2 : 0.8,
              children: [
                // Render isolated Candlestick Graphics Canvas
                RepaintBoundary(
                  child: Card(
                    child: Padding(
                      padding: const EdgeInsets.all(12.0),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          Row(
                            mainAxisAlignment: MainAxisAlignment.spaceBetween,
                            children: [
                              Text("OHLCV Streaming Chart", style: theme.textTheme.bodyMedium?.copyWith(fontWeight: FontWeight.bold)),
                              Row(
                                children: ["5s", "1m", "5m"].map((tf) {
                                  final isActive = _currentTimeframe == tf;
                                  return Padding(
                                    padding: const EdgeInsets.only(left: 4.0),
                                    child: ChoiceChip(
                                      label: Text(tf),
                                      selected: isActive,
                                      onSelected: (val) {
                                        setState(() {
                                          _currentTimeframe = tf;
                                          _streamCore.switchTimeFrame(tf);
                                        });
                                      },
                                    ),
                                  );
                                }).toList(),
                              )
                            ],
                          ),
                          const SizedBox(height: 12),
                          Expanded(
                            child: StreamBuilder<TradeTick>(
                              stream: _streamCore.tickStream,
                              builder: (context, snapshot) {
                                if (!snapshot.hasData) {
                                  return const Center(child: CircularProgressIndicator());
                                }
                                return CustomPaint(
                                  painter: CandlestickPainter(
                                    currentPrice: snapshot.data!.price,
                                    seed: _currentTimeframe,
                                  ),
                                  child: Container(),
                                );
                              },
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                ),

                // Render High-Frequency Gauge model prediction meter
                RepaintBoundary(
                  child: Card(
                    child: Padding(
                      padding: const EdgeInsets.all(16.0),
                      child: StreamBuilder<TradeTick>(
                        stream: _streamCore.tickStream,
                        builder: (context, snapshot) {
                          double mockConfidence = 0.5;
                          String signal = "HOLD";
                          if (snapshot.hasData) {
                            final priceDecimal = snapshot.data!.price - snapshot.data!.price.floor();
                            mockConfidence = priceDecimal;
                            signal = priceDecimal > 0.6 ? "UP" : (priceDecimal < 0.4 ? "DOWN" : "HOLD");
                          }

                          return Column(
                            mainAxisAlignment: MainAxisAlignment.spaceBetween,
                            children: [
                              Text(
                                "AI PREDICTION MONITOR",
                                style: theme.textTheme.titleMedium?.copyWith(fontWeight: FontWeight.bold),
                              ),
                              CustomPaint(
                                painter: ConfidenceGaugePainter(
                                  confidence: mockConfidence,
                                  primaryColor: signal == "UP" 
                                      ? Colors.green 
                                      : (signal == "DOWN" ? Colors.red : Colors.grey),
                                ),
                                child: const SizedBox(height: 120, width: 220),
                              ),
                              Row(
                                mainAxisAlignment: MainAxisAlignment.spaceAround,
                                children: [
                                  Column(
                                    children: [
                                      Text("DIRECTIONAL BIAS", style: theme.textTheme.labelSmall),
                                      const SizedBox(height: 4),
                                      Text(
                                        signal,
                                        style: theme.textTheme.headlineSmall?.copyWith(
                                          fontWeight: FontWeight.bold,
                                          color: signal == "UP" 
                                              ? Colors.green 
                                              : (signal == "DOWN" ? Colors.red : Colors.white)
                                        ),
                                      ),
                                    ],
                                  ),
                                  Column(
                                    children: [
                                      Text("MODEL CONFIDENCE", style: theme.textTheme.labelSmall),
                                      const SizedBox(height: 4),
                                      Text(
                                        "${(mockConfidence * 100).toStringAsFixed(1)}%",
                                        style: theme.textTheme.headlineSmall?.copyWith(fontWeight: FontWeight.bold),
                                      ),
                                    ],
                                  ),
                                ],
                              )
                            ],
                          );
                        }
                      ),
                    ),
                  ),
                ),

                // Active Trade execution ledger
                Card(
                  child: Padding(
                    padding: const EdgeInsets.all(12.0),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: [
                        Text("Active Trade Ledger", style: theme.textTheme.bodyMedium?.copyWith(fontWeight: FontWeight.bold)),
                        const SizedBox(height: 8),
                        Expanded(
                          child: ListView.separated(
                            separatorBuilder: (_, __) => const Divider(height: 6),
                            itemCount: _tradesHistory.length,
                            itemBuilder: (context, index) {
                              final tick = _tradesHistory[index];
                              final isBuy = tick.side == "BUY";
                              return ListTile(
                                dense: true,
                                contentPadding: EdgeInsets.zero,
                                leading: Icon(
                                  isBuy ? Icons.arrow_upward : Icons.arrow_downward,
                                  color: isBuy ? Colors.green : Colors.red,
                                  size: 16,
                                ),
                                title: Text(
                                  "BTCUSDT Execution - Qty ${tick.size.toStringAsFixed(4)}",
                                  style: const TextStyle(fontWeight: FontWeight.bold),
                                ),
                                subtitle: Text(
                                  tick.timestamp.toIso8601String().substring(11, 19),
                                  style: theme.textTheme.bodySmall,
                                ),
                                trailing: Text(
                                  "\$${tick.price.toStringAsFixed(2)}",
                                  style: TextStyle(
                                    fontWeight: FontWeight.bold,
                                    color: isBuy ? Colors.green : Colors.red,
                                  ),
                                ),
                              );
                            },
                          ),
                        )
                      ],
                    ),
                  ),
                )
              ],
            ),
          );
        },
      ),
    );
  }
}

// Custom Painter mapping aesthetic candlestick indicators
class CandlestickPainter extends CustomPainter {
  final double currentPrice;
  final String seed;

  CandlestickPainter({required this.currentPrice, required this.seed});

  @override
  void paint(Canvas canvas, Size size) {
    final paintObj = Paint()
      ..color = const Color(0xFF1F222E)
      ..strokeWidth = 1.0;

    canvas.drawRect(Rect.fromLTWH(0, 0, size.width, size.height), paintObj);

    // Draw grid horizontal levels
    final gridLinePaint = Paint()
      ..color = const Color(0xFF2E3245)
      ..strokeWidth = 0.5;

    for (var i = 0; i < 4; i++) {
      final y = size.height * (i + 1) / 5;
      canvas.drawLine(Offset(0, y), Offset(size.width, y), gridLinePaint);
    }

    // Draw dummy candlestick shapes around current Price
    final rand = math.Random(seed.hashCode);
    final widthPerBar = size.width / 12;

    for (var i = 0; i < 11; i++) {
      final x = i * widthPerBar + widthPerBar / 2;
      final open = currentPrice + (rand.nextDouble() - 0.5) * 50;
      final close = currentPrice + (rand.nextDouble() - 0.5) * 50;
      final high = math.max(open, close) + rand.nextDouble() * 15;
      final low = math.min(open, close) - rand.nextDouble() * 15;

      final normOpen = size.height * 0.4 + (currentPrice - open) * 1.5;
      final normClose = size.height * 0.4 + (currentPrice - close) * 1.5;
      final normHigh = size.height * 0.4 + (currentPrice - high) * 1.5;
      final normLow = size.height * 0.4 + (currentPrice - low) * 1.5;

      final isBull = close >= open;
      final candlePaint = Paint()
        ..color = isBull ? Colors.green : Colors.red
        ..strokeWidth = 2.0;

      canvas.drawLine(Offset(x, normHigh.clamp(0, size.height)), Offset(x, normLow.clamp(0, size.height)), candlePaint);
      canvas.drawRect(
        Rect.fromLTRB(x - 4, normOpen.clamp(0, size.height), x + 4, normClose.clamp(0, size.height)),
        Paint()..color = isBull ? Colors.green : Colors.red,
      );
    }
  }

  @override
  bool shouldRepaint(covariant CandlestickPainter oldDelegate) {
    return oldDelegate.currentPrice != currentPrice || oldDelegate.seed != seed;
  }
}

// Custom Painter wrapping confidence parameters inside circular layout gauge
class ConfidenceGaugePainter extends CustomPainter {
  final double confidence;
  final Color primaryColor;

  ConfidenceGaugePainter({required this.confidence, required this.primaryColor});

  @override
  void paint(Canvas canvas, Size size) {
    final arcPaint = Paint()
      ..color = const Color(0xFF2E3245)
      ..strokeWidth = 14.0
      ..style = PaintingStyle.stroke
      ..strokeCap = StrokeCap.round;

    final fillPaint = Paint()
      ..color = primaryColor
      ..strokeWidth = 14.0
      ..style = PaintingStyle.stroke
      ..strokeCap = StrokeCap.round;

    final center = Offset(size.width / 2, size.height);
    final radius = size.width / 2 - 12;

    canvas.drawArc(
      Rect.fromCircle(center: center, radius: radius),
      math.pi,
      math.pi,
      false,
      arcPaint,
    );

    canvas.drawArc(
      Rect.fromCircle(center: center, radius: radius),
      math.pi,
      math.pi * confidence.clamp(0.0, 1.0),
      false,
      fillPaint,
    );
  }

  @override
  bool shouldRepaint(covariant ConfidenceGaugePainter oldDelegate) {
    return oldDelegate.confidence != confidence || oldDelegate.primaryColor != primaryColor;
  }
}
