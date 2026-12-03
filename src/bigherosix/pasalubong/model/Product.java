package bigherosix.pasalubong.model;

public class Product {
    private int productId;
    private String productName;
    private double unitPrice;
    private boolean isActive;
    private int categoryId;
    private String categoryName;
    private int stallId;
    private String stallName;
    private String stallAddress;
    private String operatingHours;
    private int vendorId;
    private String vendorName;
    private String vendorContact;

    public Product(int productId, String productName, double unitPrice, boolean isActive,
                   int categoryId, String categoryName, int stallId, String stallName,
                   String stallAddress, String operatingHours, int vendorId,
                   String vendorName, String vendorContact) {
        this.productId = productId;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.isActive = isActive;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.stallId = stallId;
        this.stallName = stallName;
        this.stallAddress = stallAddress;
        this.operatingHours = operatingHours;
        this.vendorId = vendorId;
        this.vendorName = vendorName;
        this.vendorContact = vendorContact;
    }

    public int getProductId() { return productId; }
    public String getProductName() { return productName; }
    public double getUnitPrice() { return unitPrice; }
    public boolean isActive() { return isActive; }
    public int getCategoryId() { return categoryId; }
    public String getCategoryName() { return categoryName; }
    public int getStallId() { return stallId; }
    public String getStallName() { return stallName; }
    public String getStallAddress() { return stallAddress; }
    public String getOperatingHours() { return operatingHours; }
    public int getVendorId() { return vendorId; }
    public String getVendorName() { return vendorName; }
    public String getVendorContact() { return vendorContact; }
}
