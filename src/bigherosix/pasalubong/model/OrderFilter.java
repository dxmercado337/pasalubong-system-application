package bigherosix.pasalubong.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Filters for the order lists (UI-06 and UI-13); a null or empty value means "any"
public class OrderFilter {
    private List<String> statuses = new ArrayList<>();
    private LocalDate orderFrom;
    private LocalDate orderTo;
    private LocalDate pickupFrom;
    private LocalDate pickupTo;
    private Integer stallId;
    private String stallName;
    private String customerName;
    private String paymentMethod;
    private String paymentStatus;

    public List<String> getStatuses() { return statuses; }
    public void setStatuses(List<String> statuses) { this.statuses = statuses; }
    public LocalDate getOrderFrom() { return orderFrom; }
    public void setOrderFrom(LocalDate orderFrom) { this.orderFrom = orderFrom; }
    public LocalDate getOrderTo() { return orderTo; }
    public void setOrderTo(LocalDate orderTo) { this.orderTo = orderTo; }
    public LocalDate getPickupFrom() { return pickupFrom; }
    public void setPickupFrom(LocalDate pickupFrom) { this.pickupFrom = pickupFrom; }
    public LocalDate getPickupTo() { return pickupTo; }
    public void setPickupTo(LocalDate pickupTo) { this.pickupTo = pickupTo; }
    public Integer getStallId() { return stallId; }
    public String getStallName() { return stallName; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public void setStall(Integer stallId, String stallName) {
        this.stallId = stallId;
        this.stallName = stallName;
    }

    // A short text of the active filters, shown above the list
    public String describe() {
        List<String> parts = new ArrayList<>();
        if (!statuses.isEmpty()) parts.add("status " + String.join(" / ", statuses));
        if (orderFrom != null || orderTo != null) parts.add("ordered " + range(orderFrom, orderTo));
        if (pickupFrom != null || pickupTo != null) parts.add("pick-up " + range(pickupFrom, pickupTo));
        if (stallName != null) parts.add("stall " + stallName);
        if (customerName != null) parts.add("customer \"" + customerName + "\"");
        if (paymentMethod != null) parts.add("method " + paymentMethod);
        if (paymentStatus != null) parts.add("payment " + paymentStatus);
        return parts.isEmpty() ? "none" : String.join(", ", parts);
    }

    private String range(LocalDate from, LocalDate to) {
        return (from == null ? "any" : from.toString()) + " to " + (to == null ? "any" : to.toString());
    }
}
