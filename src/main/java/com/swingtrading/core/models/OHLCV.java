package com.swingtrading.core.models;

import java.time.LocalDate;

/**
 * OHLCV (Open, High, Low, Close, Volume) data point for a stock.
 * Represents a single day's trading data.
 */
public class OHLCV {
    private final LocalDate date;
    private final double open;
    private final double high;
    private final double low;
    private final double close;
    private final long volume;

    public OHLCV(LocalDate date, double open, double high, double low, double close, long volume) {
        if (date == null) {
            throw new IllegalArgumentException("Date cannot be null");
        }
        if (open <= 0 || high <= 0 || low <= 0 || close <= 0) {
            throw new IllegalArgumentException("Prices must be positive");
        }
        if (high < low) {
            throw new IllegalArgumentException("High must be >= Low");
        }
        if (volume < 0) {
            throw new IllegalArgumentException("Volume cannot be negative");
        }

        this.date = date;
        this.open = open;
        this.high = high;
        this.low = low;
        this.close = close;
        this.volume = volume;
    }

    public LocalDate getDate() {
        return date;
    }

    public double getOpen() {
        return open;
    }

    public double getHigh() {
        return high;
    }

    public double getLow() {
        return low;
    }

    public double getClose() {
        return close;
    }

    public long getVolume() {
        return volume;
    }

    /**
     * Calculates the typical price for the day: (High + Low + Close) / 3
     */
    public double getTypicalPrice() {
        return (high + low + close) / 3.0;
    }

    /**
     * Calculates the trading range for the day: High - Low
     */
    public double getRange() {
        return high - low;
    }

    @Override
    public String toString() {
        return String.format("OHLCV[%s: O=%.2f H=%.2f L=%.2f C=%.2f V=%d]",
                date, open, high, low, close, volume);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        OHLCV other = (OHLCV) obj;
        return date.equals(other.date) &&
                Double.compare(open, other.open) == 0 &&
                Double.compare(high, other.high) == 0 &&
                Double.compare(low, other.low) == 0 &&
                Double.compare(close, other.close) == 0 &&
                volume == other.volume;
    }

    @Override
    public int hashCode() {
        int result = date.hashCode();
        result = 31 * result + Double.hashCode(open);
        result = 31 * result + Double.hashCode(high);
        result = 31 * result + Double.hashCode(low);
        result = 31 * result + Double.hashCode(close);
        result = 31 * result + Long.hashCode(volume);
        return result;
    }
}
