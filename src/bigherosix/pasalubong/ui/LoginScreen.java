package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.CustomerDAO;
import bigherosix.pasalubong.dao.VendorDAO;
import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.model.Vendor;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;

public class LoginScreen extends JFrame {

    private final JRadioButton customerRole = new JRadioButton("Customer", true);
    private final JRadioButton vendorRole = new JRadioButton("Vendor");
    private final JTextField emailField = new JTextField(28);
    private final JPasswordField passwordField = new JPasswordField(28);

    private final CustomerDAO customerDAO = new CustomerDAO();
    private final VendorDAO vendorDAO = new VendorDAO();

    public LoginScreen() {
        this(null);
    }

    // message: shown above the form, e.g. "Account created, please log in." (or null)
    public LoginScreen(String message) {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        ButtonGroup roles = new ButtonGroup();
        roles.add(customerRole);
        roles.add(vendorRole);

        JButton logInButton = new JButton("Log In");
        JButton registerButton = UiHelper.newLink("Create an Account");
        logInButton.addActionListener(e -> logIn());
        passwordField.addActionListener(e -> logIn());   // Enter in the password field
        registerButton.addActionListener(e -> {
            new RegisterScreen().setVisible(true);
            dispose();
        });

        // everything sits in one column in the middle of the screen:
        // logo, app name, the form, then the buttons
        JPanel column = new JPanel(new GridBagLayout());

        JLabel logo = new JLabel(UiHelper.logo(110), SwingConstants.CENTER);
        addToColumn(column, logo, 10);

        JLabel name = new JLabel("PA-Salubong", SwingConstants.CENTER);
        name.setFont(name.getFont().deriveFont(Font.BOLD, 28f));
        name.setForeground(UiHelper.FOREST);
        addToColumn(column, name, 0);

        JLabel tagline = new JLabel("Online Pasalubong Pre-Order", SwingConstants.CENTER);
        tagline.setFont(tagline.getFont().deriveFont(Font.BOLD, 14f));
        tagline.setForeground(UiHelper.TEAL);
        addToColumn(column, tagline, 6);

        JLabel about = new JLabel("<html><div style='text-align:center'>Order pasalubong from Baguio and La Trinidad"
                + " stalls,<br>pick it up on your schedule.</div></html>", SwingConstants.CENTER);
        about.setForeground(UiHelper.MUTED);
        addToColumn(column, about, 18);

        if (message != null) {
            JLabel note = new JLabel(message, SwingConstants.CENTER);
            note.setFont(note.getFont().deriveFont(Font.BOLD));
            note.setForeground(UiHelper.TEAL);
            addToColumn(column, note, 12);
        }

        JPanel roleRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        roleRow.add(new JLabel("Log in as"));
        roleRow.add(customerRole);
        roleRow.add(vendorRole);
        addToColumn(column, roleRow, 12);

        // labels above the fields, so the form lines up in the middle
        addToColumn(column, new JLabel("Email"), 4);
        addToColumn(column, emailField, 10);
        addToColumn(column, new JLabel("Password"), 4);
        addToColumn(column, passwordField, 18);

        logInButton.setPreferredSize(new Dimension(0, 38));
        addToColumn(column, logInButton, 10);

        JPanel registerRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
        registerRow.add(UiHelper.newHint("Don't have an account?"));
        registerRow.add(registerButton);
        addToColumn(column, registerRow, 0);

        // a GridBagLayout with one item keeps that item in the middle, both across and down
        JPanel center = new JPanel(new GridBagLayout());
        center.add(column);

        JPanel content = UiHelper.newContent();
        content.add(center, BorderLayout.CENTER);
        UiHelper.setPage(this, content);
    }

    // adds the next item under the others in the column, with some space below it
    private void addToColumn(JPanel column, JComponent item, int spaceBelow) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = column.getComponentCount();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, spaceBelow, 0);
        column.add(item, c);
    }

    private void logIn() {
        String email = emailField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (email.isEmpty() || password.isEmpty()) {
            UiHelper.showError(this, "Please enter your email and password.");
            return;
        }

        try {
            // the same message for a wrong email or a wrong password, so registered emails are not revealed
            if (customerRole.isSelected()) {
                Customer customer = customerDAO.logIn(email, password);
                if (customer == null) {
                    UiHelper.showError(this, "Incorrect email or password.");
                    return;
                }
                new CustomerHomeScreen(customer).setVisible(true);
            } else {
                Vendor vendor = vendorDAO.logIn(email, password);
                if (vendor == null) {
                    UiHelper.showError(this, "Incorrect email or password.");
                    return;
                }
                new VendorHomeScreen(vendor).setVisible(true);
            }
            dispose();
        } catch (SQLException e) {
            UiHelper.showError(this, "Database error: " + e.getMessage());
        }
    }
}
