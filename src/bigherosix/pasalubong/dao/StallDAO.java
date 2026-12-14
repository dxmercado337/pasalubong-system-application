package bigherosix.pasalubong.dao;

import bigherosix.pasalubong.config.DBConnection;
import bigherosix.pasalubong.model.Stall;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

// Data access object for the stall table (UI-04, UI-05, UI-06, UI-11, UI-12)
public class StallDAO {

    private static final String OPEN_STATUSES = "('In Progress', 'Ready for Pickup')";

    // [R] stall, product, preorder: a vendor's stalls with their number of products, orders and
    // open orders. Each count is a scalar subquery in the SELECT clause (Module 8b).
    public List<Stall> findByVendor(int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT s.*, " +
                "(SELECT COUNT(*) FROM product p WHERE p.stallid = s.stallid) AS productcount, " +
                "(SELECT COUNT(*) FROM preorder o WHERE o.stallid = s.stallid) AS ordercount, " +
                "(SELECT COUNT(*) FROM preorder o WHERE o.stallid = s.stallid " +
                "   AND o.orderstatus IN " + OPEN_STATUSES + ") AS openordercount " +
                "FROM stall s WHERE s.vendorid = ? ORDER BY s.stallname";
        List<Stall> stalls = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Stall stall = readStall(rs);
                    stall.setProductCount(rs.getInt("productcount"));
                    stall.setOrderCount(rs.getInt("ordercount"));
                    stall.setOpenOrderCount(rs.getInt("openordercount"));
                    stalls.add(stall);
                }
            }
        }
        return stalls;
    }

    // [R] stall, vendor: one stall with its vendor's name and contact number (inner join)
    public Stall findById(int stallId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT s.*, v.ownername, v.contactno AS vendorcontact " +
                "FROM stall s JOIN vendor v ON v.vendorid = s.vendorid WHERE s.stallid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, stallId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Stall stall = readStall(rs);
                stall.setOwnerName(rs.getString("ownername"));
                stall.setVendorContact(rs.getString("vendorcontact"));
                return stall;
            }
        }
    }

    // [R] stall, vw_catalog: stalls that have at least one orderable product (catalog filter, UI-04)
    public List<Stall> findCatalogStalls() throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT * FROM stall WHERE stallid IN (SELECT stallid FROM vw_catalog) ORDER BY stallname";
        List<Stall> stalls = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                stalls.add(readStall(rs));
            }
        }
        return stalls;
    }

    // [R] stall: the alternate key stallname must stay unique.
    // excludeStallId = 0 for a new stall, or the stall being edited.
    public boolean isNameTaken(String stallName, int excludeStallId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT stallid FROM stall WHERE stallname = ? AND stallid <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, stallName);
            ps.setInt(2, excludeStallId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // [C] stall. stallid is AUTO_INCREMENT; CHECK (closetime > opentime) guards the hours.
    public void add(int vendorId, String name, String address, LocalTime open, LocalTime close) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "INSERT INTO stall (stallname, stalladdress, opentime, closetime, isactive, vendorid) " +
                "VALUES (?, ?, ?, ?, 1, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, address);
            ps.setObject(3, open);
            ps.setObject(4, close);
            ps.setInt(5, vendorId);
            ps.executeUpdate();
        }
    }

    // [U] stall (stallname, stalladdress, opentime, closetime), only the vendor's own stall
    public void update(int stallId, int vendorId, String name, String address, LocalTime open, LocalTime close)
            throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE stall SET stallname = ?, stalladdress = ?, opentime = ?, closetime = ? " +
                "WHERE stallid = ? AND vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, address);
            ps.setObject(3, open);
            ps.setObject(4, close);
            ps.setInt(5, stallId);
            ps.setInt(6, vendorId);
            ps.executeUpdate();
        }
    }

    // [U] stall (isactive = 0). Refused while the stall has open orders (BR-04), using NOT EXISTS.
    // Returns false if nothing was closed.
    public boolean close(int stallId, int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE stall SET isactive = 0 WHERE stallid = ? AND vendorid = ? " +
                "AND NOT EXISTS (SELECT preorderid FROM preorder WHERE stallid = ? " +
                "                AND orderstatus IN " + OPEN_STATUSES + ")";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, stallId);
            ps.setInt(2, vendorId);
            ps.setInt(3, stallId);
            return ps.executeUpdate() > 0;
        }
    }

    // [U] stall (isactive = 1)
    public void reopen(int stallId, int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE stall SET isactive = 1 WHERE stallid = ? AND vendorid = ?")) {
            ps.setInt(1, stallId);
            ps.setInt(2, vendorId);
            ps.executeUpdate();
        }
    }

    // [D] stall. Only for a stall with no products and no orders: fk_product_stall and
    // fk_preorder_stall (ON DELETE RESTRICT) also refuse it otherwise.
    public void delete(int stallId, int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM stall WHERE stallid = ? AND vendorid = ?")) {
            ps.setInt(1, stallId);
            ps.setInt(2, vendorId);
            ps.executeUpdate();
        }
    }

    private Stall readStall(ResultSet rs) throws SQLException {
        Stall stall = new Stall();
        stall.setStallId(rs.getInt("stallid"));
        stall.setStallName(rs.getString("stallname"));
        stall.setStallAddress(rs.getString("stalladdress"));
        stall.setOpenTime(rs.getObject("opentime", LocalTime.class));
        stall.setCloseTime(rs.getObject("closetime", LocalTime.class));
        stall.setActive(rs.getInt("isactive") == 1);
        stall.setVendorId(rs.getInt("vendorid"));
        return stall;
    }
}
