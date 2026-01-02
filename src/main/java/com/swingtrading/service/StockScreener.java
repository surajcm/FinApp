package com.swingtrading.service;

import com.swingtrading.core.models.Stock;
import com.swingtrading.core.strategy.TechnicalStrategy;
import com.swingtrading.data.DataService;
import com.swingtrading.util.ConfigManager;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Stock Screener scans multiple stocks and ranks them based on technical analysis.
 * Implements multi-factor scoring to identify best trading candidates.
 */
public class StockScreener {

    private final DataService dataService;
    private final TechnicalStrategy strategy;
    private final ConfigManager config;

    public StockScreener() {
        this.dataService = new DataService();
        this.strategy = new TechnicalStrategy();
        this.config = ConfigManager.getInstance();
    }

    public StockScreener(DataService dataService) {
        this.dataService = dataService;
        this.strategy = new TechnicalStrategy();
        this.config = ConfigManager.getInstance();
    }

    /**
     * Screening result for a single stock.
     */
    public static class ScreeningResult {
        private final Stock stock;
        private final TechnicalStrategy.AnalysisResult analysis;
        private final boolean passedCriteria;
        private final String reason;

        public ScreeningResult(Stock stock, TechnicalStrategy.AnalysisResult analysis,
                              boolean passedCriteria, String reason) {
            this.stock = stock;
            this.analysis = analysis;
            this.passedCriteria = passedCriteria;
            this.reason = reason;
        }

        public Stock getStock() { return stock; }
        public TechnicalStrategy.AnalysisResult getAnalysis() { return analysis; }
        public int getScore() { return analysis.getScore(); }
        public boolean passedCriteria() { return passedCriteria; }
        public String getReason() { return reason; }

        @Override
        public String toString() {
            return String.format("%s: Score=%d, Passed=%s, %s",
                    stock.getSymbol(), getScore(), passedCriteria, reason);
        }
    }

    /**
     * Screening summary with statistics.
     */
    public static class ScreeningSummary {
        private final List<ScreeningResult> allResults;
        private final List<ScreeningResult> candidates;
        private final int totalScanned;
        private final int passedFilters;
        private final long scanTimeMs;

        public ScreeningSummary(List<ScreeningResult> allResults,
                               List<ScreeningResult> candidates,
                               int totalScanned, int passedFilters,
                               long scanTimeMs) {
            this.allResults = allResults;
            this.candidates = candidates;
            this.totalScanned = totalScanned;
            this.passedFilters = passedFilters;
            this.scanTimeMs = scanTimeMs;
        }

        public List<ScreeningResult> getAllResults() { return allResults; }
        public List<ScreeningResult> getCandidates() { return candidates; }
        public int getTotalScanned() { return totalScanned; }
        public int getPassedFilters() { return passedFilters; }
        public long getScanTimeMs() { return scanTimeMs; }

        @Override
        public String toString() {
            return String.format("Screened %d stocks in %dms: %d candidates found (%.1f%% pass rate)",
                    totalScanned, scanTimeMs, passedFilters,
                    totalScanned > 0 ? (passedFilters * 100.0 / totalScanned) : 0);
        }
    }

    /**
     * Screens stocks from the default watchlist.
     *
     * @return Screening summary with ranked candidates
     */
    public ScreeningSummary screenWatchlist() {
        List<String> watchlist = config.getWatchlist();
        return screen(watchlist);
    }

    /**
     * Screens a custom list of stock symbols.
     *
     * @param symbols List of stock symbols to screen
     * @return Screening summary with ranked candidates
     */
    public ScreeningSummary screen(List<String> symbols) {
        return screen(symbols, config.getMinScore());
    }

    /**
     * Screens stocks with custom minimum score.
     *
     * @param symbols List of stock symbols to screen
     * @param minScore Minimum score threshold
     * @return Screening summary with ranked candidates
     */
    public ScreeningSummary screen(List<String> symbols, int minScore) {
        long startTime = System.currentTimeMillis();

        List<ScreeningResult> allResults = new ArrayList<>();
        int totalScanned = 0;

        System.out.println("Screening " + symbols.size() + " stocks...");

        for (int i = 0; i < symbols.size(); i++) {
            String symbol = symbols.get(i);

            // Progress indicator
            if ((i + 1) % 10 == 0 || (i + 1) == symbols.size()) {
                double progress = ((i + 1) * 100.0) / symbols.size();
                System.out.printf("\rProgress: %.0f%% (%d/%d)", progress, i + 1, symbols.size());
            }

            try {
                ScreeningResult result = screenStock(symbol, minScore);
                if (result != null) {
                    allResults.add(result);
                    totalScanned++;
                }
            } catch (Exception e) {
                // Skip stocks that fail (insufficient data, API error, etc.)
                System.err.println("\nWarning: Failed to screen " + symbol + ": " + e.getMessage());
            }
        }

        System.out.println(); // New line after progress

        // Filter candidates that passed criteria
        List<ScreeningResult> candidates = allResults.stream()
                .filter(ScreeningResult::passedCriteria)
                .sorted((r1, r2) -> Integer.compare(r2.getScore(), r1.getScore()))
                .collect(Collectors.toList());

        long scanTime = System.currentTimeMillis() - startTime;

        return new ScreeningSummary(allResults, candidates, totalScanned,
                candidates.size(), scanTime);
    }

    /**
     * Screens a single stock.
     *
     * @param symbol Stock symbol
     * @param minScore Minimum score threshold
     * @return Screening result or null if basic criteria not met
     */
    private ScreeningResult screenStock(String symbol, int minScore) throws Exception {
        // Fetch stock data
        Stock stock = dataService.getHistoricalData(symbol, 100);

        // Check basic criteria first (fast filter)
        if (!strategy.isWorthAnalyzing(stock)) {
            return new ScreeningResult(stock, null, false,
                    "Does not meet basic criteria (price/liquidity/data)");
        }

        // Perform full technical analysis
        TechnicalStrategy.AnalysisResult analysis = strategy.analyze(stock);

        // Check if meets minimum score
        boolean passed = analysis.getScore() >= minScore;
        String reason = passed ? analysis.getRecommendation() : "Score below threshold";

        return new ScreeningResult(stock, analysis, passed, reason);
    }

    /**
     * Gets top N candidates from screening results.
     *
     * @param summary Screening summary
     * @param topN Number of top candidates to return
     * @return List of top candidates
     */
    public List<ScreeningResult> getTopCandidates(ScreeningSummary summary, int topN) {
        return summary.getCandidates().stream()
                .limit(topN)
                .collect(Collectors.toList());
    }

    /**
     * Filters candidates by signal strength.
     *
     * @param summary Screening summary
     * @param minStrength Minimum signal strength
     * @return Filtered candidates
     */
    public List<ScreeningResult> filterBySignalStrength(
            ScreeningSummary summary,
            TechnicalStrategy.AnalysisResult.SignalStrength minStrength) {

        return summary.getCandidates().stream()
                .filter(result -> {
                    TechnicalStrategy.AnalysisResult.SignalStrength strength =
                            result.getAnalysis().getSignalStrength();
                    return strength.ordinal() <= minStrength.ordinal();
                })
                .collect(Collectors.toList());
    }

    /**
     * Filters candidates with entry signals.
     *
     * @param summary Screening summary
     * @return Candidates with entry signals
     */
    public List<ScreeningResult> filterWithEntrySignals(ScreeningSummary summary) {
        return summary.getCandidates().stream()
                .filter(result -> result.getAnalysis().hasEntrySignal())
                .collect(Collectors.toList());
    }

    /**
     * Filters candidates by score range.
     *
     * @param summary Screening summary
     * @param minScore Minimum score (inclusive)
     * @param maxScore Maximum score (inclusive)
     * @return Filtered candidates
     */
    public List<ScreeningResult> filterByScoreRange(
            ScreeningSummary summary, int minScore, int maxScore) {

        return summary.getCandidates().stream()
                .filter(result -> {
                    int score = result.getScore();
                    return score >= minScore && score <= maxScore;
                })
                .collect(Collectors.toList());
    }

    /**
     * Formats screening result as a table row.
     *
     * @param result Screening result
     * @return Formatted string
     */
    public String formatResult(ScreeningResult result) {
        TechnicalStrategy.AnalysisResult analysis = result.getAnalysis();
        Stock stock = result.getStock();

        return String.format("%-15s │ %3d │ %-12s │ ₹%,8.2f │ %5.1f │ %s",
                stock.getSymbol(),
                analysis.getScore(),
                analysis.getSignalStrength(),
                stock.getCurrentPrice(),
                analysis.getRSI().getRSI(),
                analysis.getMACD().isBullish() ? "↑" : (analysis.getMACD().isBearish() ? "↓" : "→"));
    }

    /**
     * Formats screening summary as a detailed report.
     *
     * @param summary Screening summary
     * @return Formatted report
     */
    public String formatSummary(ScreeningSummary summary) {
        StringBuilder report = new StringBuilder();

        report.append("\n").append("═".repeat(80)).append("\n");
        report.append("STOCK SCREENING RESULTS\n");
        report.append("═".repeat(80)).append("\n");
        report.append(String.format("Total Scanned:     %d stocks\n", summary.getTotalScanned()));
        report.append(String.format("Candidates Found:  %d stocks\n", summary.getPassedFilters()));
        report.append(String.format("Pass Rate:         %.1f%%\n",
                summary.getTotalScanned() > 0 ?
                        (summary.getPassedFilters() * 100.0 / summary.getTotalScanned()) : 0));
        report.append(String.format("Scan Time:         %dms\n", summary.getScanTimeMs()));
        report.append("═".repeat(80)).append("\n\n");

        if (summary.getCandidates().isEmpty()) {
            report.append("⚠ No stocks met the screening criteria.\n");
            report.append("  Consider lowering the minimum score threshold or adjusting criteria.\n\n");

            // Show score distribution for diagnostics
            List<ScreeningResult> allWithScores = summary.getAllResults().stream()
                    .filter(r -> r.getAnalysis() != null)
                    .collect(Collectors.toList());

            if (!allWithScores.isEmpty()) {
                long above80 = allWithScores.stream().filter(r -> r.getScore() >= 80).count();
                long above70 = allWithScores.stream().filter(r -> r.getScore() >= 70 && r.getScore() < 80).count();
                long above60 = allWithScores.stream().filter(r -> r.getScore() >= 60 && r.getScore() < 70).count();
                long above50 = allWithScores.stream().filter(r -> r.getScore() >= 50 && r.getScore() < 60).count();
                long below50 = allWithScores.stream().filter(r -> r.getScore() < 50).count();

                report.append("Score Distribution (All Scanned Stocks):\n");
                report.append("─".repeat(80)).append("\n");
                report.append(String.format("  80-100: %2d stocks (Strong - min_score=70 passes these)\n", above80));
                report.append(String.format("  70-79:  %2d stocks (Good   - min_score=70 passes these)\n", above70));
                report.append(String.format("  60-69:  %2d stocks (Fair   - try min_score=60)\n", above60));
                report.append(String.format("  50-59:  %2d stocks (Weak   - try min_score=50)\n", above50));
                report.append(String.format("  < 50:   %2d stocks (Poor)\n", below50));
                report.append("─".repeat(80)).append("\n\n");

                // Show top 3 stocks regardless of threshold
                report.append("Top 3 Stocks (Regardless of Threshold):\n");
                report.append("─".repeat(80)).append("\n");
                allWithScores.stream()
                        .sorted((r1, r2) -> Integer.compare(r2.getScore(), r1.getScore()))
                        .limit(3)
                        .forEach(result -> {
                            report.append(String.format("  %s: Score %d (%s) - %s\n",
                                    result.getStock().getSymbol(),
                                    result.getScore(),
                                    result.getAnalysis().getSignalStrength(),
                                    result.getReason()));
                        });
            }
        } else {
            report.append("TOP CANDIDATES:\n");
            report.append("─".repeat(80)).append("\n");
            report.append(String.format("%-15s │ %-3s │ %-12s │ %-10s │ %-5s │ MACD\n",
                    "Symbol", "Scr", "Signal", "Price", "RSI"));
            report.append("─".repeat(80)).append("\n");

            for (ScreeningResult result : summary.getCandidates()) {
                report.append(formatResult(result)).append("\n");
            }

            report.append("─".repeat(80)).append("\n");

            // Summary statistics
            long strongBuyCount = summary.getCandidates().stream()
                    .filter(r -> r.getAnalysis().getSignalStrength() ==
                            TechnicalStrategy.AnalysisResult.SignalStrength.STRONG_BUY)
                    .count();
            long buyCount = summary.getCandidates().stream()
                    .filter(r -> r.getAnalysis().getSignalStrength() ==
                            TechnicalStrategy.AnalysisResult.SignalStrength.BUY)
                    .count();
            long withEntrySignals = summary.getCandidates().stream()
                    .filter(r -> r.getAnalysis().hasEntrySignal())
                    .count();

            report.append(String.format("\nSignal Distribution:\n"));
            report.append(String.format("  STRONG BUY: %d\n", strongBuyCount));
            report.append(String.format("  BUY:        %d\n", buyCount));
            report.append(String.format("  With Entry Signals: %d\n", withEntrySignals));
        }

        report.append("\n").append("═".repeat(80)).append("\n");

        return report.toString();
    }

    /**
     * Closes the data service.
     */
    public void close() {
        dataService.close();
    }
}
