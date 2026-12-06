package bigherosix.pasalubong.util;

import java.io.Console;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

// Reads and checks console input, so a typing mistake never closes the app
public class ConsoleUtil {

    private static final Scanner SCANNER = new Scanner(System.in);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    public static void printHeader(String title) {
        System.out.println();
        System.out.println("==================================================================");
        System.out.println(" " + title);
        System.out.println("==================================================================");
    }

    public static String readLine(String prompt) {
        System.out.print(prompt);
        if (!SCANNER.hasNextLine()) {
            // The input was closed (for example Ctrl+Z), so nothing more can be read
            System.out.println();
            System.exit(0);
        }
        return SCANNER.nextLine().trim();
    }

    public static String readRequired(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println("This field is required.");
        }
    }

    // Shows the current value; pressing Enter keeps it
    public static String readText(String label, String current) {
        String value = readLine(label + " [" + current + "]: ");
        return value.isEmpty() ? current : value;
    }

    public static String readPassword(String prompt) {
        Console console = System.console();
        if (console != null) {
            char[] typed = console.readPassword(prompt);
            return typed == null ? "" : new String(typed);
        }
        // No real terminal (for example the IDE's run window), so the characters cannot be hidden
        return readLine(prompt);
    }

    public static String readNewPassword() {
        while (true) {
            String password = readPassword("Password (at least 6 characters): ");
            if (!Validator.isValidPassword(password)) {
                System.out.println("The password must be at least 6 characters.");
                continue;
            }
            String confirm = readPassword("Confirm Password: ");
            if (password.equals(confirm)) {
                return password;
            }
            System.out.println("The passwords do not match.");
        }
    }

    // current = null means the field is required; otherwise Enter keeps the current value
    public static String readEmail(String label, String current) {
        while (true) {
            String email = current == null ? readRequired(label + ": ") : readText(label, current);
            if (Validator.isValidEmail(email)) {
                return email;
            }
            System.out.println("Enter an email in the form name@domain.com.");
        }
    }

    public static String readContactNo(String label, String current) {
        while (true) {
            String contactNo = current == null ? readRequired(label + ": ") : readText(label, current);
            if (Validator.isValidContactNo(contactNo)) {
                return contactNo;
            }
            System.out.println("The contact number must be 09 followed by 9 digits.");
        }
    }

    public static int readInt(String prompt, int min, int max) {
        while (true) {
            String value = readLine(prompt);
            try {
                int number = Integer.parseInt(value);
                if (number >= min && number <= max) {
                    return number;
                }
            } catch (NumberFormatException e) {
                // handled below
            }
            System.out.println(max == Integer.MAX_VALUE ? "Enter a number." : "Enter a number from " + min + " to " + max + ".");
        }
    }

    // Returns null when the user presses Enter
    public static Integer readOptionalInt(String prompt, int min, int max) {
        while (true) {
            String value = readLine(prompt);
            if (value.isEmpty()) {
                return null;
            }
            try {
                int number = Integer.parseInt(value);
                if (number >= min && number <= max) {
                    return number;
                }
            } catch (NumberFormatException e) {
                // handled below
            }
            System.out.println("Enter a number from " + min + " to " + max + ", or press Enter to skip.");
        }
    }

    // Lets the user pick one of the options; Enter returns null when allowBlank is true
    public static String chooseOption(String title, String[] options, boolean allowBlank) {
        System.out.println(title);
        for (int i = 0; i < options.length; i++) {
            System.out.println("  [" + (i + 1) + "] " + options[i]);
        }
        String prompt = allowBlank ? "Choose (Enter = any): " : "Choose: ";
        if (allowBlank) {
            Integer choice = readOptionalInt(prompt, 1, options.length);
            return choice == null ? null : options[choice - 1];
        }
        return options[readInt(prompt, 1, options.length) - 1];
    }

    public static LocalDate readDate(String prompt) {
        while (true) {
            LocalDate date = readOptionalDate(prompt);
            if (date != null) {
                return date;
            }
            System.out.println("This field is required.");
        }
    }

    public static LocalDate readOptionalDate(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (value.isEmpty()) {
                return null;
            }
            try {
                return LocalDate.parse(value);
            } catch (DateTimeParseException e) {
                System.out.println("Use the format yyyy-MM-dd, for example 2026-12-20.");
            }
        }
    }

    // current = null means the field is required; otherwise Enter keeps the current value
    public static LocalTime readTime(String label, LocalTime current) {
        while (true) {
            String value = current == null ? readLine(label + " (HH:mm): ")
                    : readLine(label + " (HH:mm) [" + format(current) + "]: ");
            if (value.isEmpty() && current != null) {
                return current;
            }
            try {
                return LocalTime.parse(value, TIME);
            } catch (DateTimeParseException e) {
                System.out.println("Use the 24-hour format HH:mm, for example 14:30.");
            }
        }
    }

    // Pick-up time picker: only times inside the stall's opening hours are accepted
    public static LocalTime readTimeBetween(String label, LocalTime open, LocalTime close) {
        while (true) {
            LocalTime time = readTime(label + ", " + format(open) + " to " + format(close), null);
            if (!time.isBefore(open) && !time.isAfter(close)) {
                return time;
            }
            System.out.println("Choose a time between " + format(open) + " and " + format(close) + ".");
        }
    }

    // current = null means the field is required; otherwise Enter keeps the current value
    public static BigDecimal readPrice(String label, BigDecimal current) {
        while (true) {
            String value = current == null ? readLine(label + ": ") : readLine(label + " [" + current + "]: ");
            if (value.isEmpty() && current != null) {
                return current;
            }
            try {
                BigDecimal price = new BigDecimal(value);
                if (Validator.isValidPrice(price)) {
                    return price;
                }
            } catch (NumberFormatException e) {
                // handled below
            }
            System.out.println("Enter a price above 0 with at most 2 decimals, for example 150.00.");
        }
    }

    public static BigDecimal readOptionalPrice(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (value.isEmpty()) {
                return null;
            }
            try {
                BigDecimal price = new BigDecimal(value);
                if (Validator.isValidPrice(price)) {
                    return price;
                }
            } catch (NumberFormatException e) {
                // handled below
            }
            System.out.println("Enter a price above 0, or press Enter to skip.");
        }
    }

    public static boolean confirm(String question) {
        while (true) {
            String answer = readLine(question + " (y/n): ");
            if (answer.equals("y") || answer.equals("Y")) {
                return true;
            }
            if (answer.equals("n") || answer.equals("N")) {
                return false;
            }
            System.out.println("Type y for yes or n for no.");
        }
    }

    // Messages raised by our procedures and trigger (SIGNAL SQLSTATE '45000') are shown as-is
    public static void showError(SQLException e) {
        if ("45000".equals(e.getSQLState())) {
            System.out.println(">> " + e.getMessage());
        } else {
            System.out.println(">> Database error: " + e.getMessage());
        }
    }

    public static String peso(BigDecimal amount) {
        return amount == null ? "-" : String.format("P%,.2f", amount);
    }

    public static String format(LocalDateTime dateTime) {
        return dateTime == null ? "-" : dateTime.format(DATE_TIME);
    }

    public static String format(LocalTime time) {
        return time == null ? "-" : time.format(TIME);
    }
}
