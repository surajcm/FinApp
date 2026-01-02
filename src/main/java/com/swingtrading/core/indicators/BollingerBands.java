package com.swingtrading.core.indicators;

import com.swingtrading.core.models.OHLCV;
import com.swingtrading.core.models.Stock;

import java.util.ArrayList;
import java.util.List;

/**
 * Bollinger Bands indicator.
 *
 * Formula:
 * Middle Band = 20-day SMA
 * Upper Band = Middle Band + (2 × Standard Deviation)
 * Lower Band = Middle Band - (2 × Standard Deviation)
 *
 * Interpretation:
 * - Price near upper band: Potentially overbought
 * - Price near lower band: Potentially oversold
 * - Band squeeze: Low volatility, breakout expected
 * - Band expansion: High volatility
 */
public class BollingerBands {

    private static final int DEFAULT_PERIOD = 20;
    private static final double DEFAULT_STD_DEV = 2.0;

    /**
     * Calculates Bollinger Bands.
     *
     * @param prices List of closing prices
     * @param period Period for SMA (typically 20)
     * @param stdDevMultiplier Standard deviation multiplier (typically 2)
     * @return BBData containing upper, middle, and lower bands
     */
    public static BBData calculate(List<Double> prices, int period, double stdDevMultiplier) {
        if (prices == null || prices.isEmpty()) {
            throw new IllegalArgumentException("Prices cannot be null or empty");
        }
        if (period <= 0) {
            throw new IllegalArgumentException("Period must be positive");
        }
        if (stdDevMultiplier <= 0) {
            throw new IllegalArgumentException("Standard deviation multiplier must be positive");
        }
        if (prices.size() < period) {
            throw new IllegalArgumentException("Need at least " + period + " data points");
        }

        // Calculate middle band (SMA)
        List<Double> middleBand = MovingAverage.calculateSMA(prices, period);

        // Calculate upper and lower bands
        List<Double> upperBand = new ArrayList<>();
        List<Double> lowerBand = new ArrayList<>();

        for (int i = 0; i < prices.size(); i++) {
            if (i < period - 1) {
                upperBand.add(null);
                lowerBand.add(null);
            } else {
                // Calculate standard deviation for the period
                double sma = middleBand.get(i);
                double sumSquaredDiff = 0.0;

                for (int j = 0; j < period; j++) {
                    double diff = prices.get(i - j) - sma;
                    sumSquaredDiff += diff * diff;
                }

                double stdDev = Math.sqrt(sumSquaredDiff / period);
                double bandWidth = stdDev * stdDevMultiplier;

                upperBand.add(sma + bandWidth);
                lowerBand.add(sma - bandWidth);
            }
        }

        return new BBData(upperBand, middleBand, lowerBand, prices);
    }

    /**
     * Calculates Bollinger Bands for a stock using defaults (20, 2).
     */
    public static BBData calculate(Stock stock) {
        return calculate(stock, DEFAULT_PERIOD, DEFAULT_STD_DEV);
    }

    /**
     * Calculates Bollinger Bands for a stock with custom parameters.
     */
    public static BBData calculate(Stock stock, int period, double stdDevMultiplier) {
        List<Double> closePrices = stock.getHistoricalData().stream()
                .map(OHLCV::getClose)
                .toList();
        return calculate(closePrices, period, stdDevMultiplier);
    }

    /**
     * Data class holding Bollinger Bands values.
     */
    public static class BBData {
        private final List<Double> upperBand;
        private final List<Double> middleBand;
        private final List<Double> lowerBand;
        private final List<Double> prices;

        public BBData(List<Double> upperBand, List<Double> middleBand,
                     List<Double> lowerBand, List<Double> prices) {
            this.upperBand = upperBand;
            this.middleBand = middleBand;
            this.lowerBand = lowerBand;
            this.prices = prices;
        }

        public List<Double> getUpperBand() { return upperBand; }
        public List<Double> getMiddleBand() { return middleBand; }
        public List<Double> getLowerBand() { return lowerBand; }
        public List<Double> getPrices() { return prices; }

        public Double getLatestUpper() {
            return upperBand.isEmpty() ? null : upperBand.get(upperBand.size() - 1);
        }

        public Double getLatestMiddle() {
            return middleBand.isEmpty() ? null : middleBand.get(middleBand.size() - 1);
        }

        public Double getLatestLower() {
            return lowerBand.isEmpty() ? null : lowerBand.get(lowerBand.size() - 1);
        }

        public Double getLatestPrice() {
            return prices.isEmpty() ? null : prices.get(prices.size() - 1);
        }

        /**
         * Calculates bandwidth (upper - lower) as percentage of middle band.
         */
        public Double getLatestBandwidth() {
            Double upper = getLatestUpper();
            Double middle = getLatestMiddle();
            Double lower = getLatestLower();

            if (upper == null || middle == null || lower == null || middle == 0) {
                return null;
            }

            return ((upper - lower) / middle) * 100.0;
        }

        /**
         * Calculates %B indicator: position of price within the bands.
         * %B = (Price - Lower Band) / (Upper Band - Lower Band)
         * %B > 1: Price above upper band
         * %B < 0: Price below lower band
         * %B = 0.5: Price at middle band
         */
        public Double getLatestPercentB() {
            Double price = getLatestPrice();
            Double upper = getLatestUpper();
            Double lower = getLatestLower();

            if (price == null || upper == null || lower == null) {
                return null;
            }

            double bandRange = upper - lower;
            if (bandRange == 0) {
                return 0.5; // Price at middle when bands are collapsed
            }

            return (price - lower) / bandRange;
        }

        /**
         * Checks if there's a band squeeze (low volatility).
         */
        public boolean isSqueeze() {
            Double bandwidth = getLatestBandwidth();
            return bandwidth != null && bandwidth < 10.0; // Less than 10% bandwidth
        }

        /**
         * Checks if price is near upper band.
         */
        public boolean isPriceNearUpperBand() {
            Double percentB = getLatestPercentB();
            return percentB != null && percentB > 0.8;
        }

        /**
         * Checks if price is near lower band.
         */
        public boolean isPriceNearLowerBand() {
            Double percentB = getLatestPercentB();
            return percentB != null && percentB < 0.2;
        }

        /**
         * Checks if price broke above upper band.
         */
        public boolean isPriceAboveUpperBand() {
            Double price = getLatestPrice();
            Double upper = getLatestUpper();
            return price != null && upper != null && price > upper;
        }

        /**
         * Checks if price broke below lower band.
         */
        public boolean isPriceBelowLowerBand() {
            Double price = getLatestPrice();
            Double lower = getLatestLower();
            return price != null && lower != null && price < lower;
        }

        /**
         * Detects band bounce (price touching band and bouncing back).
         */
        public boolean hasLowerBandBounce() {
            if (prices.size() < 3 || lowerBand.size() < 3) {
                return false;
            }

            int lastIdx = prices.size() - 1;
            int prevIdx = lastIdx - 1;

            Double currentPrice = prices.get(lastIdx);
            Double previousPrice = prices.get(prevIdx);
            Double currentLower = lowerBand.get(lastIdx);
            Double previousLower = lowerBand.get(prevIdx);

            if (currentPrice == null || previousPrice == null ||
                currentLower == null || previousLower == null) {
                return false;
            }

            // Price was at/below lower band, now bouncing up
            return previousPrice <= previousLower && currentPrice > currentLower;
        }

        /**
         * Detects upper band rejection (price touching upper band and reversing).
         */
        public boolean hasUpperBandRejection() {
            if (prices.size() < 3 || upperBand.size() < 3) {
                return false;
            }

            int lastIdx = prices.size() - 1;
            int prevIdx = lastIdx - 1;

            Double currentPrice = prices.get(lastIdx);
            Double previousPrice = prices.get(prevIdx);
            Double currentUpper = upperBand.get(lastIdx);
            Double previousUpper = upperBand.get(prevIdx);

            if (currentPrice == null || previousPrice == null ||
                currentUpper == null || previousUpper == null) {
                return false;
            }

            // Price was at/above upper band, now reversing down
            return previousPrice >= previousUpper && currentPrice < currentUpper;
        }
    }

    /**
     * Result class for Bollinger Bands analysis.
     */
    public static class BBResult {
        private final double upperBand;
        private final double middleBand;
        private final double lowerBand;
        private final double currentPrice;
        private final double percentB;
        private final double bandwidth;
        private final boolean squeeze;
        private final boolean nearUpperBand;
        private final boolean nearLowerBand;
        private final boolean lowerBandBounce;
        private final boolean upperBandRejection;
        private final BBSignal signal;

        public enum BBSignal {
            STRONG_BUY,      // Lower band bounce
            BUY,             // Near lower band
            NEUTRAL,         // In middle of bands
            SELL,            // Near upper band
            STRONG_SELL      // Upper band rejection
        }

        public BBResult(double upperBand, double middleBand, double lowerBand,
                       double currentPrice, double percentB, double bandwidth,
                       boolean squeeze, boolean nearUpperBand, boolean nearLowerBand,
                       boolean lowerBandBounce, boolean upperBandRejection) {
            this.upperBand = upperBand;
            this.middleBand = middleBand;
            this.lowerBand = lowerBand;
            this.currentPrice = currentPrice;
            this.percentB = percentB;
            this.bandwidth = bandwidth;
            this.squeeze = squeeze;
            this.nearUpperBand = nearUpperBand;
            this.nearLowerBand = nearLowerBand;
            this.lowerBandBounce = lowerBandBounce;
            this.upperBandRejection = upperBandRejection;

            // Determine signal
            if (lowerBandBounce) {
                this.signal = BBSignal.STRONG_BUY;
            } else if (nearLowerBand || percentB < 0.3) {
                this.signal = BBSignal.BUY;
            } else if (upperBandRejection) {
                this.signal = BBSignal.STRONG_SELL;
            } else if (nearUpperBand || percentB > 0.7) {
                this.signal = BBSignal.SELL;
            } else {
                this.signal = BBSignal.NEUTRAL;
            }
        }

        public double getUpperBand() { return upperBand; }
        public double getMiddleBand() { return middleBand; }
        public double getLowerBand() { return lowerBand; }
        public double getCurrentPrice() { return currentPrice; }
        public double getPercentB() { return percentB; }
        public double getBandwidth() { return bandwidth; }
        public boolean isSqueeze() { return squeeze; }
        public boolean isNearUpperBand() { return nearUpperBand; }
        public boolean isNearLowerBand() { return nearLowerBand; }
        public boolean hasLowerBandBounce() { return lowerBandBounce; }
        public boolean hasUpperBandRejection() { return upperBandRejection; }
        public BBSignal getSignal() { return signal; }

        public boolean isBullish() {
            return signal == BBSignal.STRONG_BUY || signal == BBSignal.BUY;
        }

        public boolean isBearish() {
            return signal == BBSignal.STRONG_SELL || signal == BBSignal.SELL;
        }

        @Override
        public String toString() {
            return String.format("BB[Price=%.2f, Upper=%.2f, Middle=%.2f, Lower=%.2f, %%B=%.2f, BW=%.2f%%, %s%s]",
                    currentPrice, upperBand, middleBand, lowerBand, percentB, bandwidth,
                    signal, squeeze ? ", SQUEEZE" : "");
        }
    }

    /**
     * Analyzes Bollinger Bands for a stock.
     */
    public static BBResult analyze(Stock stock, int period, double stdDevMultiplier) {
        BBData data = calculate(stock, period, stdDevMultiplier);

        Double upper = data.getLatestUpper();
        Double middle = data.getLatestMiddle();
        Double lower = data.getLatestLower();
        Double price = data.getLatestPrice();
        Double percentB = data.getLatestPercentB();
        Double bandwidth = data.getLatestBandwidth();

        if (upper == null || middle == null || lower == null ||
            price == null || percentB == null || bandwidth == null) {
            throw new IllegalStateException("Insufficient data for Bollinger Bands calculation");
        }

        boolean squeeze = data.isSqueeze();
        boolean nearUpper = data.isPriceNearUpperBand();
        boolean nearLower = data.isPriceNearLowerBand();
        boolean lowerBounce = data.hasLowerBandBounce();
        boolean upperRejection = data.hasUpperBandRejection();

        return new BBResult(upper, middle, lower, price, percentB, bandwidth,
                squeeze, nearUpper, nearLower, lowerBounce, upperRejection);
    }

    /**
     * Analyzes Bollinger Bands for a stock with default parameters (20, 2).
     */
    public static BBResult analyze(Stock stock) {
        return analyze(stock, DEFAULT_PERIOD, DEFAULT_STD_DEV);
    }
}
