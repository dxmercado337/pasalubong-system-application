package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.OrderFilter;
import bigherosix.pasalubong.model.OrderLine;
import bigherosix.pasalubong.model.OrderSummary;
import bigherosix.pasalubong.model.Stall;
import bigherosix.pasalubong.util.ConsoleUtil;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Vendor Orders (UI-13)
public class VendorOrderScreen {

    private static final String OPEN = "Open (In Progress + Ready for Pickup)";
    private static final String[] STATUS_CHOICES = {OPEN, "In Progress", "Ready for Pickup", "Completed", "Cancelled"};
    private static final String[] PAYMENT_STATUSES = {"Pending", "Paid", "Refunded"};

    private final Connection conn;
    private final int vendorId;
    private final OrderDAO orderDAO = new OrderDAO();
    private final StallDAO stallDAO = new StallDAO();
    private OrderFilter filter = openOrdersFilter();

    public VendorOrderScreen(Connection conn, int vendorId) {
        this.conn = conn;
        this.vendorId = vendorId;
    }

    // todayOnly = true when opened from the "Today's pick-ups" card
    public void run(boolean todayOnly) {
        if (todayOnly) {
            filter.setPickupFrom(LocalDate.now());
            filter.setPickupTo(LocalDate.now());
        }
        while (true) {
            try {
                List<OrderSummary> orders = orderDAO.findVendorOrders(conn, vendorId, filter);
                ConsoleUtil.printHeader("Orders  [UI-13 Vendor Orders]");
                System.out.println("Filters: " + filter.describe());
                printOrders(orders);
                System.out.println("[1] Open Order Details");
                System.out.println("[2] Filter Orders");
                System.out.println("[3] Today's Pick-ups");
                System.out.println("[4] Show Open Orders (clear filters)");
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
                    case "3" -> {
                        filter.setPickupFrom(LocalDate.now());
                        filter.setPickupTo(LocalDate.now());
                    }
                    case "4" -> filter = openOrdersFilter();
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

    // The default list: open orders only
    private OrderFilter openOrdersFilter() {
        OrderFilter f = new OrderFilter();
        f.getStatuses().add("In Progress");
        f.getStatuses().add("Ready for Pickup");
        return f;
    }

    private void printOrders(List<OrderSummary> orders) {
        if (orders.isEmpty()) {
            System.out.println("No orders found.");
            return;
        }
        System.out.printf("%-8s %-16s %-20s %-26s %12s  %-17s %s%n",
                "Order #", "Pick-up", "Customer", "Stall", "Total", "Status", "Payment");
        for (OrderSummary o : orders) {
            System.out.printf("%-8d %-16s %-20s %-26s %12s  [%-15s] %s%n", o.getPreorderId(),
                    ConsoleUtil.format(o.getPickupDateTime()), o.getCustomerName(), o.getStallName(),
                    ConsoleUtil.peso(o.getOrderTotal()), o.getOrderStatus(),
                    o.getPaymentMethod() == null ? "No payment" : o.getPaymentMethod() + " / " + o.getPaymentStatus());
        }
    }

    // Each filter is asked in turn; Enter means "any"
    private void setFilters() throws SQLException {
        OrderFilter f = new OrderFilter();
        String status = ConsoleUtil.chooseOption("Status:", STATUS_CHOICES, true);
        if (OPEN.equals(status)) {
            f = openOrdersFilter();
        } else if (status != null) {
            f.getStatuses().add(status);
        }
        LocalDate from = ConsoleUtil.readOptionalDate("Pick-up date from (yyyy-MM-dd, Enter = any): ");
        LocalDate to = from == null ? null
                : ConsoleUtil.readOptionalDate("Pick-up date to (yyyy-MM-dd, Enter = same day): ");
        f.setPickupFrom(from);
        f.setPickupTo(to == null ? from : to);

        List<Stall> stalls = stallDAO.findByVendor(conn, vendorId);
        if (!stalls.isEmpty()) {
            List<String> names = new ArrayList<>();
            for (Stall s : stalls) {
                names.add(s.getStallName());
            }
            String stallName = ConsoleUtil.chooseOption("Stall:", names.toArray(new String[0]), true);
            if (stallName != null) {
                f.setStall(stalls.get(names.indexOf(stallName)).getStallId(), stallName);
            }
        }

        String name = ConsoleUtil.readLine("Customer name (Enter = any): ");
        f.setCustomerName(name.isEmpty() ? null : name);
        f.setPaymentMethod(ConsoleUtil.chooseOption("Payment method:", ShopScreen.PAYMENT_METHODS, true));
        f.setPaymentStatus(ConsoleUtil.chooseOption("Payment status:", PAYMENT_STATUSES, true));
        filter = f;
    }

    private void showDetails(int orderId) throws SQLException {
        while (true) {
            OrderSummary o = orderDAO.findVendorOrder(conn, orderId, vendorId);
            if (o == null) {
                System.out.println(">> Order #" + orderId + " was not found in your stalls.");
                return;
            }
            ConsoleUtil.printHeader("Order #" + orderId + "  [UI-13 Order Details]");
            System.out.println("Status    : " + o.getOrderStatus()
                    + ("Cancelled".equals(o.getOrderStatus()) ? " (by " + o.getCancelledBy() + ")" : ""));
            System.out.println("Customer  : " + o.getCustomerName() + ", " + o.getCustomerContact());
            System.out.println("Stall     : " + o.getStallName());
            System.out.println("Ordered   : " + ConsoleUtil.format(o.getPreorderDateTime()));
            System.out.println("Pick-up   : " + ConsoleUtil.format(o.getPickupDateTime()));
            if ("Completed".equals(o.getOrderStatus())) {
                System.out.println("Picked up : " + ConsoleUtil.format(o.getPickedUpDateTime()));
            }
            List<OrderLine> lines = orderDAO.findLines(conn, orderId);
            System.out.println("Items:");
            for (OrderLine line : lines) {
                System.out.printf("  %-40s %3d x %12s = %12s%n", line.getProductName(), line.getQuantity(),
                        ConsoleUtil.peso(line.getUnitPriceAtOrder()), ConsoleUtil.peso(line.getSubtotal()));
            }
            System.out.println("Total     : " + ConsoleUtil.peso(o.getOrderTotal()));
            System.out.println("Payment   : " + (o.getPaymentMethod() == null ? "none (cancelled before payment)"
                    : o.getPaymentMethod() + ", " + o.getPaymentStatus()
                    + (o.getReferenceNo() == null ? "" : ", ref. " + o.getReferenceNo())
                    + (o.getPaidDateTime() == null ? "" : ", paid " + ConsoleUtil.format(o.getPaidDateTime()))));

            // Actions only for open orders; Completed and Cancelled orders are read-only
            if ("In Progress".equals(o.getOrderStatus())) {
                System.out.println("[1] Mark Ready for Pickup");
            }
            if (o.isOpen()) {
                System.out.println("[2] Complete Pick-up");
                System.out.println("[3] Cancel Order");
            }
            System.out.println("[0] Back");

            String choice = ConsoleUtil.readLine("Choose: ");
            try {
                if (choice.equals("1") && "In Progress".equals(o.getOrderStatus())) {
                    markReady(orderId);
                } else if (choice.equals("2") && o.isOpen()) {
                    completePickup(o);
                } else if (choice.equals("3") && o.isOpen()) {
                    cancel(o);
                } else if (choice.equals("0")) {
                    return;
                } else {
                    System.out.println("Invalid option.");
                }
            } catch (SQLException e) {
                // e.g. sp_complete_pickup refuses an online order that is not paid yet
                ConsoleUtil.showError(e);
            }
        }
    }

    private void markReady(int orderId) throws SQLException {
        if (orderDAO.markReady(conn, orderId, vendorId)) {
            System.out.println(">> Order #" + orderId + " is Ready for Pickup.");
        } else {
            System.out.println(">> Only In Progress orders can be marked ready.");
        }
    }

    private void completePickup(OrderSummary o) throws SQLException {
        if (o.isCash()) {
            System.out.println("Amount to collect: " + ConsoleUtil.peso(o.getOrderTotal()));
            if (!ConsoleUtil.confirm("Cash received and order handed over?")) {
                return;
            }
        } else if (!ConsoleUtil.confirm("Order handed over to the customer?")) {
            return;
        }
        orderDAO.completePickup(conn, o.getPreorderId(), vendorId);
        System.out.println(">> Order #" + o.getPreorderId() + " is Completed."
                + (o.isCash() ? " The cash payment is recorded as Paid." : ""));
    }

    // For an order the vendor cannot fill, or whose customer did not show up
    private void cancel(OrderSummary o) throws SQLException {
        if (!ConsoleUtil.confirm("Cancel order #" + o.getPreorderId() + "?")) {
            return;
        }
        orderDAO.cancelOrder(conn, o.getPreorderId(), "Vendor", vendorId);
        if ("Paid".equals(o.getPaymentStatus())) {
            System.out.println(">> Order cancelled. The payment of " + ConsoleUtil.peso(o.getOrderTotal())
                    + " is marked Refunded.");
        } else {
            System.out.println(">> Order cancelled.");
        }
    }
}
