package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.config.DBConnection;
import bigherosix.pasalubong.dao.VendorDAO;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Scanner;

/**
 * Console-based User Interface (Presentation Layer) for Vendors in the PA-Salubong system.
 * <p>
 * Enables local BLISTT merchants to:
 * <ul>
 *   <li>Inspect their assigned physical stall details and current product roster.</li>
 *   <li>Post new pasalubong products to the online catalog (strictly restricted to {@code Verified} accounts).</li>
 *   <li>Monitor incoming pending ({@code 'In Progress'}) pre-orders with date or product-based filtering.</li>
 * </ul>
 * Connects to the shared {@code pasalubong} MySQL database via {@link VendorDAO}.
 *
 * @author Kaile Chemf Corpuz
 * @author Lance Derick Hsia
 * @author Kim Jerald Mendoza
 * @author Dylan Xchyler Mercado
 * @author Mharc Khevin Nones
 * @author Ahron John Sahagun
 */
public class VendorApp {

    /** Shared console input reader for capturing vendor menu selections and product data. */
    private static final Scanner scanner = new Scanner(System.in);

    /** Data Access Object responsible for executing parameterized JDBC queries for vendor operations. */
    private static final VendorDAO vendorDAO = new VendorDAO();

    /**
     * Entry point for the Vendor Console Application.
     * <p>
     * Opens a JDBC connection via {@link DBConnection#getConnection()}, authenticates the vendor
     * by {@code vendorid}, displays their current verification status ({@code Verified} vs.
     * {@code Ongoing Verification}), and launches the vendor dashboard menu loop.
     *
     * @param args Command-line arguments (not used).
     */
    public static void main(String[] args) {
        try (Connection conn = DBConnection.getConnection()) {
            System.out.println("+===========================================================================+");
            System.out.println("|                 PA-SALUBONG VENDOR CONSOLE APPLICATION                    |");
            System.out.println("+===========================================================================+");
            System.out.print("Enter Vendor ID to Login (e.g., 10xxx): ");
            int vendorId = Integer.parseInt(scanner.nextLine().trim());

            // [R] Fetch vendor owner name and account verification status
            String[] vendorInfo = vendorDAO.getVendorDetails(conn, vendorId);
            if (vendorInfo == null) {
                System.out.println(">> Vendor ID not found.");
                return;
            }

            String vendorName = vendorInfo[0];
            String status = vendorInfo[1];
            System.out.println(">> Logged in as: " + vendorName + " | Account Status: " + status);

            while (true) {
                System.out.println("\n--- VENDOR MENU (" + vendorName + ") ---");
                System.out.println("[1] View Stall & Current Product Roster");
                System.out.println("[2] Post New Product to Online Catalog");
                System.out.println("[3] Modify Existing Product (Name, Price, Category, or Status)");
                System.out.println("[4] View Pending Orders (with Filtering)");
                System.out.println("[0] Exit Vendor Application");
                System.out.print("Select Option: ");
                String choice = scanner.nextLine().trim();

                switch (choice) {
                    case "1":
                        vendorDAO.displayVendorStallAndProducts(conn, vendorId);
                        break;
                    case "2":
                        handlePostProduct(conn, vendorId);
                        break;
                    case "3":
                        handleModifyProduct(conn, vendorId);
                        break;
                    case "4":
                        handleFilterPendingOrders(conn, vendorId);
                        break;
                    case "0":
                        System.out.println("Closing Vendor Application.");
                        return;
                    default:
                        System.out.println("Invalid option.");
                }
            }
        } catch (Exception e) {
            System.err.println("Application Error: " + e.getMessage());
        }
    }

    /**
     * Handles posting a new product listing to the vendor's online catalog.
     * <p>
     * Automatically assigns and displays the next available {@code productid} from the database
     * so the vendor only needs to enter the product name, unit price, and category ID.
     *
     * @param conn     Active JDBC database connection.
     * @param vendorId ID of the logged-in vendor.
     * @throws SQLException If a database error occurs while querying or inserting the product.
     */
    private static void handlePostProduct(Connection conn, int vendorId) throws SQLException {
        // Business Rule: Block unverified accounts from publishing catalog items
        if (!vendorDAO.isVendorVerified(conn, vendorId)) {
            System.out.println(">> ACCESS BLOCKED: Unverified vendors cannot post products online.");
            return;
        }

        // [R] Look up the stall owned by this vendor
        int stallId = vendorDAO.getVendorStallId(conn, vendorId);
        if (stallId == -1) {
            System.out.println(">> You must register a stall before posting products.");
            return;
        }

        // [R] Automatically determine the next available Product ID
        int autoProductId = vendorDAO.getNextAvailableProductId(conn);

        System.out.println("\n--- POST NEW PRODUCT ---");
        System.out.println("Product ID (Auto-Assigned) : " + autoProductId);
        vendorDAO.displayCategories(conn);
        System.out.print("Product Name               : ");
        String name = scanner.nextLine().trim();
        System.out.print("Unit Price (P)             : ");
        double price = Double.parseDouble(scanner.nextLine().trim());
        System.out.print("Category ID                : ");
        int catId = Integer.parseInt(scanner.nextLine().trim());

        if (price <= 0) {
            System.out.println(">> Price must be greater than zero.");
            return;
        }

        // [C] Insert new product using the auto-assigned Product ID
        if (vendorDAO.postProduct(conn, autoProductId, name, price, stallId, catId)) {
            System.out.println(">> Product [ID: " + autoProductId + "] '" + name + "' posted successfully to your online catalog!");
        }
    }

    /**
     * Allows a verified vendor to edit an existing product's name, unit price, category,
     * or active availability status ({@code isactive}).
     *
     * @param conn     Active JDBC database connection.
     * @param vendorId ID of the logged-in vendor.
     * @throws SQLException If a database error occurs while querying or updating the product.
     */
    private static void handleModifyProduct(Connection conn, int vendorId) throws SQLException {
        if (!vendorDAO.isVendorVerified(conn, vendorId)) {
            System.out.println(">> ACCESS BLOCKED: Unverified vendors cannot modify products.");
            return;
        }

        int stallId = vendorDAO.getVendorStallId(conn, vendorId);
        if (stallId == -1) {
            System.out.println(">> No stall registered under your account.");
            return;
        }

        // [R] Display the vendor's current product roster
        vendorDAO.displayVendorStallAndProducts(conn, vendorId);
        System.out.print("\nEnter Product ID to Modify (or 0 to cancel): ");
        int productId = Integer.parseInt(scanner.nextLine().trim());
        if (productId == 0) return;

        // [R] Fetch existing values to allow selective field updates
        String[] current = vendorDAO.getProductByIdAndStall(conn, productId, stallId);
        if (current == null) {
            System.out.println(">> Product ID " + productId + " was not found in your stall.");
            return;
        }

        System.out.println("\n--- MODIFY PRODUCT [ID: " + productId + "] (Press Enter to keep current value) ---");
        System.out.print("Product Name [" + current[0] + "]: ");
        String nameInput = scanner.nextLine().trim();
        String newName = nameInput.isEmpty() ? current[0] : nameInput;

        System.out.print("Unit Price [P" + current[1] + "]: ");
        String priceInput = scanner.nextLine().trim();
        double newPrice = priceInput.isEmpty() ? Double.parseDouble(current[1]) : Double.parseDouble(priceInput);
        if (newPrice <= 0) {
            System.out.println(">> Price must be greater than zero.");
            return;
        }

        vendorDAO.displayCategories(conn);
        System.out.print("Category ID [" + current[2] + "]: ");
        String catInput = scanner.nextLine().trim();
        int newCatId = catInput.isEmpty() ? Integer.parseInt(current[2]) : Integer.parseInt(catInput);

        System.out.print("Active Status [1: Available | 0: Discontinued] (Current: " + current[3] + "): ");
        String activeInput = scanner.nextLine().trim();
        int newIsActive = activeInput.isEmpty() ? Integer.parseInt(current[3]) : Integer.parseInt(activeInput);
        if (newIsActive != 0 && newIsActive != 1) {
            System.out.println(">> Active status must be 1 or 0.");
            return;
        }

        // [U] Persist updated product attributes
        if (vendorDAO.updateProduct(conn, productId, stallId, newName, newPrice, newCatId, newIsActive)) {
            System.out.println(">> Product [ID: " + productId + "] updated successfully!");
        }
    }

    /**
     * Displays incoming pending ({@code 'In Progress'}) pre-orders for the vendor's stall with filtering.
     * <p>
     * Supports three query modes delegated to {@link VendorDAO#viewPendingOrders(Connection, int, int, String)}:
     * <ul>
     *   <li>{@code 0} — Displays all pending orders assigned to the vendor's stall.</li>
     *   <li>{@code 1} — Filters pending orders scheduled for pick-up on a specific date ({@code YYYY-MM-DD}).</li>
     *   <li>{@code 2} — Filters pending orders containing a specific {@code productid}.</li>
     * </ul>
     *
     * @param conn     Active JDBC database connection.
     * @param vendorId ID of the logged-in vendor.
     * @throws SQLException If a database error occurs while querying pending orders.
     */
    private static void handleFilterPendingOrders(Connection conn, int vendorId) throws SQLException {
        System.out.println("\n--- VIEW PENDING ORDERS (FILTER OPTIONS) ---");
        System.out.println("[0] Show All Pending ('In Progress') Orders");
        System.out.println("[1] Filter by Pick-Up Date (YYYY-MM-DD)");
        System.out.println("[2] Filter by Product ID");
        System.out.print("Select Filter: ");
        int filterMode = Integer.parseInt(scanner.nextLine().trim());

        String filterVal = "";
        if (filterMode == 1) {
            System.out.print("Enter Pick-Up Date (e.g., 2026-11-25): ");
            filterVal = scanner.nextLine().trim();
        } else if (filterMode == 2) {
            System.out.print("Enter Product ID (e.g., 101): ");
            filterVal = scanner.nextLine().trim();
        }

        // [R] Query pending orders joined across preorder, preorderdetail, product, stall, and customer
        vendorDAO.viewPendingOrders(conn, vendorId, filterMode, filterVal);
    }
}
