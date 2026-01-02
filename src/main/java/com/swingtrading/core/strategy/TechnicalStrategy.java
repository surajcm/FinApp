package com.swingtrading.core.strategy;

import com.swingtrading.core.indicators.*;
import com.swingtrading.core.models.Stock;
import com.swingtrading.util.ConfigManager;

/**
 * Technical Strategy combining all indicators for comprehensive analysis.
 * Provides unified interface for stock evaluation.
 */
public class TechnicalStrategy {

    private final ConfigManager config;
    private final EntryExitCriteria criteria;

    public TechnicalStrategy() {
        this.config = ConfigManager.getInstance();
        this.criteria = new EntryExitCriteria(config);
    }

    /**
     * Complete technical analysis result.
     */
    public static class AnalysisResult {
        private final Stock stock;
        private final MovingAverage.MAResult ma;
        private final RSI.RSIResult rsi;
        private final MACD.MACDResult macd;
        private final BollingerBands.BBResult bb;
        private final int score;
        private final boolean entrySignal;
        private final boolean exitSignal;
        private final String recommendation;

        public AnalysisResult(Stock stock, MovingAverage.MAResult ma, RSI.RSIResult rsi,
                             MACD.MACDResult macd, BollingerBands.BBResult bb,
                             int score, boolean entrySignal, boolean exitSignal,
                             String recommendation) {
            this.stock = stock;
            this.ma = ma;
            this.rsi = rsi;
            this.macd = macd;
            this.bb = bb;
            this.score = score;
            this.entrySignal = entrySignal;
            this.exitSignal = exitSignal;
            this.recommendation = recommendation;
        }

        public Stock getStock() { return stock; }
        public MovingAverage.MAResult getMA() { return ma; }
        public RSI.RSIResult getRSI() { return rsi; }
        public MACD.MACDResult getMACD() { return macd; }
        public BollingerBands.BBResult getBB() { return bb; }
        public int getScore() { return score; }
        public boolean hasEntrySignal() { return entrySignal; }
        public boolean hasExitSignal() { return exitSignal; }
        public String getRecommendation() { return recommendation; }

        public boolean isBullish() {
            int bullishCount = 0;
            if (ma.isBullish()) bullishCount++;
            if (rsi.isBullish()) bullishCount++;
            if (macd.isBullish()) bullishCount++;
            if (bb.isBullish()) bullishCount++;
            return bullishCount >= 3; // Majority bullish
        }

        public boolean isBearish() {
            int bearishCount = 0;
            if (ma.isBearish()) bearishCount++;
            if (rsi.isBearish()) bearishCount++;
            if (macd.isBearish()) bearishCount++;
            if (bb.isBearish()) bearishCount++;
            return bearishCount >= 3; // Majority bearish
        }

        /**
         * Gets overall signal strength (STRONG_BUY, BUY, NEUTRAL, SELL, STRONG_SELL).
         */
        public SignalStrength getSignalStrength() {
            if (entrySignal && score >= 80) {
                return SignalStrength.STRONG_BUY;
            } else if (entrySignal || score >= 70) {
                return SignalStrength.BUY;
            } else if (exitSignal && score < 40) {
                return SignalStrength.STRONG_SELL;
            } else if (exitSignal || score < 50) {
                return SignalStrength.SELL;
            } else {
                return SignalStrength.NEUTRAL;
            }
        }

        public enum SignalStrength {
            STRONG_BUY, BUY, NEUTRAL, SELL, STRONG_SELL
        }

        @Override
        public String toString() {
            return String.format("%s: Score=%d, Signal=%s, %s",
                    stock.getSymbol(), score, getSignalStrength(), recommendation);
        }
    }

    /**
     * Performs complete technical analysis on a stock.
     *
     * @param stock Stock to analyze
     * @return Complete analysis result
     * @throws Exception if insufficient data
     */
    public AnalysisResult analyze(Stock stock) throws Exception {
        if (stock == null || !stock.hasHistoricalData()) {
            throw new IllegalArgumentException("Stock must have historical data");
        }

        // Calculate all indicators
        MovingAverage.MAResult ma = MovingAverage.analyze(stock,
                config.getSmaShort(), config.getSmaLong());
        RSI.RSIResult rsi = RSI.analyze(stock,
                config.getRsiPeriod(), config.getRsiOversold(), config.getRsiOverbought());
        MACD.MACDResult macd = MACD.analyze(stock,
                config.getMacdFast(), config.getMacdSlow(), config.getMacdSignal());
        BollingerBands.BBResult bb = BollingerBands.analyze(stock,
                config.getBbPeriod(), config.getBbStdDev());

        // Evaluate entry/exit
        EntryExitCriteria.EvaluationResult eval = criteria.evaluate(stock);

        return new AnalysisResult(stock, ma, rsi, macd, bb,
                eval.getScore(), eval.isEntrySignal(), eval.isExitSignal(),
                eval.getReason());
    }

    /**
     * Quick evaluation to check if stock is worth detailed analysis.
     *
     * @param stock Stock to evaluate
     * @return true if stock meets basic criteria
     */
    public boolean isWorthAnalyzing(Stock stock) {
        return criteria.meetsBasicCriteria(stock);
    }

    /**
     * Determines suggested stop loss level for a stock.
     *
     * @param stock Stock to analyze
     * @return Suggested stop loss price
     */
    public double suggestStopLoss(Stock stock) {
        try {
            MovingAverage.MAResult ma = MovingAverage.analyze(stock,
                    config.getSmaShort(), config.getSmaLong());

            // Use 20-day SMA as technical stop loss (with buffer)
            double technicalStop = ma.getShortMA() * 0.99;

            // Use percentage-based stop loss
            double currentPrice = stock.getCurrentPrice();
            double percentStop = currentPrice * (1.0 - config.getStopLossPercent() / 100.0);

            // Return the higher of the two (less risky)
            return Math.max(technicalStop, percentStop);

        } catch (Exception e) {
            // Fallback to percentage-based
            double currentPrice = stock.getCurrentPrice();
            return currentPrice * (1.0 - config.getStopLossPercent() / 100.0);
        }
    }

    /**
     * Calculates optimal entry price (current or limit order).
     *
     * @param stock Stock to analyze
     * @param aggressive If true, uses current price; if false, waits for pullback
     * @return Suggested entry price
     */
    public double suggestEntryPrice(Stock stock, boolean aggressive) {
        double currentPrice = stock.getCurrentPrice();

        if (aggressive) {
            return currentPrice;
        } else {
            // Wait for 1% pullback
            return currentPrice * 0.99;
        }
    }
}
