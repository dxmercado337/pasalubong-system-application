package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.CustomerDAO;
import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.model.OrderSummary;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

// UI-03: Customer Home
public class CustomerHomeScreen extends Screen {

    private final int customerId;
    // The cart is kept in memory only, until checkout or log out
    private final List<CartItem> cart = new ArrayList<>();
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final OrderDAO orderDAO = new OrderDAO();

    public CustomerHomeScreen(MainApp app, int customerId) {
        super(app);
        this.customerId = customerId;
    }

    @Override
    public void refresh() {
        removeAll();
        JButton logOutButton = new JButton("Log Out");
        logOutButton.addActionListener(e -> logOut());
        run(() -> {
            Customer customer = customerDAO.findById(conn(), customerId);
            int openOrders = orderDAO.countOpenCustomerOrders(conn(), customerId);
            List<OrderSummary> needPayment = orderDAO.findOrdersNeedingPayment(conn(), customerId);

            JPanel box = new JPanel();
            box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
            box.add(UiUtil.row(UiUtil.title("Welcome, " + customer.getFullName() + "!")));
            box.add(UiUtil.row(new JLabel("Open orders: " + openOrders)));

            // Reminder for QRPH and card orders that are not paid yet
            if (!needPayment.isEmpty()) {
                JButton reminder = new JButton(needPayment.size()
                        + (needPayment.size() == 1 ? " order needs" : " orders need") + " payment before pick-up");
                reminder.addActionListener(e -> openReminder(needPayment));
                box.add(UiUtil.row(reminder));
            }

            JButton browseButton = new JButton("Browse & Order");
            JButton ordersButton = new JButton("My Orders");
            JButton accountButton = new JButton("Account");
            browseButton.addActionListener(e -> app.open(new CatalogScreen(app, customerId, cart)));
            ordersButton.addActionListener(e -> app.open(new OrderHistoryScreen(app, customerId)));
            accountButton.addActionListener(e -> app.open(new CustomerAccountScreen(app, customerId)));
            box.add(UiUtil.row(browseButton, ordersButton, accountButton, logOutButton));
            if (!cart.isEmpty()) {
                box.add(UiUtil.row(new JLabel("Cart: " + cart.size() + " item(s) from "
                        + cart.get(0).getProduct().getStallName())));
            }
            add(box, BorderLayout.NORTH);
        });
        if (logOutButton.getParent() == null) {
            add(UiUtil.row(logOutButton), BorderLayout.SOUTH);   // the database refused; still allow Log Out
        }
        revalidate();
        repaint();
    }

    private void openReminder(List<OrderSummary> needPayment) {
        if (needPayment.size() == 1) {
            app.open(new OrderDetailScreen(app, customerId, needPayment.get(0).getPreorderId()));
            return;
        }
        String[] choices = new String[needPayment.size()];
        for (int i = 0; i < needPayment.size(); i++) {
            OrderSummary o = needPayment.get(i);
            choices[i] = "Order #" + o.getPreorderId() + "  " + o.getStallName() + "  "
                    + UiUtil.peso(o.getOrderTotal()) + "  pick-up " + UiUtil.format(o.getPickupDateTime());
        }
        Object chosen = JOptionPane.showInputDialog(this, "Open which order?", "PA-Salubong",
                JOptionPane.QUESTION_MESSAGE, null, choices, choices[0]);
        for (int i = 0; i < choices.length; i++) {
            if (choices[i].equals(chosen)) {
                app.open(new OrderDetailScreen(app, customerId, needPayment.get(i).getPreorderId()));
            }
        }
    }

    private void logOut() {
        if (cart.isEmpty() || UiUtil.confirm(this, "Your cart is not saved. Log out anyway?")) {
            app.showFirst(new LoginScreen(app, null));
        }
    }
}
