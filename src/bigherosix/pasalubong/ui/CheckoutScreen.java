package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.model.Stall;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public class CheckoutScreen extends JFrame {

    private final Customer customer;
    private final List<CartItem> cart;
    private Stall stall;
    private BigDecimal total = BigDecimal.ZERO;

    private final OrderDAO orderDAO = new OrderDAO();

    private final JComboBox<LocalDate> dateBox = UiHelper.newPickupDateBox();
    private final JComboBox<LocalTime> timeBox = new JComboBox<>();
    private final JComboBox<String> methodBox =
            new JComboBox<>(new String[]{"QRPH", "Debit/Credit Card", "Cash-in-Hand"});

    public CheckoutScreen(Customer customer, List<CartItem> cart) {
        this.customer = customer;
        this.cart = cart;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // order summary
        DefaultTableModel model = UiHelper.newTableModel(new String[]{"Product", "Quantity", "Unit Price", "Subtotal"});
        for (CartItem item : cart) {
            model.addRow(new Object[]{item.getProduct().getProductName(), item.getQuantity(),
                    UiHelper.money(item.getProduct().getUnitPrice()), UiHelper.money(item.getSubtotal())});
            total = total.add(item.getSubtotal());
        }
        JTable table = UiHelper.newTable(model);

        // pick-up stall; the time picker only offers times inside the stall's opening hours
        JPanel top = UiHelper.newColumn(UiHelper.newRow(UiHelper.newTitle("Checkout")));
        if (!cart.isEmpty()) {
            try {
                stall = new StallDAO().findById(cart.get(0).getProduct().getStallId());
                top.add(UiHelper.newRow(new JLabel("Pick-up stall: " + stall.getStallName())));
                top.add(UiHelper.newRow(new JLabel(stall.getStallAddress())));
                top.add(UiHelper.newRow(new JLabel("Open " + UiHelper.hours(stall.getOpenTime(), stall.getCloseTime()))));
                UiHelper.fillTimes(timeBox, stall.getOpenTime(), stall.getCloseTime());
            } catch (SQLException e) {
                UiHelper.showError(this, "Could not load the stall: " + e.getMessage());
            }
        }

        JButton placeButton = new JButton("Place Order");
        JButton backButton = UiHelper.newSecondaryButton("Back");
        placeButton.addActionListener(e -> placeOrder());
        placeButton.setEnabled(!cart.isEmpty());
        backButton.addActionListener(e -> {
            new CartScreen(customer, cart).setVisible(true);
            dispose();
        });

        JPanel bottom = UiHelper.newColumn(
                UiHelper.newRow(new JLabel(cart.isEmpty() ? "Your cart is empty." : "Total: " + UiHelper.money(total))),
                UiHelper.newForm(new String[]{"Pick-up date", "Pick-up time", "Payment method"},
                        new JComponent[]{dateBox, timeBox, methodBox}),
                UiHelper.newButtonRow(placeButton, backButton));

        JPanel content = UiHelper.newContent();
        content.add(top, BorderLayout.NORTH);
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);
        UiHelper.setPage(this, content);
    }

    private void placeOrder() {
        if (stall == null) {
            UiHelper.showError(this, "The pick-up stall could not be loaded.");
            return;
        }
        LocalDate date = (LocalDate) dateBox.getSelectedItem();
        LocalTime time = (LocalTime) timeBox.getSelectedItem();
        if (date == null || time == null) {
            UiHelper.showError(this, "Choose a pick-up date and time.");
            return;
        }
        LocalDateTime pickup = LocalDateTime.of(date, time);
        String method = (String) methodBox.getSelectedItem();

        try {
            // the database function checks the stall's hours and the 2-hour / 30-day limits
            if (!orderDAO.isValidPickup(stall.getStallId(), pickup)) {
                UiHelper.showError(this, "That pick-up time is not allowed. Choose a time at least 2 hours "
                        + "from now,\nno more than 30 days ahead, and inside the stall's opening hours.");
                return;
            }
            if (!UiHelper.confirm(this, "Place this order for " + UiHelper.money(total) + ", pick-up "
                    + UiHelper.dateTime(pickup) + ", paid by " + method + "?")) {
                return;
            }

            int orderId = orderDAO.placeOrder(customer.getCustomerId(), stall.getStallId(), pickup, method, cart);
            cart.clear();
            UiHelper.showInfo(this, "Order #" + orderId + " placed. Status: In Progress, payment: Pending.");

            // QRPH and card orders can be paid right away
            if (!method.equals("Cash-in-Hand") && UiHelper.confirm(this, "Pay for order #" + orderId + " now?")) {
                new PayScreen(customer, cart, orderId).setVisible(true);
            } else {
                if (!method.equals("Cash-in-Hand")) {
                    UiHelper.showInfo(this, "Remember to pay before your pick-up time.");
                }
                new OrderDetailScreen(customer, cart, orderId).setVisible(true);
            }
            dispose();
        } catch (SQLException e) {
            UiHelper.showError(this, "The order was not placed: " + e.getMessage());
        }
    }
}
