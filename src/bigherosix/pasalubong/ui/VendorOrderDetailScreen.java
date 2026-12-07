package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.model.OrderSummary;
import java.awt.BorderLayout;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

// UI-13: Order Details (vendor)
public class VendorOrderDetailScreen extends Screen {

    private final int vendorId;
    private final int orderId;
    private final OrderDAO orderDAO = new OrderDAO();

    public VendorOrderDetailScreen(MainApp app, int vendorId, int orderId) {
        super(app);
        this.vendorId = vendorId;
        this.orderId = orderId;
    }

    @Override
    public void refresh() {
        removeAll();
        JButton backButton = UiUtil.secondaryButton("Back");
        backButton.addActionListener(e -> app.back());

        run(() -> {
            OrderSummary o = orderDAO.findVendorOrder(conn(), orderId, vendorId);
            if (o == null) {
                add(UiUtil.row(new JLabel("Order #" + orderId + " was not found in your stalls.")), BorderLayout.NORTH);
                return;
            }
            JPanel top = new JPanel();
            top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
            top.add(UiUtil.row(UiUtil.title("Order #" + orderId)));
            top.add(UiUtil.form(
                    "Status", UiUtil.row(UiUtil.badge(o.getOrderStatus()), new JLabel(
                            "Cancelled".equals(o.getOrderStatus()) ? "by " + o.getCancelledBy() : "")),
                    "Customer", new JLabel(o.getCustomerName() + ", " + o.getCustomerContact()),
                    "Stall", new JLabel(o.getStallName()),
                    "Ordered", new JLabel(UiUtil.format(o.getPreorderDateTime())),
                    "Pick-up", new JLabel(UiUtil.format(o.getPickupDateTime())),
                    "Total", new JLabel(UiUtil.peso(o.getOrderTotal())),
                    "Payment", new JLabel(OrderDetailScreen.paymentText(o))));
            if ("Completed".equals(o.getOrderStatus())) {
                top.add(UiUtil.row(new JLabel("Picked up on " + UiUtil.format(o.getPickedUpDateTime()) + ".")));
            }
            add(top, BorderLayout.NORTH);
            add(new JScrollPane(UiUtil.linesTable(orderDAO.findLines(conn(), orderId))), BorderLayout.CENTER);

            // Actions only for open orders; Completed and Cancelled orders are read-only
            JPanel buttons = UiUtil.row();
            if ("In Progress".equals(o.getOrderStatus())) {
                JButton readyButton = new JButton("Mark Ready for Pickup");
                readyButton.addActionListener(e -> markReady());
                buttons.add(readyButton);
            }
            if (o.isOpen()) {
                JButton completeButton = new JButton("Complete Pick-up");
                JButton cancelButton = UiUtil.dangerButton("Cancel Order");
                completeButton.addActionListener(e -> completePickup(o));
                cancelButton.addActionListener(e -> cancel(o));
                buttons.add(completeButton);
                buttons.add(cancelButton);
            }
            buttons.add(backButton);
            add(buttons, BorderLayout.SOUTH);
        });
        keepBackButton(backButton);
    }

    private void markReady() {
        run(() -> {
            if (orderDAO.markReady(conn(), orderId, vendorId)) {
                UiUtil.showMessage(this, "Order #" + orderId + " is Ready for Pickup.");
            } else {
                UiUtil.showWarning(this, "Only In Progress orders can be marked ready.");
            }
            refresh();
        });
    }

    private void completePickup(OrderSummary o) {
        String question = o.isCash()
                ? "Amount to collect: " + UiUtil.peso(o.getOrderTotal()) + "\nCash received and order handed over?"
                : "Order handed over to the customer?";
        if (!UiUtil.confirm(this, question)) {
            return;
        }
        // sp_complete_pickup refuses an online order that is not paid yet
        run(() -> {
            orderDAO.completePickup(conn(), orderId, vendorId);
            UiUtil.showMessage(this, "Order #" + orderId + " is Completed."
                    + (o.isCash() ? " The cash payment is recorded as Paid." : ""));
            refresh();
        });
    }

    // For an order the vendor cannot fill, or whose customer did not show up
    private void cancel(OrderSummary o) {
        String question = "Cancel order #" + orderId + "?";
        if ("Paid".equals(o.getPaymentStatus())) {
            question += "\nThe payment of " + UiUtil.peso(o.getOrderTotal()) + " will be marked Refunded.";
        }
        if (!UiUtil.confirm(this, question)) {
            return;
        }
        run(() -> {
            orderDAO.cancelOrder(conn(), orderId, "Vendor", vendorId);
            UiUtil.showMessage(this, "Paid".equals(o.getPaymentStatus())
                    ? "Order cancelled. The payment of " + UiUtil.peso(o.getOrderTotal()) + " is marked Refunded."
                    : "Order cancelled.");
            refresh();
        });
    }
}
