package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.ProductDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Category;
import bigherosix.pasalubong.model.Product;
import bigherosix.pasalubong.model.Stall;
import bigherosix.pasalubong.util.Validator;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;

// UI-04: Browse Catalog (the cart is on CartScreen)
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
    private final DefaultTableModel model = UiUtil.tableModel("Product", "Price", "Stall", "Category");
    private final JTable table = UiUtil.table(model);
    private final JSpinner quantitySpinner = new JSpinner(new SpinnerNumberModel(1, 1, UiUtil.MAX_QUANTITY, 1));
    private final JButton cartButton = new JButton();

    private List<Category> categories = new ArrayList<>();
    private List<Stall> stalls = new ArrayList<>();
    private List<Product> products = new ArrayList<>();

    public CatalogScreen(MainApp app, int customerId, List<CartItem> cart) {
        super(app);
        this.cart = cart;

        JButton searchButton = new JButton("Search");
        JButton clearButton = new JButton("Clear Filters");
        JButton addButton = new JButton("Add to Cart");
        JButton stallButton = new JButton("Stall Details");
        JButton backButton = new JButton("Back");
        searchButton.addActionListener(e -> loadProducts());
        searchField.addActionListener(e -> loadProducts());
        clearButton.addActionListener(e -> clearFilters());
        addButton.addActionListener(e -> addToCart());
        stallButton.addActionListener(e -> showStallDetails());
        cartButton.addActionListener(e -> app.open(new CartScreen(app, customerId, cart)));
        backButton.addActionListener(e -> app.back());

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(UiUtil.row(UiUtil.title("Browse Catalog")));
        top.add(UiUtil.row(new JLabel("Search"), searchField, new JLabel("Category"), categoryBox,
                new JLabel("Town"), townBox));
        top.add(UiUtil.row(new JLabel("Stall"), stallBox, new JLabel("Max price"), maxPriceField,
                searchButton, clearButton));
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(UiUtil.row(new JLabel("Quantity"), quantitySpinner, addButton, stallButton, cartButton, backButton),
                BorderLayout.SOUTH);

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
                UiUtil.showWarning(this, "Enter a maximum price above 0, or leave it blank.");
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
            products = productDAO.findCatalog(conn(), categoryId, town, stallId, keyword, price);
            model.setRowCount(0);
            for (Product p : products) {
                model.addRow(new Object[]{p.getProductName(), UiUtil.peso(p.getUnitPrice()),
                        p.getStallName(), p.getCategoryName()});
            }
        });
    }

    private void clearFilters() {
        searchField.setText("");
        categoryBox.setSelectedIndex(0);
        townBox.setSelectedIndex(0);
        stallBox.setSelectedIndex(0);
        maxPriceField.setText("");
        loadProducts();
    }

    private Product selectedProduct() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiUtil.showWarning(this, "Select a product first.");
            return null;
        }
        return products.get(row);
    }

    private void addToCart() {
        Product product = selectedProduct();
        if (product == null) {
            return;
        }
        int quantity = (Integer) quantitySpinner.getValue();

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

    // Address, hours and vendor contact of the selected product's stall
    private void showStallDetails() {
        Product product = selectedProduct();
        if (product == null) {
            return;
        }
        run(() -> {
            Stall stall = stallDAO.findById(conn(), product.getStallId());
            UiUtil.showMessage(this, stall.getStallName()
                    + "\nAddress: " + stall.getStallAddress()
                    + "\nHours: " + UiUtil.format(stall.getOpenTime()) + " - " + UiUtil.format(stall.getCloseTime())
                    + "\nVendor: " + stall.getOwnerName() + ", " + stall.getVendorContact());
        });
    }
}
