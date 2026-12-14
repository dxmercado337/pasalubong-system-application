package bigherosix.pasalubong.dao;

import bigherosix.pasalubong.config.DBConnection;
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

// Data access object for the preorder, preorderdetail and payment tables, with the views
// vw_order_summary and vw_order_lines, the functions fn_valid_pickup and fn_order_total, and the
// procedures sp_pay_order, sp_complete_pickup and sp_cancel_order
public class OrderDAO {

    private static final String OPEN_STATUSES = "('In Progress', 'Ready for Pickup')";

    // [R] vw_order_summary, plus two time checks made with the database clock (NOW()),
    // the same clock the procedures use
    private static final String SELECT_SUMMARY =
            "SELECT s.*, " +
            "IF(s.pickupdatetime >= ADDDATE(NOW(), INTERVAL 2 HOUR), 1, 0) AS twohoursbefore, " +
            "IF(s.pickupdatetime > NOW(), 1, 0) AS beforepickup " +
            "FROM vw_order_summary s ";

    // The search options of OrderFilter. Each may be null, meaning "any": (? IS NULL OR ...).
    // setFilter() fills these 18 parameters in this order.
    private static final String FILTER_CONDITIONS =
            "AND (? IS NULL OR s.orderstatus = ?) " +
            "AND (? IS NULL OR DATE(s.preorderdatetime) >= ?) " +
            "AND (? IS NULL OR DATE(s.preorderdatetime) <= ?) " +
            "AND (? IS NULL OR DATE(s.pickupdatetime) >= ?) " +
            "AND (? IS NULL OR DATE(s.pickupdatetime) <= ?) " +
            "AND (? IS NULL OR s.stallid = ?) " +
            "AND (? IS NULL OR s.customername LIKE CONCAT('%', ?, '%')) " +
            "AND (? IS NULL OR s.paymentmethod = ?) " +
            "AND (? IS NULL OR s.paymentstatus = ?) ";

    // Subquery: the orders a customer may still change (BR-09). In Progress, at least 2 hours
    // before pick-up, and payment still Pending. Its one parameter is the customer ID.
    private static final String EDITABLE_ORDERS =
            "(SELECT o.preorderid FROM preorder o JOIN payment y ON y.preorderid = o.preorderid " +
            " WHERE o.customerid = ? AND o.orderstatus = 'In Progress' " +
            " AND o.pickupdatetime >= ADDDATE(NOW(), INTERVAL 2 HOUR) AND y.paymentstatus = 'Pending')";

    // INSERT ... SELECT (Module 8b): the line item is added only if the product is active and sold by
    // the order's stall (BR-06). Parameters: order ID, unit price, quantity, product ID, order ID.
    private static final String INSERT_LINE =
            "INSERT INTO preorderdetail (preorderid, productid, unitpriceatorder, quantity) " +
            "SELECT ?, productid, ?, ? FROM product " +
            "WHERE productid = ? AND isactive = 1 " +
            "AND stallid = (SELECT stallid FROM preorder WHERE preorderid = ?) ";

    // ---------- Checkout (UI-05) ----------

    // fn_valid_pickup: at least 2 hours from now, at most 30 days, inside the stall's hours (BR-07)
    public boolean isValidPickup(int stallId, LocalDateTime pickup) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("SELECT fn_valid_pickup(?, NOW(), ?)")) {
            ps.setInt(1, stallId);
            ps.setObject(2, pickup);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) == 1;
            }
        }
    }

    // [C] preorder, preorderdetail, payment (BR-08). Returns the new order ID.
    // If an item can no longer be ordered, the new order is deleted again: fk_detail_preorder and
    // fk_payment_preorder (ON DELETE CASCADE) also delete its line items and payment.
    public int placeOrder(int customerId, int stallId, LocalDateTime pickup, List<CartItem> cart,
                          String paymentMethod) throws SQLException {
        int orderId = insertOrder(customerId, stallId, pickup);
        try {
            for (CartItem item : cart) {
                if (!insertLine(orderId, item)) {
                    throw new SQLException("\"" + item.getProduct().getProductName()
                            + "\" is no longer available from this stall. The order was not placed.", "45000");
                }
            }
            insertPendingPayment(orderId, paymentMethod);
        } catch (SQLException e) {
            deleteOrder(orderId);
            throw e;
        }
        return orderId;
    }

    private int insertOrder(int customerId, int stallId, LocalDateTime pickup) throws SQLException {
        Connection conn = DBConnection.getConnection();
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

    private boolean insertLine(int orderId, CartItem item) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(INSERT_LINE)) {
            ps.setInt(1, orderId);
            ps.setBigDecimal(2, item.getProduct().getUnitPrice());
            ps.setInt(3, item.getQuantity());
            ps.setInt(4, item.getProduct().getProductId());
            ps.setInt(5, orderId);
            return ps.executeUpdate() > 0;
        }
    }

    private void insertPendingPayment(int orderId, String paymentMethod) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "INSERT INTO payment (preorderid, paymentmethod, paymentstatus) VALUES (?, ?, 'Pending')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.setString(2, paymentMethod);
            ps.executeUpdate();
        }
    }

    // [D] preorder; ON DELETE CASCADE removes its preorderdetail and payment rows
    private void deleteOrder(int orderId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM preorder WHERE preorderid = ?")) {
            ps.setInt(1, orderId);
            ps.executeUpdate();
        }
    }

    // ---------- Order lists and details (vw_order_summary, vw_order_lines) ----------

    // [R] UI-06: a customer's orders, newest first
    public List<OrderSummary> findCustomerOrders(int customerId, OrderFilter filter) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = SELECT_SUMMARY + "WHERE s.customerid = ? " + FILTER_CONDITIONS +
                "ORDER BY s.preorderdatetime DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            setFilter(ps, 2, filter);
            return readSummaries(ps);
        }
    }

    // [R] UI-13: orders in a vendor's stalls, soonest pick-up first
    public List<OrderSummary> findVendorOrders(int vendorId, OrderFilter filter) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = SELECT_SUMMARY + "WHERE s.vendorid = ? " + FILTER_CONDITIONS +
                "ORDER BY s.pickupdatetime ASC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
            setFilter(ps, 2, filter);
            return readSummaries(ps);
        }
    }

    // [R] one of the customer's orders; null if it is not theirs
    public OrderSummary findCustomerOrder(int orderId, int customerId) throws SQLException {
        return findOneOrder(SELECT_SUMMARY + "WHERE s.preorderid = ? AND s.customerid = ?", orderId, customerId);
    }

    // [R] one order in the vendor's stalls; null if it is not theirs
    public OrderSummary findVendorOrder(int orderId, int vendorId) throws SQLException {
        return findOneOrder(SELECT_SUMMARY + "WHERE s.preorderid = ? AND s.vendorid = ?", orderId, vendorId);
    }

    private OrderSummary findOneOrder(String sql, int orderId, int ownerId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.setInt(2, ownerId);
            List<OrderSummary> orders = readSummaries(ps);
            if (orders.isEmpty()) {
                return null;
            }
            return orders.get(0);
        }
    }

    // [R] vw_order_lines: the items of one order
    public List<OrderLine> findLines(int orderId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT * FROM vw_order_lines WHERE preorderid = ? ORDER BY productname";
        List<OrderLine> lines = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OrderLine line = new OrderLine();
                    line.setPreorderId(rs.getInt("preorderid"));
                    line.setProductId(rs.getInt("productid"));
                    line.setProductName(rs.getString("productname"));
                    line.setCategoryName(rs.getString("categoryname"));
                    line.setUnitPriceAtOrder(rs.getBigDecimal("unitpriceatorder"));
                    line.setQuantity(rs.getInt("quantity"));
                    line.setSubtotal(rs.getBigDecimal("subtotal"));
                    lines.add(line);
                }
            }
        }
        return lines;
    }

    // [R] UI-03 reminder: open QRPH or card orders that are still unpaid before pick-up
    public List<OrderSummary> findOrdersNeedingPayment(int customerId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = SELECT_SUMMARY + "WHERE s.customerid = ? AND s.orderstatus IN " + OPEN_STATUSES +
                " AND s.paymentmethod <> 'Cash-in-Hand' AND s.paymentstatus = 'Pending' " +
                "AND s.pickupdatetime > NOW() ORDER BY s.pickupdatetime";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            return readSummaries(ps);
        }
    }

    // [R] home screen counts
    public int countOpenCustomerOrders(int customerId) throws SQLException {
        return count("SELECT COUNT(*) FROM preorder WHERE customerid = ? AND orderstatus IN " + OPEN_STATUSES,
                customerId);
    }

    public int countOpenVendorOrders(int vendorId) throws SQLException {
        return count("SELECT COUNT(*) FROM vw_order_summary WHERE vendorid = ? AND orderstatus IN " + OPEN_STATUSES,
                vendorId);
    }

    public int countTodayPickups(int vendorId) throws SQLException {
        return count("SELECT COUNT(*) FROM vw_order_summary WHERE vendorid = ? AND orderstatus IN " + OPEN_STATUSES +
                " AND DATE(pickupdatetime) = DATE(NOW())", vendorId);
    }

    // [R] UI-11: open orders whose pick-up time falls outside new store hours
    public List<OrderSummary> findOpenOrdersOutsideHours(int stallId, LocalTime open, LocalTime close)
            throws SQLException {
        Connection conn = DBConnection.getConnection();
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
    public BigDecimal getOrderTotal(int orderId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("SELECT fn_order_total(?)")) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }

    // ---------- Customer changes to an order (UI-07) ----------
    // Each change checks the rules in the WHERE clause of the statement that saves it.
    // Each method returns false, and changes nothing, when no row qualifies.

    // [U] preorder (pickupdatetime): In Progress and at least 2 hours before the current pick-up (BR-09)
    public boolean reschedule(int orderId, int customerId, LocalDateTime pickup) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE preorder SET pickupdatetime = ? WHERE preorderid = ? AND customerid = ? " +
                "AND orderstatus = 'In Progress' AND pickupdatetime >= ADDDATE(NOW(), INTERVAL 2 HOUR)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setObject(1, pickup);
            ps.setInt(2, orderId);
            ps.setInt(3, customerId);
            return ps.executeUpdate() > 0;
        }
    }

    // [U] preorderdetail (quantity)
    public boolean updateQuantity(int orderId, int customerId, int productId, int quantity) throws SQLException {
        Connection conn = DBConnection.getConnection();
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

    // [C] preorderdetail: only while the order can still be changed
    public boolean addLine(int orderId, int customerId, int productId, BigDecimal unitPrice, int quantity)
            throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(INSERT_LINE + "AND ? IN " + EDITABLE_ORDERS)) {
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

    // [D] preorderdetail. The last item is never removed: an order without items is cancelled instead.
    public boolean removeLine(int orderId, int customerId, int productId) throws SQLException {
        if (count("SELECT COUNT(*) FROM preorderdetail WHERE preorderid = ?", orderId) <= 1) {
            return false;
        }
        Connection conn = DBConnection.getConnection();
        String sql = "DELETE FROM preorderdetail WHERE preorderid = ? AND productid = ? " +
                "AND preorderid IN " + EDITABLE_ORDERS;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.setInt(2, productId);
            ps.setInt(3, customerId);
            return ps.executeUpdate() > 0;
        }
    }

    // [U] payment (paymentmethod). Same rules as EDITABLE_ORDERS, but the subquery reads preorder
    // only: MySQL does not allow an UPDATE on payment to read payment again in its own subquery.
    public boolean changePaymentMethod(int orderId, int customerId, String paymentMethod) throws SQLException {
        Connection conn = DBConnection.getConnection();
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

    // ---------- Vendor actions (UI-13) ----------

    // [U] preorder (orderstatus). Returns false if the order is not In Progress or not in the
    // vendor's stalls.
    public boolean markReady(int orderId, int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE preorder SET orderstatus = 'Ready for Pickup' " +
                "WHERE preorderid = ? AND orderstatus = 'In Progress' " +
                "AND stallid IN (SELECT stallid FROM stall WHERE vendorid = ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.setInt(2, vendorId);
            return ps.executeUpdate() > 0;
        }
    }

    // ---------- Stored procedures (CallableStatement; each refuses with a SIGNAL message) ----------

    // [U] payment through sp_pay_order
    public void payOrder(int orderId, int customerId, String referenceNo) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (CallableStatement cs = conn.prepareCall("{CALL sp_pay_order(?, ?, ?)}")) {
            cs.setInt(1, orderId);
            cs.setInt(2, customerId);
            cs.setString(3, referenceNo);
            cs.execute();
        }
    }

    // [U] preorder, payment through sp_complete_pickup
    public void completePickup(int orderId, int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (CallableStatement cs = conn.prepareCall("{CALL sp_complete_pickup(?, ?)}")) {
            cs.setInt(1, orderId);
            cs.setInt(2, vendorId);
            cs.execute();
        }
    }

    // [U] preorder, payment through sp_cancel_order.
    // cancelledBy is 'Customer' or 'Vendor'; actorId is that customer's or vendor's ID.
    public void cancelOrder(int orderId, String cancelledBy, int actorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (CallableStatement cs = conn.prepareCall("{CALL sp_cancel_order(?, ?, ?)}")) {
            cs.setInt(1, orderId);
            cs.setString(2, cancelledBy);
            cs.setInt(3, actorId);
            cs.execute();
        }
    }

    // ---------- Helpers ----------

    // Fills the 18 parameters of FILTER_CONDITIONS, starting at parameter number "first".
    // Each value is set twice: once for "? IS NULL" and once for the comparison.
    private void setFilter(PreparedStatement ps, int first, OrderFilter filter) throws SQLException {
        ps.setString(first, filter.getStatus());
        ps.setString(first + 1, filter.getStatus());
        ps.setObject(first + 2, filter.getOrderFrom());
        ps.setObject(first + 3, filter.getOrderFrom());
        ps.setObject(first + 4, filter.getOrderTo());
        ps.setObject(first + 5, filter.getOrderTo());
        ps.setObject(first + 6, filter.getPickupFrom());
        ps.setObject(first + 7, filter.getPickupFrom());
        ps.setObject(first + 8, filter.getPickupTo());
        ps.setObject(first + 9, filter.getPickupTo());
        ps.setObject(first + 10, filter.getStallId());
        ps.setObject(first + 11, filter.getStallId());
        ps.setString(first + 12, filter.getCustomerName());
        ps.setString(first + 13, filter.getCustomerName());
        ps.setString(first + 14, filter.getPaymentMethod());
        ps.setString(first + 15, filter.getPaymentMethod());
        ps.setString(first + 16, filter.getPaymentStatus());
        ps.setString(first + 17, filter.getPaymentStatus());
    }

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
                o.setVendorId(rs.getInt("vendorid"));
                o.setItemCount(rs.getInt("itemcount"));
                o.setOrderTotal(rs.getBigDecimal("ordertotal"));
                o.setPaymentMethod(rs.getString("paymentmethod"));
                o.setPaymentStatus(rs.getString("paymentstatus"));
                o.setReferenceNo(rs.getString("referenceno"));
                o.setPaidDateTime(rs.getObject("paiddatetime", LocalDateTime.class));
                o.setTwoHoursBeforePickup(rs.getInt("twohoursbefore") == 1);
                o.setBeforePickup(rs.getInt("beforepickup") == 1);
                orders.add(o);
            }
        }
        return orders;
    }
}
