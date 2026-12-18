package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.Order;
import bigherosix.pasalubong.model.Stall;
import bigherosix.pasalubong.model.Vendor;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class VendorOrdersScreen extends JFrame {

    private static final String ANY = "Any";
    private static final String OPEN = "Open (In Progress + Ready for Pickup)";

    private final Vendor vendor;
    private List<Order> allOrders = new ArrayList<>();
    private final List<Order> shownOrders = new ArrayList<>();

    private final JComboBox<String> statusBox = new JComboBox<>(new String[]{
            OPEN, ANY, "In Progress", "Ready for Pickup", "Completed", "Cancelled"});
    private final JComboBox<String> stallBox = new JComboBox<>();
    private final JTextField customerField = new JTextField(12);
    private final JTextField pickupFromField = new JTextField(9);
    private final JTextField pickupToField = new JTextField(9);
    private final JComboBox<String> methodBox = new JComboBox<>(new String[]{
            ANY, "QRPH", "Debit/Credit Card", "Cash-in-Hand"});
    private final JComboBox<String> paymentStatusBox = new JComboBox<>(new String[]{
            ANY, "Pending", "Paid", "Refunded"});

    private final DefaultTableModel model = UiHelper.newTableModel(new String[]{
            "Order #", "Pick-up", "Customer", "Stall", "Total", "Status", "Method", "Payment"});
    private final JTable table = UiHelper.newTable(model);

    public VendorOrdersScreen(Vendor vendor) {
        this(vendor, false);
    }

    // today: show only today's pick-ups at first
    public VendorOrdersScreen(Vendor vendor, boolean today) {
        this.vendor = vendor;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        stallBox.addItem(ANY);
        try {
            for (Stall s : new StallDAO().findByVendor(vendor.getVendorId())) {
                stallBox.addItem(s.getStallName());
            }
            allOrders = new OrderDAO().findByVendor(vendor.getVendorId(), false);
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not load the orders: " + e.getMessage());
        }

        JButton applyButton = new JButton("Apply Filters");
        JButton todayButton = new JButton("Today");
        JButton clearButton = new JButton("Show Open Orders");
        JButton openButton = new JButton("Open Details");
        JButton backButton = UiHelper.newSecondaryButton("Back");
        applyButton.addActionListener(e -> showOrders());
        todayButton.addActionListener(e -> {
            pickupFromField.setText(LocalDate.now().toString());
            pickupToField.setText(LocalDate.now().toString());
            showOrders();
        });
        clearButton.addActionListener(e -> clearFilters());
        openButton.addActionListener(e -> openSelected());
        backButton.addActionListener(e -> {
            new VendorHomeScreen(vendor).setVisible(true);
            dispose();
        });
        UiHelper.onDoubleClick(table, () -> openSelected());
        UiHelper.showAsBadges(table, 5);
        UiHelper.showAsBadges(table, 7);

        JPanel top = UiHelper.newColumn(
                UiHelper.newRow(UiHelper.newTitle("Orders")),
                UiHelper.newRow(new JLabel("Status"), statusBox, new JLabel("Stall"), stallBox,
                        new JLabel("Customer name"), customerField),
                UiHelper.newRow(new JLabel("Pick-up from"), pickupFromField, new JLabel("to"), pickupToField,
                        new JLabel("(yyyy-MM-dd)"), todayButton, new JLabel("Method"), methodBox,
                        new JLabel("Payment"), paymentStatusBox),
                UiHelper.newButtonRow(applyButton, clearButton));

        JPanel content = UiHelper.newContent();
        content.add(top, BorderLayout.NORTH);
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(UiHelper.newButtonRow(openButton, backButton), BorderLayout.SOUTH);
        UiHelper.setPage(this, content);

        if (today) {
            pickupFromField.setText(LocalDate.now().toString());
            pickupToField.setText(LocalDate.now().toString());
        }
        showOrders();
    }

    // shows the orders that match the filters
    private void showOrders() {
        LocalDate from;
        LocalDate to;
        try {
            from = readDate(pickupFromField);
            to = readDate(pickupToField);
        } catch (DateTimeParseException e) {
            UiHelper.showError(this, "Type the dates as yyyy-MM-dd, for example 2026-12-20, or leave them blank.");
            return;
        }
        if (to == null) {
            to = from;   // one date means that day only
        }
        String status = (String) statusBox.getSelectedItem();
        String stall = (String) stallBox.getSelectedItem();
        String customerName = customerField.getText().trim().toLowerCase();
        String method = (String) methodBox.getSelectedItem();
        String paymentStatus = (String) paymentStatusBox.getSelectedItem();

        shownOrders.clear();
        model.setRowCount(0);
        for (Order o : allOrders) {
            String orderStatus = o.getOrderStatus();
            String orderMethod = o.getPaymentMethod() == null ? "-" : o.getPaymentMethod();
            String payment = o.getPaymentStatus() == null ? "No payment" : o.getPaymentStatus();
            LocalDate pickup = o.getPickupDateTime().toLocalDate();

            boolean statusMatches;
            if (status.equals(OPEN)) {
                statusMatches = orderStatus.equals("In Progress") || orderStatus.equals("Ready for Pickup");
            } else {
                statusMatches = status.equals(ANY) || orderStatus.equals(status);
            }
            boolean matches = statusMatches
                    && (stall.equals(ANY) || o.getStallName().equals(stall))
                    && (customerName.isEmpty() || o.getCustomerName().toLowerCase().contains(customerName))
                    && (from == null || !pickup.isBefore(from))
                    && (to == null || !pickup.isAfter(to))
                    && (method.equals(ANY) || orderMethod.equals(method))
                    && (paymentStatus.equals(ANY) || payment.equals(paymentStatus));
            if (matches) {
                shownOrders.add(o);
                model.addRow(new Object[]{o.getPreorderId(), UiHelper.dateTime(o.getPickupDateTime()),
                        o.getCustomerName(), o.getStallName(), UiHelper.money(o.getOrderTotal()), orderStatus,
                        orderMethod, payment});
            }
        }
    }

    // reads a date typed as yyyy-MM-dd; a blank field means any date
    private LocalDate readDate(JTextField field) {
        String text = field.getText().trim();
        if (text.isEmpty()) {
            return null;
        }
        return LocalDate.parse(text);
    }

    private void clearFilters() {
        statusBox.setSelectedIndex(0);
        stallBox.setSelectedIndex(0);
        methodBox.setSelectedIndex(0);
        paymentStatusBox.setSelectedIndex(0);
        pickupFromField.setText("");
        pickupToField.setText("");
        customerField.setText("");
        showOrders();
    }

    private void openSelected() {
        int row = table.getSelectedRow();
        if (row == -1) {
            UiHelper.showError(this, "Select an order first.");
            return;
        }
        new VendorOrderDetailScreen(vendor, shownOrders.get(row).getPreorderId()).setVisible(true);
        dispose();
    }
}
