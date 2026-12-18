package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.model.Vendor;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.sql.SQLException;

public class VendorHomeScreen extends JFrame {

    private final Vendor vendor;

    public VendorHomeScreen(Vendor vendor) {
        this.vendor = vendor;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JButton accountButton = new JButton("Account");
        JButton logOutButton = UiHelper.newSecondaryButton("Log Out");
        accountButton.addActionListener(e -> open(new VendorAccountScreen(vendor)));
        logOutButton.addActionListener(e -> open(new LoginScreen()));

        JPanel box = UiHelper.newColumn(
                UiHelper.newRow(UiHelper.newTitle("Hello, " + vendor.getOwnerName() + "!")),
                UiHelper.newRow(new JLabel("Account status: " + vendor.getAccountStatus())));

        // only Verified vendors manage stalls, products and orders
        if (vendor.isVerified()) {
            // summary cards; clicking a card opens the orders with that filter
            try {
                OrderDAO orderDAO = new OrderDAO();
                JButton todayButton = UiHelper.newCard(
                        String.valueOf(orderDAO.countTodayPickups(vendor.getVendorId())), "Today's pick-ups");
                JButton openButton = UiHelper.newCard(
                        String.valueOf(orderDAO.countOpenOrders(vendor.getVendorId())), "Open orders");
                todayButton.addActionListener(e -> open(new VendorOrdersScreen(vendor, true)));
                openButton.addActionListener(e -> open(new VendorOrdersScreen(vendor, false)));
                box.add(UiHelper.newRow(todayButton, openButton));
            } catch (SQLException e) {
                box.add(UiHelper.newRow(UiHelper.newHint("Could not load your orders: " + e.getMessage())));
            }

            JButton stallsButton = new JButton("Stalls");
            JButton productsButton = new JButton("Products");
            JButton ordersButton = new JButton("Orders");
            stallsButton.addActionListener(e -> open(new StallScreen(vendor)));
            productsButton.addActionListener(e -> open(new ProductScreen(vendor)));
            ordersButton.addActionListener(e -> open(new VendorOrdersScreen(vendor, false)));
            box.add(UiHelper.newButtonRow(stallsButton, productsButton, ordersButton, accountButton, logOutButton));
        } else {
            if (vendor.getAccountStatus().equals("Rejected")) {
                box.add(UiHelper.newRow(UiHelper.newBanner("Your application was not approved.")));
            } else {
                box.add(UiHelper.newRow(UiHelper.newBanner("Your application is under review.")));
            }
            box.add(UiHelper.newButtonRow(accountButton, logOutButton));
        }

        JPanel content = UiHelper.newContent();
        content.add(box, BorderLayout.NORTH);
        UiHelper.setPage(this, content);
    }

    private void open(JFrame next) {
        next.setVisible(true);
        dispose();
    }
}
