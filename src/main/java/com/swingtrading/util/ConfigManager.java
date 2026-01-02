package com.swingtrading.util;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;

/**
 * Manages application configuration from properties file.
 * Singleton pattern for global configuration access.
 */
public class ConfigManager {
    private static ConfigManager instance;
    private final Properties properties;
    private static final String CONFIG_FILE = "data/config.properties";

    private ConfigManager() {
        properties = new Properties();
        loadConfig();
    }

    public static synchronized ConfigManager getInstance() {
        if (instance == null) {
            instance = new ConfigManager();
        }
        return instance;
    }

    private void loadConfig() {
        Path configPath = Paths.get(CONFIG_FILE);

        // Create default config if doesn't exist
        if (!Files.exists(configPath)) {
            createDefaultConfig();
        }

        // Load configuration
        try (InputStream input = new FileInputStream(CONFIG_FILE)) {
            properties.load(input);
        } catch (IOException e) {
            System.err.println("Error loading configuration: " + e.getMessage());
            loadDefaultProperties();
        }
    }

    private void createDefaultConfig() {
        try {
            // Create data directory if it doesn't exist
            Path dataDir = Paths.get("data");
            if (!Files.exists(dataDir)) {
                Files.createDirectories(dataDir);
            }

            // Create default config file
            Properties defaultProps = getDefaultProperties();
            try (OutputStream output = new FileOutputStream(CONFIG_FILE)) {
                defaultProps.store(output, "Swing Trading Assistant Configuration");
            }
            System.out.println("Created default configuration file: " + CONFIG_FILE);
        } catch (IOException e) {
            System.err.println("Error creating default config: " + e.getMessage());
        }
    }

    private Properties getDefaultProperties() {
        Properties defaultProps = new Properties();

        // Application Settings
        defaultProps.setProperty("app.budget", "100000");
        defaultProps.setProperty("app.risk_per_trade_percent", "2.0");
        defaultProps.setProperty("app.max_open_positions", "5");
        defaultProps.setProperty("app.max_single_position_percent", "20");

        // Technical Indicator Settings
        defaultProps.setProperty("indicator.rsi_period", "14");
        defaultProps.setProperty("indicator.rsi_oversold", "30");
        defaultProps.setProperty("indicator.rsi_overbought", "70");
        defaultProps.setProperty("indicator.macd_fast", "12");
        defaultProps.setProperty("indicator.macd_slow", "26");
        defaultProps.setProperty("indicator.macd_signal", "9");
        defaultProps.setProperty("indicator.sma_short", "20");
        defaultProps.setProperty("indicator.sma_long", "50");
        defaultProps.setProperty("indicator.bb_period", "20");
        defaultProps.setProperty("indicator.bb_std_dev", "2.0");

        // Screening Criteria
        defaultProps.setProperty("screening.min_volume", "100000");
        defaultProps.setProperty("screening.min_price", "50");
        defaultProps.setProperty("screening.min_score", "70");

        // Risk Management
        defaultProps.setProperty("risk.min_reward_ratio", "1.5");
        defaultProps.setProperty("risk.stop_loss_percent", "2.0");
        defaultProps.setProperty("risk.trailing_stop_percent", "1.0");
        defaultProps.setProperty("risk.max_total_exposure_percent", "80");

        // Data Source
        defaultProps.setProperty("data.api", "yahoo");
        defaultProps.setProperty("data.cache_expiry_hours", "24");
        defaultProps.setProperty("data.default_watchlist", "RELIANCE.NS,TCS.NS,INFY.NS,HDFCBANK.NS,ICICIBANK.NS,HINDUNILVR.NS,ITC.NS,SBIN.NS,BHARTIARTL.NS,KOTAKBANK.NS");

        // Market Hours (IST)
        defaultProps.setProperty("market.open_time", "09:15");
        defaultProps.setProperty("market.close_time", "15:30");

        return defaultProps;
    }

    private void loadDefaultProperties() {
        properties.clear();
        properties.putAll(getDefaultProperties());
    }

    // Application Settings
    public double getBudget() {
        return getDouble("app.budget", 100000.0);
    }

    public double getRiskPerTradePercent() {
        return getDouble("app.risk_per_trade_percent", 2.0);
    }

    public int getMaxOpenPositions() {
        return getInt("app.max_open_positions", 5);
    }

    public double getMaxSinglePositionPercent() {
        return getDouble("app.max_single_position_percent", 20.0);
    }

    // Technical Indicator Settings
    public int getRsiPeriod() {
        return getInt("indicator.rsi_period", 14);
    }

    public int getRsiOversold() {
        return getInt("indicator.rsi_oversold", 30);
    }

    public int getRsiOverbought() {
        return getInt("indicator.rsi_overbought", 70);
    }

    public int getMacdFast() {
        return getInt("indicator.macd_fast", 12);
    }

    public int getMacdSlow() {
        return getInt("indicator.macd_slow", 26);
    }

    public int getMacdSignal() {
        return getInt("indicator.macd_signal", 9);
    }

    public int getSmaShort() {
        return getInt("indicator.sma_short", 20);
    }

    public int getSmaLong() {
        return getInt("indicator.sma_long", 50);
    }

    public int getBbPeriod() {
        return getInt("indicator.bb_period", 20);
    }

    public double getBbStdDev() {
        return getDouble("indicator.bb_std_dev", 2.0);
    }

    // Screening Criteria
    public long getMinVolume() {
        return getLong("screening.min_volume", 100000L);
    }

    public double getMinPrice() {
        return getDouble("screening.min_price", 50.0);
    }

    public int getMinScore() {
        return getInt("screening.min_score", 70);
    }

    // Risk Management
    public double getMinRewardRatio() {
        return getDouble("risk.min_reward_ratio", 1.5);
    }

    public double getStopLossPercent() {
        return getDouble("risk.stop_loss_percent", 2.0);
    }

    public double getTrailingStopPercent() {
        return getDouble("risk.trailing_stop_percent", 1.0);
    }

    public double getMaxTotalExposurePercent() {
        return getDouble("risk.max_total_exposure_percent", 80.0);
    }

    // Data Source
    public String getDataApi() {
        return getString("data.api", "yahoo");
    }

    public int getCacheExpiryHours() {
        return getInt("data.cache_expiry_hours", 24);
    }

    public String[] getDefaultWatchlist() {
        String watchlist = getString("data.default_watchlist", "RELIANCE.NS,TCS.NS,INFY.NS");
        return watchlist.split(",");
    }

    public List<String> getWatchlist() {
        return Arrays.asList(getDefaultWatchlist());
    }

    // Market Hours
    public String getMarketOpenTime() {
        return getString("market.open_time", "09:15");
    }

    public String getMarketCloseTime() {
        return getString("market.close_time", "15:30");
    }

    // Helper methods for type conversion
    private String getString(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }

    private int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(properties.getProperty(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            System.err.println("Invalid integer value for " + key + ", using default: " + defaultValue);
            return defaultValue;
        }
    }

    private long getLong(String key, long defaultValue) {
        try {
            return Long.parseLong(properties.getProperty(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            System.err.println("Invalid long value for " + key + ", using default: " + defaultValue);
            return defaultValue;
        }
    }

    private double getDouble(String key, double defaultValue) {
        try {
            return Double.parseDouble(properties.getProperty(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            System.err.println("Invalid double value for " + key + ", using default: " + defaultValue);
            return defaultValue;
        }
    }

    /**
     * Updates a configuration property and saves to file.
     */
    public void setProperty(String key, String value) {
        properties.setProperty(key, value);
        saveConfig();
    }

    /**
     * Saves current properties to file.
     */
    private void saveConfig() {
        try (OutputStream output = new FileOutputStream(CONFIG_FILE)) {
            properties.store(output, "Swing Trading Assistant Configuration");
        } catch (IOException e) {
            System.err.println("Error saving configuration: " + e.getMessage());
        }
    }

    /**
     * Reloads configuration from file.
     */
    public void reload() {
        loadConfig();
    }

    /**
     * Prints all current configuration values.
     */
    public void printConfig() {
        System.out.println("\n=== Current Configuration ===");
        properties.forEach((key, value) -> System.out.println(key + " = " + value));
        System.out.println("============================\n");
    }
}
