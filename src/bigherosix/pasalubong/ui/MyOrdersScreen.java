package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.model.Order;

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
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class MyOrdersScreen extends JFrame {

    private static final String ANY = "Any";

    private final Customer customer;
    private final List<CartItem> cart;

    private final OrderDAO orderDAO = new OrderDAO();
    private List<Order> allOrders = new ArrayList<>();
    private final List<Order> shownOrders = new ArrayList<>();

    private final JComboBox<String> statusBox = new JComboBox<>(new String[]{
            ANY, "In Progress", "Ready for Pickup", "Completed", "Cancelled"});
    private final JComboBox<String> stallBox = new JComboBox<>();
    private final JComboBox<String> paymentStatusBox = new JComboBox<>(new String[]{
            ANY, "Pending", "Paid", "Refunded"});
    private final JTextField orderFromField = new JTextField(9);
    private final JTextField orderToField = new JTextField(9);
    private final JTextField pickupFromField = new JTextField(9);
    private final JTextField pickupToField = new JTextField(9);

    private final DefaultTableModel model = UiHelper.newTableModel(new String[]{
            "Order #", "Pick-up", "Stall", "Total", "Status", "Payment"});
    private final JTable table = UiHelper.newTable(model);

    public MyOrdersScreen(Customer customer, List<CartItem> cart) {
        this.customer = customer;
        this.cart = cart;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // the stalls that appear in this customer's orders, for the stall filter
        stallBox.addItem(ANY);
        try {
            allOrders = orderDAO.findByCustomer(customer.getCustomerId());
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not load your orders: " + e.getMessage());
        }
        for (Order o : allOrders) {
            boolean listed = false;
            for (int i = 0; i < stallBox.getItemCount(); i++) {
                if (stallBox.getItemAt(i).equals(o.getStallName())) {
                    listed = true;
                }
            }
            if (!listed) {
                stallBox.addItem(o.getStallName());
            }
        }

        JButton applyButton = new JButton("Apply Filters");
        JButton clearButton = UiHelper.newSecondaryButton("Clear Filters");
        JButton openButton = new JButton("Open Details");
        JButton backButton = UiHelper.newSecondaryButton("Back");
        applyButton.addActionListener(e -> showOrders());
        clearButton.addActionListener(e -> clearFilters());
        openButton.addActionListener(e -> openSelected());
        backButton.addActionListener(e -> {
            new CustomerHomeScreen(customer, cart).setVisible(true);
            dispose();
        });
        UiHelper.onDoubleClick(table, () -> openSelected());
        // status badges for the order and its payment
        UiHelper.showAsBadges(table, 4);
        UiHelper.showAsBadges(table, 5);

        JPanel top = UiHelper.newColumn(
                UiHelper.newRow(UiHelper.newTitle("My Orders")),
                UiHelper.newRow(new JLabel("Status"), statusBox, new JLabel("Stall"), stallBox,
                        new JLabel("Payment"), paymentStatusBox),
                UiHelper.newRow(new JLabel("Ordered from"), orderFromField, new JLabel("to"), orderToField,
                        new JLabel("Pick-up from"), pickupFromField, new JLabel("to"), pickupToField,
                        new JLabel("(yyyy-MM-dd)")),
                UiHelper.newButtonRow(applyButton, clearButton));

        JPanel content = UiHelper.newContent();
        content.add(top, BorderLayout.NORTH);
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(UiHelper.newButtonRow(openButton, backButton), BorderLayout.SOUTH);
        UiHelper.setPage(this, content);

        showOrders();
    }

    // shows the orders that match the filters
    private void showOrders() {
        LocalDate orderFrom;
        LocalDate orderTo;
        LocalDate pickupFrom;
        LocalDate pickupTo;
        try {
            orderFrom = readDate(orderFromField);
            orderTo = readDate(orderToField);
            pickupFrom = readDate(pickupFromField);
            pickupTo = readDate(pickupToField);
        } catch (DateTimeParseException e) {
            UiHelper.showError(this, "Type the dates as yyyy-MM-dd, for example 2026-12-20, or leave them blank.");
            return;
        }
        String status = (String) statusBox.getSelectedItem();
        String stall = (String) stallBox.getSelectedItem();
        String paymentStatus = (String) paymentStatusBox.getSelectedItem();

        shownOrders.clear();
        model.setRowCount(0);
        for (Order o : allOrders) {
            String payment = o.getPaymentStatus() == null ? "No payment" : o.getPaymentStatus();
            boolean matches = (status.equals(ANY) || o.getOrderStatus().equals(status))
                    && (stall.equals(ANY) || o.getStallName().equals(stall))
                    && (paymentStatus.equals(ANY) || payment.equals(paymentStatus))
                    && isBetween(o.getPreorderDateTime(), orderFrom, orderTo)
                    && isBetween(o.getPickupDateTime(), pickupFrom, pickupTo);
            if (matches) {
                shownOrders.add(o);
                model.addRow(new Object[]{o.getPreorderId(), UiHelper.dateTime(o.getPickupDateTime()),
                        o.getStallName(), UiHelper.money(o.getOrderTotal()), o.getOrderStatus(), payment});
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

    // true if the date falls from 'from' to 'to'; a missing limit means no limit
    private boolean isBetween(LocalDateTime value, LocalDate from, LocalDate to) {
        if (value == null) {
            return from == null && to == null;
        }
        LocalDate date = value.toLocalDate();
        return (from == null || !date.isBefore(from)) && (to == null || !date.isAfter(to));
    }

    private void clearFilters() {
        statusBox.setSelectedIndex(0);
        stallBox.setSelectedIndex(0);
        paymentStatusBox.setSelectedIndex(0);
        orderFromField.setText("");
        orderToField.setText("");
        pickupFromField.setText("");
        pickupToField.setText("");
        showOrders();
    }

    private void openSelected() {
        int row = table.getSelectedRow();
        if (row == -1) {
            UiHelper.showError(this, "Select an order first.");
            return;
        }
        new OrderDetailScreen(customer, cart, shownOrders.get(row).getPreorderId()).setVisible(true);
        dispose();
    }
}
