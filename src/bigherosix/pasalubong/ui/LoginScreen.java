package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.config.DBConnection;
import bigherosix.pasalubong.dao.CustomerDAO;
import bigherosix.pasalubong.dao.VendorDAO;
import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.model.Vendor;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.Image;
import java.sql.SQLException;

public class LoginScreen extends JFrame {

    private final JComboBox<String> roleBox = new JComboBox<>(new String[]{"Customer", "Vendor"});
    private final JTextField emailField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);

    private final CustomerDAO customerDAO = new CustomerDAO();
    private final VendorDAO vendorDAO = new VendorDAO();

    public LoginScreen() {
        setTitle("PA-Salubong - Log In");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // logo and app name
        JLabel title = new JLabel("PA-Salubong: Online Pasalubong Pre-Order", JLabel.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        title.setForeground(UiHelper.TEAL);
        ImageIcon logo = new ImageIcon("assets/pasalubongLogo.png");
        if (logo.getIconWidth() > 0) {
            title.setIcon(new ImageIcon(logo.getImage().getScaledInstance(120, 120, Image.SCALE_SMOOTH)));
            title.setHorizontalTextPosition(JLabel.CENTER);
            title.setVerticalTextPosition(JLabel.BOTTOM);
        }

        JPanel form = UiHelper.newForm(
                new String[]{"Log in as:", "Email:", "Password:"},
                new JComponent[]{roleBox, emailField, passwordField});

        JButton logInButton = new JButton("Log In");
        JButton registerButton = new JButton("Create an Account");
        JButton exitButton = UiHelper.newSecondaryButton("Exit");
        logInButton.addActionListener(e -> logIn());
        registerButton.addActionListener(e -> {
            new RegisterScreen().setVisible(true);
            dispose();
        });
        exitButton.addActionListener(e -> {
            DBConnection.closeConnection();
            System.exit(0);
        });

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        content.add(title, BorderLayout.NORTH);
        content.add(form, BorderLayout.CENTER);
        content.add(UiHelper.newButtonRow(logInButton, registerButton, exitButton), BorderLayout.SOUTH);
        UiHelper.setPage(this, content);

        getRootPane().setDefaultButton(logInButton);
        pack();
        setLocationRelativeTo(null);
    }

    private void logIn() {
        String email = emailField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (email.isEmpty() || password.isEmpty()) {
            UiHelper.showError(this, "Please enter your email and password.");
            return;
        }

        try {
            if (roleBox.getSelectedIndex() == 0) {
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
