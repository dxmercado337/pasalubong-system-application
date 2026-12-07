package bigherosix.pasalubong.model;

import java.math.BigDecimal;

// One row of vw_order_lines
public class OrderLine {
    private final int productId;
    private final String productName;
    private final String categoryName;
    private final BigDecimal unitPriceAtOrder;
    private final int quantity;
    private final BigDecimal subtotal;

    public OrderLine(int productId, String productName, String categoryName,
                     BigDecimal unitPriceAtOrder, int quantity, BigDecimal subtotal) {
        this.productId = productId;
        this.productName = productName;
        this.categoryName = categoryName;
        this.unitPriceAtOrder = unitPriceAtOrder;
        this.quantity = quantity;
        this.subtotal = subtotal;
    }

    public int getProductId() { return productId; }
    public String getProductName() { return productName; }
    public String getCategoryName() { return categoryName; }
    public BigDecimal getUnitPriceAtOrder() { return unitPriceAtOrder; }
    public int getQuantity() { return quantity; }
    public BigDecimal getSubtotal() { return subtotal; }
}
