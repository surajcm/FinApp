package com.swingtrading.core.models;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Represents an open or closed trading position in a stock.
 */
public class Position {

    public enum Status {
        OPEN, CLOSED
    }

    private final String symbol;
    private final LocalDate entryDate;
    private final double entryPrice;
    private int quantity; // Mutable for partial closes
    private double stopLoss; // Mutable for trailing stops
    private final double target1;
    private final double target2;

    private Status status;
    private double currentPrice;
    private LocalDate exitDate;
    private double exitPrice;
    private String exitReason;

    public Position(String symbol, LocalDate entryDate, double entryPrice, int quantity,
                    double stopLoss, double target1, double target2) {
        if (symbol == null || symbol.trim().isEmpty()) {
            throw new IllegalArgumentException("Symbol cannot be null or empty");
        }
        if (entryDate == null) {
            throw new IllegalArgumentException("Entry date cannot be null");
        }
        if (entryPrice <= 0) {
            throw new IllegalArgumentException("Entry price must be positive");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }

        this.symbol = symbol.trim().toUpperCase();
        this.entryDate = entryDate;
        this.entryPrice = entryPrice;
        this.quantity = quantity;
        this.stopLoss = stopLoss;
        this.target1 = target1;
        this.target2 = target2;
        this.currentPrice = entryPrice;
        this.status = Status.OPEN;
    }

    public String getSymbol() {
        return symbol;
    }

    public LocalDate getEntryDate() {
        return entryDate;
    }

    public double getEntryPrice() {
        return entryPrice;
    }

    public int getQuantity() {
        return quantity;
    }

    public double getStopLoss() {
        return stopLoss;
    }

    public double getTarget1() {
        return target1;
    }

    public double getTarget2() {
        return target2;
    }

    public Status getStatus() {
        return status;
    }

    public double getCurrentPrice() {
        return currentPrice;
    }

    public void setCurrentPrice(double currentPrice) {
        if (currentPrice <= 0) {
            throw new IllegalArgumentException("Current price must be positive");
        }
        this.currentPrice = currentPrice;
    }

    public void updateCurrentPrice(double currentPrice) {
        setCurrentPrice(currentPrice);
    }

    public void setQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        this.quantity = quantity;
    }

    public void setStopLoss(double stopLoss) {
        if (stopLoss <= 0) {
            throw new IllegalArgumentException("Stop loss must be positive");
        }
        this.stopLoss = stopLoss;
    }

    public LocalDate getExitDate() {
        return exitDate;
    }

    public double getExitPrice() {
        return exitPrice;
    }

    public String getExitReason() {
        return exitReason;
    }

    /**
     * Closes the position with exit details.
     */
    public void close(LocalDate exitDate, double exitPrice, String exitReason) {
        if (status == Status.CLOSED) {
            throw new IllegalStateException("Position is already closed");
        }
        if (exitDate == null) {
            throw new IllegalArgumentException("Exit date cannot be null");
        }
        if (exitPrice <= 0) {
            throw new IllegalArgumentException("Exit price must be positive");
        }
        if (exitDate.isBefore(entryDate)) {
            throw new IllegalArgumentException("Exit date cannot be before entry date");
        }

        this.status = Status.CLOSED;
        this.exitDate = exitDate;
        this.exitPrice = exitPrice;
        this.exitReason = exitReason != null ? exitReason : "MANUAL";
        this.currentPrice = exitPrice;
    }

    /**
     * Calculates unrealized P&L for open position based on current price.
     */
    public double getUnrealizedPnL() {
        if (status == Status.CLOSED) {
            return 0.0;
        }
        return (currentPrice - entryPrice) * quantity;
    }

    /**
     * Calculates realized P&L for closed position.
     */
    public double getRealizedPnL() {
        if (status == Status.OPEN) {
            return 0.0;
        }
        return (exitPrice - entryPrice) * quantity;
    }

    /**
     * Gets P&L percentage.
     */
    public double getPnLPercent() {
        double price = status == Status.OPEN ? currentPrice : exitPrice;
        return ((price - entryPrice) / entryPrice) * 100;
    }

    /**
     * Gets position value (quantity * current/exit price).
     */
    public double getPositionValue() {
        return quantity * currentPrice;
    }

    /**
     * Gets initial investment value.
     */
    public double getInvestmentValue() {
        return quantity * entryPrice;
    }

    /**
     * Calculates number of days holding the position.
     */
    public long getDaysHeld() {
        LocalDate endDate = status == Status.OPEN ? LocalDate.now() : exitDate;
        return ChronoUnit.DAYS.between(entryDate, endDate);
    }

    /**
     * Checks if stop loss has been hit.
     */
    public boolean isStopLossHit() {
        return status == Status.OPEN && currentPrice <= stopLoss;
    }

    /**
     * Checks if target 1 has been reached.
     */
    public boolean isTarget1Reached() {
        return status == Status.OPEN && currentPrice >= target1;
    }

    /**
     * Checks if target 2 has been reached.
     */
    public boolean isTarget2Reached() {
        return status == Status.OPEN && currentPrice >= target2;
    }

    /**
     * Checks if position is profitable.
     */
    public boolean isProfitable() {
        double price = status == Status.OPEN ? currentPrice : exitPrice;
        return price > entryPrice;
    }

    @Override
    public String toString() {
        if (status == Status.OPEN) {
            return String.format("Position[%s: %d @ %.2f, Current=%.2f, P&L=%.2f (%.2f%%), %d days]",
                    symbol, quantity, entryPrice, currentPrice, getUnrealizedPnL(), getPnLPercent(), getDaysHeld());
        } else {
            return String.format("Position[%s: %d @ %.2f, Exit=%.2f, P&L=%.2f (%.2f%%), %s]",
                    symbol, quantity, entryPrice, exitPrice, getRealizedPnL(), getPnLPercent(), exitReason);
        }
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Position other = (Position) obj;
        return symbol.equals(other.symbol) && entryDate.equals(other.entryDate);
    }

    @Override
    public int hashCode() {
        int result = symbol.hashCode();
        result = 31 * result + entryDate.hashCode();
        return result;
    }
}
