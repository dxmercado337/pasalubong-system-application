package bigherosix.pasalubong.model;

import java.time.LocalTime;

public class Stall {
    private final int stallId;
    private final String stallName;
    private final String stallAddress;
    private final LocalTime openTime;
    private final LocalTime closeTime;
    private final boolean active;
    private final int vendorId;

    // Filled only by the queries that need them
    private String ownerName;
    private String vendorContact;
    private int productCount;
    private int orderCount;
    private int openOrderCount;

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
    public String getStallName() { return stallName; }
    public String getStallAddress() { return stallAddress; }
    public LocalTime getOpenTime() { return openTime; }
    public LocalTime getCloseTime() { return closeTime; }
    public boolean isActive() { return active; }
    public int getVendorId() { return vendorId; }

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
