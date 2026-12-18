package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.model.Order;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.sql.SQLException;
import java.util.List;

// one of the customer's orders: its details, its items, and Pay Now / Cancel Order when allowed
public class OrderDetailScreen extends JFrame {

    private final Customer customer;
    private final List<CartItem> cart;
    private final int orderId;
    private final OrderDAO orderDAO = new OrderDAO();

    public OrderDetailScreen(Customer customer, List<CartItem> cart, int orderId) {
        this.customer = customer;
        this.cart = cart;
        this.orderId = orderId;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JButton backButton = UiHelper.newSecondaryButton("Back");
        backButton.addActionListener(e -> {
            new MyOrdersScreen(customer, cart).setVisible(true);
            dispose();
        });
        JPanel buttons = UiHelper.newRow();
        JPanel content = UiHelper.newContent();

        Order order = findOrder(customer.getCustomerId(), orderId);
        if (order == null) {
            content.add(UiHelper.newRow(new JLabel("Order #" + orderId + " was not found in your orders.")),
                    BorderLayout.NORTH);
        } else {
            JPanel top = UiHelper.newColumn(
                    UiHelper.newRow(UiHelper.newTitle("Order #" + orderId)),
                    UiHelper.newForm(new String[]{"Status", "Ordered", "Pick-up", "Stall", "Total", "Payment"},
                            new JComponent[]{UiHelper.newBadge(order.getOrderStatus()),
                                    new JLabel(UiHelper.dateTime(order.getPreorderDateTime())),
                                    new JLabel(UiHelper.dateTime(order.getPickupDateTime())),
                                    new JLabel(order.getStallName()),
                                    new JLabel(UiHelper.money(order.getOrderTotal())),
                                    new JLabel(UiHelper.paymentText(order))}));
            if (order.getOrderStatus().equals("Cancelled")) {
                top.add(UiHelper.newRow(new JLabel("Refunded".equals(order.getPaymentStatus())
                        ? "The payment of " + UiHelper.money(order.getOrderTotal()) + " was refunded."
                        : "No payment was made, so there was nothing to refund.")));
            }
            if (order.getOrderStatus().equals("Ready for Pickup")) {
                top.add(UiHelper.newRow(new JLabel("Your order is ready. Pick it up at " + order.getStallName() + ".")));
            }
            content.add(top, BorderLayout.NORTH);
            try {
                content.add(new JScrollPane(UiHelper.newLinesTable(orderDAO.findLines(orderId))), BorderLayout.CENTER);
            } catch (SQLException e) {
                UiHelper.showError(this, "Could not load the items: " + e.getMessage());
            }

            // only the actions allowed for this order are shown
            boolean open = order.getOrderStatus().equals("In Progress")
                    || order.getOrderStatus().equals("Ready for Pickup");
            boolean canPayOnline = open && "Pending".equals(order.getPaymentStatus())
                    && !"Cash-in-Hand".equals(order.getPaymentMethod());
            if (canPayOnline) {
                JButton payButton = new JButton("Pay Now");
                payButton.addActionListener(e -> {
                    new PayScreen(customer, cart, orderId).setVisible(true);
                    dispose();
                });
                buttons.add(payButton);
            }
            if (order.getOrderStatus().equals("In Progress")) {
                JButton cancelButton = UiHelper.newDangerButton("Cancel Order");
                cancelButton.addActionListener(e -> cancel(order));
                buttons.add(cancelButton);
            }
        }
        buttons.add(backButton);
        content.add(buttons, BorderLayout.SOUTH);
        UiHelper.setPage(this, content);
    }

    // finds one of the customer's orders by its number; null if it is not theirs
    static Order findOrder(int customerId, int orderId) {
        try {
            for (Order o : new OrderDAO().findByCustomer(customerId)) {
                if (o.getPreorderId() == orderId) {
                    return o;
                }
            }
        } catch (SQLException e) {
            UiHelper.showError(null, "Could not load the order: " + e.getMessage());
        }
        return null;
    }

    private void cancel(Order order) {
        String question = "Cancel order #" + orderId + "?";
        if ("Paid".equals(order.getPaymentStatus())) {
            question += "\nThe payment of " + UiHelper.money(order.getOrderTotal()) + " will be marked Refunded.";
        }
        if (!UiHelper.confirm(this, question)) {
            return;
        }
        try {
            // the stored procedure checks the status and the 2-hour limit, and refunds a paid order
            orderDAO.cancelOrder(orderId, "Customer", customer.getCustomerId());
            UiHelper.showInfo(this, "Order #" + orderId + " was cancelled.");
            new OrderDetailScreen(customer, cart, orderId).setVisible(true);   // show the new status
            dispose();
        } catch (SQLException e) {
            UiHelper.showError(this, e.getMessage());
        }
    }
}
