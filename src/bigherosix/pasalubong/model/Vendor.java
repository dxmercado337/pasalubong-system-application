package bigherosix.pasalubong.model;

import java.time.LocalDateTime;

public class Vendor {
    private final int vendorId;
    private final String ownerName;
    private final String email;
    private final String contactNo;
    private final String accountStatus;
    private final LocalDateTime dateRegistered;
    private final LocalDateTime dateApproved;

    public Vendor(int vendorId, String ownerName, String email, String contactNo, String accountStatus,
                  LocalDateTime dateRegistered, LocalDateTime dateApproved) {
        this.vendorId = vendorId;
        this.ownerName = ownerName;
        this.email = email;
        this.contactNo = contactNo;
        this.accountStatus = accountStatus;
        this.dateRegistered = dateRegistered;
        this.dateApproved = dateApproved;
    }

    public int getVendorId() { return vendorId; }
    public String getOwnerName() { return ownerName; }
    public String getEmail() { return email; }
    public String getContactNo() { return contactNo; }
    public String getAccountStatus() { return accountStatus; }
    public LocalDateTime getDateRegistered() { return dateRegistered; }
    public LocalDateTime getDateApproved() { return dateApproved; }

    public boolean isVerified() {
        return "Verified".equals(accountStatus);
    }
}
