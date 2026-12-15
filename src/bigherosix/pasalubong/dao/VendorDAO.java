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

    // Checks the email and password against the vendor table.
    // Returns the matching Vendor, or null if the email or password is wrong.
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

    // Looks up a single vendor using their unique vendor ID.
    // Returns the Vendor, or null if no vendor has that ID.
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

    // Returns true if ANOTHER vendor already uses this email or contact number.
    // Pass vendorId 0 when registering, or the vendor's own ID when editing a profile.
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

    // Inserts a new vendor account with the registration date set to NOW().
    // The account starts as 'Ongoing Verification' until an admin approves it.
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

    // Updates the owner name, email and contact number of an existing vendor.
    // The vendor is found by vendorId; the password and status are left unchanged.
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

    // Replaces the vendor's password with the new one.
    // Only the password column is changed; all other profile details stay the same.
    public void changePassword(int vendorId, String newPassword) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE vendor SET password = ? WHERE vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPassword);
            ps.setInt(2, vendorId);
            ps.executeUpdate();
        }
    }

    // Counts how many stalls are owned by the given vendor.
    // Used to check if the vendor can be safely deleted (0 stalls = allowed).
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

    // Permanently removes the vendor record from the database.
    // Only call this when countStalls() returns 0, so no stall is left without an owner.
    public void delete(int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "DELETE FROM vendor WHERE vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
            ps.executeUpdate();
        }
    }

    // Helper: converts the current row of a ResultSet into a Vendor object.
    // Reads every vendor column, including the registered and approved timestamps.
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
