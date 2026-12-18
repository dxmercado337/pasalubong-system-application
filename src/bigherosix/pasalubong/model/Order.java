package bigherosix.pasalubong.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** One row of the vw_order_summary view (an order with its stall, customer and payment). */
public class Order {

    private int preorderId;
    private LocalDateTime preorderDateTime;
    private LocalDateTime pickupDateTime;
    private String orderStatus;
    private String customerName;
    private String customerContact;
    private String stallName;
    private BigDecimal orderTotal;
    private String paymentMethod;
    private String paymentStatus;
    private String referenceNo;

    public Order() {
    }

    public int getPreorderId() {
        return preorderId;
    }

    public void setPreorderId(int preorderId) {
        this.preorderId = preorderId;
    }

    public LocalDateTime getPreorderDateTime() {
        return preorderDateTime;
    }

    public void setPreorderDateTime(LocalDateTime preorderDateTime) {
        this.preorderDateTime = preorderDateTime;
    }

    public LocalDateTime getPickupDateTime() {
        return pickupDateTime;
    }

    public void setPickupDateTime(LocalDateTime pickupDateTime) {
        this.pickupDateTime = pickupDateTime;
    }

    public String getOrderStatus() {
        return orderStatus;
    }

    public void setOrderStatus(String orderStatus) {
        this.orderStatus = orderStatus;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerContact() {
        return customerContact;
    }

    public void setCustomerContact(String customerContact) {
        this.customerContact = customerContact;
    }

    public String getStallName() {
        return stallName;
    }

    public void setStallName(String stallName) {
        this.stallName = stallName;
    }

    public BigDecimal getOrderTotal() {
        return orderTotal;
    }

    public void setOrderTotal(BigDecimal orderTotal) {
        this.orderTotal = orderTotal;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getReferenceNo() {
        return referenceNo;
    }

    public void setReferenceNo(String referenceNo) {
        this.referenceNo = referenceNo;
    }
}
