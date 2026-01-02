package com.swingtrading.service;

import com.swingtrading.core.models.Portfolio;
import com.swingtrading.core.models.Stock;
import com.swingtrading.util.ConfigManager;

/**
 * Risk Manager for position sizing, stop-loss, and target calculations.
 * Implements risk-based position sizing to limit loss per trade.
 */
public class RiskManager {

    private final ConfigManager config;

    public RiskManager() {
        this.config = ConfigManager.getInstance();
    }

    public RiskManager(ConfigManager config) {
        this.config = config;
    }

    /**
     * Calculates position size based on risk percentage.
     *
     * Formula:
     * Risk Amount = Portfolio Value × Risk %
     * Position Size (shares) = Risk Amount / (Entry Price - Stop Loss)
     *
     * @param portfolioValue Total portfolio value
     * @param entryPrice Entry price per share
     * @param stopLoss Stop loss price per share
     * @return Number of shares to buy
     */
    public int calculatePositionSize(double portfolioValue, double entryPrice, double stopLoss) {
        if (portfolioValue <= 0) {
            throw new IllegalArgumentException("Portfolio value must be positive");
        }
        if (entryPrice <= 0) {
            throw new IllegalArgumentException("Entry price must be positive");
        }
        if (stopLoss <= 0) {
            throw new IllegalArgumentException("Stop loss must be positive");
        }
        if (stopLoss >= entryPrice) {
            throw new IllegalArgumentException("Stop loss must be below entry price");
        }

        double riskPercent = config.getRiskPerTradePercent();
        double riskAmount = portfolioValue * (riskPercent / 100.0);
        double riskPerShare = entryPrice - stopLoss;

        int shares = (int) (riskAmount / riskPerShare);

        // Ensure position doesn't exceed max single position limit
        double maxPositionPercent = config.getMaxSinglePositionPercent();
        double maxPositionValue = portfolioValue * (maxPositionPercent / 100.0);
        int maxShares = (int) (maxPositionValue / entryPrice);

        return Math.min(shares, maxShares);
    }

    /**
     * Calculates stop loss based on percentage below entry.
     *
     * @param entryPrice Entry price
     * @return Stop loss price
     */
    public double calculateStopLoss(double entryPrice) {
        if (entryPrice <= 0) {
            throw new IllegalArgumentException("Entry price must be positive");
        }

        double stopLossPercent = config.getStopLossPercent();
        return entryPrice * (1.0 - stopLossPercent / 100.0);
    }

    /**
     * Calculates stop loss based on technical level (e.g., below support).
     *
     * @param entryPrice Entry price
     * @param technicalLevel Support level or moving average
     * @return Stop loss price (with small buffer)
     */
    public double calculateTechnicalStopLoss(double entryPrice, double technicalLevel) {
        if (entryPrice <= 0 || technicalLevel <= 0) {
            throw new IllegalArgumentException("Prices must be positive");
        }
        if (technicalLevel >= entryPrice) {
            // If technical level is above entry, use percentage-based
            return calculateStopLoss(entryPrice);
        }

        // Add 0.5% buffer below technical level
        return technicalLevel * 0.995;
    }

    /**
     * Calculates profit targets based on risk-reward ratio.
     *
     * @param entryPrice Entry price
     * @param stopLoss Stop loss price
     * @param rewardRatio Reward to risk ratio (e.g., 2.0 for 2:1)
     * @return Target price
     */
    public double calculateTarget(double entryPrice, double stopLoss, double rewardRatio) {
        if (entryPrice <= 0 || stopLoss <= 0) {
            throw new IllegalArgumentException("Prices must be positive");
        }
        if (stopLoss >= entryPrice) {
            throw new IllegalArgumentException("Stop loss must be below entry price");
        }
        if (rewardRatio <= 0) {
            throw new IllegalArgumentException("Reward ratio must be positive");
        }

        double risk = entryPrice - stopLoss;
        return entryPrice + (risk * rewardRatio);
    }

    /**
     * Validates if a trade meets minimum reward-risk ratio.
     *
     * @param entryPrice Entry price
     * @param stopLoss Stop loss price
     * @param target Target price
     * @return true if trade meets minimum R:R ratio
     */
    public boolean meetsRiskRewardRatio(double entryPrice, double stopLoss, double target) {
        if (entryPrice <= 0 || stopLoss <= 0 || target <= 0) {
            return false;
        }
        if (stopLoss >= entryPrice || target <= entryPrice) {
            return false;
        }

        double risk = entryPrice - stopLoss;
        double reward = target - entryPrice;
        double ratio = reward / risk;

        return ratio >= config.getMinRewardRatio();
    }

    /**
     * Calculates reward-to-risk ratio.
     *
     * @param entryPrice Entry price
     * @param stopLoss Stop loss price
     * @param target Target price
     * @return Reward:Risk ratio
     */
    public double calculateRewardRiskRatio(double entryPrice, double stopLoss, double target) {
        if (entryPrice <= 0 || stopLoss <= 0 || target <= 0) {
            return 0.0;
        }
        if (stopLoss >= entryPrice || target <= entryPrice) {
            return 0.0;
        }

        double risk = entryPrice - stopLoss;
        double reward = target - entryPrice;
        return reward / risk;
    }

    /**
     * Validates portfolio-level risk constraints.
     *
     * @param portfolio Current portfolio
     * @param newPositionValue Value of new position to add
     * @return true if adding position doesn't violate risk limits
     */
    public boolean validatePortfolioRisk(Portfolio portfolio, double newPositionValue) {
        if (portfolio == null || newPositionValue <= 0) {
            return false;
        }

        double totalValue = portfolio.getTotalValue();
        double currentExposure = portfolio.getOpenPositionsValue();
        double newExposure = currentExposure + newPositionValue;

        // Check max total exposure
        double maxExposurePercent = config.getMaxTotalExposurePercent();
        double maxExposure = totalValue * (maxExposurePercent / 100.0);

        if (newExposure > maxExposure) {
            return false;
        }

        // Check max open positions
        int maxPositions = config.getMaxOpenPositions();
        if (portfolio.getOpenPositionsCount() >= maxPositions) {
            return false;
        }

        // Check single position limit
        double maxSinglePercent = config.getMaxSinglePositionPercent();
        double maxSingleValue = totalValue * (maxSinglePercent / 100.0);

        return newPositionValue <= maxSingleValue;
    }

    /**
     * Calculates trailing stop loss level.
     *
     * @param entryPrice Original entry price
     * @param currentPrice Current market price
     * @param initialStopLoss Initial stop loss
     * @return New trailing stop loss
     */
    public double calculateTrailingStop(double entryPrice, double currentPrice, double initialStopLoss) {
        if (entryPrice <= 0 || currentPrice <= 0 || initialStopLoss <= 0) {
            return initialStopLoss;
        }

        // Only trail if we're in profit
        if (currentPrice <= entryPrice) {
            return initialStopLoss;
        }

        double trailingPercent = config.getTrailingStopPercent();
        double trailingStop = currentPrice * (1.0 - trailingPercent / 100.0);

        // Trail only upward, never down
        return Math.max(trailingStop, initialStopLoss);
    }

    /**
     * Risk calculation result.
     */
    public static class RiskCalculation {
        private final double entryPrice;
        private final double stopLoss;
        private final double target1;
        private final double target2;
        private final int quantity;
        private final double positionValue;
        private final double riskAmount;
        private final double rewardRatio1;
        private final double rewardRatio2;
        private final boolean meetsMinRatio;
        private final boolean withinPortfolioLimits;

        public RiskCalculation(double entryPrice, double stopLoss, double target1, double target2,
                              int quantity, double positionValue, double riskAmount,
                              double rewardRatio1, double rewardRatio2,
                              boolean meetsMinRatio, boolean withinPortfolioLimits) {
            this.entryPrice = entryPrice;
            this.stopLoss = stopLoss;
            this.target1 = target1;
            this.target2 = target2;
            this.quantity = quantity;
            this.positionValue = positionValue;
            this.riskAmount = riskAmount;
            this.rewardRatio1 = rewardRatio1;
            this.rewardRatio2 = rewardRatio2;
            this.meetsMinRatio = meetsMinRatio;
            this.withinPortfolioLimits = withinPortfolioLimits;
        }

        public double getEntryPrice() { return entryPrice; }
        public double getStopLoss() { return stopLoss; }
        public double getTarget1() { return target1; }
        public double getTarget2() { return target2; }
        public int getQuantity() { return quantity; }
        public double getPositionValue() { return positionValue; }
        public double getRiskAmount() { return riskAmount; }
        public double getRewardRatio1() { return rewardRatio1; }
        public double getRewardRatio2() { return rewardRatio2; }
        public boolean meetsMinRatio() { return meetsMinRatio; }
        public boolean isWithinPortfolioLimits() { return withinPortfolioLimits; }

        public boolean isValid() {
            return meetsMinRatio && withinPortfolioLimits && quantity > 0;
        }

        @Override
        public String toString() {
            return String.format("RiskCalc[Entry=%.2f, SL=%.2f, T1=%.2f (%.1f:1), T2=%.2f (%.1f:1), Qty=%d, Risk=%.2f, Valid=%s]",
                    entryPrice, stopLoss, target1, rewardRatio1, target2, rewardRatio2,
                    quantity, riskAmount, isValid());
        }
    }

    /**
     * Performs complete risk calculation for a trade.
     *
     * @param portfolio Current portfolio
     * @param stock Stock to trade
     * @param entryPrice Proposed entry price
     * @param stopLoss Stop loss price
     * @return Complete risk calculation
     */
    public RiskCalculation calculateTrade(Portfolio portfolio, Stock stock, double entryPrice, double stopLoss) {
        // Calculate targets
        double target1 = calculateTarget(entryPrice, stopLoss, 2.0); // 2:1 R:R
        double target2 = calculateTarget(entryPrice, stopLoss, 3.0); // 3:1 R:R

        // Calculate position size
        int quantity = calculatePositionSize(portfolio.getTotalValue(), entryPrice, stopLoss);
        double positionValue = quantity * entryPrice;
        double riskAmount = quantity * (entryPrice - stopLoss);

        // Calculate reward ratios
        double rr1 = calculateRewardRiskRatio(entryPrice, stopLoss, target1);
        double rr2 = calculateRewardRiskRatio(entryPrice, stopLoss, target2);

        // Validate
        boolean meetsMinRatio = meetsRiskRewardRatio(entryPrice, stopLoss, target1);
        boolean withinLimits = validatePortfolioRisk(portfolio, positionValue);

        return new RiskCalculation(entryPrice, stopLoss, target1, target2,
                quantity, positionValue, riskAmount, rr1, rr2,
                meetsMinRatio, withinLimits);
    }

    /**
     * Calculates risk as percentage of entry price.
     *
     * @param entryPrice Entry price
     * @param stopLoss Stop loss price
     * @return Risk percentage
     */
    public double calculateRiskPercent(double entryPrice, double stopLoss) {
        if (entryPrice <= 0 || stopLoss <= 0) {
            return 0.0;
        }
        return ((entryPrice - stopLoss) / entryPrice) * 100.0;
    }

    /**
     * Calculates position value as percentage of portfolio.
     *
     * @param positionValue Value of position
     * @param portfolioValue Total portfolio value
     * @return Position percentage
     */
    public double calculatePositionPercent(double positionValue, double portfolioValue) {
        if (portfolioValue <= 0) {
            return 0.0;
        }
        return (positionValue / portfolioValue) * 100.0;
    }
}
