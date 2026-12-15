package bigherosix.pasalubong.model;

import java.math.BigDecimal;

/** One item in the customer's cart. The cart is only kept in memory, not in the database. */
public class CartItem {

    private Product product;
    private int quantity;

    public CartItem(Product product, int quantity) {
        this.product = product;
        this.quantity = quantity;
    }

    public Product getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getSubtotal() {
        return product.getUnitPrice().multiply(new BigDecimal(quantity));
    }
}
