package bigherosix.pasalubong.model;

import java.math.BigDecimal;

/** One row of the product table, with the category and stall names from joins. */
public class Product {

    private int productId;
    private String productName;
    private BigDecimal unitPrice;
    private boolean active;
    private int stallId;
    private String stallName;
    private int categoryId;
    private String categoryName;

    // number of order lines with this product (only filled by ProductDAO.findByVendor)
    private int orderCount;

    public Product() {
    }

    public Product(String productName, BigDecimal unitPrice, int stallId, int categoryId) {
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.stallId = stallId;
        this.categoryId = categoryId;
    }

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public int getStallId() {
        return stallId;
    }

    public void setStallId(int stallId) {
        this.stallId = stallId;
    }

    public String getStallName() {
        return stallName;
    }

    public void setStallName(String stallName) {
        this.stallName = stallName;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public int getOrderCount() {
        return orderCount;
    }

    public void setOrderCount(int orderCount) {
        this.orderCount = orderCount;
    }
}
