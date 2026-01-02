package com.swingtrading.ui;

import com.swingtrading.core.models.Portfolio;
import com.swingtrading.data.repository.PortfolioRepository;
import com.swingtrading.util.ConfigManager;

import java.util.Scanner;

/**
 * Console UI - Main interactive interface for the Swing Trading Assistant.
 * Provides menu-driven navigation and user interaction.
 */
public class ConsoleUI {

    private final MenuHandler menuHandler;
    private final Scanner scanner;
    private final ConfigManager config;
    private boolean running;

    public ConsoleUI(Portfolio portfolio, PortfolioRepository repository) {
        this.menuHandler = new MenuHandler(portfolio, repository);
        this.scanner = new Scanner(System.in);
        this.config = ConfigManager.getInstance();
        this.running = true;
    }

    /**
     * Starts the main UI loop.
     */
    public void start() {
        printWelcome();

        while (running) {
            try {
                displayMainMenu();
                String choice = readInput("Select option");

                if (!processChoice(choice)) {
                    System.out.println("Invalid choice. Please try again.");
                }

            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.out.println("Press Enter to continue...");
                scanner.nextLine();
            }
        }

        cleanup();
    }

    /**
     * Displays the main menu.
     */
    private void displayMainMenu() {
        System.out.println("\n" + "═".repeat(60));
        System.out.println("MAIN MENU");
        System.out.println("═".repeat(60));
        System.out.println("1. Screen Stocks          - Scan and rank stocks by technical score");
        System.out.println("2. View Signals           - See generated buy/sell signals");
        System.out.println("3. Portfolio Overview     - View positions and performance");
        System.out.println("4. Update Prices          - Refresh current prices for positions");
        System.out.println("5. Performance Report     - Detailed performance metrics");
        System.out.println("6. Settings               - View/modify configuration");
        System.out.println("7. Help                   - Show help and usage guide");
        System.out.println("8. Exit                   - Exit application");
        System.out.println("═".repeat(60));
    }

    /**
     * Processes user menu choice.
     */
    private boolean processChoice(String choice) {
        switch (choice.trim()) {
            case "1":
                menuHandler.handleScreenStocks();
                return true;

            case "2":
                menuHandler.handleViewSignals();
                return true;

            case "3":
                menuHandler.handlePortfolioOverview();
                return true;

            case "4":
                menuHandler.handleUpdatePrices();
                return true;

            case "5":
                menuHandler.handlePerformanceReport();
                return true;

            case "6":
                menuHandler.handleSettings();
                return true;

            case "7":
                menuHandler.handleHelp();
                return true;

            case "8":
                return handleExit();

            default:
                return false;
        }
    }

    /**
     * Handles application exit.
     */
    private boolean handleExit() {
        System.out.println("\n" + "═".repeat(60));
        String confirm = readInput("Are you sure you want to exit? (y/n)");

        if (confirm.equalsIgnoreCase("y") || confirm.equalsIgnoreCase("yes")) {
            System.out.println("\nThank you for using Swing Trading Assistant!");
            System.out.println("Remember: This is for educational purposes only.");
            System.out.println("Always do your own research before trading.");
            System.out.println("\nGoodbye!");
            running = false;
            return true;
        }

        System.out.println("Exit cancelled.");
        return true;
    }

    /**
     * Reads user input with prompt.
     */
    public String readInput(String prompt) {
        System.out.print("\n" + prompt + ": ");
        return scanner.nextLine().trim();
    }

    /**
     * Waits for user to press Enter.
     */
    public void waitForEnter() {
        System.out.print("\nPress Enter to continue...");
        scanner.nextLine();
    }

    /**
     * Prints welcome banner.
     */
    private void printWelcome() {
        System.out.println("\n\n");
        System.out.println("╔═══════════════════════════════════════════════════════════╗");
        System.out.println("║                                                           ║");
        System.out.println("║          SWING TRADING ASSISTANT v1.0.0                   ║");
        System.out.println("║                                                           ║");
        System.out.println("║     Technical Analysis & Risk Management for NSE/BSE      ║");
        System.out.println("║                                                           ║");
        System.out.println("╚═══════════════════════════════════════════════════════════╝");
        System.out.println();
        System.out.println("Welcome! This application helps you with swing trading decisions");
        System.out.println("using technical analysis and risk management.");
        System.out.println();
        System.out.println("⚠  DISCLAIMER: For educational purposes only. Not financial advice.");
        System.out.println("   Always do your own research before making trading decisions.");
        System.out.println();
        System.out.println("Portfolio: ₹" + String.format("%,.2f", config.getBudget()));
        System.out.println("Risk per Trade: " + config.getRiskPerTradePercent() + "%");
        System.out.println("Max Open Positions: " + config.getMaxOpenPositions());
    }

    /**
     * Cleanup resources.
     */
    private void cleanup() {
        menuHandler.cleanup();
        scanner.close();
    }

    /**
     * Gets the scanner (for MenuHandler access).
     */
    public Scanner getScanner() {
        return scanner;
    }
}
