package bigherosix.pasalubong.util;

/** Simple input checks used by the forms before anything is saved. */
public class Validator {

    // name@domain.something
    public static boolean isValidEmail(String email) {
        int at = email.indexOf('@');
        int dot = email.lastIndexOf('.');
        return at > 0 && dot > at + 1 && dot < email.length() - 1 && email.indexOf(' ') == -1;
    }

    // 09 followed by 9 digits
    public static boolean isValidContactNo(String contactNo) {
        if (contactNo.length() != 11 || !contactNo.startsWith("09")) {
            return false;
        }
        for (int i = 0; i < contactNo.length(); i++) {
            if (!Character.isDigit(contactNo.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    // at least 6 characters
    public static boolean isValidPassword(String password) {
        return password.length() >= 6;
    }
}
