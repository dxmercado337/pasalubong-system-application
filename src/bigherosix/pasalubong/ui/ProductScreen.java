package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.ProductDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.Category;
import bigherosix.pasalubong.model.Product;
import bigherosix.pasalubong.model.Stall;
import bigherosix.pasalubong.model.Vendor;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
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

    private final Vendor vendor;
    private final ProductDAO productDAO = new ProductDAO();
    private List<Product> products = new ArrayList<>();

    private final DefaultTableModel model = UiHelper.newTableModel(new String[]{
            "Product", "Price", "Category", "Stall", "Status"});
    private final JTable table = UiHelper.newTable(model);

    private final JTextField nameField = new JTextField(25);
    private final JTextField priceField = new JTextField(10);
    private final JComboBox<Category> categoryBox = new JComboBox<>();
    private final JComboBox<Stall> stallBox = new JComboBox<>();

    public ProductScreen(Vendor vendor) {
        this.vendor = vendor;

        setTitle("PA-Salubong - My Products");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // choices for the form: all categories, and the vendor's open stalls
        try {
            for (Category c : productDAO.findCategories()) {
                categoryBox.addItem(c);
            }
            for (Stall s : new StallDAO().findByVendor(vendor.getVendorId())) {
                if (s.isActive()) {
                    stallBox.addItem(s);
                }
            }
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not load the choices: " + e.getMessage());
        }

        table.getSelectionModel().addListSelectionListener(e -> fillForm());

        JPanel form = UiHelper.newForm(
                new String[]{"Product name:", "Price:", "Category:", "Stall (for new products):"},
                new JComponent[]{nameField, priceField, categoryBox, stallBox});
        form.setBorder(BorderFactory.createTitledBorder("Product Details"));

        JButton addButton = new JButton("Add Product");
        JButton updateButton = new JButton("Save Changes");
        JButton activeButton = new JButton("Activate / Deactivate");
        JButton deleteButton = UiHelper.newDangerButton("Delete");
        JButton backButton = UiHelper.newSecondaryButton("Back");
        addButton.addActionListener(e -> addProduct());
        updateButton.addActionListener(e -> updateProduct());
        activeButton.addActionListener(e -> toggleActive());
        deleteButton.addActionListener(e -> deleteProduct());
        backButton.addActionListener(e -> {
            new VendorHomeScreen(vendor).setVisible(true);
            dispose();
        });

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(form, BorderLayout.CENTER);
        bottom.add(UiHelper.newButtonRow(addButton, updateButton, activeButton, deleteButton, backButton),
                BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);
        UiHelper.setPage(this, content);

        loadProducts();
        setSize(920, 670);
        setLocationRelativeTo(null);
    }

    private void loadProducts() {
        try {
            products = productDAO.findByVendor(vendor.getVendorId());
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not load your products: " + e.getMessage());
            return;
        }
        model.setRowCount(0);
        for (Product p : products) {
            model.addRow(new Object[]{p.getProductName(), UiHelper.money(p.getUnitPrice()),
                    p.getCategoryName(), p.getStallName(), p.isActive() ? "Active" : "Inactive"});
        }
    }

    private void fillForm() {
        int row = table.getSelectedRow();
        if (row != -1) {
            Product p = products.get(row);
            nameField.setText(p.getProductName());
            priceField.setText(p.getUnitPrice().toString());
            for (int i = 0; i < categoryBox.getItemCount(); i++) {
                if (categoryBox.getItemAt(i).getCategoryId() == p.getCategoryId()) {
                    categoryBox.setSelectedIndex(i);
                }
            }
        }
    }

    private Product selectedProduct() {
        int row = table.getSelectedRow();
        if (row == -1) {
            UiHelper.showError(this, "Please select a product first.");
            return null;
        }
        return products.get(row);
    }

    // reads the price; returns null (with a message) if it is not valid
    private BigDecimal readPrice() {
        BigDecimal price;
        try {
            price = new BigDecimal(priceField.getText().trim());
        } catch (NumberFormatException e) {
            UiHelper.showError(this, "The price must be a number, for example 150 or 150.50.");
            return null;
        }
        if (price.compareTo(BigDecimal.ZERO) <= 0 || price.scale() > 2) {
            UiHelper.showError(this, "The price must be above 0 with at most 2 decimal places.");
            return null;
        }
        return price;
    }

    private void addProduct() {
        String name = nameField.getText().trim();
        Stall stall = (Stall) stallBox.getSelectedItem();
        Category category = (Category) categoryBox.getSelectedItem();
        if (stall == null) {
            UiHelper.showError(this, "You need an open stall before adding products.");
            return;
        }
        if (name.isEmpty()) {
            UiHelper.showError(this, "The product name is required.");
            return;
        }
        BigDecimal price = readPrice();
        if (price == null) {
            return;
        }
        try {
            if (productDAO.isNameUsed(name, stall.getStallId(), 0)) {
                UiHelper.showError(this, stall.getStallName() + " already has a product with this name.");
                return;
            }
            if (productDAO.add(new Product(name, price, stall.getStallId(), category.getCategoryId()),
                    vendor.getVendorId())) {
                UiHelper.showInfo(this, "The product was added.");
            } else {
                UiHelper.showError(this, "Products can only be added to your own open stalls.");
            }
            loadProducts();
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not add the product: " + e.getMessage());
        }
    }

    private void updateProduct() {
        Product p = selectedProduct();
        if (p == null) {
            return;
        }
        String name = nameField.getText().trim();
        Category category = (Category) categoryBox.getSelectedItem();
        if (name.isEmpty()) {
            UiHelper.showError(this, "The product name is required.");
            return;
        }
        BigDecimal price = readPrice();
        if (price == null) {
            return;
        }
        try {
            if (productDAO.isNameUsed(name, p.getStallId(), p.getProductId())) {
                UiHelper.showError(this, p.getStallName() + " already has a product with this name.");
                return;
            }
            Product changed = new Product(name, price, p.getStallId(), category.getCategoryId());
            changed.setProductId(p.getProductId());
            if (productDAO.update(changed, vendor.getVendorId())) {
                UiHelper.showInfo(this, "The product was saved. A new price only applies to new orders.");
            } else {
                UiHelper.showError(this, "The product was not saved.");
            }
            loadProducts();
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not save the product: " + e.getMessage());
        }
    }

    private void toggleActive() {
        Product p = selectedProduct();
        if (p == null) {
            return;
        }
        try {
            String question = (p.isActive() ? "Deactivate " : "Activate ") + p.getProductName() + "?";
            if (p.isActive()) {
                int open = productDAO.countOpenOrdersWith(p.getProductId());
                if (open > 0) {
                    question = question + "\n" + open + " open order(s) contain this product. "
                            + "They must still be filled.";
                }
            }
            if (!UiHelper.confirm(this, question)) {
                return;
            }
            if (!productDAO.setActive(p.getProductId(), !p.isActive(), vendor.getVendorId())) {
                UiHelper.showError(this, "The product was not changed.");
            }
            loadProducts();
        } catch (SQLException e) {
            UiHelper.showError(this, e.getMessage());
        }
    }

    private void deleteProduct() {
        Product p = selectedProduct();
        if (p == null) {
            return;
        }
        if (p.getOrderCount() > 0) {
            UiHelper.showError(this, "This product was ordered before, so it cannot be deleted.\n"
                    + "Deactivate it instead.");
            return;
        }
        if (!UiHelper.confirm(this, "Delete " + p.getProductName() + "? This cannot be undone.")) {
            return;
        }
        try {
            if (!productDAO.delete(p.getProductId(), vendor.getVendorId())) {
                UiHelper.showError(this, "The product was not deleted.");
            }
            loadProducts();
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not delete the product: " + e.getMessage());
        }
    }
}
