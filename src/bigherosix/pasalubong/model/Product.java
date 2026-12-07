package bigherosix.pasalubong.model;

import java.math.BigDecimal;

public class Product {
    private final int productId;
    private final String productName;
    private final BigDecimal unitPrice;
    private final boolean active;
    private final int categoryId;
    private final String categoryName;
    private final int stallId;
    private final String stallName;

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
    public String getProductName() { return productName; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public boolean isActive() { return active; }
    public int getCategoryId() { return categoryId; }
    public String getCategoryName() { return categoryName; }
    public int getStallId() { return stallId; }
    public String getStallName() { return stallName; }
}
