package com.swingtrading.core.indicators;

import com.swingtrading.core.models.OHLCV;
import com.swingtrading.core.models.Stock;

import java.util.ArrayList;
import java.util.List;

/**
 * MACD (Moving Average Convergence Divergence) indicator.
 *
 * Formula:
 * MACD Line = EMA(12) - EMA(26)
 * Signal Line = EMA(9) of MACD Line
 * Histogram = MACD Line - Signal Line
 *
 * Interpretation:
 * - Bullish Crossover: MACD crosses above signal line
 * - Bearish Crossover: MACD crosses below signal line
 * - Positive histogram: MACD above signal (bullish)
 * - Negative histogram: MACD below signal (bearish)
 */
public class MACD {

    private static final int DEFAULT_FAST_PERIOD = 12;
    private static final int DEFAULT_SLOW_PERIOD = 26;
    private static final int DEFAULT_SIGNAL_PERIOD = 9;

    /**
     * Calculates MACD indicator values.
     *
     * @param prices List of closing prices
     * @param fastPeriod Fast EMA period (typically 12)
     * @param slowPeriod Slow EMA period (typically 26)
     * @param signalPeriod Signal line EMA period (typically 9)
     * @return MACDData containing MACD line, signal line, and histogram
     */
    public static MACDData calculate(List<Double> prices, int fastPeriod, int slowPeriod, int signalPeriod) {
        if (prices == null || prices.isEmpty()) {
            throw new IllegalArgumentException("Prices cannot be null or empty");
        }
        if (fastPeriod <= 0 || slowPeriod <= 0 || signalPeriod <= 0) {
            throw new IllegalArgumentException("Periods must be positive");
        }
        if (fastPeriod >= slowPeriod) {
            throw new IllegalArgumentException("Fast period must be less than slow period");
        }
        if (prices.size() <= slowPeriod) {
            throw new IllegalArgumentException("Need at least " + (slowPeriod + 1) + " data points");
        }

        // Calculate fast and slow EMAs
        List<Double> fastEMA = MovingAverage.calculateEMA(prices, fastPeriod);
        List<Double> slowEMA = MovingAverage.calculateEMA(prices, slowPeriod);

        // Calculate MACD line (fast EMA - slow EMA)
        List<Double> macdLine = new ArrayList<>();
        for (int i = 0; i < prices.size(); i++) {
            Double fast = fastEMA.get(i);
            Double slow = slowEMA.get(i);

            if (fast == null || slow == null) {
                macdLine.add(null);
            } else {
                macdLine.add(fast - slow);
            }
        }

        // Calculate signal line (EMA of MACD line)
        List<Double> signalLine = calculateSignalLine(macdLine, signalPeriod);

        // Calculate histogram (MACD - Signal)
        List<Double> histogram = new ArrayList<>();
        for (int i = 0; i < macdLine.size(); i++) {
            Double macd = macdLine.get(i);
            Double signal = signalLine.get(i);

            if (macd == null || signal == null) {
                histogram.add(null);
            } else {
                histogram.add(macd - signal);
            }
        }

        return new MACDData(macdLine, signalLine, histogram);
    }

    /**
     * Calculates signal line (EMA of MACD values).
     */
    private static List<Double> calculateSignalLine(List<Double> macdValues, int period) {
        List<Double> signalLine = new ArrayList<>();

        // Find first non-null MACD value
        int startIndex = 0;
        for (int i = 0; i < macdValues.size(); i++) {
            if (macdValues.get(i) != null) {
                startIndex = i;
                break;
            }
        }

        // Extract non-null MACD values
        List<Double> validMACD = new ArrayList<>();
        for (int i = startIndex; i < macdValues.size(); i++) {
            if (macdValues.get(i) != null) {
                validMACD.add(macdValues.get(i));
            }
        }

        // Calculate EMA of valid MACD values
        if (validMACD.size() < period) {
            // Not enough data for signal line
            for (int i = 0; i < macdValues.size(); i++) {
                signalLine.add(null);
            }
            return signalLine;
        }

        List<Double> signalEMA = MovingAverage.calculateEMA(validMACD, period);

        // Pad with nulls at the beginning
        for (int i = 0; i < startIndex; i++) {
            signalLine.add(null);
        }

        // Add calculated signal values
        int nullCount = 0;
        for (Double value : signalEMA) {
            if (value == null) {
                nullCount++;
            }
        }

        for (int i = 0; i < nullCount; i++) {
            signalLine.add(null);
        }

        for (int i = nullCount; i < signalEMA.size(); i++) {
            signalLine.add(signalEMA.get(i));
        }

        return signalLine;
    }

    /**
     * Calculates MACD for a stock using default periods (12, 26, 9).
     */
    public static MACDData calculate(Stock stock) {
        return calculate(stock, DEFAULT_FAST_PERIOD, DEFAULT_SLOW_PERIOD, DEFAULT_SIGNAL_PERIOD);
    }

    /**
     * Calculates MACD for a stock with custom periods.
     */
    public static MACDData calculate(Stock stock, int fastPeriod, int slowPeriod, int signalPeriod) {
        List<Double> closePrices = stock.getHistoricalData().stream()
                .map(OHLCV::getClose)
                .toList();
        return calculate(closePrices, fastPeriod, slowPeriod, signalPeriod);
    }

    /**
     * Data class holding MACD, Signal, and Histogram values.
     */
    public static class MACDData {
        private final List<Double> macdLine;
        private final List<Double> signalLine;
        private final List<Double> histogram;

        public MACDData(List<Double> macdLine, List<Double> signalLine, List<Double> histogram) {
            this.macdLine = macdLine;
            this.signalLine = signalLine;
            this.histogram = histogram;
        }

        public List<Double> getMacdLine() { return macdLine; }
        public List<Double> getSignalLine() { return signalLine; }
        public List<Double> getHistogram() { return histogram; }

        public Double getLatestMACD() {
            return macdLine.isEmpty() ? null : macdLine.get(macdLine.size() - 1);
        }

        public Double getLatestSignal() {
            return signalLine.isEmpty() ? null : signalLine.get(signalLine.size() - 1);
        }

        public Double getLatestHistogram() {
            return histogram.isEmpty() ? null : histogram.get(histogram.size() - 1);
        }

        /**
         * Checks for bullish crossover (MACD crosses above signal).
         */
        public boolean hasBullishCrossover() {
            if (macdLine.size() < 2 || signalLine.size() < 2) {
                return false;
            }

            int lastIdx = macdLine.size() - 1;
            int prevIdx = lastIdx - 1;

            Double macdCurrent = macdLine.get(lastIdx);
            Double macdPrevious = macdLine.get(prevIdx);
            Double signalCurrent = signalLine.get(lastIdx);
            Double signalPrevious = signalLine.get(prevIdx);

            if (macdCurrent == null || macdPrevious == null ||
                signalCurrent == null || signalPrevious == null) {
                return false;
            }

            // Crossover: MACD was below signal, now MACD is above signal
            return macdPrevious <= signalPrevious && macdCurrent > signalCurrent;
        }

        /**
         * Checks for bearish crossover (MACD crosses below signal).
         */
        public boolean hasBearishCrossover() {
            if (macdLine.size() < 2 || signalLine.size() < 2) {
                return false;
            }

            int lastIdx = macdLine.size() - 1;
            int prevIdx = lastIdx - 1;

            Double macdCurrent = macdLine.get(lastIdx);
            Double macdPrevious = macdLine.get(prevIdx);
            Double signalCurrent = signalLine.get(lastIdx);
            Double signalPrevious = signalLine.get(prevIdx);

            if (macdCurrent == null || macdPrevious == null ||
                signalCurrent == null || signalPrevious == null) {
                return false;
            }

            // Crossover: MACD was above signal, now MACD is below signal
            return macdPrevious >= signalPrevious && macdCurrent < signalCurrent;
        }

        /**
         * Checks if histogram is positive (MACD above signal).
         */
        public boolean isHistogramPositive() {
            Double hist = getLatestHistogram();
            return hist != null && hist > 0;
        }

        /**
         * Checks if histogram is growing (becoming more positive or less negative).
         */
        public boolean isHistogramGrowing() {
            if (histogram.size() < 2) {
                return false;
            }

            Double current = histogram.get(histogram.size() - 1);
            Double previous = histogram.get(histogram.size() - 2);

            return current != null && previous != null && current > previous;
        }
    }

    /**
     * Result class for MACD analysis.
     */
    public static class MACDResult {
        private final double macd;
        private final double signal;
        private final double histogram;
        private final boolean bullishCrossover;
        private final boolean bearishCrossover;
        private final boolean histogramPositive;
        private final boolean histogramGrowing;
        private final MACDSignal macdSignal;

        public enum MACDSignal {
            STRONG_BUY,      // Bullish crossover
            BUY,             // MACD > Signal, histogram positive and growing
            NEUTRAL,         // MACD near signal
            SELL,            // MACD < Signal, histogram negative and declining
            STRONG_SELL      // Bearish crossover
        }

        public MACDResult(double macd, double signal, double histogram,
                         boolean bullishCrossover, boolean bearishCrossover,
                         boolean histogramPositive, boolean histogramGrowing) {
            this.macd = macd;
            this.signal = signal;
            this.histogram = histogram;
            this.bullishCrossover = bullishCrossover;
            this.bearishCrossover = bearishCrossover;
            this.histogramPositive = histogramPositive;
            this.histogramGrowing = histogramGrowing;

            // Determine signal
            if (bullishCrossover) {
                this.macdSignal = MACDSignal.STRONG_BUY;
            } else if (histogramPositive && histogramGrowing) {
                this.macdSignal = MACDSignal.BUY;
            } else if (bearishCrossover) {
                this.macdSignal = MACDSignal.STRONG_SELL;
            } else if (!histogramPositive && !histogramGrowing) {
                this.macdSignal = MACDSignal.SELL;
            } else {
                this.macdSignal = MACDSignal.NEUTRAL;
            }
        }

        public double getMacd() { return macd; }
        public double getSignal() { return signal; }
        public double getHistogram() { return histogram; }
        public boolean isBullishCrossover() { return bullishCrossover; }
        public boolean isBearishCrossover() { return bearishCrossover; }
        public boolean isHistogramPositive() { return histogramPositive; }
        public boolean isHistogramGrowing() { return histogramGrowing; }
        public MACDSignal getMacdSignal() { return macdSignal; }

        public boolean isBullish() {
            return macdSignal == MACDSignal.STRONG_BUY || macdSignal == MACDSignal.BUY;
        }

        public boolean isBearish() {
            return macdSignal == MACDSignal.STRONG_SELL || macdSignal == MACDSignal.SELL;
        }

        @Override
        public String toString() {
            return String.format("MACD[%.4f, Signal=%.4f, Hist=%.4f, %s]",
                    macd, signal, histogram, macdSignal);
        }
    }

    /**
     * Analyzes MACD for a stock.
     */
    public static MACDResult analyze(Stock stock, int fastPeriod, int slowPeriod, int signalPeriod) {
        MACDData data = calculate(stock, fastPeriod, slowPeriod, signalPeriod);

        Double macd = data.getLatestMACD();
        Double signal = data.getLatestSignal();
        Double histogram = data.getLatestHistogram();

        if (macd == null || signal == null || histogram == null) {
            throw new IllegalStateException("Insufficient data for MACD calculation");
        }

        boolean bullishCrossover = data.hasBullishCrossover();
        boolean bearishCrossover = data.hasBearishCrossover();
        boolean histogramPositive = data.isHistogramPositive();
        boolean histogramGrowing = data.isHistogramGrowing();

        return new MACDResult(macd, signal, histogram, bullishCrossover, bearishCrossover,
                histogramPositive, histogramGrowing);
    }

    /**
     * Analyzes MACD for a stock with default periods (12, 26, 9).
     */
    public static MACDResult analyze(Stock stock) {
        return analyze(stock, DEFAULT_FAST_PERIOD, DEFAULT_SLOW_PERIOD, DEFAULT_SIGNAL_PERIOD);
    }
}
