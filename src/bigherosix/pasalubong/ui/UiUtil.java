package bigherosix.pasalubong.ui;

import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import bigherosix.pasalubong.model.OrderLine;
import bigherosix.pasalubong.util.Validator;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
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

    // ---------- Labels ----------

    public static JLabel title(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 20f));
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
