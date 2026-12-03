package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.config.DBConnection;
import bigherosix.pasalubong.dao.CustomerDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Product;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Console-based User Interface (Presentation Layer) for Customers in the PA-Salubong system.
 * <p>
 * Allows tourists visiting the BLISTT region to:
 * <ul>
 *   <li>Browse active pasalubong products along with vendor and stall pick-up details.</li>
 *   <li>Place advance pre-orders subject to pick-up time window rules (excluding payment processing).</li>
 *   <li>View existing pre-orders, update item quantities, reschedule pick-up times, or cancel active orders.</li>
 * </ul>
 * Connects to the shared {@code pasalubong} MySQL database via {@link CustomerDAO}.
 *
 * @author Kaile Chemf Corpuz
 * @author Lance Derick Hsia
 * @author Kim Jerald Mendoza
 * @author Dylan Xchyler Mercado
 * @author Mharc Khevin Nones
 * @author Ahron John Sahagun
 */
public class CustomerApp {

    /** Shared console input reader for capturing customer menu choices and form inputs. */
    private static final Scanner scanner = new Scanner(System.in);

    /** Data Access Object responsible for executing parameterized JDBC queries for customer operations. */
    private static final CustomerDAO customerDAO = new CustomerDAO();

    /** Standard date-time pattern ({@code yyyy-MM-dd HH:mm}) used for parsing and displaying pick-up schedules. */
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * Entry point for the Customer Console Application.
     * <p>
     * Establishes a JDBC connection using {@link DBConnection#getConnection()}, authenticates the
     * customer by ID, initializes an in-memory shopping cart, and runs the main interactive menu loop.
     * Any business rule violations thrown by the DAO or validator are caught and displayed cleanly.
     *
     * @param args Command-line arguments (not used).
     */
    public static void main(String[] args) {
        try (Connection conn = DBConnection.getConnection()) {
            System.out.println("+===========================================================================+");
            System.out.println("|                PA-SALUBONG CUSTOMER CONSOLE APPLICATION                   |");
            System.out.println("+===========================================================================+");
            System.out.print("Enter Customer ID to Login (e.g., 11xxx): ");
            int customerId = Integer.parseInt(scanner.nextLine().trim());

            // [R] Verify customer existence and fetch display name
            String customerName = customerDAO.getCustomerName(conn, customerId);
            if (customerName == null) {
                System.out.println(">> Customer ID not found.");
                return;
            }

            System.out.println(">> Welcome, " + customerName + "!");
            List<CartItem> cart = new ArrayList<>();

            while (true) {
                System.out.println("\n--- CUSTOMER MENU (" + customerName + ") ---");
                System.out.println("[1] Browse Pasalubong & Vendor Info / Add to Cart");
                System.out.println("[2] Submit Pre-Order (" + cart.size() + " item(s) in cart)");
                System.out.println("[3] View My Pre-Orders");
                System.out.println("[4] Modify Pre-Order (Update Quantity or Reschedule Pick-Up)");
                System.out.println("[5] Cancel Pre-Order");
                System.out.println("[0] Exit Customer Application");
                System.out.print("Select Option: ");
                String choice = scanner.nextLine().trim();

                try {
                    switch (choice) {
                        case "1":
                            handleBrowseAndAdd(conn, cart);
                            break;
                        case "2":
                            handleCheckout(conn, customerId, cart);
                            break;
                        case "3":
                            customerDAO.displayCustomerOrders(conn, customerId);
                            break;
                        case "4":
                            handleModifyOrder(conn, customerId);
                            break;
                        case "5":
                            handleCancelOrder(conn, customerId);
                            break;
                        case "0":
                            System.out.println("Closing Customer Application.");
                            return;
                        default:
                            System.out.println("Invalid option.");
                    }
                } catch (IllegalArgumentException | IllegalStateException e) {
                    // Catches business rule violations (e.g., invalid pick-up window or past 2-hour cutoff)
                    System.out.println(">> RULE VALIDATION ERROR: " + e.getMessage());
                }
            }
        } catch (Exception e) {
            System.err.println("Application Error: " + e.getMessage());
        }
    }

    /**
     * Displays active pasalubong offerings from verified vendors and lets the customer add items to their cart.
     * <p>
     * Supports optional filtering by category ID ({@code 1} = Prepared Foods, {@code 2} = Arts and Crafts,
     * {@code 3} = Packaged Goods). For every product listed, full vendor contact details, stall name,
     * operating hours, and pick-up address are printed so the customer knows where and when to claim items.
     *
     * @param conn Active JDBC database connection.
     * @param cart Temporary list of {@link CartItem} objects representing the customer's current session cart.
     * @throws SQLException If a database access error occurs while querying products.
     */
    private static void handleBrowseAndAdd(Connection conn, List<CartItem> cart) throws SQLException {
        System.out.println("\nFilter by Category: [0] All  [1] Prepared Foods  [2] Arts and Crafts  [3] Packaged Goods");
        System.out.print("Category Choice: ");
        int catFilter = Integer.parseInt(scanner.nextLine().trim());

        // [R] Fetch active products joined with category, stall, and verified vendor details
        List<Product> products = customerDAO.getAvailableProducts(conn, catFilter);
        System.out.println("---------------------------------------------------------------------------------------------");
        for (Product p : products) {
            System.out.printf("[%d] %-32s | P%-7.2f | %s%n",
                    p.getProductId(), p.getProductName(), p.getUnitPrice(), p.getCategoryName());
            System.out.printf("     Vendor: %s (%s) | Stall: %s | Hours: %s%n",
                    p.getVendorName(), p.getVendorContact(), p.getStallName(), p.getOperatingHours());
            System.out.printf("     Pick-Up Address: %s%n", p.getStallAddress());
            System.out.println();
        }
        System.out.println("---------------------------------------------------------------------------------------------");

        System.out.print("Enter Product ID to add to cart (or 0 to return): ");
        int prodId = Integer.parseInt(scanner.nextLine().trim());
        if (prodId == 0) return;

        Product selected = customerDAO.getAvailableProductById(conn, prodId);
        if (selected == null) {
            System.out.println(">> Invalid or unavailable Product ID.");
            return;
        }

        System.out.print("Enter Quantity: ");
        int qty = Integer.parseInt(scanner.nextLine().trim());
        if (qty <= 0) {
            System.out.println(">> Quantity must be at least 1.");
            return;
        }

        cart.add(new CartItem(selected, qty));
        System.out.println(">> Added " + qty + "x " + selected.getProductName() + " to pre-order cart.");
    }

    /**
     * Converts the customer's temporary shopping cart into a persisted database pre-order.
     * <p>
     * Prompts for a desired pick-up date/time and delegates creation to
     * {@link CustomerDAO#createPreOrderFromCart(Connection, int, LocalDateTime, List)}, which:
     * <ol>
     *   <li>Validates that the pick-up window is between 2 hours and 30 days from order creation.</li>
     *   <li>Inserts a new {@code preorder} header with {@code orderstatus = 'In Progress'} and {@code NULL} payment fields.</li>
     *   <li>Batch-inserts all cart items into {@code preorderdetail} within a single atomic transaction.</li>
     * </ol>
     *
     * @param conn       Active JDBC database connection.
     * @param customerId ID of the logged-in customer placing the order.
     * @param cart       List of {@link CartItem} entries to commit; cleared upon successful checkout.
     * @throws SQLException             If a database transaction error occurs.
     * @throws IllegalArgumentException If the entered pick-up time violates the allowed pick-up window.
     */
    private static void handleCheckout(Connection conn, int customerId, List<CartItem> cart) throws SQLException {
        if (cart.isEmpty()) {
            System.out.println(">> Your pre-order cart is empty.");
            return;
        }

        System.out.println("\n--- PRE-ORDER SUMMARY (NO PAYMENT REQUIRED YET) ---");
        double total = 0;
        for (CartItem item : cart) {
            total += item.getSubtotal();
            System.out.printf(" - %s x%d @ P%.2f = P%.2f (Pick-up at: %s)%n",
                    item.getProduct().getProductName(), item.getQuantity(),
                    item.getProduct().getUnitPrice(), item.getSubtotal(),
                    item.getProduct().getStallName());
        }
        System.out.printf("Estimated Order Total: P%.2f%n", total);
        System.out.println("Rule: Pick-up time must be at least 2 hours from now and within 30 days.");
        System.out.print("Enter Desired Pick-Up Date & Time (yyyy-MM-dd HH:mm, e.g., 2026-11-25 14:00): ");
        LocalDateTime pickupTime = LocalDateTime.parse(scanner.nextLine().trim(), FORMATTER);

        // [C] Atomically insert preorder and preorderdetail rows
        int orderId = customerDAO.createPreOrderFromCart(conn, customerId, pickupTime, cart);
        cart.clear();
        System.out.println(">> Pre-Order placed successfully! Order ID: " + orderId + " (Status: In Progress)");
    }

    /**
     * Allows the customer to modify an active ({@code 'In Progress'}) pre-order's item quantity or pick-up schedule.
     * <p>
     * Displays only {@code 'In Progress'} pre-orders via {@link CustomerDAO#displayInProgressOrders(Connection, int)}
     * so past {@code 'Completed'} or {@code 'Cancelled'} orders cannot be viewed or altered. Modifications
     * are also subject to the 2-hour pre-pickup cutoff rule.
     *
     * @param conn       Active JDBC database connection.
     * @param customerId ID of the logged-in customer.
     * @throws SQLException          If a database error occurs during update.
     * @throws IllegalStateException If the order is no longer {@code 'In Progress'} or is within the 2-hour cutoff.
     */
    private static void handleModifyOrder(Connection conn, int customerId) throws SQLException {
        // [R] Only display 'In Progress' orders; exit early if none are eligible for modification
        if (!customerDAO.displayInProgressOrders(conn, customerId)) {
            return;
        }

        System.out.println("\n--- MODIFY PRE-ORDER (Allowed >2 hrs before pick-up) ---");
        System.out.println("[1] Update Item Quantity");
        System.out.println("[2] Reschedule Pick-Up Date & Time");
        System.out.println("[0] Back");
        System.out.print("Select Action: ");
        String action = scanner.nextLine().trim();

        if ("1".equals(action)) {
            System.out.print("Enter Pre-Order ID : ");
            int orderId = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Enter Product ID   : ");
            int prodId = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Enter New Quantity : ");
            int newQty = Integer.parseInt(scanner.nextLine().trim());

            // [U] Update quantity in preorderdetail (restricted to 'In Progress' orders)
            if (customerDAO.updateOrderItemQuantity(conn, customerId, orderId, prodId, newQty)) {
                System.out.println(">> Item quantity updated!");
            } else {
                System.out.println(">> Unable to update: Product ID not found in an active 'In Progress' order.");
            }
        } else if ("2".equals(action)) {
            System.out.print("Enter Pre-Order ID: ");
            int orderId = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Enter New Pick-Up Date & Time (yyyy-MM-dd HH:mm): ");
            LocalDateTime newPickup = LocalDateTime.parse(scanner.nextLine().trim(), FORMATTER);

            // [U] Update pickupdatetime in preorder (restricted to 'In Progress' orders)
            if (customerDAO.reschedulePickupTime(conn, customerId, orderId, newPickup)) {
                System.out.println(">> Pick-up schedule updated!");
            } else {
                System.out.println(">> Unable to reschedule: Order ID is invalid or no longer 'In Progress'.");
            }
        }
    }

    /**
     * Cancels an active ('In Progress') pre-order by updating its {@code orderstatus} to {@code 'Cancelled'}.
     * <p>
     * Displays only {@code 'In Progress'} pre-orders so completed or previously cancelled orders
     * are excluded from selection, and enforces the 2-hour pre-pickup cutoff rule.
     *
     * @param conn       Active JDBC database connection.
     * @param customerId ID of the logged-in customer.
     * @throws SQLException          If a database error occurs during cancellation.
     * @throws IllegalStateException If the order is within 2 hours of its scheduled pick-up time.
     */
    private static void handleCancelOrder(Connection conn, int customerId) throws SQLException {
        // [R] Only display 'In Progress' orders; exit early if none are eligible
        if (!customerDAO.displayInProgressOrders(conn, customerId)) {
            return;
        }

        System.out.print("\nEnter Pre-Order ID to Cancel (or 0 to return): ");
        int orderId = Integer.parseInt(scanner.nextLine().trim());
        if (orderId == 0) return;

        // [U] Soft-cancel active order in preorder table
        if (customerDAO.cancelPreOrder(conn, customerId, orderId)) {
            System.out.println(">> Pre-Order " + orderId + " has been cancelled.");
        } else {
            System.out.println(">> Unable to cancel: Order ID is invalid or no longer 'In Progress'.");
        }
    }
}
