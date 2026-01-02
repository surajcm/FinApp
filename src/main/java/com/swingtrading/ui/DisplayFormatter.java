package com.swingtrading.ui;

import com.swingtrading.core.strategy.TechnicalStrategy;
import com.swingtrading.service.StockScreener;

/**
 * DisplayFormatter - Utility class for formatting console output.
 */
public class DisplayFormatter {

    /**
     * Formats stock details for display.
     */
    public String formatStockDetails(StockScreener.ScreeningResult result) {
        StringBuilder details = new StringBuilder();

        details.append("\n").append("═".repeat(60)).append("\n");
        details.append("STOCK DETAILS: ").append(result.getStock().getSymbol()).append("\n");
        details.append("═".repeat(60)).append("\n");

        // Basic info
        details.append("Name:          ").append(result.getStock().getName()).append("\n");
        details.append("Current Price: ₹").append(String.format("%.2f", result.getStock().getCurrentPrice())).append("\n");
        details.append("Score:         ").append(result.getScore()).append("/100\n");
        details.append("Signal:        ").append(result.getAnalysis().getSignalStrength()).append("\n");
        details.append("\n");

        // Technical Analysis
        details.append("TECHNICAL INDICATORS:\n");
        details.append("─".repeat(60)).append("\n");

        TechnicalStrategy.AnalysisResult analysis = result.getAnalysis();

        // RSI
        details.append("RSI (14):      ").append(String.format("%.2f", analysis.getRSI().getRSI()));
        details.append(" [").append(analysis.getRSI().getSignal()).append("]\n");

        // MACD
        details.append("MACD:          ").append(String.format("%.4f", analysis.getMACD().getMacd()));
        details.append(" [").append(analysis.getMACD().getMacdSignal()).append("]\n");
        details.append("  Signal Line: ").append(String.format("%.4f", analysis.getMACD().getSignal())).append("\n");
        details.append("  Histogram:   ").append(String.format("%.4f", analysis.getMACD().getHistogram()));
        details.append(analysis.getMACD().isBullish() ? " ↑" : (analysis.getMACD().isBearish() ? " ↓" : " →")).append("\n");

        // Moving Averages
        details.append("20-day SMA:    ₹").append(String.format("%.2f", analysis.getMA().getShortMA()));
        details.append(" [Price ").append(analysis.getMA().isPriceAboveShortMA() ? "above ✓" : "below").append("]\n");
        details.append("50-day SMA:    ₹").append(String.format("%.2f", analysis.getMA().getLongMA()));
        details.append(" [Price ").append(analysis.getMA().isPriceAboveLongMA() ? "above ✓" : "below").append("]\n");

        // Bollinger Bands
        details.append("Bollinger:     %B=").append(String.format("%.2f", analysis.getBB().getPercentB()));
        details.append(" [").append(analysis.getBB().getSignal()).append("]\n");
        details.append("  Upper:       ₹").append(String.format("%.2f", analysis.getBB().getUpperBand())).append("\n");
        details.append("  Middle:      ₹").append(String.format("%.2f", analysis.getBB().getMiddleBand())).append("\n");
        details.append("  Lower:       ₹").append(String.format("%.2f", analysis.getBB().getLowerBand())).append("\n");

        details.append("─".repeat(60)).append("\n");

        // Summary
        details.append("\nRECOMMENDATION:\n");
        details.append(result.getReason()).append("\n");

        if (analysis.hasEntrySignal()) {
            details.append("\n✓ Entry signal detected! Consider this stock for buying.\n");
        } else {
            details.append("\n⚠ No entry signal. Wait for better conditions.\n");
        }

        details.append("═".repeat(60)).append("\n");

        return details.toString();
    }

    /**
     * Formats a table row with alignment.
     */
    public String formatTableRow(String[] columns, int[] widths) {
        StringBuilder row = new StringBuilder();
        for (int i = 0; i < columns.length; i++) {
            row.append(padRight(columns[i], widths[i]));
            if (i < columns.length - 1) {
                row.append(" │ ");
            }
        }
        return row.toString();
    }

    /**
     * Pads string to the right.
     */
    private String padRight(String s, int n) {
        if (s.length() >= n) {
            return s.substring(0, n);
        }
        return String.format("%-" + n + "s", s);
    }

    /**
     * Pads string to the left.
     */
    private String padLeft(String s, int n) {
        if (s.length() >= n) {
            return s.substring(0, n);
        }
        return String.format("%" + n + "s", s);
    }

    /**
     * Creates a horizontal line.
     */
    public String horizontalLine(int length) {
        return "─".repeat(length);
    }

    /**
     * Creates a horizontal line with character.
     */
    public String horizontalLine(int length, String character) {
        return character.repeat(length);
    }

    /**
     * Formats a price with currency symbol.
     */
    public String formatPrice(double price) {
        return "₹" + String.format("%,.2f", price);
    }

    /**
     * Formats a percentage.
     */
    public String formatPercent(double percent) {
        String sign = percent >= 0 ? "+" : "";
        return sign + String.format("%.2f%%", percent);
    }

    /**
     * Formats P&L with color indication (text only).
     */
    public String formatPnL(double pnl) {
        String sign = pnl >= 0 ? "+" : "";
        String indicator = pnl >= 0 ? "✓" : "✗";
        return sign + formatPrice(pnl) + " " + indicator;
    }

    /**
     * Creates a progress bar.
     */
    public String progressBar(double percentage, int width) {
        int filled = (int) ((percentage / 100.0) * width);
        int empty = width - filled;

        StringBuilder bar = new StringBuilder();
        bar.append("[");
        bar.append("█".repeat(Math.max(0, filled)));
        bar.append("░".repeat(Math.max(0, empty)));
        bar.append("]");
        bar.append(" ").append(String.format("%.1f%%", percentage));

        return bar.toString();
    }

    /**
     * Formats a centered title.
     */
    public String centeredTitle(String title, int width) {
        int padding = (width - title.length()) / 2;
        return " ".repeat(Math.max(0, padding)) + title;
    }

    /**
     * Formats a box around text.
     */
    public String textBox(String text, int width) {
        StringBuilder box = new StringBuilder();
        box.append("┌").append("─".repeat(width - 2)).append("┐\n");
        box.append("│ ").append(padRight(text, width - 4)).append(" │\n");
        box.append("└").append("─".repeat(width - 2)).append("┘");
        return box.toString();
    }
}
