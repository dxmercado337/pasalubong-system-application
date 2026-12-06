package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.ProductDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Product;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.util.Iterator;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

// UI-04: the Cart
public class CartScreen extends Screen {

    private final int customerId;
    private final List<CartItem> cart;
    private final ProductDAO productDAO = new ProductDAO();

    private final DefaultTableModel model = UiUtil.tableModel("Product", "Quantity", "Unit Price", "Subtotal");
    private final JTable table = UiUtil.table(model);
    private final JLabel totalLabel = new JLabel();
    private final JButton checkoutButton = new JButton("Checkout");

    public CartScreen(MainApp app, int customerId, List<CartItem> cart) {
        super(app);
        this.customerId = customerId;
        this.cart = cart;

        JButton plusButton = new JButton("+");
        JButton minusButton = new JButton("-");
        JButton removeButton = new JButton("Remove");
        JButton backButton = new JButton("Back");
        plusButton.addActionListener(e -> changeQuantity(1));
        minusButton.addActionListener(e -> changeQuantity(-1));
        removeButton.addActionListener(e -> removeItem());
        checkoutButton.addActionListener(e -> checkout());
        backButton.addActionListener(e -> app.back());

        add(UiUtil.row(UiUtil.title("Your Cart")), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(UiUtil.row(plusButton, minusButton, removeButton, totalLabel, checkoutButton, backButton),
                BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        model.setRowCount(0);
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : cart) {
            model.addRow(new Object[]{item.getProduct().getProductName(), item.getQuantity(),
                    UiUtil.peso(item.getProduct().getUnitPrice()), UiUtil.peso(item.getSubtotal())});
            total = total.add(item.getSubtotal());
        }
        if (cart.isEmpty()) {
            totalLabel.setText("Your cart is empty.");
        } else {
            totalLabel.setText("Total: " + UiUtil.peso(total) + "  (pick-up at "
                    + cart.get(0).getProduct().getStallName() + ")");
        }
        checkoutButton.setEnabled(!cart.isEmpty());
    }

    private CartItem selectedItem() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiUtil.showWarning(this, "Select an item first.");
            return null;
        }
        return cart.get(row);
    }

    private void changeQuantity(int change) {
        CartItem item = selectedItem();
        if (item == null) {
            return;
        }
        int row = table.getSelectedRow();
        int newQuantity = item.getQuantity() + change;
        if (newQuantity < 1) {
            UiUtil.showWarning(this, "The quantity is already 1. Use Remove instead.");
            return;
        }
        if (newQuantity > UiUtil.MAX_QUANTITY) {
            UiUtil.showWarning(this, "You can order at most " + UiUtil.MAX_QUANTITY + " of one item.");
            return;
        }
        item.setQuantity(newQuantity);
        refresh();
        table.setRowSelectionInterval(row, row);
    }

    private void removeItem() {
        CartItem item = selectedItem();
        if (item != null) {
            cart.remove(item);
            refresh();
        }
    }

    // Re-reads every cart item from vw_catalog before checkout
    private void checkout() {
        run(() -> {
            StringBuilder notice = new StringBuilder();
            boolean priceChanged = false;
            Iterator<CartItem> it = cart.iterator();
            while (it.hasNext()) {
                CartItem item = it.next();
                Product current = productDAO.findCatalogProduct(conn(), item.getProduct().getProductId());
                if (current == null) {
                    notice.append(item.getProduct().getProductName())
                            .append(" is no longer available and was removed from your cart.\n");
                    it.remove();
                } else if (current.getUnitPrice().compareTo(item.getProduct().getUnitPrice()) != 0) {
                    notice.append("The price of ").append(current.getProductName()).append(" changed from ")
                            .append(UiUtil.peso(item.getProduct().getUnitPrice())).append(" to ")
                            .append(UiUtil.peso(current.getUnitPrice())).append(".\n");
                    item.setProduct(current);
                    priceChanged = true;
                }
            }
            refresh();
            if (cart.isEmpty()) {
                UiUtil.showWarning(this, notice + "Your cart is empty.");
                return;
            }
            if (priceChanged) {
                if (!UiUtil.confirm(this, notice + "Continue with the new price(s)?")) {
                    return;
                }
            } else if (notice.length() > 0) {
                UiUtil.showMessage(this, notice.toString());
            }
            app.open(new CheckoutScreen(app, customerId, cart));
        });
    }
}
