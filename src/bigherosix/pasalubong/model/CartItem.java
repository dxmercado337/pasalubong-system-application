package bigherosix.pasalubong.model;

import java.math.BigDecimal;

// An item in the customer's cart. The cart is kept in memory only; at checkout each item
// becomes one preorderdetail row.
public class CartItem {
    private Product product;
    private int quantity;

    public CartItem() {
    }

    public CartItem(Product product, int quantity) {
        this.product = product;
        this.quantity = quantity;
    }

    public Product getProduct() { return product; }
    // Used at checkout when the product is re-read and its price has changed
    public void setProduct(Product product) { this.product = product; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    // Unit price x quantity
    public BigDecimal getSubtotal() {
        return product.getUnitPrice().multiply(new BigDecimal(quantity));
    }
}
