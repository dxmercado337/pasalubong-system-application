package bigherosix.pasalubong.model;

import java.math.BigDecimal;

// Model / data transfer object for one row of the product table.
// categoryName and stallName come from the joined category and stall tables (or vw_catalog).
public class Product {
    private int productId;
    private String productName;
    private BigDecimal unitPrice;     // DECIMAL(10,2)
    private boolean active;           // isactive: 1 = sold, 0 = hidden from the catalog
    private int categoryId;
    private String categoryName;
    private int stallId;
    private String stallName;

    public Product() {
    }

    public Product(int productId, String productName, BigDecimal unitPrice, boolean active,
                   int categoryId, String categoryName, int stallId, String stallName) {
        this.productId = productId;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.active = active;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.stallId = stallId;
        this.stallName = stallName;
    }

    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public int getStallId() { return stallId; }
    public void setStallId(int stallId) { this.stallId = stallId; }
    public String getStallName() { return stallName; }
    public void setStallName(String stallName) { this.stallName = stallName; }
}
