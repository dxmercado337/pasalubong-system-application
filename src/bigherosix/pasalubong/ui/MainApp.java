package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.cheatsheet.CheatsheetWindow;
import bigherosix.pasalubong.cheatsheet.DemoData;
import bigherosix.pasalubong.cheatsheet.Preset;
import bigherosix.pasalubong.cheatsheet.SqlSpy;
import bigherosix.pasalubong.config.DBConnection;
import bigherosix.pasalubong.dao.CustomerDAO;
import bigherosix.pasalubong.dao.ProductDAO;
import bigherosix.pasalubong.dao.VendorDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.model.Product;
import bigherosix.pasalubong.model.Vendor;
import java.awt.BorderLayout;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Deque;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/**
 * PA-Salubong: Online Pasalubong Pre-Order System.
 * Opens the app window and moves between the screens; everyone starts at the Main Portal (UI-01).
 *
 * @author Kaile Chemf Corpuz
 * @author Lance Derick Hsia
 * @author Kim Jerald Mendoza
 * @author Dylan Xchyler Mercado
 * @author Mharc Khevin Nones
 * @author Ahron John Sahagun
 */
public class MainApp {

    private Connection conn;
    private final JFrame frame = new JFrame("PA-Salubong: Online Pasalubong Pre-Order");
    // Screens the user came from, so Back can return to them
    private final Deque<Screen> history = new ArrayDeque<>();
    private Screen current;
    // The mint area that holds the current screen
    private final JPanel page = new JPanel(new BorderLayout());

    public MainApp(Connection conn) {
        // The cheatsheet window watches the SQL the app runs through this connection
        this.conn = SqlSpy.wrap(conn);
    }

    public static void main(String[] args) {
        Connection conn;
        try {
            conn = DBConnection.getConnection();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Cannot connect to the database:\n" + e.getMessage(),
                    "PA-Salubong", JOptionPane.ERROR_MESSAGE);
            return;
        }
        SwingUtilities.invokeLater(() -> new MainApp(conn).start());
    }

    private void start() {
        UiUtil.applyTheme();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                try {
                    conn.close();
                } catch (SQLException ignored) {
                    // the app is closing anyway
                }
            }
        });
        frame.setIconImages(UiUtil.windowIcons());   // the logo in the title bar and taskbar
        frame.setSize(1100, 720);
        frame.setLocationRelativeTo(null);
        buildWindow();
        frame.setVisible(true);
        // The cheatsheet opens as a second window; F1 shows it again after it is closed
        CheatsheetWindow.setPresetRunner(this::runPreset);
        // Reset demo data: run BigHeroSixFin.sql again, then start over at the log-in screen
        CheatsheetWindow.setResetRunner(() -> {
            DemoData.reset(getConnection());
            showFirst(new LoginScreen(this, "The demo data was reset. Log in again."));
        });
        CheatsheetWindow.open(frame);
        frame.getRootPane().registerKeyboardAction(e -> CheatsheetWindow.open(frame),
                KeyStroke.getKeyStroke(KeyEvent.VK_F1, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        showFirst(new LoginScreen(this, null));
        frame.toFront();
    }

    // A cheatsheet scenario's Start button: logs in as a sample account, exactly like the log-in screen,
    // then opens the scenario's first screen through the usual screens so Back still works
    private void runPreset(Preset preset) {
        try {
            if (preset.loggedOut()) {
                showFirst(new LoginScreen(this, null));
                if (preset.target().equals("register")) {
                    open(new RegisterScreen(this));
                }
            } else if (preset.role().equals("vendor")) {
                Vendor vendor = new VendorDAO().logIn(getConnection(), preset.email(), preset.password());
                if (vendor == null) {
                    presetFailed(preset);
                    return;
                }
                int id = vendor.getVendorId();
                showFirst(new VendorHomeScreen(this, id));
                switch (preset.target()) {
                    case "vendor-orders" -> open(new VendorOrdersScreen(this, id, false));
                    case "vendor-today" -> open(new VendorOrdersScreen(this, id, true));
                    case "vendor-order" -> {
                        open(new VendorOrdersScreen(this, id, false));
                        open(new VendorOrderDetailScreen(this, id, preset.orderId()));
                    }
                    case "stalls" -> open(new StallScreen(this, id));
                    case "products" -> open(new ProductScreen(this, id, null));
                    case "account" -> open(new VendorAccountScreen(this, id));
                    default -> { }   // stay on Vendor Home
                }
            } else {
                Customer customer = new CustomerDAO().logIn(getConnection(), preset.email(), preset.password());
                if (customer == null) {
                    presetFailed(preset);
                    return;
                }
                int id = customer.getCustomerId();
                CustomerHomeScreen home = new CustomerHomeScreen(this, id);
                showFirst(home);
                switch (preset.target()) {
                    case "catalog" -> open(new CatalogScreen(this, id, home.cart()));
                    case "cart", "checkout" -> {
                        // Fill the cart with the example's products, as if they were added in the catalog
                        for (var item : preset.cartItems().entrySet()) {
                            Product product = new ProductDAO().findCatalogProduct(getConnection(), item.getKey());
                            if (product != null) {
                                home.cart().add(new CartItem(product, item.getValue()));
                            }
                        }
                        open(new CatalogScreen(this, id, home.cart()));
                        open(new CartScreen(this, id, home.cart()));
                        if (preset.target().equals("checkout")) {
                            open(new CheckoutScreen(this, id, home.cart()));
                        }
                    }
                    case "orders" -> open(new OrderHistoryScreen(this, id));
                    case "order", "manage", "pay" -> {
                        open(new OrderHistoryScreen(this, id));
                        open(new OrderDetailScreen(this, id, preset.orderId()));
                        if (preset.target().equals("manage")) {
                            open(new ManageOrderScreen(this, id, preset.orderId()));
                        } else if (preset.target().equals("pay")) {
                            open(new PayScreen(this, id, preset.orderId()));
                        }
                    }
                    case "account" -> open(new CustomerAccountScreen(this, id));
                    default -> { }   // stay on Customer Home
                }
            }
        } catch (SQLException e) {
            UiUtil.showError(frame, e);
        }
        frame.toFront();
    }

    private void presetFailed(Preset preset) {
        UiUtil.showWarning(frame, "Could not log in as " + preset.who() + " (" + preset.email() + ").\n"
                + "The sample data may have changed: reload BigHeroSixFin.sql to reset it.");
    }

    // Returns the database connection. If MySQL was restarted or the connection timed out
    // (for example after the laptop slept), a new connection is opened first.
    public Connection getConnection() throws SQLException {
        if (!conn.isValid(2)) {
            conn = SqlSpy.wrap(DBConnection.getConnection());
        }
        return conn;
    }

    // Opens a screen; Back on it returns to the current screen
    public void open(Screen next) {
        history.push(current);
        show(next);
    }

    // Returns to the previous screen and reloads it
    public void back() {
        if (!history.isEmpty()) {
            show(history.pop());
        }
    }

    // Goes back to the home screen, then opens a screen from there (used after checkout)
    public void openFromHome(Screen next) {
        while (history.size() > 1) {
            history.pop();
        }
        current = history.pop();
        open(next);
    }

    // Starts over with no Back history: after logging in, logging out or deleting an account
    public void showFirst(Screen first) {
        history.clear();
        show(first);
    }

    private void show(Screen screen) {
        current = screen;
        CheatsheetWindow.screenShown(screen);
        screen.refresh();
        page.removeAll();
        page.add(screen, BorderLayout.CENTER);
        page.revalidate();
        page.repaint();
    }

    // The window: header bar on top, the mint page with the current screen below it
    private void buildWindow() {
        page.setBackground(UiUtil.MINT);
        page.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        JPanel window = new JPanel(new BorderLayout());
        window.add(UiUtil.headerBar(), BorderLayout.NORTH);
        window.add(page, BorderLayout.CENTER);
        frame.setContentPane(window);
    }
}
