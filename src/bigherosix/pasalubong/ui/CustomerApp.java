package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.CustomerDAO;
import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.model.OrderSummary;
import bigherosix.pasalubong.util.ConsoleUtil;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// Customer Home (UI-03) and Customer Account (UI-09)
public class CustomerApp {

    private final Connection conn;
    private Customer customer;
    private final List<CartItem> cart = new ArrayList<>();   // kept in memory only
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final OrderDAO orderDAO = new OrderDAO();
    private final CustomerOrderScreen orderScreen;
    private final ShopScreen shopScreen;

    public CustomerApp(Connection conn, Customer customer) {
        this.conn = conn;
        this.customer = customer;
        this.orderScreen = new CustomerOrderScreen(conn, customer.getCustomerId());
        this.shopScreen = new ShopScreen(conn, customer.getCustomerId(), cart, orderScreen);
    }

    // UI-03: Customer Home; returns when the customer logs out or deletes the account
    public void run() {
        while (true) {
            try {
                int openOrders = orderDAO.countOpenCustomerOrders(conn, customer.getCustomerId());
                List<OrderSummary> needPayment = orderDAO.findOrdersNeedingPayment(conn, customer.getCustomerId());

                ConsoleUtil.printHeader("Customer Home  [UI-03]");
                System.out.println("Welcome, " + customer.getFullName() + "!");
                System.out.println("Open orders: " + openOrders);
                if (!needPayment.isEmpty()) {
                    System.out.println("Reminder: " + needPayment.size()
                            + (needPayment.size() == 1 ? " order needs" : " orders need") + " payment before pick-up.");
                }
                System.out.println("[1] Browse & Order (cart: " + cart.size() + " item(s))");
                System.out.println("[2] My Orders");
                System.out.println("[3] Account");
                if (!needPayment.isEmpty()) {
                    System.out.println("[4] Open the order(s) that need payment");
                }
                System.out.println("[0] Log Out");

                String choice = ConsoleUtil.readLine("Choose: ");
                switch (choice) {
                    case "1" -> shopScreen.run();
                    case "2" -> orderScreen.showHistory();
                    case "3" -> {
                        if (showAccount()) {
                            return;   // the account was deleted
                        }
                    }
                    case "4" -> {
                        if (!needPayment.isEmpty()) {
                            openReminder(needPayment);
                        } else {
                            System.out.println("Invalid option.");
                        }
                    }
                    case "0" -> {
                        if (cart.isEmpty() || ConsoleUtil.confirm("Your cart is not saved. Log out anyway?")) {
                            return;
                        }
                    }
                    default -> System.out.println("Invalid option.");
                }
            } catch (SQLException e) {
                ConsoleUtil.showError(e);
            }
        }
    }

    private void openReminder(List<OrderSummary> needPayment) throws SQLException {
        if (needPayment.size() == 1) {
            orderScreen.showDetails(needPayment.get(0).getPreorderId());
            return;
        }
        for (OrderSummary o : needPayment) {
            System.out.println("  Order #" + o.getPreorderId() + "  " + o.getStallName() + "  "
                    + ConsoleUtil.peso(o.getOrderTotal()) + "  pick-up " + ConsoleUtil.format(o.getPickupDateTime()));
        }
        int orderId = ConsoleUtil.readInt("Order number (0 = back): ", 0, Integer.MAX_VALUE);
        if (orderId != 0) {
            orderScreen.showDetails(orderId);
        }
    }

    // UI-09: Customer Account; returns true when the account was deleted
    private boolean showAccount() throws SQLException {
        while (true) {
            customer = customerDAO.findById(conn, customer.getCustomerId());
            ConsoleUtil.printHeader("Customer Account  [UI-09]");
            System.out.println("Full Name       : " + customer.getFullName());
            System.out.println("Email           : " + customer.getEmail());
            System.out.println("Contact Number  : " + customer.getContactNo());
            System.out.println("Date Registered : " + ConsoleUtil.format(customer.getDateRegistered()));
            System.out.println("[1] Edit Profile");
            System.out.println("[2] Change Password");
            System.out.println("[3] Delete Account");
            System.out.println("[0] Back");

            String choice = ConsoleUtil.readLine("Choose: ");
            try {
                switch (choice) {
                    case "1" -> editProfile();
                    case "2" -> changePassword();
                    case "3" -> {
                        if (deleteAccount()) {
                            return true;
                        }
                    }
                    case "0" -> {
                        return false;
                    }
                    default -> System.out.println("Invalid option.");
                }
            } catch (SQLException e) {
                ConsoleUtil.showError(e);
            }
        }
    }

    private void editProfile() throws SQLException {
        int id = customer.getCustomerId();
        System.out.println("Press Enter to keep a value.");
        String name = ConsoleUtil.readText("Full Name", customer.getFullName());
        String email = ConsoleUtil.readEmail("Email", customer.getEmail());
        while (customerDAO.isEmailTaken(conn, email, id)) {
            System.out.println("This email belongs to another account.");
            email = ConsoleUtil.readEmail("Email", customer.getEmail());
        }
        String contactNo = ConsoleUtil.readContactNo("Contact Number", customer.getContactNo());
        while (customerDAO.isContactNoTaken(conn, contactNo, id)) {
            System.out.println("This contact number belongs to another account.");
            contactNo = ConsoleUtil.readContactNo("Contact Number", customer.getContactNo());
        }
        if (ConsoleUtil.confirm("Save changes?")) {
            customerDAO.updateProfile(conn, id, name, email, contactNo);
            System.out.println(">> Profile saved.");
        }
    }

    private void changePassword() throws SQLException {
        String current = ConsoleUtil.readPassword("Current password: ");
        if (!customerDAO.isPasswordCorrect(conn, customer.getCustomerId(), current)) {
            System.out.println(">> The current password is incorrect.");
            return;
        }
        System.out.println("Enter your new password.");
        String newPassword = ConsoleUtil.readNewPassword();
        customerDAO.changePassword(conn, customer.getCustomerId(), newPassword);
        System.out.println(">> Password changed.");
    }

    // Allowed only for an account with no orders
    private boolean deleteAccount() throws SQLException {
        if (customerDAO.hasOrders(conn, customer.getCustomerId())) {
            System.out.println(">> Your account has orders. Order history must be kept for the vendors' records,");
            System.out.println("   so the account cannot be deleted.");
            return false;
        }
        String password = ConsoleUtil.readPassword("Enter your password to confirm: ");
        if (!customerDAO.isPasswordCorrect(conn, customer.getCustomerId(), password)) {
            System.out.println(">> The password is incorrect.");
            return false;
        }
        if (!ConsoleUtil.confirm("Delete your account permanently?")) {
            return false;
        }
        customerDAO.delete(conn, customer.getCustomerId());
        System.out.println(">> Your account was deleted.");
        return true;
    }
}
