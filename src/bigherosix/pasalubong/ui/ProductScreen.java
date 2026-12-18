package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.ProductDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.Category;
import bigherosix.pasalubong.model.Product;
import bigherosix.pasalubong.model.Stall;
import bigherosix.pasalubong.model.Vendor;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ProductScreen extends JFrame {

    private static final String ANY = "Any";

    private final Vendor vendor;
    private final ProductDAO productDAO = new ProductDAO();
    private List<Stall> stalls = new ArrayList<>();
    private List<Category> categories = new ArrayList<>();
    private List<Product> allProducts = new ArrayList<>();
    private final List<Product> shownProducts = new ArrayList<>();

    private final JComboBox<String> stallBox = new JComboBox<>();
    private final JComboBox<String> statusBox = new JComboBox<>(new String[]{ANY, "Active", "Inactive"});
    private final DefaultTableModel model = UiHelper.newTableModel(new String[]{
            "Product", "Price", "Category", "Status"});
    private final JTable table = UiHelper.newTable(model);

    private final JButton editButton = new JButton("Edit");
    private final JButton activeButton = new JButton("Deactivate");
    private final JButton deleteButton = UiHelper.newDangerButton("Delete");
    private final JLabel deleteHint = UiHelper.newHint(" ");

    public ProductScreen(Vendor vendor) {
        this(vendor, null);
    }

    // stallName: show only this stall's products at first (or null for all stalls)
    public ProductScreen(Vendor vendor, String stallName) {
        this.vendor = vendor;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // the vendor's stalls for the filter, and every category for the form
        stallBox.addItem(ANY);
        try {
            stalls = new StallDAO().findByVendor(vendor.getVendorId());
            categories = productDAO.findCategories();
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not load your stalls: " + e.getMessage());
        }
        for (Stall s : stalls) {
            stallBox.addItem(s.getStallName());
        }
        if (stallName != null) {
            stallBox.setSelectedItem(stallName);
        }

        JButton addButton = new JButton("Add Product");
        JButton backButton = UiHelper.newSecondaryButton("Back");
        stallBox.addActionListener(e -> showProducts());
        statusBox.addActionListener(e -> showProducts());
        addButton.addActionListener(e -> addProduct());
        editButton.addActionListener(e -> editProduct());
        activeButton.addActionListener(e -> activateOrDeactivate());
        deleteButton.addActionListener(e -> deleteProduct());
        backButton.addActionListener(e -> {
            new VendorHomeScreen(vendor).setVisible(true);
            dispose();
        });
        // the buttons change with the selected product
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        UiHelper.showAsBadges(table, 3);   // Active / Inactive badge

        JPanel top = UiHelper.newColumn(
                UiHelper.newRow(UiHelper.newTitle("My Products")),
                UiHelper.newRow(new JLabel("Stall"), stallBox, new JLabel("Status"), statusBox));

        JPanel content = UiHelper.newContent();
        content.add(top, BorderLayout.NORTH);
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(UiHelper.newRow(addButton, editButton, activeButton, deleteButton, backButton, deleteHint),
                BorderLayout.SOUTH);
        UiHelper.setPage(this, content);

        loadProducts();
    }

    private void loadProducts() {
        try {
            allProducts = productDAO.findByVendor(vendor.getVendorId());
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not load your products: " + e.getMessage());
            return;
        }
        showProducts();
    }

    // shows the products that match the stall and status filters
    private void showProducts() {
        String stall = (String) stallBox.getSelectedItem();
        String status = (String) statusBox.getSelectedItem();
        shownProducts.clear();
        model.setRowCount(0);
        for (Product p : allProducts) {
            String productStatus = p.isActive() ? "Active" : "Inactive";
            if ((stall.equals(ANY) || p.getStallName().equals(stall))
                    && (status.equals(ANY) || productStatus.equals(status))) {
                shownProducts.add(p);
                model.addRow(new Object[]{p.getProductName(), UiHelper.money(p.getUnitPrice()),
                        p.getCategoryName(), productStatus});
            }
        }
        updateButtons();
    }

    private Product selectedProduct() {
        int row = table.getSelectedRow();
        if (row == -1) {
            return null;
        }
        return shownProducts.get(row);
    }

    private void updateButtons() {
        Product product = selectedProduct();
        editButton.setEnabled(product != null);
        activeButton.setEnabled(product != null);
        activeButton.setText(product != null && !product.isActive() ? "Activate" : "Deactivate");
        boolean canDelete = product != null && product.getOrderCount() == 0;
        deleteButton.setEnabled(canDelete);
        if (product != null && !canDelete) {
            deleteHint.setText("Delete: this product was ordered before. Deactivate it instead.");
        } else {
            deleteHint.setText(" ");
        }
    }

    // a drop-down of every category, with one already chosen (or the first one)
    private JComboBox<Category> newCategoryBox(int selectedId) {
        JComboBox<Category> box = new JComboBox<>();
        for (Category c : categories) {
            box.addItem(c);
            if (c.getCategoryId() == selectedId) {
                box.setSelectedItem(c);
            }
        }
        return box;
    }

    // reads the price; returns null if it is not a number above 0 with at most 2 decimals
    private BigDecimal readPrice(JTextField field) {
        try {
            BigDecimal price = new BigDecimal(field.getText().trim());
            if (price.compareTo(BigDecimal.ZERO) > 0 && price.scale() <= 2) {
                return price;
            }
        } catch (NumberFormatException e) {
            // not a number: handled below
        }
        return null;
    }

    // checks the form; returns the problem, or null if the product can be saved
    private String checkProduct(int stallId, String name, BigDecimal price, int productId) throws SQLException {
        if (name.isEmpty()) {
            return "The product name is required.";
        }
        if (price == null) {
            return "Enter a price above 0 with at most 2 decimals, for example 150.00.";
        }
        if (productDAO.isNameUsed(name, stallId, productId)) {
            return "This stall already has a product with this name.";
        }
        return null;
    }

    private boolean showProductForm(String title, JComponent stallField, JTextField nameField,
                                    JTextField priceField, JComboBox<Category> categoryBox) {
        JPanel form = UiHelper.newForm(new String[]{"Stall", "Product Name", "Unit Price", "Category"},
                new JComponent[]{stallField, nameField, priceField, categoryBox});
        return JOptionPane.showConfirmDialog(this, form, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    private void addProduct() {
        // products are added to open stalls only
        List<Stall> openStalls = new ArrayList<>();
        JComboBox<String> stallChoice = new JComboBox<>();
        for (Stall s : stalls) {
            if (s.isActive()) {
                openStalls.add(s);
                stallChoice.addItem(s.getStallName());
            }
        }
        if (openStalls.isEmpty()) {
            UiHelper.showError(this, "You have no open stall. Add or reopen a stall first.");
            return;
        }
        JTextField nameField = new JTextField(25);
        JTextField priceField = new JTextField(10);
        JComboBox<Category> categoryBox = newCategoryBox(0);

        // the form opens again until the product is saved or Cancel is clicked
        while (showProductForm("Add Product", stallChoice, nameField, priceField, categoryBox)) {
            Stall stall = openStalls.get(stallChoice.getSelectedIndex());
            String name = nameField.getText().trim();
            BigDecimal price = readPrice(priceField);
            Category category = (Category) categoryBox.getSelectedItem();
            try {
                String problem = checkProduct(stall.getStallId(), name, price, 0);
                if (problem == null) {
                    productDAO.add(new Product(name, price, stall.getStallId(), category.getCategoryId()),
                            vendor.getVendorId());
                    UiHelper.showInfo(this, "Product added. It is active in the catalog.");
                    loadProducts();
                    return;
                }
                UiHelper.showError(this, problem);
            } catch (SQLException e) {
                UiHelper.showError(this, "Could not add the product: " + e.getMessage());
            }
        }
    }

    private void editProduct() {
        Product product = selectedProduct();
        JTextField nameField = new JTextField(product.getProductName(), 25);
        JTextField priceField = new JTextField(product.getUnitPrice().toPlainString(), 10);
        JComboBox<Category> categoryBox = newCategoryBox(product.getCategoryId());

        while (showProductForm("Edit Product", new JLabel(product.getStallName()), nameField, priceField,
                categoryBox)) {
            String name = nameField.getText().trim();
            BigDecimal price = readPrice(priceField);
            Category category = (Category) categoryBox.getSelectedItem();
            try {
                String problem = checkProduct(product.getStallId(), name, price, product.getProductId());
                if (problem == null) {
                    Product changed = new Product(name, price, product.getStallId(), category.getCategoryId());
                    changed.setProductId(product.getProductId());
                    productDAO.update(changed, vendor.getVendorId());
                    String message = "Product saved.";
                    if (price.compareTo(product.getUnitPrice()) != 0) {
                        message += "\nThe new price applies to new orders only; existing orders keep their price.";
                    }
                    UiHelper.showInfo(this, message);
                    loadProducts();
                    return;
                }
                UiHelper.showError(this, problem);
            } catch (SQLException e) {
                UiHelper.showError(this, "Could not save the product: " + e.getMessage());
            }
        }
    }

    private void activateOrDeactivate() {
        Product product = selectedProduct();
        try {
            if (!product.isActive()) {
                productDAO.setActive(product.getProductId(), true, vendor.getVendorId());
                UiHelper.showInfo(this, "Product activated.");
                loadProducts();
                return;
            }
            String question = "Deactivate " + product.getProductName() + "? It will be removed from the catalog.";
            int openOrders = productDAO.countOpenOrdersWith(product.getProductId());
            if (openOrders > 0) {
                question = openOrders + " open order(s) contain this product. They must still be filled.\n" + question;
            }
            if (UiHelper.confirm(this, question)) {
                productDAO.setActive(product.getProductId(), false, vendor.getVendorId());
                UiHelper.showInfo(this, "Product deactivated.");
                loadProducts();
            }
        } catch (SQLException e) {
            UiHelper.showError(this, e.getMessage());
        }
    }

    private void deleteProduct() {
        Product product = selectedProduct();
        if (!UiHelper.confirm(this, "Delete " + product.getProductName() + " permanently?")) {
            return;
        }
        try {
            if (productDAO.delete(product.getProductId(), vendor.getVendorId())) {
                UiHelper.showInfo(this, "Product deleted.");
            } else {
                UiHelper.showError(this, "The product was not deleted.");
            }
            loadProducts();
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not delete the product: " + e.getMessage());
        }
    }
}
