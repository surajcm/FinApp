package com.swingtrading.service;

import com.swingtrading.core.models.Portfolio;
import com.swingtrading.core.models.Signal;
import com.swingtrading.core.models.Stock;
import com.swingtrading.core.strategy.TechnicalStrategy;
import com.swingtrading.util.ConfigManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Signal Generator combines technical analysis with risk management
 * to generate complete trading signals with GTT order specifications.
 */
public class SignalGenerator {

    private final TechnicalStrategy strategy;
    private final RiskManager riskManager;
    private final ConfigManager config;

    public SignalGenerator() {
        this.strategy = new TechnicalStrategy();
        this.riskManager = new RiskManager();
        this.config = ConfigManager.getInstance();
    }

    /**
     * Generates a complete trading signal for a stock.
     *
     * @param stock Stock to analyze
     * @param portfolio Current portfolio
     * @return Signal if conditions are met, null otherwise
     */
    public Signal generateSignal(Stock stock, Portfolio portfolio) {
        try {
            // Check basic criteria first
            if (!strategy.isWorthAnalyzing(stock)) {
                return null;
            }

            // Perform technical analysis
            TechnicalStrategy.AnalysisResult analysis = strategy.analyze(stock);

            // Only generate signal if entry conditions are met
            if (!analysis.hasEntrySignal()) {
                return null;
            }

            // Check if score meets minimum threshold
            if (analysis.getScore() < config.getMinScore()) {
                return null;
            }

            // Calculate entry and stop loss
            double currentPrice = stock.getCurrentPrice();
            double entryPrice = strategy.suggestEntryPrice(stock, true); // Aggressive entry
            double stopLoss = strategy.suggestStopLoss(stock);

            // Calculate complete risk parameters
            RiskManager.RiskCalculation riskCalc = riskManager.calculateTrade(
                    portfolio, stock, entryPrice, stopLoss);

            // Validate risk parameters
            if (!riskCalc.isValid()) {
                return null; // Risk parameters don't meet criteria
            }

            // Build signal
            Signal signal = new Signal.Builder()
                    .symbol(stock.getSymbol())
                    .type(Signal.SignalType.BUY)
                    .currentPrice(currentPrice)
                    .entryPrice(entryPrice)
                    .stopLoss(riskCalc.getStopLoss())
                    .target1(riskCalc.getTarget1())
                    .target2(riskCalc.getTarget2())
                    .recommendedQuantity(riskCalc.getQuantity())
                    .riskAmount(riskCalc.getRiskAmount())
                    .positionValue(riskCalc.getPositionValue())
                    .score(analysis.getScore())
                    .reason(analysis.getRecommendation())
                    .build();

            return signal;

        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Generates signals for multiple stocks.
     *
     * @param stocks List of stocks to analyze
     * @param portfolio Current portfolio
     * @return List of generated signals (may be empty)
     */
    public List<Signal> generateSignals(List<Stock> stocks, Portfolio portfolio) {
        List<Signal> signals = new ArrayList<>();

        for (Stock stock : stocks) {
            Signal signal = generateSignal(stock, portfolio);
            if (signal != null) {
                signals.add(signal);
            }
        }

        // Sort by score (highest first)
        signals.sort((s1, s2) -> Integer.compare(s2.getScore(), s1.getScore()));

        return signals;
    }

    /**
     * Evaluates if an existing position should be exited.
     *
     * @param stock Stock to evaluate
     * @param entryPrice Original entry price
     * @param stopLoss Current stop loss
     * @return true if exit conditions are met
     */
    public boolean shouldExit(Stock stock, double entryPrice, double stopLoss) {
        try {
            TechnicalStrategy.AnalysisResult analysis = strategy.analyze(stock);

            // Exit on technical signal
            if (analysis.hasExitSignal()) {
                return true;
            }

            // Exit if score drops too low
            if (analysis.getScore() < 40) {
                return true;
            }

            // Exit if stop loss hit
            double currentPrice = stock.getCurrentPrice();
            if (currentPrice <= stopLoss) {
                return true;
            }

            return false;

        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Formats signal as GTT order specifications for Zerodha Kite.
     *
     * @param signal Signal to format
     * @return GTT order specification string
     */
    public String formatGTTOrder(Signal signal) {
        StringBuilder gtt = new StringBuilder();

        gtt.append("═══════════════════════════════════════════════════════\n");
        gtt.append(String.format("GTT ORDERS FOR %s\n", signal.getSymbol()));
        gtt.append("═══════════════════════════════════════════════════════\n\n");

        // Entry order
        gtt.append(String.format("1. ENTRY (BUY)\n"));
        gtt.append(String.format("   Symbol:    %s\n", signal.getSymbol()));
        gtt.append(String.format("   Type:      LIMIT\n"));
        gtt.append(String.format("   Price:     ₹%.2f\n", signal.getEntryPrice()));
        gtt.append(String.format("   Quantity:  %d shares\n", signal.getRecommendedQuantity()));
        gtt.append(String.format("   Value:     ₹%.2f\n\n", signal.getPositionValue()));

        // Target 1 order
        int halfQty = signal.getRecommendedQuantity() / 2;
        gtt.append(String.format("2. TARGET 1 (SELL - Book 50%% profit)\n"));
        gtt.append(String.format("   Trigger:   ₹%.2f\n", signal.getTarget1()));
        gtt.append(String.format("   Type:      LIMIT\n"));
        gtt.append(String.format("   Price:     ₹%.2f\n", signal.getTarget1()));
        gtt.append(String.format("   Quantity:  %d shares\n", halfQty));
        gtt.append(String.format("   R:R Ratio: %.1f:1\n", signal.getRewardRiskRatio1()));
        gtt.append(String.format("   Profit:    ₹%.2f (+%.1f%%)\n\n",
                (signal.getTarget1() - signal.getEntryPrice()) * halfQty,
                signal.getTarget1Percent()));

        // Target 2 order
        int remainingQty = signal.getRecommendedQuantity() - halfQty;
        gtt.append(String.format("3. TARGET 2 (SELL - Book remaining 50%%)\n"));
        gtt.append(String.format("   Trigger:   ₹%.2f\n", signal.getTarget2()));
        gtt.append(String.format("   Type:      LIMIT\n"));
        gtt.append(String.format("   Price:     ₹%.2f\n", signal.getTarget2()));
        gtt.append(String.format("   Quantity:  %d shares\n", remainingQty));
        gtt.append(String.format("   R:R Ratio: %.1f:1\n", signal.getRewardRiskRatio2()));
        gtt.append(String.format("   Profit:    ₹%.2f (+%.1f%%)\n\n",
                (signal.getTarget2() - signal.getEntryPrice()) * remainingQty,
                signal.getTarget2Percent()));

        // Stop loss order
        gtt.append(String.format("4. STOP LOSS (SELL - Protect capital)\n"));
        gtt.append(String.format("   Trigger:   ₹%.2f\n", signal.getStopLoss()));
        gtt.append(String.format("   Type:      MARKET\n"));
        gtt.append(String.format("   Quantity:  %d shares (ALL)\n", signal.getRecommendedQuantity()));
        gtt.append(String.format("   Max Loss:  ₹%.2f (%.1f%%)\n\n",
                signal.getRiskAmount(), signal.getStopLossPercent()));

        // Summary
        gtt.append("═══════════════════════════════════════════════════════\n");
        gtt.append("RISK SUMMARY\n");
        gtt.append("═══════════════════════════════════════════════════════\n");
        gtt.append(String.format("Investment:     ₹%.2f\n", signal.getPositionValue()));
        gtt.append(String.format("Risk per share: ₹%.2f\n", signal.getRiskPerShare()));
        gtt.append(String.format("Total Risk:     ₹%.2f (%.1f%% of position)\n",
                signal.getRiskAmount(), signal.getStopLossPercent()));
        gtt.append(String.format("Reward (T1):    ₹%.2f (%.1f:1 R:R)\n",
                (signal.getTarget1() - signal.getEntryPrice()) * signal.getRecommendedQuantity(),
                signal.getRewardRiskRatio1()));
        gtt.append(String.format("Reward (T2):    ₹%.2f (%.1f:1 R:R)\n",
                (signal.getTarget2() - signal.getEntryPrice()) * signal.getRecommendedQuantity(),
                signal.getRewardRiskRatio2()));
        gtt.append("═══════════════════════════════════════════════════════\n");

        return gtt.toString();
    }

    /**
     * Generates a simple signal summary for display.
     *
     * @param signal Signal to summarize
     * @return Formatted summary string
     */
    public String formatSignalSummary(Signal signal) {
        return String.format(
                "%s: BUY %d @ ₹%.2f | SL: ₹%.2f | T1: ₹%.2f (%.1f:1) | T2: ₹%.2f (%.1f:1) | Score: %d",
                signal.getSymbol(),
                signal.getRecommendedQuantity(),
                signal.getEntryPrice(),
                signal.getStopLoss(),
                signal.getTarget1(),
                signal.getRewardRiskRatio1(),
                signal.getTarget2(),
                signal.getRewardRiskRatio2(),
                signal.getScore()
        );
    }
}
