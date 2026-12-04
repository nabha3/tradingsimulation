# 🐂 BullRun
### Virtual Stock Trading and Portfolio Simulator

![BullRun bull and market logo](docs/bullrun-logo.png)

Practice trading stocks with virtual money. Learn how the market works without risking real money.

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)
![GUI](https://img.shields.io/badge/GUI-Swing-blue)
![Status](https://img.shields.io/badge/status-in%20progress-yellow)
![Course](https://img.shields.io/badge/CS%20F213-OOP-green)

**Team TLE:** Adwait Misra · Muhammad Owais Husain Puthuveetil · Kaviish Agrawal · Nabha Birjerane · Sayed Avais

---

## What is BullRun?

BullRun is a Java application that simulates a small stock market.

- Every trader starts with a **wallet** of virtual cash.
- Stock prices **change over time**.
- Traders **buy and sell** shares and track their profit or loss.
- An **admin** decides which stocks are listed on the market.

## How a trade works

```mermaid
flowchart LR
    A[Log in] --> B[View market prices]
    B --> C{Buy or sell?}
    C -->|Buy| D[Wallet decreases<br/>Shares increase]
    C -->|Sell| E[Wallet increases<br/>Shares decrease]
    D --> F[Portfolio and profit/loss update]
    E --> F
    C -->|Not enough cash or shares| G[Exception thrown<br/>Error message shown]
```

## Project design

```mermaid
classDiagram
    class User {
        <<abstract>>
        -id
        -name
        -password
        -walletBalance
        +deposit()
        +withdraw()
        +checkPassword()
        +getRole()*
    }
    class Trader {
        -holdings
        -history
        +buy()
        +sell()
        +getPortfolioValue()
        +getProfitLoss()
    }
    class Admin {
        +addStock()
        +removeStock()
    }
    class Tradable {
        <<interface>>
        +getSymbol()
        +getPrice()
    }
    class Stock {
        -symbol
        -price
        -priceHistory
        +setPrice()
    }
    class Market {
        -stocks
        -listeners
        +updatePrices()
        +addListener()
    }
    class MarketListener {
        <<interface>>
        +onPricesChanged()
    }
    class Holding {
        -symbol
        -quantity
        -averageBuyPrice
    }
    class Transaction {
        -type
        -symbol
        -quantity
        -price
        -timestamp
    }
    User <|-- Trader
    User <|-- Admin
    Tradable <|.. Stock
    Trader "1" o-- "*" Holding : owns
    Trader "1" o-- "*" Transaction : records
    Trader ..> Tradable : buys / sells
    Admin ..> Stock : manages
    Market "1" o-- "*" Stock : lists
    Market ..> MarketListener : notifies
```

| Class | Role |
|---|---|
| `User` | Abstract parent for anyone who logs in: name, password and wallet |
| `Trader` | Extends `User`. Buys and sells stocks and owns holdings |
| `Admin` | Extends `User`. Adds or removes stocks from the market |
| `Tradable` | Interface for anything with a symbol and a price |
| `Stock` | Implements `Tradable`. Keeps its price history |
| `Market` | Holds all stocks and moves their prices randomly on each update |
| `MarketListener` | Interface for anything that wants to hear about price changes |
| `UserRegistry` | Stores all users and checks logins |
| `PasswordCredential` | Creates salted password hashes and verifies passwords |
| `FileManager` | Saves the wallet, holdings and trade history to a text file and loads them at startup |
| `Holding` | A position, such as "5 shares of AAPL at an average of 100" |
| `Transaction` | One history entry, such as "BUY 10 AAPL @ 100 at 12:30" |
| `LoginFrame` | Login window with ID/password fields and trader registration |
| `MainFrame` | Main window with tabs, a header showing the wallet, and a Logout button |
| `TradePanel` | Trade tab: pick a stock, enter a quantity, press Buy or Sell |
| `PortfolioPanel` | Portfolio tab: wallet, value of shares, profit/loss, holdings and trade history |
| `AdminPanel` | Admin tab: add a stock or remove the selected one |
| `InsufficientFundsException` | Thrown when a buy costs more than the wallet holds |
| `InsufficientSharesException` | Thrown when a sale exceeds the shares owned |
| `InvalidQuantityException` | Thrown when a quantity is zero, negative or more than we have |
| `UserNotFoundException` | Thrown at login when the ID does not exist |
| `WrongPasswordException` | Thrown at login when the password is wrong |

## OOP concepts used

| Concept | Where |
|---|---|
| Abstract class | `User`, with the abstract method `getRole()` |
| Password hashing | `PasswordCredential` salts and hashes passwords for local storage |
| Inheritance | `Trader` and `Admin` extend `User` |
| Polymorphism | A `User` variable can hold a `Trader` or an `Admin` |
| Interface | `Tradable` (implemented by `Stock`) and `MarketListener` |
| Observer pattern | `Market` notifies its `MarketListener`s when prices change |
| Anonymous classes | The button and timer listeners in the `gui` package |
| GUI and event handling | Swing windows, `JTable`, `JTabbedPane`, layout managers, `ActionListener`, `KeyAdapter`, `Timer` |
| Iterator | Removing a stock safely in `Market` and `Admin` |
| Encapsulation | Private fields with getters, such as `walletBalance` and the final fields of `Transaction` |
| Method overriding | `getRole()` and `toString()` |
| Custom exceptions | The `exceptions` package |
| Exception handling | `try` / `catch` in `LoginFrame`, `TradePanel` and `ConsoleDemo` |
| Collections | `ArrayList` for stocks, holdings and transactions |
| File handling | `FileManager` uses `PrintWriter` and `BufferedReader`, with `finally` to close the file |
| Packages | `gui`, `model` and `exceptions` |
| Constructors, `this`, `super` | All model classes |

## Roadmap

- [x] Core classes: `User`, `Trader`, `Admin`, `Stock`, `Holding`
- [x] Custom exceptions for invalid trades
- [x] `Transaction` class and per-trader trade history
- [x] `Market` class with random price movement and Observer notifications
- [x] Login window
- [x] Market tab with live prices (Swing `Timer`)
- [x] Trade tab and Portfolio tab for traders
- [x] Input validation (invalid quantity exception)
- [x] Admin tab (add and remove stocks) and Logout button
- [ ] Live price chart
- [x] Save and load wallet, holdings and trade history
- [x] Register new trader accounts and save them between runs
- [ ] Save market prices
- [ ] Report and demo

## Market data

The Market screen starts in **Simulation** mode. Select **Yahoo Finance** to load the latest available quotes and one month of daily prices for the chart. The app refreshes quotes about once per minute while that source is selected. This uses Yahoo Finance's chart endpoint, which is an undocumented interface; it may be delayed, rate-limited, or changed by the provider. An internet connection is required. If fetching fails, the app keeps the last prices and shows a status message. Switch back to **Simulation** to return to locally generated prices.
## Getting started

Requires **JDK 21 or newer**.

```bash
git clone https://github.com/nabha3/tradingsimulation.git
cd tradingsimulation
javac -d bin src/*.java src/gui/*.java src/model/*.java src/exceptions/*.java
java -cp bin App            # opens the login window
java -cp bin ConsoleDemo    # optional: the text-only demo
```

Demo accounts:

| Role | ID | Password |
|---|---|---|
| Trader | `trader1` | `pass123` |
| Admin | `admin` | `admin123` |

Choose **Create Account** on the login window to register a trader. User IDs must be 3–20 letters, numbers, underscores, or hyphens; passwords must be at least 8 characters. New traders start with $10,000. Accounts are saved in `registered-users.txt` with salted password hashes, and each trader's wallet, holdings, and history use a separate `*-data.txt` file. These local data files are ignored by Git.

The market lists global stocks (AAPL, MSFT, GOOGL, AMZN, TSLA, NVDA). Prices are in US dollars, start from made-up values and then move randomly every 2 seconds.

Each trader's wallet, holdings and history are saved after every trade in an ID-based data file, in the folder you run the program from. Market prices and the stocks added or removed by an admin are not saved, so they reset when the app is restarted.

## Screenshots

| Login | Market |
|---|---|
| ![Login](docs/login-screen.png) | ![Market](docs/market-screen.png) |

| Trade | Portfolio |
|---|---|
| ![Trade](docs/trade-screen.png) | ![Portfolio](docs/portfolio-screen.png) |

## Console demo output

`ConsoleDemo` is a text-only version that shows buying, selling, exceptions and price updates (timestamps and prices will differ):

```text
Trader Nabha (wallet 10000.00)
After buying 10 AAPL: Trader Nabha (wallet 9000.00)
After selling 5 AAPL: Trader Nabha (wallet 9500.00)
[AAPL: 5 shares, avg 100.00]
AAPL now AAPL @ 120.00, P/L = 100.0
Portfolio value = 600.0
Caught: Not enough money: need 120000.00 but wallet has 9500.00
Caught: Not enough shares of AAPL: you own 5 but tried to sell 99
Caught: Quantity must be at least 1.
--- Market ---
Prices changed: [AAPL @ 100.64, MSFT @ 51.42]
Prices changed: [AAPL @ 104.56, MSFT @ 52.96]
Prices changed: [AAPL @ 105.77, MSFT @ 53.34]
--- History ---
20-11-2026 10:22:08  BUY 10 AAPL @ 100.00 (total 1000.00)
20-11-2026 10:22:08  SELL 5 AAPL @ 100.00 (total 500.00)
Trader -> Trader Nabha (wallet 9500.00)
Admin -> Admin Boss (wallet 0.00)
```

## Project structure

```text
tradingsimulation/
├── src/
│   ├── App.java                 # starts the GUI
│   ├── ConsoleDemo.java         # text-only demo
│   ├── gui/
│   │   ├── LoginFrame.java
│   │   ├── MainFrame.java
│   │   ├── TradePanel.java
│   │   ├── PortfolioPanel.java
│   │   └── AdminPanel.java
│   ├── model/
│   │   ├── User.java
│   │   ├── Trader.java
│   │   ├── Admin.java
│   │   ├── Stock.java
│   │   ├── Holding.java
│   │   ├── Market.java
│   │   ├── MarketListener.java
│   │   ├── Transaction.java
│   │   ├── UserRegistry.java
│   │   ├── PasswordCredential.java
│   │   ├── FileManager.java
│   │   └── Tradable.java
│   └── exceptions/
│       ├── InsufficientFundsException.java
│       ├── InsufficientSharesException.java
│       ├── InvalidQuantityException.java
│       ├── UserNotFoundException.java
│       └── WrongPasswordException.java
├── docs/                        # screenshots
└── README.md
```

*Educational project. Not financial advice, and no real money is involved.*
