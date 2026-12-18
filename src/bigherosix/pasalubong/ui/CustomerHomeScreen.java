package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Customer;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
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

        setTitle("PA-Salubong - Customer Home");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JLabel greeting = UiHelper.newTitle("Welcome, " + customer.getFullName() + "!");
        JLabel reminder = UiHelper.newHint(" ");
        try {
            int unpaid = new OrderDAO().countNeedingPayment(customer.getCustomerId());
            if (unpaid > 0) {
                reminder.setText(unpaid + " order(s) need payment before pick-up. Open My Orders to pay.");
            }
        } catch (SQLException e) {
            reminder.setText("Could not load your orders: " + e.getMessage());
        }

        JButton browseButton = new JButton("Browse & Order");
        JButton ordersButton = new JButton("My Orders");
        JButton accountButton = new JButton("Account");
        JButton logOutButton = UiHelper.newSecondaryButton("Log Out");

        browseButton.addActionListener(e -> {
            new CatalogScreen(customer, cart).setVisible(true);
            dispose();
        });
        ordersButton.addActionListener(e -> {
            new MyOrdersScreen(customer, cart).setVisible(true);
            dispose();
        });
        accountButton.addActionListener(e -> {
            new CustomerAccountScreen(customer, cart).setVisible(true);
            dispose();
        });
        logOutButton.addActionListener(e -> logOut());

        JPanel top = new JPanel(new GridLayout(2, 1));
        top.add(greeting);
        top.add(reminder);

        JPanel buttons = new JPanel(new GridLayout(4, 1, 8, 8));
        buttons.add(browseButton);
        buttons.add(ordersButton);
        buttons.add(accountButton);
        buttons.add(logOutButton);

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        content.add(top, BorderLayout.NORTH);
        content.add(buttons, BorderLayout.CENTER);
        UiHelper.setPage(this, content);

        setSize(520, 440);
        setLocationRelativeTo(null);
    }

    private void logOut() {
        if (!cart.isEmpty() && !UiHelper.confirm(this, "Your cart is not saved. Log out anyway?")) {
            return;
        }
        new LoginScreen().setVisible(true);
        dispose();
    }
}
