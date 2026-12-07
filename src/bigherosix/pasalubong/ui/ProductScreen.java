package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.ProductDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.Category;
import bigherosix.pasalubong.model.Product;
import bigherosix.pasalubong.model.Stall;
import bigherosix.pasalubong.util.Validator;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

// UI-12: Product Management
public class ProductScreen extends Screen {

    private final int vendorId;
    private final ProductDAO productDAO = new ProductDAO();
    private final StallDAO stallDAO = new StallDAO();

    private final JComboBox<String> stallBox = new JComboBox<>();
    private final JComboBox<String> statusBox = new JComboBox<>(new String[]{UiUtil.ANY, "Active", "Inactive"});
    private final DefaultTableModel model = UiUtil.tableModel("Product", "Price", "Category", "Status");
    private final JTable table = UiUtil.table(model);
    private final JButton editButton = new JButton("Edit");
    private final JButton activeButton = new JButton("Deactivate");
    private final JButton deleteButton = UiUtil.dangerButton("Delete");
    private final JLabel deleteHint = UiUtil.hint(" ");

    private List<Stall> stalls = new ArrayList<>();
    private List<Category> categories = new ArrayList<>();
    private List<Product> products = new ArrayList<>();

    // stallFilter is set when opened from a stall (UI-11), or null from the Vendor Home
    public ProductScreen(MainApp app, int vendorId, Integer stallFilter) {
        super(app);
        this.vendorId = vendorId;

        run(() -> {
            stalls = stallDAO.findByVendor(conn(), vendorId);
            categories = productDAO.findCategories(conn());
        });
        stallBox.addItem(UiUtil.ANY);
        for (Stall s : stalls) {
            stallBox.addItem(s.getStallName());
            if (stallFilter != null && s.getStallId() == stallFilter) {
                stallBox.setSelectedItem(s.getStallName());
            }
        }

        JButton addButton = new JButton("Add Product");
        JButton backButton = UiUtil.secondaryButton("Back");
        stallBox.addActionListener(e -> applyFilter());
        statusBox.addActionListener(e -> applyFilter());
        addButton.addActionListener(e -> addProduct());
        editButton.addActionListener(e -> editProduct(selectedProduct()));
        activeButton.addActionListener(e -> activateOrDeactivate(selectedProduct()));
        deleteButton.addActionListener(e -> deleteProduct(selectedProduct()));
        backButton.addActionListener(e -> app.back());
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        UiUtil.badgeColumn(table, 3);   // Active / Inactive badge

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(UiUtil.row(UiUtil.title("My Products")));
        top.add(UiUtil.row(new JLabel("Stall"), stallBox, new JLabel("Status"), statusBox));
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(UiUtil.row(addButton, editButton, activeButton, deleteButton, backButton, deleteHint), BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        // Index 0 of each filter is "Any"
        Integer stallId = stallBox.getSelectedIndex() > 0 ? stalls.get(stallBox.getSelectedIndex() - 1).getStallId() : null;
        Boolean active = statusBox.getSelectedIndex() > 0 ? statusBox.getSelectedIndex() == 1 : null;
        int selected = table.getSelectedRow();
        run(() -> {
            products = productDAO.findByVendor(conn(), vendorId, stallId, active);
            model.setRowCount(0);
            for (Product p : products) {
                model.addRow(new Object[]{p.getProductName(), UiUtil.peso(p.getUnitPrice()), p.getCategoryName(),
                        p.isActive() ? "Active" : "Inactive"});
            }
        });
        // Keep the same row selected after the list is read again
        if (selected >= 0 && selected < model.getRowCount()) {
            table.setRowSelectionInterval(selected, selected);
        }
        updateButtons();
    }

    // A new filter shows a different list, so nothing stays selected
    private void applyFilter() {
        table.clearSelection();
        refresh();
    }

    private Product selectedProduct() {
        int row = table.getSelectedRow();
        return row < 0 ? null : products.get(row);
    }

    private void updateButtons() {
        Product product = selectedProduct();
        editButton.setEnabled(product != null);
        activeButton.setEnabled(product != null);
        activeButton.setText(product != null && !product.isActive() ? "Activate" : "Deactivate");
        deleteButton.setEnabled(false);
        deleteHint.setText(" ");
        if (product != null) {
            // A product can be deleted only if it was never ordered
            run(() -> {
                boolean canDelete = !productDAO.wasOrdered(conn(), product.getProductId());
                deleteButton.setEnabled(canDelete);
                if (!canDelete) {
                    deleteHint.setText("Delete: this product was ordered before. Deactivate it instead.");
                }
            });
        }
    }

    // Products can only be added to the vendor's own open stalls
    private void addProduct() {
        List<Stall> openStalls = new ArrayList<>();
        for (Stall s : stalls) {
            if (s.isActive()) {
                openStalls.add(s);
            }
        }
        if (openStalls.isEmpty()) {
            UiUtil.showWarning(this, "You have no open stall. Add or reopen a stall first.");
            return;
        }
        JComboBox<String> stallChoice = new JComboBox<>();
        for (Stall s : openStalls) {
            stallChoice.addItem(s.getStallName());
        }
        JTextField nameField = new JTextField(25);
        JTextField priceField = new JTextField(10);
        JComboBox<String> categoryBox = categoryBox(null);

        while (JOptionPane.showConfirmDialog(this,
                UiUtil.form("Stall", stallChoice, "Product Name", nameField, "Unit Price", priceField,
                        "Category", categoryBox),
                "Add Product", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            Stall stall = openStalls.get(stallChoice.getSelectedIndex());
            String name = nameField.getText().trim();
            BigDecimal price = readPrice(priceField);
            Category category = categories.get(categoryBox.getSelectedIndex());
            try {
                String problem = checkProduct(stall.getStallId(), name, price, 0);
                if (problem == null) {
                    productDAO.add(conn(), stall.getStallId(), name, price, category.getCategoryId());
                    UiUtil.showMessage(this, "Product added. It is active in the catalog.");
                    refresh();
                    return;
                }
                UiUtil.showWarning(this, problem);
            } catch (SQLException e) {
                UiUtil.showError(this, e);
            }
        }
    }

    private void editProduct(Product product) {
        JTextField nameField = new JTextField(product.getProductName(), 25);
        JTextField priceField = new JTextField(product.getUnitPrice().toPlainString(), 10);
        JComboBox<String> categoryBox = categoryBox(product.getCategoryName());

        while (JOptionPane.showConfirmDialog(this,
                UiUtil.form("Stall", new JLabel(product.getStallName()), "Product Name", nameField,
                        "Unit Price", priceField, "Category", categoryBox),
                "Edit Product", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            String name = nameField.getText().trim();
            BigDecimal price = readPrice(priceField);
            Category category = categories.get(categoryBox.getSelectedIndex());
            try {
                String problem = checkProduct(product.getStallId(), name, price, product.getProductId());
                if (problem == null) {
                    productDAO.update(conn(), product.getProductId(), vendorId, name, price, category.getCategoryId());
                    String message = "Product saved.";
                    if (price.compareTo(product.getUnitPrice()) != 0) {
                        message += "\nThe new price applies to new orders only; existing orders keep their price.";
                    }
                    UiUtil.showMessage(this, message);
                    refresh();
                    return;
                }
                UiUtil.showWarning(this, problem);
            } catch (SQLException e) {
                UiUtil.showError(this, e);
            }
        }
    }

    private JComboBox<String> categoryBox(String selected) {
        JComboBox<String> box = new JComboBox<>();
        for (Category c : categories) {
            box.addItem(c.getCategoryName());
        }
        if (selected != null) {
            box.setSelectedItem(selected);
        }
        return box;
    }

    // Returns null when the text is not a number
    private BigDecimal readPrice(JTextField field) {
        try {
            return new BigDecimal(field.getText().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Returns the problem with the product form, or null when it can be saved
    private String checkProduct(int stallId, String name, BigDecimal price, int productId) throws SQLException {
        if (name.isEmpty()) {
            return "The product name is required.";
        }
        if (Validator.isTooLong(name, Validator.MAX_NAME)) {
            return "The product name can have at most " + Validator.MAX_NAME + " characters.";
        }
        if (price == null || !Validator.isValidPrice(price)) {
            return "Enter a price from 0.01 to 99,999,999.99 with at most 2 decimals, for example 150.00.";
        }
        if (productDAO.isNameTaken(conn(), stallId, name, productId)) {
            return "This stall already has a product with this name.";
        }
        return null;
    }

    private void activateOrDeactivate(Product product) {
        run(() -> {
            if (!product.isActive()) {
                productDAO.setActive(conn(), product.getProductId(), vendorId, true);
                UiUtil.showMessage(this, "Product activated.");
                refresh();
                return;
            }
            String question = "Deactivate " + product.getProductName() + "? It will be removed from the catalog.";
            int openOrders = productDAO.countOpenOrdersWith(conn(), product.getProductId());
            if (openOrders > 0) {
                question = openOrders + " open order(s) contain this product. They must still be filled.\n" + question;
            }
            if (UiUtil.confirm(this, question)) {
                productDAO.setActive(conn(), product.getProductId(), vendorId, false);
                UiUtil.showMessage(this, "Product deactivated.");
                refresh();
            }
        });
    }

    private void deleteProduct(Product product) {
        if (!UiUtil.confirm(this, "Delete " + product.getProductName() + " permanently?")) {
            return;
        }
        run(() -> {
            productDAO.delete(conn(), product.getProductId(), vendorId);
            UiUtil.showMessage(this, "Product deleted.");
            refresh();
        });
    }
}
