package bigherosix.pasalubong.dao;

import bigherosix.pasalubong.config.DBConnection;
import bigherosix.pasalubong.model.Vendor;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

// Data access object for the vendor table (UI-01, UI-02, UI-10, UI-14).
// Passwords are hashed by the database with SHA2(password, 256), as in CustomerDAO.
public class VendorDAO {

    private static final String SELECT_VENDOR =
            "SELECT vendorid, ownername, email, contactno, accountstatus, dateregistered, dateapproved FROM vendor ";

    // [R] vendor. Returns null when the email or the password is wrong.
    public Vendor logIn(String email, String password) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = SELECT_VENDOR + "WHERE email = ? AND passwordhash = SHA2(?, 256)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, password);
            return readOne(ps);
        }
    }

    // [R] vendor
    public Vendor findById(int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(SELECT_VENDOR + "WHERE vendorid = ?")) {
            ps.setInt(1, vendorId);
            return readOne(ps);
        }
    }

    // [R] vendor: the alternate keys email and contactno must stay unique.
    // excludeVendorId = 0 for a new account, or the logged-in vendor when editing.
    public boolean isEmailTaken(String email, int excludeVendorId) throws SQLException {
        return exists("SELECT vendorid FROM vendor WHERE email = ? AND vendorid <> ?", email, excludeVendorId);
    }

    public boolean isContactNoTaken(String contactNo, int excludeVendorId) throws SQLException {
        return exists("SELECT vendorid FROM vendor WHERE contactno = ? AND vendorid <> ?", contactNo, excludeVendorId);
    }

    // [C] vendor. vendorid is AUTO_INCREMENT; a new vendor waits for verification.
    public void register(String ownerName, String email, String password, String contactNo) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "INSERT INTO vendor (ownername, email, passwordhash, contactno, accountstatus, dateregistered) " +
                "VALUES (?, ?, SHA2(?, 256), ?, 'Ongoing Verification', NOW())";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ownerName);
            ps.setString(2, email);
            ps.setString(3, password);
            ps.setString(4, contactNo);
            ps.executeUpdate();
        }
    }

    // [U] vendor (ownername, email, contactno)
    public void updateProfile(int vendorId, String ownerName, String email, String contactNo) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE vendor SET ownername = ?, email = ?, contactno = ? WHERE vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ownerName);
            ps.setString(2, email);
            ps.setString(3, contactNo);
            ps.setInt(4, vendorId);
            ps.executeUpdate();
        }
    }

    // [R] vendor
    public boolean isPasswordCorrect(int vendorId, String password) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT vendorid FROM vendor WHERE vendorid = ? AND passwordhash = SHA2(?, 256)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // [U] vendor (passwordhash)
    public void changePassword(int vendorId, String newPassword) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE vendor SET passwordhash = SHA2(?, 256) WHERE vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPassword);
            ps.setInt(2, vendorId);
            ps.executeUpdate();
        }
    }

    // [U] vendor (accountstatus, dateapproved) through the stored procedure sp_verify_vendor.
    // decision is 'Verified' or 'Rejected'; the procedure refuses anything else with a SIGNAL message.
    public void verify(int vendorId, String decision) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (CallableStatement cs = conn.prepareCall("{CALL sp_verify_vendor(?, ?)}")) {
            cs.setInt(1, vendorId);
            cs.setString(2, decision);
            cs.execute();
        }
    }

    // [R] stall
    public boolean hasStalls(int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM stall WHERE vendorid = ?")) {
            ps.setInt(1, vendorId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    // [D] vendor. Only for a vendor with no stalls: fk_stall_vendor (ON DELETE RESTRICT)
    // also refuses it otherwise.
    public void delete(int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM vendor WHERE vendorid = ?")) {
            ps.setInt(1, vendorId);
            ps.executeUpdate();
        }
    }

    private boolean exists(String sql, String value, int excludeId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, value);
            ps.setInt(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Vendor readOne(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return null;
            }
            Vendor vendor = new Vendor();
            vendor.setVendorId(rs.getInt("vendorid"));
            vendor.setOwnerName(rs.getString("ownername"));
            vendor.setEmail(rs.getString("email"));
            vendor.setContactNo(rs.getString("contactno"));
            vendor.setAccountStatus(rs.getString("accountstatus"));
            vendor.setDateRegistered(rs.getObject("dateregistered", LocalDateTime.class));
            vendor.setDateApproved(rs.getObject("dateapproved", LocalDateTime.class));
            return vendor;
        }
    }
}
