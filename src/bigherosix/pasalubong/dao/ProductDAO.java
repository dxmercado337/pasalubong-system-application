package bigherosix.pasalubong.dao;

import bigherosix.pasalubong.config.DBConnection;
import bigherosix.pasalubong.model.Category;
import bigherosix.pasalubong.model.Product;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// Data access object for the product and category tables and the vw_catalog view
// (UI-04, UI-05, UI-07, UI-12)
public class ProductDAO {

    // [R] vw_catalog: products a customer may order (active product, active stall, Verified vendor).
    // Each search option may be null, meaning "any": (? IS NULL OR column = ?).
    private static final String SELECT_CATALOG =
            "SELECT productid, productname, unitprice, categoryid, categoryname, stallid, stallname " +
            "FROM vw_catalog " +
            "WHERE (? IS NULL OR categoryid = ?) " +
            "AND (? IS NULL OR stalladdress LIKE CONCAT('%', ?, '%')) " +
            "AND (? IS NULL OR stallid = ?) " +
            "AND (? IS NULL OR productname LIKE CONCAT('%', ?, '%')) " +
            "AND (? IS NULL OR unitprice <= ?) " +
            "ORDER BY stallname, productname";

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

    // [R] vw_catalog. town is matched against the stall address, e.g. "..., La Trinidad, 2601 Benguet".
    public List<Product> findCatalog(Integer categoryId, String town, Integer stallId, String keyword,
                                     BigDecimal maxPrice) throws SQLException {
        Connection conn = DBConnection.getConnection();
        List<Product> products = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(SELECT_CATALOG)) {
            ps.setObject(1, categoryId);
            ps.setObject(2, categoryId);
            ps.setString(3, town);
            ps.setString(4, town);
            ps.setObject(5, stallId);
            ps.setObject(6, stallId);
            ps.setString(7, keyword);
            ps.setString(8, keyword);
            ps.setBigDecimal(9, maxPrice);
            ps.setBigDecimal(10, maxPrice);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(readCatalogProduct(rs));
                }
            }
        }
        return products;
    }

    // [R] vw_catalog: re-reads one product; null if it can no longer be ordered
    public Product findCatalogProduct(int productId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT productid, productname, unitprice, categoryid, categoryname, stallid, stallname " +
                "FROM vw_catalog WHERE productid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? readCatalogProduct(rs) : null;
            }
        }
    }

    // [R] product, category, stall: a vendor's products (UI-12).
    // stallId and active are optional (null = any).
    public List<Product> findByVendor(int vendorId, Integer stallId, Boolean active) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT p.productid, p.productname, p.unitprice, p.isactive, p.categoryid, c.categoryname, " +
                "p.stallid, s.stallname " +
                "FROM product p " +
                "JOIN category c ON c.categoryid = p.categoryid " +
                "JOIN stall s ON s.stallid = p.stallid " +
                "WHERE s.vendorid = ? " +
                "AND (? IS NULL OR p.stallid = ?) " +
                "AND (? IS NULL OR p.isactive = ?) " +
                "ORDER BY s.stallname, p.productname";
        Integer activeValue = null;
        if (active != null) {
            activeValue = active ? 1 : 0;
        }
        List<Product> products = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
            ps.setObject(2, stallId);
            ps.setObject(3, stallId);
            ps.setObject(4, activeValue);
            ps.setObject(5, activeValue);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Product product = readCatalogProduct(rs);
                    product.setActive(rs.getInt("isactive") == 1);
                    products.add(product);
                }
            }
        }
        return products;
    }

    // [R] product: (stallid, productname) is an alternate key.
    // excludeProductId = 0 for a new product, or the product being edited.
    public boolean isNameTaken(int stallId, String productName, int excludeProductId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT productid FROM product WHERE stallid = ? AND productname = ? AND productid <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, stallId);
            ps.setString(2, productName);
            ps.setInt(3, excludeProductId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // [C] product. productid is AUTO_INCREMENT.
    public void add(int stallId, String name, BigDecimal price, int categoryId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "INSERT INTO product (productname, unitprice, isactive, stallid, categoryid) VALUES (?, ?, 1, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setBigDecimal(2, price);
            ps.setInt(3, stallId);
            ps.setInt(4, categoryId);
            ps.executeUpdate();
        }
    }

    // [U] product (productname, unitprice, categoryid), only in the vendor's own stalls.
    // A price change only affects new orders: existing line items keep unitpriceatorder.
    public void update(int productId, int vendorId, String name, BigDecimal price, int categoryId)
            throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE product SET productname = ?, unitprice = ?, categoryid = ? " +
                "WHERE productid = ? AND stallid IN (SELECT stallid FROM stall WHERE vendorid = ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setBigDecimal(2, price);
            ps.setInt(3, categoryId);
            ps.setInt(4, productId);
            ps.setInt(5, vendorId);
            ps.executeUpdate();
        }
    }

    // [U] product (isactive), only in the vendor's own stalls
    public void setActive(int productId, int vendorId, boolean active) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "UPDATE product SET isactive = ? " +
                "WHERE productid = ? AND stallid IN (SELECT stallid FROM stall WHERE vendorid = ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, active ? 1 : 0);
            ps.setInt(2, productId);
            ps.setInt(3, vendorId);
            ps.executeUpdate();
        }
    }

    // [R] preorderdetail
    public boolean wasOrdered(int productId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT COUNT(*) FROM preorderdetail WHERE productid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    // [R] preorderdetail, preorder: open orders that include this product
    public int countOpenOrdersWith(int productId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "SELECT COUNT(*) FROM preorderdetail d JOIN preorder o ON o.preorderid = d.preorderid " +
                "WHERE d.productid = ? AND o.orderstatus IN ('In Progress', 'Ready for Pickup')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    // [D] product, only in the vendor's own stalls. Only for a product that was never ordered:
    // fk_detail_product (ON DELETE RESTRICT) also refuses it otherwise.
    public void delete(int productId, int vendorId) throws SQLException {
        Connection conn = DBConnection.getConnection();
        String sql = "DELETE FROM product " +
                "WHERE productid = ? AND stallid IN (SELECT stallid FROM stall WHERE vendorid = ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ps.setInt(2, vendorId);
            ps.executeUpdate();
        }
    }

    // Catalog rows are always active; findByVendor sets the real isactive value afterwards
    private Product readCatalogProduct(ResultSet rs) throws SQLException {
        Product product = new Product();
        product.setProductId(rs.getInt("productid"));
        product.setProductName(rs.getString("productname"));
        product.setUnitPrice(rs.getBigDecimal("unitprice"));
        product.setActive(true);
        product.setCategoryId(rs.getInt("categoryid"));
        product.setCategoryName(rs.getString("categoryname"));
        product.setStallId(rs.getInt("stallid"));
        product.setStallName(rs.getString("stallname"));
        return product;
    }
}
