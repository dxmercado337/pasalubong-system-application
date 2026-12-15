package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.ProductDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Category;
import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.model.Product;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** UI-04: Browse Catalog and Cart. */
public class CatalogScreen extends JFrame {

    private final Customer customer;
    private final List<CartItem> cart;

    private final ProductDAO productDAO = new ProductDAO();
    private List<Product> products = new ArrayList<>();

    private final JComboBox<Category> categoryBox = new JComboBox<>();
    private final JTextField keywordField = new JTextField(15);
    private final JSpinner quantitySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));

    private final DefaultTableModel productModel =
            UiHelper.newTableModel(new String[]{"Product", "Price", "Category", "Stall"});
    private final JTable productTable = UiHelper.newTable(productModel);

    private final DefaultTableModel cartModel =
            UiHelper.newTableModel(new String[]{"Product", "Price", "Qty", "Subtotal"});
    private final JTable cartTable = UiHelper.newTable(cartModel);
    private final JLabel cartLabel = new JLabel();

    public CatalogScreen(Customer customer, List<CartItem> cart) {
        this.customer = customer;
        this.cart = cart;

        setTitle("PA-Salubong - Browse & Order");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // search bar
        categoryBox.addItem(new Category(0, "All categories"));
        try {
            for (Category c : productDAO.findCategories()) {
                categoryBox.addItem(c);
            }
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not load categories: " + e.getMessage());
        }
        JButton searchButton = new JButton("Search");
        searchButton.addActionListener(e -> loadProducts());

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchBar.add(new JLabel("Category:"));
        searchBar.add(categoryBox);
        searchBar.add(new JLabel("Product name:"));
        searchBar.add(keywordField);
        searchBar.add(searchButton);

        // product list
        JButton addButton = new JButton("Add to Cart");
        addButton.addActionListener(e -> addToCart());
        JPanel productPanel = new JPanel(new BorderLayout());
        productPanel.setBorder(BorderFactory.createTitledBorder("Products"));
        productPanel.add(new JScrollPane(productTable), BorderLayout.CENTER);
        JPanel addRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        addRow.add(new JLabel("Quantity:"));
        addRow.add(quantitySpinner);
        addRow.add(addButton);
        productPanel.add(addRow, BorderLayout.SOUTH);

        // cart
        JButton removeButton = new JButton("Remove Item");
        JButton checkoutButton = new JButton("Checkout");
        JButton backButton = new JButton("Back");
        removeButton.addActionListener(e -> removeFromCart());
        checkoutButton.addActionListener(e -> checkout());
        backButton.addActionListener(e -> {
            new CustomerHomeScreen(customer, cart).setVisible(true);
            dispose();
        });
        JPanel cartPanel = new JPanel(new BorderLayout());
        cartPanel.setBorder(BorderFactory.createTitledBorder("My Cart"));
        cartPanel.add(cartLabel, BorderLayout.NORTH);
        cartPanel.add(new JScrollPane(cartTable), BorderLayout.CENTER);
        cartPanel.add(UiHelper.newButtonRow(removeButton, checkoutButton, backButton), BorderLayout.SOUTH);

        JPanel lists = new JPanel(new GridLayout(2, 1, 10, 10));
        lists.add(productPanel);
        lists.add(cartPanel);

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(searchBar, BorderLayout.NORTH);
        content.add(lists, BorderLayout.CENTER);
        setContentPane(content);

        loadProducts();
        showCart();
        setSize(800, 650);
        setLocationRelativeTo(null);
    }

    private void loadProducts() {
        Category category = (Category) categoryBox.getSelectedItem();
        try {
            products = productDAO.findCatalog(category.getCategoryId(), keywordField.getText().trim());
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not load products: " + e.getMessage());
            return;
        }
        productModel.setRowCount(0);
        for (Product p : products) {
            productModel.addRow(new Object[]{p.getProductName(), UiHelper.money(p.getUnitPrice()),
                    p.getCategoryName(), p.getStallName()});
        }
    }

    private void showCart() {
        cartModel.setRowCount(0);
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : cart) {
            cartModel.addRow(new Object[]{item.getProduct().getProductName(),
                    UiHelper.money(item.getProduct().getUnitPrice()), item.getQuantity(),
                    UiHelper.money(item.getSubtotal())});
            total = total.add(item.getSubtotal());
        }
        if (cart.isEmpty()) {
            cartLabel.setText("Your cart is empty.");
        } else {
            cartLabel.setText("Pick-up stall: " + cart.get(0).getProduct().getStallName()
                    + "    Total: " + UiHelper.money(total));
        }
    }

    private void addToCart() {
        int row = productTable.getSelectedRow();
        if (row == -1) {
            UiHelper.showError(this, "Please select a product first.");
            return;
        }
        Product product = products.get(row);
        int quantity = (Integer) quantitySpinner.getValue();

        // the cart holds products from one stall only
        if (!cart.isEmpty() && cart.get(0).getProduct().getStallId() != product.getStallId()) {
            String question = "Your cart has items from " + cart.get(0).getProduct().getStallName()
                    + ". Clear it and start a new cart?";
            if (!UiHelper.confirm(this, question)) {
                return;
            }
            cart.clear();
        }

        // if the product is already in the cart, raise its quantity
        for (CartItem item : cart) {
            if (item.getProduct().getProductId() == product.getProductId()) {
                int newQuantity = item.getQuantity() + quantity;
                if (newQuantity > 99) {
                    UiHelper.showError(this, "The most you can order of one product is 99.");
                    return;
                }
                item.setQuantity(newQuantity);
                showCart();
                return;
            }
        }
        cart.add(new CartItem(product, quantity));
        showCart();
    }

    private void removeFromCart() {
        int row = cartTable.getSelectedRow();
        if (row == -1) {
            UiHelper.showError(this, "Please select an item in the cart first.");
            return;
        }
        cart.remove(row);
        showCart();
    }

    private void checkout() {
        if (cart.isEmpty()) {
            UiHelper.showError(this, "Your cart is empty.");
            return;
        }
        new CheckoutScreen(customer, cart).setVisible(true);
        dispose();
    }
}
