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
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

// preorder, preorderdetail and payment tables, with the order views, functions and procedures
public class OrderDAO {

    // Time checks use the database clock (NOW()), the same clock the procedures use
    private static final String SELECT_SUMMARY =
            "SELECT s.*, " +
            "s.pickupdatetime >= NOW() + INTERVAL 2 HOUR AS twohoursbefore, " +
            "s.pickupdatetime > NOW() AS beforepickup " +
            "FROM vw_order_summary s ";

    private static final String OPEN_STATUSES = "('In Progress', 'Ready for Pickup')";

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

    // Saves the order, its line items and a Pending payment in one transaction (BR-08)
    public int placeOrder(Connection conn, int customerId, int stallId, LocalDateTime pickup,
                          List<CartItem> cart, String paymentMethod) throws SQLException {
        conn.setAutoCommit(false);
        try {
            int orderId = insertOrder(conn, customerId, stallId, pickup);
            insertLines(conn, orderId, cart);
            insertPendingPayment(conn, orderId, paymentMethod);
            conn.commit();
            return orderId;
        } catch (SQLException | RuntimeException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    private int insertOrder(Connection conn, int customerId, int stallId, LocalDateTime pickup) throws SQLException {
        String sql = "INSERT INTO preorder (preorderdatetime, pickupdatetime, orderstatus, customerid, stallid) " +
                "VALUES (NOW(), ?, 'In Progress', ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setObject(1, pickup);
            ps.setInt(2, customerId);
            ps.setInt(3, stallId);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    // trg_detail_same_stall checks every row
    private void insertLines(Connection conn, int orderId, List<CartItem> cart) throws SQLException {
        String sql = "INSERT INTO preorderdetail (preorderid, productid, unitpriceatorder, quantity) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (CartItem item : cart) {
                ps.setInt(1, orderId);
                ps.setInt(2, item.getProduct().getProductId());
                ps.setBigDecimal(3, item.getProduct().getUnitPrice());
                ps.setInt(4, item.getQuantity());
                ps.executeUpdate();
            }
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
                " AND DATE(pickupdatetime) = CURDATE()";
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
    // Each change checks the rules in the same statement or transaction that saves it, so a payment,
    // a vendor action or a change from another window cannot slip in between the check and the change.
    // Each method returns false, and changes nothing, when the rules no longer allow the change.

    // Reschedule: In Progress and at least 2 hours before the current pick-up (BR-09)
    public boolean reschedule(Connection conn, int orderId, int customerId, LocalDateTime pickup) throws SQLException {
        String sql = "UPDATE preorder SET pickupdatetime = ? WHERE preorderid = ? AND customerid = ? " +
                "AND orderstatus = 'In Progress' AND pickupdatetime >= NOW() + INTERVAL 2 HOUR";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, pickup);
            ps.setInt(2, orderId);
            ps.setInt(3, customerId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateQuantity(Connection conn, int orderId, int customerId, int productId, int quantity)
            throws SQLException {
        return changeOrder(conn, orderId, customerId, () -> {
            String sql = "UPDATE preorderdetail SET quantity = ? WHERE preorderid = ? AND productid = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, quantity);
                ps.setInt(2, orderId);
                ps.setInt(3, productId);
                return ps.executeUpdate() > 0;
            }
        });
    }

    // trg_detail_same_stall checks that the product is active and from the order's stall
    public boolean addLine(Connection conn, int orderId, int customerId, int productId, BigDecimal unitPrice,
                           int quantity) throws SQLException {
        return changeOrder(conn, orderId, customerId, () -> {
            String sql = "INSERT INTO preorderdetail (preorderid, productid, unitpriceatorder, quantity) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, orderId);
                ps.setInt(2, productId);
                ps.setBigDecimal(3, unitPrice);
                ps.setInt(4, quantity);
                return ps.executeUpdate() > 0;
            }
        });
    }

    // The last item is never removed: an order without items is cancelled instead
    public boolean removeLine(Connection conn, int orderId, int customerId, int productId) throws SQLException {
        return changeOrder(conn, orderId, customerId, () -> {
            if (countLines(conn, orderId) <= 1) {
                return false;
            }
            String sql = "DELETE FROM preorderdetail WHERE preorderid = ? AND productid = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, orderId);
                ps.setInt(2, productId);
                return ps.executeUpdate() > 0;
            }
        });
    }

    public boolean changePaymentMethod(Connection conn, int orderId, int customerId, String paymentMethod)
            throws SQLException {
        return changeOrder(conn, orderId, customerId, () -> {
            String sql = "UPDATE payment SET paymentmethod = ? WHERE preorderid = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, paymentMethod);
                ps.setInt(2, orderId);
                return ps.executeUpdate() > 0;
            }
        });
    }

    // One change to an order's items or payment method; returns true if it was saved
    private interface OrderChange {
        boolean save() throws SQLException;
    }

    // Runs a change in one transaction. The order row is locked first, the same way sp_pay_order
    // locks it, so the rules are checked on the latest data and nobody can change the order meanwhile.
    private boolean changeOrder(Connection conn, int orderId, int customerId, OrderChange change)
            throws SQLException {
        conn.setAutoCommit(false);
        try {
            boolean saved = lockEditableOrder(conn, orderId, customerId) && change.save();
            if (saved) {
                conn.commit();
            } else {
                conn.rollback();
            }
            return saved;
        } catch (SQLException | RuntimeException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    // Items and payment method: In Progress, at least 2 hours before pick-up, payment still Pending (BR-09)
    private boolean lockEditableOrder(Connection conn, int orderId, int customerId) throws SQLException {
        String sql = "SELECT 1 FROM preorder o JOIN payment y ON y.preorderid = o.preorderid " +
                "WHERE o.preorderid = ? AND o.customerid = ? AND o.orderstatus = 'In Progress' " +
                "AND o.pickupdatetime >= NOW() + INTERVAL 2 HOUR AND y.paymentstatus = 'Pending' FOR UPDATE";
        return exists(conn, sql, orderId, customerId);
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
        String sql = "UPDATE preorder o JOIN stall s ON s.stallid = o.stallid " +
                "SET o.orderstatus = 'Ready for Pickup' " +
                "WHERE o.preorderid = ? AND s.vendorid = ? AND o.orderstatus = 'In Progress'";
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

    private boolean exists(Connection conn, String sql, int orderId, int ownerId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.setInt(2, ownerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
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
