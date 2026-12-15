package bigherosix.pasalubong.dao;

/**
 * @author Ahron John G. Sahagun
 * Main Contributor for the re-coding of VendorDAO
 */ 

import bigherosix.pasalubong.model.Vendor;
import bigherosix.pasalubong.util.PasswordUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

// Handles all database work for the vendor table (log in, register, update, delete, and checks).
//Every method receives an open Connection and runs one SQL query.
public class VendorDAO {

    // Shared start of every SELECT; passwordhash is left out so the hash is never loaded.
    private static final String SELECT_VENDOR =
            "SELECT vendorid, ownername, email, contactno, accountstatus, dateregistered, dateapproved FROM vendor ";

    // Checks email and password together; returns the Vendor, or null if either is wrong.
    // Returns null when the email or the password is wrong; the caller cannot tell which
    public Vendor logIn(Connection conn, String email, String password) throws SQLException {
        String sql = SELECT_VENDOR + "WHERE email = ? AND passwordhash = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, PasswordUtil.hash(password));
            return readOne(ps);
        }
    }

    // Finds one vendor by ID; returns null if no vendor has that ID.
    public Vendor findById(Connection conn, int vendorId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT_VENDOR + "WHERE vendorid = ?")) {
            ps.setInt(1, vendorId);
            return readOne(ps);
        }
    }

    // True if another vendor uses this email; pass 0 as excludeVendorId when registering.
    // excludeVendorId = 0 for a new account, or the logged-in vendor when editing
    public boolean isEmailTaken(Connection conn, String email, int excludeVendorId) throws SQLException {
        return exists(conn, "SELECT 1 FROM vendor WHERE email = ? AND vendorid <> ?", email, excludeVendorId);
    }

    // Same as isEmailTaken, but for the contact number.
    public boolean isContactNoTaken(Connection conn, String contactNo, int excludeVendorId) throws SQLException {
        return exists(conn, "SELECT 1 FROM vendor WHERE contactno = ? AND vendorid <> ?", contactNo, excludeVendorId);
    }

    // Creates an account with status "Ongoing Verification"; the password is saved as a hash.
    public void register(Connection conn, String ownerName, String email, String password, String contactNo)
            throws SQLException {
        String sql = "INSERT INTO vendor (ownername, email, passwordhash, contactno, accountstatus, dateregistered) " +
                "VALUES (?, ?, ?, ?, 'Ongoing Verification', NOW())";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ownerName);
            ps.setString(2, email);
            ps.setString(3, PasswordUtil.hash(password));
            ps.setString(4, contactNo);
            ps.executeUpdate();
        }
    }

    // Changes the name, email, and contact number of one vendor (not the password or status).
    public void updateProfile(Connection conn, int vendorId, String ownerName, String email, String contactNo)
            throws SQLException {
        String sql = "UPDATE vendor SET ownername = ?, email = ?, contactno = ? WHERE vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ownerName);
            ps.setString(2, email);
            ps.setString(3, contactNo);
            ps.setInt(4, vendorId);
            ps.executeUpdate();
        }
    }

    // True if the typed password matches the saved one; used to confirm the old password.
    public boolean isPasswordCorrect(Connection conn, int vendorId, String password) throws SQLException {
        String sql = "SELECT 1 FROM vendor WHERE vendorid = ? AND passwordhash = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
            ps.setString(2, PasswordUtil.hash(password));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // Replaces the saved password with the new one; only the hash is stored.
    public void changePassword(Connection conn, int vendorId, String newPassword) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE vendor SET passwordhash = ? WHERE vendorid = ?")) {
            ps.setString(1, PasswordUtil.hash(newPassword));
            ps.setInt(2, vendorId);
            ps.executeUpdate();
        }
    }

    // True if the vendor owns at least one stall; check this before delete.
    public boolean hasStalls(Connection conn, int vendorId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM stall WHERE vendorid = ? LIMIT 1")) {
            ps.setInt(1, vendorId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // Removes one vendor; blocked with a SQLException if the vendor still has stalls.
    // Only for a vendor with no stalls; the foreign key (RESTRICT) also blocks it otherwise
    public void delete(Connection conn, int vendorId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM vendor WHERE vendorid = ?")) {
            ps.setInt(1, vendorId);
            ps.executeUpdate();
        }
    }

    // Helper for the "taken" checks; true if at least one record (row) matches
    private boolean exists(Connection conn, String sql, String value, int excludeId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, value);
            ps.setInt(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // Helper that builds a Vendor from the first record (row) found, or null if none.
    private Vendor readOne(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return null;
            }
            return new Vendor(
                    rs.getInt("vendorid"),
                    rs.getString("ownername"),
                    rs.getString("email"),
                    rs.getString("contactno"),
                    rs.getString("accountstatus"),
                    rs.getObject("dateregistered", LocalDateTime.class),
                    rs.getObject("dateapproved", LocalDateTime.class));
        }
    }
}
