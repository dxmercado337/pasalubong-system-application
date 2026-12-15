package bigherosix.pasalubong.dao;

/**
 * @author Dylan Xchyler A. Mercado
 * Main Contributor for the re-cording of OrderDAO
 */

import bigherosix.pasalubong.config.DBConnection;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Order;
import bigherosix.pasalubong.model.OrderLine;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Data access methods for the preorder, preorderdetail and payment tables. */
public class OrderDAO {

    // ----------------------------------------------------------------- checkout

    // fn_valid_pickup: true if the pick-up time is allowed for the stall
    public boolean isValidPickup(int stallId, LocalDateTime pickup) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT fn_valid_pickup(?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, stallId);
            ps.setObject(2, pickup);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) == 1;
            }
        }
    }

    // [C] preorder, preorderdetail, payment: saves the cart as a new order and returns its number
    public int placeOrder(int customerId, int stallId, LocalDateTime pickup,
                          String paymentMethod, List<CartItem> cart) throws SQLException {
        Connection conn = DBConnection.getConnection();

        // 1. the order header
        String sqlOrder = "INSERT INTO preorder (preorderdatetime, pickupdatetime, orderstatus, customerid, stallid) "
                + "VALUES (NOW(), ?, 'In Progress', ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sqlOrder)) {
            ps.setObject(1, pickup);
            ps.setInt(2, customerId);
            ps.setInt(3, stallId);
            ps.executeUpdate();
        }

        // 2. the number of the order just added (the customer's newest order)
        int preorderId;
        String sqlId = "SELECT MAX(preorderid) FROM preorder WHERE customerid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sqlId)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                preorderId = rs.getInt(1);
            }
        }

        try {
            // 3. one line per cart item (INSERT ... SELECT, Module 8b).
            // The row is only copied from vw_catalog if the product can still be ordered
            // from this stall at the price the customer saw; otherwise nothing is inserted.
            String sqlLine = "INSERT INTO preorderdetail (preorderid, productid, unitpriceatorder, quantity) "
                    + "SELECT ?, productid, unitprice, ? FROM vw_catalog "
                    + "WHERE productid = ? AND stallid = ? AND unitprice = ?";
            for (CartItem item : cart) {
                try (PreparedStatement ps = conn.prepareStatement(sqlLine)) {
                    ps.setInt(1, preorderId);
                    ps.setInt(2, item.getQuantity());
                    ps.setInt(3, item.getProduct().getProductId());
                    ps.setInt(4, stallId);
                    ps.setBigDecimal(5, item.getProduct().getUnitPrice());
                    if (ps.executeUpdate() == 0) {
                        throw new SQLException(item.getProduct().getProductName()
                                + " is no longer available at " + item.getProduct().getUnitPrice()
                                + ". Remove it from your cart and add it again.");
                    }
                }
            }

            // 4. the payment record, still Pending
            String sqlPay = "INSERT INTO payment (preorderid, paymentmethod, paymentstatus) VALUES (?, ?, 'Pending')";
            try (PreparedStatement ps = conn.prepareStatement(sqlPay)) {
                ps.setInt(1, preorderId);
                ps.setString(2, paymentMethod);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            // remove the unfinished order; ON DELETE CASCADE removes its lines and payment
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM preorder WHERE preorderid = ?")) {
                ps.setInt(1, preorderId);
                ps.executeUpdate();
            }
            throw e;
        }
        return preorderId;
    }

    // ----------------------------------------------------------------- reading orders

    // [R] vw_order_summary: the customer's orders, newest first
    public List<Order> findByCustomer(int customerId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT * FROM vw_order_summary WHERE customerid = ? ORDER BY preorderid DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            return readOrders(ps);
        }
    }

    // [R] vw_order_summary: orders of the vendor's stalls, soonest pick-up first
    public List<Order> findByVendor(int vendorId, boolean openOnly) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql;
        if (openOnly) {
            sql = "SELECT * FROM vw_order_summary WHERE vendorid = ? "
                    + "AND orderstatus IN ('In Progress', 'Ready for Pickup') ORDER BY pickupdatetime";
        } else {
            sql = "SELECT * FROM vw_order_summary WHERE vendorid = ? ORDER BY pickupdatetime DESC";
        }
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
            return readOrders(ps);
        }
    }

    // [R] vw_order_lines: the items of one order
    public List<OrderLine> findLines(int preorderId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT * FROM vw_order_lines WHERE preorderid = ? ORDER BY productname";
        List<OrderLine> lines = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, preorderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrderLine line = new OrderLine();
                    line.setProductName(rs.getString("productname"));
                    line.setUnitPriceAtOrder(rs.getBigDecimal("unitpriceatorder"));
                    line.setQuantity(rs.getInt("quantity"));
                    line.setSubtotal(rs.getBigDecimal("subtotal"));
                    lines.add(line);
                }
            }
        }
        return lines;
    }

    // [R] vw_order_summary: open online orders of the customer that are not paid yet
    public int countNeedingPayment(int customerId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM vw_order_summary WHERE customerid = ? "
                + "AND orderstatus IN ('In Progress', 'Ready for Pickup') "
                + "AND paymentstatus = 'Pending' AND paymentmethod <> 'Cash-in-Hand'";
        return count(sql, customerId);
    }

    // [R] vw_order_summary: open orders of the vendor's stalls
    public int countOpenOrders(int vendorId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM vw_order_summary WHERE vendorid = ? "
                + "AND orderstatus IN ('In Progress', 'Ready for Pickup')";
        return count(sql, vendorId);
    }

    // [R] vw_order_summary: open orders of the vendor's stalls to be picked up today
    public int countTodayPickups(int vendorId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM vw_order_summary WHERE vendorid = ? "
                + "AND orderstatus IN ('In Progress', 'Ready for Pickup') "
                + "AND DATE_FORMAT(pickupdatetime, '%Y-%m-%d') = DATE_FORMAT(NOW(), '%Y-%m-%d')";
        return count(sql, vendorId);
    }

    // ----------------------------------------------------------------- changing orders

    // sp_pay_order: the customer pays a QRPH or card order
    public void payOrder(int preorderId, int customerId, String referenceNo) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (CallableStatement cs = conn.prepareCall("{CALL sp_pay_order(?, ?, ?)}")) {
            cs.setInt(1, preorderId);
            cs.setInt(2, customerId);
            cs.setString(3, referenceNo);
            cs.execute();
        }
    }

    // sp_cancel_order: cancelledBy is 'Customer' or 'Vendor'; userId is that person's ID
    public void cancelOrder(int preorderId, String cancelledBy, int userId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (CallableStatement cs = conn.prepareCall("{CALL sp_cancel_order(?, ?, ?)}")) {
            cs.setInt(1, preorderId);
            cs.setString(2, cancelledBy);
            cs.setInt(3, userId);
            cs.execute();
        }
    }

    // [U] preorder.orderstatus: In Progress -> Ready for Pickup (only for the vendor's own stalls)
    // returns false if the order could not be changed
    public boolean markReady(int preorderId, int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE preorder SET orderstatus = 'Ready for Pickup' "
                + "WHERE preorderid = ? AND orderstatus = 'In Progress' "
                + "AND stallid IN (SELECT stallid FROM stall WHERE vendorid = ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, preorderId);
            ps.setInt(2, vendorId);
            return ps.executeUpdate() == 1;
        }
    }

    // sp_complete_pickup: the vendor hands over the order
    public void completePickup(int preorderId, int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (CallableStatement cs = conn.prepareCall("{CALL sp_complete_pickup(?, ?)}")) {
            cs.setInt(1, preorderId);
            cs.setInt(2, vendorId);
            cs.execute();
        }
    }

    // ----------------------------------------------------------------- helpers

    private int count(String sql, int id) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private List<Order> readOrders(PreparedStatement ps) throws SQLException {
        List<Order> orders = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Order o = new Order();
                o.setPreorderId(rs.getInt("preorderid"));
                o.setPreorderDateTime(rs.getObject("preorderdatetime", LocalDateTime.class));
                o.setPickupDateTime(rs.getObject("pickupdatetime", LocalDateTime.class));
                o.setOrderStatus(rs.getString("orderstatus"));
                o.setCustomerName(rs.getString("customername"));
                o.setCustomerContact(rs.getString("customercontact"));
                o.setStallName(rs.getString("stallname"));
                o.setOrderTotal(rs.getBigDecimal("ordertotal"));
                o.setPaymentMethod(rs.getString("paymentmethod"));
                o.setPaymentStatus(rs.getString("paymentstatus"));
                o.setReferenceNo(rs.getString("referenceno"));
                orders.add(o);
            }
        }
        return orders;
    }
}
