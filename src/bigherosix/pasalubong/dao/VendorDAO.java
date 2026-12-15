package bigherosix.pasalubong.dao;

/**
 * @author Ahron John G. Sahagun
 * Main Contributor for the re-coding of VendorDAO
 */

import bigherosix.pasalubong.config.DBConnection;
import bigherosix.pasalubong.model.Vendor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

/** Data access methods for the vendor table. */
public class VendorDAO {

    // [R] vendor: returns the vendor, or null if the email or password is wrong
    public Vendor logIn(String email, String password) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT * FROM vendor WHERE email = ? AND password = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return readVendor(rs);
                }
            }
        }
        return null;
    }

    // [R] vendor
    public Vendor findById(int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT * FROM vendor WHERE vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return readVendor(rs);
                }
            }
        }
        return null;
    }

    // [R] vendor: true if another vendor already uses this email or contact number
    // (use vendorId 0 for a new account)
    public boolean isEmailOrContactUsed(String email, String contactNo, int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT COUNT(*) FROM vendor "
                + "WHERE (email = ? OR contactno = ?) AND vendorid <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, contactNo);
            ps.setInt(3, vendorId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    // [C] vendor (a new vendor waits for approval: accountstatus = 'Ongoing Verification')
    public void register(Vendor v) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "INSERT INTO vendor (ownername, email, password, contactno, accountstatus, dateregistered) "
                + "VALUES (?, ?, ?, ?, 'Ongoing Verification', NOW())";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, v.getOwnerName());
            ps.setString(2, v.getEmail());
            ps.setString(3, v.getPassword());
            ps.setString(4, v.getContactNo());
            ps.executeUpdate();
        }
    }

    // [U] vendor: name, email and contact number
    public void updateProfile(Vendor v) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE vendor SET ownername = ?, email = ?, contactno = ? WHERE vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, v.getOwnerName());
            ps.setString(2, v.getEmail());
            ps.setString(3, v.getContactNo());
            ps.setInt(4, v.getVendorId());
            ps.executeUpdate();
        }
    }

    // [U] vendor.password
    public void changePassword(int vendorId, String newPassword) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE vendor SET password = ? WHERE vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPassword);
            ps.setInt(2, vendorId);
            ps.executeUpdate();
        }
    }

    // [R] stall: how many stalls the vendor owns
    public int countStalls(int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT COUNT(*) FROM stall WHERE vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // [D] vendor (only called when the vendor owns no stalls)
    public void delete(int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "DELETE FROM vendor WHERE vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
            ps.executeUpdate();
        }
    }

    private Vendor readVendor(ResultSet rs) throws SQLException {
        Vendor v = new Vendor();
        v.setVendorId(rs.getInt("vendorid"));
        v.setOwnerName(rs.getString("ownername"));
        v.setEmail(rs.getString("email"));
        v.setPassword(rs.getString("password"));
        v.setContactNo(rs.getString("contactno"));
        v.setAccountStatus(rs.getString("accountstatus"));
        v.setDateRegistered(rs.getObject("dateregistered", LocalDateTime.class));
        v.setDateApproved(rs.getObject("dateapproved", LocalDateTime.class));
        return v;
    }
}
