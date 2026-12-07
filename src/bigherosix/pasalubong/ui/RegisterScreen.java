package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.CustomerDAO;
import bigherosix.pasalubong.dao.VendorDAO;
import bigherosix.pasalubong.util.Validator;
import java.awt.BorderLayout;
import java.sql.SQLIntegrityConstraintViolationException;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JTextField;

// UI-02: Registration
public class RegisterScreen extends Screen {

    private final CustomerDAO customerDAO = new CustomerDAO();
    private final VendorDAO vendorDAO = new VendorDAO();

    private final JRadioButton customerRole = new JRadioButton("Customer", true);
    private final JRadioButton vendorRole = new JRadioButton("Vendor");
    private final JLabel nameLabel = new JLabel("Full Name");
    private final JTextField nameField = new JTextField(25);
    private final JTextField emailField = new JTextField(25);
    private final JTextField contactField = new JTextField(25);
    private final JPasswordField passwordField = new JPasswordField(25);
    private final JPasswordField confirmField = new JPasswordField(25);
    private final JLabel nameError = UiUtil.errorLabel();
    private final JLabel emailError = UiUtil.errorLabel();
    private final JLabel contactError = UiUtil.errorLabel();
    private final JLabel passwordError = UiUtil.errorLabel();
    private final JLabel confirmError = UiUtil.errorLabel();

    public RegisterScreen(MainApp app) {
        super(app);
        ButtonGroup roles = new ButtonGroup();
        roles.add(customerRole);
        roles.add(vendorRole);
        // A vendor registers with the owner's name
        customerRole.addActionListener(e -> nameLabel.setText("Full Name"));
        vendorRole.addActionListener(e -> nameLabel.setText("Owner Name"));

        JButton registerButton = new JButton("Register");
        JButton backButton = UiUtil.secondaryButton("Back");
        registerButton.addActionListener(e -> register());
        backButton.addActionListener(e -> app.back());

        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.add(UiUtil.row(UiUtil.title("Create an Account")));
        box.add(UiUtil.form(
                "Register as", UiUtil.row(customerRole, vendorRole),
                nameLabel, withError(nameField, nameError),
                "Email", withError(emailField, emailError),
                "Contact Number (09XXXXXXXXX)", withError(contactField, contactError),
                "Password (at least 6 characters)", withError(passwordField, passwordError),
                "Confirm Password", withError(confirmField, confirmError)));
        box.add(UiUtil.row(registerButton, backButton));

        JPanel center = new JPanel(new BorderLayout());
        center.add(box, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
    }

    // A field with its error label underneath
    private JPanel withError(JComponent field, JLabel error) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(field, BorderLayout.CENTER);
        panel.add(error, BorderLayout.SOUTH);
        return panel;
    }

    @Override
    public void refresh() {
        // nothing to load
    }

    private void register() {
        boolean asVendor = vendorRole.isSelected();
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String contactNo = contactField.getText().trim();
        String password = new String(passwordField.getPassword());
        String confirm = new String(confirmField.getPassword());

        run(() -> {
            boolean ok = true;
            nameError.setText(" ");
            emailError.setText(" ");
            contactError.setText(" ");
            passwordError.setText(" ");
            confirmError.setText(" ");

            if (name.isEmpty()) {
                nameError.setText("This field is required.");
                ok = false;
            } else if (Validator.isTooLong(name, Validator.MAX_NAME)) {
                nameError.setText("At most " + Validator.MAX_NAME + " characters.");
                ok = false;
            }
            if (Validator.isTooLong(email, Validator.MAX_NAME)) {
                emailError.setText("At most " + Validator.MAX_NAME + " characters.");
                ok = false;
            } else if (!Validator.isValidEmail(email)) {
                emailError.setText("Enter an email in the form name@domain.com.");
                ok = false;
            } else if (asVendor ? vendorDAO.isEmailTaken(conn(), email, 0) : customerDAO.isEmailTaken(conn(), email, 0)) {
                emailError.setText("This email is already registered.");
                ok = false;
            }
            if (!Validator.isValidContactNo(contactNo)) {
                contactError.setText("The contact number must be 09 followed by 9 digits.");
                ok = false;
            } else if (asVendor ? vendorDAO.isContactNoTaken(conn(), contactNo, 0)
                    : customerDAO.isContactNoTaken(conn(), contactNo, 0)) {
                contactError.setText("This contact number is already registered.");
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
                if (asVendor) {
                    vendorDAO.register(conn(), name, email, password, contactNo);
                } else {
                    customerDAO.register(conn(), name, email, password, contactNo);
                }
            } catch (SQLIntegrityConstraintViolationException e) {
                // Someone else registered the same email or number a moment ago (UNIQUE constraint)
                UiUtil.showWarning(this, "That email or contact number is already registered.");
                return;
            }
            String message = "Account created, please log in.";
            if (asVendor) {
                message += " You can start selling once the platform approves your application.";
            }
            app.showFirst(new LoginScreen(app, message));
        });
    }
}
