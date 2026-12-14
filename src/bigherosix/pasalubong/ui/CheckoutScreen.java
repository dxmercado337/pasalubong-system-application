package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.dao.ProductDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Product;
import bigherosix.pasalubong.model.Stall;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Iterator;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

// UI-05: Checkout
public class CheckoutScreen extends Screen {

    private static final String PICKUP_REFUSED = "That pick-up time is not allowed. Choose a time at least 2 hours "
            + "from now,\nno more than 30 days ahead, and inside the stall's opening hours.";

    private final int customerId;
    private final List<CartItem> cart;
    private final OrderDAO orderDAO = new OrderDAO();
    private final ProductDAO productDAO = new ProductDAO();
    private final StallDAO stallDAO = new StallDAO();

    private final DefaultTableModel model = UiUtil.tableModel("Product", "Quantity", "Unit Price", "Subtotal");
    private final JTable table = UiUtil.table(model);
    private final JPanel stallPanel = new JPanel();
    private final JComboBox<LocalDate> dateBox = UiUtil.pickupDateBox();
    private final JComboBox<LocalTime> timeBox = new JComboBox<>();
    private final JComboBox<String> methodBox = new JComboBox<>(UiUtil.PAYMENT_METHODS);
    private final JLabel totalLabel = new JLabel();
    private final JButton placeButton = new JButton("Place Order");
    private Stall stall;
    // Price changes found when the cart was read again; the customer confirms them with the order
    private String priceChanges = "";

    public CheckoutScreen(MainApp app, int customerId, List<CartItem> cart) {
        super(app);
        this.customerId = customerId;
        this.cart = cart;

        JButton backButton = UiUtil.secondaryButton("Back");
        placeButton.addActionListener(e -> placeOrder());
        backButton.addActionListener(e -> app.back());

        stallPanel.setLayout(new BoxLayout(stallPanel, BoxLayout.Y_AXIS));
        JPanel top = new JPanel(new BorderLayout());
        top.add(UiUtil.row(UiUtil.title("Checkout")), BorderLayout.NORTH);
        top.add(stallPanel, BorderLayout.CENTER);

        JPanel bottom = new JPanel();
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.add(UiUtil.row(totalLabel));
        bottom.add(UiUtil.form(
                "Pick-up date", dateBox,
                "Pick-up time", timeBox,
                "Payment method", methodBox));
        bottom.add(UiUtil.row(placeButton, backButton));

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        run(() -> {
            String notice = rereadCart();
            showSummary();
            if (!notice.isEmpty()) {
                // Shown once the screen is on display
                SwingUtilities.invokeLater(() -> UiUtil.showMessage(this, notice));
            }
        });
    }

    // [R] vw_catalog: reads every cart item again. An item that became unavailable is removed,
    // and a changed price replaces the old one. Returns the notice for the customer (or "").
    private String rereadCart() throws SQLException {
        StringBuilder notice = new StringBuilder();
        Iterator<CartItem> it = cart.iterator();
        while (it.hasNext()) {
            CartItem item = it.next();
            Product current = productDAO.findCatalogProduct(conn(), item.getProduct().getProductId());
            if (current == null) {
                notice.append(item.getProduct().getProductName())
                        .append(" is no longer available and was removed from your cart.\n");
                it.remove();
            } else if (current.getUnitPrice().compareTo(item.getProduct().getUnitPrice()) != 0) {
                String change = "The price of " + current.getProductName() + " changed from "
                        + UiUtil.peso(item.getProduct().getUnitPrice()) + " to " + UiUtil.peso(current.getUnitPrice()) + ".\n";
                notice.append(change);
                priceChanges += change;
                item.setProduct(current);
            }
        }
        if (cart.isEmpty()) {
            notice.append("Your cart is empty.");
        }
        return notice.toString();
    }

    // The order summary, the pick-up stall and the times inside its opening hours
    private void showSummary() throws SQLException {
        model.setRowCount(0);
        stallPanel.removeAll();
        placeButton.setEnabled(!cart.isEmpty());
        if (cart.isEmpty()) {
            totalLabel.setText("Your cart is empty.");
            return;
        }
        for (CartItem item : cart) {
            model.addRow(new Object[]{item.getProduct().getProductName(), item.getQuantity(),
                    UiUtil.peso(item.getProduct().getUnitPrice()), UiUtil.peso(item.getSubtotal())});
        }
        totalLabel.setText("Total: " + UiUtil.peso(cartTotal()));

        stall = stallDAO.findById(conn(), cart.get(0).getProduct().getStallId());
        stallPanel.add(UiUtil.row(new JLabel("Pick-up stall: " + stall.getStallName())));
        stallPanel.add(UiUtil.row(new JLabel(stall.getStallAddress())));
        stallPanel.add(UiUtil.row(new JLabel("Open " + UiUtil.format(stall.getOpenTime()) + " - "
                + UiUtil.format(stall.getCloseTime()))));
        // The picker only offers times inside the stall's hours
        UiUtil.fillTimes(timeBox, stall.getOpenTime(), stall.getCloseTime());
        stallPanel.revalidate();
        stallPanel.repaint();
    }

    private BigDecimal cartTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : cart) {
            total = total.add(item.getSubtotal());
        }
        return total;
    }

    private void placeOrder() {
        LocalDate date = (LocalDate) dateBox.getSelectedItem();
        LocalTime time = (LocalTime) timeBox.getSelectedItem();
        String method = (String) methodBox.getSelectedItem();
        if (date == null || time == null) {
            UiUtil.showWarning(this, "Choose a pick-up date and time.");
            return;
        }
        LocalDateTime pickup = LocalDateTime.of(date, time);

        run(() -> {
            // Read the cart again: a product may have been deactivated or repriced since the screen opened
            String notice = rereadCart();
            showSummary();
            if (cart.isEmpty() || notice.contains("no longer available")) {
                UiUtil.showWarning(this, notice);
                return;
            }
            if (!orderDAO.isValidPickup(conn(), stall.getStallId(), pickup)) {
                UiUtil.showWarning(this, PICKUP_REFUSED);
                return;
            }
            // The confirmation shows the total, and any new price that must be confirmed
            if (!UiUtil.confirm(this, priceChanges + "Place this order for " + UiUtil.peso(cartTotal())
                    + ", pick-up " + UiUtil.format(pickup) + ", paid by " + method + "?")) {
                return;
            }
            // The chosen time is checked again just before saving (BR-07)
            if (!orderDAO.isValidPickup(conn(), stall.getStallId(), pickup)) {
                UiUtil.showWarning(this, PICKUP_REFUSED);
                return;
            }

            // The order, its items and a Pending payment are saved together; if an item fails, the order is deleted again
            int orderId = orderDAO.placeOrder(conn(), customerId, stall.getStallId(), pickup, cart, method);
            cart.clear();
            UiUtil.showMessage(this, "Order #" + orderId + " placed. Status: In Progress, payment: Pending.");

            app.openFromHome(new OrderDetailScreen(app, customerId, orderId));
            if (!method.equals("Cash-in-Hand")) {
                String[] options = {"Pay Now", "Pay Later"};
                int choice = JOptionPane.showOptionDialog(this, "Pay for order #" + orderId + " now?", "PA-Salubong",
                        JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
                if (choice == 0) {
                    app.open(new PayScreen(app, customerId, orderId));
                } else {
                    UiUtil.showMessage(this, "Remember to pay before your pick-up time.");
                }
            }
        });
    }
}
