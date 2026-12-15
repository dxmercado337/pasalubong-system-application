package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.model.Vendor;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.sql.SQLException;

/** UI-10: Vendor Home. The buttons depend on the vendor's account status. */
public class VendorHomeScreen extends JFrame {

    private final Vendor vendor;

    public VendorHomeScreen(Vendor vendor) {
        this.vendor = vendor;

        setTitle("PA-Salubong - Vendor Home");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel top = new JPanel(new GridLayout(3, 1));
        top.add(new JLabel("Welcome, " + vendor.getOwnerName() + "!", JLabel.CENTER));
        top.add(new JLabel("Account status: " + vendor.getAccountStatus(), JLabel.CENTER));

        JButton stallsButton = new JButton("My Stalls");
        JButton productsButton = new JButton("My Products");
        JButton ordersButton = new JButton("Orders");
        JButton accountButton = new JButton("Account");
        JButton logOutButton = new JButton("Log Out");

        stallsButton.addActionListener(e -> open(new StallScreen(vendor)));
        productsButton.addActionListener(e -> open(new ProductScreen(vendor)));
        ordersButton.addActionListener(e -> open(new VendorOrdersScreen(vendor)));
        accountButton.addActionListener(e -> open(new VendorAccountScreen(vendor)));
        logOutButton.addActionListener(e -> open(new LoginScreen()));

        JPanel buttons = new JPanel(new GridLayout(0, 1, 8, 8));
        if (vendor.isVerified()) {
            try {
                OrderDAO orderDAO = new OrderDAO();
                int today = orderDAO.countTodayPickups(vendor.getVendorId());
                int open = orderDAO.countOpenOrders(vendor.getVendorId());
                top.add(new JLabel("Today's pick-ups: " + today + "     Open orders: " + open, JLabel.CENTER));
            } catch (SQLException e) {
                top.add(new JLabel("Could not load your orders: " + e.getMessage(), JLabel.CENTER));
            }
            buttons.add(stallsButton);
            buttons.add(productsButton);
            buttons.add(ordersButton);
        } else if (vendor.getAccountStatus().equals("Rejected")) {
            top.add(new JLabel("Your application was not approved.", JLabel.CENTER));
        } else {
            top.add(new JLabel("Your application is under review.", JLabel.CENTER));
        }
        buttons.add(accountButton);
        buttons.add(logOutButton);

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        content.add(top, BorderLayout.NORTH);
        content.add(buttons, BorderLayout.CENTER);
        setContentPane(content);

        setSize(420, 360);
        setLocationRelativeTo(null);
    }

    private void open(JFrame next) {
        next.setVisible(true);
        dispose();
    }
}
