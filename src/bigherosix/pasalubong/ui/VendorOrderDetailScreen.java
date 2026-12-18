package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.model.Order;
import bigherosix.pasalubong.model.Vendor;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.sql.SQLException;

// one order at the vendor's stalls: its details, its items, and the actions allowed for it
public class VendorOrderDetailScreen extends JFrame {

    private final Vendor vendor;
    private final int orderId;
    private final OrderDAO orderDAO = new OrderDAO();

    public VendorOrderDetailScreen(Vendor vendor, int orderId) {
        this.vendor = vendor;
        this.orderId = orderId;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JButton backButton = UiHelper.newSecondaryButton("Back");
        backButton.addActionListener(e -> {
            new VendorOrdersScreen(vendor).setVisible(true);
            dispose();
        });
        JPanel buttons = UiHelper.newRow();
        JPanel content = UiHelper.newContent();

        Order order = findOrder();
        if (order == null) {
            content.add(UiHelper.newRow(new JLabel("Order #" + orderId + " was not found in your stalls.")),
                    BorderLayout.NORTH);
        } else {
            content.add(UiHelper.newColumn(
                    UiHelper.newRow(UiHelper.newTitle("Order #" + orderId)),
                    UiHelper.newForm(new String[]{"Status", "Customer", "Stall", "Ordered", "Pick-up", "Total", "Payment"},
                            new JComponent[]{UiHelper.newBadge(order.getOrderStatus()),
                                    new JLabel(order.getCustomerName() + ", " + order.getCustomerContact()),
                                    new JLabel(order.getStallName()),
                                    new JLabel(UiHelper.dateTime(order.getPreorderDateTime())),
                                    new JLabel(UiHelper.dateTime(order.getPickupDateTime())),
                                    new JLabel(UiHelper.money(order.getOrderTotal())),
                                    new JLabel(UiHelper.paymentText(order))})), BorderLayout.NORTH);
            try {
                content.add(new JScrollPane(UiHelper.newLinesTable(orderDAO.findLines(orderId))), BorderLayout.CENTER);
            } catch (SQLException e) {
                UiHelper.showError(this, "Could not load the items: " + e.getMessage());
            }

            // only the actions allowed for this order are shown
            if (order.getOrderStatus().equals("In Progress")) {
                JButton readyButton = new JButton("Mark Ready for Pickup");
                readyButton.addActionListener(e -> markReady());
                buttons.add(readyButton);
            }
            if (order.getOrderStatus().equals("In Progress") || order.getOrderStatus().equals("Ready for Pickup")) {
                JButton completeButton = new JButton("Complete Pick-up");
                JButton cancelButton = UiHelper.newDangerButton("Cancel Order");
                completeButton.addActionListener(e -> completePickup(order));
                cancelButton.addActionListener(e -> cancel(order));
                buttons.add(completeButton);
                buttons.add(cancelButton);
            }
        }
        buttons.add(backButton);
        content.add(buttons, BorderLayout.SOUTH);
        UiHelper.setPage(this, content);
    }

    // finds the order among the vendor's orders; null if it is not at one of their stalls
    private Order findOrder() {
        try {
            for (Order o : orderDAO.findByVendor(vendor.getVendorId(), false)) {
                if (o.getPreorderId() == orderId) {
                    return o;
                }
            }
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not load the order: " + e.getMessage());
        }
        return null;
    }

    // opens this screen again to show the order's new status
    private void reload() {
        new VendorOrderDetailScreen(vendor, orderId).setVisible(true);
        dispose();
    }

    private void markReady() {
        try {
            if (orderDAO.markReady(orderId, vendor.getVendorId())) {
                UiHelper.showInfo(this, "Order #" + orderId + " is Ready for Pickup.");
            } else {
                UiHelper.showError(this, "Only In Progress orders can be marked ready.");
            }
            reload();
        } catch (SQLException e) {
            UiHelper.showError(this, e.getMessage());
        }
    }

    private void completePickup(Order order) {
        boolean cash = "Cash-in-Hand".equals(order.getPaymentMethod());
        String question = cash
                ? "Amount to collect: " + UiHelper.money(order.getOrderTotal()) + "\nCash received and order handed over?"
                : "Order handed over to the customer?";
        if (!UiHelper.confirm(this, question)) {
            return;
        }
        try {
            // the stored procedure refuses unpaid online orders and closed orders
            orderDAO.completePickup(orderId, vendor.getVendorId());
            UiHelper.showInfo(this, "Order #" + orderId + " is Completed."
                    + (cash ? " The cash payment is recorded as Paid." : ""));
            reload();
        } catch (SQLException e) {
            UiHelper.showError(this, e.getMessage());
        }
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
            orderDAO.cancelOrder(orderId, "Vendor", vendor.getVendorId());
            UiHelper.showInfo(this, "Paid".equals(order.getPaymentStatus())
                    ? "Order cancelled. The payment of " + UiHelper.money(order.getOrderTotal()) + " is marked Refunded."
                    : "Order cancelled.");
            reload();
        } catch (SQLException e) {
            UiHelper.showError(this, e.getMessage());
        }
    }
}
