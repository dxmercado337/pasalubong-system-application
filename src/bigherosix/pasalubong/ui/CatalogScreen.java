package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.ProductDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.dao.VendorDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Category;
import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.model.Product;
import bigherosix.pasalubong.model.Stall;
import bigherosix.pasalubong.model.Vendor;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CatalogScreen extends JFrame {

    private static final String ANY = "Any";

    private final Customer customer;
    private final List<CartItem> cart;

    private final ProductDAO productDAO = new ProductDAO();
    private final StallDAO stallDAO = new StallDAO();
    // stalls already read from the database, by stall id (for the town filter and the stall details)
    private final Map<Integer, Stall> stallCache = new HashMap<>();

    private final JTextField searchField = new JTextField(15);
    private final JComboBox<Category> categoryBox = new JComboBox<>();
    private final JComboBox<String> townBox = new JComboBox<>(new String[]{ANY, "Baguio City", "La Trinidad"});
    private final JComboBox<String> stallBox = new JComboBox<>();
    private final JTextField maxPriceField = new JTextField(7);
    // the product cards, three per row
    private final JPanel cardsPanel = new JPanel(new GridLayout(0, 3, 10, 10));
    private final JButton cartButton = new JButton();

    public CatalogScreen(Customer customer, List<CartItem> cart) {
        this.customer = customer;
        this.cart = cart;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // filter choices: every category, and every stall that has products in the catalog
        categoryBox.addItem(new Category(0, ANY));
        stallBox.addItem(ANY);
        try {
            for (Category c : productDAO.findCategories()) {
                categoryBox.addItem(c);
            }
            for (Product p : productDAO.findCatalog(0, "")) {
                if (!hasItem(stallBox, p.getStallName())) {
                    stallBox.addItem(p.getStallName());
                }
            }
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not load the filters: " + e.getMessage());
        }

        JButton searchButton = new JButton("Search");
        JButton clearButton = UiHelper.newSecondaryButton("Clear Filters");
        JButton backButton = UiHelper.newSecondaryButton("Back");
        searchButton.addActionListener(e -> loadProducts());
        searchField.addActionListener(e -> loadProducts());
        clearButton.addActionListener(e -> clearFilters());
        cartButton.addActionListener(e -> {
            new CartScreen(customer, cart).setVisible(true);
            dispose();
        });
        backButton.addActionListener(e -> {
            new CustomerHomeScreen(customer, cart).setVisible(true);
            dispose();
        });

        JPanel top = UiHelper.newColumn(
                UiHelper.newRow(UiHelper.newTitle("Browse Catalog"), cartButton),
                UiHelper.newRow(new JLabel("Search"), searchField, new JLabel("Category"), categoryBox,
                        new JLabel("Town"), townBox),
                UiHelper.newRow(new JLabel("Stall"), stallBox, new JLabel("Max price"), maxPriceField,
                        searchButton, clearButton));

        // the cards keep their height at the top of the list instead of stretching
        JPanel listPanel = new JPanel(new BorderLayout());
        listPanel.add(cardsPanel, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(listPanel);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel content = UiHelper.newContent();
        content.add(top, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);
        content.add(UiHelper.newButtonRow(backButton), BorderLayout.SOUTH);
        UiHelper.setPage(this, content);

        showCartCount();
        loadProducts();
    }

    private boolean hasItem(JComboBox<String> box, String item) {
        for (int i = 0; i < box.getItemCount(); i++) {
            if (box.getItemAt(i).equals(item)) {
                return true;
            }
        }
        return false;
    }

    private void showCartCount() {
        cartButton.setText("Cart (" + cart.size() + ")");
    }

    private void loadProducts() {
        // read the maximum price; blank means any price
        BigDecimal maxPrice = null;
        String priceText = maxPriceField.getText().trim();
        if (!priceText.isEmpty()) {
            try {
                maxPrice = new BigDecimal(priceText);
            } catch (NumberFormatException e) {
                UiHelper.showError(this, "Enter the maximum price as a number, for example 500, or leave it blank.");
                return;
            }
        }
        Category category = (Category) categoryBox.getSelectedItem();
        String town = (String) townBox.getSelectedItem();
        String stallName = (String) stallBox.getSelectedItem();

        List<Product> products = new ArrayList<>();
        try {
            for (Product p : productDAO.findCatalog(category.getCategoryId(), searchField.getText().trim())) {
                boolean matches = true;
                if (!stallName.equals(ANY) && !p.getStallName().equals(stallName)) {
                    matches = false;
                }
                if (maxPrice != null && p.getUnitPrice().compareTo(maxPrice) > 0) {
                    matches = false;
                }
                if (!town.equals(ANY) && !findStall(p.getStallId()).getStallAddress().contains(town)) {
                    matches = false;
                }
                if (matches) {
                    products.add(p);
                }
            }
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not load products: " + e.getMessage());
            return;
        }

        cardsPanel.removeAll();
        for (Product p : products) {
            cardsPanel.add(productCard(p));
        }
        if (products.isEmpty()) {
            cardsPanel.add(new JLabel("No products match your filters."));
        }
        cardsPanel.revalidate();
        cardsPanel.repaint();
    }

    private Stall findStall(int stallId) throws SQLException {
        if (!stallCache.containsKey(stallId)) {
            stallCache.put(stallId, stallDAO.findById(stallId));
        }
        return stallCache.get(stallId);
    }

    // one product card: name, price, stall, category, quantity and Add to Cart
    private JPanel productCard(Product p) {
        JLabel nameLabel = new JLabel(p.getProductName());
        nameLabel.setFont(nameLabel.getFont().deriveFont(Font.BOLD, 14f));
        JLabel priceLabel = new JLabel(UiHelper.money(p.getUnitPrice()));
        priceLabel.setFont(priceLabel.getFont().deriveFont(Font.BOLD, 14f));
        // clicking the stall name shows its address, opening hours and vendor contact
        JButton stallLink = UiHelper.newLink(p.getStallName());
        stallLink.addActionListener(e -> showStallDetails(p.getStallId()));
        JSpinner quantitySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
        JButton addButton = new JButton("Add to Cart");
        addButton.addActionListener(e -> addToCart(p, (Integer) quantitySpinner.getValue()));

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(UiHelper.ROW_ALT);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiHelper.BORDER),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        card.add(cardRow(nameLabel));
        card.add(cardRow(priceLabel));
        card.add(cardRow(stallLink));
        card.add(cardRow(UiHelper.newHint(p.getCategoryName())));
        card.add(cardRow(new JLabel("Qty"), quantitySpinner, addButton));
        return card;
    }

    // a row inside a card, see-through so the card's colour shows
    private JPanel cardRow(JComponent... components) {
        JPanel row = UiHelper.newRow(components);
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
        // one order is picked up at one stall, so the cart holds products from one stall only
        if (!cart.isEmpty() && cart.get(0).getProduct().getStallId() != product.getStallId()) {
            String question = "Your cart has items from " + cart.get(0).getProduct().getStallName()
                    + ". Clear it and start a new cart?";
            if (!UiHelper.confirm(this, question)) {
                return;
            }
            cart.clear();
        }

        // if the product is already in the cart, raise its quantity
        CartItem existing = null;
        for (CartItem item : cart) {
            if (item.getProduct().getProductId() == product.getProductId()) {
                existing = item;
            }
        }
        if (existing == null) {
            cart.add(new CartItem(product, quantity));
        } else if (existing.getQuantity() + quantity > 99) {
            UiHelper.showError(this, "You can order at most 99 of one item.");
            return;
        } else {
            existing.setQuantity(existing.getQuantity() + quantity);
        }
        showCartCount();
        UiHelper.showInfo(this, "Added " + quantity + " x " + product.getProductName() + " to your cart.");
    }

    private void showStallDetails(int stallId) {
        try {
            Stall stall = findStall(stallId);
            Vendor vendor = new VendorDAO().findById(stall.getVendorId());
            UiHelper.showInfo(this, stall.getStallName()
                    + "\nAddress: " + stall.getStallAddress()
                    + "\nHours: " + UiHelper.hours(stall.getOpenTime(), stall.getCloseTime())
                    + "\nVendor: " + vendor.getOwnerName() + ", " + vendor.getContactNo());
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not load the stall: " + e.getMessage());
        }
    }
}
