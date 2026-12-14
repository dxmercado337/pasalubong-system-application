package bigherosix.pasalubong.dao;

import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.OrderFilter;
import bigherosix.pasalubong.model.OrderLine;
import bigherosix.pasalubong.model.OrderSummary;
import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

// preorder, preorderdetail and payment tables, with the order views, functions and procedures
public class OrderDAO {

    // Time checks use the database clock (NOW()), the same clock the procedures use
    private static final String SELECT_SUMMARY =
            "SELECT s.*, " +
            "IF(s.pickupdatetime >= ADDDATE(NOW(), INTERVAL 2 HOUR), 1, 0) AS twohoursbefore, " +
            "IF(s.pickupdatetime > NOW(), 1, 0) AS beforepickup " +
            "FROM vw_order_summary s ";

    private static final String OPEN_STATUSES = "('In Progress', 'Ready for Pickup')";

    // Subquery for the orders a customer may still change (BR-09): In Progress, at least 2 hours
    // before pick-up, and payment still Pending. Parameter: the customer ID.
    private static final String EDITABLE_ORDERS =
            "(SELECT o.preorderid FROM preorder o JOIN payment y ON y.preorderid = o.preorderid " +
            " WHERE o.customerid = ? AND o.orderstatus = 'In Progress' " +
            " AND o.pickupdatetime >= ADDDATE(NOW(), INTERVAL 2 HOUR) AND y.paymentstatus = 'Pending')";

    // ---------- Checkout (UI-05) ----------

    // fn_valid_pickup: at least 2 hours from now, at most 30 days, inside the stall's hours (BR-07)
    public boolean isValidPickup(Connection conn, int stallId, LocalDateTime pickup) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT fn_valid_pickup(?, NOW(), ?)")) {
            ps.setInt(1, stallId);
            ps.setObject(2, pickup);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) == 1;
            }
        }
    }

    // Saves the order, its line items and a Pending payment (BR-08).
    // If an item can no longer be ordered, the new order is deleted again: the foreign keys
    // (ON DELETE CASCADE) also delete its line items and payment, so no half-saved order is left.
    public int placeOrder(Connection conn, int customerId, int stallId, LocalDateTime pickup,
                          List<CartItem> cart, String paymentMethod) throws SQLException {
        int orderId = insertOrder(conn, customerId, stallId, pickup);
        try {
            for (CartItem item : cart) {
                if (!insertLine(conn, orderId, item.getProduct().getProductId(),
                        item.getProduct().getUnitPrice(), item.getQuantity())) {
                    throw new SQLException("\"" + item.getProduct().getProductName()
                            + "\" is no longer available from this stall. The order was not placed.", "45000");
                }
            }
            insertPendingPayment(conn, orderId, paymentMethod);
        } catch (SQLException e) {
            deleteOrder(conn, orderId);
            throw e;
        }
        return orderId;
    }

    private int insertOrder(Connection conn, int customerId, int stallId, LocalDateTime pickup) throws SQLException {
        String sql = "INSERT INTO preorder (preorderdatetime, pickupdatetime, orderstatus, customerid, stallid) " +
                "VALUES (NOW(), ?, 'In Progress', ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, pickup);
            ps.setInt(2, customerId);
            ps.setInt(3, stallId);
            ps.executeUpdate();
        }
        // preorderid is AUTO_INCREMENT, so the customer's newest order has the highest ID
        try (PreparedStatement ps = conn.prepareStatement("SELECT MAX(preorderid) FROM preorder WHERE customerid = ?")) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // INSERT ... SELECT: the row is added only if the product is active and sold by the order's stall
    // (BR-06). Returns false when no row was added.
    private boolean insertLine(Connection conn, int orderId, int productId, BigDecimal unitPrice, int quantity)
            throws SQLException {
        String sql = "INSERT INTO preorderdetail (preorderid, productid, unitpriceatorder, quantity) " +
                "SELECT ?, productid, ?, ? FROM product " +
                "WHERE productid = ? AND isactive = 1 " +
                "AND stallid = (SELECT stallid FROM preorder WHERE preorderid = ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.setBigDecimal(2, unitPrice);
            ps.setInt(3, quantity);
            ps.setInt(4, productId);
            ps.setInt(5, orderId);
            return ps.executeUpdate() > 0;
        }
    }

    // ON DELETE CASCADE removes the order's preorderdetail and payment rows
    private void deleteOrder(Connection conn, int orderId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM preorder WHERE preorderid = ?")) {
            ps.setInt(1, orderId);
            ps.executeUpdate();
        }
    }

    private void insertPendingPayment(Connection conn, int orderId, String paymentMethod) throws SQLException {
        String sql = "INSERT INTO payment (preorderid, paymentmethod, paymentstatus) VALUES (?, ?, 'Pending')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.setString(2, paymentMethod);
            ps.executeUpdate();
        }
    }

    // ---------- Order lists and details (vw_order_summary, vw_order_lines) ----------

    // UI-06: newest first
    public List<OrderSummary> findCustomerOrders(Connection conn, int customerId, OrderFilter filter)
            throws SQLException {
        return findOrders(conn, "customerid", customerId, filter, "s.preorderdatetime DESC");
    }

    // UI-13: soonest pick-up first
    public List<OrderSummary> findVendorOrders(Connection conn, int vendorId, OrderFilter filter)
            throws SQLException {
        return findOrders(conn, "vendorid", vendorId, filter, "s.pickupdatetime ASC");
    }

    // ownerColumn and orderBy are fixed by the two methods above, never typed by the user
    private List<OrderSummary> findOrders(Connection conn, String ownerColumn, int ownerId,
                                          OrderFilter filter, String orderBy) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_SUMMARY + "WHERE s." + ownerColumn + " = ?");
        List<Object> params = new ArrayList<>();
        params.add(ownerId);

        if (!filter.getStatuses().isEmpty()) {
            sql.append(" AND s.orderstatus IN (");
            for (int i = 0; i < filter.getStatuses().size(); i++) {
                sql.append(i == 0 ? "?" : ", ?");
                params.add(filter.getStatuses().get(i));
            }
            sql.append(")");
        }
        if (filter.getOrderFrom() != null) {
            sql.append(" AND DATE(s.preorderdatetime) >= ?");
            params.add(filter.getOrderFrom());
        }
        if (filter.getOrderTo() != null) {
            sql.append(" AND DATE(s.preorderdatetime) <= ?");
            params.add(filter.getOrderTo());
        }
        if (filter.getPickupFrom() != null) {
            sql.append(" AND DATE(s.pickupdatetime) >= ?");
            params.add(filter.getPickupFrom());
        }
        if (filter.getPickupTo() != null) {
            sql.append(" AND DATE(s.pickupdatetime) <= ?");
            params.add(filter.getPickupTo());
        }
        if (filter.getStallId() != null) {
            sql.append(" AND s.stallid = ?");
            params.add(filter.getStallId());
        }
        if (filter.getCustomerName() != null) {
            sql.append(" AND s.customername LIKE ?");
            params.add("%" + filter.getCustomerName() + "%");
        }
        if (filter.getPaymentMethod() != null) {
            sql.append(" AND s.paymentmethod = ?");
            params.add(filter.getPaymentMethod());
        }
        if (filter.getPaymentStatus() != null) {
            sql.append(" AND s.paymentstatus = ?");
            params.add(filter.getPaymentStatus());
        }
        sql.append(" ORDER BY ").append(orderBy);

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            return readSummaries(ps);
        }
    }

    public OrderSummary findCustomerOrder(Connection conn, int orderId, int customerId) throws SQLException {
        return findOneOrder(conn, SELECT_SUMMARY + "WHERE s.preorderid = ? AND s.customerid = ?", orderId, customerId);
    }

    public OrderSummary findVendorOrder(Connection conn, int orderId, int vendorId) throws SQLException {
        return findOneOrder(conn, SELECT_SUMMARY + "WHERE s.preorderid = ? AND s.vendorid = ?", orderId, vendorId);
    }

    private OrderSummary findOneOrder(Connection conn, String sql, int orderId, int ownerId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.setInt(2, ownerId);
            List<OrderSummary> orders = readSummaries(ps);
            return orders.isEmpty() ? null : orders.get(0);
        }
    }

    public List<OrderLine> findLines(Connection conn, int orderId) throws SQLException {
        String sql = "SELECT * FROM vw_order_lines WHERE preorderid = ? ORDER BY productname";
        List<OrderLine> lines = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lines.add(new OrderLine(
                            rs.getInt("productid"),
                            rs.getString("productname"),
                            rs.getString("categoryname"),
                            rs.getBigDecimal("unitpriceatorder"),
                            rs.getInt("quantity"),
                            rs.getBigDecimal("subtotal")));
                }
            }
        }
        return lines;
    }

    // UI-03 reminder: open QRPH or card orders that are still unpaid before pick-up
    public List<OrderSummary> findOrdersNeedingPayment(Connection conn, int customerId) throws SQLException {
        String sql = SELECT_SUMMARY + "WHERE s.customerid = ? AND s.orderstatus IN " + OPEN_STATUSES +
                " AND s.paymentmethod <> 'Cash-in-Hand' AND s.paymentstatus = 'Pending' " +
                "AND s.pickupdatetime > NOW() ORDER BY s.pickupdatetime";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            return readSummaries(ps);
        }
    }

    public int countOpenCustomerOrders(Connection conn, int customerId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM vw_order_summary WHERE customerid = ? AND orderstatus IN " + OPEN_STATUSES;
        return count(conn, sql, customerId);
    }

    public int countOpenVendorOrders(Connection conn, int vendorId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM vw_order_summary WHERE vendorid = ? AND orderstatus IN " + OPEN_STATUSES;
        return count(conn, sql, vendorId);
    }

    public int countTodayPickups(Connection conn, int vendorId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM vw_order_summary WHERE vendorid = ? AND orderstatus IN " + OPEN_STATUSES +
                " AND DATE(pickupdatetime) = DATE(NOW())";
        return count(conn, sql, vendorId);
    }

    // UI-11: open orders whose pick-up time falls outside new store hours
    public List<OrderSummary> findOpenOrdersOutsideHours(Connection conn, int stallId, LocalTime open, LocalTime close)
            throws SQLException {
        String sql = SELECT_SUMMARY + "WHERE s.stallid = ? AND s.orderstatus IN " + OPEN_STATUSES +
                " AND (TIME(s.pickupdatetime) < ? OR TIME(s.pickupdatetime) > ?) ORDER BY s.pickupdatetime";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, stallId);
            ps.setObject(2, open);
            ps.setObject(3, close);
            return readSummaries(ps);
        }
    }

    // fn_order_total: quantity x price at order time
    public BigDecimal getOrderTotal(Connection conn, int orderId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT fn_order_total(?)")) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }

    // ---------- Customer changes to an order (UI-07) ----------
    // Each change checks the rules in the WHERE clause of the statement that saves it, using the
    // EDITABLE_ORDERS subquery. Each method returns false, and changes nothing, when no row qualifies.

    // Reschedule: In Progress and at least 2 hours before the current pick-up (BR-09)
    public boolean reschedule(Connection conn, int orderId, int customerId, LocalDateTime pickup) throws SQLException {
        String sql = "UPDATE preorder SET pickupdatetime = ? WHERE preorderid = ? AND customerid = ? " +
                "AND orderstatus = 'In Progress' AND pickupdatetime >= ADDDATE(NOW(), INTERVAL 2 HOUR)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, pickup);
            ps.setInt(2, orderId);
            ps.setInt(3, customerId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateQuantity(Connection conn, int orderId, int customerId, int productId, int quantity)
            throws SQLException {
        String sql = "UPDATE preorderdetail SET quantity = ? WHERE preorderid = ? AND productid = ? " +
                "AND preorderid IN " + EDITABLE_ORDERS;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setInt(2, orderId);
            ps.setInt(3, productId);
            ps.setInt(4, customerId);
            return ps.executeUpdate() > 0;
        }
    }

    // INSERT ... SELECT: added only if the order can still be changed and the product is active
    // and sold by the order's stall (BR-06)
    public boolean addLine(Connection conn, int orderId, int customerId, int productId, BigDecimal unitPrice,
                           int quantity) throws SQLException {
        String sql = "INSERT INTO preorderdetail (preorderid, productid, unitpriceatorder, quantity) " +
                "SELECT ?, productid, ?, ? FROM product " +
                "WHERE productid = ? AND isactive = 1 " +
                "AND stallid = (SELECT stallid FROM preorder WHERE preorderid = ?) " +
                "AND ? IN " + EDITABLE_ORDERS;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.setBigDecimal(2, unitPrice);
            ps.setInt(3, quantity);
            ps.setInt(4, productId);
            ps.setInt(5, orderId);
            ps.setInt(6, orderId);
            ps.setInt(7, customerId);
            return ps.executeUpdate() > 0;
        }
    }

    // The last item is never removed: an order without items is cancelled instead
    public boolean removeLine(Connection conn, int orderId, int customerId, int productId) throws SQLException {
        if (countLines(conn, orderId) <= 1) {
            return false;
        }
        String sql = "DELETE FROM preorderdetail WHERE preorderid = ? AND productid = ? " +
                "AND preorderid IN " + EDITABLE_ORDERS;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.setInt(2, productId);
            ps.setInt(3, customerId);
            return ps.executeUpdate() > 0;
        }
    }

    // Same rules as EDITABLE_ORDERS; the subquery is written out here because MySQL does not allow
    // an UPDATE on payment to read payment again in its own subquery
    public boolean changePaymentMethod(Connection conn, int orderId, int customerId, String paymentMethod)
            throws SQLException {
        String sql = "UPDATE payment SET paymentmethod = ? WHERE preorderid = ? AND paymentstatus = 'Pending' " +
                "AND preorderid IN (SELECT preorderid FROM preorder WHERE customerid = ? " +
                "AND orderstatus = 'In Progress' AND pickupdatetime >= ADDDATE(NOW(), INTERVAL 2 HOUR))";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, paymentMethod);
            ps.setInt(2, orderId);
            ps.setInt(3, customerId);
            return ps.executeUpdate() > 0;
        }
    }

    private int countLines(Connection conn, int orderId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM preorderdetail WHERE preorderid = ?")) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // ---------- Vendor actions (UI-13) ----------

    // Returns false if the order is not In Progress or not in the vendor's stalls
    public boolean markReady(Connection conn, int orderId, int vendorId) throws SQLException {
        String sql = "UPDATE preorder SET orderstatus = 'Ready for Pickup' " +
                "WHERE preorderid = ? AND orderstatus = 'In Progress' " +
                "AND stallid IN (SELECT stallid FROM stall WHERE vendorid = ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.setInt(2, vendorId);
            return ps.executeUpdate() > 0;
        }
    }

    // ---------- Stored procedures (each refuses with a SIGNAL message) ----------

    public void payOrder(Connection conn, int orderId, int customerId, String referenceNo) throws SQLException {
        try (CallableStatement cs = conn.prepareCall("{CALL sp_pay_order(?, ?, ?)}")) {
            cs.setInt(1, orderId);
            cs.setInt(2, customerId);
            cs.setString(3, referenceNo);
            cs.execute();
        }
    }

    public void completePickup(Connection conn, int orderId, int vendorId) throws SQLException {
        try (CallableStatement cs = conn.prepareCall("{CALL sp_complete_pickup(?, ?)}")) {
            cs.setInt(1, orderId);
            cs.setInt(2, vendorId);
            cs.execute();
        }
    }

    // cancelledBy is 'Customer' or 'Vendor'; actorId is that customer's or vendor's ID
    public void cancelOrder(Connection conn, int orderId, String cancelledBy, int actorId) throws SQLException {
        try (CallableStatement cs = conn.prepareCall("{CALL sp_cancel_order(?, ?, ?)}")) {
            cs.setInt(1, orderId);
            cs.setString(2, cancelledBy);
            cs.setInt(3, actorId);
            cs.execute();
        }
    }

    // ---------- Helpers ----------

    private int count(Connection conn, String sql, int id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private List<OrderSummary> readSummaries(PreparedStatement ps) throws SQLException {
        List<OrderSummary> orders = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                OrderSummary o = new OrderSummary();
                o.setPreorderId(rs.getInt("preorderid"));
                o.setPreorderDateTime(rs.getObject("preorderdatetime", LocalDateTime.class));
                o.setPickupDateTime(rs.getObject("pickupdatetime", LocalDateTime.class));
                o.setOrderStatus(rs.getString("orderstatus"));
                o.setPickedUpDateTime(rs.getObject("pickedupdatetime", LocalDateTime.class));
                o.setCancelledBy(rs.getString("cancelledby"));
                o.setCustomerId(rs.getInt("customerid"));
                o.setCustomerName(rs.getString("customername"));
                o.setCustomerContact(rs.getString("customercontact"));
                o.setStallId(rs.getInt("stallid"));
                o.setStallName(rs.getString("stallname"));
                o.setItemCount(rs.getInt("itemcount"));
                o.setOrderTotal(rs.getBigDecimal("ordertotal"));
                o.setPaymentMethod(rs.getString("paymentmethod"));
                o.setPaymentStatus(rs.getString("paymentstatus"));
                o.setReferenceNo(rs.getString("referenceno"));
                o.setPaidDateTime(rs.getObject("paiddatetime", LocalDateTime.class));
                o.setTwoHoursBeforePickup(rs.getBoolean("twohoursbefore"));
                o.setBeforePickup(rs.getBoolean("beforepickup"));
                orders.add(o);
            }
        }
        return orders;
    }
}
