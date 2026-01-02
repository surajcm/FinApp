package com.swingtrading.service;

import com.swingtrading.core.models.Position;
import com.swingtrading.core.models.Portfolio;
import com.swingtrading.core.models.Signal;
import com.swingtrading.core.models.Stock;
import com.swingtrading.data.DataService;
import com.swingtrading.data.repository.PortfolioRepository;
import com.swingtrading.util.ConfigManager;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Portfolio Manager handles portfolio operations including
 * position management, P&L tracking, and portfolio updates.
 */
public class PortfolioManager {

    private final Portfolio portfolio;
    private final PortfolioRepository repository;
    private final DataService dataService;
    private final RiskManager riskManager;
    private final ConfigManager config;

    public PortfolioManager(Portfolio portfolio, PortfolioRepository repository) {
        this.portfolio = portfolio;
        this.repository = repository;
        this.dataService = new DataService();
        this.riskManager = new RiskManager();
        this.config = ConfigManager.getInstance();
    }

    public PortfolioManager(Portfolio portfolio, PortfolioRepository repository,
                           DataService dataService) {
        this.portfolio = portfolio;
        this.repository = repository;
        this.dataService = dataService;
        this.riskManager = new RiskManager();
        this.config = ConfigManager.getInstance();
    }

    /**
     * Gets the current portfolio.
     */
    public Portfolio getPortfolio() {
        return portfolio;
    }

    /**
     * Opens a new position based on a signal.
     *
     * @param signal Trading signal
     * @return true if position opened successfully
     */
    public boolean openPosition(Signal signal) {
        try {
            // Validate signal
            if (signal == null || signal.getType() != Signal.SignalType.BUY) {
                return false;
            }

            // Check if we can afford it
            double positionValue = signal.getPositionValue();
            if (portfolio.getCash() < positionValue) {
                System.err.println("Insufficient cash for position: " +
                        signal.getSymbol() + " (need ₹" + String.format("%.2f", positionValue) +
                        ", have ₹" + String.format("%.2f", portfolio.getCash()) + ")");
                return false;
            }

            // Validate portfolio risk constraints
            if (!riskManager.validatePortfolioRisk(portfolio, positionValue)) {
                System.err.println("Position would violate portfolio risk constraints: " +
                        signal.getSymbol());
                return false;
            }

            // Create position from signal
            Position position = new Position(
                    signal.getSymbol(),
                    LocalDate.now(),
                    signal.getEntryPrice(),
                    signal.getRecommendedQuantity(),
                    signal.getStopLoss(),
                    signal.getTarget1(),
                    signal.getTarget2()
            );

            // Add position to portfolio
            portfolio.addPosition(position);

            // Save portfolio
            save();
            System.out.println("✓ Opened position: " + signal.getSymbol() +
                    " - " + signal.getRecommendedQuantity() + " shares @ ₹" +
                    String.format("%.2f", signal.getEntryPrice()));
            return true;

        } catch (Exception e) {
            System.err.println("Error opening position: " + e.getMessage());
            return false;
        }
    }

    /**
     * Closes a position.
     *
     * @param symbol Stock symbol
     * @param exitPrice Exit price
     * @param reason Exit reason
     * @return true if position closed successfully
     */
    public boolean closePosition(String symbol, double exitPrice, String reason) {
        try {
            Position position = portfolio.getPosition(symbol);
            if (position == null) {
                System.err.println("Position not found: " + symbol);
                return false;
            }

            if (position.getStatus() != Position.Status.OPEN) {
                System.err.println("Position already closed: " + symbol);
                return false;
            }

            // Close position
            position.close(LocalDate.now(), exitPrice, reason);

            // Save portfolio
            save();

            double pnl = position.getRealizedPnL();
            String pnlStr = (pnl >= 0 ? "+" : "") + String.format("%.2f", pnl);
            System.out.println("✓ Closed position: " + symbol +
                    " @ ₹" + String.format("%.2f", exitPrice) +
                    " | P&L: ₹" + pnlStr + " | Reason: " + reason);

            return true;

        } catch (Exception e) {
            System.err.println("Error closing position: " + e.getMessage());
            return false;
        }
    }

    /**
     * Partially closes a position (e.g., at Target 1).
     *
     * @param symbol Stock symbol
     * @param quantity Quantity to sell
     * @param exitPrice Exit price
     * @param reason Exit reason
     * @return true if partial close successful
     */
    public boolean partialClose(String symbol, int quantity, double exitPrice, String reason) {
        try {
            Position position = portfolio.getPosition(symbol);
            if (position == null) {
                System.err.println("Position not found: " + symbol);
                return false;
            }

            if (position.getStatus() != Position.Status.OPEN) {
                System.err.println("Position already closed: " + symbol);
                return false;
            }

            if (quantity >= position.getQuantity()) {
                // Full close
                return closePosition(symbol, exitPrice, reason);
            }

            // Calculate P&L for partial close
            double partialPnL = (exitPrice - position.getEntryPrice()) * quantity;

            // Update position
            int remainingQty = position.getQuantity() - quantity;
            // Note: This is simplified - in production would track partial exits separately
            position.setQuantity(remainingQty);

            // Add cash back to portfolio
            portfolio.setCash(portfolio.getCash() + (exitPrice * quantity));

            // Save portfolio
            save();

            String pnlStr = (partialPnL >= 0 ? "+" : "") + String.format("%.2f", partialPnL);
            System.out.println("✓ Partial close: " + symbol +
                    " - " + quantity + " shares @ ₹" + String.format("%.2f", exitPrice) +
                    " | P&L: ₹" + pnlStr + " | Remaining: " + remainingQty + " shares");

            return true;

        } catch (Exception e) {
            System.err.println("Error partially closing position: " + e.getMessage());
            return false;
        }
    }

    /**
     * Updates all open positions with current prices.
     *
     * @return Map of symbol to updated price
     */
    public Map<String, Double> updatePrices() {
        try {
            List<Position> openPositions = portfolio.getOpenPositions();
            if (openPositions.isEmpty()) {
                System.out.println("No open positions to update.");
                return Map.of();
            }

            System.out.println("Updating prices for " + openPositions.size() + " positions...");

            List<String> symbols = openPositions.stream()
                    .map(Position::getSymbol)
                    .collect(Collectors.toList());

            // Fetch current prices (will fall back to historical data latest price)
            Map<String, Double> prices = dataService.getCurrentPrices(symbols);

            // Update each position
            for (Position position : openPositions) {
                Double price = prices.get(position.getSymbol());
                if (price != null && price > 0) {
                    position.updateCurrentPrice(price);
                } else {
                    // Fall back to fetching from historical data
                    try {
                        Stock stock = dataService.getHistoricalData(position.getSymbol(), 5);
                        position.updateCurrentPrice(stock.getCurrentPrice());
                        prices.put(position.getSymbol(), stock.getCurrentPrice());
                    } catch (Exception e) {
                        System.err.println("Could not update price for " + position.getSymbol());
                    }
                }
            }

            // Save updated portfolio
            save();

            System.out.println("✓ Updated " + prices.size() + " prices");
            return prices;

        } catch (Exception e) {
            System.err.println("Error updating prices: " + e.getMessage());
            return Map.of();
        }
    }

    /**
     * Checks all open positions for exit conditions.
     *
     * @return List of positions that should be exited
     */
    public List<Position> checkExitConditions() {
        List<Position> toExit = new ArrayList<>();

        for (Position position : portfolio.getOpenPositions()) {
            try {
                // Check stop loss
                if (position.isStopLossHit()) {
                    System.out.println("⚠ Stop loss hit: " + position.getSymbol() +
                            " (Current: ₹" + String.format("%.2f", position.getCurrentPrice()) +
                            ", SL: ₹" + String.format("%.2f", position.getStopLoss()) + ")");
                    toExit.add(position);
                    continue;
                }

                // Check targets
                if (position.isTarget2Reached()) {
                    System.out.println("✓ Target 2 reached: " + position.getSymbol() +
                            " (Current: ₹" + String.format("%.2f", position.getCurrentPrice()) +
                            ", T2: ₹" + String.format("%.2f", position.getTarget2()) + ")");
                    toExit.add(position);
                    continue;
                }

                if (position.isTarget1Reached()) {
                    System.out.println("✓ Target 1 reached: " + position.getSymbol() +
                            " (Current: ₹" + String.format("%.2f", position.getCurrentPrice()) +
                            ", T1: ₹" + String.format("%.2f", position.getTarget1()) + ")");
                    // Don't add to exit list - handle partial close separately
                }

                // Check holding period (exit if > 10 days with loss)
                long daysHeld = position.getDaysHeld();
                if (daysHeld > 10 && position.getUnrealizedPnL() < 0) {
                    System.out.println("⚠ Held too long with loss: " + position.getSymbol() +
                            " (" + daysHeld + " days, P&L: ₹" +
                            String.format("%.2f", position.getUnrealizedPnL()) + ")");
                    toExit.add(position);
                }

            } catch (Exception e) {
                System.err.println("Error checking exit conditions for " +
                        position.getSymbol() + ": " + e.getMessage());
            }
        }

        return toExit;
    }

    /**
     * Updates trailing stops for profitable positions.
     */
    public void updateTrailingStops() {
        for (Position position : portfolio.getOpenPositions()) {
            try {
                double currentPrice = position.getCurrentPrice();
                double entryPrice = position.getEntryPrice();

                // Only trail if in profit
                if (currentPrice <= entryPrice) {
                    continue;
                }

                double newStopLoss = riskManager.calculateTrailingStop(
                        entryPrice, currentPrice, position.getStopLoss());

                if (newStopLoss > position.getStopLoss()) {
                    double oldSL = position.getStopLoss();
                    position.setStopLoss(newStopLoss);

                    System.out.println("✓ Updated trailing stop: " + position.getSymbol() +
                            " (₹" + String.format("%.2f", oldSL) + " → ₹" +
                            String.format("%.2f", newStopLoss) + ")");
                }

            } catch (Exception e) {
                System.err.println("Error updating trailing stop for " +
                        position.getSymbol() + ": " + e.getMessage());
            }
        }

        // Save if any stops updated
        save();
    }

    /**
     * Gets portfolio summary.
     */
    public String getSummary() {
        StringBuilder summary = new StringBuilder();

        summary.append("\n").append("═".repeat(60)).append("\n");
        summary.append("PORTFOLIO SUMMARY\n");
        summary.append("═".repeat(60)).append("\n");

        summary.append(String.format("Total Value:    ₹%,.2f", portfolio.getTotalValue()));
        double totalPnL = portfolio.getTotalPnL();
        double totalPnLPercent = portfolio.getTotalPnLPercent();
        String pnlStr = (totalPnL >= 0 ? "+" : "") + String.format("%.2f", totalPnL);
        String pnlPercentStr = (totalPnLPercent >= 0 ? "+" : "") +
                String.format("%.2f", totalPnLPercent);
        summary.append(String.format(" (%s%%, %s₹%s)\n",
                pnlPercentStr, totalPnL >= 0 ? "+" : "", pnlStr));

        summary.append(String.format("Cash:           ₹%,.2f (%.1f%%)\n",
                portfolio.getCash(),
                (portfolio.getCash() / portfolio.getTotalValue()) * 100));

        summary.append(String.format("Invested:       ₹%,.2f (%.1f%%)\n",
                portfolio.getOpenPositionsValue(),
                (portfolio.getOpenPositionsValue() / portfolio.getTotalValue()) * 100));

        summary.append(String.format("Open Positions: %d / %d max\n",
                portfolio.getOpenPositionsCount(),
                config.getMaxOpenPositions()));

        summary.append(String.format("Closed Trades:  %d\n",
                portfolio.getClosedPositions().size()));

        // Performance metrics
        if (!portfolio.getClosedPositions().isEmpty()) {
            Portfolio.PerformanceMetrics metrics = portfolio.getPerformanceMetrics();
            summary.append("\nPerformance Metrics:\n");
            summary.append(String.format("  Win Rate:     %.1f%%\n",
                    metrics.getWinRate()));
            summary.append(String.format("  Avg Win:      ₹%.2f\n",
                    metrics.getAvgWin()));
            summary.append(String.format("  Avg Loss:     ₹%.2f\n",
                    metrics.getAvgLoss()));
            summary.append(String.format("  Expectancy:   ₹%.2f\n",
                    metrics.getExpectancy()));
        }

        summary.append("═".repeat(60)).append("\n");

        return summary.toString();
    }

    /**
     * Gets detailed position report.
     */
    public String getPositionsReport() {
        StringBuilder report = new StringBuilder();

        List<Position> openPositions = portfolio.getOpenPositions();
        if (openPositions.isEmpty()) {
            report.append("\nNo open positions.\n");
        } else {
            report.append("\n").append("═".repeat(80)).append("\n");
            report.append("OPEN POSITIONS\n");
            report.append("═".repeat(80)).append("\n");
            report.append(String.format("%-12s │ %4s │ %9s │ %9s │ %10s │ %5s │ %s\n",
                    "Symbol", "Qty", "Entry", "Current", "P&L", "Days", "Status"));
            report.append("─".repeat(80)).append("\n");

            for (Position position : openPositions) {
                String pnl = String.format("%s₹%.2f",
                        position.getUnrealizedPnL() >= 0 ? "+" : "",
                        position.getUnrealizedPnL());

                String status = position.isStopLossHit() ? "🔴 SL HIT" :
                        position.isTarget2Reached() ? "🟢 T2" :
                                position.isTarget1Reached() ? "🟡 T1" :
                                        position.getUnrealizedPnL() >= 0 ? "🟢 PROFIT" : "🔴 LOSS";

                report.append(String.format("%-12s │ %4d │ ₹%7.2f │ ₹%7.2f │ %10s │ %5d │ %s\n",
                        position.getSymbol(),
                        position.getQuantity(),
                        position.getEntryPrice(),
                        position.getCurrentPrice(),
                        pnl,
                        position.getDaysHeld(),
                        status));
            }

            report.append("─".repeat(80)).append("\n");
        }

        // Closed positions summary
        List<Position> closedPositions = portfolio.getClosedPositions();
        if (!closedPositions.isEmpty()) {
            report.append("\nRECENT CLOSED POSITIONS (Last 5):\n");
            report.append("─".repeat(80)).append("\n");

            closedPositions.stream()
                    .limit(5)
                    .forEach(position -> {
                        String pnl = String.format("%s₹%.2f",
                                position.getRealizedPnL() >= 0 ? "+" : "",
                                position.getRealizedPnL());
                        report.append(String.format("%-12s │ Exit: ₹%7.2f │ P&L: %10s │ %s\n",
                                position.getSymbol(),
                                position.getExitPrice(),
                                pnl,
                                position.getExitReason()));
                    });
        }

        return report.toString();
    }

    /**
     * Saves portfolio to repository.
     */
    public void save() {
        try {
            repository.save(portfolio);
        } catch (Exception e) {
            System.err.println("Error saving portfolio: " + e.getMessage());
        }
    }

    /**
     * Closes the data service.
     */
    public void close() {
        dataService.close();
    }
}
