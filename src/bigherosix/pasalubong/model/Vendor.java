package bigherosix.pasalubong.model;

import java.time.LocalDateTime;

// Model / data transfer object for one row of the vendor table (the password hash is never loaded)
public class Vendor {
    private int vendorId;
    private String ownerName;
    private String email;
    private String contactNo;
    private String accountStatus;
    private LocalDateTime dateRegistered;
    private LocalDateTime dateApproved;   // null until the vendor is Verified

    public Vendor() {
    }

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
    public void setVendorId(int vendorId) { this.vendorId = vendorId; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getContactNo() { return contactNo; }
    public void setContactNo(String contactNo) { this.contactNo = contactNo; }
    public String getAccountStatus() { return accountStatus; }
    public void setAccountStatus(String accountStatus) { this.accountStatus = accountStatus; }
    public LocalDateTime getDateRegistered() { return dateRegistered; }
    public void setDateRegistered(LocalDateTime dateRegistered) { this.dateRegistered = dateRegistered; }
    public LocalDateTime getDateApproved() { return dateApproved; }
    public void setDateApproved(LocalDateTime dateApproved) { this.dateApproved = dateApproved; }

    // Only a Verified vendor may sell (accountstatus CHECK: Ongoing Verification, Verified, Rejected)
    public boolean isVerified() {
        return "Verified".equals(accountStatus);
    }
}
