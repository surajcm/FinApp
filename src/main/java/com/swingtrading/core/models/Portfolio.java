package com.swingtrading.core.models;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Represents a trading portfolio with cash, open positions, and trading history.
 */
public class Portfolio {
    private double initialCash;
    private double cash;
    private final List<Position> positions;
    private final List<Position> closedPositions;

    public Portfolio(double initialCash) {
        if (initialCash <= 0) {
            throw new IllegalArgumentException("Initial cash must be positive");
        }
        this.initialCash = initialCash;
        this.cash = initialCash;
        this.positions = new ArrayList<>();
        this.closedPositions = new ArrayList<>();
    }

    public double getInitialCash() {
        return initialCash;
    }

    public double getCash() {
        return cash;
    }

    public void setCash(double cash) {
        if (cash < 0) {
            throw new IllegalArgumentException("Cash cannot be negative");
        }
        this.cash = cash;
    }

    /**
     * Returns unmodifiable list of open positions.
     */
    public List<Position> getOpenPositions() {
        return Collections.unmodifiableList(
                positions.stream()
                        .filter(p -> p.getStatus() == Position.Status.OPEN)
                        .collect(Collectors.toList())
        );
    }

    /**
     * Returns unmodifiable list of closed positions.
     */
    public List<Position> getClosedPositions() {
        return Collections.unmodifiableList(closedPositions);
    }

    /**
     * Returns all positions (open and closed).
     */
    public List<Position> getAllPositions() {
        List<Position> all = new ArrayList<>(positions);
        all.addAll(closedPositions);
        return Collections.unmodifiableList(all);
    }

    /**
     * Adds a new open position to the portfolio.
     */
    public void addPosition(Position position) {
        if (position == null) {
            throw new IllegalArgumentException("Position cannot be null");
        }
        if (position.getStatus() != Position.Status.OPEN) {
            throw new IllegalArgumentException("Can only add open positions");
        }

        double positionCost = position.getInvestmentValue();
        if (positionCost > cash) {
            throw new IllegalStateException("Insufficient cash for position. Need: " + positionCost + ", Available: " + cash);
        }

        positions.add(position);
        cash -= positionCost;
    }

    /**
     * Closes a position and moves it to closed positions.
     */
    public void closePosition(Position position) {
        if (position == null) {
            throw new IllegalArgumentException("Position cannot be null");
        }
        if (!positions.contains(position)) {
            throw new IllegalArgumentException("Position not found in portfolio");
        }
        if (position.getStatus() != Position.Status.CLOSED) {
            throw new IllegalStateException("Position must be closed before removing");
        }

        positions.remove(position);
        closedPositions.add(position);
        cash += position.getExitPrice() * position.getQuantity();
    }

    /**
     * Gets a position by symbol.
     */
    public Position getPosition(String symbol) {
        return positions.stream()
                .filter(p -> p.getSymbol().equals(symbol.toUpperCase()))
                .findFirst()
                .orElse(null);
    }

    /**
     * Checks if portfolio has an open position in the given stock.
     */
    public boolean hasPosition(String symbol) {
        return getPosition(symbol) != null;
    }

    /**
     * Gets total value of all open positions at current prices.
     */
    public double getOpenPositionsValue() {
        return positions.stream()
                .filter(p -> p.getStatus() == Position.Status.OPEN)
                .mapToDouble(Position::getPositionValue)
                .sum();
    }

    /**
     * Gets total portfolio value (cash + open positions).
     */
    public double getTotalValue() {
        return cash + getOpenPositionsValue();
    }

    /**
     * Gets total unrealized P&L from open positions.
     */
    public double getUnrealizedPnL() {
        return positions.stream()
                .filter(p -> p.getStatus() == Position.Status.OPEN)
                .mapToDouble(Position::getUnrealizedPnL)
                .sum();
    }

    /**
     * Gets total realized P&L from closed positions.
     */
    public double getRealizedPnL() {
        return closedPositions.stream()
                .mapToDouble(Position::getRealizedPnL)
                .sum();
    }

    /**
     * Gets total P&L (realized + unrealized).
     */
    public double getTotalPnL() {
        return getRealizedPnL() + getUnrealizedPnL();
    }

    /**
     * Gets total P&L percentage vs initial capital.
     */
    public double getTotalPnLPercent() {
        return (getTotalPnL() / initialCash) * 100;
    }

    /**
     * Gets number of open positions.
     */
    public int getOpenPositionsCount() {
        return (int) positions.stream()
                .filter(p -> p.getStatus() == Position.Status.OPEN)
                .count();
    }

    /**
     * Gets amount of cash available for new positions.
     */
    public double getAvailableCash() {
        return cash;
    }

    /**
     * Gets percentage of capital currently invested.
     */
    public double getInvestedPercent() {
        return (getOpenPositionsValue() / getTotalValue()) * 100;
    }

    /**
     * Performance metrics for the portfolio.
     */
    public PerformanceMetrics getPerformanceMetrics() {
        List<Position> allClosed = closedPositions;
        if (allClosed.isEmpty()) {
            return new PerformanceMetrics(0, 0, 0, 0, 0, 0);
        }

        long winningTrades = allClosed.stream().filter(Position::isProfitable).count();
        long losingTrades = allClosed.size() - winningTrades;

        double winRate = (double) winningTrades / allClosed.size() * 100;

        double avgWin = allClosed.stream()
                .filter(Position::isProfitable)
                .mapToDouble(Position::getRealizedPnL)
                .average()
                .orElse(0.0);

        double avgLoss = allClosed.stream()
                .filter(p -> !p.isProfitable())
                .mapToDouble(Position::getRealizedPnL)
                .average()
                .orElse(0.0);

        double expectancy = (winRate / 100 * avgWin) + ((100 - winRate) / 100 * avgLoss);

        return new PerformanceMetrics(
                allClosed.size(),
                (int) winningTrades,
                (int) losingTrades,
                winRate,
                avgWin,
                Math.abs(avgLoss)
        );
    }

    /**
     * Updates current prices for all open positions.
     */
    public void updatePrices(java.util.Map<String, Double> priceMap) {
        for (Position position : positions) {
            if (position.getStatus() == Position.Status.OPEN) {
                Double newPrice = priceMap.get(position.getSymbol());
                if (newPrice != null && newPrice > 0) {
                    position.setCurrentPrice(newPrice);
                }
            }
        }
    }

    /**
     * Resets the portfolio to initial state.
     */
    public void reset(double newInitialCash) {
        if (newInitialCash <= 0) {
            throw new IllegalArgumentException("Initial cash must be positive");
        }
        this.initialCash = newInitialCash;
        this.cash = newInitialCash;
        this.positions.clear();
        this.closedPositions.clear();
    }

    @Override
    public String toString() {
        return String.format("Portfolio[Total Value: %.2f, Cash: %.2f, Open Positions: %d, P&L: %.2f (%.2f%%)]",
                getTotalValue(), cash, getOpenPositionsCount(), getTotalPnL(), getTotalPnLPercent());
    }

    /**
     * Inner class to hold performance metrics.
     */
    public static class PerformanceMetrics {
        private final int totalTrades;
        private final int winningTrades;
        private final int losingTrades;
        private final double winRate;
        private final double avgWin;
        private final double avgLoss;

        public PerformanceMetrics(int totalTrades, int winningTrades, int losingTrades,
                                  double winRate, double avgWin, double avgLoss) {
            this.totalTrades = totalTrades;
            this.winningTrades = winningTrades;
            this.losingTrades = losingTrades;
            this.winRate = winRate;
            this.avgWin = avgWin;
            this.avgLoss = avgLoss;
        }

        public int getTotalTrades() {
            return totalTrades;
        }

        public int getWinningTrades() {
            return winningTrades;
        }

        public int getLosingTrades() {
            return losingTrades;
        }

        public double getWinRate() {
            return winRate;
        }

        public double getAvgWin() {
            return avgWin;
        }

        public double getAvgLoss() {
            return avgLoss;
        }

        public double getExpectancy() {
            return (winRate / 100 * avgWin) - ((100 - winRate) / 100 * avgLoss);
        }

        @Override
        public String toString() {
            return String.format("Metrics[Trades: %d, Win Rate: %.1f%%, Avg Win: %.2f, Avg Loss: %.2f, Expectancy: %.2f]",
                    totalTrades, winRate, avgWin, avgLoss, getExpectancy());
        }
    }
}
