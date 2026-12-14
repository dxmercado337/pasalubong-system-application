package bigherosix.pasalubong.dao;

import bigherosix.pasalubong.config.DBConnection;
import bigherosix.pasalubong.model.Customer;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

// Data access object for the customer table (UI-01, UI-02, UI-09).
// Passwords are never stored or compared as plain text: the database hashes them with
// SHA2(password, 256) and only the 64-character hash is kept in passwordhash.
public class CustomerDAO {

    private static final String SELECT_CUSTOMER =
            "SELECT customerid, fullname, email, contactno, dateregistered FROM customer ";

    // [R] customer. Returns null when the email or the password is wrong.
    public Customer logIn(String email, String password) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = SELECT_CUSTOMER + "WHERE email = ? AND passwordhash = SHA2(?, 256)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, password);
            return readOne(ps);
        }
    }

    // [R] customer
    public Customer findById(int customerId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(SELECT_CUSTOMER + "WHERE customerid = ?")) {
            ps.setInt(1, customerId);
            return readOne(ps);
        }
    }

    // [R] customer: the alternate keys email and contactno must stay unique.
    // excludeCustomerId = 0 for a new account, or the logged-in customer when editing.
    public boolean isEmailTaken(String email, int excludeCustomerId) throws SQLException {
        return exists("SELECT customerid FROM customer WHERE email = ? AND customerid <> ?", email, excludeCustomerId);
    }

    public boolean isContactNoTaken(String contactNo, int excludeCustomerId) throws SQLException {
        return exists("SELECT customerid FROM customer WHERE contactno = ? AND customerid <> ?",
                contactNo, excludeCustomerId);
    }

    // [C] customer. customerid is AUTO_INCREMENT.
    public void register(String fullName, String email, String password, String contactNo) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "INSERT INTO customer (fullname, email, passwordhash, contactno, dateregistered) " +
                "VALUES (?, ?, SHA2(?, 256), ?, NOW())";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, email);
            ps.setString(3, password);
            ps.setString(4, contactNo);
            ps.executeUpdate();
        }
    }

    // [U] customer (fullname, email, contactno)
    public void updateProfile(int customerId, String fullName, String email, String contactNo) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE customer SET fullname = ?, email = ?, contactno = ? WHERE customerid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, email);
            ps.setString(3, contactNo);
            ps.setInt(4, customerId);
            ps.executeUpdate();
        }
    }

    // [R] customer
    public boolean isPasswordCorrect(int customerId, String password) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT customerid FROM customer WHERE customerid = ? AND passwordhash = SHA2(?, 256)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // [U] customer (passwordhash)
    public void changePassword(int customerId, String newPassword) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE customer SET passwordhash = SHA2(?, 256) WHERE customerid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPassword);
            ps.setInt(2, customerId);
            ps.executeUpdate();
        }
    }

    // [R] preorder
    public boolean hasOrders(int customerId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM preorder WHERE customerid = ?")) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    // [D] customer. Only for a customer with no orders: fk_preorder_customer (ON DELETE RESTRICT)
    // also refuses it otherwise.
    public void delete(int customerId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM customer WHERE customerid = ?")) {
            ps.setInt(1, customerId);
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

    private Customer readOne(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return null;
            }
            Customer customer = new Customer();
            customer.setCustomerId(rs.getInt("customerid"));
            customer.setFullName(rs.getString("fullname"));
            customer.setEmail(rs.getString("email"));
            customer.setContactNo(rs.getString("contactno"));
            customer.setDateRegistered(rs.getObject("dateregistered", LocalDateTime.class));
            return customer;
        }
    }
}
