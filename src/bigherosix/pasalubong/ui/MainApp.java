package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.config.DBConnection;
import java.awt.BorderLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Deque;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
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
        this.conn = conn;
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
        showFirst(new LoginScreen(this, null));
        frame.setVisible(true);
    }

    // Returns the database connection. If MySQL was restarted or the connection timed out
    // (for example after the laptop slept), a new connection is opened first.
    public Connection getConnection() throws SQLException {
        if (!conn.isValid(2)) {
            conn = DBConnection.getConnection();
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
