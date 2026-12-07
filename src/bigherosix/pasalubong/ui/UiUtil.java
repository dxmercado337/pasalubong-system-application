package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.model.OrderLine;
import bigherosix.pasalubong.util.Validator;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.imageio.ImageIO;
import javax.swing.Icon;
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

    // Lighter shades of the same palette, used for borders, striped rows and grey text
    public static final Color BORDER = new Color(0xC9E3DE);
    public static final Color ROW_ALT = new Color(0xF4FBFA);
    public static final Color MUTED = new Color(0x5E7D77);
    public static final Color DANGER = new Color(0xBE2323);

    // Sets the palette on every Swing component; called once before the window opens.
    // The layout copies the NaviGrades style: white cards on a mint page, flat buttons,
    // thin borders, striped tables and soft status chips.
    public static void applyTheme() {
        // One font for the whole app, like NaviGrades (Segoe UI 13)
        Font font = new Font("Segoe UI", Font.PLAIN, 13);
        for (Object key : UIManager.getLookAndFeelDefaults().keySet()) {
            if (key.toString().endsWith(".font")) {
                UIManager.put(key, font);
            }
        }
        UIManager.put("Button.font", font.deriveFont(Font.BOLD));
        UIManager.put("TableHeader.font", font.deriveFont(Font.BOLD, 12f));

        // White cards; the mint page behind them is set in MainApp
        UIManager.put("Panel.background", Color.WHITE);
        UIManager.put("OptionPane.background", Color.WHITE);
        UIManager.put("Viewport.background", Color.WHITE);
        UIManager.put("RadioButton.background", Color.WHITE);
        UIManager.put("CheckBox.background", Color.WHITE);
        UIManager.put("Label.foreground", FOREST);
        UIManager.put("RadioButton.foreground", FOREST);
        UIManager.put("CheckBox.foreground", FOREST);

        // Flat buttons: no gradient, no focus box, some padding
        UIManager.put("Button.gradient", null);
        UIManager.put("Button.background", TEAL);
        UIManager.put("Button.foreground", Color.WHITE);
        UIManager.put("Button.select", FOREST);
        UIManager.put("Button.focus", new Color(0, 0, 0, 0));
        UIManager.put("Button.disabledText", new Color(0xA9C9C3));
        UIManager.put("Button.border", BorderFactory.createEmptyBorder(7, 14, 7, 14));

        // Text fields and boxes with a thin light border
        UIManager.put("TextField.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER), BorderFactory.createEmptyBorder(4, 6, 4, 6)));
        UIManager.put("PasswordField.border", UIManager.get("TextField.border"));
        UIManager.put("TextArea.border", UIManager.get("TextField.border"));
        UIManager.put("ComboBox.background", Color.WHITE);
        // A focused drop-down shows its value in the selection colour until something else is clicked,
        // so a light shade is used here; a dark one looked like the box was stuck
        UIManager.put("ComboBox.selectionBackground", BORDER);
        UIManager.put("ComboBox.selectionForeground", FOREST);
        UIManager.put("ComboBox.foreground", FOREST);
        // Same thin border as the text fields, so the arrow is inside the box.
        // The basic drop-down is used because the default one draws a second, darker box inside
        UIManager.put("ComboBoxUI", "javax.swing.plaf.basic.BasicComboBoxUI");
        UIManager.put("ComboBox.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER), BorderFactory.createEmptyBorder(3, 4, 3, 0)));
        UIManager.put("ComboBox.buttonBackground", Color.WHITE);
        UIManager.put("ComboBox.buttonShadow", BORDER);
        UIManager.put("ComboBox.buttonDarkShadow", FOREST);
        UIManager.put("ComboBox.buttonHighlight", Color.WHITE);

        // Flat scroll bars in the same light colours
        UIManager.put("ScrollBarUI", "javax.swing.plaf.basic.BasicScrollBarUI");
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("ScrollBar.track", ROW_ALT);
        UIManager.put("ScrollBar.thumb", BORDER);
        UIManager.put("ScrollBar.thumbHighlight", BORDER);
        UIManager.put("ScrollBar.thumbShadow", BORDER);
        UIManager.put("ScrollBar.thumbDarkShadow", BORDER);
        UIManager.put("ScrollBar.background", ROW_ALT);
        UIManager.put("ScrollPane.border", BorderFactory.createLineBorder(BORDER));

        // Tables: light header with dark text, every second row lightly shaded
        UIManager.put("TableHeader.background", MINT);
        UIManager.put("TableHeader.foreground", FOREST);
        UIManager.put("TableHeader.cellBorder", BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER), BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        UIManager.put("Table.alternateRowColor", ROW_ALT);
        UIManager.put("Table.gridColor", BORDER);
        UIManager.put("Table.foreground", FOREST);
        UIManager.put("Table.selectionBackground", TEAL);
        UIManager.put("Table.selectionForeground", Color.WHITE);
    }

    // ---------- Buttons ----------

    // An outlined button for less important actions like Back (NaviGrades "secondary" button)
    public static JButton secondaryButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(Color.WHITE);
        button.setForeground(FOREST);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER), BorderFactory.createEmptyBorder(6, 13, 6, 13)));
        return button;
    }

    // A red button for actions that delete or cancel something
    public static JButton dangerButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(DANGER);
        return button;
    }

    // ---------- Page parts ----------

    // The bar across the top of the window with the app's name
    public static JPanel headerBar() {
        JLabel name = new JLabel("PA-Salubong");
        name.setFont(name.getFont().deriveFont(Font.BOLD, 18f));
        name.setForeground(TEAL);
        JLabel tagline = new JLabel("Online Pasalubong Pre-Order");
        tagline.setForeground(MUTED);
        JPanel bar = row(logo(32), name, tagline);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER), BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        return bar;
    }

    // ---------- Labels ----------

    public static JLabel title(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 22f));
        label.setForeground(FOREST);
        // A line under the title, like the section headings in NaviGrades
        label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, TEAL), BorderFactory.createEmptyBorder(0, 0, 4, 0)));
        return label;
    }

    // A smaller heading for a part of a screen, e.g. "Change Password"
    public static JLabel subtitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 15f));
        label.setForeground(TEAL);
        label.setBorder(BorderFactory.createEmptyBorder(10, 0, 2, 0));
        return label;
    }

    // Bold text for the top row of an item list, like a table header
    public static JLabel columnHeader(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        label.setForeground(MUTED);
        return label;
    }

    // Grey text that explains why a button is disabled
    public static JLabel hint(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(MUTED);
        return label;
    }

    // Red text under a form field, empty until the field has a problem
    public static JLabel errorLabel() {
        JLabel label = new JLabel(" ");
        label.setForeground(Color.RED);
        return label;
    }

    // The logo picture, read once from assets/pasalubongLogo.png
    private static BufferedImage logoImage;

    public static BufferedImage logoImage() {
        if (logoImage == null) {
            try {
                logoImage = ImageIO.read(new File("assets/pasalubongLogo.png"));
            } catch (IOException e) {
                logoImage = null;
            }
            if (logoImage == null) {
                logoImage = drawnLogo();   // no logo file: use the bag drawn in code
            }
        }
        return logoImage;
    }

    // A pasalubong bag with "PA", drawn in code (used only if the logo file is missing)
    private static BufferedImage drawnLogo() {
        BufferedImage image = new BufferedImage(288, 288, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.scale(4, 4);
        g.setColor(TEAL);
        g.setStroke(new BasicStroke(4));
        g.drawArc(24, 4, 24, 26, 0, 180);          // the bag's handle
        g.fillRoundRect(8, 16, 56, 52, 14, 14);    // the bag
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24));
        g.drawString("PA", 20, 52);
        g.dispose();
        return image;
    }

    // Shrinks an image to pixels x pixels in halving steps, so the result stays smooth instead of jagged
    public static BufferedImage shrink(BufferedImage source, int pixels) {
        BufferedImage current = source;
        int width = source.getWidth();
        while (true) {
            width = Math.max(width / 2, pixels);
            BufferedImage next = new BufferedImage(width, width, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = next.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(current, 0, 0, width, width, null);
            g.dispose();
            current = next;
            if (width == pixels) {
                return current;
            }
        }
    }

    // Paints the logo at the screen's real pixel size. With Windows display scaling above 100%,
    // a plain ImageIcon is stretched up after being shrunk, which makes it look pixelated.
    private static class LogoIcon implements Icon {
        private final int size;
        private BufferedImage scaled;

        LogoIcon(int size) {
            this.size = size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            double screenScale = g2.getTransform().getScaleX();   // 1.25 at 125%, 1.5 at 150%, ...
            int pixels = (int) Math.round(size * screenScale);
            if (scaled == null || scaled.getWidth() != pixels) {
                scaled = shrink(logoImage(), pixels);
            }
            g2.translate(x, y);
            g2.scale(1 / screenScale, 1 / screenScale);   // draw one image pixel per screen pixel
            g2.drawImage(scaled, 0, 0, null);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }
    }

    // The app logo (UI-01), size x size
    public static JLabel logo(int size) {
        return new JLabel(new LogoIcon(size));
    }

    // The logo in the sizes Windows uses for the title bar and taskbar
    public static List<Image> windowIcons() {
        List<Image> icons = new ArrayList<>();
        for (int pixels : new int[] {16, 20, 24, 32, 40, 48, 64, 128, 256}) {
            icons.add(shrink(logoImage(), pixels));
        }
        return icons;
    }

    // A button that looks like a link (e.g. "Create an Account" on UI-01)
    public static JButton link(String text) {
        JButton button = new JButton("<html><u>" + text + "</u></html>");
        button.setForeground(TEAL);
        // No padding, so the link lines up with the text around it
        button.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    // A summary or reminder card that can be selected (UI-03 reminder, UI-10 summary cards)
    public static JButton card(String bigText, String smallText) {
        JButton card = new JButton("<html><center><font size='+2'><b>" + bigText + "</b></font><br>"
                + smallText + "</center></html>");
        card.setBackground(ROW_ALT);
        card.setForeground(FOREST);
        // Thin border with a thicker teal strip on the left
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 4, 0, 0, TEAL),
                        BorderFactory.createMatteBorder(1, 0, 1, 1, BORDER)),
                BorderFactory.createEmptyBorder(12, 20, 12, 20)));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return card;
    }

    // A banner across the screen, e.g. "Your application is under review" (UI-10)
    public static JLabel banner(String text) {
        JLabel label = new JLabel(text);
        label.setOpaque(true);
        label.setBackground(new Color(0xFFFADA));
        label.setFont(label.getFont().deriveFont(Font.BOLD, 14f));
        label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xC8AA32)),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        return label;
    }

    // A coloured badge for a status, e.g. In Progress, Paid, Open or Inactive.
    // Like the NaviGrades remarks: coloured text on a light tint of the same colour, with a border
    public static JLabel badge(String status) {
        Color color = badgeColor(status);
        JLabel label = new JLabel(status, SwingConstants.CENTER);
        label.setOpaque(true);
        label.setBackground(mix(color, Color.WHITE, 0.88));
        label.setForeground(color);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(mix(color, Color.WHITE, 0.6)),
                BorderFactory.createEmptyBorder(1, 8, 1, 8)));
        return label;
    }

    // Mixes two colours; amount 0 gives a, amount 1 gives b
    private static Color mix(Color a, Color b, double amount) {
        int red = (int) (a.getRed() + (b.getRed() - a.getRed()) * amount);
        int green = (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * amount);
        int blue = (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * amount);
        return new Color(red, green, blue);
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
                JPanel cell = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 3));
                // Keeps the striped rows: every second row is shaded
                Color rowColor = row % 2 == 0 ? t.getBackground() : ROW_ALT;
                cell.setBackground(selected ? t.getSelectionBackground() : rowColor);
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
        table.setRowHeight(30);
        // Only lines between rows, like the NaviGrades tables
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        // Some space on the left of each cell so the text does not touch the edge
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focused, int row, int col) {
                super.getTableCellRendererComponent(t, value, selected, focused, row, col);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return this;
            }
        });
        // Header text on the left, over the cell text
        DefaultTableCellRenderer header = (DefaultTableCellRenderer) table.getTableHeader().getDefaultRenderer();
        header.setHorizontalAlignment(SwingConstants.LEFT);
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
            Component field = (Component) labelsAndFields[i + 1];
            boolean fieldIsText = field instanceof JLabel;
            // The label sits at the top of its row, level with the first line of the field
            // (a field may have an error label under it)
            c.anchor = GridBagConstraints.NORTHWEST;
            c.insets = new Insets(fieldIsText ? 4 : 10, 4, 4, 4);
            // A label is usually text; a JLabel can be passed when the screen changes its text later
            panel.add(label instanceof JLabel ? (JLabel) label : new JLabel((String) label), c);
            c.gridx = 1;
            c.insets = new Insets(4, 4, 4, 4);
            // Text values and badges keep their own width; input fields fill the column
            c.fill = fieldIsText ? GridBagConstraints.NONE : GridBagConstraints.HORIZONTAL;
            panel.add(field, c);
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
