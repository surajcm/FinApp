# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

A Java 17 console application for swing trading Indian stocks (NSE/BSE) using technical analysis (RSI, MACD, moving averages, Bollinger Bands). It screens a user-provided watchlist, generates entry/exit signals with GTT order specs for Zerodha Kite, and tracks a JSON-persisted portfolio. Educational tool — it generates order specifications only; it never places trades.

## Build and Run

```bash
mvn clean package                                    # build shaded executable JAR
java -jar target/swing-trading-assistant-1.0.0.jar   # run interactive console UI
java -jar target/swing-trading-assistant-1.0.0.jar --test   # automated test mode (only CLI flag)
mvn exec:java -Dexec.mainClass="com.swingtrading.Main"      # run without packaging
```

## Tests

```bash
mvn test                                             # all tests (Surefire + JUnit 5)
mvn test -Dtest=IntegrationTest                      # the single test class
mvn test -Dtest='IntegrationTest#testMethodName'     # one test method
./test-screening.sh                                  # run screening interactively and grep diagnostics
```

The only test suite is `src/test/java/com/swingtrading/IntegrationTest.java` (12 integration tests). Some tests hit the live Yahoo Finance API, so they need network access and can be slow/flaky on first run before the cache warms.

## Architecture

Package root: `com.swingtrading` under `src/main/java`. Flow is layered, top-down:

- **`ui/`** — `ConsoleUI` (main loop) → `MenuHandler` (menu actions) → `DisplayFormatter` (output tables). Entry point `Main.java` wires everything and dispatches to interactive vs `--test` mode.
- **`service/`** — business logic: `StockScreener` (multi-factor 0–100 scoring of the watchlist), `SignalGenerator` (builds `Signal`s with entry/stop/targets and GTT specs), `RiskManager` (position sizing from stop-loss distance, exposure limits), `PortfolioManager` (positions, P&L, trailing stops).
- **`core/`** — pure domain, no I/O: `models/` (Stock, OHLCV, Signal, Position, Portfolio), `indicators/` (RSI, MACD, MovingAverage, BollingerBands — each a standalone calculator over price lists), `strategy/` (`TechnicalStrategy` + `EntryExitCriteria` combine indicators into entry/exit decisions).
- **`data/`** — `DataService` is the single facade the services call; it composes `api/YahooFinanceClient` (implements the `MarketDataAPI` interface — swap point for other data sources) with `cache/DataCache` (file cache under `data/cache/`, 24h expiry). `repository/` persists the portfolio to `data/portfolio.json` (Gson).
- **`util/`** — `ConfigManager` is a singleton reading `data/config.properties`; nearly every tunable (watchlist, indicator periods, risk limits, screening thresholds) lives there, not in code.

Runtime state lives in `data/` (config.properties, portfolio.json, cache/) and is created automatically on first run. The watchlist is the `data.default_watchlist` property — comma-separated NSE symbols with `.NS` suffix.

## Watchlist Helper Scripts

`liquid.sh`, `momentum.sh`, and `pullback.sh` scrape screener.in screens and print comma-separated `.NS` symbol lists ready to paste into `data.default_watchlist`. They are independent of the Java app.

## Documentation

`IMPLEMENTATION_PLAN.md` holds the technical spec; `PHASE*_SUMMARY.md` files record per-phase design decisions; `USER_GUIDE.md` documents end-user workflows, and the trading rules (entry/exit conditions, risk parameters) are spelled out in `README.md`.
