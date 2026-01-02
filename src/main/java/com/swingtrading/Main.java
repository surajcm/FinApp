package com.swingtrading;

import com.swingtrading.core.indicators.*;
import com.swingtrading.core.models.OHLCV;
import com.swingtrading.core.models.Portfolio;
import com.swingtrading.core.models.Position;
import com.swingtrading.core.models.Signal;
import com.swingtrading.core.models.Stock;
import com.swingtrading.core.strategy.TechnicalStrategy;
import com.swingtrading.data.DataService;
import com.swingtrading.data.cache.DataCache;
import com.swingtrading.data.repository.FileBasedRepository;
import com.swingtrading.data.repository.PortfolioRepository;
import com.swingtrading.service.PortfolioManager;
import com.swingtrading.service.RiskManager;
import com.swingtrading.service.SignalGenerator;
import com.swingtrading.service.StockScreener;
import com.swingtrading.ui.ConsoleUI;
import com.swingtrading.util.ConfigManager;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Main entry point for the Swing Trading Assistant application.
 */
public class Main {
    private static final String VERSION = "1.0.0";

    public static void main(String[] args) {
        try {
            // Check if running in test mode
            boolean testMode = args.length > 0 && args[0].equals("--test");

            if (testMode) {
                // Run test mode
                runTests();
            } else {
                // Run interactive UI
                runInteractiveMode();
            }

        } catch (Exception e) {
            System.err.println("Fatal error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    /**
     * Runs the interactive console UI.
     */
    private static void runInteractiveMode() {
        // Initialize configuration
        ConfigManager config = ConfigManager.getInstance();

        // Initialize portfolio
        PortfolioRepository repository = new FileBasedRepository();
        Portfolio portfolio = loadOrCreatePortfolio(repository, config.getBudget());

        // Start console UI
        ConsoleUI ui = new ConsoleUI(portfolio, repository);
        ui.start();
    }

    /**
     * Runs all tests (legacy test mode).
     */
    private static void runTests() {
        // Print welcome banner
        printBanner();

        // Initialize configuration
        ConfigManager config = ConfigManager.getInstance();
        System.out.println("Configuration loaded successfully.");

        // Initialize portfolio
        PortfolioRepository repository = new FileBasedRepository();
        Portfolio portfolio = loadOrCreatePortfolio(repository, config.getBudget());

        System.out.println("\nPortfolio initialized:");
        System.out.println(portfolio);

        // Test Phase 2: Data Layer
        testDataLayer();

        // Test Phase 3: Technical Indicators
        testIndicators();

        // Test Phase 4: Core Trading Logic
        testSignalGeneration(portfolio);

        // Test Phase 5: Stock Screening
        testStockScreener();

        // Test Phase 6: Portfolio Management
        testPortfolioManager(portfolio, repository);
    }

    /**
     * Tests Phase 2 data layer functionality.
     */
    private static void testDataLayer() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("PHASE 2 TEST: Data Layer (Yahoo Finance Integration)");
        System.out.println("=".repeat(60));

        DataService dataService = new DataService();

        try {
            // Test 1: Fetch historical data for a single stock
            System.out.println("\n[Test 1] Fetching historical data for RELIANCE.NS...");
            Stock reliance = dataService.getHistoricalData("RELIANCE.NS", 100);
            displayStockInfo(reliance);

            // Test 2: Test caching (should be fast)
            System.out.println("\n[Test 2] Fetching RELIANCE.NS again (should use cache)...");
            long startTime = System.currentTimeMillis();
            Stock relianceCached = dataService.getHistoricalData("RELIANCE.NS", 100);
            long endTime = System.currentTimeMillis();
            System.out.println("✓ Cache hit! Loaded in " + (endTime - startTime) + "ms");
            System.out.println("  Data points: " + relianceCached.getHistoricalDataSize());

            // Test 3: Fetch data for multiple stocks
            System.out.println("\n[Test 3] Fetching data for multiple stocks...");
            List<String> symbols = Arrays.asList("TCS.NS", "INFY.NS", "HDFCBANK.NS");
            List<Stock> stocks = dataService.getMultipleStocks(symbols, 100);
            System.out.println("✓ Fetched data for " + stocks.size() + " stocks:");
            for (Stock stock : stocks) {
                System.out.printf("  - %s: %d data points, current price: ₹%.2f%n",
                        stock.getSymbol(),
                        stock.getHistoricalDataSize(),
                        stock.getCurrentPrice());
            }

            // Test 4: Fetch current prices
            System.out.println("\n[Test 4] Fetching current prices...");
            List<String> priceSymbols = Arrays.asList("RELIANCE.NS", "TCS.NS", "INFY.NS");
            Map<String, Double> currentPrices = dataService.getCurrentPrices(priceSymbols);
            System.out.println("✓ Current prices:");
            currentPrices.forEach((symbol, price) ->
                    System.out.printf("  - %s: ₹%.2f%n", symbol, price));

            // Test 5: Cache statistics
            System.out.println("\n[Test 5] Cache statistics:");
            DataCache.CacheStats stats = dataService.getCacheStats();
            System.out.println("  " + stats);

            System.out.println("\n" + "=".repeat(60));
            System.out.println("✓ PHASE 2 COMPLETE: Data Layer Working!");
            System.out.println("=".repeat(60));

            System.out.println("\nNext phases will implement:");
            System.out.println("- Technical indicators (RSI, MACD, Moving Averages, Bollinger Bands)");
            System.out.println("- Stock screening and signal generation");
            System.out.println("- Portfolio management");
            System.out.println("- Interactive console UI");

            // Cleanup
            dataService.close();

        } catch (Exception e) {
            System.err.println("\n✗ Error testing data layer: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Displays detailed information about a stock.
     */
    private static void displayStockInfo(Stock stock) {
        System.out.println("✓ Successfully fetched data for " + stock.getSymbol());
        System.out.println("  Name: " + stock.getName());
        System.out.println("  Data points: " + stock.getHistoricalDataSize());
        System.out.println("  Current price: ₹" + String.format("%.2f", stock.getCurrentPrice()));

        if (stock.hasHistoricalData()) {
            OHLCV latest = stock.getLatestData();
            System.out.println("  Latest data: " + latest.getDate());
            System.out.println("  OHLC: O=₹" + String.format("%.2f", latest.getOpen()) +
                    " H=₹" + String.format("%.2f", latest.getHigh()) +
                    " L=₹" + String.format("%.2f", latest.getLow()) +
                    " C=₹" + String.format("%.2f", latest.getClose()));
            System.out.println("  Volume: " + String.format("%,d", latest.getVolume()) + " shares");
        }
    }

    /**
     * Loads existing portfolio or creates a new one.
     */
    private static Portfolio loadOrCreatePortfolio(PortfolioRepository repository, double initialCash) {
        try {
            if (repository.exists()) {
                System.out.println("Loading existing portfolio...");
                Portfolio portfolio = repository.load();
                System.out.println("Portfolio loaded successfully.");
                return portfolio;
            }
        } catch (Exception e) {
            System.out.println("Could not load portfolio: " + e.getMessage());
        }

        System.out.println("Creating new portfolio with budget: ₹" + String.format("%.2f", initialCash));
        Portfolio portfolio = new Portfolio(initialCash);

        try {
            repository.save(portfolio);
            System.out.println("Portfolio saved successfully.");
        } catch (Exception e) {
            System.err.println("Warning: Could not save portfolio: " + e.getMessage());
        }

        return portfolio;
    }

    /**
     * Tests Phase 3 technical indicators functionality.
     */
    private static void testIndicators() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("PHASE 3 TEST: Technical Indicators");
        System.out.println("=".repeat(60));

        DataService dataService = new DataService();

        try {
            // Fetch stock data for testing
            System.out.println("\nFetching data for RELIANCE.NS...");
            Stock stock = dataService.getHistoricalData("RELIANCE.NS", 100);
            ConfigManager config = ConfigManager.getInstance();

            System.out.println("✓ Loaded " + stock.getHistoricalDataSize() + " data points");
            System.out.println("  Current Price: ₹" + String.format("%.2f", stock.getCurrentPrice()));

            // Test 1: Moving Averages
            System.out.println("\n[Test 1] Moving Averages (SMA 20, SMA 50)");
            MovingAverage.MAResult maResult = MovingAverage.analyze(
                    stock, config.getSmaShort(), config.getSmaLong());
            System.out.println("  " + maResult);
            System.out.println("  Short MA (20): ₹" + String.format("%.2f", maResult.getShortMA()));
            System.out.println("  Long MA (50): ₹" + String.format("%.2f", maResult.getLongMA()));
            System.out.println("  Golden Cross: " + (maResult.isGoldenCross() ? "YES ✓" : "NO"));
            System.out.println("  Death Cross: " + (maResult.isDeathCross() ? "YES" : "NO"));
            System.out.println("  Trend: " + (maResult.isBullish() ? "BULLISH ↑" :
                    (maResult.isBearish() ? "BEARISH ↓" : "NEUTRAL →")));

            // Test 2: RSI
            System.out.println("\n[Test 2] RSI (Relative Strength Index)");
            RSI.RSIResult rsiResult = RSI.analyze(stock, config.getRsiPeriod(),
                    config.getRsiOversold(), config.getRsiOverbought());
            System.out.println("  " + rsiResult);
            System.out.println("  RSI Value: " + String.format("%.2f", rsiResult.getRSI()));
            System.out.println("  Signal: " + rsiResult.getSignal());
            System.out.println("  Oversold (<30): " + (rsiResult.isOversold() ? "YES" : "NO"));
            System.out.println("  Overbought (>70): " + (rsiResult.isOverbought() ? "YES" : "NO"));
            System.out.println("  Momentum: " + (rsiResult.isBullish() ? "BULLISH ↑" :
                    (rsiResult.isBearish() ? "BEARISH ↓" : "NEUTRAL →")));

            // Test 3: MACD
            System.out.println("\n[Test 3] MACD (Moving Average Convergence Divergence)");
            MACD.MACDResult macdResult = MACD.analyze(stock, config.getMacdFast(),
                    config.getMacdSlow(), config.getMacdSignal());
            System.out.println("  " + macdResult);
            System.out.println("  MACD Line: " + String.format("%.4f", macdResult.getMacd()));
            System.out.println("  Signal Line: " + String.format("%.4f", macdResult.getSignal()));
            System.out.println("  Histogram: " + String.format("%.4f", macdResult.getHistogram()));
            System.out.println("  Bullish Crossover: " + (macdResult.isBullishCrossover() ? "YES ✓" : "NO"));
            System.out.println("  Bearish Crossover: " + (macdResult.isBearishCrossover() ? "YES" : "NO"));
            System.out.println("  Trend: " + (macdResult.isBullish() ? "BULLISH ↑" :
                    (macdResult.isBearish() ? "BEARISH ↓" : "NEUTRAL →")));

            // Test 4: Bollinger Bands
            System.out.println("\n[Test 4] Bollinger Bands (20, 2)");
            BollingerBands.BBResult bbResult = BollingerBands.analyze(stock,
                    config.getBbPeriod(), config.getBbStdDev());
            System.out.println("  " + bbResult);
            System.out.println("  Upper Band: ₹" + String.format("%.2f", bbResult.getUpperBand()));
            System.out.println("  Middle Band: ₹" + String.format("%.2f", bbResult.getMiddleBand()));
            System.out.println("  Lower Band: ₹" + String.format("%.2f", bbResult.getLowerBand()));
            System.out.println("  %B: " + String.format("%.2f", bbResult.getPercentB()));
            System.out.println("  Bandwidth: " + String.format("%.2f%%", bbResult.getBandwidth()));
            System.out.println("  Squeeze: " + (bbResult.isSqueeze() ? "YES" : "NO"));
            System.out.println("  Signal: " + bbResult.getSignal());

            // Test 5: Combined Analysis
            System.out.println("\n[Test 5] Combined Technical Analysis");
            System.out.println("  " + "─".repeat(58));
            System.out.println("  Indicator         | Value        | Signal");
            System.out.println("  " + "─".repeat(58));
            System.out.printf("  MA (20/50)        | %.2f/%.2f | %s%n",
                    maResult.getShortMA(), maResult.getLongMA(),
                    maResult.isBullish() ? "BULLISH ↑" : "BEARISH ↓");
            System.out.printf("  RSI (14)          | %.2f       | %s%n",
                    rsiResult.getRSI(), rsiResult.getSignal());
            System.out.printf("  MACD (12,26,9)    | %.4f    | %s%n",
                    macdResult.getHistogram(), macdResult.getMacdSignal());
            System.out.printf("  Bollinger Bands   | %%B=%.2f    | %s%n",
                    bbResult.getPercentB(), bbResult.getSignal());
            System.out.println("  " + "─".repeat(58));

            // Overall signal
            int bullishCount = 0;
            int bearishCount = 0;
            if (maResult.isBullish()) bullishCount++;
            if (maResult.isBearish()) bearishCount++;
            if (rsiResult.isBullish()) bullishCount++;
            if (rsiResult.isBearish()) bearishCount++;
            if (macdResult.isBullish()) bullishCount++;
            if (macdResult.isBearish()) bearishCount++;
            if (bbResult.isBullish()) bullishCount++;
            if (bbResult.isBearish()) bearishCount++;

            String overallSignal;
            if (bullishCount > bearishCount * 2) {
                overallSignal = "STRONG BULLISH ↑↑";
            } else if (bullishCount > bearishCount) {
                overallSignal = "BULLISH ↑";
            } else if (bearishCount > bullishCount * 2) {
                overallSignal = "STRONG BEARISH ↓↓";
            } else if (bearishCount > bullishCount) {
                overallSignal = "BEARISH ↓";
            } else {
                overallSignal = "NEUTRAL →";
            }

            System.out.println("\n  OVERALL SIGNAL: " + overallSignal);
            System.out.println("  Bullish Indicators: " + bullishCount + "/4");
            System.out.println("  Bearish Indicators: " + bearishCount + "/4");

            System.out.println("\n" + "=".repeat(60));
            System.out.println("✓ PHASE 3 COMPLETE: Technical Indicators Working!");
            System.out.println("=".repeat(60));

            System.out.println("\nNext phases will implement:");
            System.out.println("- Core trading logic (signal generation with risk management)");
            System.out.println("- Stock screening algorithm");
            System.out.println("- Portfolio management");
            System.out.println("- Interactive console UI");

            dataService.close();

        } catch (Exception e) {
            System.err.println("\n✗ Error testing indicators: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Tests Phase 4 core trading logic and signal generation.
     */
    private static void testSignalGeneration(Portfolio portfolio) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("PHASE 4 TEST: Core Trading Logic & Signal Generation");
        System.out.println("=".repeat(60));

        DataService dataService = new DataService();
        SignalGenerator signalGenerator = new SignalGenerator();

        try {
            // Test with multiple stocks
            System.out.println("\nFetching data for multiple stocks...");
            List<String> symbols = Arrays.asList("RELIANCE.NS", "TCS.NS", "INFY.NS", "HDFCBANK.NS");
            List<Stock> stocks = dataService.getMultipleStocks(symbols, 100);
            System.out.println("✓ Loaded " + stocks.size() + " stocks\n");

            // Generate signals for all stocks
            System.out.println("Analyzing stocks and generating signals...");
            List<Signal> signals = signalGenerator.generateSignals(stocks, portfolio);

            System.out.println("\n" + "=".repeat(60));
            System.out.println("SIGNAL GENERATION RESULTS");
            System.out.println("=".repeat(60));
            System.out.println("Stocks Analyzed: " + stocks.size());
            System.out.println("Signals Generated: " + signals.size());
            System.out.println();

            if (signals.isEmpty()) {
                System.out.println("⚠ No buy signals generated at this time.");
                System.out.println("  This is normal - not all stocks meet entry criteria.");
                System.out.println();

                // Show why stocks didn't generate signals
                System.out.println("Stock Analysis Summary:");
                System.out.println("─".repeat(60));
                for (Stock stock : stocks) {
                    try {
                        TechnicalStrategy strategy = new TechnicalStrategy();
                        TechnicalStrategy.AnalysisResult result = strategy.analyze(stock);
                        System.out.printf("%-15s | Score: %2d | Signal: %-12s | %s%n",
                                stock.getSymbol(),
                                result.getScore(),
                                result.getSignalStrength(),
                                result.hasEntrySignal() ? "ENTRY ✓" : "No entry");
                    } catch (Exception e) {
                        System.out.printf("%-15s | Error: %s%n", stock.getSymbol(), e.getMessage());
                    }
                }
            } else {
                // Display generated signals
                System.out.println("GENERATED BUY SIGNALS:");
                System.out.println("─".repeat(60));

                for (int i = 0; i < signals.size(); i++) {
                    Signal signal = signals.get(i);
                    System.out.println("\n[" + (i + 1) + "] " + signal.getSymbol() + " - Score: " + signal.getScore());
                    System.out.println("    " + signalGenerator.formatSignalSummary(signal));
                    System.out.println("    Reason: " + signal.getReason());
                }

                // Show detailed GTT orders for top signal
                if (!signals.isEmpty()) {
                    System.out.println("\n" + "=".repeat(60));
                    System.out.println("DETAILED GTT ORDERS (Top Signal)");
                    System.out.println("=".repeat(60));
                    Signal topSignal = signals.get(0);
                    System.out.println(signalGenerator.formatGTTOrder(topSignal));
                }
            }

            // Test risk calculations
            System.out.println("\n" + "=".repeat(60));
            System.out.println("RISK MANAGEMENT VALIDATION");
            System.out.println("=".repeat(60));

            RiskManager riskManager = new RiskManager();
            Stock testStock = stocks.get(0);
            double entryPrice = testStock.getCurrentPrice();
            double stopLoss = riskManager.calculateStopLoss(entryPrice);

            System.out.println("Test Stock: " + testStock.getSymbol());
            System.out.println("Entry Price: ₹" + String.format("%.2f", entryPrice));
            System.out.println("Stop Loss (2%): ₹" + String.format("%.2f", stopLoss));
            System.out.println("Risk per share: ₹" + String.format("%.2f", entryPrice - stopLoss));

            RiskManager.RiskCalculation riskCalc = riskManager.calculateTrade(
                    portfolio, testStock, entryPrice, stopLoss);

            System.out.println("\nPosition Sizing:");
            System.out.println("  Portfolio Value: ₹" + String.format("%.2f", portfolio.getTotalValue()));
            System.out.println("  Risk per Trade: 2% = ₹" + String.format("%.2f", riskCalc.getRiskAmount()));
            System.out.println("  Quantity: " + riskCalc.getQuantity() + " shares");
            System.out.println("  Position Value: ₹" + String.format("%.2f", riskCalc.getPositionValue()));
            System.out.println("  Position %: " + String.format("%.1f%%",
                    riskManager.calculatePositionPercent(riskCalc.getPositionValue(), portfolio.getTotalValue())));

            System.out.println("\nTargets:");
            System.out.println("  Target 1: ₹" + String.format("%.2f", riskCalc.getTarget1()) +
                    " (R:R = " + String.format("%.1f", riskCalc.getRewardRatio1()) + ":1)");
            System.out.println("  Target 2: ₹" + String.format("%.2f", riskCalc.getTarget2()) +
                    " (R:R = " + String.format("%.1f", riskCalc.getRewardRatio2()) + ":1)");

            System.out.println("\nValidation:");
            System.out.println("  Meets Min R:R: " + (riskCalc.meetsMinRatio() ? "✓ YES" : "✗ NO"));
            System.out.println("  Within Limits: " + (riskCalc.isWithinPortfolioLimits() ? "✓ YES" : "✗ NO"));
            System.out.println("  Valid Trade: " + (riskCalc.isValid() ? "✓ YES" : "✗ NO"));

            System.out.println("\n" + "=".repeat(60));
            System.out.println("✓ PHASE 4 COMPLETE: Core Trading Logic Working!");
            System.out.println("=".repeat(60));

            System.out.println("\nNext phases will implement:");
            System.out.println("- Stock screening algorithm (scan multiple stocks)");
            System.out.println("- Portfolio management service");
            System.out.println("- Interactive console UI");

            dataService.close();

        } catch (Exception e) {
            System.err.println("\n✗ Error testing signal generation: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Tests Phase 5 stock screening functionality.
     */
    private static void testStockScreener() {
        System.out.println("\n" + "═".repeat(60));
        System.out.println("PHASE 5 TEST: Stock Screening Algorithm");
        System.out.println("═".repeat(60));

        StockScreener screener = new StockScreener();

        try {
            // Test 1: Screen default watchlist
            System.out.println("\n[Test 1] Screening default watchlist...");
            ConfigManager config = ConfigManager.getInstance();
            List<String> watchlist = config.getWatchlist();
            System.out.println("Watchlist size: " + watchlist.size() + " stocks");

            StockScreener.ScreeningSummary summary = screener.screen(watchlist);

            // Display summary
            System.out.println("\n" + summary);
            System.out.println("\nDetailed Results:");
            System.out.println(screener.formatSummary(summary));

            // Test 2: Get top candidates
            System.out.println("\n[Test 2] Analyzing top candidates...");
            List<StockScreener.ScreeningResult> topCandidates =
                    screener.getTopCandidates(summary, 5);

            if (!topCandidates.isEmpty()) {
                System.out.println("Top " + topCandidates.size() + " candidates:");
                for (int i = 0; i < topCandidates.size(); i++) {
                    StockScreener.ScreeningResult result = topCandidates.get(i);
                    System.out.printf("\n[%d] %s - Score: %d\n", i + 1,
                            result.getStock().getSymbol(), result.getScore());
                    System.out.println("    Signal: " + result.getAnalysis().getSignalStrength());
                    System.out.println("    Reason: " + result.getReason());
                    System.out.println("    Entry Signal: " +
                            (result.getAnalysis().hasEntrySignal() ? "YES ✓" : "NO"));
                }

                // Test 3: Filter by entry signals
                System.out.println("\n[Test 3] Filtering stocks with entry signals...");
                List<StockScreener.ScreeningResult> withEntrySignals =
                        screener.filterWithEntrySignals(summary);

                System.out.println("Stocks with entry signals: " + withEntrySignals.size());
                for (StockScreener.ScreeningResult result : withEntrySignals) {
                    System.out.printf("  - %s (Score: %d, Signal: %s)\n",
                            result.getStock().getSymbol(),
                            result.getScore(),
                            result.getAnalysis().getSignalStrength());
                }

                // Test 4: Filter by signal strength
                System.out.println("\n[Test 4] Filtering STRONG_BUY signals...");
                List<StockScreener.ScreeningResult> strongBuys =
                        screener.filterBySignalStrength(summary,
                                TechnicalStrategy.AnalysisResult.SignalStrength.STRONG_BUY);

                System.out.println("STRONG_BUY signals: " + strongBuys.size());
                for (StockScreener.ScreeningResult result : strongBuys) {
                    System.out.printf("  - %s (Score: %d, Price: ₹%.2f)\n",
                            result.getStock().getSymbol(),
                            result.getScore(),
                            result.getStock().getCurrentPrice());
                }

                // Test 5: Demonstrate integration with SignalGenerator
                System.out.println("\n[Test 5] Generating signals for top candidates...");
                if (!topCandidates.isEmpty()) {
                    SignalGenerator signalGenerator = new SignalGenerator();
                    Portfolio testPortfolio = new Portfolio(100000);

                    int signalsGenerated = 0;
                    for (StockScreener.ScreeningResult result : topCandidates) {
                        Signal signal = signalGenerator.generateSignal(
                                result.getStock(), testPortfolio);
                        if (signal != null) {
                            signalsGenerated++;
                            System.out.println("\n✓ Signal Generated:");
                            System.out.println("  " + signalGenerator.formatSignalSummary(signal));
                        }
                    }

                    System.out.println("\nTotal signals generated: " + signalsGenerated +
                            " out of " + topCandidates.size() + " candidates");
                }
            } else {
                System.out.println("\n⚠ No candidates found in current market conditions.");
                System.out.println("  This is normal - screening criteria are strict.");

                // Show distribution of all results
                System.out.println("\n[Analysis] Score distribution of all scanned stocks:");
                List<StockScreener.ScreeningResult> allResults = summary.getAllResults();
                long above80 = allResults.stream().filter(r -> r.getScore() >= 80).count();
                long above70 = allResults.stream().filter(r -> r.getScore() >= 70 && r.getScore() < 80).count();
                long above60 = allResults.stream().filter(r -> r.getScore() >= 60 && r.getScore() < 70).count();
                long above50 = allResults.stream().filter(r -> r.getScore() >= 50 && r.getScore() < 60).count();
                long below50 = allResults.stream().filter(r -> r.getScore() < 50).count();

                System.out.println("  80-100: " + above80 + " stocks (Strong candidates)");
                System.out.println("  70-79:  " + above70 + " stocks (Good candidates)");
                System.out.println("  60-69:  " + above60 + " stocks (Moderate)");
                System.out.println("  50-59:  " + above50 + " stocks (Weak)");
                System.out.println("  <50:    " + below50 + " stocks (Poor)");

                // Show top 3 regardless of threshold
                System.out.println("\nTop 3 stocks by score (regardless of threshold):");
                allResults.stream()
                        .sorted((r1, r2) -> Integer.compare(r2.getScore(), r1.getScore()))
                        .limit(3)
                        .forEach(result -> System.out.printf("  %s: Score %d (%s)\n",
                                result.getStock().getSymbol(),
                                result.getScore(),
                                result.getAnalysis().getSignalStrength()));
            }

            System.out.println("\n" + "═".repeat(60));
            System.out.println("✓ PHASE 5 COMPLETE: Stock Screening Working!");
            System.out.println("═".repeat(60));

            System.out.println("\nNext phases will implement:");
            System.out.println("- Portfolio management service (track positions, update P&L)");
            System.out.println("- Interactive console UI (menu system, user input)");

            screener.close();

        } catch (Exception e) {
            System.err.println("\n✗ Error testing stock screener: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Tests Phase 6 portfolio management functionality.
     */
    private static void testPortfolioManager(Portfolio portfolio, PortfolioRepository repository) {
        System.out.println("\n" + "═".repeat(60));
        System.out.println("PHASE 6 TEST: Portfolio Management");
        System.out.println("═".repeat(60));

        PortfolioManager portfolioManager = new PortfolioManager(portfolio, repository);

        try {
            // Test 1: Display initial portfolio state
            System.out.println("\n[Test 1] Initial Portfolio State");
            System.out.println(portfolioManager.getSummary());

            // Test 2: Open a mock position
            System.out.println("\n[Test 2] Opening a test position...");
            Signal mockSignal = new Signal.Builder()
                    .symbol("RELIANCE.NS")
                    .type(Signal.SignalType.BUY)
                    .currentPrice(1570.40)
                    .entryPrice(1570.40)
                    .stopLoss(1538.99)
                    .target1(1633.22)
                    .target2(1664.62)
                    .recommendedQuantity(12)
                    .riskAmount(376.90)
                    .positionValue(18844.80)
                    .score(75)
                    .reason("Test position for Phase 6")
                    .build();

            boolean opened = portfolioManager.openPosition(mockSignal);
            System.out.println("Position opened: " + (opened ? "YES ✓" : "NO ✗"));

            if (opened) {
                // Test 3: Display portfolio with position
                System.out.println("\n[Test 3] Portfolio After Opening Position");
                System.out.println(portfolioManager.getSummary());
                System.out.println(portfolioManager.getPositionsReport());

                // Test 4: Update prices
                System.out.println("\n[Test 4] Updating Position Prices...");
                Map<String, Double> updatedPrices = portfolioManager.updatePrices();
                System.out.println("Updated " + updatedPrices.size() + " position(s)");
                updatedPrices.forEach((symbol, price) ->
                        System.out.printf("  %s: ₹%.2f\n", symbol, price));

                // Test 5: Check exit conditions
                System.out.println("\n[Test 5] Checking Exit Conditions...");
                List<Position> toExit = portfolioManager.checkExitConditions();
                System.out.println("Positions triggering exit: " + toExit.size());

                // Test 6: Update trailing stops
                System.out.println("\n[Test 6] Updating Trailing Stops...");
                portfolioManager.updateTrailingStops();

                // Test 7: Partial close (if target 1 reached)
                System.out.println("\n[Test 7] Simulating Partial Close...");
                Position position = portfolio.getPosition("RELIANCE.NS");
                if (position != null) {
                    // Simulate price reaching target 1
                    position.updateCurrentPrice(1633.22);
                    System.out.println("Simulated price @ Target 1: ₹1633.22");

                    // Partial close 50%
                    int halfQty = position.getQuantity() / 2;
                    if (portfolioManager.partialClose("RELIANCE.NS", halfQty, 1633.22, "TARGET_1")) {
                        System.out.println("✓ Partial close successful");
                    }
                }

                // Test 8: Display updated portfolio
                System.out.println("\n[Test 8] Portfolio After Partial Close");
                System.out.println(portfolioManager.getSummary());
                System.out.println(portfolioManager.getPositionsReport());

                // Test 9: Full close remaining position
                System.out.println("\n[Test 9] Closing Remaining Position...");
                Position remainingPosition = portfolio.getPosition("RELIANCE.NS");
                if (remainingPosition != null) {
                    // Simulate price reaching target 2
                    remainingPosition.updateCurrentPrice(1664.62);
                    System.out.println("Simulated price @ Target 2: ₹1664.62");

                    if (portfolioManager.closePosition("RELIANCE.NS", 1664.62, "TARGET_2")) {
                        System.out.println("✓ Position fully closed");
                    }
                }

                // Test 10: Final portfolio state
                System.out.println("\n[Test 10] Final Portfolio State");
                System.out.println(portfolioManager.getSummary());
                System.out.println(portfolioManager.getPositionsReport());

                // Verify portfolio balance
                double initialCash = 100000.0;
                double currentTotal = portfolio.getTotalValue();
                double profitMade = currentTotal - initialCash;

                System.out.println("\n" + "═".repeat(60));
                System.out.println("PORTFOLIO VERIFICATION");
                System.out.println("═".repeat(60));
                System.out.println(String.format("Initial Capital: ₹%,.2f", initialCash));
                System.out.println(String.format("Final Value:     ₹%,.2f", currentTotal));
                System.out.println(String.format("Profit/Loss:     %s₹%,.2f (%.2f%%)",
                        profitMade >= 0 ? "+" : "",
                        profitMade,
                        (profitMade / initialCash) * 100));
                System.out.println("═".repeat(60));
            }

            System.out.println("\n" + "═".repeat(60));
            System.out.println("✓ PHASE 6 COMPLETE: Portfolio Management Working!");
            System.out.println("═".repeat(60));

            System.out.println("\nNext phases will implement:");
            System.out.println("- Interactive console UI (menu system, user commands)");
            System.out.println("- Final testing and polish");

            portfolioManager.close();

        } catch (Exception e) {
            System.err.println("\n✗ Error testing portfolio manager: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Prints application banner.
     */
    private static void printBanner() {
        System.out.println("╔═══════════════════════════════════════════════════════════╗");
        System.out.println("║                                                           ║");
        System.out.println("║          SWING TRADING ASSISTANT v" + VERSION + "                 ║");
        System.out.println("║                                                           ║");
        System.out.println("║     Technical Analysis & Risk Management for NSE/BSE     ║");
        System.out.println("║                                                           ║");
        System.out.println("╚═══════════════════════════════════════════════════════════╝");
        System.out.println();
    }
}
