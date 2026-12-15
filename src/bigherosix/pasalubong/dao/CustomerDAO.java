package bigherosix.pasalubong.dao;

import bigherosix.pasalubong.config.DBConnection;
import bigherosix.pasalubong.model.Customer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
/**
 *     @author Kim Jerald G. Mendoza
 *     Data access methods for the customer table. */
public class CustomerDAO {

    /**
     * This method reads and finds the customer whose email AND password hash both match what was typed in the boxes
     */
    public Customer logIn(String email, String password) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT * FROM customer WHERE email = ? AND password = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return readCustomer(rs);
                }
            }
        }
        return null;
    }

    /**
     * This method reads ands loads one customer by their ID.
     * This is also where we load the customers information and details.
     */
    public Customer findById(int customerId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT * FROM customer WHERE customerid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return readCustomer(rs);
                }
            }
        }
        return null;
    }

    /**
     * This method reads and checks if the email or contact number is already used by a different customer.
     * The customer's own ID is skipped so they can keep their own details when updating.
     */
    public boolean isEmailOrContactUsed(String email, String contactNo, int customerId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT COUNT(*) FROM customer "
                + "WHERE (email = ? OR contactno = ?) AND customerid <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, contactNo);
            ps.setInt(3, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    /**
     * This method creates a new customer row.
     * The date registered is set to the current date and time.
     */
    public void register(Customer c) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "INSERT INTO customer (fullname, email, password, contactno, dateregistered) "
                + "VALUES (?, ?, ?, ?, NOW())";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, c.getFullName());
            ps.setString(2, c.getEmail());
            ps.setString(3, c.getPassword());
            ps.setString(4, c.getContactNo());
            ps.executeUpdate();
        }
    }

    /**
     * This method updates the customer's name, email and contact number.
     */
    public void updateProfile(Customer c) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE customer SET fullname = ?, email = ?, contactno = ? WHERE customerid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, c.getFullName());
            ps.setString(2, c.getEmail());
            ps.setString(3, c.getContactNo());
            ps.setInt(4, c.getCustomerId());
            ps.executeUpdate();
        }
    }

    /**
     * This method changes the customer's password to the new one.
     */
    public void changePassword(int customerId, String newPassword) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE customer SET password = ? WHERE customerid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPassword);
            ps.setInt(2, customerId);
            ps.executeUpdate();
        }
    }

    /**
     * This method reads and  counts how many pre-orders the customer has.
     */
    public int countOrders(int customerId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT COUNT(*) FROM preorder WHERE customerid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /**
     * This method deletes the customer's account.
     * This is only called when the customer has no orders.
     */
    public void delete(int customerId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "DELETE FROM customer WHERE customerid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            ps.executeUpdate();
        }
    }

    /**
     * This method turns the current row of the result into a Customer object so the other methods can return it.
     */
    private Customer readCustomer(ResultSet rs) throws SQLException {
        Customer c = new Customer();
        c.setCustomerId(rs.getInt("customerid"));
        c.setFullName(rs.getString("fullname"));
        c.setEmail(rs.getString("email"));
        c.setPassword(rs.getString("password"));
        c.setContactNo(rs.getString("contactno"));
        c.setDateRegistered(rs.getObject("dateregistered", LocalDateTime.class));
        return c;
    }
}
