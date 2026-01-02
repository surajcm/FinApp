package com.swingtrading;

import com.swingtrading.service.StockScreener;
import com.swingtrading.util.ConfigManager;

import java.util.List;

/**
 * Quick diagnostic test to show screening results with score distribution.
 */
public class TestScreeningDiagnostics {

    public static void main(String[] args) {
        System.out.println("╔═══════════════════════════════════════════════════════════╗");
        System.out.println("║         STOCK SCREENING DIAGNOSTICS TEST                 ║");
        System.out.println("╚═══════════════════════════════════════════════════════════╝\n");

        StockScreener screener = new StockScreener();
        ConfigManager config = ConfigManager.getInstance();

        try {
            // Get watchlist
            List<String> watchlist = config.getWatchlist();
            int minScore = config.getMinScore();

            System.out.println("Configuration:");
            System.out.println("  Watchlist Size: " + watchlist.size() + " stocks");
            System.out.println("  Min Score Threshold: " + minScore);
            System.out.println("  Min Price: ₹" + config.getMinPrice());
            System.out.println("  Min Volume: " + String.format("%,d", config.getMinVolume()));
            System.out.println();

            // Run screening
            System.out.println("Starting screening...\n");
            StockScreener.ScreeningSummary summary = screener.screen(watchlist);

            // Display results with diagnostics
            System.out.println(screener.formatSummary(summary));

            // Additional diagnostic: Show ALL results with details
            if (summary.getAllResults().isEmpty()) {
                System.out.println("\n⚠ WARNING: No results returned at all!");
                System.out.println("  This usually means:");
                System.out.println("  1. Data fetching failed for all stocks");
                System.out.println("  2. All stocks failed basic criteria (price/volume/data size)");
                System.out.println("  3. API quota exceeded or network issues");
            } else {
                System.out.println("\nDETAILED BREAKDOWN (All Stocks):");
                System.out.println("═".repeat(80));
                System.out.printf("%-15s │ Score │ Passed │ Reason\n", "Symbol");
                System.out.println("─".repeat(80));

                for (StockScreener.ScreeningResult result : summary.getAllResults()) {
                    if (result.getAnalysis() != null) {
                        System.out.printf("%-15s │  %3d  │  %s   │ %s\n",
                                result.getStock().getSymbol(),
                                result.getScore(),
                                result.passedCriteria() ? "✓" : "✗",
                                result.getReason());
                    } else {
                        System.out.printf("%-15s │   -   │  ✗   │ %s\n",
                                result.getStock().getSymbol(),
                                result.getReason());
                    }
                }
                System.out.println("═".repeat(80));
            }

            // Suggestions
            System.out.println("\nSUGGESTIONS:");
            long scored = summary.getAllResults().stream()
                    .filter(r -> r.getAnalysis() != null)
                    .count();

            if (scored == 0) {
                System.out.println("  ⚠ No stocks passed basic criteria!");
                System.out.println("    - Check if watchlist symbols are valid");
                System.out.println("    - Verify stocks have 60+ days of historical data");
                System.out.println("    - Lower min_price threshold in config.properties");
            } else if (summary.getPassedFilters() == 0) {
                // Find highest score
                int maxScore = summary.getAllResults().stream()
                        .filter(r -> r.getAnalysis() != null)
                        .mapToInt(r -> r.getScore())
                        .max()
                        .orElse(0);

                System.out.println("  Current threshold: " + minScore);
                System.out.println("  Highest score found: " + maxScore);

                if (maxScore < 50) {
                    System.out.println("  ⚠ All stocks scored poorly (<50)");
                    System.out.println("    - Market may be in unfavorable conditions");
                    System.out.println("    - Try expanding watchlist to more stocks");
                    System.out.println("    - Consider different market sectors");
                } else if (maxScore >= 60) {
                    System.out.println("  ✓ Try lowering threshold:");
                    if (maxScore >= 65) {
                        System.out.println("    - Set min_score=60 in config.properties");
                    } else {
                        System.out.println("    - Set min_score=55 in config.properties");
                    }
                } else {
                    System.out.println("  ⚠ Scores are moderate (50-59)");
                    System.out.println("    - Set min_score=50 to see marginal candidates");
                    System.out.println("    - Or wait for better market conditions");
                }
            } else {
                System.out.println("  ✓ Screening working correctly!");
                System.out.println("    Found " + summary.getPassedFilters() + " candidate(s)");
            }

            screener.close();

        } catch (Exception e) {
            System.err.println("\n✗ Error running diagnostics: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
