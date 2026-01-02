# Quick Start Guide - Swing Trading Assistant

This guide will help you get up and running with the Swing Trading Assistant.

## Prerequisites

Before you begin, ensure you have:
- ✅ Java 17 or higher installed
- ✅ Maven 3.6+ installed
- ✅ Command line/terminal access

### Verify Installation

```bash
java -version    # Should show Java 17 or higher
mvn -version     # Should show Maven 3.6+
```

## Installation

### 1. Navigate to Project Directory

```bash
cd /Users/A-3133/workspace/personal/FinApp
```

### 2. Build the Project

```bash
mvn clean compile
```

Expected output:
```
[INFO] BUILD SUCCESS
[INFO] Total time: ~6 seconds
```

### 3. Run the Application

```bash
mvn exec:java -Dexec.mainClass="com.swingtrading.Main"
```

Expected output:
```
╔═══════════════════════════════════════════════════════════╗
║          SWING TRADING ASSISTANT v1.0.0                 ║
║     Technical Analysis & Risk Management for NSE/BSE     ║
╚═══════════════════════════════════════════════════════════╝

Created default configuration file: data/config.properties
Configuration loaded successfully.
Creating new portfolio with budget: ₹100000.00
Portfolio saved successfully.

Portfolio initialized:
Portfolio[Total Value: 100000.00, Cash: 100000.00, Open Positions: 0, P&L: 0.00 (0.00%)]
```

## Configuration

### Default Configuration (data/config.properties)

The application auto-creates a configuration file with these defaults:

```properties
# Your trading budget
app.budget=100000                 # ₹100,000

# Risk management
app.risk_per_trade_percent=2.0   # Risk 2% per trade
app.max_open_positions=5          # Max 5 concurrent positions
app.max_single_position_percent=20  # Max 20% in one stock

# Default stocks to monitor
data.default_watchlist=RELIANCE.NS,TCS.NS,INFY.NS,HDFCBANK.NS,ICICIBANK.NS,HINDUNILVR.NS,ITC.NS,SBIN.NS,BHARTIARTL.NS,KOTAKBANK.NS
```

### Customizing Configuration

Edit `data/config.properties` to customize:

1. **Change Your Budget:**
   ```properties
   app.budget=200000  # Set to your actual capital
   ```

2. **Adjust Risk:**
   ```properties
   app.risk_per_trade_percent=1.5  # More conservative (1.5%)
   ```

3. **Modify Watchlist:**
   ```properties
   data.default_watchlist=TATAMOTORS.NS,MARUTI.NS,M&M.NS
   ```

4. **Technical Indicator Settings:**
   ```properties
   indicator.rsi_period=14          # RSI lookback period
   indicator.rsi_oversold=30        # Buy threshold
   indicator.rsi_overbought=70      # Sell threshold
   indicator.macd_fast=12           # MACD fast EMA
   indicator.macd_slow=26           # MACD slow EMA
   indicator.sma_short=20           # Short moving average
   indicator.sma_long=50            # Long moving average
   ```

## Understanding Your Portfolio

### Portfolio File (data/portfolio.json)

Your portfolio is automatically saved to `data/portfolio.json`:

```json
{
  "initialCash": 100000.0,
  "cash": 100000.0,
  "openPositions": [],
  "closedPositions": []
}
```

This file tracks:
- Initial capital
- Current cash available
- Open positions (stocks you're holding)
- Closed positions (trading history)

**Note:** Do not manually edit this file. The application manages it automatically.

## Project Structure

```
FinApp/
├── data/                           # Your data (auto-created)
│   ├── config.properties          # Your settings
│   ├── portfolio.json             # Your portfolio
│   └── cache/                     # Cached stock data (Phase 2+)
├── src/                           # Source code
├── target/                        # Build output
├── pom.xml                        # Maven configuration
├── README.md                      # Complete documentation
├── IMPLEMENTATION_PLAN.md         # Technical plan
├── PROJECT_STATUS.md             # Development status
└── QUICKSTART.md                 # This file
```

## What Works Now (Phase 1)

✅ **Portfolio Management**
- Create and load portfolio
- Track cash and positions
- Save/load from JSON

✅ **Configuration**
- Auto-creates default settings
- Customizable parameters
- Type-safe configuration access

✅ **Domain Models**
- Stock data structures
- Position tracking
- Signal representation
- Portfolio management

## What's Coming Next (Phase 2+)

⏳ **Stock Data Fetching**
- Yahoo Finance integration
- Real-time/daily price data
- Automatic caching

⏳ **Technical Analysis**
- RSI, MACD, Moving Averages
- Bollinger Bands
- Signal generation

⏳ **Stock Screening**
- Multi-factor scoring
- Automatic stock discovery
- Entry/exit signals

⏳ **Interactive Console UI**
- Menu-driven interface
- Signal recommendations
- GTT order generation

## Common Commands

### Build and Test
```bash
# Clean build
mvn clean compile

# Run application
mvn exec:java -Dexec.mainClass="com.swingtrading.Main"

# Create executable JAR
mvn clean package

# Run the JAR
java -jar target/swing-trading-assistant-1.0.0.jar
```

### View Your Data
```bash
# View configuration
cat data/config.properties

# View portfolio
cat data/portfolio.json

# Check data directory
ls -lah data/
```

## Directory Locations

### Configuration & Data
```
/Users/A-3133/workspace/personal/FinApp/data/
```

### Source Code
```
/Users/A-3133/workspace/personal/FinApp/src/main/java/com/swingtrading/
```

### Build Output
```
/Users/A-3133/workspace/personal/FinApp/target/
```

## Understanding NSE Stock Symbols

When adding stocks to your watchlist, use NSE format:

- **Format:** `SYMBOL.NS` for NSE stocks
- **Examples:**
  - RELIANCE.NS (Reliance Industries)
  - TCS.NS (Tata Consultancy Services)
  - INFY.NS (Infosys)
  - HDFCBANK.NS (HDFC Bank)
  - ICICIBANK.NS (ICICI Bank)

- **BSE Format:** `SYMBOL.BO` (alternative)
  - RELIANCE.BO
  - TCS.BO

## Troubleshooting

### Build Fails

**Problem:** Maven build fails
```
[ERROR] Failed to execute goal...
```

**Solution:**
1. Verify Java 17+ is installed: `java -version`
2. Verify Maven is installed: `mvn -version`
3. Clean and rebuild: `mvn clean compile`

### Configuration Not Found

**Problem:** Application can't find config
```
Error loading configuration...
```

**Solution:**
- Configuration auto-creates on first run
- Ensure you have write permissions in the directory
- Check that `data/` directory is writable

### Portfolio File Corrupted

**Problem:** Can't load portfolio
```
Error loading portfolio...
```

**Solution:**
1. Backup current file: `cp data/portfolio.json data/portfolio.backup`
2. Delete corrupted file: `rm data/portfolio.json`
3. Restart application (creates fresh portfolio)

## Getting Help

### Documentation
- **README.md** - Complete project documentation
- **IMPLEMENTATION_PLAN.md** - Technical specifications
- **PROJECT_STATUS.md** - Current development status
- **QUICKSTART.md** - This file

### Code Documentation
All Java classes have detailed comments explaining:
- Purpose and responsibilities
- Method parameters and return values
- Usage examples

Example:
```bash
# View ConfigManager documentation
cat src/main/java/com/swingtrading/util/ConfigManager.java
```

## Next Steps

### For Users
1. ✅ Install and run the application
2. ⏳ Wait for Phase 2 (data fetching) to be implemented
3. ⏳ Configure your watchlist with stocks you want to monitor
4. ⏳ Start screening for signals

### For Developers
1. ✅ Review README.md for project overview
2. ✅ Review IMPLEMENTATION_PLAN.md for technical details
3. ✅ Check PROJECT_STATUS.md for current phase
4. ⏳ Proceed with Phase 2 implementation

## Important Notes

### ⚠️ Current Limitations
- **No data fetching yet** - Phase 2 will add this
- **No technical indicators** - Phase 3 will implement
- **No signal generation** - Phase 4 will add this
- **No interactive UI** - Phase 7 will implement

### ⚠️ Disclaimer
This application is for **educational purposes only**:
- Not financial advice
- Stock trading involves risk
- Test thoroughly before any real trading
- You are responsible for all trading decisions

## Example Workflow (When Complete)

```
1. Launch application
   → mvn exec:java

2. Screen stocks
   → Select "1. Screen Stocks" from menu
   → View top scoring stocks

3. View signals
   → Select stock for detailed analysis
   → See entry price, stop loss, targets
   → Get GTT order specifications

4. Add position (manual or from signal)
   → Application calculates position size
   → Tracks P&L automatically

5. Monitor portfolio
   → View all positions
   → Check performance
   → Update prices

6. Close positions
   → Manual close or automatic on signals
   → Track trading history
   → View performance metrics
```

## Support & Feedback

This is an active development project. Current phase: **Phase 1 Complete**

For technical questions:
- Review source code comments
- Check documentation files
- Review implementation plan

---

**Happy Trading!** 📈

Remember: Always paper trade and backtest before using real capital.

---

**Last Updated:** January 1, 2026
**Version:** 1.0.0 (Phase 1)
