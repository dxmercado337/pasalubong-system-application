package bigherosix.pasalubong.model;

import java.time.LocalDateTime;

// Model / data transfer object for one row of the customer table (the password hash is never loaded)
public class Customer {
    private int customerId;
    private String fullName;
    private String email;
    private String contactNo;
    private LocalDateTime dateRegistered;

    public Customer() {
    }

    public Customer(int customerId, String fullName, String email, String contactNo,
                    LocalDateTime dateRegistered) {
        this.customerId = customerId;
        this.fullName = fullName;
        this.email = email;
        this.contactNo = contactNo;
        this.dateRegistered = dateRegistered;
    }

    public int getCustomerId() { return customerId; }
    public void setCustomerId(int customerId) { this.customerId = customerId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getContactNo() { return contactNo; }
    public void setContactNo(String contactNo) { this.contactNo = contactNo; }
    public LocalDateTime getDateRegistered() { return dateRegistered; }
    public void setDateRegistered(LocalDateTime dateRegistered) { this.dateRegistered = dateRegistered; }
}
