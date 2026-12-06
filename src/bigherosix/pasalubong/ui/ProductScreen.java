package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.ProductDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.Category;
import bigherosix.pasalubong.model.Product;
import bigherosix.pasalubong.model.Stall;
import bigherosix.pasalubong.util.ConsoleUtil;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// Product Management (UI-12)
public class ProductScreen {

    private final Connection conn;
    private final int vendorId;
    private final ProductDAO productDAO = new ProductDAO();
    private final StallDAO stallDAO = new StallDAO();

    // Filters; null means "any"
    private Integer stallId;
    private Boolean active;

    public ProductScreen(Connection conn, int vendorId) {
        this.conn = conn;
        this.vendorId = vendorId;
    }

    // stallFilter is set when opened from a stall (UI-11), or null from the Vendor Home
    public void run(Integer stallFilter) {
        stallId = stallFilter;
        while (true) {
            try {
                List<Product> products = productDAO.findByVendor(conn, vendorId, stallId, active);
                ConsoleUtil.printHeader("My Products  [UI-12 Product Management]");
                System.out.println("Filters: " + describeFilters());
                printProducts(products);
                System.out.println("[1] Add Product");
                System.out.println("[2] Select a Product");
                System.out.println("[3] Filter Products");
                System.out.println("[4] Clear Filters");
                System.out.println("[0] Back");

                String choice = ConsoleUtil.readLine("Choose: ");
                switch (choice) {
                    case "1" -> addProduct();
                    case "2" -> {
                        int productId = ConsoleUtil.readInt("Product ID (0 = back): ", 0, Integer.MAX_VALUE);
                        if (productId != 0) {
                            showProduct(productId);
                        }
                    }
                    case "3" -> setFilters();
                    case "4" -> {
                        stallId = null;
                        active = null;
                    }
                    case "0" -> {
                        return;
                    }
                    default -> System.out.println("Invalid option.");
                }
            } catch (SQLException e) {
                ConsoleUtil.showError(e);
            }
        }
    }

    private void printProducts(List<Product> products) {
        if (products.isEmpty()) {
            System.out.println("No products found.");
            return;
        }
        System.out.printf("%-5s %-40s %12s  %-18s %-28s %s%n", "ID", "Product", "Price", "Category", "Stall", "Status");
        for (Product p : products) {
            System.out.printf("%-5d %-40s %12s  %-18s %-28s %s%n", p.getProductId(), p.getProductName(),
                    ConsoleUtil.peso(p.getUnitPrice()), p.getCategoryName(), p.getStallName(),
                    p.isActive() ? "[Active]" : "[Inactive]");
        }
    }

    private String describeFilters() throws SQLException {
        String text = "";
        if (stallId != null) {
            Stall stall = stallDAO.findById(conn, stallId);
            text += "stall " + stall.getStallName() + "; ";
        }
        if (active != null) {
            text += (active ? "active" : "inactive") + " only; ";
        }
        return text.isEmpty() ? "none" : text;
    }

    private void setFilters() throws SQLException {
        Stall stall = chooseStall(stallDAO.findByVendor(conn, vendorId), true);
        stallId = stall == null ? null : stall.getStallId();
        String status = ConsoleUtil.chooseOption("Status:", new String[]{"Active", "Inactive"}, true);
        active = status == null ? null : status.equals("Active");
    }

    // Products can only be added to the vendor's own open stalls
    private void addProduct() throws SQLException {
        List<Stall> openStalls = new ArrayList<>();
        for (Stall s : stallDAO.findByVendor(conn, vendorId)) {
            if (s.isActive()) {
                openStalls.add(s);
            }
        }
        if (openStalls.isEmpty()) {
            System.out.println(">> You have no open stall. Add or reopen a stall first.");
            return;
        }
        System.out.println("-- Add Product --");
        Stall stall = chooseStall(openStalls, false);
        String name = ConsoleUtil.readRequired("Product Name: ");
        while (productDAO.isNameTaken(conn, stall.getStallId(), name, 0)) {
            System.out.println("This stall already has a product with this name.");
            name = ConsoleUtil.readRequired("Product Name: ");
        }
        BigDecimal price = ConsoleUtil.readPrice("Unit Price", null);
        Category category = chooseCategory(null);
        if (ConsoleUtil.confirm("Add " + name + " for " + ConsoleUtil.peso(price) + " to " + stall.getStallName() + "?")) {
            productDAO.add(conn, stall.getStallId(), name, price, category.getCategoryId());
            System.out.println(">> Product added. It is active in the catalog.");
        }
    }

    // Shows one product with only the actions allowed for it
    private void showProduct(int productId) throws SQLException {
        while (true) {
            Product product = findOwnProduct(productId);
            if (product == null) {
                System.out.println(">> Product " + productId + " is not one of your products.");
                return;
            }
            boolean canDelete = !productDAO.wasOrdered(conn, productId);

            ConsoleUtil.printHeader(product.getProductName() + "  [UI-12]");
            System.out.println("Price    : " + ConsoleUtil.peso(product.getUnitPrice()));
            System.out.println("Category : " + product.getCategoryName());
            System.out.println("Stall    : " + product.getStallName());
            System.out.println("Status   : " + (product.isActive() ? "Active" : "Inactive"));
            System.out.println("[1] Edit");
            System.out.println(product.isActive() ? "[2] Deactivate" : "[2] Activate");
            if (canDelete) {
                System.out.println("[3] Delete");
            } else {
                System.out.println("[-] Delete  (disabled: this product was ordered before. Deactivate it instead.)");
            }
            System.out.println("[0] Back");

            String choice = ConsoleUtil.readLine("Choose: ");
            try {
                if (choice.equals("1")) {
                    editProduct(product);
                } else if (choice.equals("2")) {
                    activateOrDeactivate(product);
                } else if (choice.equals("3") && canDelete) {
                    if (ConsoleUtil.confirm("Delete " + product.getProductName() + " permanently?")) {
                        productDAO.delete(conn, productId, vendorId);
                        System.out.println(">> Product deleted.");
                        return;
                    }
                } else if (choice.equals("0")) {
                    return;
                } else {
                    System.out.println("Invalid option.");
                }
            } catch (SQLException e) {
                ConsoleUtil.showError(e);
            }
        }
    }

    private void editProduct(Product product) throws SQLException {
        System.out.println("Press Enter to keep a value.");
        String name = ConsoleUtil.readText("Product Name", product.getProductName());
        while (productDAO.isNameTaken(conn, product.getStallId(), name, product.getProductId())) {
            System.out.println("This stall already has a product with this name.");
            name = ConsoleUtil.readText("Product Name", product.getProductName());
        }
        BigDecimal price = ConsoleUtil.readPrice("Unit Price", product.getUnitPrice());
        Category category = chooseCategory(product.getCategoryName());
        if (!ConsoleUtil.confirm("Save changes?")) {
            return;
        }
        productDAO.update(conn, product.getProductId(), vendorId, name, price, category.getCategoryId());
        System.out.println(">> Product saved.");
        if (price.compareTo(product.getUnitPrice()) != 0) {
            System.out.println(">> The new price applies to new orders only; existing orders keep their price.");
        }
    }

    private void activateOrDeactivate(Product product) throws SQLException {
        if (!product.isActive()) {
            productDAO.setActive(conn, product.getProductId(), vendorId, true);
            System.out.println(">> Product activated.");
            return;
        }
        int openOrders = productDAO.countOpenOrdersWith(conn, product.getProductId());
        if (openOrders > 0) {
            System.out.println(">> " + openOrders + " open order(s) contain this product. They must still be filled.");
        }
        if (ConsoleUtil.confirm("Deactivate " + product.getProductName() + "? It will be removed from the catalog.")) {
            productDAO.setActive(conn, product.getProductId(), vendorId, false);
            System.out.println(">> Product deactivated.");
        }
    }

    // currentName = null means a choice is required; otherwise Enter keeps the current category
    private Category chooseCategory(String currentName) throws SQLException {
        List<Category> categories = productDAO.findCategories(conn);
        String[] names = new String[categories.size()];
        for (int i = 0; i < categories.size(); i++) {
            names[i] = categories.get(i).getCategoryName();
        }
        String title = currentName == null ? "Category:" : "Category [" + currentName + "]:";
        String chosen = ConsoleUtil.chooseOption(title, names, currentName != null);
        if (chosen == null) {
            chosen = currentName;
        }
        for (Category c : categories) {
            if (c.getCategoryName().equals(chosen)) {
                return c;
            }
        }
        return null;
    }

    private Stall chooseStall(List<Stall> stalls, boolean allowBlank) {
        if (stalls.isEmpty()) {
            return null;
        }
        String[] names = new String[stalls.size()];
        for (int i = 0; i < stalls.size(); i++) {
            names[i] = stalls.get(i).getStallName();
        }
        String chosen = ConsoleUtil.chooseOption("Stall:", names, allowBlank);
        for (Stall s : stalls) {
            if (s.getStallName().equals(chosen)) {
                return s;
            }
        }
        return null;
    }

    private Product findOwnProduct(int productId) throws SQLException {
        for (Product p : productDAO.findByVendor(conn, vendorId, null, null)) {
            if (p.getProductId() == productId) {
                return p;
            }
        }
        return null;
    }
}
