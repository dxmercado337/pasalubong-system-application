package bigherosix.pasalubong.ui;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Small helpers shared by the screens. */
public class UiHelper {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd hh:mm a");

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
