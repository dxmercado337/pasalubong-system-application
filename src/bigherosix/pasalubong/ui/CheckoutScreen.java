package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.model.Stall;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

/** UI-05: Checkout. */
public class CheckoutScreen extends JFrame {

    private final Customer customer;
    private final List<CartItem> cart;
    private Stall stall;
    private BigDecimal total = BigDecimal.ZERO;

    private final OrderDAO orderDAO = new OrderDAO();

    private final JTextField dateField = new JTextField(LocalDate.now().plusDays(1).toString());
    private final JTextField timeField = new JTextField("10:00");
    private final JComboBox<String> methodBox =
            new JComboBox<>(new String[]{"QRPH", "Debit/Credit Card", "Cash-in-Hand"});

    public CheckoutScreen(Customer customer, List<CartItem> cart) {
        this.customer = customer;
        this.cart = cart;

        setTitle("PA-Salubong - Checkout");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // pick-up stall
        int stallId = cart.get(0).getProduct().getStallId();
        try {
            stall = new StallDAO().findById(stallId);
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not load the stall: " + e.getMessage());
        }
        JPanel stallPanel = new JPanel(new GridLayout(3, 1));
        stallPanel.setBorder(BorderFactory.createTitledBorder("Pick-up Stall"));
        if (stall != null) {
            stallPanel.add(new JLabel(stall.getStallName()));
            stallPanel.add(new JLabel(stall.getStallAddress()));
            stallPanel.add(new JLabel("Open " + stall.getOpenTime() + " to " + stall.getCloseTime()));
        }

        // order summary
        DefaultTableModel model = UiHelper.newTableModel(new String[]{"Product", "Price", "Qty", "Subtotal"});
        for (CartItem item : cart) {
            model.addRow(new Object[]{item.getProduct().getProductName(),
                    UiHelper.money(item.getProduct().getUnitPrice()), item.getQuantity(),
                    UiHelper.money(item.getSubtotal())});
            total = total.add(item.getSubtotal());
        }
        JPanel summaryPanel = new JPanel(new BorderLayout());
        summaryPanel.setBorder(BorderFactory.createTitledBorder("Order Summary"));
        summaryPanel.add(new JScrollPane(new JTable(model)), BorderLayout.CENTER);
        summaryPanel.add(new JLabel("Total: " + UiHelper.money(total)), BorderLayout.SOUTH);

        // pick-up time and payment
        JPanel form = UiHelper.newForm(
                new String[]{"Pick-up date (yyyy-mm-dd):", "Pick-up time (hh:mm, 24-hour):", "Payment method:"},
                new JComponent[]{dateField, timeField, methodBox});

        JButton placeButton = new JButton("Place Order");
        JButton backButton = new JButton("Back to Cart");
        placeButton.addActionListener(e -> placeOrder());
        backButton.addActionListener(e -> {
            new CatalogScreen(customer, cart).setVisible(true);
            dispose();
        });

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(form, BorderLayout.CENTER);
        bottom.add(UiHelper.newButtonRow(placeButton, backButton), BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(stallPanel, BorderLayout.NORTH);
        content.add(summaryPanel, BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);
        setContentPane(content);

        setSize(600, 560);
        setLocationRelativeTo(null);
    }

    private void placeOrder() {
        if (stall == null) {
            UiHelper.showError(this, "The pick-up stall could not be loaded.");
            return;
        }

        // read the pick-up date and time
        LocalDateTime pickup;
        try {
            LocalDate date = LocalDate.parse(dateField.getText().trim());
            LocalTime time = LocalTime.parse(timeField.getText().trim());
            pickup = LocalDateTime.of(date, time);
        } catch (DateTimeParseException e) {
            UiHelper.showError(this, "Please enter the date as yyyy-mm-dd and the time as hh:mm (for example 2026-12-20 and 14:30).");
            return;
        }
        String method = (String) methodBox.getSelectedItem();

        try {
            // the database function checks the stall's hours and the 2-hour / 30-day limits
            if (!orderDAO.isValidPickup(stall.getStallId(), pickup)) {
                UiHelper.showError(this, "This pick-up time is not allowed.\n"
                        + "It must be at least 2 hours from now, within 30 days, and between "
                        + stall.getOpenTime() + " and " + stall.getCloseTime() + ".");
                return;
            }
            if (!UiHelper.confirm(this, "Place this order for " + UiHelper.money(total) + "?")) {
                return;
            }

            int orderId = orderDAO.placeOrder(customer.getCustomerId(), stall.getStallId(), pickup, method, cart);
            cart.clear();

            if (method.equals("Cash-in-Hand")) {
                UiHelper.showInfo(this, "Order #" + orderId + " was placed. Pay in cash at the stall.");
            } else if (UiHelper.confirm(this, "Order #" + orderId + " was placed.\nPay now? "
                    + "(If not, pay later from My Orders before pick-up.)")) {
                payNow(orderId, method);
            }
            new MyOrdersScreen(customer, cart).setVisible(true);
            dispose();
        } catch (SQLException e) {
            UiHelper.showError(this, "The order was not placed: " + e.getMessage());
        }
    }

    private void payNow(int orderId, String method) {
        String reference = UiHelper.newReferenceNo(method);
        try {
            orderDAO.payOrder(orderId, customer.getCustomerId(), reference);
            UiHelper.showInfo(this, "Payment received.\nReference number: " + reference);
        } catch (SQLException e) {
            UiHelper.showError(this, "The order was placed, but the payment failed: " + e.getMessage()
                    + "\nYou can pay later from My Orders.");
        }
    }
}
