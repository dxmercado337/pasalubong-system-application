package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.ProductDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Category;
import bigherosix.pasalubong.model.Product;
import bigherosix.pasalubong.model.Stall;
import bigherosix.pasalubong.util.Validator;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

// UI-04: Browse Catalog & Cart (the cart opens from the Cart button)
public class CatalogScreen extends Screen {

    private static final String[] TOWNS = {UiUtil.ANY, "Baguio City", "La Trinidad"};

    private final List<CartItem> cart;
    private final ProductDAO productDAO = new ProductDAO();
    private final StallDAO stallDAO = new StallDAO();

    private final JTextField searchField = new JTextField(15);
    private final JComboBox<String> categoryBox = new JComboBox<>();
    private final JComboBox<String> townBox = new JComboBox<>(TOWNS);
    private final JComboBox<String> stallBox = new JComboBox<>();
    private final JTextField maxPriceField = new JTextField(7);
    // The product cards, three per row
    private final JPanel cardsPanel = new JPanel(new GridLayout(0, 3, 10, 10));
    private final JButton cartButton = new JButton();

    private List<Category> categories = new ArrayList<>();
    private List<Stall> stalls = new ArrayList<>();

    public CatalogScreen(MainApp app, int customerId, List<CartItem> cart) {
        super(app);
        this.cart = cart;

        JButton searchButton = new JButton("Search");
        JButton clearButton = UiUtil.secondaryButton("Clear Filters");
        JButton backButton = UiUtil.secondaryButton("Back");
        searchButton.addActionListener(e -> loadProducts());
        searchField.addActionListener(e -> loadProducts());
        clearButton.addActionListener(e -> clearFilters());
        cartButton.addActionListener(e -> app.open(new CartScreen(app, customerId, cart)));
        backButton.addActionListener(e -> app.back());

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(UiUtil.row(UiUtil.title("Browse Catalog"), cartButton));
        top.add(UiUtil.row(new JLabel("Search"), searchField, new JLabel("Category"), categoryBox,
                new JLabel("Town"), townBox));
        top.add(UiUtil.row(new JLabel("Stall"), stallBox, new JLabel("Max price"), maxPriceField,
                searchButton, clearButton));
        add(top, BorderLayout.NORTH);

        // The cards keep their height at the top of the list instead of stretching
        JPanel listPanel = new JPanel(new BorderLayout());
        listPanel.add(cardsPanel, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(listPanel);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
        add(UiUtil.row(backButton), BorderLayout.SOUTH);

        run(() -> {
            categories = productDAO.findCategories(conn());
            categoryBox.addItem(UiUtil.ANY);
            for (Category c : categories) {
                categoryBox.addItem(c.getCategoryName());
            }
            stalls = stallDAO.findCatalogStalls(conn());
            stallBox.addItem(UiUtil.ANY);
            for (Stall s : stalls) {
                stallBox.addItem(s.getStallName());
            }
        });
    }

    @Override
    public void refresh() {
        cartButton.setText("Cart (" + cart.size() + ")");
        loadProducts();
    }

    private void loadProducts() {
        BigDecimal maxPrice = null;
        String priceText = maxPriceField.getText().trim();
        if (!priceText.isEmpty()) {
            try {
                maxPrice = new BigDecimal(priceText);
            } catch (NumberFormatException e) {
                maxPrice = null;
            }
            if (maxPrice == null || !Validator.isValidPrice(maxPrice)) {
                UiUtil.showWarning(this, "Enter a maximum price from 0.01 to 99,999,999.99, or leave it blank.");
                return;
            }
        }
        // Index 0 of each list is "Any"
        Integer categoryId = categoryBox.getSelectedIndex() > 0
                ? categories.get(categoryBox.getSelectedIndex() - 1).getCategoryId() : null;
        String town = townBox.getSelectedIndex() > 0 ? (String) townBox.getSelectedItem() : null;
        Integer stallId = stallBox.getSelectedIndex() > 0
                ? stalls.get(stallBox.getSelectedIndex() - 1).getStallId() : null;
        String keyword = searchField.getText().trim().isEmpty() ? null : searchField.getText().trim();
        BigDecimal price = maxPrice;

        run(() -> {
            List<Product> products = productDAO.findCatalog(conn(), categoryId, town, stallId, keyword, price);
            cardsPanel.removeAll();
            for (Product p : products) {
                cardsPanel.add(productCard(p));
            }
            if (products.isEmpty()) {
                cardsPanel.add(new JLabel("No products match your filters."));
            }
            cardsPanel.revalidate();
            cardsPanel.repaint();
        });
    }

    // One product card: name, price, stall, category, quantity and Add to Cart
    private JPanel productCard(Product p) {
        JLabel nameLabel = new JLabel(p.getProductName());
        nameLabel.setFont(nameLabel.getFont().deriveFont(Font.BOLD, 14f));
        JLabel priceLabel = new JLabel(UiUtil.peso(p.getUnitPrice()));
        priceLabel.setFont(priceLabel.getFont().deriveFont(Font.BOLD, 14f));
        // Selecting the stall name shows its address, opening hours and vendor contact
        JButton stallLink = UiUtil.link(p.getStallName());
        stallLink.addActionListener(e -> showStallDetails(p.getStallId()));
        JSpinner quantitySpinner = new JSpinner(new SpinnerNumberModel(1, 1, UiUtil.MAX_QUANTITY, 1));
        JButton addButton = new JButton("Add to Cart");
        addButton.addActionListener(e -> addToCart(p, (Integer) quantitySpinner.getValue()));

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(UiUtil.ROW_ALT);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiUtil.BORDER),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        card.add(cardRow(nameLabel));
        card.add(cardRow(priceLabel));
        card.add(cardRow(stallLink));
        card.add(cardRow(UiUtil.hint(p.getCategoryName())));
        card.add(cardRow(new JLabel("Qty"), quantitySpinner, addButton));
        return card;
    }

    private JPanel cardRow(JComponent... components) {
        JPanel row = UiUtil.row(components);
        row.setOpaque(false);
        return row;
    }

    private void clearFilters() {
        searchField.setText("");
        categoryBox.setSelectedIndex(0);
        townBox.setSelectedIndex(0);
        stallBox.setSelectedIndex(0);
        maxPriceField.setText("");
        loadProducts();
    }

    private void addToCart(Product product, int quantity) {
        // One order is picked up at one stall, so the cart holds one stall only (BR-06)
        if (!cart.isEmpty() && cart.get(0).getProduct().getStallId() != product.getStallId()) {
            String cartStall = cart.get(0).getProduct().getStallName();
            if (!UiUtil.confirm(this, "Your cart has items from " + cartStall + ". Clear it and start a new cart?")) {
                return;
            }
            cart.clear();
        }

        CartItem existing = null;
        for (CartItem item : cart) {
            if (item.getProduct().getProductId() == product.getProductId()) {
                existing = item;
            }
        }
        if (existing == null) {
            cart.add(new CartItem(product, quantity));
        } else if (existing.getQuantity() + quantity > UiUtil.MAX_QUANTITY) {
            UiUtil.showWarning(this, "You can order at most " + UiUtil.MAX_QUANTITY + " of one item.");
            return;
        } else {
            existing.setQuantity(existing.getQuantity() + quantity);
        }
        cartButton.setText("Cart (" + cart.size() + ")");
        UiUtil.showMessage(this, "Added " + quantity + " x " + product.getProductName() + " to your cart.");
    }

    private void showStallDetails(int stallId) {
        run(() -> {
            Stall stall = stallDAO.findById(conn(), stallId);
            UiUtil.showMessage(this, stall.getStallName()
                    + "\nAddress: " + stall.getStallAddress()
                    + "\nHours: " + UiUtil.format(stall.getOpenTime()) + " - " + UiUtil.format(stall.getCloseTime())
                    + "\nVendor: " + stall.getOwnerName() + ", " + stall.getVendorContact());
        });
    }
}
