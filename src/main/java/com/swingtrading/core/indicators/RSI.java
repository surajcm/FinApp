package com.swingtrading.core.indicators;

import com.swingtrading.core.models.OHLCV;
import com.swingtrading.core.models.Stock;

import java.util.ArrayList;
import java.util.List;

/**
 * Relative Strength Index (RSI) indicator.
 * RSI measures the magnitude of recent price changes to evaluate overbought or oversold conditions.
 *
 * Formula:
 * RS = Average Gain / Average Loss
 * RSI = 100 - (100 / (1 + RS))
 *
 * Interpretation:
 * - RSI > 70: Overbought (potential sell)
 * - RSI < 30: Oversold (potential buy)
 * - RSI 40-60: Neutral, building momentum
 */
public class RSI {

    private static final int DEFAULT_PERIOD = 14;

    /**
     * Calculates RSI values for a list of prices.
     *
     * @param prices List of closing prices
     * @param period RSI period (typically 14)
     * @return List of RSI values (null for insufficient data points)
     */
    public static List<Double> calculate(List<Double> prices, int period) {
        if (prices == null || prices.isEmpty()) {
            throw new IllegalArgumentException("Prices cannot be null or empty");
        }
        if (period <= 0) {
            throw new IllegalArgumentException("Period must be positive");
        }
        if (prices.size() <= period) {
            throw new IllegalArgumentException("Need at least " + (period + 1) + " data points");
        }

        List<Double> rsiValues = new ArrayList<>();

        // Calculate price changes (gains and losses)
        List<Double> gains = new ArrayList<>();
        List<Double> losses = new ArrayList<>();

        for (int i = 1; i < prices.size(); i++) {
            double change = prices.get(i) - prices.get(i - 1);
            gains.add(change > 0 ? change : 0.0);
            losses.add(change < 0 ? Math.abs(change) : 0.0);
        }

        // First period uses simple average
        double avgGain = 0.0;
        double avgLoss = 0.0;

        for (int i = 0; i < period; i++) {
            rsiValues.add(null); // Not enough data yet
            avgGain += gains.get(i);
            avgLoss += losses.get(i);
        }

        avgGain /= period;
        avgLoss /= period;

        // Calculate first RSI value
        double rs = avgLoss == 0 ? 100 : avgGain / avgLoss;
        double rsi = 100.0 - (100.0 / (1.0 + rs));
        rsiValues.add(rsi);

        // Calculate subsequent RSI values using smoothed averages
        for (int i = period; i < gains.size(); i++) {
            avgGain = ((avgGain * (period - 1)) + gains.get(i)) / period;
            avgLoss = ((avgLoss * (period - 1)) + losses.get(i)) / period;

            rs = avgLoss == 0 ? 100 : avgGain / avgLoss;
            rsi = 100.0 - (100.0 / (1.0 + rs));
            rsiValues.add(rsi);
        }

        return rsiValues;
    }

    /**
     * Calculates RSI for a stock using default period (14).
     */
    public static List<Double> calculate(Stock stock) {
        return calculate(stock, DEFAULT_PERIOD);
    }

    /**
     * Calculates RSI for a stock with custom period.
     */
    public static List<Double> calculate(Stock stock, int period) {
        List<Double> closePrices = stock.getHistoricalData().stream()
                .map(OHLCV::getClose)
                .toList();
        return calculate(closePrices, period);
    }

    /**
     * Gets the latest RSI value.
     */
    public static Double getLatest(List<Double> rsiValues) {
        if (rsiValues == null || rsiValues.isEmpty()) {
            return null;
        }
        return rsiValues.get(rsiValues.size() - 1);
    }

    /**
     * Gets the latest RSI value for a stock.
     */
    public static Double getLatest(Stock stock, int period) {
        List<Double> rsiValues = calculate(stock, period);
        return getLatest(rsiValues);
    }

    /**
     * Checks if RSI indicates oversold condition (RSI < threshold).
     */
    public static boolean isOversold(double rsi, double threshold) {
        return rsi < threshold;
    }

    /**
     * Checks if RSI indicates overbought condition (RSI > threshold).
     */
    public static boolean isOverbought(double rsi, double threshold) {
        return rsi > threshold;
    }

    /**
     * Checks if RSI is in neutral/momentum building zone.
     */
    public static boolean isNeutral(double rsi, double oversoldThreshold, double overboughtThreshold) {
        return rsi >= oversoldThreshold && rsi <= overboughtThreshold;
    }

    /**
     * Result class for RSI analysis.
     */
    public static class RSIResult {
        private final double rsi;
        private final double oversoldThreshold;
        private final double overboughtThreshold;
        private final boolean oversold;
        private final boolean overbought;
        private final boolean neutral;
        private final RSISignal signal;

        public enum RSISignal {
            STRONG_BUY,    // Oversold, bouncing up
            BUY,           // Below 50, building momentum
            NEUTRAL,       // Between 40-60
            SELL,          // Above 60, approaching overbought
            STRONG_SELL    // Overbought
        }

        public RSIResult(double rsi, double oversoldThreshold, double overboughtThreshold) {
            this.rsi = rsi;
            this.oversoldThreshold = oversoldThreshold;
            this.overboughtThreshold = overboughtThreshold;
            this.oversold = rsi < oversoldThreshold;
            this.overbought = rsi > overboughtThreshold;
            this.neutral = !oversold && !overbought;

            // Determine signal
            if (rsi < oversoldThreshold) {
                this.signal = RSISignal.STRONG_BUY;
            } else if (rsi < 40) {
                this.signal = RSISignal.BUY;
            } else if (rsi <= 60) {
                this.signal = RSISignal.NEUTRAL;
            } else if (rsi <= overboughtThreshold) {
                this.signal = RSISignal.SELL;
            } else {
                this.signal = RSISignal.STRONG_SELL;
            }
        }

        public double getRSI() { return rsi; }
        public boolean isOversold() { return oversold; }
        public boolean isOverbought() { return overbought; }
        public boolean isNeutral() { return neutral; }
        public RSISignal getSignal() { return signal; }
        public double getOversoldThreshold() { return oversoldThreshold; }
        public double getOverboughtThreshold() { return overboughtThreshold; }

        public boolean isBullish() {
            return signal == RSISignal.STRONG_BUY || signal == RSISignal.BUY;
        }

        public boolean isBearish() {
            return signal == RSISignal.STRONG_SELL || signal == RSISignal.SELL;
        }

        @Override
        public String toString() {
            return String.format("RSI[%.2f, %s, %s]",
                    rsi,
                    signal,
                    oversold ? "OVERSOLD" : (overbought ? "OVERBOUGHT" : "NEUTRAL"));
        }
    }

    /**
     * Analyzes RSI for a stock with default thresholds (30/70).
     */
    public static RSIResult analyze(Stock stock, int period) {
        return analyze(stock, period, 30.0, 70.0);
    }

    /**
     * Analyzes RSI for a stock with custom thresholds.
     */
    public static RSIResult analyze(Stock stock, int period, double oversoldThreshold, double overboughtThreshold) {
        Double rsi = getLatest(stock, period);
        if (rsi == null) {
            throw new IllegalStateException("Insufficient data for RSI calculation");
        }
        return new RSIResult(rsi, oversoldThreshold, overboughtThreshold);
    }

    /**
     * Detects RSI divergence (price vs RSI trend difference).
     * Bullish divergence: Price makes lower low, RSI makes higher low.
     * Bearish divergence: Price makes higher high, RSI makes lower high.
     */
    public static boolean hasBullishDivergence(List<Double> prices, List<Double> rsiValues, int lookback) {
        if (prices == null || rsiValues == null || prices.size() < lookback || rsiValues.size() < lookback) {
            return false;
        }

        int size = prices.size();

        // Compare recent low with previous low
        double recentPrice = prices.get(size - 1);
        double previousPrice = prices.get(size - lookback);
        double recentRSI = rsiValues.get(size - 1);
        double previousRSI = rsiValues.get(size - lookback);

        // Bullish divergence: price lower but RSI higher
        return recentPrice < previousPrice && recentRSI > previousRSI;
    }

    /**
     * Detects bearish RSI divergence.
     */
    public static boolean hasBearishDivergence(List<Double> prices, List<Double> rsiValues, int lookback) {
        if (prices == null || rsiValues == null || prices.size() < lookback || rsiValues.size() < lookback) {
            return false;
        }

        int size = prices.size();

        // Compare recent high with previous high
        double recentPrice = prices.get(size - 1);
        double previousPrice = prices.get(size - lookback);
        double recentRSI = rsiValues.get(size - 1);
        double previousRSI = rsiValues.get(size - lookback);

        // Bearish divergence: price higher but RSI lower
        return recentPrice > previousPrice && recentRSI < previousRSI;
    }
}
