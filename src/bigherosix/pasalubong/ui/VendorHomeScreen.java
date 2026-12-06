package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.dao.VendorDAO;
import bigherosix.pasalubong.model.Vendor;
import java.awt.BorderLayout;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

// UI-10: Vendor Home
public class VendorHomeScreen extends Screen {

    private final int vendorId;
    private final VendorDAO vendorDAO = new VendorDAO();
    private final OrderDAO orderDAO = new OrderDAO();

    public VendorHomeScreen(MainApp app, int vendorId) {
        super(app);
        this.vendorId = vendorId;
    }

    @Override
    public void refresh() {
        removeAll();
        JButton logOutButton = new JButton("Log Out");
        logOutButton.addActionListener(e -> app.showFirst(new LoginScreen(app, null)));
        JButton accountButton = new JButton("Account");
        accountButton.addActionListener(e -> app.open(new VendorAccountScreen(app, vendorId)));

        run(() -> {
            Vendor vendor = vendorDAO.findById(conn(), vendorId);
            JPanel box = new JPanel();
            box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
            box.add(UiUtil.row(UiUtil.title("Hello, " + vendor.getOwnerName() + "!")));
            box.add(UiUtil.row(new JLabel("Account status: " + vendor.getAccountStatus())));

            // Only Verified vendors manage stalls, products and orders (BR-03)
            if (vendor.isVerified()) {
                JButton todayButton = new JButton("Today's pick-ups: " + orderDAO.countTodayPickups(conn(), vendorId));
                JButton openButton = new JButton("Open orders: " + orderDAO.countOpenVendorOrders(conn(), vendorId));
                todayButton.addActionListener(e -> app.open(new VendorOrdersScreen(app, vendorId, true)));
                openButton.addActionListener(e -> app.open(new VendorOrdersScreen(app, vendorId, false)));
                box.add(UiUtil.row(todayButton, openButton));

                JButton stallsButton = new JButton("Stalls");
                JButton productsButton = new JButton("Products");
                JButton ordersButton = new JButton("Orders");
                stallsButton.addActionListener(e -> app.open(new StallScreen(app, vendorId)));
                productsButton.addActionListener(e -> app.open(new ProductScreen(app, vendorId, null)));
                ordersButton.addActionListener(e -> app.open(new VendorOrdersScreen(app, vendorId, false)));
                box.add(UiUtil.row(stallsButton, productsButton, ordersButton, accountButton, logOutButton));
            } else {
                if ("Ongoing Verification".equals(vendor.getAccountStatus())) {
                    box.add(UiUtil.row(new JLabel("Your application is under review.")));
                } else {
                    box.add(UiUtil.row(new JLabel("Your application was not approved.")));
                }
                box.add(UiUtil.row(accountButton, logOutButton));
            }
            add(box, BorderLayout.NORTH);
        });
        if (logOutButton.getParent() == null) {
            add(UiUtil.row(logOutButton), BorderLayout.SOUTH);   // the database refused; still allow Log Out
        }
        revalidate();
        repaint();
    }
}
