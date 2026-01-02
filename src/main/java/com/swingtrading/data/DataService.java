package com.swingtrading.data;

import com.swingtrading.core.models.Stock;
import com.swingtrading.data.api.MarketDataAPI;
import com.swingtrading.data.api.YahooFinanceClient;
import com.swingtrading.data.cache.DataCache;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service layer for fetching stock market data.
 * Integrates API client with caching for optimal performance.
 */
public class DataService {
    private static final Logger logger = LoggerFactory.getLogger(DataService.class);

    private final MarketDataAPI api;
    private final DataCache cache;

    public DataService() {
        this.api = new YahooFinanceClient();
        this.cache = new DataCache();
    }

    public DataService(MarketDataAPI api, DataCache cache) {
        this.api = api;
        this.cache = cache;
    }

    /**
     * Fetches historical data for a stock, using cache when available.
     *
     * @param symbol Stock symbol (e.g., "RELIANCE.NS")
     * @param days Number of days of historical data
     * @param forceRefresh If true, bypass cache and fetch fresh data
     * @return Stock with historical data
     * @throws Exception if data fetching fails
     */
    public Stock getHistoricalData(String symbol, int days, boolean forceRefresh) throws Exception {
        if (symbol == null || symbol.trim().isEmpty()) {
            throw new IllegalArgumentException("Symbol cannot be null or empty");
        }

        symbol = symbol.trim().toUpperCase();

        // Try cache first (unless force refresh)
        if (!forceRefresh) {
            Stock cachedStock = cache.get(symbol);
            if (cachedStock != null && cachedStock.getHistoricalDataSize() >= days) {
                logger.info("Using cached data for {}", symbol);
                return cachedStock;
            }
        }

        // Fetch from API
        logger.info("Fetching fresh data for {} from API", symbol);
        Stock stock = api.fetchHistoricalData(symbol, days);

        // Cache the result
        cache.put(stock);

        return stock;
    }

    /**
     * Fetches historical data using cache when available.
     */
    public Stock getHistoricalData(String symbol, int days) throws Exception {
        return getHistoricalData(symbol, days, false);
    }

    /**
     * Fetches historical data between specific dates.
     */
    public Stock getHistoricalData(String symbol, LocalDate startDate, LocalDate endDate) throws Exception {
        if (symbol == null || symbol.trim().isEmpty()) {
            throw new IllegalArgumentException("Symbol cannot be null or empty");
        }

        symbol = symbol.trim().toUpperCase();

        // For date range queries, always fetch fresh data
        logger.info("Fetching data for {} from {} to {}", symbol, startDate, endDate);
        Stock stock = api.fetchHistoricalData(symbol, startDate, endDate);

        // Cache the result
        cache.put(stock);

        return stock;
    }

    /**
     * Fetches current price for a stock.
     */
    public double getCurrentPrice(String symbol) throws Exception {
        if (symbol == null || symbol.trim().isEmpty()) {
            throw new IllegalArgumentException("Symbol cannot be null or empty");
        }

        symbol = symbol.trim().toUpperCase();
        return api.fetchCurrentPrice(symbol);
    }

    /**
     * Fetches current prices for multiple stocks.
     */
    public Map<String, Double> getCurrentPrices(List<String> symbols) throws Exception {
        if (symbols == null || symbols.isEmpty()) {
            throw new IllegalArgumentException("Symbols list cannot be null or empty");
        }

        Map<String, Double> prices = new HashMap<>();

        try {
            List<Stock> stocks = api.fetchCurrentPrices(symbols);
            for (Stock stock : stocks) {
                if (stock.hasHistoricalData()) {
                    prices.put(stock.getSymbol(), stock.getCurrentPrice());
                }
            }
        } catch (Exception e) {
            logger.error("Error fetching multiple prices: {}", e.getMessage());
            // Fallback to individual requests
            logger.info("Falling back to individual price requests");
            for (String symbol : symbols) {
                try {
                    double price = getCurrentPrice(symbol);
                    prices.put(symbol.toUpperCase(), price);
                } catch (Exception ex) {
                    logger.error("Error fetching price for {}: {}", symbol, ex.getMessage());
                }
            }
        }

        return prices;
    }

    /**
     * Fetches data for multiple stocks.
     */
    public List<Stock> getMultipleStocks(List<String> symbols, int days) {
        List<Stock> stocks = new ArrayList<>();

        for (String symbol : symbols) {
            try {
                Stock stock = getHistoricalData(symbol, days);
                stocks.add(stock);
                logger.info("Successfully fetched data for {}", symbol);
            } catch (Exception e) {
                logger.error("Failed to fetch data for {}: {}", symbol, e.getMessage());
            }
        }

        return stocks;
    }

    /**
     * Validates if a symbol is valid and data is available.
     */
    public boolean isValidSymbol(String symbol) {
        return api.isValidSymbol(symbol);
    }

    /**
     * Clears cache for a specific symbol.
     */
    public void clearCache(String symbol) {
        cache.clear(symbol);
    }

    /**
     * Clears all cached data.
     */
    public void clearAllCache() {
        cache.clearAll();
    }

    /**
     * Gets cache statistics.
     */
    public DataCache.CacheStats getCacheStats() {
        return cache.getStats();
    }

    /**
     * Gets the name of the data source.
     */
    public String getDataSourceName() {
        return api.getSourceName();
    }

    /**
     * Closes resources and cleans up.
     */
    public void close() {
        if (api instanceof YahooFinanceClient) {
            ((YahooFinanceClient) api).close();
        }
    }
}
