package bigherosix.pasalubong.dao;

/**
 * @author Mharc Khevin B. Nones
 * Main Contributor for re-coding the StallDAO
 */


import bigherosix.pasalubong.config.DBConnection;
import bigherosix.pasalubong.model.Stall;
import java.sql.*;
import java.time.*;
import java.util.*;


/** Data access methods for the stall table. */
public class StallDAO {



    // Fetches all stalls belonging to a specific vendor, sorted alphabetically. It uses SQL subqueries to attach three extra metrics to each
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


    //checks and return a stall by its id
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


    //  checks if another stall used a given name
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


    // adding new stall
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


    //counts on how many pre-orders for pick up by an time or day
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


    // update stalls and products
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


    //closes a stall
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

    //reopening a stall
    public boolean reopen(int stallId, int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE stall SET isactive = 1 WHERE stallid = ? AND vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, stallId);
            ps.setInt(2, vendorId);
            return ps.executeUpdate() == 1;
        }
    }


    //delete a stall if
    public boolean delete(int stallId, int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "DELETE FROM stall WHERE stallid = ? AND vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, stallId);
            ps.setInt(2, vendorId);
            return ps.executeUpdate() == 1;
        }
    }


    //A private mapper that extracts columns from a database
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
