package com.swingtrading.data.repository;

import com.google.gson.*;
import com.swingtrading.core.models.Portfolio;
import com.swingtrading.core.models.Position;
import com.swingtrading.util.DateUtils;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;

/**
 * File-based implementation of PortfolioRepository using JSON for persistence.
 */
public class FileBasedRepository implements PortfolioRepository {
    private static final String DEFAULT_PORTFOLIO_FILE = "data/portfolio.json";
    private final String portfolioFile;
    private final Gson gson;

    public FileBasedRepository() {
        this(DEFAULT_PORTFOLIO_FILE);
    }

    public FileBasedRepository(String portfolioFile) {
        this.portfolioFile = portfolioFile;
        this.gson = new GsonBuilder()
                .setPrettyPrinting()
                .registerTypeAdapter(LocalDate.class, new LocalDateAdapter())
                .create();
    }

    @Override
    public void save(Portfolio portfolio) throws Exception {
        if (portfolio == null) {
            throw new IllegalArgumentException("Portfolio cannot be null");
        }

        // Ensure data directory exists
        Path dataDir = Paths.get("data");
        if (!Files.exists(dataDir)) {
            Files.createDirectories(dataDir);
        }

        // Convert portfolio to JSON DTO
        PortfolioData data = toPortfolioData(portfolio);

        // Write to file
        try (Writer writer = new FileWriter(portfolioFile)) {
            gson.toJson(data, writer);
        } catch (IOException e) {
            throw new Exception("Error saving portfolio: " + e.getMessage(), e);
        }
    }

    @Override
    public Portfolio load() throws Exception {
        if (!exists()) {
            throw new FileNotFoundException("Portfolio file not found: " + portfolioFile);
        }

        try (Reader reader = new FileReader(portfolioFile)) {
            PortfolioData data = gson.fromJson(reader, PortfolioData.class);
            return fromPortfolioData(data);
        } catch (IOException e) {
            throw new Exception("Error loading portfolio: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean exists() {
        return Files.exists(Paths.get(portfolioFile));
    }

    @Override
    public void delete() throws Exception {
        if (exists()) {
            try {
                Files.delete(Paths.get(portfolioFile));
            } catch (IOException e) {
                throw new Exception("Error deleting portfolio: " + e.getMessage(), e);
            }
        }
    }

    /**
     * Converts Portfolio domain model to DTO for JSON serialization.
     */
    private PortfolioData toPortfolioData(Portfolio portfolio) {
        PortfolioData data = new PortfolioData();
        data.initialCash = portfolio.getInitialCash();
        data.cash = portfolio.getCash();

        // Convert open positions
        data.openPositions = portfolio.getOpenPositions().stream()
                .map(this::toPositionData)
                .toList();

        // Convert closed positions
        data.closedPositions = portfolio.getClosedPositions().stream()
                .map(this::toPositionData)
                .toList();

        return data;
    }

    /**
     * Converts DTO back to Portfolio domain model.
     */
    private Portfolio fromPortfolioData(PortfolioData data) {
        Portfolio portfolio = new Portfolio(data.initialCash);
        portfolio.setCash(data.cash);

        // Restore open positions (manually set cash to allow adding)
        if (data.openPositions != null) {
            for (PositionData posData : data.openPositions) {
                Position position = fromPositionData(posData);
                // Temporarily increase cash to allow position addition
                double tempCash = portfolio.getCash();
                portfolio.setCash(tempCash + position.getInvestmentValue());
                portfolio.addPosition(position);
            }
        }

        // Restore closed positions (directly add to list)
        if (data.closedPositions != null) {
            for (PositionData posData : data.closedPositions) {
                Position position = fromPositionData(posData);
                // Create a temporary open position, close it, then add
                Position tempPosition = new Position(
                        position.getSymbol(),
                        position.getEntryDate(),
                        position.getEntryPrice(),
                        position.getQuantity(),
                        position.getStopLoss(),
                        position.getTarget1(),
                        position.getTarget2()
                );
                double tempCash = portfolio.getCash();
                portfolio.setCash(tempCash + tempPosition.getInvestmentValue());
                portfolio.addPosition(tempPosition);
                tempPosition.close(position.getExitDate(), position.getExitPrice(), position.getExitReason());
                portfolio.closePosition(tempPosition);
            }
        }

        // Restore correct cash amount
        portfolio.setCash(data.cash);

        return portfolio;
    }

    /**
     * Converts Position to DTO.
     */
    private PositionData toPositionData(Position position) {
        PositionData data = new PositionData();
        data.symbol = position.getSymbol();
        data.entryDate = position.getEntryDate();
        data.entryPrice = position.getEntryPrice();
        data.quantity = position.getQuantity();
        data.stopLoss = position.getStopLoss();
        data.target1 = position.getTarget1();
        data.target2 = position.getTarget2();
        data.currentPrice = position.getCurrentPrice();
        data.status = position.getStatus().name();
        data.exitDate = position.getExitDate();
        data.exitPrice = position.getExitPrice();
        data.exitReason = position.getExitReason();
        return data;
    }

    /**
     * Converts DTO to Position.
     */
    private Position fromPositionData(PositionData data) {
        Position position = new Position(
                data.symbol,
                data.entryDate,
                data.entryPrice,
                data.quantity,
                data.stopLoss,
                data.target1,
                data.target2
        );

        position.setCurrentPrice(data.currentPrice);

        if ("CLOSED".equals(data.status) && data.exitDate != null) {
            position.close(data.exitDate, data.exitPrice, data.exitReason);
        }

        return position;
    }

    /**
     * Data Transfer Objects for JSON serialization.
     */
    private static class PortfolioData {
        double initialCash;
        double cash;
        List<PositionData> openPositions;
        List<PositionData> closedPositions;
    }

    private static class PositionData {
        String symbol;
        LocalDate entryDate;
        double entryPrice;
        int quantity;
        double stopLoss;
        double target1;
        double target2;
        double currentPrice;
        String status;
        LocalDate exitDate;
        double exitPrice;
        String exitReason;
    }

    /**
     * Gson adapter for LocalDate serialization/deserialization.
     */
    private static class LocalDateAdapter implements JsonSerializer<LocalDate>, JsonDeserializer<LocalDate> {
        @Override
        public JsonElement serialize(LocalDate date, java.lang.reflect.Type typeOfSrc, JsonSerializationContext context) {
            return new JsonPrimitive(DateUtils.formatDate(date));
        }

        @Override
        public LocalDate deserialize(JsonElement json, java.lang.reflect.Type typeOfT, JsonDeserializationContext context) {
            return DateUtils.parseDate(json.getAsString());
        }
    }
}
