package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.CustomerDAO;
import bigherosix.pasalubong.dao.VendorDAO;
import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.model.Vendor;
import bigherosix.pasalubong.util.Validator;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.sql.SQLException;

public class RegisterScreen extends JFrame {

    private final JRadioButton customerRole = new JRadioButton("Customer", true);
    private final JRadioButton vendorRole = new JRadioButton("Vendor");
    private final JLabel nameLabel = new JLabel("Full Name");
    private final JTextField nameField = new JTextField(25);
    private final JTextField emailField = new JTextField(25);
    private final JTextField contactField = new JTextField(25);
    private final JPasswordField passwordField = new JPasswordField(25);
    private final JPasswordField confirmField = new JPasswordField(25);

    // red messages under the fields
    private final JLabel nameError = UiHelper.newErrorLabel();
    private final JLabel emailError = UiHelper.newErrorLabel();
    private final JLabel contactError = UiHelper.newErrorLabel();
    private final JLabel passwordError = UiHelper.newErrorLabel();
    private final JLabel confirmError = UiHelper.newErrorLabel();

    private final CustomerDAO customerDAO = new CustomerDAO();
    private final VendorDAO vendorDAO = new VendorDAO();

    public RegisterScreen() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        ButtonGroup roles = new ButtonGroup();
        roles.add(customerRole);
        roles.add(vendorRole);
        // a vendor registers with the owner's name
        customerRole.addActionListener(e -> nameLabel.setText("Full Name"));
        vendorRole.addActionListener(e -> nameLabel.setText("Owner Name"));

        JButton registerButton = new JButton("Register");
        JButton backButton = UiHelper.newSecondaryButton("Back");
        registerButton.addActionListener(e -> register());
        backButton.addActionListener(e -> {
            new LoginScreen().setVisible(true);
            dispose();
        });

        JPanel form = UiHelper.newForm(
                new JLabel[]{new JLabel("Register as"), nameLabel, new JLabel("Email"),
                        new JLabel("Contact Number (09XXXXXXXXX)"), new JLabel("Password (at least 6 characters)"),
                        new JLabel("Confirm Password")},
                new JComponent[]{UiHelper.newRow(customerRole, vendorRole),
                        UiHelper.withError(nameField, nameError), UiHelper.withError(emailField, emailError),
                        UiHelper.withError(contactField, contactError),
                        UiHelper.withError(passwordField, passwordError),
                        UiHelper.withError(confirmField, confirmError)});

        JPanel content = UiHelper.newContent();
        content.add(UiHelper.newColumn(
                UiHelper.newRow(UiHelper.newTitle("Create an Account")),
                form,
                UiHelper.newButtonRow(registerButton, backButton)), BorderLayout.NORTH);
        UiHelper.setPage(this, content);
    }

    private void register() {
        boolean asVendor = vendorRole.isSelected();
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String contact = contactField.getText().trim();
        String password = new String(passwordField.getPassword());
        String confirm = new String(confirmField.getPassword());

        // check every field and show each problem under its field
        boolean ok = true;
        nameError.setText(" ");
        emailError.setText(" ");
        contactError.setText(" ");
        passwordError.setText(" ");
        confirmError.setText(" ");
        if (name.isEmpty()) {
            nameError.setText("This field is required.");
            ok = false;
        }
        if (!Validator.isValidEmail(email)) {
            emailError.setText("Enter an email in the form name@domain.com.");
            ok = false;
        }
        if (!Validator.isValidContactNo(contact)) {
            contactError.setText("The contact number must be 09 followed by 9 digits.");
            ok = false;
        }
        if (!Validator.isValidPassword(password)) {
            passwordError.setText("The password must be at least 6 characters.");
            ok = false;
        }
        if (!password.equals(confirm)) {
            confirmError.setText("The passwords do not match.");
            ok = false;
        }
        if (!ok) {
            return;
        }

        try {
            String message = "Account created, please log in.";
            if (asVendor) {
                if (vendorDAO.isEmailOrContactUsed(email, contact, 0)) {
                    emailError.setText("This email or contact number is already registered.");
                    return;
                }
                vendorDAO.register(new Vendor(name, email, password, contact));
                message += " You can start selling once the platform approves your application.";
            } else {
                if (customerDAO.isEmailOrContactUsed(email, contact, 0)) {
                    emailError.setText("This email or contact number is already registered.");
                    return;
                }
                customerDAO.register(new Customer(name, email, password, contact));
            }
            new LoginScreen(message).setVisible(true);
            dispose();
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not create the account: " + e.getMessage());
        }
    }
}
