package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.VendorDAO;
import bigherosix.pasalubong.model.Vendor;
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

public class VendorAccountScreen extends JFrame {

    private final Vendor vendor;
    private final VendorDAO vendorDAO = new VendorDAO();

    private final JTextField nameField = new JTextField(20);
    private final JTextField emailField = new JTextField(20);
    private final JTextField contactField = new JTextField(20);
    private final JPasswordField currentField = new JPasswordField(20);
    private final JPasswordField newField = new JPasswordField(20);
    private final JPasswordField confirmField = new JPasswordField(20);

    public VendorAccountScreen(Vendor vendor) {
        this.vendor = vendor;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        nameField.setText(vendor.getOwnerName());
        emailField.setText(vendor.getEmail());
        contactField.setText(vendor.getContactNo());

        // status and approval date are read-only: only the platform owner changes them
        String approved = vendor.getDateApproved() == null ? "-" : UiHelper.dateTime(vendor.getDateApproved());
        JButton saveButton = new JButton("Save Changes");
        JButton passwordButton = new JButton("Change Password");
        saveButton.addActionListener(e -> saveProfile());
        passwordButton.addActionListener(e -> changePassword());

        JPanel box = UiHelper.newColumn(
                UiHelper.newRow(UiHelper.newTitle("My Account")),
                UiHelper.newForm(
                        new String[]{"Owner Name", "Email", "Contact Number", "Account Status", "Date Approved"},
                        new JComponent[]{nameField, emailField, contactField,
                                UiHelper.newBadge(vendor.getAccountStatus()), new JLabel(approved)}),
                UiHelper.newButtonRow(saveButton),
                UiHelper.newRow(UiHelper.newSubtitle("Change Password")),
                UiHelper.newForm(
                        new String[]{"Current password", "New password (at least 6 characters)", "Confirm new password"},
                        new JComponent[]{currentField, newField, confirmField}),
                UiHelper.newButtonRow(passwordButton));

        JButton deleteButton = UiHelper.newDangerButton(vendor.isVerified() ? "Delete Account" : "Withdraw Application");
        JButton backButton = UiHelper.newSecondaryButton("Back");
        deleteButton.addActionListener(e -> deleteAccount());
        backButton.addActionListener(e -> {
            new VendorHomeScreen(vendor).setVisible(true);
            dispose();
        });

        JPanel content = UiHelper.newContent();
        content.add(box, BorderLayout.NORTH);
        content.add(UiHelper.newButtonRow(deleteButton, backButton), BorderLayout.SOUTH);
        UiHelper.setPage(this, content);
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
            if (vendorDAO.isEmailOrContactUsed(email, contact, vendor.getVendorId())) {
                UiHelper.showError(this, "This email or contact number belongs to another account.");
                return;
            }
            vendor.setOwnerName(name);
            vendor.setEmail(email);
            vendor.setContactNo(contact);
            vendorDAO.updateProfile(vendor);
            UiHelper.showInfo(this, "Your profile was saved.");
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not save: " + e.getMessage());
        }
    }

    private void changePassword() {
        String current = new String(currentField.getPassword());
        String newPassword = new String(newField.getPassword());
        String confirm = new String(confirmField.getPassword());
        if (!current.equals(vendor.getPassword())) {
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
            vendorDAO.changePassword(vendor.getVendorId(), newPassword);
            vendor.setPassword(newPassword);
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
            if (vendorDAO.countStalls(vendor.getVendorId()) > 0) {
                UiHelper.showError(this, "You still own stalls, and their order history depends on them,\n"
                        + "so the account cannot be deleted. You can close your stalls instead.");
                return;
            }
            JPasswordField passwordBox = new JPasswordField();
            int answer = JOptionPane.showConfirmDialog(this, new Object[]{
                    "Enter your password to delete your account:", passwordBox},
                    "Delete Account", JOptionPane.OK_CANCEL_OPTION);
            if (answer != JOptionPane.OK_OPTION) {
                return;
            }
            if (!new String(passwordBox.getPassword()).equals(vendor.getPassword())) {
                UiHelper.showError(this, "Wrong password. The account was not deleted.");
                return;
            }
            vendorDAO.delete(vendor.getVendorId());
            new LoginScreen("Your account was deleted.").setVisible(true);
            dispose();
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not delete the account: " + e.getMessage());
        }
    }
}
