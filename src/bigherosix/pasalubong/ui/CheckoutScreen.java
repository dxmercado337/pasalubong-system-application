package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Stall;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

// UI-05: Checkout
public class CheckoutScreen extends Screen {

    private final int customerId;
    private final List<CartItem> cart;
    private final OrderDAO orderDAO = new OrderDAO();
    private final StallDAO stallDAO = new StallDAO();

    private final DefaultTableModel model = UiUtil.tableModel("Product", "Quantity", "Unit Price", "Subtotal");
    private final JTable table = UiUtil.table(model);
    private final JPanel stallPanel = new JPanel();
    private final JComboBox<LocalDate> dateBox = UiUtil.pickupDateBox();
    private final JComboBox<LocalTime> timeBox = new JComboBox<>();
    private final JComboBox<String> methodBox = new JComboBox<>(UiUtil.PAYMENT_METHODS);
    private final JLabel totalLabel = new JLabel();
    private Stall stall;

    public CheckoutScreen(MainApp app, int customerId, List<CartItem> cart) {
        super(app);
        this.customerId = customerId;
        this.cart = cart;

        JButton placeButton = new JButton("Place Order");
        JButton backButton = new JButton("Back");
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
        model.setRowCount(0);
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : cart) {
            model.addRow(new Object[]{item.getProduct().getProductName(), item.getQuantity(),
                    UiUtil.peso(item.getProduct().getUnitPrice()), UiUtil.peso(item.getSubtotal())});
            total = total.add(item.getSubtotal());
        }
        totalLabel.setText("Total: " + UiUtil.peso(total));

        run(() -> {
            stall = stallDAO.findById(conn(), cart.get(0).getProduct().getStallId());
            stallPanel.removeAll();
            stallPanel.add(UiUtil.row(new JLabel("Pick-up stall: " + stall.getStallName())));
            stallPanel.add(UiUtil.row(new JLabel(stall.getStallAddress())));
            stallPanel.add(UiUtil.row(new JLabel("Open " + UiUtil.format(stall.getOpenTime()) + " - "
                    + UiUtil.format(stall.getCloseTime()))));
            // Only times inside the stall's opening hours can be picked
            UiUtil.fillTimes(timeBox, stall.getOpenTime(), stall.getCloseTime());
        });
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
            if (!orderDAO.isValidPickup(conn(), stall.getStallId(), pickup)) {
                UiUtil.showWarning(this, "That pick-up time is not allowed. Choose a time at least 2 hours from now,\n"
                        + "no more than 30 days ahead, and inside the stall's opening hours.");
                return;
            }
            BigDecimal total = BigDecimal.ZERO;
            for (CartItem item : cart) {
                total = total.add(item.getSubtotal());
            }
            if (!UiUtil.confirm(this, "Place this order for " + UiUtil.peso(total) + ", pick-up "
                    + UiUtil.format(pickup) + ", paid by " + method + "?")) {
                return;
            }

            // The order, its items and a Pending payment are saved in one transaction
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
