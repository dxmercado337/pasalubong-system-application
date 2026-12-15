package bigherosix.pasalubong.model;

import java.time.LocalDateTime;

/** One row of the vendor table. */
public class Vendor {

    private int vendorId;
    private String ownerName;
    private String email;
    private String password;
    private String contactNo;
    private String accountStatus;
    private LocalDateTime dateRegistered;
    private LocalDateTime dateApproved;

    public Vendor() {
    }

    public Vendor(String ownerName, String email, String password, String contactNo) {
        this.ownerName = ownerName;
        this.email = email;
        this.password = password;
        this.contactNo = contactNo;
    }

    public int getVendorId() {
        return vendorId;
    }

    public void setVendorId(int vendorId) {
        this.vendorId = vendorId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getContactNo() {
        return contactNo;
    }

    public void setContactNo(String contactNo) {
        this.contactNo = contactNo;
    }

    public String getAccountStatus() {
        return accountStatus;
    }

    public void setAccountStatus(String accountStatus) {
        this.accountStatus = accountStatus;
    }

    public LocalDateTime getDateRegistered() {
        return dateRegistered;
    }

    public void setDateRegistered(LocalDateTime dateRegistered) {
        this.dateRegistered = dateRegistered;
    }

    public LocalDateTime getDateApproved() {
        return dateApproved;
    }

    public void setDateApproved(LocalDateTime dateApproved) {
        this.dateApproved = dateApproved;
    }

    public boolean isVerified() {
        return "Verified".equals(accountStatus);
    }
}
