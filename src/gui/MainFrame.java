package gui;

import model.Admin;
import model.FileManager;
import model.Market;
import model.MarketListener;
import model.Stock;
import model.Trader;
import model.User;
import model.UserRegistry;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.FlowLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JSplitPane;
import javax.swing.SwingWorker;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;

/**
 * The main window shown after login.
 *
 * It has a header (who is logged in and the wallet), a tabbed pane in the
 * middle and a small status line at the bottom.
 *   - Market tab:    a table of all stocks, refreshed every 2 seconds
 *   - Trade tab:     buy and sell (traders only)
 *   - Portfolio tab: holdings, profit/loss and history (traders only)
 *   - Admin tab:     add and remove stocks (admins only)
 *
 * A Swing Timer asks the Market to change the prices. The Market then tells
 * every listener (Observer pattern), and MainFrame is one of them, so it
 * simply redraws the market table.
 */
public class MainFrame extends JFrame implements MarketListener {
    private static final int UPDATE_INTERVAL_MS = 2000;
    private static final int LIVE_UPDATE_INTERVAL_MS = 60000;     // prices change every 2 seconds

    private User user;
    private Market market;
    private UserRegistry registry;           // needed to show the login window again
    private Timer timer;

    private JLabel headerLabel;
    private JTabbedPane tabs;
    private DefaultTableModel tableModel;
    private JLabel stockCountLabel;
    private JLabel gainingLabel;
    private ProfilePanel profilePanel;
    private JLabel statusLabel;
    private JComboBox<String> dataSource;
    private JButton refreshQuotesButton;
    private JTable marketTable;
    private PriceChartPanel priceChart;
    private boolean liveMode;
    private boolean quoteRequestRunning;
    private String selectedSymbol;
    private final Map<String, List<Double>> liveHistory = new HashMap<>();
    private final YahooFinanceClient yahooClient = new YahooFinanceClient();

    public MainFrame(User user, Market market, UserRegistry registry) {
        this.user = user;
        this.market = market;
        this.registry = registry;
        buildScreen();

        tabs.addTab("Market", buildMarketTab());
        if (user instanceof Trader) {
            addTraderTabs((Trader) user);
        } else if (user instanceof Admin) {
            tabs.addTab("Admin", new AdminPanel((Admin) user, market));
        }

        profilePanel = new ProfilePanel(user, market);
        tabs.addTab("Profile", profilePanel);
        refreshTable();
        refreshWallet();
        market.addListener(this);       // register as an observer
        startTimer();
    }

    // Creates the header, the tabbed pane and the status line.
    private void buildScreen() {
        setTitle("BullRun - " + user.getRole());
        setIconImage(BullRunLogo.image(128));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        getContentPane().setBackground(UITheme.BACKGROUND);

        headerLabel = new JLabel(" ");
        headerLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        headerLabel.setForeground(UITheme.TEXT);

        JButton logoutButton = new JButton("Logout");
        logoutButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                logout();
            }
        });
        UITheme.styleButton(logoutButton, false);
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(UITheme.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER),
                BorderFactory.createEmptyBorder(14, 22, 14, 22)));
        header.add(headerLabel, BorderLayout.CENTER);
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
        brand.setOpaque(false);
        brand.add(new JLabel(new BullRunLogo(36)));
        JLabel brandName = new JLabel("BullRun");
        brandName.setFont(new Font("SansSerif", Font.BOLD, 17));
        brandName.setForeground(UITheme.TEXT);
        brand.add(brandName);
        header.add(brand, BorderLayout.WEST);
        header.add(logoutButton, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        tabs = new JTabbedPane(JTabbedPane.TOP, JTabbedPane.SCROLL_TAB_LAYOUT);
        tabs.setFont(new Font("SansSerif", Font.BOLD, 13));
        tabs.setBackground(UITheme.BACKGROUND);
        add(tabs, BorderLayout.CENTER);

        statusLabel = new JLabel("Simulation prices · refresh every 2 seconds");
        statusLabel.setForeground(UITheme.MUTED);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(8, 22, 10, 22));
        add(statusLabel, BorderLayout.SOUTH);

        setMinimumSize(new java.awt.Dimension(390, 500));
        setSize(1060, 720);
        setLocationRelativeTo(null);
    }

    // Traders get two more tabs: Trade and Portfolio.
    private void addTraderTabs(final Trader trader) {
        final PortfolioPanel portfolio = new PortfolioPanel(trader, market);
        TradePanel trade = new TradePanel(trader, market, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                // a trade just happened: update the header and the portfolio tab
                refreshWallet();
                portfolio.refresh();
                profilePanel.refresh();
                saveTrader(trader);
            }
        });
        tabs.addTab("Trade", trade);
        tabs.addTab("Portfolio", portfolio);
    }

    // Writes the trader's data to a file, and tells the user if that did not work.
    private void saveTrader(Trader trader) {
        try {
            FileManager.save(trader, FileManager.fileNameFor(trader));
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Your data could not be saved: " + e.getMessage());
        }
    }

    // Stops the price updates, closes this window and goes back to the login window.
    private void logout() {
        timer.stop();
        market.removeAllListeners();    // the closed window and its tabs no longer need updates
        dispose();
        new LoginFrame(registry, market).setVisible(true);
    }

    /** Adds one more tab to the window (used for any extra page, e.g. the admin page). */
    public void addPage(String name, JPanel page) {
        tabs.addTab(name, page);
    }

    /** Updates the header text. Called after a trade so the wallet is up to date. */
    public void refreshWallet() {
        String text = "Welcome, " + user.getName() + "   ·   " + user.getRole();
        if (user instanceof Trader) {
            text = text + "      Wallet: $" + String.format("%,.2f", user.getWalletBalance());
        }
        headerLabel.setText(text);
    }

    // Builds the live market dashboard, source controls, quote cards, and chart.
    private JPanel buildMarketTab() {
        String[] columns = {"Symbol", "Price ($)", "Change", "Change %"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        marketTable = new JTable(tableModel);
        UITheme.styleTable(marketTable);
        marketTable.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        priceChart = new PriceChartPanel();
        marketTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && marketTable.getSelectedRow() >= 0) {
                int row = marketTable.getSelectedRow();
                selectedSymbol = String.valueOf(tableModel.getValueAt(row, 0));
                refreshSelectedChart();
            }
        });

        JPanel panel = new JPanel(new BorderLayout(0, 18));
        panel.setBackground(UITheme.BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(24, 28, 28, 28));
        JLabel title = new JLabel("Market overview");
        title.setFont(new Font("SansSerif", Font.BOLD, 26));
        title.setForeground(UITheme.TEXT);
        JLabel subtitle = new JLabel("Follow prices, compare movement, and explore history");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 14));
        subtitle.setForeground(UITheme.MUTED);
        JPanel heading = new JPanel(new BorderLayout(0, 5));
        heading.setOpaque(false);
        JPanel titleStack = new JPanel(new BorderLayout(0, 5));
        titleStack.setOpaque(false);
        titleStack.add(title, BorderLayout.NORTH);
        titleStack.add(subtitle, BorderLayout.CENTER);
        heading.add(titleStack, BorderLayout.WEST);

        dataSource = new JComboBox<>(new String[] {"Simulation", "Yahoo Finance"});
        dataSource.setToolTipText("Choose simulated prices or Yahoo Finance quotes. Live quotes may be delayed or unavailable.");
        refreshQuotesButton = new JButton("Refresh quotes");
        UITheme.styleButton(refreshQuotesButton, true);
        refreshQuotesButton.setToolTipText("Fetch the latest available quotes and daily history.");
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        controls.add(dataSource);
        controls.add(refreshQuotesButton);
        heading.add(controls, BorderLayout.EAST);
        dataSource.addActionListener(e -> setLiveMode(dataSource.getSelectedIndex() == 1));
        refreshQuotesButton.addActionListener(e -> {
            if (dataSource.getSelectedIndex() == 0) {
                dataSource.setSelectedIndex(1);
            } else {
                refreshLiveQuotes();
            }
        });

        JPanel metrics = new JPanel(new GridLayout(1, 2, 14, 0));
        metrics.setOpaque(false);
        stockCountLabel = addMetric(metrics, "LISTED STOCKS");
        gainingLabel = addMetric(metrics, "MOVING UP");
        JPanel top = new JPanel(new BorderLayout(0, 16));
        top.setOpaque(false);
        top.add(heading, BorderLayout.NORTH);
        top.add(metrics, BorderLayout.CENTER);
        panel.add(top, BorderLayout.NORTH);

        JScrollPane tableScroll = new JScrollPane(marketTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER));
        JSplitPane content = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableScroll, priceChart);
        content.setResizeWeight(0.62);
        content.setContinuousLayout(true);
        content.setBorder(null);
        panel.add(content, BorderLayout.CENTER);
        panel.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                boolean narrow = getWidth() < 780;
                heading.remove(controls);
                heading.add(controls, narrow ? BorderLayout.SOUTH : BorderLayout.EAST);
                controls.setLayout(new FlowLayout(narrow ? FlowLayout.LEFT : FlowLayout.RIGHT, 8, 0));
                metrics.setLayout(new GridLayout(narrow ? 2 : 1, narrow ? 1 : 2, 14, 10));
                int orientation = narrow ? JSplitPane.VERTICAL_SPLIT : JSplitPane.HORIZONTAL_SPLIT;
                if (content.getOrientation() != orientation) {
                    content.setOrientation(orientation);
                }
                metrics.revalidate();
            }
        });
        return panel;
    }

    private JLabel addMetric(JPanel parent, String title) {
        JPanel card = UITheme.surface();
        card.setLayout(new BorderLayout(0, 6));
        JLabel caption = new JLabel(title);
        caption.setFont(new Font("SansSerif", Font.BOLD, 11));
        caption.setForeground(UITheme.MUTED);
        JLabel value = new JLabel("0");
        value.setFont(new Font("SansSerif", Font.BOLD, 22));
        value.setForeground(UITheme.TEXT);
        card.add(caption, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        parent.add(card);
        return value;
    }
    // Starts a Swing Timer that asks the Market to update prices every 2 seconds.
    private void startTimer() {
        timer = new Timer(UPDATE_INTERVAL_MS, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (liveMode) {
                    refreshLiveQuotes();
                } else {
                    market.updatePrices();
                }
            }
        });
        timer.start();
    }

    // Called by the Market after every price update.
    @Override
    public void onPricesChanged() {
        refreshTable();
    }

    // Clears the table and fills it again from the current stock list.
    private void refreshTable() {
        String keepSymbol = selectedSymbol;
        int selectedRow = marketTable.getSelectedRow();
        if (selectedRow >= 0) {
            keepSymbol = String.valueOf(tableModel.getValueAt(selectedRow, 0));
        }
        tableModel.setRowCount(0);
        int gainingStocks = 0;
        int rowToSelect = -1;
        for (Stock stock : market.getStocks()) {
            ArrayList<Double> history = stock.getPriceHistory();
            double change = 0;
            double percent = 0;
            if (history.size() >= 2) {
                double previous = history.get(history.size() - 2);
                change = stock.getPrice() - previous;
                percent = change / previous * 100;
                if (change > 0) {
                    gainingStocks++;
                }
            }
            if (stock.getSymbol().equals(keepSymbol)) {
                rowToSelect = tableModel.getRowCount();
            }
            tableModel.addRow(new Object[] {
                stock.getSymbol(),
                String.format("%,.2f", stock.getPrice()),
                String.format("%+.2f", change),
                String.format("%+.2f%%", percent)
            });
        }
        if (rowToSelect < 0 && tableModel.getRowCount() > 0) {
            rowToSelect = 0;
        }
        if (rowToSelect >= 0) {
            marketTable.setRowSelectionInterval(rowToSelect, rowToSelect);
            selectedSymbol = String.valueOf(tableModel.getValueAt(rowToSelect, 0));
        } else {
            selectedSymbol = null;
        }
        stockCountLabel.setText(String.valueOf(market.getStocks().size()));
        gainingLabel.setText(gainingStocks + " of " + market.getStocks().size());
        refreshSelectedChart();
    }

    private void refreshSelectedChart() {
        if (priceChart == null || selectedSymbol == null) {
            return;
        }
        Stock stock = market.findStock(selectedSymbol);
        if (stock == null) {
            return;
        }
        List<Double> history = liveHistory.get(selectedSymbol);
        boolean liveHistorySelected = liveMode && history != null;
        if (history == null || !liveHistorySelected) {
            history = stock.getPriceHistory();
        }
        priceChart.setSeries(selectedSymbol, stock.getPrice(), history, liveHistorySelected);
    }

    private void setLiveMode(boolean enabled) {
        if (liveMode == enabled) {
            return;
        }
        liveMode = enabled;
        if (timer != null) {
            timer.setDelay(enabled ? LIVE_UPDATE_INTERVAL_MS : UPDATE_INTERVAL_MS);
            timer.setInitialDelay(enabled ? LIVE_UPDATE_INTERVAL_MS : UPDATE_INTERVAL_MS);
            timer.restart();
        }
        if (enabled) {
            statusLabel.setText("Yahoo Finance selected · fetching latest available quotes...");
            refreshLiveQuotes();
        } else {
            liveHistory.clear();
            statusLabel.setText("Simulation prices · refresh every 2 seconds");
            refreshSelectedChart();
        }
    }

    private void refreshLiveQuotes() {
        if (quoteRequestRunning) {
            return;
        }
        quoteRequestRunning = true;
        refreshQuotesButton.setEnabled(false);
        dataSource.setEnabled(false);
        statusLabel.setText("Connecting to Yahoo Finance...");

        SwingWorker<QuoteBatch, Void> worker = new SwingWorker<QuoteBatch, Void>() {
            @Override
            protected QuoteBatch doInBackground() throws Exception {
                QuoteBatch batch = new QuoteBatch();
                ArrayList<Stock> stocks = new ArrayList<>(market.getStocks());
                for (Stock stock : stocks) {
                    try {
                        batch.quotes.add(yahooClient.fetchQuote(stock.getSymbol()));
                    } catch (IOException e) {
                        batch.failures++;
                        batch.lastError = e.getMessage();
                    }
                    if (batch.quotes.size() + batch.failures < stocks.size()) {
                        Thread.sleep(250);
                    }
                }
                return batch;
            }

            @Override
            protected void done() {
                quoteRequestRunning = false;
                refreshQuotesButton.setEnabled(true);
                dataSource.setEnabled(true);
                try {
                    QuoteBatch batch = get();
                    if (batch.quotes.isEmpty()) {
                        throw new IOException(batch.lastError == null
                                ? "No quotes were returned." : batch.lastError);
                    }
                    Map<String, Double> prices = new HashMap<>();
                    for (YahooFinanceClient.Quote quote : batch.quotes) {
                        prices.put(quote.getSymbol(), quote.getPrice());
                        liveHistory.put(quote.getSymbol(), quote.getCloses());
                    }
                    market.applyLivePrices(prices);
                    String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
                    String message = "Yahoo Finance · updated " + batch.quotes.size()
                            + " quote(s) at " + time;
                    if (batch.failures > 0) {
                        message += " · " + batch.failures + " symbol(s) unavailable";
                    }
                    statusLabel.setText(message);
                    refreshSelectedChart();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    statusLabel.setText("Quote refresh was interrupted. Existing prices were kept.");
                } catch (Exception e) {
                    Throwable cause = e instanceof java.util.concurrent.ExecutionException
                            ? e.getCause() : e;
                    statusLabel.setText("Yahoo Finance unavailable · " + cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private static final class QuoteBatch {
        private final ArrayList<YahooFinanceClient.Quote> quotes = new ArrayList<>();
        private int failures;
        private String lastError;
    }
}
