package bigherosix.pasalubong.dao;

import bigherosix.pasalubong.model.Stall;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

// stall table (UI-04, UI-05, UI-06, UI-11, UI-12)
public class StallDAO {

    // A vendor's stalls with their number of products, orders and open orders (UI-11)
    public List<Stall> findByVendor(Connection conn, int vendorId) throws SQLException {
        String sql = "SELECT s.*, " +
                "(SELECT COUNT(*) FROM product p WHERE p.stallid = s.stallid) AS productcount, " +
                "(SELECT COUNT(*) FROM preorder o WHERE o.stallid = s.stallid) AS ordercount, " +
                "(SELECT COUNT(*) FROM preorder o WHERE o.stallid = s.stallid " +
                "   AND o.orderstatus IN ('In Progress', 'Ready for Pickup')) AS openordercount " +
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

    // One stall with its vendor's name and contact number
    public Stall findById(Connection conn, int stallId) throws SQLException {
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

    // Stalls that have at least one orderable product (catalog filter, UI-04)
    public List<Stall> findCatalogStalls(Connection conn) throws SQLException {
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

    // excludeStallId = 0 for a new stall, or the stall being edited
    public boolean isNameTaken(Connection conn, String stallName, int excludeStallId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM stall WHERE stallname = ? AND stallid <> ?")) {
            ps.setString(1, stallName);
            ps.setInt(2, excludeStallId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void add(Connection conn, int vendorId, String name, String address, LocalTime open, LocalTime close)
            throws SQLException {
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

    public void update(Connection conn, int stallId, int vendorId, String name, String address,
                       LocalTime open, LocalTime close) throws SQLException {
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

    // Closing is refused while the stall has open orders (BR-04); returns false if nothing was closed
    public boolean close(Connection conn, int stallId, int vendorId) throws SQLException {
        String sql = "UPDATE stall SET isactive = 0 WHERE stallid = ? AND vendorid = ? " +
                "AND NOT EXISTS (SELECT 1 FROM preorder WHERE stallid = ? " +
                "                AND orderstatus IN ('In Progress', 'Ready for Pickup'))";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, stallId);
            ps.setInt(2, vendorId);
            ps.setInt(3, stallId);
            return ps.executeUpdate() > 0;
        }
    }

    public void reopen(Connection conn, int stallId, int vendorId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE stall SET isactive = 1 WHERE stallid = ? AND vendorid = ?")) {
            ps.setInt(1, stallId);
            ps.setInt(2, vendorId);
            ps.executeUpdate();
        }
    }

    // Only for a stall with no products and no orders; the foreign keys (RESTRICT) also block it otherwise
    public void delete(Connection conn, int stallId, int vendorId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM stall WHERE stallid = ? AND vendorid = ?")) {
            ps.setInt(1, stallId);
            ps.setInt(2, vendorId);
            ps.executeUpdate();
        }
    }

    private Stall readStall(ResultSet rs) throws SQLException {
        return new Stall(
                rs.getInt("stallid"),
                rs.getString("stallname"),
                rs.getString("stalladdress"),
                rs.getObject("opentime", LocalTime.class),
                rs.getObject("closetime", LocalTime.class),
                rs.getInt("isactive") == 1,
                rs.getInt("vendorid"));
    }
}
