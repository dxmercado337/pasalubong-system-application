package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.dao.ProductDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.OrderFilter;
import bigherosix.pasalubong.model.OrderLine;
import bigherosix.pasalubong.model.OrderSummary;
import bigherosix.pasalubong.model.Product;
import bigherosix.pasalubong.model.Stall;
import bigherosix.pasalubong.util.ConsoleUtil;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// Order History & Details (UI-06), Manage Order (UI-07) and Pay for Order (UI-08)
public class CustomerOrderScreen {

    private static final String[] STATUSES = {"In Progress", "Ready for Pickup", "Completed", "Cancelled"};
    private static final String[] PAYMENT_STATUSES = {"Pending", "Paid", "Refunded"};
    private static final int MAX_QUANTITY = 99;

    private final Connection conn;
    private final int customerId;
    private final OrderDAO orderDAO = new OrderDAO();
    private final StallDAO stallDAO = new StallDAO();
    private final ProductDAO productDAO = new ProductDAO();
    private OrderFilter filter = new OrderFilter();

    public CustomerOrderScreen(Connection conn, int customerId) {
        this.conn = conn;
        this.customerId = customerId;
    }

    // ---------- UI-06: Order History ----------

    public void showHistory() {
        while (true) {
            try {
                List<OrderSummary> orders = orderDAO.findCustomerOrders(conn, customerId, filter);
                ConsoleUtil.printHeader("My Orders  [UI-06 Order History]");
                System.out.println("Filters: " + filter.describe());
                printOrders(orders);
                System.out.println("[1] Open Order Details");
                System.out.println("[2] Filter Orders");
                System.out.println("[3] Clear Filters");
                System.out.println("[0] Back");

                String choice = ConsoleUtil.readLine("Choose: ");
                switch (choice) {
                    case "1" -> {
                        int orderId = ConsoleUtil.readInt("Order number (0 = back): ", 0, Integer.MAX_VALUE);
                        if (orderId != 0) {
                            showDetails(orderId);
                        }
                    }
                    case "2" -> setFilters();
                    case "3" -> filter = new OrderFilter();
                    case "0" -> {
                        return;
                    }
                    default -> System.out.println("Invalid option.");
                }
            } catch (SQLException e) {
                ConsoleUtil.showError(e);
            }
        }
    }

    private void printOrders(List<OrderSummary> orders) {
        if (orders.isEmpty()) {
            System.out.println("No orders found.");
            return;
        }
        System.out.printf("%-8s %-16s %-28s %12s  %-17s %s%n", "Order #", "Pick-up", "Stall", "Total", "Status", "Payment");
        for (OrderSummary o : orders) {
            System.out.printf("%-8d %-16s %-28s %12s  [%-15s] [%s]%n", o.getPreorderId(),
                    ConsoleUtil.format(o.getPickupDateTime()), o.getStallName(), ConsoleUtil.peso(o.getOrderTotal()),
                    o.getOrderStatus(), o.getPaymentStatus() == null ? "No payment" : o.getPaymentStatus());
        }
    }

    // Each filter is asked in turn; Enter means "any"
    private void setFilters() throws SQLException {
        OrderFilter f = new OrderFilter();
        String status = ConsoleUtil.chooseOption("Status:", STATUSES, true);
        if (status != null) {
            f.getStatuses().add(status);
        }
        f.setOrderFrom(ConsoleUtil.readOptionalDate("Order date from (yyyy-MM-dd, Enter = any): "));
        f.setOrderTo(ConsoleUtil.readOptionalDate("Order date to (yyyy-MM-dd, Enter = any): "));
        f.setPickupFrom(ConsoleUtil.readOptionalDate("Pick-up date from (yyyy-MM-dd, Enter = any): "));
        f.setPickupTo(ConsoleUtil.readOptionalDate("Pick-up date to (yyyy-MM-dd, Enter = any): "));

        // Stall choices: the stalls that appear in this customer's orders
        List<OrderSummary> all = orderDAO.findCustomerOrders(conn, customerId, new OrderFilter());
        List<String> stallNames = new ArrayList<>();
        List<Integer> stallIds = new ArrayList<>();
        for (OrderSummary o : all) {
            if (!stallIds.contains(o.getStallId())) {
                stallIds.add(o.getStallId());
                stallNames.add(o.getStallName());
            }
        }
        if (!stallNames.isEmpty()) {
            String stall = ConsoleUtil.chooseOption("Stall:", stallNames.toArray(new String[0]), true);
            if (stall != null) {
                f.setStall(stallIds.get(stallNames.indexOf(stall)), stall);
            }
        }
        f.setPaymentStatus(ConsoleUtil.chooseOption("Payment status:", PAYMENT_STATUSES, true));
        filter = f;
    }

    // ---------- UI-06: Order Details ----------

    public void showDetails(int orderId) throws SQLException {
        while (true) {
            OrderSummary o = orderDAO.findCustomerOrder(conn, orderId, customerId);
            if (o == null) {
                System.out.println(">> Order #" + orderId + " was not found in your orders.");
                return;
            }
            Stall stall = stallDAO.findById(conn, o.getStallId());
            ConsoleUtil.printHeader("Order #" + o.getPreorderId() + "  [UI-06 Order Details]");
            System.out.println("Status    : " + o.getOrderStatus());
            System.out.println("Ordered   : " + ConsoleUtil.format(o.getPreorderDateTime()));
            System.out.println("Pick-up   : " + ConsoleUtil.format(o.getPickupDateTime()));
            System.out.println("Stall     : " + stall.getStallName() + " (open " + ConsoleUtil.format(stall.getOpenTime())
                    + " - " + ConsoleUtil.format(stall.getCloseTime()) + ")");
            System.out.println("            " + stall.getStallAddress());
            printLines(orderDAO.findLines(conn, orderId));
            System.out.println("Total     : " + ConsoleUtil.peso(o.getOrderTotal()));
            printPayment(o);
            if ("Completed".equals(o.getOrderStatus())) {
                System.out.println("Picked up : " + ConsoleUtil.format(o.getPickedUpDateTime()));
            }
            if ("Cancelled".equals(o.getOrderStatus())) {
                System.out.println("Cancelled by " + o.getCancelledBy() + ". "
                        + ("Refunded".equals(o.getPaymentStatus())
                        ? "The payment of " + ConsoleUtil.peso(o.getOrderTotal()) + " was refunded."
                        : "No payment was made, so there was nothing to refund."));
            }

            // Only the actions allowed for this order's state are shown
            if (o.canBeChanged()) {
                System.out.println("[1] Manage Order");
            } else if ("In Progress".equals(o.getOrderStatus())) {
                System.out.println("(Manage Order is closed: changes end 2 hours before pick-up.)");
            } else if ("Ready for Pickup".equals(o.getOrderStatus())) {
                System.out.println("Your order is ready. To change it, contact the stall: " + stall.getVendorContact());
            }
            if (o.canPayOnline()) {
                System.out.println("[2] Pay Now");
            }
            System.out.println("[0] Back");

            String choice = ConsoleUtil.readLine("Choose: ");
            try {
                if (choice.equals("1") && o.canBeChanged()) {
                    manageOrder(orderId);
                } else if (choice.equals("2") && o.canPayOnline()) {
                    pay(orderId);
                } else if (choice.equals("0")) {
                    return;
                } else {
                    System.out.println("Invalid option.");
                }
            } catch (SQLException e) {
                ConsoleUtil.showError(e);
            }
        }
    }

    private void printLines(List<OrderLine> lines) {
        System.out.println("Items:");
        for (int i = 0; i < lines.size(); i++) {
            OrderLine line = lines.get(i);
            System.out.printf("  [%d] %-40s %3d x %12s = %12s%n", i + 1, line.getProductName(), line.getQuantity(),
                    ConsoleUtil.peso(line.getUnitPriceAtOrder()), ConsoleUtil.peso(line.getSubtotal()));
        }
    }

    private void printPayment(OrderSummary o) {
        if (o.getPaymentMethod() == null) {
            System.out.println("Payment   : none (the order was cancelled before payment)");
            return;
        }
        System.out.println("Payment   : " + o.getPaymentMethod() + ", " + o.getPaymentStatus()
                + (o.getReferenceNo() == null ? "" : ", ref. " + o.getReferenceNo())
                + (o.getPaidDateTime() == null ? "" : ", paid " + ConsoleUtil.format(o.getPaidDateTime())));
    }

    // ---------- UI-07: Manage Order ----------

    private void manageOrder(int orderId) throws SQLException {
        while (true) {
            OrderSummary o = orderDAO.findCustomerOrder(conn, orderId, customerId);
            if (o == null || !o.canBeChanged()) {
                System.out.println(">> This order can no longer be changed.");
                return;
            }
            List<OrderLine> lines = orderDAO.findLines(conn, orderId);
            boolean itemsLocked = !o.isPaymentPending();

            ConsoleUtil.printHeader("Manage Order #" + orderId + "  [UI-07]");
            printLines(lines);
            System.out.println("Total     : " + ConsoleUtil.peso(orderDAO.getOrderTotal(conn, orderId)));
            System.out.println("Pick-up   : " + ConsoleUtil.format(o.getPickupDateTime()) + " at " + o.getStallName());
            System.out.println("Payment   : " + o.getPaymentMethod() + ", " + o.getPaymentStatus());
            if (itemsLocked) {
                System.out.println("(Items and payment method are locked because the order is paid.)");
            } else {
                System.out.println("[1] + Quantity");
                System.out.println("[2] - Quantity");
                if (lines.size() > 1) {
                    System.out.println("[3] Remove Item");
                } else {
                    System.out.println("[-] Remove Item  (disabled: Cancel the order instead.)");
                }
                System.out.println("[4] Add Item");
                System.out.println("[5] Change Payment Method");
            }
            System.out.println("[6] Reschedule Pick-up");
            System.out.println("[7] Cancel Order");
            System.out.println("[0] Back");

            String choice = ConsoleUtil.readLine("Choose: ");
            boolean itemAction = choice.equals("1") || choice.equals("2") || choice.equals("3")
                    || choice.equals("4") || choice.equals("5");
            if (itemAction && itemsLocked) {
                System.out.println("Invalid option.");
                continue;
            }
            try {
                switch (choice) {
                    case "1" -> changeQuantity(orderId, lines, 1);
                    case "2" -> changeQuantity(orderId, lines, -1);
                    case "3" -> removeItem(orderId, lines);
                    case "4" -> addItem(orderId, o.getStallId(), lines);
                    case "5" -> changePaymentMethod(o);
                    case "6" -> reschedule(o);
                    case "7" -> {
                        if (cancel(o)) {
                            return;
                        }
                    }
                    case "0" -> {
                        return;
                    }
                    default -> System.out.println("Invalid option.");
                }
            } catch (SQLException e) {
                ConsoleUtil.showError(e);
            }
        }
    }

    private void changeQuantity(int orderId, List<OrderLine> lines, int change) throws SQLException {
        OrderLine line = lines.get(ConsoleUtil.readInt("Item number: ", 1, lines.size()) - 1);
        int newQuantity = line.getQuantity() + change;
        if (newQuantity < 1) {
            System.out.println(">> The quantity is already 1." + (lines.size() > 1
                    ? " Use Remove Item instead." : " Cancel the order instead."));
            return;
        }
        if (newQuantity > MAX_QUANTITY) {
            System.out.println(">> You can order at most " + MAX_QUANTITY + " of one item.");
            return;
        }
        if (!orderDAO.canEditItems(conn, orderId, customerId)) {
            System.out.println(">> This order's items can no longer be changed.");
            return;
        }
        orderDAO.updateQuantity(conn, orderId, line.getProductId(), newQuantity);
        System.out.println(">> " + line.getProductName() + " quantity is now " + newQuantity + ".");
    }

    // The last item cannot be removed; the order is cancelled instead
    private void removeItem(int orderId, List<OrderLine> lines) throws SQLException {
        if (lines.size() < 2) {
            System.out.println(">> This is the last item. Cancel the order instead.");
            return;
        }
        OrderLine line = lines.get(ConsoleUtil.readInt("Item number: ", 1, lines.size()) - 1);
        if (!ConsoleUtil.confirm("Remove " + line.getProductName() + " from the order?")) {
            return;
        }
        if (!orderDAO.canEditItems(conn, orderId, customerId)) {
            System.out.println(">> This order's items can no longer be changed.");
            return;
        }
        orderDAO.removeLine(conn, orderId, line.getProductId());
        System.out.println(">> Removed " + line.getProductName() + ".");
    }

    // Only products from the order's stall are offered; an item already in the order is raised instead
    private void addItem(int orderId, int stallId, List<OrderLine> lines) throws SQLException {
        List<Product> products = productDAO.findCatalog(conn, null, null, stallId, null, null);
        if (products.isEmpty()) {
            System.out.println(">> This stall has no products to add right now.");
            return;
        }
        System.out.printf("%-5s %-40s %12s%n", "ID", "Product", "Price");
        for (Product p : products) {
            System.out.printf("%-5d %-40s %12s%n", p.getProductId(), p.getProductName(), ConsoleUtil.peso(p.getUnitPrice()));
        }
        int productId = ConsoleUtil.readInt("Product ID (0 = back): ", 0, Integer.MAX_VALUE);
        if (productId == 0) {
            return;
        }
        Product product = null;
        for (Product p : products) {
            if (p.getProductId() == productId) {
                product = p;
            }
        }
        if (product == null) {
            System.out.println(">> That product is not in the list above.");
            return;
        }
        int quantity = ConsoleUtil.readInt("Quantity (1-" + MAX_QUANTITY + "): ", 1, MAX_QUANTITY);
        if (!orderDAO.canEditItems(conn, orderId, customerId)) {
            System.out.println(">> This order's items can no longer be changed.");
            return;
        }

        OrderLine existing = null;
        for (OrderLine line : lines) {
            if (line.getProductId() == productId) {
                existing = line;
            }
        }
        if (existing == null) {
            orderDAO.addLine(conn, orderId, productId, product.getUnitPrice(), quantity);
            System.out.println(">> Added " + quantity + " x " + product.getProductName() + ".");
        } else if (existing.getQuantity() + quantity > MAX_QUANTITY) {
            System.out.println(">> You can order at most " + MAX_QUANTITY + " of one item.");
        } else {
            orderDAO.updateQuantity(conn, orderId, productId, existing.getQuantity() + quantity);
            System.out.println(">> " + product.getProductName() + " is already in the order; quantity is now "
                    + (existing.getQuantity() + quantity) + ".");
        }
    }

    private void changePaymentMethod(OrderSummary o) throws SQLException {
        List<String> others = new ArrayList<>();
        for (String method : ShopScreen.PAYMENT_METHODS) {
            if (!method.equals(o.getPaymentMethod())) {
                others.add(method);
            }
        }
        String method = ConsoleUtil.chooseOption("New payment method:", others.toArray(new String[0]), false);
        if (!orderDAO.canEditItems(conn, o.getPreorderId(), customerId)) {
            System.out.println(">> The payment method can no longer be changed.");
            return;
        }
        orderDAO.changePaymentMethod(conn, o.getPreorderId(), method);
        System.out.println(">> Payment method changed to " + method + ".");
        if (!method.equals("Cash-in-Hand") && ConsoleUtil.confirm("Pay now?")) {
            pay(o.getPreorderId());
        }
    }

    private void reschedule(OrderSummary o) throws SQLException {
        Stall stall = stallDAO.findById(conn, o.getStallId());
        LocalDate date = ConsoleUtil.readDate("New pick-up date (yyyy-MM-dd): ");
        LocalTime time = ConsoleUtil.readTimeBetween("New pick-up time", stall.getOpenTime(), stall.getCloseTime());
        LocalDateTime pickup = LocalDateTime.of(date, time);
        // Checked from the current time, so the new pick-up is always at least 2 hours ahead (BR-07)
        if (!orderDAO.isValidPickup(conn, o.getStallId(), pickup)) {
            System.out.println(">> That pick-up time is not allowed. Choose a time at least 2 hours from now,");
            System.out.println("   no more than 30 days ahead, and inside the stall's opening hours.");
            return;
        }
        if (!orderDAO.canReschedule(conn, o.getPreorderId(), customerId)) {
            System.out.println(">> This order can no longer be rescheduled.");
            return;
        }
        orderDAO.reschedule(conn, o.getPreorderId(), customerId, pickup);
        System.out.println(">> Pick-up moved to " + ConsoleUtil.format(pickup) + ".");
    }

    // Returns true when the order was cancelled
    private boolean cancel(OrderSummary o) throws SQLException {
        if (!ConsoleUtil.confirm("Cancel order #" + o.getPreorderId() + "?")) {
            return false;
        }
        orderDAO.cancelOrder(conn, o.getPreorderId(), "Customer", customerId);
        if ("Paid".equals(o.getPaymentStatus())) {
            System.out.println(">> Order cancelled. Your payment of " + ConsoleUtil.peso(o.getOrderTotal())
                    + " is marked Refunded.");
        } else {
            System.out.println(">> Order cancelled.");
        }
        return true;
    }

    // ---------- UI-08: Pay for Order ----------

    public void pay(int orderId) throws SQLException {
        while (true) {
            OrderSummary o = orderDAO.findCustomerOrder(conn, orderId, customerId);
            if (o == null) {
                System.out.println(">> Order #" + orderId + " was not found in your orders.");
                return;
            }
            ConsoleUtil.printHeader("Pay for Order #" + orderId + "  [UI-08]");
            printLines(orderDAO.findLines(conn, orderId));
            System.out.println("Amount due : " + ConsoleUtil.peso(o.getOrderTotal()));
            System.out.println("Method     : " + o.getPaymentMethod());
            System.out.println("(Simulated online payment: no card numbers are entered or stored.)");
            System.out.println("[1] Confirm Payment");
            System.out.println("[0] Back");

            String choice = ConsoleUtil.readLine("Choose: ");
            if (choice.equals("0")) {
                return;
            }
            if (!choice.equals("1")) {
                System.out.println("Invalid option.");
                continue;
            }
            try {
                // sp_pay_order refuses if the order is not open, already paid, cash, or past pick-up
                orderDAO.payOrder(conn, orderId, customerId, makeReferenceNo(o.getPaymentMethod()));
            } catch (SQLException e) {
                ConsoleUtil.showError(e);
                continue;
            }
            OrderSummary paid = orderDAO.findCustomerOrder(conn, orderId, customerId);
            System.out.println(">> Payment received. Receipt:");
            System.out.println("   Order #      : " + orderId);
            System.out.println("   Amount paid  : " + ConsoleUtil.peso(paid.getOrderTotal()));
            System.out.println("   Method       : " + paid.getPaymentMethod());
            System.out.println("   Reference No : " + paid.getReferenceNo());
            System.out.println("   Paid on      : " + ConsoleUtil.format(paid.getPaidDateTime()));
            return;
        }
    }

    // QR-YYMMDD-###### for QRPH, CC-YYMMDD-#### for cards
    private String makeReferenceNo(String method) {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        Random random = new Random();
        if (method.equals("QRPH")) {
            return "QR-" + date + "-" + String.format("%06d", random.nextInt(1_000_000));
        }
        return "CC-" + date + "-" + String.format("%04d", random.nextInt(10_000));
    }
}
