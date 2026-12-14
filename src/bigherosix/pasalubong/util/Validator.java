package bigherosix.pasalubong.util;

import java.math.BigDecimal;

// Application-based constraints (Module 5-1), checked in code before a row is saved.
// The database CHECK, UNIQUE and NOT NULL constraints are the second safety net.
public class Validator {

    // Column sizes in BigHeroSixFin.sql: names and emails VARCHAR(100), addresses VARCHAR(255),
    // contact numbers CHAR(11), prices DECIMAL(10,2)
    public static final int MAX_NAME = 100;
    public static final int MAX_ADDRESS = 255;
    public static final int CONTACT_LENGTH = 11;
    public static final int MIN_PASSWORD = 6;
    public static final BigDecimal MAX_PRICE = new BigDecimal("99999999.99");

    public static boolean isTooLong(String text, int max) {
        return text.length() > max;
    }

    // Same rule as CHECK (email LIKE '%_@_%._%'): something, @, something, a dot, something;
    // no spaces and only one @
    public static boolean isValidEmail(String email) {
        int at = email.indexOf('@');
        if (at < 1 || at != email.lastIndexOf('@') || email.contains(" ")) {
            return false;
        }
        int dot = email.lastIndexOf('.');
        return dot > at + 1 && dot < email.length() - 1;
    }

    // Same rule as CHECK (contactno LIKE '09_________'), plus: every character is a digit
    public static boolean isValidContactNo(String contactNo) {
        if (contactNo.length() != CONTACT_LENGTH || !contactNo.startsWith("09")) {
            return false;
        }
        for (int i = 0; i < contactNo.length(); i++) {
            if (!Character.isDigit(contactNo.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    public static boolean isValidPassword(String password) {
        return password.length() >= MIN_PASSWORD;
    }

    // Same rule as CHECK (unitprice > 0), and it must fit DECIMAL(10,2): at most 99,999,999.99
    // with at most 2 decimals
    public static boolean isValidPrice(BigDecimal price) {
        return price.compareTo(BigDecimal.ZERO) > 0
                && price.compareTo(MAX_PRICE) <= 0
                && price.stripTrailingZeros().scale() <= 2;
    }
}
