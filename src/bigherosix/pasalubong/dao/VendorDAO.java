package bigherosix.pasalubong.dao;

import java.sql.*;

public class VendorDAO {

    public String[] getVendorDetails(Connection conn, int vendorId) throws SQLException {
        String sql = "SELECT ownername, accountstatus FROM vendor WHERE vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new String[]{ rs.getString("ownername"), rs.getString("accountstatus") };
                }
            }
        }
        return null;
    }

    public boolean isVendorVerified(Connection conn, int vendorId) throws SQLException {
        String[] details = getVendorDetails(conn, vendorId);
        return details != null && "Verified".equalsIgnoreCase(details[1]);
    }

    public int getVendorStallId(Connection conn, int vendorId) throws SQLException {
        String sql = "SELECT stallid FROM stall WHERE vendorid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("stallid");
            }
        }
        return -1;
    }

    public void displayVendorStallAndProducts(Connection conn, int vendorId) throws SQLException {
        String stallSql = "SELECT stallid, stallname, stalladdress, operatinghours FROM stall WHERE vendorid = ?";
        int stallId = -1;
        try (PreparedStatement ps = conn.prepareStatement(stallSql)) {
            ps.setInt(1, vendorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    stallId = rs.getInt("stallid");
                    System.out.println("\nStall   : " + rs.getString("stallname") + " (ID: " + stallId + ")");
                    System.out.println("Address : " + rs.getString("stalladdress"));
                    System.out.println("Hours   : " + rs.getString("operatinghours"));
                } else {
                    System.out.println(">> No stall assigned to this vendor.");
                    return;
                }
            }
        }

        String prodSql = "SELECT p.productid, p.productname, p.unitprice, p.isactive, c.categoryname " +
                "FROM product p INNER JOIN category c ON p.categoryid = c.categoryid " +
                "WHERE p.stallid = ? ORDER BY p.productid";
        try (PreparedStatement ps = conn.prepareStatement(prodSql)) {
            ps.setInt(1, stallId);
            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("-----------------------------------------------------------------------------");
                System.out.printf("%-5s | %-34s | %-16s | %-9s | %-6s%n",
                        "ID", "Product Name", "Category", "Price", "Active");
                System.out.println("------+------------------------------------+------------------+-----------+-------");
                while (rs.next()) {
                    System.out.printf("%-5d | %-34s | %-16s | P%-8.2f | %-6s%n",
                            rs.getInt("productid"),
                            rs.getString("productname"),
                            rs.getString("categoryname"),
                            rs.getDouble("unitprice"),
                            rs.getInt("isactive") == 1 ? "Yes" : "No");
                }
            }
        }
    }

    public void displayCategories(Connection conn) throws SQLException {
        String sql = "SELECT categoryid, categoryname FROM category ORDER BY categoryid";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            System.out.print("Available Categories: ");
            while (rs.next()) {
                System.out.print("[" + rs.getInt("categoryid") + "] " + rs.getString("categoryname") + "  ");
            }
            System.out.println();
        }
    }

    /**
     * Computes the next available {@code productid} based on the highest existing ID in the {@code product} table.
     *
     * @param conn Active JDBC database connection.
     * @return Next unused integer {@code productid}.
     * @throws SQLException If a database access error occurs.
     */
    public int getNextAvailableProductId(Connection conn) throws SQLException {
        String sql = "SELECT COALESCE(MAX(productid), 100) + 1 AS next_id FROM product";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt("next_id");
            }
        }
        return 101;
    }

    /**
     * Checks whether a given {@code productid} already exists in the {@code product} table.
     *
     * @param conn      Active JDBC database connection.
     * @param productId Product ID to check.
     * @return {@code true} if the ID is already in use; {@code false} otherwise.
     * @throws SQLException If a database access error occurs.
     */
    public boolean isProductIdTaken(Connection conn, int productId) throws SQLException {
        String sql = "SELECT 1 FROM product WHERE productid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Inserts a new active product into the {@code product} table using the system-assigned {@code productid}.
     *
     * @param conn       Active JDBC database connection.
     * @param productId  Automatically generated unique product identifier.
     * @param name       Name of the pasalubong item.
     * @param price      Unit price in PHP.
     * @param stallId    ID of the stall offering the product.
     * @param categoryId Category ID ({@code 1}, {@code 2}, or {@code 3}).
     * @return {@code true} if the product row was inserted successfully.
     * @throws SQLException If a database error occurs (such as a duplicate product name).
     */
    public boolean postProduct(Connection conn, int productId, String name, double price,
                               int stallId, int categoryId) throws SQLException {
        String sql = "INSERT INTO product (productid, productname, unitprice, isactive, stallid, categoryid) " +
                "VALUES (?, ?, ?, 1, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ps.setString(2, name);
            ps.setDouble(3, price);
            ps.setInt(4, stallId);
            ps.setInt(5, categoryId);
            return ps.executeUpdate() > 0;
        }
    }

    // Filter modes: 0 = All Pending ('In Progress'), 1 = Filter by Pick-Up Date (YYYY-MM-DD), 2 = Filter by Product ID
    public void viewPendingOrders(Connection conn, int vendorId, int filterMode, String filterValue) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT po.preorderid, po.pickupdatetime, po.orderstatus, " +
                        "c.name AS customer_name, c.contactno, p.productid, p.productname, pod.quantity " +
                        "FROM preorder po " +
                        "INNER JOIN customer c       ON po.customerid = c.customerid " +
                        "INNER JOIN preorderdetail pod ON po.preorderid = pod.preorderid " +
                        "INNER JOIN product p        ON pod.productid = p.productid " +
                        "INNER JOIN stall s          ON p.stallid = s.stallid " +
                        "WHERE s.vendorid = ? AND po.orderstatus IN ('In Progress', 'Pending') "
        );

        if (filterMode == 1) {
            sql.append("AND DATE(po.pickupdatetime) = ? ");
        } else if (filterMode == 2) {
            sql.append("AND p.productid = ? ");
        }
        sql.append("ORDER BY po.pickupdatetime ASC");

        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            ps.setInt(1, vendorId);
            if (filterMode == 1) {
                ps.setString(2, filterValue);
            } else if (filterMode == 2) {
                ps.setInt(2, Integer.parseInt(filterValue));
            }

            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("-----------------------------------------------------------------------------------------");
                System.out.printf("%-10s | %-19s | %-18s | %-35s | %-4s%n",
                        "Order ID", "Pick-Up Schedule", "Customer", "Product", "Qty");
                System.out.println("-----------+---------------------+--------------------+------------------------------+-----");
                boolean hasRows = false;
                while (rs.next()) {
                    hasRows = true;
                    System.out.printf("%-10d | %-19s | %-18s | %-35s | %-4d%n",
                            rs.getInt("preorderid"),
                            rs.getString("pickupdatetime"),
                            rs.getString("customer_name"),
                            rs.getString("productname"),
                            rs.getInt("quantity"));
                }
                if (!hasRows) {
                    System.out.println(">> No pending orders found matching your filter criteria.");
                }
            }
        }
    }

    /**
     * Retrieves an existing product belonging to a specific stall so its current values
     * can be displayed prior to modification.
     *
     * @param conn      Active JDBC database connection.
     * @param productId ID of the product to look up.
     * @param stallId   ID of the vendor's stall (ensures vendors can only edit their own products).
     * @return String array {@code [productname, unitprice, categoryid, isactive]}, or {@code null} if not found.
     * @throws SQLException If a database access error occurs.
     */
    public String[] getProductByIdAndStall(Connection conn, int productId, int stallId) throws SQLException {
        String sql = "SELECT productname, unitprice, categoryid, isactive " +
                "FROM product WHERE productid = ? AND stallid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            ps.setInt(2, stallId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new String[]{
                            rs.getString("productname"),
                            String.valueOf(rs.getDouble("unitprice")),
                            String.valueOf(rs.getInt("categoryid")),
                            String.valueOf(rs.getInt("isactive"))
                    };
                }
            }
        }
        return null;
    }

    /**
     * Updates an existing product's details in the {@code product} table.
     *
     * @param conn       Active JDBC database connection.
     * @param productId  ID of the product to update.
     * @param stallId    ID of the stall owning the product.
     * @param name       Updated product name.
     * @param price      Updated unit price in PHP.
     * @param categoryId Updated category ID ({@code 1}, {@code 2}, or {@code 3}).
     * @param isActive   Updated availability flag ({@code 1} = Active, {@code 0} = Inactive).
     * @return {@code true} if the product record was updated successfully.
     * @throws SQLException If a database error occurs (such as a duplicate product name).
     */
    public boolean updateProduct(Connection conn, int productId, int stallId, String name,
                                 double price, int categoryId, int isActive) throws SQLException {
        String sql = "UPDATE product " +
                "SET productname = ?, unitprice = ?, categoryid = ?, isactive = ? " +
                "WHERE productid = ? AND stallid = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setDouble(2, price);
            ps.setInt(3, categoryId);
            ps.setInt(4, isActive);
            ps.setInt(5, productId);
            ps.setInt(6, stallId);
            return ps.executeUpdate() > 0;
        }
    }
}
