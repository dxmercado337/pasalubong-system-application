package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.model.CartItem;
import java.awt.BorderLayout;
import java.awt.GridBagLayout;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

// UI-04: the Cart, kept in the app's memory only
public class CartScreen extends Screen {

    private final List<CartItem> cart;

    private final JPanel itemsPanel = new JPanel(new GridBagLayout());
    private final JLabel totalLabel = new JLabel();
    private final JButton checkoutButton = new JButton("Checkout");

    public CartScreen(MainApp app, int customerId, List<CartItem> cart) {
        super(app);
        this.cart = cart;

        JButton backButton = UiUtil.secondaryButton("Back");
        checkoutButton.addActionListener(e -> app.open(new CheckoutScreen(app, customerId, cart)));
        backButton.addActionListener(e -> app.back());

        JPanel listPanel = new JPanel(new BorderLayout());
        listPanel.add(UiUtil.row(itemsPanel), BorderLayout.NORTH);   // keeps the list on the left
        add(UiUtil.row(UiUtil.title("Your Cart")), BorderLayout.NORTH);
        add(new JScrollPane(listPanel), BorderLayout.CENTER);
        add(UiUtil.row(totalLabel, checkoutButton, backButton), BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        // One row per item, each with its own + and - buttons and a Remove button
        itemsPanel.removeAll();
        UiUtil.addRow(itemsPanel, 0, UiUtil.columnHeader("Product"), UiUtil.columnHeader("Quantity"),
                UiUtil.columnHeader("Unit Price"), UiUtil.columnHeader("Subtotal"));
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < cart.size(); i++) {
            CartItem item = cart.get(i);
            JButton plusButton = new JButton("+");
            JButton minusButton = new JButton("-");
            JButton removeButton = UiUtil.dangerButton("Remove");
            plusButton.addActionListener(e -> changeQuantity(item, 1));
            minusButton.addActionListener(e -> changeQuantity(item, -1));
            removeButton.addActionListener(e -> {
                cart.remove(item);
                refresh();
            });
            UiUtil.addRow(itemsPanel, i + 1, new JLabel(item.getProduct().getProductName()),
                    new JLabel(String.valueOf(item.getQuantity())), new JLabel(UiUtil.peso(item.getProduct().getUnitPrice())),
                    new JLabel(UiUtil.peso(item.getSubtotal())), plusButton, minusButton, removeButton);
            total = total.add(item.getSubtotal());
        }
        if (cart.isEmpty()) {
            totalLabel.setText("Your cart is empty.");
        } else {
            totalLabel.setText("Total: " + UiUtil.peso(total) + "  (pick-up at "
                    + cart.get(0).getProduct().getStallName() + ")");
        }
        // Checkout is enabled only when the cart is not empty
        checkoutButton.setEnabled(!cart.isEmpty());
        itemsPanel.revalidate();
        itemsPanel.repaint();
    }

    private void changeQuantity(CartItem item, int change) {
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
    }
}
