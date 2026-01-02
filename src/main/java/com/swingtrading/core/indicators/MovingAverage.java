package com.swingtrading.core.indicators;

import com.swingtrading.core.models.OHLCV;
import com.swingtrading.core.models.Stock;

import java.util.ArrayList;
import java.util.List;

/**
 * Moving Average indicator calculations.
 * Supports Simple Moving Average (SMA) and Exponential Moving Average (EMA).
 */
public class MovingAverage {

    /**
     * Calculates Simple Moving Average (SMA).
     * SMA = Sum of prices over period / period
     *
     * @param prices List of prices
     * @param period Period for SMA calculation
     * @return List of SMA values (null for insufficient data points)
     */
    public static List<Double> calculateSMA(List<Double> prices, int period) {
        if (prices == null || prices.isEmpty()) {
            throw new IllegalArgumentException("Prices cannot be null or empty");
        }
        if (period <= 0) {
            throw new IllegalArgumentException("Period must be positive");
        }
        if (period > prices.size()) {
            throw new IllegalArgumentException("Period cannot be greater than data size");
        }

        List<Double> sma = new ArrayList<>();

        for (int i = 0; i < prices.size(); i++) {
            if (i < period - 1) {
                sma.add(null); // Not enough data points yet
            } else {
                double sum = 0.0;
                for (int j = 0; j < period; j++) {
                    sum += prices.get(i - j);
                }
                sma.add(sum / period);
            }
        }

        return sma;
    }

    /**
     * Calculates Simple Moving Average from Stock data using close prices.
     */
    public static List<Double> calculateSMA(Stock stock, int period) {
        List<Double> closePrices = stock.getHistoricalData().stream()
                .map(OHLCV::getClose)
                .toList();
        return calculateSMA(closePrices, period);
    }

    /**
     * Calculates Exponential Moving Average (EMA).
     * EMA = (Price - Previous EMA) × Multiplier + Previous EMA
     * Multiplier = 2 / (period + 1)
     *
     * @param prices List of prices
     * @param period Period for EMA calculation
     * @return List of EMA values (null for insufficient data points)
     */
    public static List<Double> calculateEMA(List<Double> prices, int period) {
        if (prices == null || prices.isEmpty()) {
            throw new IllegalArgumentException("Prices cannot be null or empty");
        }
        if (period <= 0) {
            throw new IllegalArgumentException("Period must be positive");
        }
        if (period > prices.size()) {
            throw new IllegalArgumentException("Period cannot be greater than data size");
        }

        List<Double> ema = new ArrayList<>();
        double multiplier = 2.0 / (period + 1);

        // First EMA value is SMA of first 'period' prices
        double sum = 0.0;
        for (int i = 0; i < period; i++) {
            ema.add(null);
            sum += prices.get(i);
        }

        double previousEMA = sum / period;
        ema.set(period - 1, previousEMA);

        // Calculate EMA for remaining prices
        for (int i = period; i < prices.size(); i++) {
            double currentEMA = (prices.get(i) - previousEMA) * multiplier + previousEMA;
            ema.add(currentEMA);
            previousEMA = currentEMA;
        }

        return ema;
    }

    /**
     * Calculates Exponential Moving Average from Stock data using close prices.
     */
    public static List<Double> calculateEMA(Stock stock, int period) {
        List<Double> closePrices = stock.getHistoricalData().stream()
                .map(OHLCV::getClose)
                .toList();
        return calculateEMA(closePrices, period);
    }

    /**
     * Gets the latest SMA value.
     */
    public static Double getLatestSMA(List<Double> prices, int period) {
        List<Double> sma = calculateSMA(prices, period);
        return sma.isEmpty() ? null : sma.get(sma.size() - 1);
    }

    /**
     * Gets the latest EMA value.
     */
    public static Double getLatestEMA(List<Double> prices, int period) {
        List<Double> ema = calculateEMA(prices, period);
        return ema.isEmpty() ? null : ema.get(ema.size() - 1);
    }

    /**
     * Checks if there's a golden cross (short MA crosses above long MA).
     * Golden cross is bullish signal.
     *
     * @param shortMA Short period moving average values
     * @param longMA Long period moving average values
     * @return true if golden cross occurred in last data point
     */
    public static boolean isGoldenCross(List<Double> shortMA, List<Double> longMA) {
        if (shortMA == null || longMA == null || shortMA.size() < 2 || longMA.size() < 2) {
            return false;
        }

        int lastIdx = shortMA.size() - 1;
        int prevIdx = lastIdx - 1;

        Double shortCurrent = shortMA.get(lastIdx);
        Double shortPrevious = shortMA.get(prevIdx);
        Double longCurrent = longMA.get(lastIdx);
        Double longPrevious = longMA.get(prevIdx);

        if (shortCurrent == null || shortPrevious == null ||
            longCurrent == null || longPrevious == null) {
            return false;
        }

        // Golden cross: short was below long, now short is above long
        return shortPrevious <= longPrevious && shortCurrent > longCurrent;
    }

    /**
     * Checks if there's a death cross (short MA crosses below long MA).
     * Death cross is bearish signal.
     */
    public static boolean isDeathCross(List<Double> shortMA, List<Double> longMA) {
        if (shortMA == null || longMA == null || shortMA.size() < 2 || longMA.size() < 2) {
            return false;
        }

        int lastIdx = shortMA.size() - 1;
        int prevIdx = lastIdx - 1;

        Double shortCurrent = shortMA.get(lastIdx);
        Double shortPrevious = shortMA.get(prevIdx);
        Double longCurrent = longMA.get(lastIdx);
        Double longPrevious = longMA.get(prevIdx);

        if (shortCurrent == null || shortPrevious == null ||
            longCurrent == null || longPrevious == null) {
            return false;
        }

        // Death cross: short was above long, now short is below long
        return shortPrevious >= longPrevious && shortCurrent < longCurrent;
    }

    /**
     * Result class for moving average analysis.
     */
    public static class MAResult {
        private final double shortMA;
        private final double longMA;
        private final double currentPrice;
        private final boolean goldenCross;
        private final boolean deathCross;
        private final boolean priceAboveShortMA;
        private final boolean priceAboveLongMA;
        private final boolean shortAboveLong;

        public MAResult(double shortMA, double longMA, double currentPrice,
                       boolean goldenCross, boolean deathCross) {
            this.shortMA = shortMA;
            this.longMA = longMA;
            this.currentPrice = currentPrice;
            this.goldenCross = goldenCross;
            this.deathCross = deathCross;
            this.priceAboveShortMA = currentPrice > shortMA;
            this.priceAboveLongMA = currentPrice > longMA;
            this.shortAboveLong = shortMA > longMA;
        }

        public double getShortMA() { return shortMA; }
        public double getLongMA() { return longMA; }
        public double getCurrentPrice() { return currentPrice; }
        public boolean isGoldenCross() { return goldenCross; }
        public boolean isDeathCross() { return deathCross; }
        public boolean isPriceAboveShortMA() { return priceAboveShortMA; }
        public boolean isPriceAboveLongMA() { return priceAboveLongMA; }
        public boolean isShortAboveLong() { return shortAboveLong; }
        public boolean isBullish() { return shortAboveLong && priceAboveShortMA; }
        public boolean isBearish() { return !shortAboveLong && !priceAboveShortMA; }

        @Override
        public String toString() {
            return String.format("MA[Short=%.2f, Long=%.2f, Price=%.2f, %s]",
                    shortMA, longMA, currentPrice,
                    isBullish() ? "BULLISH" : (isBearish() ? "BEARISH" : "NEUTRAL"));
        }
    }

    /**
     * Analyzes moving averages for a stock.
     */
    public static MAResult analyze(Stock stock, int shortPeriod, int longPeriod) {
        List<Double> shortMA = calculateSMA(stock, shortPeriod);
        List<Double> longMA = calculateSMA(stock, longPeriod);

        Double shortValue = shortMA.get(shortMA.size() - 1);
        Double longValue = longMA.get(longMA.size() - 1);

        if (shortValue == null || longValue == null) {
            throw new IllegalStateException("Insufficient data for MA calculation");
        }

        boolean goldenCross = isGoldenCross(shortMA, longMA);
        boolean deathCross = isDeathCross(shortMA, longMA);

        return new MAResult(shortValue, longValue, stock.getCurrentPrice(),
                goldenCross, deathCross);
    }
}
