package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.model.Order;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CustomerHomeScreen extends JFrame {

    private final Customer customer;
    private final List<CartItem> cart;   // kept in memory while the customer is logged in

    public CustomerHomeScreen(Customer customer) {
        this(customer, new ArrayList<>());
    }

    public CustomerHomeScreen(Customer customer, List<CartItem> cart) {
        this.customer = customer;
        this.cart = cart;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JButton browseButton = new JButton("Browse & Order");
        JButton ordersButton = new JButton("My Orders");
        JButton accountButton = new JButton("Account");
        JButton logOutButton = UiHelper.newSecondaryButton("Log Out");
        browseButton.addActionListener(e -> open(new CatalogScreen(customer, cart)));
        ordersButton.addActionListener(e -> open(new MyOrdersScreen(customer, cart)));
        accountButton.addActionListener(e -> open(new CustomerAccountScreen(customer, cart)));
        logOutButton.addActionListener(e -> logOut());

        JPanel box = UiHelper.newColumn(UiHelper.newRow(UiHelper.newTitle("Welcome, " + customer.getFullName() + "!")));
        try {
            // count the open orders: In Progress and Ready for Pickup
            int openOrders = 0;
            for (Order o : new OrderDAO().findByCustomer(customer.getCustomerId())) {
                if (o.getOrderStatus().equals("In Progress") || o.getOrderStatus().equals("Ready for Pickup")) {
                    openOrders++;
                }
            }
            box.add(UiHelper.newRow(new JLabel("Open orders: " + openOrders)));

            // a reminder card for QRPH and card orders that are not paid yet
            int unpaid = new OrderDAO().countNeedingPayment(customer.getCustomerId());
            if (unpaid > 0) {
                JButton reminder = UiHelper.newCard("Reminder", unpaid
                        + (unpaid == 1 ? " order needs" : " orders need") + " payment before pick-up.");
                reminder.addActionListener(e -> open(new MyOrdersScreen(customer, cart)));
                box.add(UiHelper.newRow(reminder));
            }
        } catch (SQLException e) {
            box.add(UiHelper.newRow(UiHelper.newHint("Could not load your orders: " + e.getMessage())));
        }
        box.add(UiHelper.newButtonRow(browseButton, ordersButton, accountButton, logOutButton));

        JPanel content = UiHelper.newContent();
        content.add(box, BorderLayout.NORTH);
        UiHelper.setPage(this, content);
    }

    private void open(JFrame next) {
        next.setVisible(true);
        dispose();
    }

    private void logOut() {
        if (!cart.isEmpty() && !UiHelper.confirm(this, "Your cart is not saved. Log out anyway?")) {
            return;
        }
        open(new LoginScreen());
    }
}
