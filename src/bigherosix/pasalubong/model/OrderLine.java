package bigherosix.pasalubong.model;

import java.math.BigDecimal;

// Model / data transfer object for one row of the vw_order_lines view (a preorderdetail row
// with its product and category names)
public class OrderLine {
    private int preorderId;
    private int productId;
    private String productName;
    private String categoryName;
    private BigDecimal unitPriceAtOrder;
    private int quantity;
    private BigDecimal subtotal;      // unitpriceatorder * quantity, computed by the view

    public OrderLine() {
    }

    public OrderLine(int preorderId, int productId, String productName, String categoryName,
                     BigDecimal unitPriceAtOrder, int quantity, BigDecimal subtotal) {
        this.preorderId = preorderId;
        this.productId = productId;
        this.productName = productName;
        this.categoryName = categoryName;
        this.unitPriceAtOrder = unitPriceAtOrder;
        this.quantity = quantity;
        this.subtotal = subtotal;
    }

    public int getPreorderId() { return preorderId; }
    public void setPreorderId(int preorderId) { this.preorderId = preorderId; }
    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public BigDecimal getUnitPriceAtOrder() { return unitPriceAtOrder; }
    public void setUnitPriceAtOrder(BigDecimal unitPriceAtOrder) { this.unitPriceAtOrder = unitPriceAtOrder; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
}
