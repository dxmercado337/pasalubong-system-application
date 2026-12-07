package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.model.OrderLine;
import bigherosix.pasalubong.util.Validator;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

// Small helpers shared by the screens: labels, dialogs, tables, pickers and formatting
public class UiUtil {

    public static final String[] PAYMENT_METHODS = {"QRPH", "Debit/Credit Card", "Cash-in-Hand"};
    public static final String[] ORDER_STATUSES = {"In Progress", "Ready for Pickup", "Completed", "Cancelled"};
    public static final String[] PAYMENT_STATUSES = {"Pending", "Paid", "Refunded"};
    public static final String ANY = "Any";
    public static final int MAX_QUANTITY = 99;

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    // The app's colour palette: mint background, teal buttons, deep forest green text
    public static final Color MINT = new Color(0xEBF7F5);
    public static final Color TEAL = new Color(0x1A7065);
    public static final Color FOREST = new Color(0x00352B);

    // Sets the palette on every Swing component; called once before the window opens
    public static void applyTheme() {
        UIManager.put("Panel.background", MINT);
        UIManager.put("OptionPane.background", MINT);
        UIManager.put("Viewport.background", MINT);
        UIManager.put("RadioButton.background", MINT);
        UIManager.put("Label.foreground", FOREST);
        UIManager.put("RadioButton.foreground", FOREST);
        UIManager.put("Button.background", TEAL);
        UIManager.put("Button.foreground", Color.WHITE);
        UIManager.put("Button.select", FOREST);
        UIManager.put("Button.disabledText", new Color(0xA9C9C3));
        UIManager.put("TableHeader.background", FOREST);
        UIManager.put("TableHeader.foreground", Color.WHITE);
        UIManager.put("Table.selectionBackground", TEAL);
        UIManager.put("Table.selectionForeground", Color.WHITE);
    }

    // ---------- Labels ----------

    public static JLabel title(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 20f));
        label.setForeground(FOREST);
        return label;
    }

    // Grey text that explains why a button is disabled
    public static JLabel hint(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(Color.GRAY);
        return label;
    }

    // Red text under a form field, empty until the field has a problem
    public static JLabel errorLabel() {
        JLabel label = new JLabel(" ");
        label.setForeground(Color.RED);
        return label;
    }

    // The app logo (UI-01): a pasalubong bag with "PA", drawn in code so no image file is needed
    public static JLabel logo() {
        BufferedImage image = new BufferedImage(72, 72, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(TEAL);
        g.setStroke(new BasicStroke(4));
        g.drawArc(24, 4, 24, 26, 0, 180);          // the bag's handle
        g.fillRoundRect(8, 16, 56, 52, 14, 14);    // the bag
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24));
        g.drawString("PA", 20, 52);
        g.dispose();
        return new JLabel(new ImageIcon(image));
    }

    // A button that looks like a link (e.g. "Create an Account" on UI-01)
    public static JButton link(String text) {
        JButton button = new JButton("<html><u>" + text + "</u></html>");
        button.setForeground(TEAL);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    // A summary or reminder card that can be selected (UI-03 reminder, UI-10 summary cards)
    public static JButton card(String bigText, String smallText) {
        JButton card = new JButton("<html><center><font size='+2'><b>" + bigText + "</b></font><br>"
                + smallText + "</center></html>");
        card.setBackground(Color.WHITE);
        card.setForeground(FOREST);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TEAL, 2),
                BorderFactory.createEmptyBorder(10, 20, 10, 20)));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return card;
    }

    // A banner across the screen, e.g. "Your application is under review" (UI-10)
    public static JLabel banner(String text) {
        JLabel label = new JLabel(text);
        label.setOpaque(true);
        label.setBackground(new Color(255, 236, 179));
        label.setFont(label.getFont().deriveFont(Font.BOLD, 14f));
        label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(214, 125, 0)),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        return label;
    }

    // A coloured badge for a status, e.g. In Progress, Paid, Open or Inactive
    public static JLabel badge(String status) {
        JLabel label = new JLabel(status, SwingConstants.CENTER);
        label.setOpaque(true);
        label.setBackground(badgeColor(status));
        label.setForeground(Color.WHITE);
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        label.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        return label;
    }

    private static Color badgeColor(String status) {
        switch (status) {
            case "In Progress":
                return new Color(33, 102, 172);
            case "Ready for Pickup":
            case "Pending":
                return new Color(214, 125, 0);
            case "Completed":
            case "Paid":
            case "Open":
            case "Active":
                return TEAL;
            case "Refunded":
                return new Color(123, 31, 162);
            default:   // Cancelled, Closed, Inactive, No payment
                return Color.GRAY;
        }
    }

    // Shows the cells of a table column as badges
    public static void badgeColumn(JTable table, int column) {
        table.getColumnModel().getColumn(column).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focused, int row, int col) {
                JPanel cell = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 2));
                cell.setBackground(selected ? t.getSelectionBackground() : t.getBackground());
                cell.add(badge(String.valueOf(value)));
                return cell;
            }
        });
    }

    // Places the cells of one item row in a grid: an item list with its own buttons on each row
    public static void addRow(JPanel grid, int row, JComponent... cells) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(3, 6, 3, 6);
        c.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < cells.length; i++) {
            c.gridx = i;
            grid.add(cells[i], c);
        }
    }

    // ---------- Dialogs ----------

    // Messages raised by our procedures and trigger (SIGNAL SQLSTATE '45000') are shown as-is
    public static void showError(Component parent, SQLException e) {
        String message = "45000".equals(e.getSQLState()) ? e.getMessage() : "Database error: " + e.getMessage();
        JOptionPane.showMessageDialog(parent, message, "PA-Salubong", JOptionPane.ERROR_MESSAGE);
    }

    public static void showMessage(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "PA-Salubong", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void showWarning(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "PA-Salubong", JOptionPane.WARNING_MESSAGE);
    }

    public static boolean confirm(Component parent, String question) {
        return JOptionPane.showConfirmDialog(parent, question, "PA-Salubong", JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
    }

    // ---------- Account checks (UI-09 and UI-14) ----------

    // Returns the first problem with an edited profile, or null when it can be saved
    public static String checkProfile(String name, String email, String contactNo,
                                      boolean emailTaken, boolean contactNoTaken) {
        if (name.isEmpty()) {
            return "The name is required.";
        }
        if (Validator.isTooLong(name, Validator.MAX_NAME)) {
            return "The name can have at most " + Validator.MAX_NAME + " characters.";
        }
        if (Validator.isTooLong(email, Validator.MAX_NAME)) {
            return "The email can have at most " + Validator.MAX_NAME + " characters.";
        }
        if (!Validator.isValidEmail(email)) {
            return "Enter an email in the form name@domain.com.";
        }
        if (emailTaken) {
            return "This email belongs to another account.";
        }
        if (!Validator.isValidContactNo(contactNo)) {
            return "The contact number must be 09 followed by 9 digits.";
        }
        if (contactNoTaken) {
            return "This contact number belongs to another account.";
        }
        return null;
    }

    // Returns the problem with a new password, or null when it can be saved
    public static String checkNewPassword(String password, String confirm) {
        if (!Validator.isValidPassword(password)) {
            return "The new password must be at least 6 characters.";
        }
        if (!password.equals(confirm)) {
            return "The new passwords do not match.";
        }
        return null;
    }

    // ---------- Formatting ----------

    public static String peso(BigDecimal amount) {
        return amount == null ? "-" : String.format("P%,.2f", amount);
    }

    public static String format(LocalDateTime dateTime) {
        return dateTime == null ? "-" : dateTime.format(DATE_TIME);
    }

    public static String format(LocalTime time) {
        return time == null ? "-" : time.format(TIME);
    }

    // ---------- Tables ----------

    // A table model whose cells cannot be typed into
    public static DefaultTableModel tableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static JTable table(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.setRowHeight(24);
        return table;
    }

    // The items of one order (vw_order_lines)
    public static JTable linesTable(List<OrderLine> lines) {
        DefaultTableModel model = tableModel("Product", "Quantity", "Unit Price", "Subtotal");
        for (OrderLine line : lines) {
            model.addRow(new Object[]{line.getProductName(), line.getQuantity(),
                    peso(line.getUnitPriceAtOrder()), peso(line.getSubtotal())});
        }
        return table(model);
    }

    public static void onDoubleClick(JTable table, Runnable action) {
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    action.run();
                }
            }
        });
    }

    // ---------- Layout ----------

    // Components side by side, left-aligned
    public static JPanel row(JComponent... components) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        for (JComponent c : components) {
            panel.add(c);
        }
        return panel;
    }

    // A form of label and field pairs: form("Email", emailField, "Password", passwordField, ...)
    // A field may be any component, for example a panel holding the field and its error label
    public static JPanel form(Object... labelsAndFields) {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < labelsAndFields.length; i += 2) {
            c.gridy = i / 2;
            c.gridx = 0;
            c.fill = GridBagConstraints.NONE;
            Object label = labelsAndFields[i];
            // A label is usually text; a JLabel can be passed when the screen changes its text later
            panel.add(label instanceof JLabel ? (JLabel) label : new JLabel((String) label), c);
            c.gridx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            panel.add((Component) labelsAndFields[i + 1], c);
        }
        // Keeps the form at its full size on the left side of the screen
        return row(panel);
    }

    // ---------- Pickers ----------

    // Pick-up dates: today up to 30 days ahead (BR-07)
    public static JComboBox<LocalDate> pickupDateBox() {
        JComboBox<LocalDate> box = new JComboBox<>();
        LocalDate today = LocalDate.now();
        for (int i = 0; i <= 30; i++) {
            box.addItem(today.plusDays(i));
        }
        return box;
    }

    // Fills a time picker with times every 30 minutes from 'from' to 'to', both included
    public static void fillTimes(JComboBox<LocalTime> box, LocalTime from, LocalTime to) {
        box.removeAllItems();
        LocalTime time = from;
        while (!time.isAfter(to)) {
            box.addItem(time);
            if (time.plusMinutes(30).isBefore(time)) {
                break;   // passed midnight
            }
            time = time.plusMinutes(30);
        }
    }

    // Reads an optional date filter typed as yyyy-MM-dd; blank means "any"
    public static LocalDate readDate(JTextField field, String name) {
        String text = field.getText().trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(name + ": use the format yyyy-MM-dd, for example 2026-12-20.");
        }
    }

    // Runs an action each time the text of any of the fields changes
    public static void whenTyped(Runnable action, JTextField... fields) {
        DocumentListener listener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                action.run();
            }
        };
        for (JTextField field : fields) {
            field.getDocument().addDocumentListener(listener);
        }
    }
}
