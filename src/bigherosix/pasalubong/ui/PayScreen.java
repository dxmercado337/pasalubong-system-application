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

// simulated online payment of one QRPH or card order
public class PayScreen extends JFrame {

    private final Customer customer;
    private final List<CartItem> cart;
    private final int orderId;
    private final OrderDAO orderDAO = new OrderDAO();

    public PayScreen(Customer customer, List<CartItem> cart, int orderId) {
        this.customer = customer;
        this.cart = cart;
        this.orderId = orderId;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JButton backButton = UiHelper.newSecondaryButton("Back");
        backButton.addActionListener(e -> backToOrder());
        JPanel content = UiHelper.newContent();

        Order order = OrderDetailScreen.findOrder(customer.getCustomerId(), orderId);
        if (order == null) {
            content.add(UiHelper.newRow(new JLabel("Order #" + orderId + " was not found in your orders.")),
                    BorderLayout.NORTH);
            content.add(UiHelper.newButtonRow(backButton), BorderLayout.SOUTH);
        } else {
            content.add(UiHelper.newColumn(
                    UiHelper.newRow(UiHelper.newTitle("Pay for Order #" + orderId)),
                    UiHelper.newForm(new String[]{"Stall", "Pick-up", "Amount due", "Method"},
                            new JComponent[]{new JLabel(order.getStallName()),
                                    new JLabel(UiHelper.dateTime(order.getPickupDateTime())),
                                    new JLabel(UiHelper.money(order.getOrderTotal())),
                                    new JLabel(order.getPaymentMethod())}),
                    UiHelper.newRow(UiHelper.newHint("Simulated online payment: no card numbers are entered or stored."))),
                    BorderLayout.NORTH);
            try {
                content.add(new JScrollPane(UiHelper.newLinesTable(orderDAO.findLines(orderId))), BorderLayout.CENTER);
            } catch (SQLException e) {
                UiHelper.showError(this, "Could not load the items: " + e.getMessage());
            }
            JButton confirmButton = new JButton("Confirm Payment");
            confirmButton.addActionListener(e -> pay(order));
            content.add(UiHelper.newButtonRow(confirmButton, backButton), BorderLayout.SOUTH);
        }
        UiHelper.setPage(this, content);
    }

    private void pay(Order order) {
        String reference = UiHelper.newReferenceNo(order.getPaymentMethod());
        try {
            // the stored procedure refuses cash, paid, closed or other customers' orders
            orderDAO.payOrder(orderId, customer.getCustomerId(), reference);
            UiHelper.showInfo(this, "Payment received. Receipt:"
                    + "\nOrder #: " + orderId
                    + "\nAmount paid: " + UiHelper.money(order.getOrderTotal())
                    + "\nMethod: " + order.getPaymentMethod()
                    + "\nReference No: " + reference);
            backToOrder();
        } catch (SQLException e) {
            UiHelper.showError(this, e.getMessage());
        }
    }

    private void backToOrder() {
        new OrderDetailScreen(customer, cart, orderId).setVisible(true);
        dispose();
    }
}
