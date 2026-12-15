package bigherosix.pasalubong.model;

import java.time.LocalDateTime;

/** One row of the customer table. */
public class Customer {

    private int customerId;
    private String fullName;
    private String email;
    private String password;
    private String contactNo;
    private LocalDateTime dateRegistered;

    public Customer() {
    }

    public Customer(String fullName, String email, String password, String contactNo) {
        this.fullName = fullName;
        this.email = email;
        this.password = password;
        this.contactNo = contactNo;
    }

    public int getCustomerId() {
        return customerId;
    }

    public void setCustomerId(int customerId) {
        this.customerId = customerId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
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

    public LocalDateTime getDateRegistered() {
        return dateRegistered;
    }

    public void setDateRegistered(LocalDateTime dateRegistered) {
        this.dateRegistered = dateRegistered;
    }
}
