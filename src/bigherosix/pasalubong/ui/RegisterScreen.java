package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.CustomerDAO;
import bigherosix.pasalubong.dao.VendorDAO;
import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.model.Vendor;
import bigherosix.pasalubong.util.Validator;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.sql.SQLException;

/** UI-02: Registration for customers and vendors. */
public class RegisterScreen extends JFrame {

    private final JComboBox<String> roleBox = new JComboBox<>(new String[]{"Customer", "Vendor"});
    private final JTextField nameField = new JTextField(20);
    private final JTextField emailField = new JTextField(20);
    private final JTextField contactField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JPasswordField confirmField = new JPasswordField(20);

    private final CustomerDAO customerDAO = new CustomerDAO();
    private final VendorDAO vendorDAO = new VendorDAO();

    public RegisterScreen() {
        setTitle("PA-Salubong - Create an Account");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JPanel form = UiHelper.newForm(
                new String[]{"Account type:", "Full name / Owner name:", "Email:",
                        "Contact number (09xxxxxxxxx):", "Password (6+ characters):", "Confirm password:"},
                new JComponent[]{roleBox, nameField, emailField, contactField, passwordField, confirmField});

        JButton registerButton = new JButton("Register");
        JButton backButton = new JButton("Back");
        registerButton.addActionListener(e -> register());
        backButton.addActionListener(e -> goBack());

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        content.add(new JLabel("Create an Account", JLabel.CENTER), BorderLayout.NORTH);
        content.add(form, BorderLayout.CENTER);
        content.add(UiHelper.newButtonRow(registerButton, backButton), BorderLayout.SOUTH);
        setContentPane(content);

        pack();
        setLocationRelativeTo(null);
    }

    private void register() {
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String contact = contactField.getText().trim();
        String password = new String(passwordField.getPassword());
        String confirm = new String(confirmField.getPassword());

        // check every field before saving
        if (name.isEmpty() || email.isEmpty() || contact.isEmpty() || password.isEmpty()) {
            UiHelper.showError(this, "Please fill in every field.");
            return;
        }
        if (!Validator.isValidEmail(email)) {
            UiHelper.showError(this, "The email must look like name@domain.com.");
            return;
        }
        if (!Validator.isValidContactNo(contact)) {
            UiHelper.showError(this, "The contact number must be 09 followed by 9 digits.");
            return;
        }
        if (!Validator.isValidPassword(password)) {
            UiHelper.showError(this, "The password must have at least 6 characters.");
            return;
        }
        if (!password.equals(confirm)) {
            UiHelper.showError(this, "The passwords do not match.");
            return;
        }

        try {
            if (roleBox.getSelectedIndex() == 0) {
                if (customerDAO.isEmailOrContactUsed(email, contact, 0)) {
                    UiHelper.showError(this, "This email or contact number is already registered.");
                    return;
                }
                customerDAO.register(new Customer(name, email, password, contact));
                UiHelper.showInfo(this, "Account created, please log in.");
            } else {
                if (vendorDAO.isEmailOrContactUsed(email, contact, 0)) {
                    UiHelper.showError(this, "This email or contact number is already registered.");
                    return;
                }
                vendorDAO.register(new Vendor(name, email, password, contact));
                UiHelper.showInfo(this, "Account created, please log in.\n"
                        + "You can start selling once your application is approved.");
            }
            goBack();
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not create the account: " + e.getMessage());
        }
    }

    private void goBack() {
        new LoginScreen().setVisible(true);
        dispose();
    }
}
