package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.dao.VendorDAO;
import bigherosix.pasalubong.model.Vendor;
import bigherosix.pasalubong.util.ConsoleUtil;
import java.sql.Connection;
import java.sql.SQLException;

// Vendor Home (UI-10) and Vendor Account (UI-14)
public class VendorApp {

    private final Connection conn;
    private Vendor vendor;
    private final VendorDAO vendorDAO = new VendorDAO();
    private final OrderDAO orderDAO = new OrderDAO();

    public VendorApp(Connection conn, Vendor vendor) {
        this.conn = conn;
        this.vendor = vendor;
    }

    // UI-10: Vendor Home; returns when the vendor logs out or deletes the account
    public void run() {
        int vendorId = vendor.getVendorId();
        while (true) {
            try {
                vendor = vendorDAO.findById(conn, vendorId);
                ConsoleUtil.printHeader("Vendor Home  [UI-10]");
                System.out.println("Hello, " + vendor.getOwnerName() + "!   Account status: " + vendor.getAccountStatus());

                // Only Verified vendors manage stalls, products and orders (BR-03)
                if (vendor.isVerified()) {
                    System.out.println("[1] Stalls");
                    System.out.println("[2] Products");
                    System.out.println("[3] Orders");
                    System.out.println("[4] Account");
                    System.out.println("[5] Today's pick-ups: " + orderDAO.countTodayPickups(conn, vendorId));
                    System.out.println("[6] Open orders: " + orderDAO.countOpenVendorOrders(conn, vendorId));
                } else {
                    if ("Ongoing Verification".equals(vendor.getAccountStatus())) {
                        System.out.println("Your application is under review.");
                    } else {
                        System.out.println("Your application was not approved.");
                    }
                    System.out.println("[4] Account");
                }
                System.out.println("[0] Log Out");

                String choice = ConsoleUtil.readLine("Choose: ");
                if (choice.equals("0")) {
                    return;
                }
                if (choice.equals("4")) {
                    if (showAccount()) {
                        return;   // the account was deleted
                    }
                } else if (vendor.isVerified() && choice.equals("1")) {
                    new StallScreen(conn, vendorId).run();
                } else if (vendor.isVerified() && choice.equals("2")) {
                    new ProductScreen(conn, vendorId).run(null);
                } else if (vendor.isVerified() && choice.equals("3")) {
                    new VendorOrderScreen(conn, vendorId).run(false);
                } else if (vendor.isVerified() && choice.equals("5")) {
                    new VendorOrderScreen(conn, vendorId).run(true);
                } else if (vendor.isVerified() && choice.equals("6")) {
                    new VendorOrderScreen(conn, vendorId).run(false);
                } else {
                    System.out.println("Invalid option.");
                }
            } catch (SQLException e) {
                ConsoleUtil.showError(e);
            }
        }
    }

    // UI-14: Vendor Account; returns true when the account was deleted
    private boolean showAccount() throws SQLException {
        while (true) {
            vendor = vendorDAO.findById(conn, vendor.getVendorId());
            boolean hasStalls = vendorDAO.hasStalls(conn, vendor.getVendorId());
            String deleteLabel = vendor.isVerified() ? "Delete Account" : "Withdraw Application";

            ConsoleUtil.printHeader("Vendor Account  [UI-14]");
            System.out.println("Owner Name      : " + vendor.getOwnerName());
            System.out.println("Email           : " + vendor.getEmail());
            System.out.println("Contact Number  : " + vendor.getContactNo());
            System.out.println("Account Status  : " + vendor.getAccountStatus());
            System.out.println("Date Approved   : " + ConsoleUtil.format(vendor.getDateApproved()));
            System.out.println("[1] Edit Profile");
            System.out.println("[2] Change Password");
            if (hasStalls) {
                System.out.println("[-] " + deleteLabel + "  (disabled: your stalls' order history depends on this account.)");
            } else {
                System.out.println("[3] " + deleteLabel);
            }
            System.out.println("[0] Back");

            String choice = ConsoleUtil.readLine("Choose: ");
            try {
                if (choice.equals("1")) {
                    editProfile();
                } else if (choice.equals("2")) {
                    changePassword();
                } else if (choice.equals("3") && !hasStalls) {
                    if (deleteAccount(deleteLabel)) {
                        return true;
                    }
                } else if (choice.equals("0")) {
                    return false;
                } else {
                    System.out.println("Invalid option.");
                }
            } catch (SQLException e) {
                ConsoleUtil.showError(e);
            }
        }
    }

    // Account status and approval date are read-only: only the platform owner changes them
    private void editProfile() throws SQLException {
        int id = vendor.getVendorId();
        System.out.println("Press Enter to keep a value.");
        String name = ConsoleUtil.readText("Owner Name", vendor.getOwnerName());
        String email = ConsoleUtil.readEmail("Email", vendor.getEmail());
        while (vendorDAO.isEmailTaken(conn, email, id)) {
            System.out.println("This email belongs to another account.");
            email = ConsoleUtil.readEmail("Email", vendor.getEmail());
        }
        String contactNo = ConsoleUtil.readContactNo("Contact Number", vendor.getContactNo());
        while (vendorDAO.isContactNoTaken(conn, contactNo, id)) {
            System.out.println("This contact number belongs to another account.");
            contactNo = ConsoleUtil.readContactNo("Contact Number", vendor.getContactNo());
        }
        if (ConsoleUtil.confirm("Save changes?")) {
            vendorDAO.updateProfile(conn, id, name, email, contactNo);
            System.out.println(">> Profile saved.");
        }
    }

    private void changePassword() throws SQLException {
        String current = ConsoleUtil.readPassword("Current password: ");
        if (!vendorDAO.isPasswordCorrect(conn, vendor.getVendorId(), current)) {
            System.out.println(">> The current password is incorrect.");
            return;
        }
        System.out.println("Enter your new password.");
        String newPassword = ConsoleUtil.readNewPassword();
        vendorDAO.changePassword(conn, vendor.getVendorId(), newPassword);
        System.out.println(">> Password changed.");
    }

    // Allowed only for a vendor with no stalls (checked before this is offered)
    private boolean deleteAccount(String label) throws SQLException {
        String password = ConsoleUtil.readPassword("Enter your password to confirm: ");
        if (!vendorDAO.isPasswordCorrect(conn, vendor.getVendorId(), password)) {
            System.out.println(">> The password is incorrect.");
            return false;
        }
        if (!ConsoleUtil.confirm(label + " permanently?")) {
            return false;
        }
        vendorDAO.delete(conn, vendor.getVendorId());
        System.out.println(vendor.isVerified() ? ">> Your account was deleted." : ">> Your application was withdrawn.");
        return true;
    }
}
