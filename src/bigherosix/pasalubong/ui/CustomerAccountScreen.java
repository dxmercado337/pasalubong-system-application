package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.CustomerDAO;
import bigherosix.pasalubong.model.Customer;
import java.awt.BorderLayout;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

// UI-09: Customer Account
public class CustomerAccountScreen extends Screen {

    private final int customerId;
    private final CustomerDAO customerDAO = new CustomerDAO();

    private final JTextField nameField = new JTextField(25);
    private final JTextField emailField = new JTextField(25);
    private final JTextField contactField = new JTextField(25);
    private final JLabel registeredLabel = new JLabel();
    private final JPasswordField currentField = new JPasswordField(25);
    private final JPasswordField newField = new JPasswordField(25);
    private final JPasswordField confirmField = new JPasswordField(25);

    public CustomerAccountScreen(MainApp app, int customerId) {
        super(app);
        this.customerId = customerId;

        JButton saveButton = new JButton("Save Changes");
        JButton passwordButton = new JButton("Change Password");
        JButton deleteButton = UiUtil.dangerButton("Delete Account");
        JButton backButton = UiUtil.secondaryButton("Back");
        saveButton.addActionListener(e -> saveProfile());
        passwordButton.addActionListener(e -> changePassword());
        deleteButton.addActionListener(e -> deleteAccount());
        backButton.addActionListener(e -> app.back());

        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.add(UiUtil.row(UiUtil.title("My Account")));
        box.add(UiUtil.form(
                "Full Name", nameField,
                "Email", emailField,
                "Contact Number", contactField,
                "Date Registered", registeredLabel));
        box.add(UiUtil.row(saveButton));
        box.add(UiUtil.row(UiUtil.subtitle("Change Password")));
        box.add(UiUtil.form(
                "Current password", currentField,
                "New password (at least 6 characters)", newField,
                "Confirm new password", confirmField));
        box.add(UiUtil.row(passwordButton));
        add(box, BorderLayout.NORTH);
        add(UiUtil.row(deleteButton, backButton), BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        run(() -> {
            Customer customer = customerDAO.findById(conn(), customerId);
            nameField.setText(customer.getFullName());
            emailField.setText(customer.getEmail());
            contactField.setText(customer.getContactNo());
            registeredLabel.setText(UiUtil.format(customer.getDateRegistered()));
        });
    }

    private void saveProfile() {
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String contactNo = contactField.getText().trim();
        run(() -> {
            String problem = UiUtil.checkProfile(name, email, contactNo,
                    customerDAO.isEmailTaken(conn(), email, customerId),
                    customerDAO.isContactNoTaken(conn(), contactNo, customerId));
            if (problem != null) {
                UiUtil.showWarning(this, problem);
                return;
            }
            customerDAO.updateProfile(conn(), customerId, name, email, contactNo);
            UiUtil.showMessage(this, "Profile saved.");
            refresh();
        });
    }

    private void changePassword() {
        String current = new String(currentField.getPassword());
        String newPassword = new String(newField.getPassword());
        String confirm = new String(confirmField.getPassword());
        run(() -> {
            if (!customerDAO.isPasswordCorrect(conn(), customerId, current)) {
                UiUtil.showWarning(this, "The current password is incorrect.");
                return;
            }
            String problem = UiUtil.checkNewPassword(newPassword, confirm);
            if (problem != null) {
                UiUtil.showWarning(this, problem);
                return;
            }
            customerDAO.changePassword(conn(), customerId, newPassword);
            currentField.setText("");
            newField.setText("");
            confirmField.setText("");
            UiUtil.showMessage(this, "Password changed.");
        });
    }

    // Allowed only for an account with no orders
    private void deleteAccount() {
        run(() -> {
            if (customerDAO.hasOrders(conn(), customerId)) {
                UiUtil.showWarning(this, "Your account has orders. Order history must be kept for the vendors' records,\n"
                        + "so the account cannot be deleted.");
                return;
            }
            JPasswordField passwordField = new JPasswordField(20);
            int answer = JOptionPane.showConfirmDialog(this, UiUtil.form("Enter your password to confirm", passwordField),
                    "Delete Account", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                return;
            }
            if (!customerDAO.isPasswordCorrect(conn(), customerId, new String(passwordField.getPassword()))) {
                UiUtil.showWarning(this, "The password is incorrect.");
                return;
            }
            if (!UiUtil.confirm(this, "Delete your account permanently?")) {
                return;
            }
            customerDAO.delete(conn(), customerId);
            app.showFirst(new LoginScreen(app, "Your account was deleted."));
        });
    }
}
