package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.model.Order;
import bigherosix.pasalubong.model.OrderLine;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class UiHelper {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    // the app's colours: mint page, teal buttons, deep forest green text
    public static final Color MINT = new Color(0xEBF7F5);
    public static final Color TEAL = new Color(0x1A7065);
    public static final Color FOREST = new Color(0x00352B);
    public static final Color BORDER = new Color(0xC9E3DE);
    public static final Color ROW_ALT = new Color(0xF4FBFA);
    public static final Color MUTED = new Color(0x5E7D77);
    public static final Color DANGER = new Color(0xBE2323);

    private static final String LOGO_FILE = "assets/pasalubongLogo.png";

    // sets the colours and font of every Swing component; called once when the app starts
    public static void applyTheme() {
        Font font = new Font("Segoe UI", Font.PLAIN, 13);
        for (Object key : UIManager.getLookAndFeelDefaults().keySet()) {
            if (key.toString().endsWith(".font")) {
                UIManager.put(key, font);
            }
        }
        UIManager.put("Button.font", font.deriveFont(Font.BOLD));
        UIManager.put("TableHeader.font", font.deriveFont(Font.BOLD, 12f));

        // white cards with dark green text
        UIManager.put("Panel.background", Color.WHITE);
        UIManager.put("OptionPane.background", Color.WHITE);
        UIManager.put("Viewport.background", Color.WHITE);
        UIManager.put("RadioButton.background", Color.WHITE);
        UIManager.put("CheckBox.background", Color.WHITE);
        UIManager.put("Label.foreground", FOREST);
        UIManager.put("RadioButton.foreground", FOREST);
        UIManager.put("CheckBox.foreground", FOREST);
        UIManager.put("TitledBorder.titleColor", TEAL);
        UIManager.put("TitledBorder.border", BorderFactory.createLineBorder(BORDER));

        // flat teal buttons
        UIManager.put("Button.gradient", null);
        UIManager.put("Button.background", TEAL);
        UIManager.put("Button.foreground", Color.WHITE);
        UIManager.put("Button.select", FOREST);
        UIManager.put("Button.focus", new Color(0, 0, 0, 0));
        UIManager.put("Button.disabledText", new Color(0xA9C9C3));
        UIManager.put("Button.border", BorderFactory.createEmptyBorder(7, 14, 7, 14));

        // text fields and drop-downs with a thin light border
        UIManager.put("TextField.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER), BorderFactory.createEmptyBorder(4, 6, 4, 6)));
        UIManager.put("PasswordField.border", UIManager.get("TextField.border"));
        UIManager.put("FormattedTextField.border", UIManager.get("TextField.border"));
        UIManager.put("TextArea.border", UIManager.get("TextField.border"));
        UIManager.put("ComboBoxUI", "javax.swing.plaf.basic.BasicComboBoxUI");
        UIManager.put("ComboBox.background", Color.WHITE);
        UIManager.put("ComboBox.foreground", FOREST);
        UIManager.put("ComboBox.selectionBackground", BORDER);
        UIManager.put("ComboBox.selectionForeground", FOREST);
        UIManager.put("ComboBox.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER), BorderFactory.createEmptyBorder(3, 4, 3, 0)));
        UIManager.put("ComboBox.buttonBackground", Color.WHITE);
        UIManager.put("ComboBox.buttonShadow", BORDER);
        UIManager.put("ComboBox.buttonDarkShadow", FOREST);
        UIManager.put("ComboBox.buttonHighlight", Color.WHITE);

        // flat scroll bars
        UIManager.put("ScrollBarUI", "javax.swing.plaf.basic.BasicScrollBarUI");
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("ScrollBar.track", ROW_ALT);
        UIManager.put("ScrollBar.thumb", BORDER);
        UIManager.put("ScrollBar.thumbHighlight", BORDER);
        UIManager.put("ScrollBar.thumbShadow", BORDER);
        UIManager.put("ScrollBar.thumbDarkShadow", BORDER);
        UIManager.put("ScrollBar.background", ROW_ALT);
        UIManager.put("ScrollPane.border", BorderFactory.createLineBorder(BORDER));

        // tables: mint header, striped rows, teal selection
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

    // the logo, shrunk to size x size; null if the picture file is missing
    public static ImageIcon logo(int size) {
        ImageIcon icon = new ImageIcon(LOGO_FILE);
        if (icon.getIconWidth() <= 0) {
            return null;
        }
        return new ImageIcon(icon.getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH));
    }

    // the whole window: header bar with the logo on top, and the screen as a white card on a mint page.
    // Every screen is the same 1100 x 720 window, so moving between screens looks like one window
    public static void setPage(JFrame frame, JPanel content) {
        ImageIcon icon = new ImageIcon(LOGO_FILE);
        if (icon.getIconWidth() > 0) {
            frame.setIconImage(icon.getImage());   // logo in the title bar and taskbar
        }
        frame.setTitle("PA-Salubong: Online Pasalubong Pre-Order");

        JLabel name = new JLabel("PA-Salubong");
        name.setFont(name.getFont().deriveFont(Font.BOLD, 18f));
        name.setForeground(TEAL);
        name.setIcon(logo(32));
        name.setIconTextGap(8);
        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        header.add(name);
        header.add(newHint("Online Pasalubong Pre-Order"));
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER), BorderFactory.createEmptyBorder(6, 10, 6, 10)));

        content.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER), BorderFactory.createEmptyBorder(15, 20, 15, 20)));
        JPanel page = new JPanel(new BorderLayout());
        page.setBackground(MINT);
        page.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        page.add(content, BorderLayout.CENTER);

        JPanel window = new JPanel(new BorderLayout());
        window.add(header, BorderLayout.NORTH);
        window.add(page, BorderLayout.CENTER);
        frame.setContentPane(window);

        // the new screen opens where the screen before it was, with the same size
        Frame previous = null;
        for (Frame f : Frame.getFrames()) {
            if (f != frame && f.isVisible()) {
                previous = f;
            }
        }
        if (previous != null) {
            frame.setBounds(previous.getBounds());
            frame.setExtendedState(previous.getExtendedState());
        } else {
            frame.setSize(1100, 720);
            frame.setLocationRelativeTo(null);
        }
    }

    // a screen's content: a white card with space between its top, middle and bottom parts
    public static JPanel newContent() {
        return new JPanel(new BorderLayout(10, 10));
    }

    // components placed in a column, top to bottom, each one on its own left-aligned row
    public static JPanel newColumn(JComponent... rows) {
        JPanel column = new JPanel();
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        for (JComponent r : rows) {
            column.add(r);
        }
        return column;
    }

    // components side by side, left-aligned
    public static JPanel newRow(JComponent... components) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        for (JComponent c : components) {
            row.add(c);
        }
        return row;
    }

    // a smaller heading for a part of a screen, e.g. "Change Password"
    public static JLabel newSubtitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 15f));
        label.setForeground(TEAL);
        label.setBorder(BorderFactory.createEmptyBorder(10, 0, 2, 0));
        return label;
    }

    // bold grey text for the top row of an item list, like a table header
    public static JLabel newColumnHeader(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        label.setForeground(MUTED);
        return label;
    }

    // red text under a form field, empty until the field has a problem
    public static JLabel newErrorLabel() {
        JLabel label = new JLabel(" ");
        label.setForeground(Color.RED);
        return label;
    }

    // a field with its error label underneath
    public static JPanel withError(JComponent field, JLabel error) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(field, BorderLayout.CENTER);
        panel.add(error, BorderLayout.SOUTH);
        return panel;
    }

    // a button that looks like an underlined link, e.g. "Create an Account"
    public static JButton newLink(String text) {
        JButton button = new JButton("<html><u>" + text + "</u></html>");
        button.setForeground(TEAL);
        button.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    // a card that can be clicked, with a big number or word and a line of text under it
    public static JButton newCard(String bigText, String smallText) {
        JButton card = new JButton("<html><center><font size='+2'><b>" + bigText + "</b></font><br>"
                + smallText + "</center></html>");
        card.setBackground(ROW_ALT);
        card.setForeground(FOREST);
        // thin border with a thicker teal strip on the left
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 4, 0, 0, TEAL),
                        BorderFactory.createMatteBorder(1, 0, 1, 1, BORDER)),
                BorderFactory.createEmptyBorder(12, 20, 12, 20)));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return card;
    }

    // a yellow notice across the screen, e.g. "Your application is under review."
    public static JLabel newBanner(String text) {
        JLabel label = new JLabel(text);
        label.setOpaque(true);
        label.setBackground(new Color(0xFFFADA));
        label.setFont(label.getFont().deriveFont(Font.BOLD, 14f));
        label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xC8AA32)),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        return label;
    }

    // a coloured badge for a status, e.g. In Progress, Paid, Open or Inactive:
    // coloured text on a light shade of the same colour, with a border
    public static JLabel newBadge(String status) {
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

    // mixes two colours; amount 0 gives a, amount 1 gives b
    private static Color mix(Color a, Color b, double amount) {
        int red = (int) (a.getRed() + (b.getRed() - a.getRed()) * amount);
        int green = (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * amount);
        int blue = (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * amount);
        return new Color(red, green, blue);
    }

    private static Color badgeColor(String status) {
        if (status.equals("In Progress")) {
            return new Color(33, 102, 172);
        }
        if (status.equals("Ready for Pickup") || status.equals("Pending") || status.equals("Ongoing Verification")) {
            return new Color(214, 125, 0);
        }
        if (status.equals("Completed") || status.equals("Paid") || status.equals("Open")
                || status.equals("Active") || status.equals("Verified")) {
            return TEAL;
        }
        if (status.equals("Refunded")) {
            return new Color(123, 31, 162);
        }
        return Color.GRAY;   // Cancelled, Closed, Inactive, No payment
    }

    // shows the cells of a table column as badges
    public static void showAsBadges(JTable table, int column) {
        table.getColumnModel().getColumn(column).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focused, int row, int col) {
                JPanel cell = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 3));
                // keeps the striped rows: every second row is shaded
                Color rowColor = row % 2 == 0 ? t.getBackground() : ROW_ALT;
                cell.setBackground(selected ? t.getSelectionBackground() : rowColor);
                cell.add(newBadge(String.valueOf(value)));
                return cell;
            }
        });
    }

    // places the cells of one item row in a grid, for a list with its own buttons on each row
    public static void addGridRow(JPanel grid, int row, JComponent... cells) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(3, 6, 3, 6);
        c.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < cells.length; i++) {
            c.gridx = i;
            grid.add(cells[i], c);
        }
    }

    // a table of the items of one order
    public static JTable newLinesTable(List<OrderLine> lines) {
        DefaultTableModel model = newTableModel(new String[]{"Product", "Quantity", "Unit Price", "Subtotal"});
        for (OrderLine line : lines) {
            model.addRow(new Object[]{line.getProductName(), line.getQuantity(),
                    money(line.getUnitPriceAtOrder()), money(line.getSubtotal())});
        }
        return newTable(model);
    }

    // the payment of an order in one line, e.g. "QRPH, Paid, ref. QR-261218-123456"
    public static String paymentText(Order order) {
        if (order.getPaymentMethod() == null) {
            return "none (the order was cancelled before payment)";
        }
        String text = order.getPaymentMethod() + ", " + order.getPaymentStatus();
        if (order.getReferenceNo() != null) {
            text = text + ", ref. " + order.getReferenceNo();
        }
        return text;
    }

    // runs an action when a table row is double-clicked
    public static void onDoubleClick(JTable table, Runnable action) {
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() != -1) {
                    action.run();
                }
            }
        });
    }

    // pick-up dates: today up to 30 days ahead
    public static JComboBox<LocalDate> newPickupDateBox() {
        JComboBox<LocalDate> box = new JComboBox<>();
        LocalDate today = LocalDate.now();
        for (int i = 0; i <= 30; i++) {
            box.addItem(today.plusDays(i));
        }
        return box;
    }

    // fills a time picker with times every 30 minutes from 'from' to 'to'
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

    // "08:00 - 18:00"
    public static String hours(LocalTime open, LocalTime close) {
        return open.format(TIME) + " - " + close.format(TIME);
    }

    // a big heading with a teal line under it
    public static JLabel newTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 22f));
        label.setForeground(FOREST);
        label.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 2, 0, TEAL), BorderFactory.createEmptyBorder(0, 0, 4, 0)));
        return label;
    }

    // grey text for extra information
    public static JLabel newHint(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(MUTED);
        return label;
    }

    // a white outlined button for less important actions like Back
    public static JButton newSecondaryButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(Color.WHITE);
        button.setForeground(FOREST);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER), BorderFactory.createEmptyBorder(6, 13, 6, 13)));
        return button;
    }

    // a red button for actions that delete or cancel something
    public static JButton newDangerButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(DANGER);
        return button;
    }

    // a table model whose cells cannot be edited by typing
    public static DefaultTableModel newTableModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    // a table that lets the user select one row at a time
    public static JTable newTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.setRowHeight(30);
        // only lines between rows
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        // some space on the left of each cell so the text does not touch the edge
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean selected,
                                                           boolean focused, int row, int col) {
                super.getTableCellRendererComponent(t, value, selected, focused, row, col);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return this;
            }
        });
        // header text on the left, over the cell text
        DefaultTableCellRenderer header = (DefaultTableCellRenderer) table.getTableHeader().getDefaultRenderer();
        header.setHorizontalAlignment(SwingConstants.LEFT);
        return table;
    }

    // a two-column form on the left of the screen: label on the left, field on the right
    public static JPanel newForm(String[] labels, JComponent[] fields) {
        JLabel[] labelList = new JLabel[labels.length];
        for (int i = 0; i < labels.length; i++) {
            labelList[i] = new JLabel(labels[i]);
        }
        return newForm(labelList, fields);
    }

    // the same form, for a screen that changes a label's text later
    public static JPanel newForm(JLabel[] labels, JComponent[] fields) {
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        for (int i = 0; i < labels.length; i++) {
            boolean fieldIsText = fields[i] instanceof JLabel;
            c.gridy = i;
            // the label sits level with the first line of its field (a field may have an error label under it)
            c.gridx = 0;
            c.anchor = GridBagConstraints.NORTHWEST;
            c.fill = GridBagConstraints.NONE;
            c.insets = new Insets(fieldIsText ? 4 : 10, 4, 4, 4);
            form.add(labels[i], c);
            // text values and badges keep their own width; input fields fill the column
            c.gridx = 1;
            c.insets = new Insets(4, 4, 4, 4);
            c.fill = fieldIsText ? GridBagConstraints.NONE : GridBagConstraints.HORIZONTAL;
            form.add(fields[i], c);
        }
        return newRow(form);
    }

    // a row of buttons, left-aligned
    public static JPanel newButtonRow(JButton... buttons) {
        return newRow(buttons);
    }

    public static String money(BigDecimal amount) {
        if (amount == null) {
            return "-";
        }
        return String.format("P%,.2f", amount);
    }

    public static String dateTime(LocalDateTime value) {
        if (value == null) {
            return "-";
        }
        return value.format(DATE_TIME);
    }

    // simulated payment reference: QR-YYMMDD-###### for QRPH, CC-YYMMDD-#### for cards
    public static String newReferenceNo(String paymentMethod) {
        String today = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        if (paymentMethod.equals("QRPH")) {
            return "QR-" + today + "-" + (int) (100000 + Math.random() * 900000);
        }
        return "CC-" + today + "-" + (int) (1000 + Math.random() * 9000);
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "PA-Salubong", JOptionPane.ERROR_MESSAGE);
    }

    public static void showInfo(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "PA-Salubong", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        int answer = JOptionPane.showConfirmDialog(parent, message, "PA-Salubong", JOptionPane.YES_NO_OPTION);
        return answer == JOptionPane.YES_OPTION;
    }
}
