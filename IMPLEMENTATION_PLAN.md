# Swing Trading Assistant - Implementation Plan

## Overview
Java console application for swing trading Indian stocks (NSE/BSE) using technical analysis with 3-7 day holding periods.

## 1. Data Sources (Free APIs for Indian Market)

### Primary Data Source: Yahoo Finance
- **Library**: YahooFinanceAPI (or custom HTTP client)
- **Coverage**: NSE/BSE stocks (append `.NS` for NSE, `.BO` for BSE)
- **Data Available**: Historical OHLCV data, current quotes
- **Rate Limits**: Reasonable for personal use
- **Example**: `RELIANCE.NS`, `TCS.BO`

### Alternative/Supplementary Sources:
- **Alpha Vantage** (500 requests/day free)
- **NSE India Website** (web scraping as fallback)
- **Twelve Data** (800 requests/day free tier)

### Data Strategy:
- Fetch daily OHLCV data for last 100 days for technical analysis
- Cache data locally to minimize API calls
- Update data once daily (after market close at 3:30 PM IST)

## 2. Architecture Design

### High-Level Components

```
┌─────────────────────────────────────────────────────────┐
│                    Console UI Layer                      │
│  (Main Menu, Input/Output, Display Results)             │
└────────────────────┬────────────────────────────────────┘
                     │
┌────────────────────┴────────────────────────────────────┐
│                  Application Layer                       │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  │
│  │   Stock      │  │   Signal     │  │  Portfolio   │  │
│  │  Screener    │  │  Generator   │  │   Manager    │  │
│  └──────────────┘  └──────────────┘  └──────────────┘  │
└────────────────────┬────────────────────────────────────┘
                     │
┌────────────────────┴────────────────────────────────────┐
│                    Core Layer                            │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  │
│  │  Technical   │  │     Risk     │  │    Data      │  │
│  │  Indicators  │  │  Management  │  │   Service    │  │
│  └──────────────┘  └──────────────┘  └──────────────┘  │
└────────────────────┬────────────────────────────────────┘
                     │
┌────────────────────┴────────────────────────────────────┐
│                   Data Layer                             │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  │
│  │  API Client  │  │    Cache     │  │  Portfolio   │  │
│  │              │  │   Manager    │  │   Storage    │  │
│  └──────────────┘  └──────────────┘  └──────────────┘  │
└─────────────────────────────────────────────────────────┘
```

## 3. Package Structure

```
src/main/java/com/swingtrading/
├── Main.java
├── ui/
│   ├── ConsoleUI.java
│   ├── MenuHandler.java
│   └── DisplayFormatter.java
├── service/
│   ├── StockScreener.java
│   ├── SignalGenerator.java
│   ├── PortfolioManager.java
│   └── RiskManager.java
├── core/
│   ├── indicators/
│   │   ├── RSI.java
│   │   ├── MACD.java
│   │   ├── MovingAverage.java
│   │   └── BollingerBands.java
│   ├── models/
│   │   ├── Stock.java
│   │   ├── OHLCV.java
│   │   ├── Signal.java
│   │   ├── Position.java
│   │   └── Portfolio.java
│   └── strategy/
│       ├── TechnicalStrategy.java
│       └── EntryExitCriteria.java
├── data/
│   ├── api/
│   │   ├── YahooFinanceClient.java
│   │   └── MarketDataAPI.java
│   ├── cache/
│   │   └── DataCache.java
│   └── repository/
│       ├── PortfolioRepository.java
│       └── FileBasedRepository.java
└── util/
    ├── ConfigManager.java
    └── DateUtils.java

data/
├── cache/
│   └── stock_data/
├── portfolio.json
└── config.properties
```

## 4. Technical Indicators Implementation

### RSI (Relative Strength Index)
```
Period: 14 days
Calculation:
  RS = Average Gain / Average Loss
  RSI = 100 - (100 / (1 + RS))
Signals:
  - Oversold: RSI < 30 (potential buy)
  - Overbought: RSI > 70 (potential sell)
  - Divergence: Price vs RSI trend
```

### MACD (Moving Average Convergence Divergence)
```
Fast EMA: 12 days
Slow EMA: 26 days
Signal Line: 9-day EMA of MACD
Calculation:
  MACD = EMA(12) - EMA(26)
  Signal = EMA(MACD, 9)
Signals:
  - Bullish Crossover: MACD crosses above signal
  - Bearish Crossover: MACD crosses below signal
```

### Moving Averages
```
SMA (Simple Moving Average):
  - Short: 20 days
  - Long: 50 days
EMA (Exponential Moving Average):
  - 20 days for trend confirmation
Signals:
  - Golden Cross: 20 SMA crosses above 50 SMA (bullish)
  - Death Cross: 20 SMA crosses below 50 SMA (bearish)
  - Price above/below moving average
```

### Bollinger Bands
```
Period: 20 days
Standard Deviation: 2
Calculation:
  Middle Band = 20-day SMA
  Upper Band = Middle + (2 × σ)
  Lower Band = Middle - (2 × σ)
Signals:
  - Price near lower band: potential buy
  - Price near upper band: potential sell
  - Band squeeze: volatility breakout expected
```

## 5. Stock Screening Algorithm

### Universe Selection
- Start with Nifty 50 or Nifty 200 stocks (liquid, high volume)
- Configurable watchlist in config file

### Screening Criteria (Multi-Factor)
1. **Liquidity Filter**
   - Average daily volume > 100,000 shares
   - Minimum price > ₹50 (avoid penny stocks)

2. **Trend Filter**
   - Price above 20-day SMA (uptrend for longs)
   - 20-day SMA above 50-day SMA (strong trend)

3. **Momentum Filter**
   - RSI between 40-60 (not extreme, but building momentum)
   - MACD histogram positive and growing

4. **Volatility Filter**
   - Bollinger Band width in acceptable range (not too tight/wide)
   - Average True Range (ATR) for volatility assessment

### Scoring System
```java
Score Calculation (0-100):
  - RSI Score: 20 points (optimal 45-55)
  - MACD Score: 25 points (bullish crossover + positive histogram)
  - MA Score: 25 points (golden cross, price position)
  - Volume Score: 15 points (above average volume)
  - BB Score: 15 points (position in bands)

Stocks scoring > 70 = Strong candidates
Stocks scoring 50-70 = Moderate candidates
```

## 6. Entry/Exit Signal Generation

### Entry Signal Conditions (ALL must be true)
1. **Primary**: MACD bullish crossover in last 3 days
2. **Confirmation**: Price above 20-day SMA
3. **Momentum**: RSI > 40 and < 70
4. **Volume**: Above 20-day average volume
5. **Trend**: 20-day SMA > 50-day SMA

### Entry Price Recommendation
```
Conservative: Current price
Aggressive: Limit order at 1% below current price
```

### Exit Signal Types

#### Profit Target
```
Target 1 (50% position): Entry + (2 × Risk)
Target 2 (50% position): Entry + (3 × Risk)

Example:
  Entry: ₹1000
  Stop Loss: ₹980 (2% = ₹20 risk)
  Target 1: ₹1040 (2:1 reward)
  Target 2: ₹1060 (3:1 reward)
```

#### Stop Loss
```
Technical Stop: Below recent swing low or 20-day SMA
Percentage Stop: 2-3% below entry (configurable)
Trailing Stop: Move to breakeven after 1.5× risk achieved
```

#### Exit Conditions (Sell signal)
1. **Target Hit**: Price reaches profit target
2. **Stop Loss Hit**: Price breaks below stop loss
3. **Technical Exit**: MACD bearish crossover + RSI > 70
4. **Time-based**: Holding period > 7 days with no progress
5. **Breakdown**: Price breaks below 50-day SMA with volume

### GTT Order Generation
```
Output format for Zerodha Kite:
  Stock: RELIANCE.NS
  Entry Type: LIMIT/MARKET
  Entry Price: ₹2450.00
  Quantity: 20 shares
  Target 1: ₹2490.00 (Sell 10 shares)
  Target 2: ₹2530.00 (Sell 10 shares)
  Stop Loss: ₹2415.00 (Sell all)
```

## 7. Risk Management Calculations

### Position Sizing (Based on Budget)
```
Formula:
  Risk per Trade = Budget × Risk Percentage (1-2%)
  Position Size = Risk per Trade / (Entry Price - Stop Loss)

Example:
  Budget: ₹100,000
  Risk: 2% = ₹2,000
  Entry: ₹1,000
  Stop Loss: ₹980 (2% = ₹20 per share)
  Shares to Buy: ₹2,000 / ₹20 = 100 shares
  Position Value: 100 × ₹1,000 = ₹100,000
```

### Portfolio Risk Management
```
Max Single Position: 20% of budget
Max Total Exposure: 80% of budget (keep 20% cash)
Max Open Positions: 5-6 stocks
Max Correlated Positions: 2 (avoid same sector concentration)
```

### Risk-Reward Validation
```
Minimum R:R Ratio: 1.5:1
Recommended: 2:1 or higher
Reject trades with < 1.5:1 R:R
```

## 8. Portfolio Tracking

### Data to Track
```json
{
  "portfolio": {
    "cash": 100000,
    "totalValue": 100000,
    "positions": [
      {
        "symbol": "RELIANCE.NS",
        "entryDate": "2026-01-01",
        "entryPrice": 2450.00,
        "quantity": 20,
        "currentPrice": 2480.00,
        "stopLoss": 2415.00,
        "target1": 2490.00,
        "target2": 2530.00,
        "unrealizedPnL": 600.00,
        "status": "OPEN"
      }
    ],
    "closedTrades": [
      {
        "symbol": "TCS.NS",
        "entryDate": "2025-12-20",
        "exitDate": "2025-12-27",
        "entryPrice": 3500.00,
        "exitPrice": 3580.00,
        "quantity": 10,
        "realizedPnL": 800.00,
        "exitReason": "TARGET_HIT"
      }
    ]
  }
}
```

### Performance Metrics
```
Total P&L: Realized + Unrealized
Win Rate: Winning Trades / Total Trades
Average Win: Average of profitable trades
Average Loss: Average of losing trades
Expectancy: (Win Rate × Avg Win) - (Loss Rate × Avg Loss)
Max Drawdown: Peak to trough decline
```

## 9. Technology Stack

### Core Java
- **Version**: Java 17 or higher (LTS)
- **Build Tool**: Maven or Gradle

### Libraries
```xml
<!-- JSON Processing -->
<dependency>
    <groupId>com.google.code.gson</groupId>
    <artifactId>gson</artifactId>
    <version>2.10.1</version>
</dependency>

<!-- HTTP Client for API calls -->
<dependency>
    <groupId>com.squareup.okhttp3</groupId>
    <artifactId>okhttp</artifactId>
    <version>4.12.0</version>
</dependency>

<!-- CSV Processing (for data export) -->
<dependency>
    <groupId>com.opencsv</groupId>
    <artifactId>opencsv</artifactId>
    <version>5.9</version>
</dependency>

<!-- Apache Commons Math (statistical calculations) -->
<dependency>
    <groupId>org.apache.commons</groupId>
    <artifactId>commons-math3</artifactId>
    <version>3.6.1</version>
</dependency>

<!-- Logging -->
<dependency>
    <groupId>org.slf4j</groupId>
    <artifactId>slf4j-simple</artifactId>
    <version>2.0.9</version>
</dependency>
```

### Data Storage
- **Configuration**: Properties file
- **Portfolio Data**: JSON file
- **Cache**: Local filesystem (CSV/JSON files)
- **Future**: SQLite database for historical data

## 10. Console UI Flow

### Main Menu
```
================================
  SWING TRADING ASSISTANT
================================
1. Screen Stocks
2. View Current Signals
3. Portfolio Overview
4. Add Manual Position
5. Update Portfolio Prices
6. Performance Report
7. Settings
8. Exit

Select option [1-8]:
```

### Screen Stocks Output
```
Scanning 50 stocks from Nifty 50...
[====================] 100%

TOP CANDIDATES (Score > 70):
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
 # │ Symbol      │ Score │ Signal │ Price    │ RSI  │ MACD
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
 1 │ RELIANCE.NS │ 85    │ BUY    │ ₹2,450   │ 52   │ ↑
 2 │ INFY.NS     │ 78    │ BUY    │ ₹1,520   │ 48   │ ↑
 3 │ HDFC.NS     │ 72    │ BUY    │ ₹2,850   │ 55   │ ↑
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

View details for stock (enter number or 'b' for back):
```

### Signal Details
```
RELIANCE.NS - Detailed Analysis
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
Current Price: ₹2,450.00
Signal: STRONG BUY (Score: 85/100)

Technical Indicators:
  RSI (14):     52.3  ✓ [Neutral, building momentum]
  MACD:         Bullish crossover (2 days ago)  ✓
  20-day SMA:   ₹2,420 (Price 1.2% above)  ✓
  50-day SMA:   ₹2,380 (Golden cross active)  ✓
  BB Position:  Mid-band, room to move up  ✓
  Volume:       125% of 20-day average  ✓

Entry Signal: YES
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

TRADE RECOMMENDATION (Budget: ₹100,000, Risk: 2%)
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
Entry Price:    ₹2,450.00 (Market) or ₹2,425 (Limit)
Stop Loss:      ₹2,415.00 (-1.4%, below 20-day SMA)
Target 1:       ₹2,520.00 (+2.9%, R:R = 2:1)
Target 2:       ₹2,555.00 (+4.3%, R:R = 3:1)
Quantity:       28 shares
Position Value: ₹68,600 (68.6% of budget)
Risk Amount:    ₹980 (0.98% of budget)

GTT Orders for Zerodha Kite:
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
1. ENTRY: BUY 28 shares @ ₹2,450 LIMIT
2. TARGET 1: SELL 14 shares @ ₹2,520 LIMIT
3. TARGET 2: SELL 14 shares @ ₹2,555 LIMIT
4. STOP LOSS: SELL 28 shares @ ₹2,415 STOP

[A] Add to Portfolio  [B] Back to list
```

### Portfolio Overview
```
PORTFOLIO OVERVIEW
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
Total Value:    ₹105,200 (+5.2%)
Cash:           ₹32,000
Invested:       ₹73,200
Available:      ₹18,800 (for new positions)

OPEN POSITIONS (3):
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
Symbol       │ Qty │ Entry    │ Current  │ P&L      │ Days │ Status
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
RELIANCE.NS  │ 20  │ ₹2,450   │ ₹2,480   │ +₹600    │ 3    │ 🟢
INFY.NS      │ 30  │ ₹1,520   │ ₹1,535   │ +₹450    │ 2    │ 🟢
TCS.NS       │ 15  │ ₹3,500   │ ₹3,490   │ -₹150    │ 5    │ 🟡

[U] Update Prices  [C] Close Position  [D] Details  [B] Back
```

## 11. Configuration File

```properties
# config.properties
# Application Settings
app.budget=100000
app.risk_per_trade_percent=2.0
app.max_open_positions=5
app.max_single_position_percent=20

# Technical Indicator Settings
indicator.rsi_period=14
indicator.rsi_oversold=30
indicator.rsi_overbought=70
indicator.macd_fast=12
indicator.macd_slow=26
indicator.macd_signal=9
indicator.sma_short=20
indicator.sma_long=50
indicator.bb_period=20
indicator.bb_std_dev=2.0

# Screening Criteria
screening.min_volume=100000
screening.min_price=50
screening.min_score=70

# Risk Management
risk.min_reward_ratio=1.5
risk.stop_loss_percent=2.0
risk.trailing_stop_percent=1.0
risk.max_total_exposure_percent=80

# Data Source
data.api=yahoo
data.cache_expiry_hours=24
data.default_watchlist=RELIANCE.NS,TCS.NS,INFY.NS,HDFCBANK.NS,ICICIBANK.NS

# Market Hours (IST)
market.open_time=09:15
market.close_time=15:30
```

## 12. Implementation Phases

### Phase 1: Foundation (Week 1)
**Files to Create:**
- Project structure (Maven/Gradle)
- `src/main/java/com/swingtrading/Main.java`
- `src/main/java/com/swingtrading/core/models/*.java` (Stock, OHLCV, Signal, Position, Portfolio)
- `src/main/java/com/swingtrading/util/ConfigManager.java`
- `src/main/java/com/swingtrading/data/repository/FileBasedRepository.java`
- `data/config.properties`

**Tasks:**
1. Set up Maven/Gradle project with dependencies
2. Create domain models (Stock, OHLCV, Signal, Position, Portfolio)
3. Implement configuration management
4. Implement portfolio JSON file storage
5. Write basic unit tests

### Phase 2: Data Layer (Week 1-2)
**Files to Create:**
- `src/main/java/com/swingtrading/data/api/YahooFinanceClient.java`
- `src/main/java/com/swingtrading/data/api/MarketDataAPI.java`
- `src/main/java/com/swingtrading/data/cache/DataCache.java`

**Tasks:**
1. Implement Yahoo Finance API client with OkHttp
2. Parse JSON responses to OHLCV data
3. Implement caching mechanism (file-based)
4. Add error handling and retry logic
5. Test with real NSE stocks (RELIANCE.NS, TCS.NS)

### Phase 3: Technical Indicators (Week 2)
**Files to Create:**
- `src/main/java/com/swingtrading/core/indicators/RSI.java`
- `src/main/java/com/swingtrading/core/indicators/MACD.java`
- `src/main/java/com/swingtrading/core/indicators/MovingAverage.java`
- `src/main/java/com/swingtrading/core/indicators/BollingerBands.java`

**Tasks:**
1. Implement RSI calculation and interpretation
2. Implement MACD with signal line and histogram
3. Implement SMA and EMA calculations
4. Implement Bollinger Bands calculation
5. Write comprehensive unit tests with known datasets
6. Verify calculations against TradingView/other tools

### Phase 4: Core Trading Logic (Week 3)
**Files to Create:**
- `src/main/java/com/swingtrading/core/strategy/TechnicalStrategy.java`
- `src/main/java/com/swingtrading/core/strategy/EntryExitCriteria.java`
- `src/main/java/com/swingtrading/service/SignalGenerator.java`
- `src/main/java/com/swingtrading/service/RiskManager.java`

**Tasks:**
1. Implement technical strategy combining all indicators
2. Build entry/exit criteria evaluation
3. Implement signal generation logic
4. Implement position sizing calculations
5. Implement stop-loss and target calculations
6. Test with historical data

### Phase 5: Stock Screening (Week 3)
**Files to Create:**
- `src/main/java/com/swingtrading/service/StockScreener.java`

**Tasks:**
1. Implement multi-factor screening algorithm
2. Implement scoring system
3. Add filtering by liquidity, trend, momentum
4. Sort and rank stocks by score
5. Test with Nifty 50 watchlist

### Phase 6: Portfolio Management (Week 4)
**Files to Create:**
- `src/main/java/com/swingtrading/service/PortfolioManager.java`

**Tasks:**
1. Implement add/remove position functionality
2. Implement P&L calculation (realized/unrealized)
3. Implement portfolio validation (risk limits)
4. Implement performance metrics calculation
5. Implement portfolio persistence (save/load)

### Phase 7: Console UI (Week 4)
**Files to Create:**
- `src/main/java/com/swingtrading/ui/ConsoleUI.java`
- `src/main/java/com/swingtrading/ui/MenuHandler.java`
- `src/main/java/com/swingtrading/ui/DisplayFormatter.java`

**Tasks:**
1. Implement main menu loop
2. Implement stock screening display
3. Implement signal details view
4. Implement portfolio overview display
5. Implement GTT order output formatting
6. Add user input validation
7. Add colored/formatted console output

### Phase 8: Integration & Testing (Week 5)
**Tasks:**
1. End-to-end integration testing
2. Test with real market data for multiple days
3. Validate signal accuracy with historical backtesting
4. Performance optimization (caching, async calls)
5. Error handling and edge cases
6. Documentation (README, usage guide)

### Phase 9: Enhancement (Week 5-6)
**Optional Features:**
1. Export portfolio to CSV/Excel
2. Alert system (console notifications for signals)
3. Backtesting module (test strategy on historical data)
4. Multiple strategy support (switch between strategies)
5. Sector analysis and correlation checking
6. Chart generation (ASCII charts in console)

## 13. Critical Files Summary

### High Priority (Must Implement First)
1. `Main.java` - Application entry point
2. `core/models/*.java` - Domain models
3. `data/api/YahooFinanceClient.java` - Data fetching
4. `core/indicators/*.java` - Technical calculations
5. `service/SignalGenerator.java` - Core trading logic
6. `service/RiskManager.java` - Position sizing
7. `ui/ConsoleUI.java` - User interface

### Medium Priority
8. `service/StockScreener.java` - Screening algorithm
9. `service/PortfolioManager.java` - Portfolio tracking
10. `data/cache/DataCache.java` - Performance optimization

### Low Priority (Can defer)
11. `ui/DisplayFormatter.java` - Formatting utilities
12. Advanced features (backtesting, alerts, etc.)

## 14. Key Algorithms Summary

### Stock Scoring Algorithm
```
For each stock in watchlist:
  1. Fetch last 100 days OHLCV data
  2. Calculate all technical indicators
  3. Apply scoring criteria:
     - RSI: Score based on momentum (45-55 optimal)
     - MACD: Score based on crossover and histogram
     - Moving Averages: Score based on trend alignment
     - Volume: Score based on relative volume
     - Bollinger Bands: Score based on position
  4. Sum scores → Total Score (0-100)
  5. Filter scores > threshold (70)
  6. Sort by score descending
```

### Signal Generation Algorithm
```
For each high-scoring stock:
  1. Check entry conditions:
     - MACD bullish crossover (last 3 days)
     - Price > 20-day SMA
     - RSI in 40-70 range
     - Volume > 20-day average
     - 20-day SMA > 50-day SMA
  2. If all conditions met:
     - Calculate entry price (current or limit)
     - Calculate stop loss (technical or %)
     - Calculate position size (risk-based)
     - Calculate profit targets (2:1, 3:1 R:R)
     - Generate GTT order specifications
  3. Validate against portfolio constraints
  4. Return Signal object
```

### Portfolio Update Algorithm
```
Daily:
  1. Fetch current prices for all open positions
  2. Update unrealized P&L
  3. Check exit conditions for each position:
     - Price >= Target → Close position
     - Price <= Stop Loss → Close position
     - MACD bearish crossover → Alert/Close
     - Holding period > 7 days with no progress → Alert
  4. Update trailing stops if applicable
  5. Recalculate available budget
  6. Save portfolio state
```

## 15. Success Criteria

### MVP (Minimum Viable Product)
- [ ] Fetch real-time data for NSE stocks
- [ ] Calculate RSI, MACD, SMA indicators correctly
- [ ] Screen and rank stocks with scoring system
- [ ] Generate entry signals with GTT order details
- [ ] Calculate position sizes based on risk
- [ ] Track portfolio with P&L calculation
- [ ] Console UI with all main features

### Stretch Goals
- [ ] Backtesting module
- [ ] Multiple trading strategies
- [ ] Sector and correlation analysis
- [ ] Export reports to CSV/PDF
- [ ] Alert notifications

## 16. Risk Disclaimers

This application is for **educational and informational purposes only**. Key points:

1. **Not Financial Advice**: Signals generated are based on technical analysis algorithms, not professional financial advice
2. **Market Risk**: Stock trading involves substantial risk of loss
3. **Testing**: Thoroughly backtest and paper-trade before real money
4. **Responsibility**: User is responsible for all trading decisions
5. **API Limitations**: Free APIs may have delays or limitations
6. **No Guarantees**: Past performance doesn't guarantee future results

---

## Next Steps

Upon approval:
1. Set up Java Maven project structure
2. Begin Phase 1 implementation (Foundation)
3. Iteratively build and test each component
4. Validate with real market data
5. Refine algorithm based on results
