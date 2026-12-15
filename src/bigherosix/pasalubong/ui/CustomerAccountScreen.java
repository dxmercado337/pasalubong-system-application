package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.CustomerDAO;
import bigherosix.pasalubong.model.CartItem;
import bigherosix.pasalubong.model.Customer;
import bigherosix.pasalubong.util.Validator;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.List;

/** UI-09: Customer Account (edit profile, change password, delete account). */
public class CustomerAccountScreen extends JFrame {

    private final Customer customer;
    private final List<CartItem> cart;
    private final CustomerDAO customerDAO = new CustomerDAO();

    private final JTextField nameField = new JTextField(20);
    private final JTextField emailField = new JTextField(20);
    private final JTextField contactField = new JTextField(20);
    private final JPasswordField currentField = new JPasswordField(20);
    private final JPasswordField newField = new JPasswordField(20);
    private final JPasswordField confirmField = new JPasswordField(20);

    public CustomerAccountScreen(Customer customer, List<CartItem> cart) {
        this.customer = customer;
        this.cart = cart;

        setTitle("PA-Salubong - My Account");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        nameField.setText(customer.getFullName());
        emailField.setText(customer.getEmail());
        contactField.setText(customer.getContactNo());

        // profile
        JButton saveButton = new JButton("Save Changes");
        saveButton.addActionListener(e -> saveProfile());
        JPanel profile = new JPanel(new BorderLayout());
        profile.setBorder(BorderFactory.createTitledBorder("Profile"));
        profile.add(UiHelper.newForm(
                new String[]{"Full name:", "Email:", "Contact number:", "Date registered:"},
                new JComponent[]{nameField, emailField, contactField,
                        new JLabel(UiHelper.dateTime(customer.getDateRegistered()))}), BorderLayout.CENTER);
        profile.add(UiHelper.newButtonRow(saveButton), BorderLayout.SOUTH);

        // password
        JButton passwordButton = new JButton("Change Password");
        passwordButton.addActionListener(e -> changePassword());
        JPanel password = new JPanel(new BorderLayout());
        password.setBorder(BorderFactory.createTitledBorder("Change Password"));
        password.add(UiHelper.newForm(
                new String[]{"Current password:", "New password:", "Confirm new password:"},
                new JComponent[]{currentField, newField, confirmField}), BorderLayout.CENTER);
        password.add(UiHelper.newButtonRow(passwordButton), BorderLayout.SOUTH);

        JPanel sections = new JPanel(new GridLayout(2, 1, 10, 10));
        sections.add(profile);
        sections.add(password);

        JButton deleteButton = new JButton("Delete Account");
        JButton backButton = new JButton("Back");
        deleteButton.addActionListener(e -> deleteAccount());
        backButton.addActionListener(e -> {
            new CustomerHomeScreen(customer, cart).setVisible(true);
            dispose();
        });

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(sections, BorderLayout.CENTER);
        content.add(UiHelper.newButtonRow(deleteButton, backButton), BorderLayout.SOUTH);
        setContentPane(content);

        setSize(480, 520);
        setLocationRelativeTo(null);
    }

    private void saveProfile() {
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String contact = contactField.getText().trim();
        if (name.isEmpty() || email.isEmpty() || contact.isEmpty()) {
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
        try {
            if (customerDAO.isEmailOrContactUsed(email, contact, customer.getCustomerId())) {
                UiHelper.showError(this, "This email or contact number belongs to another account.");
                return;
            }
            customer.setFullName(name);
            customer.setEmail(email);
            customer.setContactNo(contact);
            customerDAO.updateProfile(customer);
            UiHelper.showInfo(this, "Your profile was saved.");
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not save: " + e.getMessage());
        }
    }

    private void changePassword() {
        String current = new String(currentField.getPassword());
        String newPassword = new String(newField.getPassword());
        String confirm = new String(confirmField.getPassword());
        if (!current.equals(customer.getPassword())) {
            UiHelper.showError(this, "The current password is wrong.");
            return;
        }
        if (!Validator.isValidPassword(newPassword)) {
            UiHelper.showError(this, "The new password must have at least 6 characters.");
            return;
        }
        if (!newPassword.equals(confirm)) {
            UiHelper.showError(this, "The new passwords do not match.");
            return;
        }
        try {
            customerDAO.changePassword(customer.getCustomerId(), newPassword);
            customer.setPassword(newPassword);
            currentField.setText("");
            newField.setText("");
            confirmField.setText("");
            UiHelper.showInfo(this, "Your password was changed.");
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not change the password: " + e.getMessage());
        }
    }

    private void deleteAccount() {
        try {
            if (customerDAO.countOrders(customer.getCustomerId()) > 0) {
                UiHelper.showError(this, "This account has orders. Order history must be kept "
                        + "for the vendors' records, so the account cannot be deleted.");
                return;
            }
            JPasswordField passwordBox = new JPasswordField();
            int answer = JOptionPane.showConfirmDialog(this, new Object[]{
                    "Enter your password to delete your account:", passwordBox},
                    "Delete Account", JOptionPane.OK_CANCEL_OPTION);
            if (answer != JOptionPane.OK_OPTION) {
                return;
            }
            if (!new String(passwordBox.getPassword()).equals(customer.getPassword())) {
                UiHelper.showError(this, "Wrong password. The account was not deleted.");
                return;
            }
            customerDAO.delete(customer.getCustomerId());
            UiHelper.showInfo(this, "Your account was deleted.");
            new LoginScreen().setVisible(true);
            dispose();
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not delete the account: " + e.getMessage());
        }
    }
}
