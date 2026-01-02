package com.swingtrading.core.strategy;

import com.swingtrading.core.indicators.*;
import com.swingtrading.core.models.Stock;
import com.swingtrading.util.ConfigManager;

/**
 * Entry and Exit Criteria evaluation for swing trading.
 * Combines multiple technical indicators to determine trade signals.
 */
public class EntryExitCriteria {

    private final ConfigManager config;

    public EntryExitCriteria() {
        this.config = ConfigManager.getInstance();
    }

    public EntryExitCriteria(ConfigManager config) {
        this.config = config;
    }

    /**
     * Evaluates if entry conditions are met for a buy signal.
     *
     * Entry Conditions (ALL must be true):
     * 1. MACD bullish crossover (last 3 days) OR positive histogram and growing
     * 2. Price above 20-day SMA
     * 3. RSI between 40-70 (building momentum, not overbought)
     * 4. Volume above 20-day average (TODO: implement in future)
     * 5. 20-day SMA above 50-day SMA (uptrend)
     *
     * @param stock Stock to evaluate
     * @return true if all entry conditions are met
     */
    public boolean meetsEntryConditions(Stock stock) {
        try {
            // Calculate all indicators
            MACD.MACDResult macd = MACD.analyze(stock,
                    config.getMacdFast(), config.getMacdSlow(), config.getMacdSignal());
            RSI.RSIResult rsi = RSI.analyze(stock,
                    config.getRsiPeriod(), config.getRsiOversold(), config.getRsiOverbought());
            MovingAverage.MAResult ma = MovingAverage.analyze(stock,
                    config.getSmaShort(), config.getSmaLong());

            // Condition 1: MACD bullish
            boolean macdBullish = macd.isBullishCrossover() ||
                    (macd.isHistogramPositive() && macd.isHistogramGrowing());

            // Condition 2: Price above 20-day SMA
            boolean priceAboveShortMA = ma.isPriceAboveShortMA();

            // Condition 3: RSI in momentum zone (not extreme)
            double rsiValue = rsi.getRSI();
            boolean rsiInRange = rsiValue > 40 && rsiValue < 70;

            // Condition 4: Volume check (TODO - implement when volume tracking added)
            boolean volumeOk = true; // Placeholder

            // Condition 5: Uptrend (short MA above long MA)
            boolean inUptrend = ma.isShortAboveLong();

            return macdBullish && priceAboveShortMA && rsiInRange && volumeOk && inUptrend;

        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Evaluates if exit conditions are met for selling a position.
     *
     * Exit Conditions (ANY can trigger):
     * 1. Price hits target (handled by portfolio manager)
     * 2. Price hits stop loss (handled by portfolio manager)
     * 3. MACD bearish crossover + RSI > 70 (overbought reversal)
     * 4. Price breaks below 50-day SMA with volume
     * 5. Holding period > 7 days with no progress
     *
     * @param stock Stock to evaluate
     * @return true if any exit condition is met
     */
    public boolean meetsExitConditions(Stock stock) {
        try {
            // Calculate indicators
            MACD.MACDResult macd = MACD.analyze(stock,
                    config.getMacdFast(), config.getMacdSlow(), config.getMacdSignal());
            RSI.RSIResult rsi = RSI.analyze(stock,
                    config.getRsiPeriod(), config.getRsiOversold(), config.getRsiOverbought());
            MovingAverage.MAResult ma = MovingAverage.analyze(stock,
                    config.getSmaShort(), config.getSmaLong());

            // Condition 3: Technical exit (MACD bearish + RSI overbought)
            boolean technicalExit = macd.isBearishCrossover() && rsi.isOverbought();

            // Condition 4: Breakdown below long MA
            boolean breakdown = !ma.isPriceAboveLongMA();

            return technicalExit || breakdown;

        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Result of entry/exit evaluation.
     */
    public static class EvaluationResult {
        private final boolean entrySignal;
        private final boolean exitSignal;
        private final int score;
        private final String reason;

        public EvaluationResult(boolean entrySignal, boolean exitSignal, int score, String reason) {
            this.entrySignal = entrySignal;
            this.exitSignal = exitSignal;
            this.score = score;
            this.reason = reason;
        }

        public boolean isEntrySignal() { return entrySignal; }
        public boolean isExitSignal() { return exitSignal; }
        public int getScore() { return score; }
        public String getReason() { return reason; }

        @Override
        public String toString() {
            return String.format("Evaluation[Entry=%s, Exit=%s, Score=%d, Reason=%s]",
                    entrySignal, exitSignal, score, reason);
        }
    }

    /**
     * Performs complete evaluation with scoring.
     *
     * @param stock Stock to evaluate
     * @return Evaluation result with score and reasoning
     */
    public EvaluationResult evaluate(Stock stock) {
        try {
            // Calculate all indicators
            MACD.MACDResult macd = MACD.analyze(stock,
                    config.getMacdFast(), config.getMacdSlow(), config.getMacdSignal());
            RSI.RSIResult rsi = RSI.analyze(stock,
                    config.getRsiPeriod(), config.getRsiOversold(), config.getRsiOverbought());
            MovingAverage.MAResult ma = MovingAverage.analyze(stock,
                    config.getSmaShort(), config.getSmaLong());
            BollingerBands.BBResult bb = BollingerBands.analyze(stock,
                    config.getBbPeriod(), config.getBbStdDev());

            // Calculate score (0-100)
            int score = calculateScore(macd, rsi, ma, bb);

            // Determine entry/exit signals
            boolean entry = meetsEntryConditions(stock);
            boolean exit = meetsExitConditions(stock);

            // Generate reason
            String reason = generateReason(macd, rsi, ma, bb, entry, exit);

            return new EvaluationResult(entry, exit, score, reason);

        } catch (Exception e) {
            return new EvaluationResult(false, false, 0, "Insufficient data: " + e.getMessage());
        }
    }

    /**
     * Calculates overall score based on all indicators.
     *
     * Score Breakdown (0-100):
     * - RSI: 20 points (optimal 45-55)
     * - MACD: 25 points (bullish crossover + positive histogram)
     * - MA: 25 points (golden cross, price position)
     * - Volume: 15 points (above average)
     * - BB: 15 points (position in bands)
     */
    private int calculateScore(MACD.MACDResult macd, RSI.RSIResult rsi,
                              MovingAverage.MAResult ma, BollingerBands.BBResult bb) {
        int totalScore = 0;

        // RSI Score (20 points) - optimal 45-55
        double rsiValue = rsi.getRSI();
        if (rsiValue >= 45 && rsiValue <= 55) {
            totalScore += 20; // Optimal momentum
        } else if (rsiValue >= 40 && rsiValue <= 60) {
            totalScore += 15; // Good momentum
        } else if (rsiValue >= 30 && rsiValue <= 70) {
            totalScore += 10; // Acceptable
        } else if (rsiValue < 30) {
            totalScore += 5; // Oversold (potential reversal)
        }
        // Overbought (>70) gets 0 points

        // MACD Score (25 points)
        if (macd.isBullishCrossover()) {
            totalScore += 25; // Strong bullish signal
        } else if (macd.isHistogramPositive() && macd.isHistogramGrowing()) {
            totalScore += 20; // Bullish momentum
        } else if (macd.isHistogramPositive()) {
            totalScore += 10; // Weakly bullish
        } else if (macd.isBearishCrossover()) {
            totalScore += 0; // Bearish signal
        } else {
            totalScore += 5; // Neutral
        }

        // Moving Average Score (25 points)
        int maScore = 0;
        if (ma.isGoldenCross()) {
            maScore += 10; // Golden cross just occurred
        }
        if (ma.isShortAboveLong()) {
            maScore += 8; // In uptrend
        }
        if (ma.isPriceAboveShortMA()) {
            maScore += 4; // Price above short MA
        }
        if (ma.isPriceAboveLongMA()) {
            maScore += 3; // Price above long MA
        }
        totalScore += maScore;

        // Volume Score (15 points) - TODO: implement volume tracking
        totalScore += 10; // Placeholder for now

        // Bollinger Bands Score (15 points)
        double percentB = bb.getPercentB();
        if (percentB >= 0.2 && percentB <= 0.4) {
            totalScore += 15; // In lower part, room to move up
        } else if (percentB >= 0.4 && percentB <= 0.6) {
            totalScore += 12; // In middle, neutral
        } else if (percentB < 0.2) {
            totalScore += 10; // Near lower band, potential bounce
        } else if (percentB > 0.8) {
            totalScore += 0; // Near upper band, potential reversal
        } else {
            totalScore += 5; // In upper half
        }

        return Math.min(totalScore, 100);
    }

    /**
     * Generates human-readable reason for the signal.
     */
    private String generateReason(MACD.MACDResult macd, RSI.RSIResult rsi,
                                  MovingAverage.MAResult ma, BollingerBands.BBResult bb,
                                  boolean entry, boolean exit) {
        StringBuilder reason = new StringBuilder();

        if (entry) {
            reason.append("BUY: ");
            if (macd.isBullishCrossover()) {
                reason.append("MACD bullish crossover, ");
            } else if (macd.isBullish()) {
                reason.append("MACD bullish, ");
            }
            if (ma.isGoldenCross()) {
                reason.append("Golden Cross, ");
            }
            if (rsi.getRSI() >= 40 && rsi.getRSI() <= 60) {
                reason.append("RSI building momentum, ");
            }
            reason.append("All entry conditions met");
        } else if (exit) {
            reason.append("SELL: ");
            if (macd.isBearishCrossover()) {
                reason.append("MACD bearish crossover, ");
            }
            if (rsi.isOverbought()) {
                reason.append("RSI overbought, ");
            }
            if (!ma.isPriceAboveLongMA()) {
                reason.append("Price below long MA, ");
            }
            reason.append("Exit conditions triggered");
        } else {
            reason.append("NEUTRAL: ");
            int bullish = 0;
            int bearish = 0;

            if (macd.isBullish()) bullish++;
            if (macd.isBearish()) bearish++;
            if (rsi.isBullish()) bullish++;
            if (rsi.isBearish()) bearish++;
            if (ma.isBullish()) bullish++;
            if (ma.isBearish()) bearish++;

            reason.append(String.format("Mixed signals (%d bullish, %d bearish)",
                    bullish, bearish));
        }

        return reason.toString();
    }

    /**
     * Quick check if stock has minimum liquidity and price requirements.
     */
    public boolean meetsBasicCriteria(Stock stock) {
        if (stock == null || !stock.hasHistoricalData()) {
            return false;
        }

        double currentPrice = stock.getCurrentPrice();
        double minPrice = config.getMinPrice();

        // Check minimum price
        if (currentPrice < minPrice) {
            return false;
        }

        // Check minimum data points (need enough for indicators)
        return stock.getHistoricalDataSize() >= config.getSmaLong() + 10;
    }
}
