package bigherosix.pasalubong.dao;

/**
 * @author Kaile Chemf S. Corpuz
 * Main Contributor for re-coding the ProductDAO
 */

import bigherosix.pasalubong.config.DBConnection;
import bigherosix.pasalubong.model.Category;
import bigherosix.pasalubong.model.Product;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Data access methods for the product and category tables. */
public class ProductDAO {

    // [R] category
    public List<Category> findCategories() throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT categoryid, categoryname FROM category ORDER BY categoryname";
        List<Category> categories = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                categories.add(new Category(rs.getInt("categoryid"), rs.getString("categoryname")));
            }
        }
        return categories;
    }

    // [R] vw_catalog: products a customer can order.
    // categoryId 0 means all categories; the keyword is matched with LIKE.
    public List<Product> findCatalog(int categoryId, String keyword) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql;
        if (categoryId == 0) {
            sql = "SELECT * FROM vw_catalog WHERE productname LIKE ? "
                    + "ORDER BY stallname, productname";
        } else {
            sql = "SELECT * FROM vw_catalog WHERE productname LIKE ? AND categoryid = ? "
                    + "ORDER BY stallname, productname";
        }
        List<Product> products = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "%" + keyword + "%");
            if (categoryId != 0) {
                ps.setInt(2, categoryId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Product p = new Product();
                    p.setProductId(rs.getInt("productid"));
                    p.setProductName(rs.getString("productname"));
                    p.setUnitPrice(rs.getBigDecimal("unitprice"));
                    p.setActive(true);
                    p.setStallId(rs.getInt("stallid"));
                    p.setStallName(rs.getString("stallname"));
                    p.setCategoryId(rs.getInt("categoryid"));
                    p.setCategoryName(rs.getString("categoryname"));
                    products.add(p);
                }
            }
        }
        return products;
    }

    // [R] product, stall, category, preorderdetail: all products of the vendor's stalls
    public List<Product> findByVendor(int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT p.*, s.stallname, c.categoryname, "
                + "(SELECT COUNT(*) FROM preorderdetail d WHERE d.productid = p.productid) AS ordercount "
                + "FROM product p "
                + "JOIN stall s ON s.stallid = p.stallid "
                + "JOIN category c ON c.categoryid = p.categoryid "
                + "WHERE s.vendorid = ? "
                + "ORDER BY s.stallname, p.productname";
        List<Product> products = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Product p = new Product();
                    p.setProductId(rs.getInt("productid"));
                    p.setProductName(rs.getString("productname"));
                    p.setUnitPrice(rs.getBigDecimal("unitprice"));
                    p.setActive(rs.getInt("isactive") == 1);
                    p.setStallId(rs.getInt("stallid"));
                    p.setStallName(rs.getString("stallname"));
                    p.setCategoryId(rs.getInt("categoryid"));
                    p.setCategoryName(rs.getString("categoryname"));
                    p.setOrderCount(rs.getInt("ordercount"));
                    products.add(p);
                }
            }
        }
        return products;
    }

    // [R] product: true if the stall already sells another product with this name
    // (use productId 0 for a new product)
    public boolean isNameUsed(String productName, int stallId, int productId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT COUNT(*) FROM product WHERE productname = ? AND stallid = ? AND productid <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, productName);
            ps.setInt(2, stallId);
            ps.setInt(3, productId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    // [R] preorderdetail, preorder: open orders that contain the product
    public int countOpenOrdersWith(int productId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT COUNT(*) FROM preorderdetail d "
                + "JOIN preorder o ON o.preorderid = d.preorderid "
                + "WHERE d.productid = ? AND o.orderstatus IN ('In Progress', 'Ready for Pickup')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // [C] product (INSERT ... SELECT, Module 8b): the row is only added if the stall
    // belongs to the vendor and is open. Returns false if nothing was added.
    public boolean add(Product p, int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "INSERT INTO product (productname, unitprice, isactive, stallid, categoryid) "
                + "SELECT ?, ?, 1, stallid, ? FROM stall "
                + "WHERE stallid = ? AND vendorid = ? AND isactive = 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getProductName());
            ps.setBigDecimal(2, p.getUnitPrice());
            ps.setInt(3, p.getCategoryId());
            ps.setInt(4, p.getStallId());
            ps.setInt(5, vendorId);
            return ps.executeUpdate() == 1;
        }
    }

    // [U] product: name, price and category of one of the vendor's products
    // (old orders keep their unitpriceatorder). Returns false if nothing was updated.
    public boolean update(Product p, int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE product SET productname = ?, unitprice = ?, categoryid = ? "
                + "WHERE productid = ? AND stallid IN (SELECT stallid FROM stall WHERE vendorid = ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getProductName());
            ps.setBigDecimal(2, p.getUnitPrice());
            ps.setInt(3, p.getCategoryId());
            ps.setInt(4, p.getProductId());
            ps.setInt(5, vendorId);
            return ps.executeUpdate() == 1;
        }
    }

    // [U] product.isactive: activate (1) or deactivate (0) one of the vendor's products
    public boolean setActive(int productId, boolean active, int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE product SET isactive = ? "
                + "WHERE productid = ? AND stallid IN (SELECT stallid FROM stall WHERE vendorid = ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, active ? 1 : 0);
            ps.setInt(2, productId);
            ps.setInt(3, vendorId);
            return ps.executeUpdate() == 1;
        }
    }

    // [D] product: one of the vendor's products. The foreign key from preorderdetail
    // (ON DELETE RESTRICT) refuses the delete if the product was ever ordered.
    public boolean delete(int productId, int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "DELETE FROM product "
                + "WHERE productid = ? AND stallid IN (SELECT stallid FROM stall WHERE vendorid = ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ps.setInt(2, vendorId);
            return ps.executeUpdate() == 1;
        }
    }
}
