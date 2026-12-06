package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.CustomerDAO;
import bigherosix.pasalubong.dao.VendorDAO;
import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.model.Vendor;
import java.awt.BorderLayout;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JTextField;

// UI-01: Main Portal & Login
public class LoginScreen extends Screen {

    private final CustomerDAO customerDAO = new CustomerDAO();
    private final VendorDAO vendorDAO = new VendorDAO();

    private final JRadioButton customerRole = new JRadioButton("Customer", true);
    private final JRadioButton vendorRole = new JRadioButton("Vendor");
    private final JTextField emailField = new JTextField(25);
    private final JPasswordField passwordField = new JPasswordField(25);
    private final JButton logInButton = new JButton("Log In");

    // message: shown above the form, e.g. "Account created, please log in." (or null)
    public LoginScreen(MainApp app, String message) {
        super(app);
        ButtonGroup roles = new ButtonGroup();
        roles.add(customerRole);
        roles.add(vendorRole);

        JButton registerButton = UiUtil.link("Create an Account");
        logInButton.setEnabled(false);
        logInButton.addActionListener(e -> logIn());
        passwordField.addActionListener(e -> logIn());   // Enter in the password field
        registerButton.addActionListener(e -> app.open(new RegisterScreen(app)));
        // Log In stays disabled until both fields are filled
        UiUtil.whenTyped(() -> logInButton.setEnabled(!emailField.getText().trim().isEmpty()
                && passwordField.getPassword().length > 0), emailField, passwordField);

        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBorder(BorderFactory.createEmptyBorder(60, 0, 0, 0));
        box.add(UiUtil.row(UiUtil.logo(), UiUtil.title("PA-Salubong: Online Pasalubong Pre-Order")));
        box.add(UiUtil.row(new JLabel("Order pasalubong from Baguio and La Trinidad stalls, pick it up on your schedule.")));
        if (message != null) {
            box.add(UiUtil.row(new JLabel(message)));
        }
        box.add(UiUtil.form(
                "Log in as", UiUtil.row(customerRole, vendorRole),
                "Email", emailField,
                "Password", passwordField));
        box.add(UiUtil.row(logInButton, registerButton));

        JPanel center = new JPanel(new BorderLayout());
        center.add(box, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        passwordField.setText("");
    }

    private void logIn() {
        String email = emailField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (email.isEmpty() || password.isEmpty()) {
            return;
        }
        run(() -> {
            // The same message for a wrong email or a wrong password, so registered emails are not revealed
            if (vendorRole.isSelected()) {
                Vendor vendor = vendorDAO.logIn(conn(), email, password);
                if (vendor == null) {
                    UiUtil.showWarning(this, "Incorrect email or password.");
                } else {
                    app.showFirst(new VendorHomeScreen(app, vendor.getVendorId()));
                }
            } else {
                Customer customer = customerDAO.logIn(conn(), email, password);
                if (customer == null) {
                    UiUtil.showWarning(this, "Incorrect email or password.");
                } else {
                    app.showFirst(new CustomerHomeScreen(app, customer.getCustomerId()));
                }
            }
        });
    }
}
