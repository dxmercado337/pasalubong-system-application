package bigherosix.pasalubong.util;

import java.math.BigDecimal;

// Field rules from UI-02 and UI-12; the database CHECK constraints are the second safety net
public class Validator {

    // Column sizes in BigHeroSixFin.sql: names and emails VARCHAR(100), addresses VARCHAR(255),
    // prices DECIMAL(10,2)
    public static final int MAX_NAME = 100;
    public static final int MAX_ADDRESS = 255;
    public static final BigDecimal MAX_PRICE = new BigDecimal("99999999.99");

    public static boolean isTooLong(String text, int max) {
        return text.length() > max;
    }

    public static boolean isValidEmail(String email) {
        return email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    }

    public static boolean isValidContactNo(String contactNo) {
        return contactNo.matches("09\\d{9}");
    }

    public static boolean isValidPassword(String password) {
        return password.length() >= 6;
    }

    // Price must be above 0, at most 99,999,999.99, with at most 2 decimals
    public static boolean isValidPrice(BigDecimal price) {
        return price.compareTo(BigDecimal.ZERO) > 0 && price.compareTo(MAX_PRICE) <= 0
                && price.stripTrailingZeros().scale() <= 2;
    }
}
