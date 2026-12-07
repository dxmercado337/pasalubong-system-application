package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.CustomerDAO;
import bigherosix.pasalubong.dao.VendorDAO;
import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.model.Vendor;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

// UI-01: Main Portal & Login
public class LoginScreen extends Screen {

    private final CustomerDAO customerDAO = new CustomerDAO();
    private final VendorDAO vendorDAO = new VendorDAO();

    private final JRadioButton customerRole = new JRadioButton("Customer", true);
    private final JRadioButton vendorRole = new JRadioButton("Vendor");
    private final JTextField emailField = new JTextField(28);
    private final JPasswordField passwordField = new JPasswordField(28);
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

        // Everything sits in one column in the middle of the screen:
        // logo, app name, the form, then the buttons. Each item fills the column's width.
        JPanel column = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;

        JLabel logo = UiUtil.logo(110);
        logo.setHorizontalAlignment(SwingConstants.CENTER);
        add(column, logo, c, 0, 10);

        JLabel name = new JLabel("PA-Salubong", SwingConstants.CENTER);
        name.setFont(name.getFont().deriveFont(Font.BOLD, 28f));
        name.setForeground(UiUtil.FOREST);
        add(column, name, c, 0, 0);

        JLabel tagline = new JLabel("Online Pasalubong Pre-Order", SwingConstants.CENTER);
        tagline.setFont(tagline.getFont().deriveFont(Font.BOLD, 14f));
        tagline.setForeground(UiUtil.TEAL);
        add(column, tagline, c, 0, 6);

        JLabel about = new JLabel("<html><div style='text-align:center'>Order pasalubong from Baguio and La Trinidad"
                + " stalls,<br>pick it up on your schedule.</div></html>", SwingConstants.CENTER);
        about.setForeground(UiUtil.MUTED);
        add(column, about, c, 0, 18);

        if (message != null) {
            JLabel note = new JLabel(message, SwingConstants.CENTER);
            note.setFont(note.getFont().deriveFont(Font.BOLD));
            note.setForeground(UiUtil.TEAL);
            add(column, note, c, 0, 12);
        }

        JPanel roleRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        roleRow.add(new JLabel("Log in as"));
        roleRow.add(customerRole);
        roleRow.add(vendorRole);
        add(column, roleRow, c, 0, 12);

        // Labels above the fields, so the form lines up in the middle
        add(column, new JLabel("Email"), c, 0, 4);
        add(column, emailField, c, 0, 10);
        add(column, new JLabel("Password"), c, 0, 4);
        add(column, passwordField, c, 0, 18);

        logInButton.setPreferredSize(new Dimension(0, 38));
        add(column, logInButton, c, 0, 10);

        JPanel registerRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        JLabel noAccount = new JLabel("Don't have an account?");
        noAccount.setForeground(UiUtil.MUTED);
        registerRow.add(noAccount);
        registerRow.add(registerButton);
        add(column, registerRow, c, 0, 0);

        // A GridBagLayout with one item keeps that item in the middle, both across and down
        JPanel center = new JPanel(new GridBagLayout());
        center.add(column);
        add(center, BorderLayout.CENTER);
    }

    // Adds the next item to the column, with space above and below it
    private static void add(JPanel column, JComponent item, GridBagConstraints c, int above, int below) {
        c.gridy++;
        c.insets = new Insets(above, 0, below, 0);
        column.add(item, c);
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
