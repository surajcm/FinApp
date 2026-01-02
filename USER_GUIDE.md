# Swing Trading Assistant - User Guide

**Version:** 1.0.0
**Last Updated:** January 1, 2026

---

## Table of Contents
1. [Introduction](#introduction)
2. [Getting Started](#getting-started)
3. [Understanding the Watchlist Approach](#understanding-the-watchlist-approach)
4. [Screener.in Queries for Stock Selection](#screenerin-queries-for-stock-selection)
5. [Main Features](#main-features)
6. [Workflows](#workflows)
7. [Understanding Signals](#understanding-signals)
8. [Risk Management](#risk-management)
9. [Configuration](#configuration)
10. [Troubleshooting](#troubleshooting)
11. [Best Practices](#best-practices)
12. [FAQ](#faq)

---

## Introduction

### What is Swing Trading Assistant?
Swing Trading Assistant is a Java-based application that helps you identify swing trading opportunities in the Indian stock market (NSE/BSE). It uses technical analysis to generate buy/sell signals with complete risk management parameters.

### Key Capabilities
- **Stock Screening:** Automatically scan and rank stocks based on technical indicators
- **Signal Generation:** Get complete entry/exit specifications with risk calculations
- **Portfolio Management:** Track your positions, P&L, and performance metrics
- **GTT Orders:** Ready-to-use order specifications for Zerodha Kite
- **Risk Management:** Automatic position sizing based on 2% portfolio risk

### Who Should Use This?
- **Swing Traders:** Looking for 3-7 day holding period opportunities
- **Technical Analysts:** Who rely on RSI, MACD, Moving Averages, Bollinger Bands
- **Risk-Conscious Traders:** Who want disciplined position sizing and risk management
- **NSE/BSE Traders:** Trading Indian stocks

### ⚠️ Important Disclaimer
**This application is for EDUCATIONAL PURPOSES ONLY.** It does NOT:
- Execute trades automatically (you must place orders manually in your broker platform)
- Guarantee profits or success
- Constitute financial advice
- Replace your own research and judgment

**Stock trading involves substantial risk of loss. Always do your own research.**

---

## Getting Started

### Prerequisites
- Java 17 or higher installed
- Maven 3.x (for building from source)
- Active internet connection (for fetching market data)
- Zerodha account (optional, for placing GTT orders)

### Installation

#### Option 1: Run Pre-built JAR
```bash
# Download the JAR file
# Navigate to download directory

# Run the application
java -jar swing-trading-assistant-1.0.0.jar
```

#### Option 2: Build from Source
```bash
# Clone or download the project
cd FinApp

# Build the project
mvn clean package

# Run the application
java -jar target/swing-trading-assistant-1.0.0.jar
```

### First Run
On first startup, the application will:
1. Create `data/config.properties` with default settings
2. Create `data/portfolio.json` with ₹100,000 initial portfolio
3. Create `data/cache/` directory for caching stock data

You'll see a welcome screen:
```
╔═══════════════════════════════════════════════════════════╗
║          SWING TRADING ASSISTANT v1.0.0                   ║
║     Technical Analysis & Risk Management for NSE/BSE      ║
╚═══════════════════════════════════════════════════════════╝

⚠  DISCLAIMER: For educational purposes only. Not financial advice.
```

---

## Understanding the Watchlist Approach

### How Stock Selection Works

**Important:** This application does NOT automatically discover stocks across the entire market. Instead, it uses a **watchlist approach**:

#### You Provide → Application Analyzes

```
┌─────────────────────────────────────────────────────────┐
│  YOU: Create Watchlist (10-20 stocks you research)     │
│  ↓                                                       │
│  APP: Screens all watchlist stocks                      │
│  APP: Calculates technical indicators                   │
│  APP: Ranks by score (0-100)                           │
│  APP: Identifies best opportunities                     │
│  ↓                                                       │
│  YOU: Review top candidates and place trades           │
└─────────────────────────────────────────────────────────┘
```

**Think of it as:**
- **You = Stock Researcher** (finding quality stocks)
- **App = Technical Analyst** (timing entry/exit on those stocks)

### Default Watchlist

The application comes with 10 NSE large-cap stocks:
```
RELIANCE.NS, TCS.NS, INFY.NS, HDFCBANK.NS, ICICIBANK.NS,
HINDUNILVR.NS, ITC.NS, SBIN.NS, BHARTIARTL.NS, KOTAKBANK.NS
```

### Customizing Your Watchlist

**Location:** `data/config.properties`

**How to modify:**
1. Exit the application
2. Open `data/config.properties` in a text editor
3. Find the line: `data.default_watchlist=...`
4. Replace with your preferred stocks (comma-separated)
5. Save and restart application

**Example - IT & Banking Focus:**
```properties
data.default_watchlist=TCS.NS,INFY.NS,WIPRO.NS,HCLTECH.NS,TECHM.NS,HDFCBANK.NS,ICICIBANK.NS,AXISBANK.NS,SBIN.NS,KOTAKBANK.NS
```

**Important Rules:**
- Use NSE symbols with `.NS` suffix (e.g., `RELIANCE.NS` not `RELIANCE`)
- Separate stocks with commas (no spaces)
- Recommended size: 10-20 stocks (balance between choice and performance)

### Watchlist Strategies

#### Strategy 1: Nifty 50 Focus (Low Risk)
**Best for:** Conservative traders, beginners
**Size:** 15-20 stocks from Nifty 50

```properties
data.default_watchlist=RELIANCE.NS,TCS.NS,INFY.NS,HDFCBANK.NS,ICICIBANK.NS,HINDUNILVR.NS,ITC.NS,SBIN.NS,BHARTIARTL.NS,KOTAKBANK.NS,WIPRO.NS,LT.NS,AXISBANK.NS,MARUTI.NS,TITAN.NS
```

**Advantages:**
- Highest liquidity
- Lower volatility
- Well-researched stocks
- Easy to trade

#### Strategy 2: Sector Rotation
**Best for:** Experienced traders tracking sector trends
**Size:** 5-10 stocks per sector

**IT Sector:**
```properties
data.default_watchlist=TCS.NS,INFY.NS,WIPRO.NS,HCLTECH.NS,TECHM.NS
```

**Banking Sector:**
```properties
data.default_watchlist=HDFCBANK.NS,ICICIBANK.NS,AXISBANK.NS,SBIN.NS,KOTAKBANK.NS
```

**Auto Sector:**
```properties
data.default_watchlist=MARUTI.NS,TATAMOTORS.NS,M&M.NS,BAJAJ-AUTO.NS,EICHERMOT.NS
```

**Advantages:**
- Focused strategy
- Sector-specific expertise
- Capture sector trends
- Easier to track news

#### Strategy 3: Diversified Portfolio (Recommended)
**Best for:** Most traders
**Size:** 15-20 stocks across sectors

```properties
data.default_watchlist=RELIANCE.NS,TCS.NS,INFY.NS,HDFCBANK.NS,ICICIBANK.NS,HINDUNILVR.NS,ITC.NS,SBIN.NS,TATASTEEL.NS,LT.NS,MARUTI.NS,ASIANPAINT.NS,TITAN.NS,WIPRO.NS,AXISBANK.NS
```

**Advantages:**
- Sector diversification
- Always have opportunities
- Reduced sector risk
- Balanced approach

### Finding Stocks for Your Watchlist

#### 1. Index Components
- **Nifty 50:** Top 50 large-cap stocks
- **Nifty Next 50:** Quality mid-cap stocks
- **Bank Nifty:** Banking sector leaders
- **Sectoral Indices:** IT, Pharma, Auto, etc.

**Where to find:** NSE India website (www.nseindia.com)

#### 2. Research Websites
- **Moneycontrol.com** - Stock screeners and research
- **Screener.in** - Fundamental screening
- **TradingView.com** - Technical charts
- **Chartink.com** - Custom stock screeners

#### 3. Screening Criteria (Your Research)
When selecting stocks for your watchlist, consider:
- ✓ Market cap > ₹10,000 crore (liquidity)
- ✓ Average volume > 100,000 shares/day
- ✓ Price > ₹50 (avoid penny stocks)
- ✓ Listed on NSE (for .NS suffix)
- ✓ Good fundamentals (if combining with fundamental analysis)
- ✓ Sector leaders or strong brands

#### 4. News & Events
- Track sector trends (e.g., IT sector rally)
- Monitor policy changes (e.g., EV policies for auto sector)
- Follow market leaders in each sector

### Watchlist Maintenance

#### Initial Setup (Week 1)
1. **Start Small:** Use default 10-stock watchlist
2. **Run Daily Screening:** Get familiar with the app
3. **Track Results:** Note which stocks score well
4. **Paper Trade:** Test signals without real money

#### Monthly Review (After Month 1)
1. **Analyze Performance:**
   - Which stocks gave profitable signals?
   - Which stocks rarely met entry conditions?
   - Were signals accurate?

2. **Remove Poor Performers:**
   - Stocks that rarely score above 70
   - Stocks with low liquidity
   - Stocks with erratic behavior

3. **Add New Candidates:**
   - Research and add 2-3 new stocks
   - Test for 2-3 weeks before committing
   - Ensure sector diversification

4. **Rebalance:**
   - Maintain 15-20 stocks
   - Balance across sectors (not all banks!)
   - Mix of large and mid caps (if experienced)

#### Quarterly Adjustments (Every 3 Months)
- Review overall win rate by stock
- Replace bottom 2-3 performers
- Add trending sector stocks
- Adjust for market conditions

### Why This Approach?

#### ✅ Advantages
1. **Focus & Control** - You choose stocks you understand
2. **Performance** - Fast screening (no scanning 1000+ stocks)
3. **Quality** - Focus on liquid, well-known stocks
4. **Customization** - Tailor to your strategy
5. **API Efficiency** - Free Yahoo Finance has rate limits
6. **Manageability** - Track 10-20 stocks vs. entire market

#### ⚠️ Limitations
1. **No Auto-Discovery** - Won't find new/unknown stocks automatically
2. **Manual Research Required** - You must research and add stocks
3. **Missed Opportunities** - May miss stocks not on your list
4. **Update Overhead** - Requires periodic watchlist maintenance

#### 💡 Best Practice
**Combine Approaches:**
- Use external screeners (Screener.in, Chartink) for fundamental screening
- Add filtered stocks to your watchlist
- Use this app for technical analysis and timing
- Result: Best of both fundamental and technical analysis

### Example: Building Your First Watchlist

Let's build a diversified watchlist step-by-step:

#### Step 1: Choose Sectors (Target: 15 stocks)
- Banking: 3 stocks
- IT: 3 stocks
- Auto: 2 stocks
- FMCG: 2 stocks
- Energy: 2 stocks
- Infrastructure: 2 stocks
- Pharma: 1 stock

#### Step 2: Select Sector Leaders
- **Banking:** HDFCBANK.NS, ICICIBANK.NS, KOTAKBANK.NS
- **IT:** TCS.NS, INFY.NS, WIPRO.NS
- **Auto:** MARUTI.NS, TATAMOTORS.NS
- **FMCG:** HINDUNILVR.NS, ITC.NS
- **Energy:** RELIANCE.NS, ONGC.NS
- **Infrastructure:** LT.NS, ADANIPORTS.NS
- **Pharma:** SUNPHARMA.NS

#### Step 3: Create Config
```properties
data.default_watchlist=HDFCBANK.NS,ICICIBANK.NS,KOTAKBANK.NS,TCS.NS,INFY.NS,WIPRO.NS,MARUTI.NS,TATAMOTORS.NS,HINDUNILVR.NS,ITC.NS,RELIANCE.NS,ONGC.NS,LT.NS,ADANIPORTS.NS,SUNPHARMA.NS
```

#### Step 4: Test & Iterate
- Run screening for 1 week
- Note which stocks meet criteria
- Replace non-performers after 1 month

### Quick Reference: NSE Symbol Format

**Correct Format:** `SYMBOLNAME.NS`

| Company | Correct Symbol | Wrong Symbol |
|---------|---------------|--------------|
| Reliance | RELIANCE.NS | RELIANCE, RIL |
| TCS | TCS.NS | TCS, TATA |
| Infosys | INFY.NS | INFY, INFO |
| HDFC Bank | HDFCBANK.NS | HDFC, HDFCBANK |
| Tata Motors | TATAMOTORS.NS | TATAMOTORS, TAMO |

**To find symbols:** Visit NSE India website → Search company → Note exact symbol → Add `.NS` suffix

---

## Screener.in Queries for Stock Selection

### Using Screener.in to Build Your Watchlist

[Screener.in](https://www.screener.in) is a powerful fundamental screening tool. Use these queries to find stocks that match our swing trading strategy, then add them to your watchlist.

**⚠️ Important Limitation:**
Screener.in has **limited technical indicators**. It only supports:
- `DMA 50` and `DMA 200` (NOT DMA 20)
- `RSI`
- Volume metrics (`Volume`, `Volume 1month average`, `Volume 1week average`, `Volume 1year average`)
- NO Bollinger Bands, NO MACD, NO 20-day moving averages

**Quick Field Reference:**
| What You Need | Screener.in Field Name |
|---------------|------------------------|
| Current price | `Current Price` |
| 50-day moving average | `DMA 50` |
| 200-day moving average | `DMA 200` |
| 20-day moving average | ❌ NOT AVAILABLE |
| RSI | `RSI` |
| Volume | `Volume` or `Volume 1month average` |
| Market cap | `Market Capitalization` |
| Near 52-week high | `Down from 52w high < 5` (within 5%) |
| Up from 52-week low | `Up from 52w low > 20` (20% bounce) |

**Recommended Approach:**
- Use Screener.in for **fundamental + basic technical** screening (queries below)
- Use [Chartink.com](https://chartink.com) for **full technical screening** (queries provided later in this section)
- Or use **hybrid approach**: Screener.in for fundamentals → TradingView for technical confirmation

**How to use these queries:**
1. Go to [screener.in/screens](https://www.screener.in/screens/)
2. Click "Create a new screen"
3. Copy-paste the query code
4. Click "Run this screen"
5. Review results and add suitable stocks to your watchlist

---

### Query 1: Liquid Large-Cap Swing Candidates

**Best for:** Conservative swing traders, beginners
**Target:** Nifty 50/100 stocks with good liquidity and momentum

```
Market Capitalization > 10000 AND
Volume 1month average > 100000 AND
Current Price > 50 AND
RSI > 40 AND
RSI < 70 AND
Current Price > DMA 50 AND
DMA 50 > DMA 200 AND
Volume > 1.2 * Volume 1month average
```

**What this finds:**
- ✓ Large-cap stocks (market cap > ₹10,000 crore)
- ✓ Highly liquid (volume > 100,000 shares/day)
- ✓ Building momentum (RSI 40-70)
- ✓ In strong uptrend (price > 50 DMA > 200 DMA)
- ✓ Recent volume surge (volume > 1.2x average)

**Expected results:** 20-40 stocks
**Use case:** Perfect starting watchlist for new traders

---

### Query 2: Momentum Breakout Candidates

**Best for:** Aggressive swing traders
**Target:** Stocks breaking out with strong momentum

```
Market Capitalization > 5000 AND
Volume 1month average > 50000 AND
Current Price > 100 AND
Down from 52w high < 5 AND
RSI > 50 AND
RSI < 75 AND
Current Price > DMA 50 AND
DMA 50 > DMA 200 AND
Volume > 2 * Volume 1month average
```

**What this finds:**
- ✓ Near 52-week high (within 5%)
- ✓ Strong momentum (RSI 50-75)
- ✓ In strong uptrend (price > 50 DMA > 200 DMA)
- ✓ High volume (2x average = breakout confirmation)
- ✓ Mid-to-large caps

**Expected results:** 10-30 stocks
**Use case:** Catching breakouts early for quick 5-10% moves

---

### Query 3: Pullback Buying Opportunities

**Best for:** Buying dips in uptrends
**Target:** Quality stocks pulling back to support

```
Market Capitalization > 10000 AND
Volume 1month average > 100000 AND
Current Price > 100 AND
DMA 50 > DMA 200 AND
Current Price > DMA 200 AND
Current Price < DMA 50 AND
Current Price > DMA 50 * 0.95 AND
RSI < 50 AND
RSI > 35
```

**What this finds:**
- ✓ Strong uptrend (50 DMA > 200 DMA)
- ✓ Currently pulling back (price < 50 DMA but > 200 DMA)
- ✓ Minor pullback only (within 5% of 50 DMA)
- ✓ Not oversold yet (RSI 35-50)
- ✓ Large-cap stocks

**Expected results:** 15-30 stocks
**Use case:** Buying quality stocks at temporary dips

---

### Query 4: High Volume Movers

**Best for:** Active traders looking for volatility
**Target:** Stocks with unusual volume and price action

```
Market Capitalization > 5000 AND
Volume 1month average > 50000 AND
Current Price > 50 AND
Volume > 3 * Volume 1month average AND
Current Price > DMA 50 AND
DMA 50 > DMA 200 AND
RSI > 45 AND
RSI < 70
```

**What this finds:**
- ✓ 3x volume surge (unusual interest)
- ✓ In strong uptrend (price > 50 DMA > 200 DMA)
- ✓ Momentum building (RSI 45-70)
- ✓ Mid-to-large caps

**Expected results:** 10-25 stocks
**Use case:** Quick swing trades on momentum spikes

**Note:** Screener.in doesn't support daily price change calculations. Check price movement manually on charts.

---

### Query 5: Sector Leaders Only

**Best for:** Quality-focused traders
**Target:** Market leaders with consistent performance

```
Market Capitalization > 20000 AND
Volume 1month average > 200000 AND
Current Price > 200 AND
ROE > 15 AND
Debt to equity < 1 AND
Current Price > DMA 50 AND
DMA 50 > DMA 200 AND
RSI > 45 AND
RSI < 65
```

**What this finds:**
- ✓ Very large-cap (market cap > ₹20,000 crore)
- ✓ Excellent liquidity (volume > 200,000)
- ✓ Strong fundamentals (ROE > 15%, Debt < 1x)
- ✓ In uptrend with good momentum
- ✓ Sector leaders and blue-chips

**Expected results:** 10-20 stocks
**Use case:** Conservative swing trading with quality stocks

---

### Query 6: Mid-Cap Growth Stocks

**Best for:** Experienced traders seeking higher returns
**Target:** Quality mid-caps with growth potential

```
Market Capitalization > 2000 AND
Market Capitalization < 20000 AND
Volume 1month average > 50000 AND
Current Price > 100 AND
Sales growth > 10 AND
Profit growth > 15 AND
Current Price > DMA 50 AND
DMA 50 > DMA 200 AND
RSI > 50 AND
RSI < 70
```

**What this finds:**
- ✓ Mid-cap range (₹2,000-20,000 crore)
- ✓ Growing companies (sales +10%, profit +15%)
- ✓ Good liquidity
- ✓ In technical uptrend
- ✓ Building momentum

**Expected results:** 20-40 stocks
**Use case:** Higher risk/reward swing trades

---

### Query 7: Strong Uptrend with Volume Confirmation

**Best for:** Momentum traders
**Target:** Stocks in strong uptrends with volume support

```
Market Capitalization > 5000 AND
Volume 1month average > 50000 AND
Current Price > 50 AND
Current Price > DMA 50 AND
DMA 50 > DMA 200 AND
Volume > 1.5 * Volume 1month average AND
RSI > 50 AND
RSI < 75
```

**What this finds:**
- ✓ Strong uptrend (price > 50 DMA > 200 DMA)
- ✓ Volume confirmation (1.5x average)
- ✓ Strong momentum (RSI 50-75)
- ✓ Mid-to-large caps

**Expected results:** 15-30 stocks
**Use case:** Momentum-based swing trades

**Note:** Screener.in doesn't support Bollinger Bands. For breakout patterns, use Chartink.com (queries below).

---

### How to Use These Queries

#### Step 1: Run Multiple Queries
Don't rely on just one query. Run 2-3 different queries to get diverse candidates.

**Recommended combinations:**
- **Conservative:** Query 1 + Query 5
- **Balanced:** Query 1 + Query 3 + Query 5
- **Aggressive:** Query 2 + Query 4 + Query 6

#### Step 2: Review Results
For each stock in the results:
1. **Check charts** on TradingView or Moneycontrol
2. **Verify trend** - Is it really in an uptrend?
3. **Check news** - Any major events or earnings coming?
4. **Assess liquidity** - Can you easily enter/exit?

#### Step 3: Build Your Watchlist
1. Select **15-20 stocks** from your screening results
2. Ensure **sector diversification** (not all from one sector)
3. Mix **large-caps and mid-caps** (if experienced)
4. Add to `config.properties`:

```properties
data.default_watchlist=STOCK1.NS,STOCK2.NS,STOCK3.NS,...
```

#### Step 4: Test & Refine
1. **Week 1:** Run the app's screening on your watchlist
2. **Week 2-4:** Track which stocks generate profitable signals
3. **Month 2:** Replace poor performers with new candidates
4. **Ongoing:** Re-run Screener.in queries monthly for fresh ideas

---

### Custom Query Builder Tips

Want to create your own queries? Use these building blocks:

#### Liquidity Filters (Screener.in)
```
Volume 1month average > 100000
Market Capitalization > 5000
Current Price > 50
```

#### Trend Filters (Screener.in)
```
Current Price > DMA 50
DMA 50 > DMA 200
Current Price > DMA 200
```

#### Momentum Filters (Screener.in)
```
RSI > 40 AND RSI < 70
Volume > 1.5 * Volume 1month average
Down from 52w high < 5
```

#### Breakout Filters (Screener.in - Limited)
```
Down from 52w high < 2
Volume > 2 * Volume 1month average
RSI > 50 AND RSI < 75
```

**Note:** Screener.in does NOT support:
- MACD indicators
- Bollinger Bands
- 20-day moving averages
- Intraday price changes

For advanced technical screening, use Chartink.com instead (see below).

#### Fundamental Filters (Optional)
```
ROE > 15
Debt to equity < 1
PE < 30
Sales growth > 10
```

---

## Chartink.com Queries (Full Technical Screening)

### Why Use Chartink.com?

Chartink.com provides **complete technical analysis** capabilities that Screener.in lacks:
- ✓ 20-day moving averages (SMA 20)
- ✓ MACD indicators
- ✓ Bollinger Bands
- ✓ Intraday data
- ✓ Custom technical conditions

**When to use:**
- For pure technical screening without fundamentals
- When you need advanced technical indicators
- For intraday or short-term analysis

**How to use:**
1. Go to [chartink.com/screener/create](https://chartink.com/screener/create)
2. Paste the query in the condition builder
3. Click "Scan" to get results
4. Add symbols to your watchlist

---

### Chartink Query 1: Basic Swing Trading Setup

```
( [0] close > [0] sma( close , 20 ) and
  [0] sma( close , 20 ) > [0] sma( close , 50 ) and
  [0] rsi( 14 ) > 40 and
  [0] rsi( 14 ) < 70 and
  [0] volume > [0] sma( volume , 20 ) * 1.2 )
```

### Chartink Query 2: MACD Bullish Crossover

```
( [0] macd( close , 12 , 26 , 9 , macd ) > [0] macd( close , 12 , 26 , 9 , signal ) and
  [-1] macd( close , 12 , 26 , 9 , macd ) < [-1] macd( close , 12 , 26 , 9 , signal ) and
  [0] close > [0] sma( close , 20 ) and
  [0] rsi( 14 ) > 40 and
  [0] rsi( 14 ) < 70 )
```

---

### Sample Workflow: Finding This Week's Watchlist

**Monday Morning Routine:**

1. **Run Screener.in Query 1** (Liquid Large-Caps)
   - Get 30 candidates
   - Export to Excel

2. **Run Screener.in Query 3** (Pullback Opportunities)
   - Get 20 candidates
   - Export to Excel

3. **Manual Review:**
   - Open TradingView
   - Check charts for each candidate
   - Eliminate choppy/sideways stocks
   - Select best 15 stocks

4. **Update config.properties:**
   ```properties
   data.default_watchlist=RELIANCE.NS,TCS.NS,HDFCBANK.NS,...
   ```

5. **Run Swing Trading Assistant:**
   - Screen stocks
   - Review signals
   - Place GTT orders for top 2-3 signals

6. **Repeat weekly or when positions close**

---

### Tool Comparison: Screener.in vs Chartink.com

| Feature | Screener.in | Chartink.com |
|---------|-------------|--------------|
| **Fundamentals** | ✅ Extensive (ROE, Debt, Growth) | ❌ Limited |
| **DMA 50/200** | ✅ Yes | ✅ Yes (SMA 50/200) |
| **DMA 20** | ❌ No | ✅ Yes (SMA 20) |
| **RSI** | ✅ Yes | ✅ Yes |
| **MACD** | ❌ No | ✅ Yes |
| **Bollinger Bands** | ❌ No | ✅ Yes |
| **Volume** | ✅ Yes | ✅ Yes |
| **Best For** | Fundamental + Basic Technical | Pure Technical Analysis |

**Recommended Strategy:**
1. **Screener.in**: Filter by fundamentals + basic technicals → Get 30-50 stocks
2. **Chartink.com**: Apply advanced technical filters → Narrow to 15-20 stocks
3. **TradingView**: Manual chart review → Select final 10-15 for watchlist
4. **Swing Trading App**: Daily screening for entry signals

---

### Important Notes

⚠️ **Screening ≠ Trading Signal**
- Screener.in/Chartink finds candidate stocks
- Our app provides technical entry/exit timing
- Both are needed for complete strategy

✅ **Best Practice:**
Use Screener.in/Chartink for **stock selection** (weekly/monthly) → Use our app for **trade timing** (daily)

🔄 **Update Frequency:**
- Run Screener.in queries: **Weekly or monthly**
- Run Chartink queries: **Weekly** (for fresh technical setups)
- Run app screening: **Daily**
- Update watchlist: **Monthly** (remove poor performers)

📊 **Quality over Quantity:**
Better to have 10 carefully selected stocks than 50 random ones

---

## Main Features

### 1. Screen Stocks
**What it does:** Scans your watchlist and ranks stocks by technical score (0-100)

**How it works:**
- Fetches last 100 days of data for each stock
- Calculates 4 technical indicators (RSI, MACD, MA, BB)
- Scores each stock based on indicator alignment
- Filters stocks scoring >= 70 (configurable)

**Output:** Ranked list of candidate stocks with scores and signals

### 2. View Signals
**What it does:** Shows generated buy signals with complete trading specifications

**Includes:**
- Entry price and recommended quantity
- Stop-loss level
- Two profit targets (2:1 and 3:1 R:R)
- GTT order specifications
- Risk amount and position value

### 3. Portfolio Overview
**What it does:** Displays your current positions and performance

**Shows:**
- Total portfolio value
- Cash balance and invested amount
- Open positions with unrealized P&L
- Closed positions with realized P&L
- Performance metrics (win rate, avg win/loss)

### 4. Update Prices
**What it does:** Refreshes current prices for all open positions

**Also:**
- Automatically checks exit conditions
- Alerts if stop-loss or targets are hit
- Updates unrealized P&L

### 5. Performance Report
**What it does:** Detailed performance analysis

**Metrics:**
- Win rate (percentage of profitable trades)
- Average win (average profit per winning trade)
- Average loss (average loss per losing trade)
- Expectancy (expected profit per trade)
- Trade history

### 6. Settings
**What it does:** View current configuration

**Configuration includes:**
- Budget and risk parameters
- Technical indicator settings
- Screening criteria
- Watchlist

**Note:** Edit `data/config.properties` to modify settings

### 7. Help
**What it does:** Shows in-app help and usage guide

### 8. Exit
**What it does:** Cleanly exits the application after confirmation

---

## Workflows

### Workflow 1: Finding Trading Opportunities

```
Start → Screen Stocks → Review Results → View Stock Details → Generate Signals
```

**Step-by-Step:**

1. **Select "1. Screen Stocks" from main menu**
   - Application scans your watchlist (default: 10 stocks)
   - Shows progress: `Progress: 100% (10/10)`

2. **Review Screening Results**
   ```
   TOP CANDIDATES (Score > 70):
   ────────────────────────────────────────────────────────────
    # │ Symbol      │ Score │ Signal │ Price    │ RSI  │ MACD
   ────────────────────────────────────────────────────────────
    1 │ RELIANCE.NS │ 85    │ BUY    │ ₹2,450   │ 52   │ ↑
    2 │ INFY.NS     │ 78    │ BUY    │ ₹1,520   │ 48   │ ↑
   ```

3. **View Stock Details** (Optional)
   - Select option 1
   - Enter stock number
   - See complete technical analysis:
     - RSI with interpretation
     - MACD with signal line
     - Moving averages (20-day, 50-day)
     - Bollinger Bands position
     - Entry signal status

4. **Generate Signals**
   - Select option 2
   - Application generates signals for stocks with entry conditions met
   - Shows signal summary for each candidate

**Example Output:**
```
✓ Generated 2 signal(s):

[1] RELIANCE.NS - Score: 85
    BUY 12 @ ₹2,450.00 | SL: ₹2,401 | T1: ₹2,549 (2.0:1) | T2: ₹2,597 (3.0:1)

[2] INFY.NS - Score: 78
    BUY 30 @ ₹1,520.00 | SL: ₹1,490 | T1: ₹1,580 (2.0:1) | T2: ₹1,610 (3.0:1)
```

---

### Workflow 2: Placing Orders (in Zerodha Kite)

```
View Signal → View GTT Orders → Copy to Zerodha → Open Position in App
```

**Step-by-Step:**

1. **View GTT Orders**
   - Select option 1 from signal actions
   - Choose signal number
   - See complete GTT order specifications

2. **GTT Order Format:**
   ```
   GTT ORDERS FOR RELIANCE.NS
   ═══════════════════════════════════════════════════════

   1. ENTRY (BUY)
      Symbol:    RELIANCE.NS
      Type:      LIMIT
      Price:     ₹2,450.00
      Quantity:  12 shares
      Value:     ₹29,400.00

   2. TARGET 1 (SELL - Book 50% profit)
      Trigger:   ₹2,549.00
      Price:     ₹2,549.00
      Quantity:  6 shares
      R:R Ratio: 2.0:1

   3. TARGET 2 (SELL - Book remaining 50%)
      Trigger:   ₹2,597.00
      Price:     ₹2,597.00
      Quantity:  6 shares
      R:R Ratio: 3.0:1

   4. STOP LOSS (SELL - Protect capital)
      Trigger:   ₹2,401.00
      Type:      MARKET
      Quantity:  12 shares (ALL)
      Max Loss:  ₹588.00 (2.0%)
   ```

3. **In Zerodha Kite:**
   - Go to GTT Orders section
   - Create 4 separate GTT orders as shown above
   - Order 1: Buy limit order
   - Order 2-4: OCO (One Cancels Other) GTT orders

4. **Confirm Position in App**
   - Select option 2 "Open position from signal"
   - Choose signal number
   - Confirm details
   - Position is added to your portfolio

**Important:** The app does NOT execute orders. You must place them manually in Zerodha Kite or your broker platform.

---

### Workflow 3: Managing Portfolio

```
Portfolio Overview → Check Exit Conditions → Update Trailing Stops → Close Positions
```

**Step-by-Step:**

1. **View Portfolio**
   - Select "3. Portfolio Overview"
   - See all open and closed positions
   - Check unrealized P&L

2. **Check Exit Conditions**
   - Select option 1 from portfolio menu
   - Application checks all positions for:
     - Stop-loss hits
     - Target 1 reached
     - Target 2 reached
     - Holding too long with loss (> 10 days)

3. **Update Trailing Stops**
   - Select option 2
   - Application automatically raises stop-loss for profitable positions
   - New SL = Current Price × (1 - 1%)
   - Only moves up, never down

4. **Close Position**
   - Select option 3
   - Choose position number
   - Enter exit price (or use current)
   - Enter exit reason (e.g., TARGET_1, STOP_LOSS, MANUAL)
   - Confirm close
   - P&L is realized and added to cash

---

### Workflow 4: Daily Routine

**Every Trading Day:**

```
1. Update Prices (Menu option 4)
   → Refreshes all position prices
   → Auto-checks exit conditions

2. Check Alerts
   → If stop-loss or target hit, close in broker platform
   → Update position in app

3. Screen Stocks (if looking for new positions)
   → Find new opportunities
   → Generate signals

4. Review Performance (weekly)
   → Menu option 5
   → Check win rate and expectancy
```

---

## Understanding Signals

### Signal Components

Every signal includes:

| Component | Description | Example |
|-----------|-------------|---------|
| **Symbol** | Stock symbol (NSE) | RELIANCE.NS |
| **Score** | Technical score (0-100) | 85 |
| **Entry Price** | Suggested buy price | ₹2,450.00 |
| **Quantity** | Recommended shares | 12 |
| **Stop Loss** | Exit if hits this | ₹2,401.00 (-2%) |
| **Target 1** | First profit target | ₹2,549.00 (+4%) |
| **Target 2** | Second profit target | ₹2,597.00 (+6%) |
| **Risk Amount** | Max loss on trade | ₹588.00 (2% portfolio) |
| **Position Value** | Total investment | ₹29,400.00 |
| **R:R Ratio** | Reward:Risk ratio | T1: 2:1, T2: 3:1 |

### Entry Conditions

A signal is generated ONLY when ALL conditions are met:

1. **MACD:** Bullish crossover OR positive histogram growing
2. **Price Position:** Above 20-day SMA
3. **RSI:** Between 40-70 (building momentum, not overbought)
4. **Trend:** 20-day SMA above 50-day SMA (uptrend confirmed)
5. **Risk:** Position meets portfolio risk constraints

### Score Interpretation

| Score Range | Interpretation | Action |
|-------------|----------------|--------|
| 80-100 | Strong Buy | High-confidence signal |
| 70-79 | Buy | Good candidate |
| 60-69 | Moderate | Wait for better conditions |
| 50-59 | Weak | Not recommended |
| < 50 | Poor | Avoid |

**Note:** Only stocks with score >= 70 (configurable) generate signals.

### Exit Strategy

**Target-Based Exits:**
- **Target 1 Hit (2:1 R:R):** Close 50% of position, book partial profit
- **Target 2 Hit (3:1 R:R):** Close remaining 50%, book final profit

**Stop-Loss Exits:**
- **SL Hit:** Close 100% immediately, limit loss to 2% of portfolio
- **Trailing SL Hit:** Close 100%, lock in profits

**Time-Based Exits:**
- **10+ Days with Loss:** Consider exiting if no progress

**Technical Exits:**
- **MACD Bearish + RSI > 70:** Consider exiting
- **Price Below 50-day SMA:** Consider exiting

---

## Risk Management

### Core Principles

**1. Risk Per Trade: 2% of Portfolio**
- Maximum loss on any single trade is limited to 2% of total portfolio value
- Example: ₹100,000 portfolio → Max risk: ₹2,000 per trade

**2. Position Sizing Formula**
```
Position Size = Risk Amount / (Entry Price - Stop Loss)

Example:
- Portfolio: ₹100,000
- Risk (2%): ₹2,000
- Entry: ₹1,000
- Stop Loss: ₹980 (2% below entry)
- Risk per share: ₹20
- Position Size: ₹2,000 / ₹20 = 100 shares
- Position Value: 100 × ₹1,000 = ₹100,000
```

**3. Portfolio Limits**
- **Max Open Positions:** 5 simultaneously
- **Max Single Position:** 20% of portfolio
- **Max Total Exposure:** 80% of portfolio (keep 20% cash)

**4. Reward:Risk Ratios**
- **Target 1:** 2:1 R:R (if risk ₹100, potential gain ₹200)
- **Target 2:** 3:1 R:R (if risk ₹100, potential gain ₹300)
- **Minimum R:R:** 1.5:1 (configurable)

### Stop-Loss Types

**1. Percentage-Based (Default)**
- Set 2% below entry price
- Simple and consistent
- Example: Entry ₹1,000 → SL ₹980

**2. Technical Stop-Loss**
- Below recent support level
- Below 20-day SMA (with buffer)
- More dynamic, adapts to price action

**3. Trailing Stop-Loss**
- Moves up as price rises
- Never moves down
- Locks in profits
- Formula: Current Price × (1 - 1%)
- Example: Price rises to ₹1,100 → New SL: ₹1,089

### Position Validation

Before opening any position, the application checks:

✅ Sufficient cash available
✅ Risk per trade ≤ 2%
✅ Position size ≤ 20% of portfolio
✅ Total exposure ≤ 80%
✅ Open positions < 5
✅ Min R:R ratio ≥ 1.5:1

If ANY check fails, position is rejected.

---

## Configuration

### Editing Configuration

**Location:** `data/config.properties`

**How to Edit:**
1. Exit the application
2. Open `data/config.properties` in text editor
3. Modify values
4. Save file
5. Restart application

### Key Settings

#### Portfolio Settings
```properties
# Initial portfolio value (₹)
app.budget=100000

# Risk per trade (%)
app.risk_per_trade_percent=2.0

# Maximum simultaneous positions
app.max_open_positions=5

# Maximum size of single position (% of portfolio)
app.max_single_position_percent=20
```

#### Technical Indicators
```properties
# RSI
indicator.rsi_period=14
indicator.rsi_oversold=30
indicator.rsi_overbought=70

# MACD
indicator.macd_fast=12
indicator.macd_slow=26
indicator.macd_signal=9

# Moving Averages
indicator.sma_short=20
indicator.sma_long=50

# Bollinger Bands
indicator.bb_period=20
indicator.bb_std_dev=2.0
```

#### Screening Criteria
```properties
# Minimum score to pass screening
screening.min_score=70

# Minimum stock price (filter penny stocks)
screening.min_price=50

# Minimum daily volume
screening.min_volume=100000
```

#### Risk Management
```properties
# Minimum reward:risk ratio
risk.min_reward_ratio=1.5

# Stop-loss percentage below entry
risk.stop_loss_percent=2.0

# Trailing stop percentage
risk.trailing_stop_percent=1.0

# Maximum total portfolio exposure (%)
risk.max_total_exposure_percent=80
```

#### Watchlist
```properties
# Comma-separated NSE stock symbols (append .NS)
data.default_watchlist=RELIANCE.NS,TCS.NS,INFY.NS,HDFCBANK.NS,ICICIBANK.NS,HINDUNILVR.NS,ITC.NS,SBIN.NS,BHARTIARTL.NS,KOTAKBANK.NS
```

### Recommended Modifications

**Conservative Trader:**
```properties
app.risk_per_trade_percent=1.0
app.max_open_positions=3
screening.min_score=80
risk.min_reward_ratio=2.0
```

**Aggressive Trader:**
```properties
app.risk_per_trade_percent=3.0
app.max_open_positions=7
screening.min_score=60
risk.min_reward_ratio=1.5
```

**Large Portfolio (> ₹10 lakhs):**
```properties
app.budget=1000000
app.max_single_position_percent=10
app.max_open_positions=10
```

---

## Troubleshooting

### Common Issues

#### 1. "Failed to fetch data for [SYMBOL]"

**Causes:**
- Invalid stock symbol
- Network connectivity issue
- Yahoo Finance API unavailable

**Solutions:**
- Verify symbol is correct (NSE symbols need .NS suffix)
- Check internet connection
- Wait a few minutes and try again
- Check if market is open

#### 2. "No signals generated"

**Causes:**
- No stocks meet entry conditions (normal)
- Minimum score threshold too high
- Market conditions not favorable

**Solutions:**
- This is normal behavior - not all stocks meet strict criteria
- Lower `screening.min_score` in config
- Expand watchlist with more stocks
- Try again on different market days

#### 3. "Insufficient cash for position"

**Causes:**
- Not enough cash in portfolio
- Too many open positions

**Solutions:**
- Close some positions to free up cash
- Increase budget in config
- Wait for existing trades to complete

#### 4. "Position would violate portfolio risk constraints"

**Causes:**
- Would exceed max single position (20%)
- Would exceed max total exposure (80%)
- Would exceed max open positions (5)

**Solutions:**
- Wait for other positions to close
- Adjust limits in config (carefully)
- Choose smaller position size

#### 5. Cache files growing large

**Location:** `data/cache/stock_data/`

**Solution:**
```bash
# Delete old cache files
rm -rf data/cache/stock_data/*

# Application will rebuild cache automatically
```

#### 6. Portfolio file corrupted

**Symptoms:**
- Error loading portfolio
- Portfolio shows incorrect values

**Solution:**
```bash
# Backup current file
cp data/portfolio.json data/portfolio.json.backup

# Delete and restart (creates new portfolio)
rm data/portfolio.json

# Or manually edit JSON file
```

---

## Best Practices

### Before Trading

1. **Paper Trade First**
   - Use the app for 2-4 weeks without real money
   - Track hypothetical trades in a spreadsheet
   - Verify signal quality and your discipline

2. **Start Small**
   - Begin with minimum position sizes
   - Don't use full 2% risk initially
   - Gradually increase as you gain confidence

3. **Know Your Stocks**
   - Research stocks in your watchlist
   - Understand their business and sector
   - Check for upcoming events (earnings, splits)

### During Trading

1. **Follow the System**
   - Don't override stop-losses
   - Take profits at targets (don't get greedy)
   - Don't add to losing positions

2. **Daily Routine**
   - Update prices every trading day
   - Check for exit conditions
   - Update trailing stops on winning positions

3. **Record Keeping**
   - Use Performance Report regularly
   - Track which signals work best
   - Learn from losing trades

4. **Position Management**
   - Always set GTT orders immediately after entry
   - Never skip the stop-loss
   - Take partial profits at T1 (50%)

### Risk Management

1. **Never Risk More Than 2%**
   - Even if you're "sure" about a trade
   - Position sizing is calculated for a reason
   - Survive to trade another day

2. **Respect Portfolio Limits**
   - Max 5 positions (prevents over-diversification)
   - Max 20% per position (prevents concentration risk)
   - Keep 20% cash (for opportunities and emergencies)

3. **Use Stop-Losses**
   - Set them immediately
   - Never move them down (away from price)
   - Honor them when hit

4. **Take Profits**
   - At Target 1: Always close 50%
   - At Target 2: Close remaining 50%
   - Don't hold indefinitely hoping for more

### What to Avoid

❌ **Don't Average Down:** Never add to a losing position
❌ **Don't Ignore Signals:** If no entry signal, don't force a trade
❌ **Don't Move Stop-Losses:** Especially away from current price
❌ **Don't Overtrade:** Quality over quantity
❌ **Don't Use Rent/Bill Money:** Only risk capital you can afford to lose
❌ **Don't Blame the Tool:** Application provides signals, you make decisions
❌ **Don't Skip Research:** Always verify before trading

---

## FAQ

### General Questions

**Q: Does the app find stocks automatically, or do I need to provide a list?**
A: You need to provide a watchlist of stocks. The app screens and ranks stocks from YOUR watchlist, not the entire market. Think of it as: You're the stock researcher (finding quality stocks), the app is the technical analyst (timing entry/exit on those stocks). Default watchlist has 10 NSE stocks, but you can customize it in `data/config.properties`. See the [Watchlist Approach](#understanding-the-watchlist-approach) section for detailed guidance.

**Q: Does this application place trades automatically?**
A: No. You must manually place all orders in your broker platform. The app generates specifications only.

**Q: Which broker do I need?**
A: Any broker supporting GTT orders. Specifications are optimized for Zerodha Kite but work with any platform.

**Q: Can I trade intraday with this?**
A: No. This is designed for swing trading (3-7 day holding periods).

**Q: Does it work with US stocks?**
A: No. Currently supports only NSE/BSE (Indian stocks with .NS or .BO suffix).

### Technical Questions

**Q: How accurate are the signals?**
A: Accuracy depends on market conditions. No system is perfect. Always use proper risk management.

**Q: Can I backtest strategies?**
A: Not currently. This is planned for future versions.

**Q: How often should I update prices?**
A: Daily, preferably after market close (3:30 PM IST).

**Q: What if my internet connection drops?**
A: Cached data will continue to work. Real-time updates require internet.

**Q: Can I customize the indicators?**
A: Yes, edit `data/config.properties` to change indicator parameters.

**Q: How do I add more stocks to my watchlist?**
A: Edit `data/config.properties`, find the line starting with `data.default_watchlist=`, and add your stocks (comma-separated, with .NS suffix). Restart the app after saving.

**Q: How many stocks should I have in my watchlist?**
A: Recommended: 10-20 stocks. Too few (< 5) = limited opportunities. Too many (> 30) = slower scanning and harder to track. Sweet spot is 15 stocks across different sectors.

**Q: Can I use mid-cap or small-cap stocks?**
A: Yes, but ensure they have: (1) Good liquidity (volume > 100,000 shares/day), (2) Price > ₹50, (3) Listed on NSE. Beginners should stick to Nifty 50 stocks initially.

### Trading Questions

**Q: What if a signal is generated after market hours?**
A: Place GTT orders next trading day morning. Price might gap, adjust accordingly.

**Q: Should I follow every signal?**
A: No. Verify signals against your own research. Pick best opportunities.

**Q: What if stop-loss is hit quickly?**
A: Accept the small loss (2%). This is risk management working correctly.

**Q: Can I hold longer than 7 days?**
A: Yes, but swing trading typically targets 3-7 days. Use trailing stops for longer holds.

**Q: What if neither target is hit?**
A: Trailing stop will protect profits. Can also exit manually based on technical signals.

### Portfolio Questions

**Q: Can I import existing positions?**
A: Not currently. Must open positions through the app.

**Q: How do I reset my portfolio?**
A: Delete `data/portfolio.json` and restart. Creates fresh portfolio.

**Q: Can I have multiple portfolios?**
A: Not in UI. Can manually copy/rename portfolio file and specify in code.

**Q: What happens to closed positions?**
A: Stored in portfolio file for performance tracking. Visible in Performance Report.

---

## Appendix

### Keyboard Shortcuts
None currently. Navigate using menu numbers.

### Data Files
- **config.properties:** Application settings
- **portfolio.json:** Portfolio state (positions, P&L)
- **cache/stock_data/*.csv:** Cached market data

### Support
- Check Help menu in application
- Review documentation in project directory
- Refer to phase summaries for technical details

### Version History
- **1.0.0 (Jan 2026):** Initial release

---

**End of User Guide**

For technical documentation, see `IMPLEMENTATION_PLAN.md` and phase summaries.

Remember: This tool assists decision-making but does not guarantee profits. Always trade responsibly and do your own research.

Happy Trading! 📈
