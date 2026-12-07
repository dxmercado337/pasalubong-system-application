package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.OrderSummary;
import bigherosix.pasalubong.model.Stall;
import java.awt.BorderLayout;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

// UI-06: Order Details (customer)
public class OrderDetailScreen extends Screen {

    private final int customerId;
    private final int orderId;
    private final OrderDAO orderDAO = new OrderDAO();
    private final StallDAO stallDAO = new StallDAO();

    public OrderDetailScreen(MainApp app, int customerId, int orderId) {
        super(app);
        this.customerId = customerId;
        this.orderId = orderId;
    }

    @Override
    public void refresh() {
        removeAll();
        JButton backButton = UiUtil.secondaryButton("Back");
        backButton.addActionListener(e -> app.back());

        run(() -> {
            OrderSummary o = orderDAO.findCustomerOrder(conn(), orderId, customerId);
            if (o == null) {
                add(UiUtil.row(new JLabel("Order #" + orderId + " was not found in your orders.")), BorderLayout.NORTH);
                return;
            }
            Stall stall = stallDAO.findById(conn(), o.getStallId());

            JPanel top = new JPanel();
            top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
            top.add(UiUtil.row(UiUtil.title("Order #" + orderId)));
            top.add(UiUtil.form(
                    "Status", UiUtil.badge(o.getOrderStatus()),
                    "Ordered", new JLabel(UiUtil.format(o.getPreorderDateTime())),
                    "Pick-up", new JLabel(UiUtil.format(o.getPickupDateTime())),
                    "Stall", new JLabel(stall.getStallName() + " (open " + UiUtil.format(stall.getOpenTime())
                            + " - " + UiUtil.format(stall.getCloseTime()) + ")"),
                    "Address", new JLabel(stall.getStallAddress()),
                    "Total", new JLabel(UiUtil.peso(o.getOrderTotal())),
                    "Payment", new JLabel(paymentText(o))));
            if ("Completed".equals(o.getOrderStatus())) {
                top.add(UiUtil.row(new JLabel("Picked up on " + UiUtil.format(o.getPickedUpDateTime()) + ".")));
            }
            if ("Cancelled".equals(o.getOrderStatus())) {
                top.add(UiUtil.row(new JLabel("Cancelled by " + o.getCancelledBy() + ". "
                        + ("Refunded".equals(o.getPaymentStatus())
                        ? "The payment of " + UiUtil.peso(o.getOrderTotal()) + " was refunded."
                        : "No payment was made, so there was nothing to refund."))));
            }
            if ("Ready for Pickup".equals(o.getOrderStatus())) {
                top.add(UiUtil.row(new JLabel("Your order is ready. To change it, contact the stall: "
                        + stall.getVendorContact())));
            }
            add(top, BorderLayout.NORTH);
            add(new JScrollPane(UiUtil.linesTable(orderDAO.findLines(conn(), orderId))), BorderLayout.CENTER);

            // Only the actions allowed for this order's state are shown
            JPanel buttons = UiUtil.row();
            if ("In Progress".equals(o.getOrderStatus())) {
                JButton manageButton = new JButton("Manage Order");
                manageButton.addActionListener(e -> app.open(new ManageOrderScreen(app, customerId, orderId)));
                manageButton.setEnabled(o.canBeChanged());
                buttons.add(manageButton);
                if (!o.canBeChanged()) {
                    buttons.add(UiUtil.hint("Changes end 2 hours before pick-up."));
                }
            }
            if (o.canPayOnline()) {
                JButton payButton = new JButton("Pay Now");
                payButton.addActionListener(e -> app.open(new PayScreen(app, customerId, orderId)));
                buttons.add(payButton);
            }
            buttons.add(backButton);
            add(buttons, BorderLayout.SOUTH);
        });
        keepBackButton(backButton);
    }

    // Shared with the vendor's order details
    static String paymentText(OrderSummary o) {
        if (o.getPaymentMethod() == null) {
            return "none (the order was cancelled before payment)";
        }
        return o.getPaymentMethod() + ", " + o.getPaymentStatus()
                + (o.getReferenceNo() == null ? "" : ", ref. " + o.getReferenceNo())
                + (o.getPaidDateTime() == null ? "" : ", paid " + UiUtil.format(o.getPaidDateTime()));
    }
}
