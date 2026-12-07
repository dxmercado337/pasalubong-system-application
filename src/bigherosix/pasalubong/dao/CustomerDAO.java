package bigherosix.pasalubong.dao;

import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.util.PasswordUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

// customer table (UI-01, UI-02, UI-09)
public class CustomerDAO {

    private static final String SELECT_CUSTOMER =
            "SELECT customerid, fullname, email, contactno, dateregistered FROM customer ";

    // Returns null when the email or the password is wrong; the caller cannot tell which
    public Customer logIn(Connection conn, String email, String password) throws SQLException {
        String sql = SELECT_CUSTOMER + "WHERE email = ? AND passwordhash = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, PasswordUtil.hash(password));
            return readOne(ps);
        }
    }

    public Customer findById(Connection conn, int customerId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT_CUSTOMER + "WHERE customerid = ?")) {
            ps.setInt(1, customerId);
            return readOne(ps);
        }
    }

    // excludeCustomerId = 0 for a new account, or the logged-in customer when editing
    public boolean isEmailTaken(Connection conn, String email, int excludeCustomerId) throws SQLException {
        return exists(conn, "SELECT 1 FROM customer WHERE email = ? AND customerid <> ?", email, excludeCustomerId);
    }

    public boolean isContactNoTaken(Connection conn, String contactNo, int excludeCustomerId) throws SQLException {
        return exists(conn, "SELECT 1 FROM customer WHERE contactno = ? AND customerid <> ?", contactNo, excludeCustomerId);
    }

    public void register(Connection conn, String fullName, String email, String password, String contactNo)
            throws SQLException {
        String sql = "INSERT INTO customer (fullname, email, passwordhash, contactno, dateregistered) " +
                "VALUES (?, ?, ?, ?, NOW())";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, email);
            ps.setString(3, PasswordUtil.hash(password));
            ps.setString(4, contactNo);
            ps.executeUpdate();
        }
    }

    public void updateProfile(Connection conn, int customerId, String fullName, String email, String contactNo)
            throws SQLException {
        String sql = "UPDATE customer SET fullname = ?, email = ?, contactno = ? WHERE customerid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, email);
            ps.setString(3, contactNo);
            ps.setInt(4, customerId);
            ps.executeUpdate();
        }
    }

    public boolean isPasswordCorrect(Connection conn, int customerId, String password) throws SQLException {
        String sql = "SELECT 1 FROM customer WHERE customerid = ? AND passwordhash = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ps.setString(2, PasswordUtil.hash(password));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void changePassword(Connection conn, int customerId, String newPassword) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE customer SET passwordhash = ? WHERE customerid = ?")) {
            ps.setString(1, PasswordUtil.hash(newPassword));
            ps.setInt(2, customerId);
            ps.executeUpdate();
        }
    }

    public boolean hasOrders(Connection conn, int customerId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM preorder WHERE customerid = ? LIMIT 1")) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // Only for a customer with no orders; the foreign key (RESTRICT) also blocks it otherwise
    public void delete(Connection conn, int customerId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM customer WHERE customerid = ?")) {
            ps.setInt(1, customerId);
            ps.executeUpdate();
        }
    }

    private boolean exists(Connection conn, String sql, String value, int excludeId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, value);
            ps.setInt(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Customer readOne(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return null;
            }
            return new Customer(
                    rs.getInt("customerid"),
                    rs.getString("fullname"),
                    rs.getString("email"),
                    rs.getString("contactno"),
                    rs.getObject("dateregistered", LocalDateTime.class));
        }
    }
}
