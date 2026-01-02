package com.swingtrading.core.models;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a stock with its symbol and historical price data.
 */
public class Stock {
    private final String symbol;
    private final String name;
    private final List<OHLCV> historicalData;

    public Stock(String symbol, String name) {
        if (symbol == null || symbol.trim().isEmpty()) {
            throw new IllegalArgumentException("Symbol cannot be null or empty");
        }
        this.symbol = symbol.trim().toUpperCase();
        this.name = name != null ? name.trim() : symbol;
        this.historicalData = new ArrayList<>();
    }

    public Stock(String symbol) {
        this(symbol, symbol);
    }

    public String getSymbol() {
        return symbol;
    }

    public String getName() {
        return name;
    }

    /**
     * Returns an unmodifiable view of the historical data.
     * Data is sorted by date (oldest first).
     */
    public List<OHLCV> getHistoricalData() {
        return Collections.unmodifiableList(historicalData);
    }

    /**
     * Adds historical data point. Maintains chronological order.
     */
    public void addHistoricalData(OHLCV data) {
        if (data == null) {
            throw new IllegalArgumentException("OHLCV data cannot be null");
        }
        historicalData.add(data);
        // Sort by date to maintain chronological order
        historicalData.sort((a, b) -> a.getDate().compareTo(b.getDate()));
    }

    /**
     * Sets all historical data at once. Sorts by date.
     */
    public void setHistoricalData(List<OHLCV> data) {
        if (data == null) {
            throw new IllegalArgumentException("Historical data cannot be null");
        }
        historicalData.clear();
        historicalData.addAll(data);
        historicalData.sort((a, b) -> a.getDate().compareTo(b.getDate()));
    }

    /**
     * Gets the most recent OHLCV data point (latest trading day).
     */
    public OHLCV getLatestData() {
        if (historicalData.isEmpty()) {
            return null;
        }
        return historicalData.get(historicalData.size() - 1);
    }

    /**
     * Gets the current price (close price of latest data).
     */
    public double getCurrentPrice() {
        OHLCV latest = getLatestData();
        return latest != null ? latest.getClose() : 0.0;
    }

    /**
     * Gets historical data for last N days.
     */
    public List<OHLCV> getLastNDays(int days) {
        if (days <= 0) {
            throw new IllegalArgumentException("Days must be positive");
        }
        int size = historicalData.size();
        if (size == 0) {
            return Collections.emptyList();
        }
        int fromIndex = Math.max(0, size - days);
        return new ArrayList<>(historicalData.subList(fromIndex, size));
    }

    /**
     * Calculates average volume over last N days.
     */
    public double getAverageVolume(int days) {
        List<OHLCV> recentData = getLastNDays(days);
        if (recentData.isEmpty()) {
            return 0.0;
        }
        return recentData.stream()
                .mapToLong(OHLCV::getVolume)
                .average()
                .orElse(0.0);
    }

    public int getHistoricalDataSize() {
        return historicalData.size();
    }

    public boolean hasHistoricalData() {
        return !historicalData.isEmpty();
    }

    @Override
    public String toString() {
        return String.format("Stock[%s - %s, %d data points, current: %.2f]",
                symbol, name, historicalData.size(), getCurrentPrice());
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Stock other = (Stock) obj;
        return symbol.equals(other.symbol);
    }

    @Override
    public int hashCode() {
        return symbol.hashCode();
    }
}
