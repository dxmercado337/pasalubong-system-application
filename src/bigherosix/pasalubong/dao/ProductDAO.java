package bigherosix.pasalubong.dao;

import bigherosix.pasalubong.model.Category;
import bigherosix.pasalubong.model.Product;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// product and category tables, and the vw_catalog view (UI-04, UI-05, UI-07, UI-12)
public class ProductDAO {

    private static final String SELECT_CATALOG =
            "SELECT productid, productname, unitprice, categoryid, categoryname, stallid, stallname FROM vw_catalog ";

    public List<Category> findCategories(Connection conn) throws SQLException {
        List<Category> categories = new ArrayList<>();
        String sql = "SELECT categoryid, categoryname FROM category ORDER BY categoryname";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                categories.add(new Category(rs.getInt("categoryid"), rs.getString("categoryname")));
            }
        }
        return categories;
    }

    // Orderable products only (vw_catalog); every filter that is null is skipped
    public List<Product> findCatalog(Connection conn, Integer categoryId, String town, Integer stallId,
                                     String keyword, BigDecimal maxPrice) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_CATALOG + "WHERE 1 = 1");
        List<Object> params = new ArrayList<>();
        if (categoryId != null) {
            sql.append(" AND categoryid = ?");
            params.add(categoryId);
        }
        if (town != null) {
            // The town is part of the stall address, e.g. "..., La Trinidad, 2601 Benguet"
            sql.append(" AND stalladdress LIKE ?");
            params.add("%" + town + "%");
        }
        if (stallId != null) {
            sql.append(" AND stallid = ?");
            params.add(stallId);
        }
        if (keyword != null) {
            sql.append(" AND productname LIKE ?");
            params.add("%" + keyword + "%");
        }
        if (maxPrice != null) {
            sql.append(" AND unitprice <= ?");
            params.add(maxPrice);
        }
        sql.append(" ORDER BY stallname, productname");

        List<Product> products = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(readCatalogProduct(rs));
                }
            }
        }
        return products;
    }

    // Re-reads one product from vw_catalog; null if it can no longer be ordered
    public Product findCatalogProduct(Connection conn, int productId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT_CATALOG + "WHERE productid = ?")) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? readCatalogProduct(rs) : null;
            }
        }
    }

    // A vendor's products (UI-12); stallId and active are optional filters
    public List<Product> findByVendor(Connection conn, int vendorId, Integer stallId, Boolean active)
            throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT p.productid, p.productname, p.unitprice, p.isactive, p.categoryid, c.categoryname, " +
                "p.stallid, s.stallname " +
                "FROM product p " +
                "JOIN category c ON c.categoryid = p.categoryid " +
                "JOIN stall s ON s.stallid = p.stallid " +
                "WHERE s.vendorid = ?");
        if (stallId != null) {
            sql.append(" AND p.stallid = ?");
        }
        if (active != null) {
            sql.append(" AND p.isactive = ?");
        }
        sql.append(" ORDER BY s.stallname, p.productname");

        List<Product> products = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int index = 1;
            ps.setInt(index++, vendorId);
            if (stallId != null) {
                ps.setInt(index++, stallId);
            }
            if (active != null) {
                ps.setInt(index, active ? 1 : 0);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(new Product(
                            rs.getInt("productid"),
                            rs.getString("productname"),
                            rs.getBigDecimal("unitprice"),
                            rs.getInt("isactive") == 1,
                            rs.getInt("categoryid"),
                            rs.getString("categoryname"),
                            rs.getInt("stallid"),
                            rs.getString("stallname")));
                }
            }
        }
        return products;
    }

    // excludeProductId = 0 for a new product, or the product being edited
    public boolean isNameTaken(Connection conn, int stallId, String productName, int excludeProductId)
            throws SQLException {
        String sql = "SELECT 1 FROM product WHERE stallid = ? AND productname = ? AND productid <> ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, stallId);
            ps.setString(2, productName);
            ps.setInt(3, excludeProductId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public void add(Connection conn, int stallId, String name, BigDecimal price, int categoryId)
            throws SQLException {
        String sql = "INSERT INTO product (productname, unitprice, isactive, stallid, categoryid) VALUES (?, ?, 1, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setBigDecimal(2, price);
            ps.setInt(3, stallId);
            ps.setInt(4, categoryId);
            ps.executeUpdate();
        }
    }

    // A price change only affects new orders: existing line items keep unitpriceatorder
    public void update(Connection conn, int productId, int vendorId, String name, BigDecimal price, int categoryId)
            throws SQLException {
        String sql = "UPDATE product p JOIN stall s ON s.stallid = p.stallid " +
                "SET p.productname = ?, p.unitprice = ?, p.categoryid = ? " +
                "WHERE p.productid = ? AND s.vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setBigDecimal(2, price);
            ps.setInt(3, categoryId);
            ps.setInt(4, productId);
            ps.setInt(5, vendorId);
            ps.executeUpdate();
        }
    }

    public void setActive(Connection conn, int productId, int vendorId, boolean active) throws SQLException {
        String sql = "UPDATE product p JOIN stall s ON s.stallid = p.stallid SET p.isactive = ? " +
                "WHERE p.productid = ? AND s.vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, active ? 1 : 0);
            ps.setInt(2, productId);
            ps.setInt(3, vendorId);
            ps.executeUpdate();
        }
    }

    public boolean wasOrdered(Connection conn, int productId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM preorderdetail WHERE productid = ? LIMIT 1")) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int countOpenOrdersWith(Connection conn, int productId) throws SQLException {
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

    // Only for a product that was never ordered; the foreign key (RESTRICT) also blocks it otherwise
    public void delete(Connection conn, int productId, int vendorId) throws SQLException {
        String sql = "DELETE p FROM product p JOIN stall s ON s.stallid = p.stallid " +
                "WHERE p.productid = ? AND s.vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ps.setInt(2, vendorId);
            ps.executeUpdate();
        }
    }

    private Product readCatalogProduct(ResultSet rs) throws SQLException {
        return new Product(
                rs.getInt("productid"),
                rs.getString("productname"),
                rs.getBigDecimal("unitprice"),
                true,
                rs.getInt("categoryid"),
                rs.getString("categoryname"),
                rs.getInt("stallid"),
                rs.getString("stallname"));
    }
}
