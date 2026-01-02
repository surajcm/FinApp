package com.swingtrading;

import com.swingtrading.core.models.*;
import com.swingtrading.core.strategy.TechnicalStrategy;
import com.swingtrading.data.DataService;
import com.swingtrading.data.repository.FileBasedRepository;
import com.swingtrading.data.repository.PortfolioRepository;
import com.swingtrading.service.*;
import com.swingtrading.util.ConfigManager;
import org.junit.jupiter.api.*;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for the Swing Trading Assistant.
 * Tests end-to-end workflows and component integration.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class IntegrationTest {

    private ConfigManager config;
    private DataService dataService;
    private StockScreener stockScreener;
    private SignalGenerator signalGenerator;
    private Portfolio portfolio;
    private PortfolioRepository repository;
    private PortfolioManager portfolioManager;
    private RiskManager riskManager;

    private static final String TEST_SYMBOL = "RELIANCE.NS";
    private static final String TEST_PORTFOLIO_PATH = "data/test_portfolio.json";

    @BeforeAll
    void setup() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("INTEGRATION TEST SUITE");
        System.out.println("=".repeat(60));

        // Initialize components
        config = ConfigManager.getInstance();
        dataService = new DataService();
        stockScreener = new StockScreener();
        signalGenerator = new SignalGenerator();
        riskManager = new RiskManager();

        // Create test portfolio
        portfolio = new Portfolio(100000.0);
        repository = new FileBasedRepository(TEST_PORTFOLIO_PATH);
        portfolioManager = new PortfolioManager(portfolio, repository);

        System.out.println("✓ Test environment initialized");
    }

    @AfterAll
    void cleanup() {
        // Clean up test files
        File testPortfolio = new File(TEST_PORTFOLIO_PATH);
        if (testPortfolio.exists()) {
            testPortfolio.delete();
        }

        // Close services
        dataService.close();
        stockScreener.close();
        portfolioManager.close();

        System.out.println("\n✓ Test cleanup complete");
        System.out.println("=".repeat(60));
    }

    @Test
    @Order(1)
    @DisplayName("Test 1: Configuration Loading")
    void testConfigurationLoading() {
        System.out.println("\n[Test 1] Configuration Loading");

        assertNotNull(config, "Config should not be null");
        assertTrue(config.getBudget() > 0, "Budget should be positive");
        assertTrue(config.getRiskPerTradePercent() > 0, "Risk percent should be positive");
        assertTrue(config.getMaxOpenPositions() > 0, "Max positions should be positive");

        System.out.println("  Budget: ₹" + String.format("%,.2f", config.getBudget()));
        System.out.println("  Risk per trade: " + config.getRiskPerTradePercent() + "%");
        System.out.println("  Max positions: " + config.getMaxOpenPositions());
        System.out.println("  ✓ Configuration valid");
    }

    @Test
    @Order(2)
    @DisplayName("Test 2: Data Fetching")
    void testDataFetching() throws Exception {
        System.out.println("\n[Test 2] Data Fetching");

        Stock stock = dataService.getHistoricalData(TEST_SYMBOL, 100);

        assertNotNull(stock, "Stock should not be null");
        assertTrue(stock.hasHistoricalData(), "Stock should have historical data");
        assertTrue(stock.getHistoricalDataSize() > 50, "Should have at least 50 data points");
        assertTrue(stock.getCurrentPrice() > 0, "Current price should be positive");

        System.out.println("  Symbol: " + stock.getSymbol());
        System.out.println("  Data points: " + stock.getHistoricalDataSize());
        System.out.println("  Current price: ₹" + String.format("%.2f", stock.getCurrentPrice()));
        System.out.println("  ✓ Data fetching working");
    }

    @Test
    @Order(3)
    @DisplayName("Test 3: Technical Indicators")
    void testTechnicalIndicators() throws Exception {
        System.out.println("\n[Test 3] Technical Indicators");

        Stock stock = dataService.getHistoricalData(TEST_SYMBOL, 100);
        TechnicalStrategy strategy = new TechnicalStrategy();
        TechnicalStrategy.AnalysisResult analysis = strategy.analyze(stock);

        assertNotNull(analysis, "Analysis should not be null");
        assertNotNull(analysis.getRSI(), "RSI should not be null");
        assertNotNull(analysis.getMACD(), "MACD should not be null");
        assertNotNull(analysis.getMA(), "MA should not be null");
        assertNotNull(analysis.getBB(), "Bollinger Bands should not be null");

        assertTrue(analysis.getRSI().getRSI() >= 0 && analysis.getRSI().getRSI() <= 100,
                "RSI should be between 0 and 100");
        assertTrue(analysis.getScore() >= 0 && analysis.getScore() <= 100,
                "Score should be between 0 and 100");

        System.out.println("  RSI: " + String.format("%.2f", analysis.getRSI().getRSI()));
        System.out.println("  Score: " + analysis.getScore());
        System.out.println("  Signal: " + analysis.getSignalStrength());
        System.out.println("  ✓ Technical indicators working");
    }

    @Test
    @Order(4)
    @DisplayName("Test 4: Stock Screening")
    void testStockScreening() {
        System.out.println("\n[Test 4] Stock Screening");

        List<String> watchlist = config.getWatchlist();
        assertFalse(watchlist.isEmpty(), "Watchlist should not be empty");

        StockScreener.ScreeningSummary summary = stockScreener.screen(watchlist);

        assertNotNull(summary, "Screening summary should not be null");
        assertTrue(summary.getTotalScanned() > 0, "Should have scanned stocks");
        assertTrue(summary.getScanTimeMs() > 0, "Scan time should be positive");

        System.out.println("  Stocks scanned: " + summary.getTotalScanned());
        System.out.println("  Candidates found: " + summary.getPassedFilters());
        System.out.println("  Scan time: " + summary.getScanTimeMs() + "ms");
        System.out.println("  Pass rate: " + String.format("%.1f%%",
                summary.getTotalScanned() > 0 ?
                        (summary.getPassedFilters() * 100.0 / summary.getTotalScanned()) : 0));
        System.out.println("  ✓ Stock screening working");
    }

    @Test
    @Order(5)
    @DisplayName("Test 5: Risk Management")
    void testRiskManagement() {
        System.out.println("\n[Test 5] Risk Management");

        double entryPrice = 1000.0;
        double stopLoss = riskManager.calculateStopLoss(entryPrice);
        double target1 = riskManager.calculateTarget(entryPrice, stopLoss, 2.0);
        double target2 = riskManager.calculateTarget(entryPrice, stopLoss, 3.0);

        assertTrue(stopLoss < entryPrice, "Stop loss should be below entry");
        assertTrue(target1 > entryPrice, "Target 1 should be above entry");
        assertTrue(target2 > target1, "Target 2 should be above Target 1");

        int quantity = riskManager.calculatePositionSize(
                portfolio.getTotalValue(), entryPrice, stopLoss);
        assertTrue(quantity > 0, "Position size should be positive");

        double riskAmount = (entryPrice - stopLoss) * quantity;
        double riskPercent = (riskAmount / portfolio.getTotalValue()) * 100;

        assertTrue(riskPercent <= config.getRiskPerTradePercent() + 0.1,
                "Risk should not exceed configured percentage");

        System.out.println("  Entry: ₹" + String.format("%.2f", entryPrice));
        System.out.println("  Stop Loss: ₹" + String.format("%.2f", stopLoss));
        System.out.println("  Target 1: ₹" + String.format("%.2f", target1));
        System.out.println("  Target 2: ₹" + String.format("%.2f", target2));
        System.out.println("  Quantity: " + quantity);
        System.out.println("  Risk: ₹" + String.format("%.2f", riskAmount) +
                " (" + String.format("%.2f%%", riskPercent) + ")");
        System.out.println("  ✓ Risk management working");
    }

    @Test
    @Order(6)
    @DisplayName("Test 6: Signal Generation")
    void testSignalGeneration() throws Exception {
        System.out.println("\n[Test 6] Signal Generation");

        Stock stock = dataService.getHistoricalData(TEST_SYMBOL, 100);
        Signal signal = signalGenerator.generateSignal(stock, portfolio);

        // Signal may be null if conditions not met (which is valid)
        if (signal != null) {
            assertEquals(TEST_SYMBOL, signal.getSymbol(), "Signal symbol should match");
            assertTrue(signal.getEntryPrice() > 0, "Entry price should be positive");
            assertTrue(signal.getStopLoss() > 0, "Stop loss should be positive");
            assertTrue(signal.getTarget1() > signal.getEntryPrice(),
                    "Target 1 should be above entry");
            assertTrue(signal.getRecommendedQuantity() > 0, "Quantity should be positive");

            System.out.println("  ✓ Signal generated for " + signal.getSymbol());
            System.out.println("    Entry: ₹" + String.format("%.2f", signal.getEntryPrice()));
            System.out.println("    Quantity: " + signal.getRecommendedQuantity());
            System.out.println("    Score: " + signal.getScore());
        } else {
            System.out.println("  ⚠ No signal generated (conditions not met - this is valid)");
        }

        System.out.println("  ✓ Signal generation working");
    }

    @Test
    @Order(7)
    @DisplayName("Test 7: Portfolio Management")
    void testPortfolioManagement() {
        System.out.println("\n[Test 7] Portfolio Management");

        double initialCash = portfolio.getCash();
        assertTrue(initialCash > 0, "Initial cash should be positive");

        // Create test signal
        Signal testSignal = new Signal.Builder()
                .symbol("TEST.NS")
                .type(Signal.SignalType.BUY)
                .currentPrice(1000.0)
                .entryPrice(1000.0)
                .stopLoss(980.0)
                .target1(1040.0)
                .target2(1060.0)
                .recommendedQuantity(10)
                .riskAmount(200.0)
                .positionValue(10000.0)
                .score(75)
                .reason("Test signal")
                .build();

        // Test opening position
        boolean opened = portfolioManager.openPosition(testSignal);
        assertTrue(opened, "Position should open successfully");
        assertEquals(1, portfolio.getOpenPositionsCount(), "Should have 1 open position");
        assertTrue(portfolio.getCash() < initialCash, "Cash should decrease after opening");

        // Test position retrieval
        Position position = portfolio.getPosition("TEST.NS");
        assertNotNull(position, "Position should exist");
        assertEquals(10, position.getQuantity(), "Quantity should match");

        // Test updating price
        position.updateCurrentPrice(1020.0);
        assertTrue(position.getUnrealizedPnL() > 0, "Should have unrealized profit");

        // Test closing position
        boolean closed = portfolioManager.closePosition("TEST.NS", 1020.0, "TEST");
        assertTrue(closed, "Position should close successfully");
        assertEquals(0, portfolio.getOpenPositionsCount(), "Should have 0 open positions");

        System.out.println("  Initial cash: ₹" + String.format("%,.2f", initialCash));
        System.out.println("  Final cash: ₹" + String.format("%,.2f", portfolio.getCash()));
        System.out.println("  ✓ Portfolio management working");
    }

    @Test
    @Order(8)
    @DisplayName("Test 8: Portfolio Persistence")
    void testPortfolioPersistence() throws Exception {
        System.out.println("\n[Test 8] Portfolio Persistence");

        // Save portfolio
        repository.save(portfolio);
        assertTrue(new File(TEST_PORTFOLIO_PATH).exists(),
                "Portfolio file should exist after save");

        // Load portfolio
        Portfolio loaded = repository.load();
        assertNotNull(loaded, "Loaded portfolio should not be null");
        assertEquals(portfolio.getTotalValue(), loaded.getTotalValue(), 0.01,
                "Total value should match");

        System.out.println("  Saved value: ₹" + String.format("%,.2f", portfolio.getTotalValue()));
        System.out.println("  Loaded value: ₹" + String.format("%,.2f", loaded.getTotalValue()));
        System.out.println("  ✓ Portfolio persistence working");
    }

    @Test
    @Order(9)
    @DisplayName("Test 9: Edge Cases - Empty Watchlist")
    void testEmptyWatchlist() {
        System.out.println("\n[Test 9] Edge Cases - Empty Watchlist");

        List<String> emptyList = List.of();
        StockScreener.ScreeningSummary summary = stockScreener.screen(emptyList);

        assertNotNull(summary, "Summary should not be null");
        assertEquals(0, summary.getTotalScanned(), "Should have scanned 0 stocks");

        System.out.println("  ✓ Empty watchlist handled correctly");
    }

    @Test
    @Order(10)
    @DisplayName("Test 10: Edge Cases - Invalid Symbol")
    void testInvalidSymbol() {
        System.out.println("\n[Test 10] Edge Cases - Invalid Symbol");

        assertThrows(Exception.class, () -> {
            dataService.getHistoricalData("INVALID.NS", 100);
        }, "Should throw exception for invalid symbol");

        System.out.println("  ✓ Invalid symbol handled correctly");
    }

    @Test
    @Order(11)
    @DisplayName("Test 11: Performance - Cache Effectiveness")
    void testCachePerformance() throws Exception {
        System.out.println("\n[Test 11] Performance - Cache Effectiveness");

        // First fetch (might hit cache from earlier tests)
        long start1 = System.currentTimeMillis();
        Stock stock1 = dataService.getHistoricalData(TEST_SYMBOL, 100);
        long time1 = System.currentTimeMillis() - start1;

        // Second fetch (should definitely hit cache)
        long start2 = System.currentTimeMillis();
        Stock stock2 = dataService.getHistoricalData(TEST_SYMBOL, 100);
        long time2 = System.currentTimeMillis() - start2;

        assertNotNull(stock1, "First fetch should succeed");
        assertNotNull(stock2, "Second fetch should succeed");

        // Cache should be reasonably fast (< 200ms)
        assertTrue(time2 < 200, "Cached fetch should be fast (< 200ms)");

        System.out.println("  First fetch: " + time1 + "ms");
        System.out.println("  Second fetch: " + time2 + "ms (cached)");

        if (time1 > time2) {
            double improvement = ((time1 - time2) * 100.0) / time1;
            System.out.println("  Improvement: " + String.format("%.1f%%", improvement));
        }

        System.out.println("  ✓ Cache working effectively");
    }

    @Test
    @Order(12)
    @DisplayName("Test 12: Integration - Full Workflow")
    void testFullWorkflow() throws Exception {
        System.out.println("\n[Test 12] Integration - Full Workflow");

        // Step 1: Screen stocks
        List<String> watchlist = List.of(TEST_SYMBOL);
        StockScreener.ScreeningSummary summary = stockScreener.screen(watchlist);
        assertTrue(summary.getTotalScanned() > 0, "Should scan stocks");
        System.out.println("  ✓ Step 1: Screening complete");

        // Step 2: Generate signals
        List<Stock> stocks = List.of(dataService.getHistoricalData(TEST_SYMBOL, 100));
        List<Signal> signals = signalGenerator.generateSignals(stocks, portfolio);
        assertNotNull(signals, "Signals should not be null");
        System.out.println("  ✓ Step 2: Signal generation complete (" + signals.size() + " signals)");

        // Step 3: Validate risk management
        if (!signals.isEmpty()) {
            Signal signal = signals.get(0);
            assertTrue(signal.getRecommendedQuantity() > 0, "Quantity should be positive");
            assertTrue(signal.getRiskAmount() > 0, "Risk amount should be positive");
            System.out.println("  ✓ Step 3: Risk validation passed");
        } else {
            System.out.println("  ⚠ Step 3: No signals to validate (market conditions)");
        }

        // Step 4: Portfolio operations
        double initialValue = portfolio.getTotalValue();
        assertTrue(initialValue > 0, "Portfolio value should be positive");
        System.out.println("  ✓ Step 4: Portfolio ready");

        System.out.println("  ✓ Full workflow integration successful");
    }
}
