package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.dao.ProductDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Category;
import bigherosix.pasalubong.model.Product;
import bigherosix.pasalubong.model.Stall;
import bigherosix.pasalubong.util.ConsoleUtil;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

// Browse Catalog & Cart (UI-04) and Checkout (UI-05)
public class ShopScreen {

    private static final String[] TOWNS = {"Baguio City", "La Trinidad"};
    static final String[] PAYMENT_METHODS = {"QRPH", "Debit/Credit Card", "Cash-in-Hand"};
    private static final int MAX_QUANTITY = 99;

    private final Connection conn;
    private final int customerId;
    private final List<CartItem> cart;
    private final CustomerOrderScreen orderScreen;
    private final ProductDAO productDAO = new ProductDAO();
    private final StallDAO stallDAO = new StallDAO();
    private final OrderDAO orderDAO = new OrderDAO();

    // Catalog filters; null means "any"
    private Integer categoryId;
    private String categoryName;
    private String town;
    private Integer stallId;
    private String stallName;
    private String keyword;
    private BigDecimal maxPrice;

    public ShopScreen(Connection conn, int customerId, List<CartItem> cart, CustomerOrderScreen orderScreen) {
        this.conn = conn;
        this.customerId = customerId;
        this.cart = cart;
        this.orderScreen = orderScreen;
    }

    // UI-04: Browse Catalog & Cart
    public void run() {
        while (true) {
            try {
                List<Product> products = productDAO.findCatalog(conn, categoryId, town, stallId, keyword, maxPrice);
                ConsoleUtil.printHeader("Browse Catalog & Cart  [UI-04]");
                System.out.println("Filters: " + describeFilters());
                printProducts(products);
                System.out.println("Cart: " + cart.size() + " item(s)"
                        + (cart.isEmpty() ? "" : " from " + cart.get(0).getProduct().getStallName()));
                System.out.println("[1] Add to Cart");
                System.out.println("[2] Search & Filter");
                System.out.println("[3] Clear Filters");
                System.out.println("[4] Stall Details");
                System.out.println("[5] View Cart");
                if (!cart.isEmpty()) {
                    System.out.println("[6] Checkout");
                }
                System.out.println("[0] Back");

                String choice = ConsoleUtil.readLine("Choose: ");
                switch (choice) {
                    case "1" -> addToCart(products);
                    case "2" -> setFilters();
                    case "3" -> clearFilters();
                    case "4" -> showStallDetails();
                    case "5" -> showCart();
                    case "6" -> {
                        if (cart.isEmpty()) {
                            System.out.println("Your cart is empty.");
                        } else {
                            checkout();
                        }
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
            System.out.println("No products match your filters.");
            return;
        }
        System.out.printf("%-5s %-40s %12s  %-28s %s%n", "ID", "Product", "Price", "Stall", "Category");
        for (Product p : products) {
            System.out.printf("%-5d %-40s %12s  %-28s %s%n", p.getProductId(), p.getProductName(),
                    ConsoleUtil.peso(p.getUnitPrice()), p.getStallName(), p.getCategoryName());
        }
    }

    private void addToCart(List<Product> products) {
        int productId = ConsoleUtil.readInt("Product ID (0 = back): ", 0, Integer.MAX_VALUE);
        if (productId == 0) {
            return;
        }
        Product product = findProduct(products, productId);
        if (product == null) {
            System.out.println(">> That product is not in the list above.");
            return;
        }
        int quantity = ConsoleUtil.readInt("Quantity (1-" + MAX_QUANTITY + "): ", 1, MAX_QUANTITY);

        // One order is picked up at one stall, so the cart holds one stall only (BR-06)
        if (!cart.isEmpty() && cart.get(0).getProduct().getStallId() != product.getStallId()) {
            String cartStall = cart.get(0).getProduct().getStallName();
            if (!ConsoleUtil.confirm("Your cart has items from " + cartStall + ". Clear it and start a new cart?")) {
                return;
            }
            cart.clear();
        }

        CartItem existing = findCartItem(productId);
        if (existing == null) {
            cart.add(new CartItem(product, quantity));
        } else if (existing.getQuantity() + quantity > MAX_QUANTITY) {
            System.out.println(">> You can order at most " + MAX_QUANTITY + " of one item.");
            return;
        } else {
            existing.setQuantity(existing.getQuantity() + quantity);
        }
        System.out.println(">> Added " + quantity + " x " + product.getProductName() + " to your cart.");
    }

    // Each filter is asked in turn; Enter means "any"
    private void setFilters() throws SQLException {
        List<Category> categories = productDAO.findCategories(conn);
        String[] categoryNames = new String[categories.size()];
        for (int i = 0; i < categories.size(); i++) {
            categoryNames[i] = categories.get(i).getCategoryName();
        }
        categoryName = ConsoleUtil.chooseOption("Category:", categoryNames, true);
        categoryId = null;
        for (Category c : categories) {
            if (c.getCategoryName().equals(categoryName)) {
                categoryId = c.getCategoryId();
            }
        }

        town = ConsoleUtil.chooseOption("Town:", TOWNS, true);

        Stall stall = chooseCatalogStall(true);
        stallId = stall == null ? null : stall.getStallId();
        stallName = stall == null ? null : stall.getStallName();

        String word = ConsoleUtil.readLine("Search product name (Enter = any): ");
        keyword = word.isEmpty() ? null : word;

        maxPrice = ConsoleUtil.readOptionalPrice("Maximum price (Enter = any): ");
    }

    private void clearFilters() {
        categoryId = null;
        categoryName = null;
        town = null;
        stallId = null;
        stallName = null;
        keyword = null;
        maxPrice = null;
    }

    private String describeFilters() {
        List<String> parts = new ArrayList<>();
        if (categoryName != null) parts.add("category " + categoryName);
        if (town != null) parts.add("town " + town);
        if (stallName != null) parts.add("stall " + stallName);
        if (keyword != null) parts.add("name has \"" + keyword + "\"");
        if (maxPrice != null) parts.add("up to " + ConsoleUtil.peso(maxPrice));
        return parts.isEmpty() ? "none" : String.join(", ", parts);
    }

    // Lets the customer pick one stall that has orderable products; null if skipped
    private Stall chooseCatalogStall(boolean allowBlank) throws SQLException {
        List<Stall> stalls = stallDAO.findCatalogStalls(conn);
        if (stalls.isEmpty()) {
            System.out.println("No stall has products to order right now.");
            return null;
        }
        String[] names = new String[stalls.size()];
        for (int i = 0; i < stalls.size(); i++) {
            names[i] = stalls.get(i).getStallName();
        }
        String name = ConsoleUtil.chooseOption("Stall:", names, allowBlank);
        for (Stall s : stalls) {
            if (s.getStallName().equals(name)) {
                return s;
            }
        }
        return null;
    }

    private void showStallDetails() throws SQLException {
        Stall chosen = chooseCatalogStall(false);
        if (chosen == null) {
            return;
        }
        Stall stall = stallDAO.findById(conn, chosen.getStallId());
        System.out.println();
        System.out.println(stall.getStallName());
        System.out.println("  Address : " + stall.getStallAddress());
        System.out.println("  Hours   : " + hours(stall));
        System.out.println("  Vendor  : " + stall.getOwnerName() + ", " + stall.getVendorContact());
        ConsoleUtil.readLine("Press Enter to go back.");
    }

    // The cart: change quantities with + and -, remove items, or check out
    private void showCart() throws SQLException {
        while (true) {
            ConsoleUtil.printHeader("Your Cart  [UI-04]");
            if (cart.isEmpty()) {
                System.out.println("Your cart is empty.");
                ConsoleUtil.readLine("Press Enter to go back.");
                return;
            }
            printCart();
            System.out.println("[1] + Quantity");
            System.out.println("[2] - Quantity");
            System.out.println("[3] Remove Item");
            System.out.println("[4] Checkout");
            System.out.println("[0] Back");
            String choice = ConsoleUtil.readLine("Choose: ");
            switch (choice) {
                case "1" -> changeCartQuantity(1);
                case "2" -> changeCartQuantity(-1);
                case "3" -> {
                    CartItem item = chooseCartItem();
                    cart.remove(item);
                    System.out.println(">> Removed " + item.getProduct().getProductName() + ".");
                }
                case "4" -> {
                    if (checkout()) {
                        return;
                    }
                }
                case "0" -> {
                    return;
                }
                default -> System.out.println("Invalid option.");
            }
        }
    }

    private void printCart() {
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < cart.size(); i++) {
            CartItem item = cart.get(i);
            System.out.printf("[%d] %-40s %3d x %12s = %12s%n", i + 1, item.getProduct().getProductName(),
                    item.getQuantity(), ConsoleUtil.peso(item.getProduct().getUnitPrice()),
                    ConsoleUtil.peso(item.getSubtotal()));
            total = total.add(item.getSubtotal());
        }
        System.out.println("Total: " + ConsoleUtil.peso(total) + "   (pick-up at " + cart.get(0).getProduct().getStallName() + ")");
    }

    private CartItem chooseCartItem() {
        int number = ConsoleUtil.readInt("Item number: ", 1, cart.size());
        return cart.get(number - 1);
    }

    private void changeCartQuantity(int change) {
        CartItem item = chooseCartItem();
        int newQuantity = item.getQuantity() + change;
        if (newQuantity < 1) {
            System.out.println(">> The quantity is already 1. Use Remove Item instead.");
        } else if (newQuantity > MAX_QUANTITY) {
            System.out.println(">> You can order at most " + MAX_QUANTITY + " of one item.");
        } else {
            item.setQuantity(newQuantity);
        }
    }

    // UI-05: Checkout; returns true when an order was placed
    private boolean checkout() throws SQLException {
        if (!refreshCart()) {
            return false;
        }
        Stall stall = stallDAO.findById(conn, cart.get(0).getProduct().getStallId());
        while (true) {
            ConsoleUtil.printHeader("Checkout  [UI-05]");
            printCart();
            System.out.println("Pick-up stall: " + stall.getStallName());
            System.out.println("  " + stall.getStallAddress());
            System.out.println("  Open " + hours(stall));
            System.out.println("[1] Choose Pick-up Time & Place Order");
            System.out.println("[0] Back");
            String choice = ConsoleUtil.readLine("Choose: ");
            if (choice.equals("0")) {
                return false;
            }
            if (!choice.equals("1")) {
                System.out.println("Invalid option.");
                continue;
            }
            try {
                if (placeOrder(stall)) {
                    return true;
                }
            } catch (SQLException e) {
                // The whole order was rolled back; stay on the checkout screen
                ConsoleUtil.showError(e);
            }
        }
    }

    // Re-reads every cart item from vw_catalog; returns false if the customer stops
    private boolean refreshCart() throws SQLException {
        boolean priceChanged = false;
        Iterator<CartItem> it = cart.iterator();
        while (it.hasNext()) {
            CartItem item = it.next();
            Product current = productDAO.findCatalogProduct(conn, item.getProduct().getProductId());
            if (current == null) {
                System.out.println(">> " + item.getProduct().getProductName()
                        + " is no longer available and was removed from your cart.");
                it.remove();
            } else if (current.getUnitPrice().compareTo(item.getProduct().getUnitPrice()) != 0) {
                System.out.println(">> The price of " + current.getProductName() + " changed from "
                        + ConsoleUtil.peso(item.getProduct().getUnitPrice()) + " to "
                        + ConsoleUtil.peso(current.getUnitPrice()) + ".");
                item.setProduct(current);
                priceChanged = true;
            }
        }
        if (cart.isEmpty()) {
            System.out.println(">> Your cart is empty.");
            return false;
        }
        return !priceChanged || ConsoleUtil.confirm("Continue with the new price(s)?");
    }

    // Returns true when the order was saved
    private boolean placeOrder(Stall stall) throws SQLException {
        LocalDate date = ConsoleUtil.readDate("Pick-up date (yyyy-MM-dd): ");
        LocalTime time = ConsoleUtil.readTimeBetween("Pick-up time", stall.getOpenTime(), stall.getCloseTime());
        LocalDateTime pickup = LocalDateTime.of(date, time);
        if (!orderDAO.isValidPickup(conn, stall.getStallId(), pickup)) {
            System.out.println(">> That pick-up time is not allowed. Choose a time at least 2 hours from now,");
            System.out.println("   no more than 30 days ahead, and inside the stall's opening hours.");
            return false;
        }
        String method = ConsoleUtil.chooseOption("Payment method:", PAYMENT_METHODS, false);

        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : cart) {
            total = total.add(item.getSubtotal());
        }
        if (!ConsoleUtil.confirm("Place this order for " + ConsoleUtil.peso(total) + ", pick-up "
                + ConsoleUtil.format(pickup) + ", paid by " + method + "?")) {
            return false;
        }

        int orderId = orderDAO.placeOrder(conn, customerId, stall.getStallId(), pickup, cart, method);
        cart.clear();
        System.out.println(">> Order #" + orderId + " placed. Status: In Progress, payment: Pending.");

        if (!method.equals("Cash-in-Hand")) {
            System.out.println("[1] Pay Now");
            System.out.println("[2] Pay Later");
            if (ConsoleUtil.readInt("Choose: ", 1, 2) == 1) {
                orderScreen.pay(orderId);
            } else {
                System.out.println(">> Remember to pay before your pick-up time.");
            }
        }
        orderScreen.showDetails(orderId);
        return true;
    }

    private Product findProduct(List<Product> products, int productId) {
        for (Product p : products) {
            if (p.getProductId() == productId) {
                return p;
            }
        }
        return null;
    }

    private CartItem findCartItem(int productId) {
        for (CartItem item : cart) {
            if (item.getProduct().getProductId() == productId) {
                return item;
            }
        }
        return null;
    }

    private String hours(Stall stall) {
        return ConsoleUtil.format(stall.getOpenTime()) + " - " + ConsoleUtil.format(stall.getCloseTime());
    }
}
