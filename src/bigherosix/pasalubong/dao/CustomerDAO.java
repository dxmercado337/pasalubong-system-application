package bigherosix.pasalubong.dao;

import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Product;
import bigherosix.pasalubong.util.OrderRuleValidator;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CustomerDAO {

    public String getCustomerName(Connection conn, int customerId) throws SQLException {
        String sql = "SELECT name FROM customer WHERE customerid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getString("name");
            }
        }
        return null;
    }

    // Retrieves active products along with full Vendor & Stall information
    public List<Product> getAvailableProducts(Connection conn, int categoryFilter) throws SQLException {
        List<Product> list = new ArrayList<>();
        String sql = "SELECT p.productid, p.productname, p.unitprice, p.isactive, " +
                "c.categoryid, c.categoryname, s.stallid, s.stallname, s.stalladdress, s.operatinghours, " +
                "v.vendorid, v.ownername, v.contactno " +
                "FROM product p " +
                "INNER JOIN category c ON p.categoryid = c.categoryid " +
                "INNER JOIN stall s    ON p.stallid = s.stallid " +
                "INNER JOIN vendor v   ON s.vendorid = v.vendorid " +
                "WHERE p.isactive = 1 AND v.accountstatus = 'Verified' " +
                (categoryFilter > 0 ? "AND p.categoryid = ? " : "") +
                "ORDER BY p.productid";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (categoryFilter > 0) ps.setInt(1, categoryFilter);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Product(
                            rs.getInt("productid"),
                            rs.getString("productname"),
                            rs.getDouble("unitprice"),
                            rs.getInt("isactive") == 1,
                            rs.getInt("categoryid"),
                            rs.getString("categoryname"),
                            rs.getInt("stallid"),
                            rs.getString("stallname"),
                            rs.getString("stalladdress"),
                            rs.getString("operatinghours"),
                            rs.getInt("vendorid"),
                            rs.getString("ownername"),
                            rs.getString("contactno")
                    ));
                }
            }
        }
        return list;
    }

    public Product getAvailableProductById(Connection conn, int productId) throws SQLException {
        for (Product p : getAvailableProducts(conn, 0)) {
            if (p.getProductId() == productId) return p;
        }
        return null;
    }

    // Creates pre-order WITHOUT payment fields (paymentmethod & paymentdate set to NULL)
    public int createPreOrderFromCart(Connection conn, int customerId, LocalDateTime pickupTime,
                                      List<CartItem> cart) throws SQLException {
        LocalDateTime now = LocalDateTime.now();
        if (!OrderRuleValidator.isValidPickupWindow(now, pickupTime)) {
            throw new IllegalArgumentException("Pick-up schedule must be at least 2 hours from now and within 30 days.");
        }

        conn.setAutoCommit(false);
        try {
            int orderId;
            String orderSql = "INSERT INTO preorder (preorderdatetime, pickupdatetime, orderstatus, paymentmethod, paymentdate, customerid) " +
                    "VALUES (?, ?, 'In Progress', NULL, NULL, ?)";
            try (PreparedStatement ps = conn.prepareStatement(orderSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setTimestamp(1, Timestamp.valueOf(now));
                ps.setTimestamp(2, Timestamp.valueOf(pickupTime));
                ps.setInt(3, customerId);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) throw new SQLException("Failed to generate Pre-Order ID.");
                    orderId = keys.getInt(1);
                }
            }

            String detailSql = "INSERT INTO preorderdetail (preorderid, productid, unitpriceatorder, quantity) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(detailSql)) {
                for (CartItem item : cart) {
                    ps.setInt(1, orderId);
                    ps.setInt(2, item.getProduct().getProductId());
                    ps.setDouble(3, item.getProduct().getUnitPrice());
                    ps.setInt(4, item.getQuantity());
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            conn.commit();
            return orderId;
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    // Displays customer's pre-orders and itemized line details (including Vendor/Stall info)
    public void displayCustomerOrders(Connection conn, int customerId) throws SQLException {
        String sql = "SELECT po.preorderid, po.preorderdatetime, po.pickupdatetime, po.orderstatus, " +
                "p.productid, p.productname, pod.quantity, pod.unitpriceatorder, " +
                "s.stallname, v.ownername, v.contactno " +
                "FROM preorder po " +
                "INNER JOIN preorderdetail pod ON po.preorderid = pod.preorderid " +
                "INNER JOIN product p        ON pod.productid = p.productid " +
                "INNER JOIN stall s          ON p.stallid = s.stallid " +
                "INNER JOIN vendor v         ON s.vendorid = v.vendorid " +
                "WHERE po.customerid = ? " +
                "ORDER BY po.preorderdatetime DESC, po.preorderid DESC";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("-------------------------------------------------------------------------------------------------------------------------------");
                System.out.printf("%-10s | %-19s | %-12s | %-7s | %-40s | %-4s | %-18s%n",
                        "Order ID", "Pick-Up Schedule", "Status", "Prod ID", "Product Name", "Qty", "Stall / Vendor");
                System.out.println("-----------+---------------------+--------------+---------+----------------------------+------+---------------------------------");
                boolean found = false;
                while (rs.next()) {
                    found = true;
                    System.out.printf("%-10d | %-19s | %-12s | %-7d | %-40s | %-4d | %s (%s)%n",
                            rs.getInt("preorderid"),
                            rs.getString("pickupdatetime"),
                            rs.getString("orderstatus"),
                            rs.getInt("productid"),
                            rs.getString("productname"),
                            rs.getInt("quantity"),
                            rs.getString("stallname"),
                            rs.getString("ownername"));
                }
                if (!found) {
                    System.out.println(">> You have no pre-orders yet.");
                }
            }
        }
    }

    // Displays ONLY 'In Progress' pre-orders eligible for modification or cancellation
    public boolean displayInProgressOrders(Connection conn, int customerId) throws SQLException {
        String sql = "SELECT po.preorderid, po.pickupdatetime, po.orderstatus, " +
                "p.productid, p.productname, pod.quantity, " +
                "s.stallname, v.ownername " +
                "FROM preorder po " +
                "INNER JOIN preorderdetail pod ON po.preorderid = pod.preorderid " +
                "INNER JOIN product p        ON pod.productid = p.productid " +
                "INNER JOIN stall s          ON p.stallid = s.stallid " +
                "INNER JOIN vendor v         ON s.vendorid = v.vendorid " +
                "WHERE po.customerid = ? AND po.orderstatus = 'In Progress' " +
                "ORDER BY po.pickupdatetime ASC, po.preorderid ASC";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("----------------------------------------------------------------------------------------------------");
                System.out.printf("%-10s | %-19s | %-12s | %-7s | %-26s | %-4s | %-18s%n",
                        "Order ID", "Pick-Up Schedule", "Status", "Prod ID", "Product Name", "Qty", "Stall / Vendor");
                System.out.println("-----------+---------------------+--------------+---------+----------------------------+------+-------------------");
                boolean hasActiveOrders = false;
                while (rs.next()) {
                    hasActiveOrders = true;
                    System.out.printf("%-10d | %-19s | %-12s | %-7d | %-26s | %-4d | %s (%s)%n",
                            rs.getInt("preorderid"),
                            rs.getString("pickupdatetime"),
                            rs.getString("orderstatus"),
                            rs.getInt("productid"),
                            rs.getString("productname"),
                            rs.getInt("quantity"),
                            rs.getString("stallname"),
                            rs.getString("ownername"));
                }
                if (!hasActiveOrders) {
                    System.out.println(">> You have no 'In Progress' pre-orders available.");
                }
                return hasActiveOrders;
            }
        }
    }

    public boolean updateOrderItemQuantity(Connection conn, int customerId, int preorderId,
                                           int productId, int newQuantity) throws SQLException {
        if (newQuantity <= 0) throw new IllegalArgumentException("Quantity must be at least 1.");
        validateOrderEditable(conn, customerId, preorderId);

        // Join preorderdetail with preorder to enforce at the SQL level that only 'In Progress' orders are edited
        String sql = "UPDATE preorderdetail pod " +
                "INNER JOIN preorder po ON pod.preorderid = po.preorderid " +
                "SET pod.quantity = ? " +
                "WHERE pod.preorderid = ? AND pod.productid = ? " +
                "AND po.customerid = ? AND po.orderstatus = 'In Progress'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, newQuantity);
            ps.setInt(2, preorderId);
            ps.setInt(3, productId);
            ps.setInt(4, customerId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean reschedulePickupTime(Connection conn, int customerId, int preorderId,
                                        LocalDateTime newPickupTime) throws SQLException {
        if (!OrderRuleValidator.isValidPickupWindow(LocalDateTime.now(), newPickupTime)) {
            throw new IllegalArgumentException("New pick-up schedule must be at least 2 hours from now and within 30 days.");
        }
        validateOrderEditable(conn, customerId, preorderId);

        // Enforce 'In Progress' status directly in the WHERE clause as a database-level safeguard
        String sql = "UPDATE preorder SET pickupdatetime = ? " +
                "WHERE preorderid = ? AND customerid = ? AND orderstatus = 'In Progress'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(newPickupTime));
            ps.setInt(2, preorderId);
            ps.setInt(3, customerId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean cancelPreOrder(Connection conn, int customerId, int preorderId) throws SQLException {
        validateOrderEditable(conn, customerId, preorderId);

        String sql = "UPDATE preorder SET orderstatus = 'Cancelled' " +
                "WHERE preorderid = ? AND customerid = ? AND orderstatus = 'In Progress'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, preorderId);
            ps.setInt(2, customerId);
            return ps.executeUpdate() > 0;
        }
    }

    private void validateOrderEditable(Connection conn, int customerId, int preorderId) throws SQLException {
        String sql = "SELECT orderstatus, pickupdatetime FROM preorder WHERE preorderid = ? AND customerid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, preorderId);
            ps.setInt(2, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Pre-order ID not found under your account.");
                }
                if (!OrderRuleValidator.canModifyOrCancel(rs.getString("orderstatus"), rs.getTimestamp("pickupdatetime"))) {
                    throw new IllegalStateException("Action denied: Order must be 'In Progress' and at least 2 hours before pick-up.");
                }
            }
        }
    }
}
