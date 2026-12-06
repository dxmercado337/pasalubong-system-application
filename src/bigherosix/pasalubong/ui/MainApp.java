package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.config.DBConnection;
import bigherosix.pasalubong.dao.CustomerDAO;
import bigherosix.pasalubong.dao.VendorDAO;
import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.model.Vendor;
import bigherosix.pasalubong.util.ConsoleUtil;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;

/**
 * PA-Salubong: Online Pasalubong Pre-Order System.
 * Everyone starts here, at the Main Portal & Login (UI-01) and Registration (UI-02).
 *
 * @author Kaile Chemf Corpuz
 * @author Lance Derick Hsia
 * @author Kim Jerald Mendoza
 * @author Dylan Xchyler Mercado
 * @author Mharc Khevin Nones
 * @author Ahron John Sahagun
 */
public class MainApp {

    private final Connection conn;
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final VendorDAO vendorDAO = new VendorDAO();

    public MainApp(Connection conn) {
        this.conn = conn;
    }

    public static void main(String[] args) {
        try (Connection conn = DBConnection.getConnection()) {
            new MainApp(conn).run();
        } catch (SQLException e) {
            System.out.println("Cannot connect to the database: " + e.getMessage());
        }
    }

    // UI-01: Main Portal & Login
    private void run() {
        while (true) {
            ConsoleUtil.printHeader("PA-SALUBONG  |  Online Pasalubong Pre-Order  [UI-01 Main Portal]");
            System.out.println("[1] Log In as Customer");
            System.out.println("[2] Log In as Vendor");
            System.out.println("[3] Create an Account");
            System.out.println("[0] Exit");
            String choice = ConsoleUtil.readLine("Choose: ");
            try {
                switch (choice) {
                    case "1" -> logIn(false);
                    case "2" -> logIn(true);
                    case "3" -> register();
                    case "0" -> {
                        System.out.println("Thank you for using PA-Salubong!");
                        return;
                    }
                    default -> System.out.println("Invalid option.");
                }
            } catch (SQLException e) {
                ConsoleUtil.showError(e);
            }
        }
    }

    private void logIn(boolean asVendor) throws SQLException {
        System.out.println(asVendor ? "-- Vendor Log In --" : "-- Customer Log In --");
        String email = ConsoleUtil.readLine("Email: ");
        String password = ConsoleUtil.readPassword("Password: ");
        if (email.isEmpty() || password.isEmpty()) {
            System.out.println(">> Enter both your email and password to log in.");
            return;
        }
        // The same message for a wrong email or a wrong password, so registered emails are not revealed
        if (asVendor) {
            Vendor vendor = vendorDAO.logIn(conn, email, password);
            if (vendor == null) {
                System.out.println(">> Incorrect email or password.");
            } else {
                new VendorApp(conn, vendor).run();
            }
        } else {
            Customer customer = customerDAO.logIn(conn, email, password);
            if (customer == null) {
                System.out.println(">> Incorrect email or password.");
            } else {
                new CustomerApp(conn, customer).run();
            }
        }
    }

    // UI-02: Registration
    private void register() throws SQLException {
        ConsoleUtil.printHeader("Create an Account  [UI-02 Registration]");
        System.out.println("[1] Customer");
        System.out.println("[2] Vendor");
        System.out.println("[0] Back");
        String choice = ConsoleUtil.readLine("Register as: ");
        if (!choice.equals("1") && !choice.equals("2")) {
            return;
        }
        boolean asVendor = choice.equals("2");

        String name = ConsoleUtil.readRequired(asVendor ? "Owner Name: " : "Full Name: ");
        String email = ConsoleUtil.readEmail("Email", null);
        while (asVendor ? vendorDAO.isEmailTaken(conn, email, 0) : customerDAO.isEmailTaken(conn, email, 0)) {
            System.out.println("This email is already registered.");
            email = ConsoleUtil.readEmail("Email", null);
        }
        String contactNo = ConsoleUtil.readContactNo("Contact Number", null);
        while (asVendor ? vendorDAO.isContactNoTaken(conn, contactNo, 0)
                : customerDAO.isContactNoTaken(conn, contactNo, 0)) {
            System.out.println("This contact number is already registered.");
            contactNo = ConsoleUtil.readContactNo("Contact Number", null);
        }
        String password = ConsoleUtil.readNewPassword();

        if (!ConsoleUtil.confirm("Register this account?")) {
            return;
        }
        try {
            if (asVendor) {
                vendorDAO.register(conn, name, email, password, contactNo);
            } else {
                customerDAO.register(conn, name, email, password, contactNo);
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            // Someone else registered the same email or number a moment ago (UNIQUE constraint)
            System.out.println(">> That email or contact number is already registered.");
            return;
        }
        System.out.println(">> Account created, please log in.");
        if (asVendor) {
            System.out.println(">> You can start selling once the platform approves your application.");
        }
    }
}
