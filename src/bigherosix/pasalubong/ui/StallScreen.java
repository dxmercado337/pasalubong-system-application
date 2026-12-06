package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.OrderSummary;
import bigherosix.pasalubong.model.Stall;
import bigherosix.pasalubong.util.ConsoleUtil;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.List;

// Stall Management (UI-11)
public class StallScreen {

    private final Connection conn;
    private final int vendorId;
    private final StallDAO stallDAO = new StallDAO();
    private final OrderDAO orderDAO = new OrderDAO();

    public StallScreen(Connection conn, int vendorId) {
        this.conn = conn;
        this.vendorId = vendorId;
    }

    public void run() {
        while (true) {
            try {
                List<Stall> stalls = stallDAO.findByVendor(conn, vendorId);
                ConsoleUtil.printHeader("My Stalls  [UI-11 Stall Management]");
                printStalls(stalls);
                System.out.println("[1] Add Stall");
                System.out.println("[2] Select a Stall");
                System.out.println("[0] Back");

                String choice = ConsoleUtil.readLine("Choose: ");
                switch (choice) {
                    case "1" -> addStall();
                    case "2" -> {
                        int stallId = ConsoleUtil.readInt("Stall ID (0 = back): ", 0, Integer.MAX_VALUE);
                        if (stallId != 0) {
                            showStall(stallId);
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

    private void printStalls(List<Stall> stalls) {
        if (stalls.isEmpty()) {
            System.out.println("You have no stalls yet.");
            return;
        }
        System.out.printf("%-5s %-30s %-13s %-8s %9s %12s%n", "ID", "Stall", "Hours", "Status", "Products", "Open Orders");
        for (Stall s : stalls) {
            System.out.printf("%-5d %-30s %-13s %-8s %9d %12d%n", s.getStallId(), s.getStallName(), hours(s),
                    s.isActive() ? "[Open]" : "[Closed]", s.getProductCount(), s.getOpenOrderCount());
            System.out.println("      " + s.getStallAddress());
        }
    }

    // Shows one stall with only the actions allowed for it
    private void showStall(int stallId) throws SQLException {
        while (true) {
            Stall stall = findOwnStall(stallId);
            if (stall == null) {
                System.out.println(">> Stall " + stallId + " is not one of your stalls.");
                return;
            }
            boolean canDelete = stall.getProductCount() == 0 && stall.getOrderCount() == 0;

            ConsoleUtil.printHeader(stall.getStallName() + "  [UI-11]");
            System.out.println("Address     : " + stall.getStallAddress());
            System.out.println("Hours       : " + hours(stall));
            System.out.println("Status      : " + (stall.isActive() ? "Open" : "Closed"));
            System.out.println("Products    : " + stall.getProductCount());
            System.out.println("Open orders : " + stall.getOpenOrderCount());
            System.out.println("[1] Edit");
            System.out.println(stall.isActive() ? "[2] Close Stall" : "[2] Reopen Stall");
            if (canDelete) {
                System.out.println("[3] Delete");
            } else {
                System.out.println("[-] Delete  (disabled: Close the stall instead.)");
            }
            System.out.println("[4] View Products");
            System.out.println("[0] Back");

            String choice = ConsoleUtil.readLine("Choose: ");
            try {
                if (choice.equals("1")) {
                    editStall(stall);
                } else if (choice.equals("2")) {
                    closeOrReopen(stall);
                } else if (choice.equals("3") && canDelete) {
                    if (ConsoleUtil.confirm("Delete " + stall.getStallName() + " permanently?")) {
                        stallDAO.delete(conn, stallId, vendorId);
                        System.out.println(">> Stall deleted.");
                        return;
                    }
                } else if (choice.equals("4")) {
                    new ProductScreen(conn, vendorId).run(stallId);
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

    private void addStall() throws SQLException {
        System.out.println("-- Add Stall --");
        String name = ConsoleUtil.readRequired("Stall Name: ");
        while (stallDAO.isNameTaken(conn, name, 0)) {
            System.out.println("A stall with this name already exists.");
            name = ConsoleUtil.readRequired("Stall Name: ");
        }
        String address = ConsoleUtil.readRequired("Address: ");
        LocalTime open = ConsoleUtil.readTime("Opening time", null);
        LocalTime close = ConsoleUtil.readTime("Closing time", null);
        while (!close.isAfter(open)) {
            System.out.println("The closing time must be after the opening time.");
            close = ConsoleUtil.readTime("Closing time", null);
        }
        if (ConsoleUtil.confirm("Add this stall?")) {
            stallDAO.add(conn, vendorId, name, address, open, close);
            System.out.println(">> Stall added. It is open and ready for products.");
        }
    }

    private void editStall(Stall stall) throws SQLException {
        System.out.println("Press Enter to keep a value.");
        String name = ConsoleUtil.readText("Stall Name", stall.getStallName());
        while (stallDAO.isNameTaken(conn, name, stall.getStallId())) {
            System.out.println("A stall with this name already exists.");
            name = ConsoleUtil.readText("Stall Name", stall.getStallName());
        }
        String address = ConsoleUtil.readText("Address", stall.getStallAddress());
        LocalTime open = ConsoleUtil.readTime("Opening time", stall.getOpenTime());
        LocalTime close = ConsoleUtil.readTime("Closing time", stall.getCloseTime());
        while (!close.isAfter(open)) {
            System.out.println("The closing time must be after the opening time.");
            close = ConsoleUtil.readTime("Closing time", stall.getCloseTime());
        }

        // New hours are refused if an open order's pick-up falls outside them
        List<OrderSummary> outside = orderDAO.findOpenOrdersOutsideHours(conn, stall.getStallId(), open, close);
        if (!outside.isEmpty()) {
            System.out.println(">> These open orders have a pick-up outside the new hours:");
            for (OrderSummary o : outside) {
                System.out.println("   Order #" + o.getPreorderId() + "  pick-up " + ConsoleUtil.format(o.getPickupDateTime())
                        + "  " + o.getCustomerName());
            }
            System.out.println(">> The hours were not changed.");
            return;
        }
        if (ConsoleUtil.confirm("Save changes?")) {
            stallDAO.update(conn, stall.getStallId(), vendorId, name, address, open, close);
            System.out.println(">> Stall saved.");
        }
    }

    private void closeOrReopen(Stall stall) throws SQLException {
        if (!stall.isActive()) {
            stallDAO.reopen(conn, stall.getStallId(), vendorId);
            System.out.println(">> Stall reopened. Its active products are back in the catalog.");
            return;
        }
        if (stall.getOpenOrderCount() > 0) {
            System.out.println(">> This stall has " + stall.getOpenOrderCount()
                    + " open order(s). Complete or cancel them before closing the stall.");
            return;
        }
        if (!ConsoleUtil.confirm("Close " + stall.getStallName() + "? All its products will be hidden from the catalog.")) {
            return;
        }
        if (stallDAO.close(conn, stall.getStallId(), vendorId)) {
            System.out.println(">> Stall closed.");
        } else {
            System.out.println(">> The stall could not be closed because it has open orders.");
        }
    }

    private Stall findOwnStall(int stallId) throws SQLException {
        for (Stall s : stallDAO.findByVendor(conn, vendorId)) {
            if (s.getStallId() == stallId) {
                return s;
            }
        }
        return null;
    }

    private String hours(Stall stall) {
        return ConsoleUtil.format(stall.getOpenTime()) + " - " + ConsoleUtil.format(stall.getCloseTime());
    }
}
