package bigherosix.pasalubong.cheatsheet;

/**
 * A scenario's starting point: which sample account the app logs in as, and which screen it opens.
 *
 * @param who      the account's name, shown on the button
 * @param role     "customer", "vendor", or "none" to stay logged out
 * @param email    the sample account's email
 * @param password the sample account's password (first name in lowercase + 123)
 * @param open     the screen to open: home, catalog, orders, order:ID, manage:ID, pay:ID, account,
 *                 vendor-orders, vendor-today, vendor-order:ID, stalls, products, register or login;
 *                 cart:126x2,127x1 or checkout:126x2,127x1 fill the cart first (product id x quantity)
 */
public record Preset(String who, String role, String email, String password, String open) {

    // What the app does with a preset; MainApp registers one with CheatsheetWindow.setPresetRunner
    public interface Runner {
        void run(Preset preset);
    }

    public boolean loggedOut() {
        return role == null || role.equals("none");
    }

    // The part of "open" before the colon, e.g. "manage" for "manage:50084"
    public String target() {
        String o = open == null ? "home" : open;
        int colon = o.indexOf(':');
        return colon < 0 ? o : o.substring(0, colon);
    }

    // The order number after the colon, or 0
    public int orderId() {
        int colon = open == null ? -1 : open.indexOf(':');
        return colon < 0 ? 0 : Integer.parseInt(open.substring(colon + 1).trim());
    }

    // The items after "cart:" or "checkout:", as product id -> quantity
    public java.util.Map<Integer, Integer> cartItems() {
        java.util.Map<Integer, Integer> items = new java.util.LinkedHashMap<>();
        int colon = open == null ? -1 : open.indexOf(':');
        if (colon >= 0) {
            for (String part : open.substring(colon + 1).split(",")) {
                String[] p = part.trim().split("x");
                items.put(Integer.parseInt(p[0].trim()), p.length > 1 ? Integer.parseInt(p[1].trim()) : 1);
            }
        }
        return items;
    }

    // A short description for buttons, e.g. "Log in as Rafael Domingo, open Manage Order #50084"
    public String describe() {
        String screen = switch (target()) {
            case "catalog" -> "Browse Catalog";
            case "cart" -> "Your Cart with " + cartItems().size() + " items";
            case "checkout" -> "Checkout with " + cartItems().size() + " items";
            case "orders" -> "My Orders";
            case "order", "vendor-order" -> "Order #" + orderId();
            case "manage" -> "Manage Order #" + orderId();
            case "pay" -> "Pay for Order #" + orderId();
            case "account" -> "My Account";
            case "vendor-orders" -> "Orders";
            case "vendor-today" -> "Today's pick-ups";
            case "stalls" -> "My Stalls";
            case "products" -> "My Products";
            case "register" -> "Create an Account";
            case "login" -> "the log-in screen";
            default -> "Home";
        };
        return loggedOut() ? "Log out, open " + screen : "Log in as " + who + ", open " + screen;
    }
}
