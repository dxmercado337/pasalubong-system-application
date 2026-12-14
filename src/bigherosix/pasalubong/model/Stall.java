package bigherosix.pasalubong.model;

import java.time.LocalTime;

// Model / data transfer object for one row of the stall table
public class Stall {
    private int stallId;
    private String stallName;
    private String stallAddress;
    private LocalTime openTime;
    private LocalTime closeTime;
    private boolean active;           // isactive: 1 = open for orders, 0 = closed
    private int vendorId;

    // Filled only by the queries that need them (joined vendor columns and counts)
    private String ownerName;
    private String vendorContact;
    private int productCount;
    private int orderCount;
    private int openOrderCount;

    public Stall() {
    }

    public Stall(int stallId, String stallName, String stallAddress, LocalTime openTime,
                 LocalTime closeTime, boolean active, int vendorId) {
        this.stallId = stallId;
        this.stallName = stallName;
        this.stallAddress = stallAddress;
        this.openTime = openTime;
        this.closeTime = closeTime;
        this.active = active;
        this.vendorId = vendorId;
    }

    public int getStallId() { return stallId; }
    public void setStallId(int stallId) { this.stallId = stallId; }
    public String getStallName() { return stallName; }
    public void setStallName(String stallName) { this.stallName = stallName; }
    public String getStallAddress() { return stallAddress; }
    public void setStallAddress(String stallAddress) { this.stallAddress = stallAddress; }
    public LocalTime getOpenTime() { return openTime; }
    public void setOpenTime(LocalTime openTime) { this.openTime = openTime; }
    public LocalTime getCloseTime() { return closeTime; }
    public void setCloseTime(LocalTime closeTime) { this.closeTime = closeTime; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public int getVendorId() { return vendorId; }
    public void setVendorId(int vendorId) { this.vendorId = vendorId; }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public String getVendorContact() { return vendorContact; }
    public void setVendorContact(String vendorContact) { this.vendorContact = vendorContact; }
    public int getProductCount() { return productCount; }
    public void setProductCount(int productCount) { this.productCount = productCount; }
    public int getOrderCount() { return orderCount; }
    public void setOrderCount(int orderCount) { this.orderCount = orderCount; }
    public int getOpenOrderCount() { return openOrderCount; }
    public void setOpenOrderCount(int openOrderCount) { this.openOrderCount = openOrderCount; }
}
