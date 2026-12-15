package bigherosix.pasalubong.dao;

/**
 * @author Mharc Khevin B. Nones
 * Main Contributor for re-coding the StallDAO
 */

import bigherosix.pasalubong.config.DBConnection;
import bigherosix.pasalubong.model.Stall;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Data access methods for the stall table. */
public class StallDAO {

    // [R] stall, product, preorder: the vendor's stalls with counts from subqueries
    public List<Stall> findByVendor(int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT s.*, "
                + "(SELECT COUNT(*) FROM product p WHERE p.stallid = s.stallid) AS productcount, "
                + "(SELECT COUNT(*) FROM preorder o WHERE o.stallid = s.stallid) AS ordercount, "
                + "(SELECT COUNT(*) FROM preorder o WHERE o.stallid = s.stallid "
                + "    AND o.orderstatus IN ('In Progress', 'Ready for Pickup')) AS openordercount "
                + "FROM stall s WHERE s.vendorid = ? ORDER BY s.stallname";
        List<Stall> stalls = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Stall s = readStall(rs);
                    s.setProductCount(rs.getInt("productcount"));
                    s.setOrderCount(rs.getInt("ordercount"));
                    s.setOpenOrderCount(rs.getInt("openordercount"));
                    stalls.add(s);
                }
            }
        }
        return stalls;
    }

    // [R] stall
    public Stall findById(int stallId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT * FROM stall WHERE stallid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, stallId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return readStall(rs);
                }
            }
        }
        return null;
    }

    // [R] stall: true if another stall already has this name (use stallId 0 for a new stall)
    public boolean isNameUsed(String stallName, int stallId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT COUNT(*) FROM stall WHERE stallname = ? AND stallid <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, stallName);
            ps.setInt(2, stallId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    // [C] stall
    public void add(Stall s) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "INSERT INTO stall (stallname, stalladdress, opentime, closetime, isactive, vendorid) "
                + "VALUES (?, ?, ?, ?, 1, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, s.getStallName());
            ps.setString(2, s.getStallAddress());
            ps.setObject(3, s.getOpenTime());
            ps.setObject(4, s.getCloseTime());
            ps.setInt(5, s.getVendorId());
            ps.executeUpdate();
        }
    }

    // [R] preorder: open orders of the stall whose pick-up time is outside the given hours
    public int countOrdersOutsideHours(int stallId, LocalTime open, LocalTime close) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT COUNT(*) FROM preorder "
                + "WHERE stallid = ? AND orderstatus IN ('In Progress', 'Ready for Pickup') "
                + "AND (DATE_FORMAT(pickupdatetime, '%H:%i:%s') < ? "
                + "     OR DATE_FORMAT(pickupdatetime, '%H:%i:%s') > ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, stallId);
            ps.setObject(2, open);
            ps.setObject(3, close);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // [U] stall: name, address and hours of one of the vendor's stalls.
    // Nothing changes if an open order's pick-up time would fall outside the new hours.
    // Returns false if the stall was not updated.
    public boolean update(Stall s) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE stall SET stallname = ?, stalladdress = ?, opentime = ?, closetime = ? "
                + "WHERE stallid = ? AND vendorid = ? "
                + "AND NOT EXISTS (SELECT * FROM preorder o WHERE o.stallid = ? "
                + "    AND o.orderstatus IN ('In Progress', 'Ready for Pickup') "
                + "    AND (DATE_FORMAT(o.pickupdatetime, '%H:%i:%s') < ? "
                + "         OR DATE_FORMAT(o.pickupdatetime, '%H:%i:%s') > ?))";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, s.getStallName());
            ps.setString(2, s.getStallAddress());
            ps.setObject(3, s.getOpenTime());
            ps.setObject(4, s.getCloseTime());
            ps.setInt(5, s.getStallId());
            ps.setInt(6, s.getVendorId());
            ps.setInt(7, s.getStallId());
            ps.setObject(8, s.getOpenTime());
            ps.setObject(9, s.getCloseTime());
            return ps.executeUpdate() == 1;
        }
    }

    // [U] stall.isactive = 0: close one of the vendor's stalls, only if it has no open orders.
    // Returns false if the stall was not closed.
    public boolean close(int stallId, int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE stall SET isactive = 0 "
                + "WHERE stallid = ? AND vendorid = ? "
                + "AND NOT EXISTS (SELECT * FROM preorder o WHERE o.stallid = ? "
                + "    AND o.orderstatus IN ('In Progress', 'Ready for Pickup'))";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, stallId);
            ps.setInt(2, vendorId);
            ps.setInt(3, stallId);
            return ps.executeUpdate() == 1;
        }
    }

    // [U] stall.isactive = 1: reopen one of the vendor's stalls
    public boolean reopen(int stallId, int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE stall SET isactive = 1 WHERE stallid = ? AND vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, stallId);
            ps.setInt(2, vendorId);
            return ps.executeUpdate() == 1;
        }
    }

    // [D] stall: one of the vendor's stalls. The foreign keys from product and preorder
    // (ON DELETE RESTRICT) refuse the delete if the stall has products or orders.
    public boolean delete(int stallId, int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "DELETE FROM stall WHERE stallid = ? AND vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, stallId);
            ps.setInt(2, vendorId);
            return ps.executeUpdate() == 1;
        }
    }

    private Stall readStall(ResultSet rs) throws SQLException {
        Stall s = new Stall();
        s.setStallId(rs.getInt("stallid"));
        s.setStallName(rs.getString("stallname"));
        s.setStallAddress(rs.getString("stalladdress"));
        s.setOpenTime(rs.getObject("opentime", LocalTime.class));
        s.setCloseTime(rs.getObject("closetime", LocalTime.class));
        s.setActive(rs.getInt("isactive") == 1);
        s.setVendorId(rs.getInt("vendorid"));
        return s;
    }
}
