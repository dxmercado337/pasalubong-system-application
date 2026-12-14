package bigherosix.pasalubong.model;

import java.time.LocalDate;

// Search options for the order lists (UI-06 and UI-13). A null value means "any".
// OrderDAO passes every field to one fixed query, as WHERE (? IS NULL OR column = ?).
public class OrderFilter {
    private String status;            // orderstatus
    private LocalDate orderFrom;      // DATE(preorderdatetime) range
    private LocalDate orderTo;
    private LocalDate pickupFrom;     // DATE(pickupdatetime) range
    private LocalDate pickupTo;
    private Integer stallId;
    private String stallName;         // only for describe()
    private String customerName;      // part of the name, matched with LIKE
    private String paymentMethod;
    private String paymentStatus;

    public OrderFilter() {
    }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDate getOrderFrom() { return orderFrom; }
    public void setOrderFrom(LocalDate orderFrom) { this.orderFrom = orderFrom; }
    public LocalDate getOrderTo() { return orderTo; }
    public void setOrderTo(LocalDate orderTo) { this.orderTo = orderTo; }
    public LocalDate getPickupFrom() { return pickupFrom; }
    public void setPickupFrom(LocalDate pickupFrom) { this.pickupFrom = pickupFrom; }
    public LocalDate getPickupTo() { return pickupTo; }
    public void setPickupTo(LocalDate pickupTo) { this.pickupTo = pickupTo; }
    public Integer getStallId() { return stallId; }
    public void setStallId(Integer stallId) { this.stallId = stallId; }
    public String getStallName() { return stallName; }
    public void setStallName(String stallName) { this.stallName = stallName; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    // A short text of the active filters, shown above the list
    public String describe() {
        String text = "";
        if (status != null) text = add(text, "status " + status);
        if (orderFrom != null || orderTo != null) text = add(text, "ordered " + range(orderFrom, orderTo));
        if (pickupFrom != null || pickupTo != null) text = add(text, "pick-up " + range(pickupFrom, pickupTo));
        if (stallName != null) text = add(text, "stall " + stallName);
        if (customerName != null) text = add(text, "customer \"" + customerName + "\"");
        if (paymentMethod != null) text = add(text, "method " + paymentMethod);
        if (paymentStatus != null) text = add(text, "payment " + paymentStatus);
        return text.isEmpty() ? "none" : text;
    }

    private String add(String text, String part) {
        return text.isEmpty() ? part : text + ", " + part;
    }

    private String range(LocalDate from, LocalDate to) {
        return (from == null ? "any" : from.toString()) + " to " + (to == null ? "any" : to.toString());
    }
}
