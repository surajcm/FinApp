package com.swingtrading.core.models;

import java.time.LocalDateTime;

/**
 * Represents a trading signal (BUY or SELL) with entry/exit prices and risk management parameters.
 */
public class Signal {

    public enum SignalType {
        BUY, SELL
    }

    private final String symbol;
    private final SignalType type;
    private final double currentPrice;
    private final double entryPrice;
    private final double stopLoss;
    private final double target1;
    private final double target2;
    private final int recommendedQuantity;
    private final double riskAmount;
    private final double positionValue;
    private final int score;
    private final LocalDateTime timestamp;
    private final String reason;

    private Signal(Builder builder) {
        this.symbol = builder.symbol;
        this.type = builder.type;
        this.currentPrice = builder.currentPrice;
        this.entryPrice = builder.entryPrice;
        this.stopLoss = builder.stopLoss;
        this.target1 = builder.target1;
        this.target2 = builder.target2;
        this.recommendedQuantity = builder.recommendedQuantity;
        this.riskAmount = builder.riskAmount;
        this.positionValue = builder.positionValue;
        this.score = builder.score;
        this.timestamp = builder.timestamp != null ? builder.timestamp : LocalDateTime.now();
        this.reason = builder.reason;
    }

    public String getSymbol() {
        return symbol;
    }

    public SignalType getType() {
        return type;
    }

    public double getCurrentPrice() {
        return currentPrice;
    }

    public double getEntryPrice() {
        return entryPrice;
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

    public int getRecommendedQuantity() {
        return recommendedQuantity;
    }

    public double getRiskAmount() {
        return riskAmount;
    }

    public double getPositionValue() {
        return positionValue;
    }

    public int getScore() {
        return score;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getReason() {
        return reason;
    }

    /**
     * Calculates risk per share (entry - stop loss).
     */
    public double getRiskPerShare() {
        return Math.abs(entryPrice - stopLoss);
    }

    /**
     * Calculates reward to risk ratio for target 1.
     */
    public double getRewardRiskRatio1() {
        double risk = getRiskPerShare();
        if (risk == 0) return 0;
        return Math.abs(target1 - entryPrice) / risk;
    }

    /**
     * Calculates reward to risk ratio for target 2.
     */
    public double getRewardRiskRatio2() {
        double risk = getRiskPerShare();
        if (risk == 0) return 0;
        return Math.abs(target2 - entryPrice) / risk;
    }

    /**
     * Gets stop loss percentage from entry.
     */
    public double getStopLossPercent() {
        return ((stopLoss - entryPrice) / entryPrice) * 100;
    }

    /**
     * Gets target 1 percentage from entry.
     */
    public double getTarget1Percent() {
        return ((target1 - entryPrice) / entryPrice) * 100;
    }

    /**
     * Gets target 2 percentage from entry.
     */
    public double getTarget2Percent() {
        return ((target2 - entryPrice) / entryPrice) * 100;
    }

    @Override
    public String toString() {
        return String.format("Signal[%s %s @ %.2f, SL=%.2f, T1=%.2f, T2=%.2f, Qty=%d, Score=%d]",
                symbol, type, entryPrice, stopLoss, target1, target2, recommendedQuantity, score);
    }

    /**
     * Builder pattern for constructing Signal objects.
     */
    public static class Builder {
        private String symbol;
        private SignalType type;
        private double currentPrice;
        private double entryPrice;
        private double stopLoss;
        private double target1;
        private double target2;
        private int recommendedQuantity;
        private double riskAmount;
        private double positionValue;
        private int score;
        private LocalDateTime timestamp;
        private String reason;

        public Builder symbol(String symbol) {
            this.symbol = symbol;
            return this;
        }

        public Builder type(SignalType type) {
            this.type = type;
            return this;
        }

        public Builder currentPrice(double currentPrice) {
            this.currentPrice = currentPrice;
            return this;
        }

        public Builder entryPrice(double entryPrice) {
            this.entryPrice = entryPrice;
            return this;
        }

        public Builder stopLoss(double stopLoss) {
            this.stopLoss = stopLoss;
            return this;
        }

        public Builder target1(double target1) {
            this.target1 = target1;
            return this;
        }

        public Builder target2(double target2) {
            this.target2 = target2;
            return this;
        }

        public Builder recommendedQuantity(int quantity) {
            this.recommendedQuantity = quantity;
            return this;
        }

        public Builder riskAmount(double riskAmount) {
            this.riskAmount = riskAmount;
            return this;
        }

        public Builder positionValue(double positionValue) {
            this.positionValue = positionValue;
            return this;
        }

        public Builder score(int score) {
            this.score = score;
            return this;
        }

        public Builder timestamp(LocalDateTime timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public Builder reason(String reason) {
            this.reason = reason;
            return this;
        }

        public Signal build() {
            if (symbol == null || symbol.trim().isEmpty()) {
                throw new IllegalArgumentException("Symbol is required");
            }
            if (type == null) {
                throw new IllegalArgumentException("Signal type is required");
            }
            if (entryPrice <= 0) {
                throw new IllegalArgumentException("Entry price must be positive");
            }
            return new Signal(this);
        }
    }
}
