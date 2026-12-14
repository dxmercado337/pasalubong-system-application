package bigherosix.pasalubong.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Model / data transfer object for one row of the vw_order_summary view (order header, customer,
// stall, total and payment), plus two time checks done with the database clock (NOW())
public class OrderSummary {
    private int preorderId;
    private LocalDateTime preorderDateTime;
    private LocalDateTime pickupDateTime;
    private String orderStatus;
    private LocalDateTime pickedUpDateTime;
    private String cancelledBy;
    private int customerId;
    private String customerName;
    private String customerContact;
    private int stallId;
    private String stallName;
    private int vendorId;
    private int itemCount;
    private BigDecimal orderTotal;
    private String paymentMethod;   // null if the order was cancelled before payment
    private String paymentStatus;
    private String referenceNo;
    private LocalDateTime paidDateTime;
    private boolean twoHoursBeforePickup;
    private boolean beforePickup;

    public int getPreorderId() { return preorderId; }
    public void setPreorderId(int preorderId) { this.preorderId = preorderId; }
    public LocalDateTime getPreorderDateTime() { return preorderDateTime; }
    public void setPreorderDateTime(LocalDateTime preorderDateTime) { this.preorderDateTime = preorderDateTime; }
    public LocalDateTime getPickupDateTime() { return pickupDateTime; }
    public void setPickupDateTime(LocalDateTime pickupDateTime) { this.pickupDateTime = pickupDateTime; }
    public String getOrderStatus() { return orderStatus; }
    public void setOrderStatus(String orderStatus) { this.orderStatus = orderStatus; }
    public LocalDateTime getPickedUpDateTime() { return pickedUpDateTime; }
    public void setPickedUpDateTime(LocalDateTime pickedUpDateTime) { this.pickedUpDateTime = pickedUpDateTime; }
    public String getCancelledBy() { return cancelledBy; }
    public void setCancelledBy(String cancelledBy) { this.cancelledBy = cancelledBy; }
    public int getCustomerId() { return customerId; }
    public void setCustomerId(int customerId) { this.customerId = customerId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getCustomerContact() { return customerContact; }
    public void setCustomerContact(String customerContact) { this.customerContact = customerContact; }
    public int getStallId() { return stallId; }
    public void setStallId(int stallId) { this.stallId = stallId; }
    public String getStallName() { return stallName; }
    public void setStallName(String stallName) { this.stallName = stallName; }
    public int getVendorId() { return vendorId; }
    public void setVendorId(int vendorId) { this.vendorId = vendorId; }
    public int getItemCount() { return itemCount; }
    public void setItemCount(int itemCount) { this.itemCount = itemCount; }
    public BigDecimal getOrderTotal() { return orderTotal; }
    public void setOrderTotal(BigDecimal orderTotal) { this.orderTotal = orderTotal; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
    public String getReferenceNo() { return referenceNo; }
    public void setReferenceNo(String referenceNo) { this.referenceNo = referenceNo; }
    public LocalDateTime getPaidDateTime() { return paidDateTime; }
    public void setPaidDateTime(LocalDateTime paidDateTime) { this.paidDateTime = paidDateTime; }
    public boolean isTwoHoursBeforePickup() { return twoHoursBeforePickup; }
    public void setTwoHoursBeforePickup(boolean twoHoursBeforePickup) { this.twoHoursBeforePickup = twoHoursBeforePickup; }
    public boolean isBeforePickup() { return beforePickup; }
    public void setBeforePickup(boolean beforePickup) { this.beforePickup = beforePickup; }

    public boolean isOpen() {
        return "In Progress".equals(orderStatus) || "Ready for Pickup".equals(orderStatus);
    }

    public boolean isCash() {
        return "Cash-in-Hand".equals(paymentMethod);
    }

    // The customer may change the order (UI-07): In Progress and at least 2 hours before pick-up
    public boolean canBeChanged() {
        return "In Progress".equals(orderStatus) && twoHoursBeforePickup;
    }

    // Items and the payment method can only change while the payment is still Pending
    public boolean isPaymentPending() {
        return "Pending".equals(paymentStatus);
    }

    // Pay Now (UI-06): open QRPH or card order with a Pending payment, before the pick-up time
    public boolean canPayOnline() {
        return isOpen() && paymentMethod != null && !isCash() && isPaymentPending() && beforePickup;
    }
}
