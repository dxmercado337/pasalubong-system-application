package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Customer;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.GridBagLayout;
import java.math.BigDecimal;
import java.util.List;

public class CartScreen extends JFrame {

    private final List<CartItem> cart;

    private final JPanel itemsPanel = new JPanel(new GridBagLayout());
    private final JLabel totalLabel = new JLabel();
    private final JButton checkoutButton = new JButton("Checkout");

    public CartScreen(Customer customer, List<CartItem> cart) {
        this.cart = cart;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JButton backButton = UiHelper.newSecondaryButton("Back");
        checkoutButton.addActionListener(e -> {
            new CheckoutScreen(customer, cart).setVisible(true);
            dispose();
        });
        backButton.addActionListener(e -> {
            new CatalogScreen(customer, cart).setVisible(true);
            dispose();
        });

        JPanel listPanel = new JPanel(new BorderLayout());
        listPanel.add(UiHelper.newRow(itemsPanel), BorderLayout.NORTH);   // keeps the list on the left

        JPanel content = UiHelper.newContent();
        content.add(UiHelper.newRow(UiHelper.newTitle("Your Cart")), BorderLayout.NORTH);
        content.add(new JScrollPane(listPanel), BorderLayout.CENTER);
        content.add(UiHelper.newRow(totalLabel, checkoutButton, backButton), BorderLayout.SOUTH);
        UiHelper.setPage(this, content);

        showItems();
    }

    // one row per item, each with its own + and - buttons and a Remove button
    private void showItems() {
        itemsPanel.removeAll();
        UiHelper.addGridRow(itemsPanel, 0, UiHelper.newColumnHeader("Product"), UiHelper.newColumnHeader("Quantity"),
                UiHelper.newColumnHeader("Unit Price"), UiHelper.newColumnHeader("Subtotal"));
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < cart.size(); i++) {
            CartItem item = cart.get(i);
            JButton plusButton = new JButton("+");
            JButton minusButton = new JButton("-");
            JButton removeButton = UiHelper.newDangerButton("Remove");
            plusButton.addActionListener(e -> changeQuantity(item, 1));
            minusButton.addActionListener(e -> changeQuantity(item, -1));
            removeButton.addActionListener(e -> {
                cart.remove(item);
                showItems();
            });
            UiHelper.addGridRow(itemsPanel, i + 1, new JLabel(item.getProduct().getProductName()),
                    new JLabel(String.valueOf(item.getQuantity())),
                    new JLabel(UiHelper.money(item.getProduct().getUnitPrice())),
                    new JLabel(UiHelper.money(item.getSubtotal())), plusButton, minusButton, removeButton);
            total = total.add(item.getSubtotal());
        }
        if (cart.isEmpty()) {
            totalLabel.setText("Your cart is empty.");
        } else {
            totalLabel.setText("Total: " + UiHelper.money(total) + "  (pick-up at "
                    + cart.get(0).getProduct().getStallName() + ")");
        }
        // Checkout works only when the cart is not empty
        checkoutButton.setEnabled(!cart.isEmpty());
        itemsPanel.revalidate();
        itemsPanel.repaint();
    }

    private void changeQuantity(CartItem item, int change) {
        int newQuantity = item.getQuantity() + change;
        if (newQuantity < 1) {
            UiHelper.showError(this, "The quantity is already 1. Use Remove instead.");
            return;
        }
        if (newQuantity > 99) {
            UiHelper.showError(this, "You can order at most 99 of one item.");
            return;
        }
        item.setQuantity(newQuantity);
        showItems();
    }
}
