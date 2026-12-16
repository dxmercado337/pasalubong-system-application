package bigherosix.pasalubong.ui;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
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
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Image;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class UiHelper {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd hh:mm a");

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

    // the whole window: header bar with the logo on top, and the screen as a white card on a mint page
    public static void setPage(JFrame frame, JPanel content) {
        ImageIcon icon = new ImageIcon(LOGO_FILE);
        if (icon.getIconWidth() > 0) {
            frame.setIconImage(icon.getImage());   // logo in the title bar and taskbar
        }

        JLabel name = new JLabel("PA-Salubong");
        name.setFont(name.getFont().deriveFont(Font.BOLD, 18f));
        name.setForeground(TEAL);
        name.setIcon(logo(32));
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

    // a two-column form: label on the left, field on the right
    public static JPanel newForm(String[] labels, JComponent[] fields) {
        JPanel form = new JPanel(new GridLayout(labels.length, 2, 8, 8));
        for (int i = 0; i < labels.length; i++) {
            form.add(new JLabel(labels[i]));
            form.add(fields[i]);
        }
        return form;
    }

    // a row of buttons
    public static JPanel newButtonRow(JButton... buttons) {
        JPanel row = new JPanel(new FlowLayout());
        for (JButton b : buttons) {
            row.add(b);
        }
        return row;
    }

    public static String money(BigDecimal amount) {
        if (amount == null) {
            return "";
        }
        return "PHP " + amount;
    }

    public static String dateTime(LocalDateTime value) {
        if (value == null) {
            return "";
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
