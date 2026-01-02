package com.swingtrading.data.api;

import com.swingtrading.core.models.Stock;
import java.time.LocalDate;
import java.util.List;

/**
 * Interface for fetching stock market data from various sources.
 * Implementations should handle data fetching, parsing, and error handling.
 */
public interface MarketDataAPI {

    /**
     * Fetches historical OHLCV data for a stock.
     *
     * @param symbol Stock symbol (e.g., "RELIANCE.NS" for NSE)
     * @param days Number of days of historical data to fetch
     * @return Stock object populated with historical data
     * @throws Exception if data fetching fails
     */
    Stock fetchHistoricalData(String symbol, int days) throws Exception;

    /**
     * Fetches historical data between specific dates.
     *
     * @param symbol Stock symbol
     * @param startDate Start date (inclusive)
     * @param endDate End date (inclusive)
     * @return Stock object with historical data
     * @throws Exception if data fetching fails
     */
    Stock fetchHistoricalData(String symbol, LocalDate startDate, LocalDate endDate) throws Exception;

    /**
     * Fetches current quote/price for a stock.
     *
     * @param symbol Stock symbol
     * @return Current price
     * @throws Exception if data fetching fails
     */
    double fetchCurrentPrice(String symbol) throws Exception;

    /**
     * Fetches current prices for multiple stocks.
     *
     * @param symbols List of stock symbols
     * @return List of stocks with current prices
     * @throws Exception if data fetching fails
     */
    List<Stock> fetchCurrentPrices(List<String> symbols) throws Exception;

    /**
     * Validates if a symbol is valid and data is available.
     *
     * @param symbol Stock symbol to validate
     * @return true if symbol is valid and data available
     */
    boolean isValidSymbol(String symbol);

    /**
     * Gets the name of the data source.
     *
     * @return Data source name (e.g., "Yahoo Finance")
     */
    String getSourceName();
}
