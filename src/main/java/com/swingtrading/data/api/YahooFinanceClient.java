package com.swingtrading.data.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.swingtrading.core.models.OHLCV;
import com.swingtrading.core.models.Stock;
import com.swingtrading.util.DateUtils;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Yahoo Finance API client for fetching Indian stock market data.
 * Supports NSE stocks (SYMBOL.NS) and BSE stocks (SYMBOL.BO).
 */
public class YahooFinanceClient implements MarketDataAPI {
    private static final Logger logger = LoggerFactory.getLogger(YahooFinanceClient.class);

    private static final String BASE_URL = "https://query1.finance.yahoo.com";
    private static final String CHART_ENDPOINT = "/v8/finance/chart/";
    private static final String QUOTE_ENDPOINT = "/v7/finance/quote";

    private final OkHttpClient httpClient;

    public YahooFinanceClient() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build();
    }

    @Override
    public Stock fetchHistoricalData(String symbol, int days) throws Exception {
        if (symbol == null || symbol.trim().isEmpty()) {
            throw new IllegalArgumentException("Symbol cannot be null or empty");
        }
        if (days <= 0) {
            throw new IllegalArgumentException("Days must be positive");
        }

        LocalDate endDate = DateUtils.getCurrentDate();
        LocalDate startDate = endDate.minusDays(days + 20); // Add buffer for weekends/holidays

        return fetchHistoricalData(symbol, startDate, endDate);
    }

    @Override
    public Stock fetchHistoricalData(String symbol, LocalDate startDate, LocalDate endDate) throws Exception {
        if (symbol == null || symbol.trim().isEmpty()) {
            throw new IllegalArgumentException("Symbol cannot be null or empty");
        }
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Dates cannot be null");
        }
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date must be before end date");
        }

        symbol = symbol.trim().toUpperCase();
        logger.info("Fetching historical data for {} from {} to {}", symbol, startDate, endDate);

        // Convert dates to Unix timestamps
        long period1 = DateUtils.toUnixTimestamp(startDate);
        long period2 = DateUtils.toUnixTimestamp(endDate);

        // Build URL
        String url = String.format("%s%s%s?period1=%d&period2=%d&interval=1d&events=history",
                BASE_URL, CHART_ENDPOINT, symbol, period1, period2);

        // Make HTTP request
        Request request = new Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0")
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new Exception("HTTP request failed: " + response.code() + " - " + response.message());
            }

            String responseBody = response.body().string();

            // Parse JSON response
            Stock stock = parseHistoricalDataResponse(symbol, responseBody);

            logger.info("Successfully fetched {} data points for {}", stock.getHistoricalDataSize(), symbol);
            return stock;

        } catch (Exception e) {
            logger.error("Error fetching data for {}: {}", symbol, e.getMessage());
            throw new Exception("Failed to fetch data for " + symbol + ": " + e.getMessage(), e);
        }
    }

    @Override
    public double fetchCurrentPrice(String symbol) throws Exception {
        if (symbol == null || symbol.trim().isEmpty()) {
            throw new IllegalArgumentException("Symbol cannot be null or empty");
        }

        symbol = symbol.trim().toUpperCase();
        logger.info("Fetching current price for {}", symbol);

        String url = String.format("%s%s?symbols=%s", BASE_URL, QUOTE_ENDPOINT, symbol);

        Request request = new Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0")
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new Exception("HTTP request failed: " + response.code());
            }

            String responseBody = response.body().string();
            double price = parseCurrentPriceResponse(responseBody);

            logger.info("Current price for {}: {}", symbol, price);
            return price;

        } catch (Exception e) {
            logger.error("Error fetching current price for {}: {}", symbol, e.getMessage());
            throw new Exception("Failed to fetch current price for " + symbol + ": " + e.getMessage(), e);
        }
    }

    @Override
    public List<Stock> fetchCurrentPrices(List<String> symbols) throws Exception {
        if (symbols == null || symbols.isEmpty()) {
            throw new IllegalArgumentException("Symbols list cannot be null or empty");
        }

        List<Stock> stocks = new ArrayList<>();

        // Yahoo Finance supports multiple symbols in one request
        String symbolsStr = String.join(",", symbols);
        logger.info("Fetching current prices for {} stocks", symbols.size());

        String url = String.format("%s%s?symbols=%s", BASE_URL, QUOTE_ENDPOINT, symbolsStr);

        Request request = new Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0")
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new Exception("HTTP request failed: " + response.code());
            }

            String responseBody = response.body().string();
            stocks = parseMultiplePricesResponse(responseBody);

            logger.info("Successfully fetched prices for {} stocks", stocks.size());
            return stocks;

        } catch (Exception e) {
            logger.error("Error fetching multiple prices: {}", e.getMessage());
            throw new Exception("Failed to fetch multiple prices: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean isValidSymbol(String symbol) {
        try {
            fetchCurrentPrice(symbol);
            return true;
        } catch (Exception e) {
            logger.warn("Invalid symbol {}: {}", symbol, e.getMessage());
            return false;
        }
    }

    @Override
    public String getSourceName() {
        return "Yahoo Finance";
    }

    /**
     * Parses Yahoo Finance chart API response to extract OHLCV data.
     */
    private Stock parseHistoricalDataResponse(String symbol, String jsonResponse) throws Exception {
        try {
            JsonObject root = JsonParser.parseString(jsonResponse).getAsJsonObject();

            // Check for errors
            if (root.has("chart")) {
                JsonObject chart = root.getAsJsonObject("chart");
                if (chart.has("error") && !chart.get("error").isJsonNull()) {
                    JsonObject error = chart.getAsJsonObject("error");
                    String errorMsg = error.has("description") ? error.get("description").getAsString() : "Unknown error";
                    throw new Exception("Yahoo Finance error: " + errorMsg);
                }
            }

            // Navigate to result
            JsonObject chart = root.getAsJsonObject("chart");
            JsonArray results = chart.getAsJsonArray("result");

            if (results == null || results.size() == 0) {
                throw new Exception("No data available for symbol: " + symbol);
            }

            JsonElement resultElement = results.get(0);
            if (resultElement.isJsonNull()) {
                throw new Exception("Empty result for symbol: " + symbol);
            }

            JsonObject result = resultElement.getAsJsonObject();

            // Get timestamps
            JsonArray timestamps = result.getAsJsonArray("timestamp");

            // Get quote data (OHLCV)
            if (!result.has("indicators")) {
                throw new Exception("No indicators data in response");
            }

            JsonObject indicators = result.getAsJsonObject("indicators");
            if (!indicators.has("quote")) {
                throw new Exception("No quote data in indicators");
            }

            JsonArray quoteArray = indicators.getAsJsonArray("quote");
            if (quoteArray == null || quoteArray.size() == 0) {
                throw new Exception("Empty quote array");
            }

            JsonElement quoteElement = quoteArray.get(0);
            if (quoteElement.isJsonNull()) {
                throw new Exception("Null quote data");
            }

            JsonObject quote = quoteElement.getAsJsonObject();

            if (!quote.has("open") || !quote.has("high") || !quote.has("low") ||
                !quote.has("close") || !quote.has("volume")) {
                throw new Exception("Incomplete OHLCV data in quote");
            }

            JsonArray opens = quote.getAsJsonArray("open");
            JsonArray highs = quote.getAsJsonArray("high");
            JsonArray lows = quote.getAsJsonArray("low");
            JsonArray closes = quote.getAsJsonArray("close");
            JsonArray volumes = quote.getAsJsonArray("volume");

            // Get stock name (if available)
            String name = symbol;
            if (result.has("meta") && !result.get("meta").isJsonNull()) {
                JsonObject meta = result.getAsJsonObject("meta");
                if (meta.has("shortName") && !meta.get("shortName").isJsonNull()) {
                    name = meta.get("shortName").getAsString();
                }
            }

            // Create stock and populate data
            Stock stock = new Stock(symbol, name);

            for (int i = 0; i < timestamps.size(); i++) {
                // Skip null values
                if (isNullOrZero(opens.get(i)) || isNullOrZero(highs.get(i)) ||
                    isNullOrZero(lows.get(i)) || isNullOrZero(closes.get(i))) {
                    continue;
                }

                long timestamp = timestamps.get(i).getAsLong();
                LocalDate date = DateUtils.fromUnixTimestamp(timestamp);

                double open = opens.get(i).getAsDouble();
                double high = highs.get(i).getAsDouble();
                double low = lows.get(i).getAsDouble();
                double close = closes.get(i).getAsDouble();
                long volume = volumes.get(i).isJsonNull() ? 0L : volumes.get(i).getAsLong();

                OHLCV ohlcv = new OHLCV(date, open, high, low, close, volume);
                stock.addHistoricalData(ohlcv);
            }

            if (stock.getHistoricalDataSize() == 0) {
                throw new Exception("No valid data points found for " + symbol);
            }

            return stock;

        } catch (Exception e) {
            logger.error("Error parsing response for {}", symbol);
            if (jsonResponse != null && jsonResponse.length() < 5000) {
                logger.debug("Response: {}", jsonResponse);
            }
            throw new Exception("Error parsing historical data: " + e.getMessage(), e);
        }
    }

    /**
     * Parses current price from quote API response.
     */
    private double parseCurrentPriceResponse(String jsonResponse) throws Exception {
        try {
            JsonObject root = JsonParser.parseString(jsonResponse).getAsJsonObject();
            JsonObject quoteResponse = root.getAsJsonObject("quoteResponse");
            JsonArray results = quoteResponse.getAsJsonArray("result");

            if (results.size() == 0) {
                throw new Exception("No quote data available");
            }

            JsonObject quote = results.get(0).getAsJsonObject();

            // Try regularMarketPrice first, fallback to previousClose
            if (quote.has("regularMarketPrice")) {
                return quote.get("regularMarketPrice").getAsDouble();
            } else if (quote.has("previousClose")) {
                return quote.get("previousClose").getAsDouble();
            } else {
                throw new Exception("No price data available in response");
            }

        } catch (Exception e) {
            throw new Exception("Error parsing current price: " + e.getMessage(), e);
        }
    }

    /**
     * Parses multiple stock prices from quote API response.
     */
    private List<Stock> parseMultiplePricesResponse(String jsonResponse) throws Exception {
        try {
            List<Stock> stocks = new ArrayList<>();

            JsonObject root = JsonParser.parseString(jsonResponse).getAsJsonObject();
            JsonObject quoteResponse = root.getAsJsonObject("quoteResponse");
            JsonArray results = quoteResponse.getAsJsonArray("result");

            for (JsonElement element : results) {
                JsonObject quote = element.getAsJsonObject();

                String symbol = quote.get("symbol").getAsString();
                String name = quote.has("shortName") ? quote.get("shortName").getAsString() : symbol;

                Stock stock = new Stock(symbol, name);

                // Get current price
                double currentPrice = 0.0;
                if (quote.has("regularMarketPrice")) {
                    currentPrice = quote.get("regularMarketPrice").getAsDouble();
                } else if (quote.has("previousClose")) {
                    currentPrice = quote.get("previousClose").getAsDouble();
                }

                // Create a single OHLCV entry with current price
                if (currentPrice > 0) {
                    OHLCV ohlcv = new OHLCV(
                        DateUtils.getCurrentDate(),
                        currentPrice, currentPrice, currentPrice, currentPrice,
                        0L // Volume not available in quote response
                    );
                    stock.addHistoricalData(ohlcv);
                }

                stocks.add(stock);
            }

            return stocks;

        } catch (Exception e) {
            throw new Exception("Error parsing multiple prices: " + e.getMessage(), e);
        }
    }

    /**
     * Checks if a JSON element is null or zero.
     */
    private boolean isNullOrZero(JsonElement element) {
        return element == null || element.isJsonNull() ||
               (element.isJsonPrimitive() && element.getAsDouble() == 0.0);
    }

    /**
     * Closes the HTTP client and releases resources.
     */
    public void close() {
        httpClient.dispatcher().executorService().shutdown();
        httpClient.connectionPool().evictAll();
    }
}
