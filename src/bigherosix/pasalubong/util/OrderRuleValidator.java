package bigherosix.pasalubong.util;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;

public class OrderRuleValidator {

    // Rule 1: Pick-up must be at least 2 hours after order placement and within 30 days
    public static boolean isValidPickupWindow(LocalDateTime orderTime, LocalDateTime pickupTime) {
        long hoursBetween = Duration.between(orderTime, pickupTime).toHours();
        long daysBetween = Duration.between(orderTime, pickupTime).toDays();
        return hoursBetween >= 2 && daysBetween <= 30;
    }

    // Rule 2: Customers can only modify or cancel 'In Progress' orders at least 2 hours before pick-up
    public static boolean canModifyOrCancel(String orderStatus, Timestamp pickupTimestamp) {
        if (!"In Progress".equalsIgnoreCase(orderStatus)) {
            return false;
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime pickup = pickupTimestamp.toLocalDateTime();
        return Duration.between(now, pickup).toHours() >= 2;
    }
}
