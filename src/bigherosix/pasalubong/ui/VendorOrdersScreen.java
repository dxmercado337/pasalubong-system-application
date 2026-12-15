package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.model.Order;
import bigherosix.pasalubong.model.Vendor;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** UI-13: Vendor Orders (view items, mark ready, complete pick-up, cancel). */
public class VendorOrdersScreen extends JFrame {

    private final Vendor vendor;
    private final OrderDAO orderDAO = new OrderDAO();
    private List<Order> orders = new ArrayList<>();

    private final JComboBox<String> showBox = new JComboBox<>(new String[]{"Open orders", "All orders"});
    private final DefaultTableModel model = UiHelper.newTableModel(new String[]{
            "Order #", "Pick-up", "Customer", "Contact", "Stall", "Total", "Status", "Payment", "Payment Status"});
    private final JTable table = UiHelper.newTable(model);

    public VendorOrdersScreen(Vendor vendor) {
        this.vendor = vendor;

        setTitle("PA-Salubong - Orders");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        showBox.addActionListener(e -> loadOrders());
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Show:"));
        top.add(showBox);

        JButton viewButton = new JButton("View Items");
        JButton readyButton = new JButton("Mark Ready");
        JButton completeButton = new JButton("Complete Pick-up");
        JButton cancelButton = new JButton("Cancel Order");
        JButton backButton = new JButton("Back");
        viewButton.addActionListener(e -> viewItems());
        readyButton.addActionListener(e -> markReady());
        completeButton.addActionListener(e -> completePickup());
        cancelButton.addActionListener(e -> cancel());
        backButton.addActionListener(e -> {
            new VendorHomeScreen(vendor).setVisible(true);
            dispose();
        });

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(top, BorderLayout.NORTH);
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(UiHelper.newButtonRow(viewButton, readyButton, completeButton, cancelButton, backButton),
                BorderLayout.SOUTH);
        setContentPane(content);

        loadOrders();
        setSize(1000, 480);
        setLocationRelativeTo(null);
    }

    private void loadOrders() {
        boolean openOnly = showBox.getSelectedIndex() == 0;
        try {
            orders = orderDAO.findByVendor(vendor.getVendorId(), openOnly);
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not load the orders: " + e.getMessage());
            return;
        }
        model.setRowCount(0);
        for (Order o : orders) {
            model.addRow(new Object[]{o.getPreorderId(), UiHelper.dateTime(o.getPickupDateTime()),
                    o.getCustomerName(), o.getCustomerContact(), o.getStallName(),
                    UiHelper.money(o.getOrderTotal()), o.getOrderStatus(),
                    o.getPaymentMethod(), o.getPaymentStatus()});
        }
    }

    private Order selectedOrder() {
        int row = table.getSelectedRow();
        if (row == -1) {
            UiHelper.showError(this, "Please select an order first.");
            return null;
        }
        return orders.get(row);
    }

    private void viewItems() {
        Order order = selectedOrder();
        if (order != null) {
            OrderItemsDialog.show(this, order);
        }
    }

    private void markReady() {
        Order order = selectedOrder();
        if (order == null) {
            return;
        }
        try {
            if (orderDAO.markReady(order.getPreorderId(), vendor.getVendorId())) {
                UiHelper.showInfo(this, "Order #" + order.getPreorderId() + " is ready for pick-up.");
                loadOrders();
            } else {
                UiHelper.showError(this, "Only In Progress orders can be marked ready.");
            }
        } catch (SQLException e) {
            UiHelper.showError(this, e.getMessage());
        }
    }

    private void completePickup() {
        Order order = selectedOrder();
        if (order == null) {
            return;
        }
        String question = "Complete the pick-up of order #" + order.getPreorderId() + "?";
        if ("Cash-in-Hand".equals(order.getPaymentMethod())) {
            question = "Collect " + UiHelper.money(order.getOrderTotal()) + " in cash, then complete order #"
                    + order.getPreorderId() + "?";
        }
        if (!UiHelper.confirm(this, question)) {
            return;
        }
        try {
            // the stored procedure refuses unpaid online orders and closed orders
            orderDAO.completePickup(order.getPreorderId(), vendor.getVendorId());
            UiHelper.showInfo(this, "Order #" + order.getPreorderId() + " is completed.");
            loadOrders();
        } catch (SQLException e) {
            UiHelper.showError(this, e.getMessage());
        }
    }

    private void cancel() {
        Order order = selectedOrder();
        if (order == null) {
            return;
        }
        if (!UiHelper.confirm(this, "Cancel order #" + order.getPreorderId() + "?\n"
                + "If the customer already paid, the payment is marked Refunded.")) {
            return;
        }
        try {
            orderDAO.cancelOrder(order.getPreorderId(), "Vendor", vendor.getVendorId());
            UiHelper.showInfo(this, "Order #" + order.getPreorderId() + " was cancelled.");
            loadOrders();
        } catch (SQLException e) {
            UiHelper.showError(this, e.getMessage());
        }
    }
}
