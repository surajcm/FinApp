package com.swingtrading.data.cache;

import com.swingtrading.core.models.OHLCV;
import com.swingtrading.core.models.Stock;
import com.swingtrading.util.ConfigManager;
import com.swingtrading.util.DateUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * File-based cache for stock market data.
 * Caches historical data to minimize API calls and improve performance.
 */
public class DataCache {
    private static final Logger logger = LoggerFactory.getLogger(DataCache.class);

    private static final String CACHE_DIR = "data/cache/stock_data";
    private static final String CACHE_FILE_EXTENSION = ".csv";
    private static final String CACHE_INFO_SUFFIX = "_info.txt";

    private final int cacheExpiryHours;

    public DataCache() {
        ConfigManager config = ConfigManager.getInstance();
        this.cacheExpiryHours = config.getCacheExpiryHours();
        initializeCacheDirectory();
    }

    /**
     * Creates cache directory if it doesn't exist.
     */
    private void initializeCacheDirectory() {
        try {
            Path cachePath = Paths.get(CACHE_DIR);
            if (!Files.exists(cachePath)) {
                Files.createDirectories(cachePath);
                logger.info("Created cache directory: {}", CACHE_DIR);
            }
        } catch (IOException e) {
            logger.error("Error creating cache directory: {}", e.getMessage());
        }
    }

    /**
     * Gets cached stock data if available and fresh.
     *
     * @param symbol Stock symbol
     * @return Cached stock or null if not available/expired
     */
    public Stock get(String symbol) {
        if (symbol == null || symbol.trim().isEmpty()) {
            return null;
        }

        symbol = symbol.trim().toUpperCase();
        String cacheFile = getCacheFilePath(symbol);
        String infoFile = getCacheInfoPath(symbol);

        // Check if cache files exist
        if (!Files.exists(Paths.get(cacheFile)) || !Files.exists(Paths.get(infoFile))) {
            logger.debug("Cache miss for {}: files not found", symbol);
            return null;
        }

        // Check if cache is still fresh
        if (!isCacheFresh(symbol)) {
            logger.debug("Cache expired for {}", symbol);
            return null;
        }

        // Load from cache
        try {
            Stock stock = loadFromCache(symbol, cacheFile, infoFile);
            logger.info("Cache hit for {}: loaded {} data points", symbol, stock.getHistoricalDataSize());
            return stock;
        } catch (Exception e) {
            logger.error("Error loading cache for {}: {}", symbol, e.getMessage());
            return null;
        }
    }

    /**
     * Saves stock data to cache.
     *
     * @param stock Stock with historical data to cache
     */
    public void put(Stock stock) {
        if (stock == null || !stock.hasHistoricalData()) {
            return;
        }

        String symbol = stock.getSymbol();
        String cacheFile = getCacheFilePath(symbol);
        String infoFile = getCacheInfoPath(symbol);

        try {
            // Save data to CSV
            saveToCache(stock, cacheFile);

            // Save cache metadata
            saveCacheInfo(stock, infoFile);

            logger.info("Cached {} data points for {}", stock.getHistoricalDataSize(), symbol);

        } catch (Exception e) {
            logger.error("Error caching data for {}: {}", symbol, e.getMessage());
        }
    }

    /**
     * Checks if cached data for a symbol is still fresh.
     */
    public boolean isCacheFresh(String symbol) {
        String infoFile = getCacheInfoPath(symbol);

        try {
            if (!Files.exists(Paths.get(infoFile))) {
                return false;
            }

            // Read cache timestamp
            try (BufferedReader reader = new BufferedReader(new FileReader(infoFile))) {
                String timestampLine = reader.readLine();
                if (timestampLine == null || !timestampLine.startsWith("timestamp=")) {
                    return false;
                }

                String timestampStr = timestampLine.substring("timestamp=".length());
                LocalDateTime cacheTime = DateUtils.parseDateTime(timestampStr);

                if (cacheTime == null) {
                    return false;
                }

                // Check if cache is within expiry period
                long hoursSinceCache = ChronoUnit.HOURS.between(cacheTime, DateUtils.getCurrentDateTime());
                return hoursSinceCache < cacheExpiryHours;
            }

        } catch (Exception e) {
            logger.error("Error checking cache freshness for {}: {}", symbol, e.getMessage());
            return false;
        }
    }

    /**
     * Clears cache for a specific symbol.
     */
    public void clear(String symbol) {
        if (symbol == null || symbol.trim().isEmpty()) {
            return;
        }

        symbol = symbol.trim().toUpperCase();
        String cacheFile = getCacheFilePath(symbol);
        String infoFile = getCacheInfoPath(symbol);

        try {
            Files.deleteIfExists(Paths.get(cacheFile));
            Files.deleteIfExists(Paths.get(infoFile));
            logger.info("Cleared cache for {}", symbol);
        } catch (IOException e) {
            logger.error("Error clearing cache for {}: {}", symbol, e.getMessage());
        }
    }

    /**
     * Clears all cached data.
     */
    public void clearAll() {
        try {
            Path cachePath = Paths.get(CACHE_DIR);
            if (Files.exists(cachePath)) {
                Files.walk(cachePath)
                        .filter(Files::isRegularFile)
                        .forEach(file -> {
                            try {
                                Files.delete(file);
                            } catch (IOException e) {
                                logger.error("Error deleting cache file: {}", e.getMessage());
                            }
                        });
                logger.info("Cleared all cache");
            }
        } catch (IOException e) {
            logger.error("Error clearing all cache: {}", e.getMessage());
        }
    }

    /**
     * Gets the cache file path for a symbol.
     */
    private String getCacheFilePath(String symbol) {
        return CACHE_DIR + "/" + sanitizeFilename(symbol) + CACHE_FILE_EXTENSION;
    }

    /**
     * Gets the cache info file path for a symbol.
     */
    private String getCacheInfoPath(String symbol) {
        return CACHE_DIR + "/" + sanitizeFilename(symbol) + CACHE_INFO_SUFFIX;
    }

    /**
     * Sanitizes symbol for use as filename.
     */
    private String sanitizeFilename(String symbol) {
        return symbol.replaceAll("[^a-zA-Z0-9.-]", "_");
    }

    /**
     * Loads stock data from cache file.
     */
    private Stock loadFromCache(String symbol, String cacheFile, String infoFile) throws Exception {
        // Read metadata
        String name = symbol;
        try (BufferedReader infoReader = new BufferedReader(new FileReader(infoFile))) {
            infoReader.readLine(); // Skip timestamp line
            String nameLine = infoReader.readLine();
            if (nameLine != null && nameLine.startsWith("name=")) {
                name = nameLine.substring("name=".length());
            }
        }

        Stock stock = new Stock(symbol, name);

        // Read CSV data
        try (BufferedReader reader = new BufferedReader(new FileReader(cacheFile))) {
            String headerLine = reader.readLine(); // Skip header
            if (headerLine == null) {
                throw new Exception("Empty cache file");
            }

            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",");
                if (parts.length != 6) {
                    continue; // Skip malformed lines
                }

                LocalDate date = DateUtils.parseDate(parts[0]);
                double open = Double.parseDouble(parts[1]);
                double high = Double.parseDouble(parts[2]);
                double low = Double.parseDouble(parts[3]);
                double close = Double.parseDouble(parts[4]);
                long volume = Long.parseLong(parts[5]);

                OHLCV ohlcv = new OHLCV(date, open, high, low, close, volume);
                stock.addHistoricalData(ohlcv);
            }
        }

        return stock;
    }

    /**
     * Saves stock data to cache file.
     */
    private void saveToCache(Stock stock, String cacheFile) throws Exception {
        try (PrintWriter writer = new PrintWriter(new FileWriter(cacheFile))) {
            // Write CSV header
            writer.println("date,open,high,low,close,volume");

            // Write data
            for (OHLCV ohlcv : stock.getHistoricalData()) {
                writer.printf("%s,%.4f,%.4f,%.4f,%.4f,%d%n",
                        DateUtils.formatDate(ohlcv.getDate()),
                        ohlcv.getOpen(),
                        ohlcv.getHigh(),
                        ohlcv.getLow(),
                        ohlcv.getClose(),
                        ohlcv.getVolume());
            }
        }
    }

    /**
     * Saves cache metadata (timestamp, symbol name).
     */
    private void saveCacheInfo(Stock stock, String infoFile) throws Exception {
        try (PrintWriter writer = new PrintWriter(new FileWriter(infoFile))) {
            writer.println("timestamp=" + DateUtils.formatDateTime(DateUtils.getCurrentDateTime()));
            writer.println("name=" + stock.getName());
            writer.println("symbol=" + stock.getSymbol());
            writer.println("data_points=" + stock.getHistoricalDataSize());
        }
    }

    /**
     * Gets statistics about the cache.
     */
    public CacheStats getStats() {
        int totalFiles = 0;
        int freshFiles = 0;
        long totalSize = 0;

        try {
            Path cachePath = Paths.get(CACHE_DIR);
            if (Files.exists(cachePath)) {
                List<Path> files = new ArrayList<>();
                Files.walk(cachePath)
                        .filter(Files::isRegularFile)
                        .filter(p -> p.toString().endsWith(CACHE_FILE_EXTENSION))
                        .forEach(files::add);

                totalFiles = files.size();

                for (Path file : files) {
                    totalSize += Files.size(file);

                    String filename = file.getFileName().toString();
                    String symbol = filename.replace(CACHE_FILE_EXTENSION, "");
                    if (isCacheFresh(symbol)) {
                        freshFiles++;
                    }
                }
            }
        } catch (IOException e) {
            logger.error("Error getting cache stats: {}", e.getMessage());
        }

        return new CacheStats(totalFiles, freshFiles, totalSize);
    }

    /**
     * Cache statistics holder.
     */
    public static class CacheStats {
        private final int totalFiles;
        private final int freshFiles;
        private final long totalSizeBytes;

        public CacheStats(int totalFiles, int freshFiles, long totalSizeBytes) {
            this.totalFiles = totalFiles;
            this.freshFiles = freshFiles;
            this.totalSizeBytes = totalSizeBytes;
        }

        public int getTotalFiles() {
            return totalFiles;
        }

        public int getFreshFiles() {
            return freshFiles;
        }

        public long getTotalSizeBytes() {
            return totalSizeBytes;
        }

        public double getTotalSizeMB() {
            return totalSizeBytes / (1024.0 * 1024.0);
        }

        @Override
        public String toString() {
            return String.format("CacheStats[Total: %d, Fresh: %d, Size: %.2f MB]",
                    totalFiles, freshFiles, getTotalSizeMB());
        }
    }
}
