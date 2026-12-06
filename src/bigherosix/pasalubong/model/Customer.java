package bigherosix.pasalubong.model;

import java.time.LocalDateTime;

public class Customer {
    private final int customerId;
    private final String fullName;
    private final String email;
    private final String contactNo;
    private final LocalDateTime dateRegistered;

    public Customer(int customerId, String fullName, String email, String contactNo,
                    LocalDateTime dateRegistered) {
        this.customerId = customerId;
        this.fullName = fullName;
        this.email = email;
        this.contactNo = contactNo;
        this.dateRegistered = dateRegistered;
    }

    public int getCustomerId() { return customerId; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getContactNo() { return contactNo; }
    public LocalDateTime getDateRegistered() { return dateRegistered; }
}
