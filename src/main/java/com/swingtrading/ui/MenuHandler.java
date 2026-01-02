package com.swingtrading.ui;

import com.swingtrading.core.models.Portfolio;
import com.swingtrading.core.models.Position;
import com.swingtrading.core.models.Signal;
import com.swingtrading.core.models.Stock;
import com.swingtrading.data.repository.PortfolioRepository;
import com.swingtrading.service.PortfolioManager;
import com.swingtrading.service.SignalGenerator;
import com.swingtrading.service.StockScreener;
import com.swingtrading.util.ConfigManager;

import java.util.List;
import java.util.Map;
import java.util.Scanner;

/**
 * MenuHandler - Handles all menu actions and user commands.
 */
public class MenuHandler {

    private final Portfolio portfolio;
    private final PortfolioRepository repository;
    private final PortfolioManager portfolioManager;
    private final StockScreener stockScreener;
    private final SignalGenerator signalGenerator;
    private final ConfigManager config;
    private final DisplayFormatter formatter;
    private final Scanner scanner;

    // Cache for last screening results
    private StockScreener.ScreeningSummary lastScreeningSummary;
    private List<Signal> lastSignals;

    public MenuHandler(Portfolio portfolio, PortfolioRepository repository) {
        this.portfolio = portfolio;
        this.repository = repository;
        this.portfolioManager = new PortfolioManager(portfolio, repository);
        this.stockScreener = new StockScreener();
        this.signalGenerator = new SignalGenerator();
        this.config = ConfigManager.getInstance();
        this.formatter = new DisplayFormatter();
        this.scanner = new Scanner(System.in);
    }

    /**
     * Handles stock screening.
     */
    public void handleScreenStocks() {
        System.out.println("\n" + "═".repeat(60));
        System.out.println("STOCK SCREENING");
        System.out.println("═".repeat(60));

        try {
            // Get watchlist
            List<String> watchlist = config.getWatchlist();
            System.out.println("Watchlist: " + watchlist.size() + " stocks");
            System.out.println("Minimum Score: " + config.getMinScore());
            System.out.println();

            // Screen stocks
            lastScreeningSummary = stockScreener.screen(watchlist);

            // Display results
            System.out.println(stockScreener.formatSummary(lastScreeningSummary));

            // Offer to view details
            if (!lastScreeningSummary.getCandidates().isEmpty()) {
                System.out.println("\nOptions:");
                System.out.println("1. View stock details");
                System.out.println("2. Generate signals for top candidates");
                System.out.println("3. Back to main menu");

                String choice = readInput("Choose option (1-3)");
                switch (choice) {
                    case "1":
                        viewStockDetails();
                        break;
                    case "2":
                        generateSignalsFromScreening();
                        break;
                }
            }

        } catch (Exception e) {
            System.err.println("Error screening stocks: " + e.getMessage());
            e.printStackTrace();
        }

        waitForEnter();
    }

    /**
     * Views details for a specific stock.
     */
    private void viewStockDetails() {
        if (lastScreeningSummary == null || lastScreeningSummary.getCandidates().isEmpty()) {
            System.out.println("No screening results available.");
            return;
        }

        System.out.println("\nTop Candidates:");
        List<StockScreener.ScreeningResult> candidates = lastScreeningSummary.getCandidates();
        for (int i = 0; i < Math.min(candidates.size(), 10); i++) {
            StockScreener.ScreeningResult result = candidates.get(i);
            System.out.printf("%2d. %s (Score: %d)\n",
                    i + 1, result.getStock().getSymbol(), result.getScore());
        }

        String choice = readInput("\nEnter number to view details (or 0 to cancel)");
        try {
            int index = Integer.parseInt(choice) - 1;
            if (index >= 0 && index < candidates.size()) {
                StockScreener.ScreeningResult result = candidates.get(index);
                System.out.println(formatter.formatStockDetails(result));
            }
        } catch (NumberFormatException e) {
            System.out.println("Invalid input.");
        }
    }

    /**
     * Generates signals from screening results.
     */
    private void generateSignalsFromScreening() {
        if (lastScreeningSummary == null) {
            System.out.println("No screening results available. Run screening first.");
            return;
        }

        System.out.println("\n" + "═".repeat(60));
        System.out.println("GENERATING SIGNALS");
        System.out.println("═".repeat(60));

        // Get top candidates with entry signals
        List<StockScreener.ScreeningResult> withEntry =
                stockScreener.filterWithEntrySignals(lastScreeningSummary);

        if (withEntry.isEmpty()) {
            System.out.println("No stocks have entry signals at this time.");
            return;
        }

        System.out.println("Stocks with entry signals: " + withEntry.size());
        System.out.println();

        // Generate signals
        lastSignals = signalGenerator.generateSignals(
                withEntry.stream().map(r -> r.getStock()).toList(),
                portfolio
        );

        if (lastSignals.isEmpty()) {
            System.out.println("⚠ No valid signals generated (risk constraints not met).");
        } else {
            System.out.println("✓ Generated " + lastSignals.size() + " signal(s):");
            System.out.println();

            for (int i = 0; i < lastSignals.size(); i++) {
                Signal signal = lastSignals.get(i);
                System.out.println("[" + (i + 1) + "] " + signal.getSymbol() +
                        " - Score: " + signal.getScore());
                System.out.println("    " + signalGenerator.formatSignalSummary(signal));
                System.out.println();
            }

            // Offer to view GTT orders or open position
            handleSignalActions();
        }
    }

    /**
     * Handles actions on generated signals.
     */
    private void handleSignalActions() {
        System.out.println("Options:");
        System.out.println("1. View GTT orders for a signal");
        System.out.println("2. Open position from signal");
        System.out.println("3. Back to main menu");

        String choice = readInput("Choose option (1-3)");
        switch (choice) {
            case "1":
                viewGTTOrders();
                break;
            case "2":
                openPositionFromSignal();
                break;
        }
    }

    /**
     * Views GTT orders for a signal.
     */
    private void viewGTTOrders() {
        if (lastSignals == null || lastSignals.isEmpty()) {
            System.out.println("No signals available.");
            return;
        }

        System.out.println("\nAvailable Signals:");
        for (int i = 0; i < lastSignals.size(); i++) {
            System.out.printf("%d. %s\n", i + 1, lastSignals.get(i).getSymbol());
        }

        String choice = readInput("\nEnter number to view GTT orders (or 0 to cancel)");
        try {
            int index = Integer.parseInt(choice) - 1;
            if (index >= 0 && index < lastSignals.size()) {
                Signal signal = lastSignals.get(index);
                System.out.println("\n" + signalGenerator.formatGTTOrder(signal));
            }
        } catch (NumberFormatException e) {
            System.out.println("Invalid input.");
        }
    }

    /**
     * Opens a position from a signal.
     */
    private void openPositionFromSignal() {
        if (lastSignals == null || lastSignals.isEmpty()) {
            System.out.println("No signals available.");
            return;
        }

        System.out.println("\nAvailable Signals:");
        for (int i = 0; i < lastSignals.size(); i++) {
            System.out.printf("%d. %s (₹%.2f, Qty: %d)\n",
                    i + 1,
                    lastSignals.get(i).getSymbol(),
                    lastSignals.get(i).getEntryPrice(),
                    lastSignals.get(i).getRecommendedQuantity());
        }

        String choice = readInput("\nEnter number to open position (or 0 to cancel)");
        try {
            int index = Integer.parseInt(choice) - 1;
            if (index >= 0 && index < lastSignals.size()) {
                Signal signal = lastSignals.get(index);

                System.out.println("\n" + "═".repeat(60));
                System.out.println("CONFIRM POSITION");
                System.out.println("═".repeat(60));
                System.out.println("Symbol:   " + signal.getSymbol());
                System.out.println("Entry:    ₹" + String.format("%.2f", signal.getEntryPrice()));
                System.out.println("Quantity: " + signal.getRecommendedQuantity() + " shares");
                System.out.println("Value:    ₹" + String.format("%,.2f", signal.getPositionValue()));
                System.out.println("Stop Loss: ₹" + String.format("%.2f", signal.getStopLoss()));
                System.out.println("Target 1: ₹" + String.format("%.2f", signal.getTarget1()));
                System.out.println("Target 2: ₹" + String.format("%.2f", signal.getTarget2()));
                System.out.println("Risk:     ₹" + String.format("%,.2f", signal.getRiskAmount()));
                System.out.println("═".repeat(60));

                String confirm = readInput("Confirm open position? (y/n)");
                if (confirm.equalsIgnoreCase("y") || confirm.equalsIgnoreCase("yes")) {
                    boolean opened = portfolioManager.openPosition(signal);
                    if (opened) {
                        System.out.println("\n✓ Position opened successfully!");
                        System.out.println("Remember to set GTT orders in your broker platform.");
                    } else {
                        System.out.println("\n✗ Failed to open position (check constraints).");
                    }
                } else {
                    System.out.println("Position opening cancelled.");
                }
            }
        } catch (NumberFormatException e) {
            System.out.println("Invalid input.");
        }
    }

    /**
     * Handles viewing signals.
     */
    public void handleViewSignals() {
        System.out.println("\n" + "═".repeat(60));
        System.out.println("VIEW SIGNALS");
        System.out.println("═".repeat(60));

        if (lastSignals != null && !lastSignals.isEmpty()) {
            System.out.println("Showing last generated signals (" + lastSignals.size() + "):");
            System.out.println();

            for (int i = 0; i < lastSignals.size(); i++) {
                Signal signal = lastSignals.get(i);
                System.out.println("[" + (i + 1) + "] " + signalGenerator.formatSignalSummary(signal));
            }

            handleSignalActions();
        } else {
            System.out.println("No signals generated yet.");
            System.out.println("Run 'Screen Stocks' from the main menu to generate signals.");
        }

        waitForEnter();
    }

    /**
     * Handles portfolio overview.
     */
    public void handlePortfolioOverview() {
        System.out.println(portfolioManager.getSummary());
        System.out.println(portfolioManager.getPositionsReport());

        // Offer actions
        List<Position> openPositions = portfolio.getOpenPositions();
        if (!openPositions.isEmpty()) {
            System.out.println("\nOptions:");
            System.out.println("1. Check exit conditions");
            System.out.println("2. Update trailing stops");
            System.out.println("3. Close a position");
            System.out.println("4. Back to main menu");

            String choice = readInput("Choose option (1-4)");
            switch (choice) {
                case "1":
                    checkExitConditions();
                    break;
                case "2":
                    updateTrailingStops();
                    break;
                case "3":
                    closePosition();
                    break;
            }
        }

        waitForEnter();
    }

    /**
     * Checks exit conditions for all positions.
     */
    private void checkExitConditions() {
        System.out.println("\n" + "═".repeat(60));
        System.out.println("CHECKING EXIT CONDITIONS");
        System.out.println("═".repeat(60));

        List<Position> toExit = portfolioManager.checkExitConditions();

        if (toExit.isEmpty()) {
            System.out.println("✓ No positions require exiting at this time.");
        } else {
            System.out.println("⚠ " + toExit.size() + " position(s) triggered exit conditions.");
            System.out.println("Review your positions and consider exiting.");
        }
    }

    /**
     * Updates trailing stops for all positions.
     */
    private void updateTrailingStops() {
        System.out.println("\n" + "═".repeat(60));
        System.out.println("UPDATING TRAILING STOPS");
        System.out.println("═".repeat(60));

        portfolioManager.updateTrailingStops();
        System.out.println("✓ Trailing stops updated.");
    }

    /**
     * Closes a position.
     */
    private void closePosition() {
        List<Position> openPositions = portfolio.getOpenPositions();
        if (openPositions.isEmpty()) {
            System.out.println("No open positions to close.");
            return;
        }

        System.out.println("\nOpen Positions:");
        for (int i = 0; i < openPositions.size(); i++) {
            Position pos = openPositions.get(i);
            System.out.printf("%d. %s (%d shares @ ₹%.2f, Current: ₹%.2f, P&L: %s₹%.2f)\n",
                    i + 1,
                    pos.getSymbol(),
                    pos.getQuantity(),
                    pos.getEntryPrice(),
                    pos.getCurrentPrice(),
                    pos.getUnrealizedPnL() >= 0 ? "+" : "",
                    pos.getUnrealizedPnL());
        }

        String choice = readInput("\nEnter number to close (or 0 to cancel)");
        try {
            int index = Integer.parseInt(choice) - 1;
            if (index >= 0 && index < openPositions.size()) {
                Position pos = openPositions.get(index);

                String exitPrice = readInput("Enter exit price (or press Enter for current: ₹" +
                        String.format("%.2f", pos.getCurrentPrice()) + ")");
                double price = exitPrice.isEmpty() ? pos.getCurrentPrice() :
                        Double.parseDouble(exitPrice);

                String reason = readInput("Exit reason (e.g., STOP_LOSS, TARGET_1, MANUAL)");
                if (reason.isEmpty()) reason = "MANUAL";

                String confirm = readInput("Confirm close " + pos.getSymbol() +
                        " at ₹" + String.format("%.2f", price) + "? (y/n)");

                if (confirm.equalsIgnoreCase("y") || confirm.equalsIgnoreCase("yes")) {
                    portfolioManager.closePosition(pos.getSymbol(), price, reason);
                } else {
                    System.out.println("Close cancelled.");
                }
            }
        } catch (NumberFormatException e) {
            System.out.println("Invalid input.");
        }
    }

    /**
     * Handles updating prices.
     */
    public void handleUpdatePrices() {
        System.out.println("\n" + "═".repeat(60));
        System.out.println("UPDATE PRICES");
        System.out.println("═".repeat(60));

        try {
            Map<String, Double> prices = portfolioManager.updatePrices();

            if (prices.isEmpty()) {
                System.out.println("No open positions to update.");
            } else {
                System.out.println("✓ Updated prices for " + prices.size() + " position(s)");
                System.out.println("\nUpdated Prices:");
                prices.forEach((symbol, price) ->
                        System.out.printf("  %s: ₹%.2f\n", symbol, price));

                // Automatically check exit conditions after update
                System.out.println("\nChecking exit conditions...");
                portfolioManager.checkExitConditions();
            }
        } catch (Exception e) {
            System.err.println("Error updating prices: " + e.getMessage());
        }

        waitForEnter();
    }

    /**
     * Handles performance report.
     */
    public void handlePerformanceReport() {
        System.out.println("\n" + "═".repeat(60));
        System.out.println("PERFORMANCE REPORT");
        System.out.println("═".repeat(60));

        System.out.println(portfolioManager.getSummary());

        // Show closed trades detail
        List<Position> closedPositions = portfolio.getClosedPositions();
        if (!closedPositions.isEmpty()) {
            System.out.println("\nCLOSED TRADES HISTORY");
            System.out.println("─".repeat(80));
            System.out.println(String.format("%-12s │ %9s │ %9s │ %10s │ %10s │ %s",
                    "Symbol", "Entry", "Exit", "P&L", "P&L %", "Reason"));
            System.out.println("─".repeat(80));

            for (Position pos : closedPositions) {
                String pnl = String.format("%s₹%.2f",
                        pos.getRealizedPnL() >= 0 ? "+" : "",
                        pos.getRealizedPnL());
                String pnlPercent = String.format("%s%.2f%%",
                        pos.getPnLPercent() >= 0 ? "+" : "",
                        pos.getPnLPercent());

                System.out.printf("%-12s │ ₹%7.2f │ ₹%7.2f │ %10s │ %10s │ %s\n",
                        pos.getSymbol(),
                        pos.getEntryPrice(),
                        pos.getExitPrice(),
                        pnl,
                        pnlPercent,
                        pos.getExitReason());
            }
            System.out.println("─".repeat(80));
        }

        waitForEnter();
    }

    /**
     * Handles settings view/modification.
     */
    public void handleSettings() {
        System.out.println("\n" + "═".repeat(60));
        System.out.println("SETTINGS");
        System.out.println("═".repeat(60));

        config.printConfig();

        System.out.println("\nNote: To modify settings, edit data/config.properties");
        System.out.println("and restart the application.");

        waitForEnter();
    }

    /**
     * Handles help display.
     */
    public void handleHelp() {
        System.out.println("\n" + "═".repeat(60));
        System.out.println("HELP & USAGE GUIDE");
        System.out.println("═".repeat(60));

        System.out.println("\n1. SCREEN STOCKS");
        System.out.println("   Scans your watchlist and ranks stocks by technical score (0-100).");
        System.out.println("   Stocks with score >= 70 are considered good candidates.");
        System.out.println("   Uses: RSI, MACD, Moving Averages, Bollinger Bands");

        System.out.println("\n2. VIEW SIGNALS");
        System.out.println("   Shows generated buy signals with entry/exit prices.");
        System.out.println("   Each signal includes GTT order specifications for Zerodha Kite.");

        System.out.println("\n3. PORTFOLIO OVERVIEW");
        System.out.println("   View your current positions, P&L, and performance metrics.");
        System.out.println("   Shows: Total value, open positions, realized/unrealized P&L");

        System.out.println("\n4. UPDATE PRICES");
        System.out.println("   Refreshes current prices for all open positions.");
        System.out.println("   Automatically checks if any exit conditions are met.");

        System.out.println("\n5. PERFORMANCE REPORT");
        System.out.println("   Detailed report with win rate, avg win/loss, expectancy.");
        System.out.println("   Shows history of closed trades.");

        System.out.println("\n6. SETTINGS");
        System.out.println("   View current configuration (budget, risk %, indicators).");
        System.out.println("   Edit data/config.properties to modify settings.");

        System.out.println("\n" + "═".repeat(60));
        System.out.println("KEY CONCEPTS");
        System.out.println("═".repeat(60));

        System.out.println("\n• RISK MANAGEMENT:");
        System.out.println("  - 2% portfolio risk per trade");
        System.out.println("  - Position size calculated based on stop-loss distance");
        System.out.println("  - Maximum 5 open positions, 20% per position");

        System.out.println("\n• GTT ORDERS (Good Till Triggered):");
        System.out.println("  1. Entry: Buy at specified price");
        System.out.println("  2. Target 1: Sell 50% at 2:1 R:R");
        System.out.println("  3. Target 2: Sell 50% at 3:1 R:R");
        System.out.println("  4. Stop Loss: Protect capital (exit all)");

        System.out.println("\n• ENTRY CONDITIONS (ALL must be true):");
        System.out.println("  - MACD bullish crossover OR positive histogram growing");
        System.out.println("  - Price above 20-day SMA");
        System.out.println("  - RSI between 40-70 (building momentum)");
        System.out.println("  - 20-day SMA above 50-day SMA (uptrend)");

        System.out.println("\n⚠  DISCLAIMER:");
        System.out.println("   This tool is for EDUCATIONAL PURPOSES ONLY.");
        System.out.println("   It is NOT financial advice. Always do your own research.");
        System.out.println("   Past performance does not guarantee future results.");

        waitForEnter();
    }

    /**
     * Reads user input.
     */
    private String readInput(String prompt) {
        System.out.print("\n" + prompt + ": ");
        return scanner.nextLine().trim();
    }

    /**
     * Waits for Enter key.
     */
    private void waitForEnter() {
        System.out.print("\nPress Enter to continue...");
        scanner.nextLine();
    }

    /**
     * Cleanup resources.
     */
    public void cleanup() {
        stockScreener.close();
        portfolioManager.close();
    }
}
