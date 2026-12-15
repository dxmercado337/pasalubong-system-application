package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.model.Order;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** UI-06 / UI-07 / UI-08: the customer's orders, with View Items, Pay and Cancel. */
public class MyOrdersScreen extends JFrame {

    private final Customer customer;
    private final List<CartItem> cart;

    private final OrderDAO orderDAO = new OrderDAO();
    private List<Order> orders = new ArrayList<>();

    private final DefaultTableModel model = UiHelper.newTableModel(new String[]{
            "Order #", "Pick-up", "Stall", "Total", "Status", "Payment", "Payment Status"});
    private final JTable table = UiHelper.newTable(model);

    public MyOrdersScreen(Customer customer, List<CartItem> cart) {
        this.customer = customer;
        this.cart = cart;

        setTitle("PA-Salubong - My Orders");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JButton viewButton = new JButton("View Items");
        JButton payButton = new JButton("Pay Now");
        JButton cancelButton = new JButton("Cancel Order");
        JButton backButton = new JButton("Back");
        viewButton.addActionListener(e -> viewItems());
        payButton.addActionListener(e -> pay());
        cancelButton.addActionListener(e -> cancel());
        backButton.addActionListener(e -> {
            new CustomerHomeScreen(customer, cart).setVisible(true);
            dispose();
        });

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(UiHelper.newButtonRow(viewButton, payButton, cancelButton, backButton), BorderLayout.SOUTH);
        setContentPane(content);

        loadOrders();
        setSize(900, 450);
        setLocationRelativeTo(null);
    }

    private void loadOrders() {
        try {
            orders = orderDAO.findByCustomer(customer.getCustomerId());
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not load your orders: " + e.getMessage());
            return;
        }
        model.setRowCount(0);
        for (Order o : orders) {
            model.addRow(new Object[]{o.getPreorderId(), UiHelper.dateTime(o.getPickupDateTime()),
                    o.getStallName(), UiHelper.money(o.getOrderTotal()), o.getOrderStatus(),
                    o.getPaymentMethod(), o.getPaymentStatus()});
        }
    }

    // returns the selected order, or null (with a message) if no row is selected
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

    private void pay() {
        Order order = selectedOrder();
        if (order == null) {
            return;
        }
        if (!UiHelper.confirm(this, "Pay " + UiHelper.money(order.getOrderTotal())
                + " for order #" + order.getPreorderId() + " by " + order.getPaymentMethod() + "?")) {
            return;
        }
        String method = order.getPaymentMethod() == null ? "" : order.getPaymentMethod();
        String reference = UiHelper.newReferenceNo(method);
        try {
            // the stored procedure refuses cash, paid, closed or other customers' orders
            orderDAO.payOrder(order.getPreorderId(), customer.getCustomerId(), reference);
            UiHelper.showInfo(this, "Payment received.\nReference number: " + reference);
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
        if (!UiHelper.confirm(this, "Cancel order #" + order.getPreorderId() + "?")) {
            return;
        }
        try {
            // the stored procedure checks the status and the 2-hour limit, and refunds a paid order
            orderDAO.cancelOrder(order.getPreorderId(), "Customer", customer.getCustomerId());
            UiHelper.showInfo(this, "Order #" + order.getPreorderId() + " was cancelled.");
            loadOrders();
        } catch (SQLException e) {
            UiHelper.showError(this, e.getMessage());
        }
    }
}
