package bigherosix.pasalubong.util;

import java.math.BigDecimal;

// Field rules from UI-02 and UI-12; the database CHECK constraints are the second safety net
public class Validator {

    public static boolean isValidEmail(String email) {
        return email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    }

    public static boolean isValidContactNo(String contactNo) {
        return contactNo.matches("09\\d{9}");
    }

    public static boolean isValidPassword(String password) {
        return password.length() >= 6;
    }

    // Price must be above 0 with at most 2 decimals
    public static boolean isValidPrice(BigDecimal price) {
        return price.compareTo(BigDecimal.ZERO) > 0 && price.stripTrailingZeros().scale() <= 2;
    }
}
