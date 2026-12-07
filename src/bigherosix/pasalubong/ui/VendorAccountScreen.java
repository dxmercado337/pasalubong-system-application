package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.VendorDAO;
import bigherosix.pasalubong.model.Vendor;
import java.awt.BorderLayout;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

// UI-14: Vendor Account
public class VendorAccountScreen extends Screen {

    private final int vendorId;
    private final VendorDAO vendorDAO = new VendorDAO();

    private final JTextField nameField = new JTextField(25);
    private final JTextField emailField = new JTextField(25);
    private final JTextField contactField = new JTextField(25);
    // Account status and approval date are read-only: only the platform owner changes them
    private final JLabel statusLabel = new JLabel();
    private final JLabel approvedLabel = new JLabel();
    private final JPasswordField currentField = new JPasswordField(25);
    private final JPasswordField newField = new JPasswordField(25);
    private final JPasswordField confirmField = new JPasswordField(25);
    private final JButton deleteButton = UiUtil.dangerButton("Delete Account");
    private final JLabel deleteHint = UiUtil.hint(" ");
    private Vendor vendor;

    public VendorAccountScreen(MainApp app, int vendorId) {
        super(app);
        this.vendorId = vendorId;

        JButton saveButton = new JButton("Save Changes");
        JButton passwordButton = new JButton("Change Password");
        JButton backButton = UiUtil.secondaryButton("Back");
        saveButton.addActionListener(e -> saveProfile());
        passwordButton.addActionListener(e -> changePassword());
        deleteButton.addActionListener(e -> deleteAccount());
        backButton.addActionListener(e -> app.back());

        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.add(UiUtil.row(UiUtil.title("My Account")));
        box.add(UiUtil.form(
                "Owner Name", nameField,
                "Email", emailField,
                "Contact Number", contactField,
                "Account Status", statusLabel,
                "Date Approved", approvedLabel));
        box.add(UiUtil.row(saveButton));
        box.add(UiUtil.row(UiUtil.subtitle("Change Password")));
        box.add(UiUtil.form(
                "Current password", currentField,
                "New password (at least 6 characters)", newField,
                "Confirm new password", confirmField));
        box.add(UiUtil.row(passwordButton));
        add(box, BorderLayout.NORTH);
        add(UiUtil.row(deleteButton, backButton, deleteHint), BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        run(() -> {
            vendor = vendorDAO.findById(conn(), vendorId);
            nameField.setText(vendor.getOwnerName());
            emailField.setText(vendor.getEmail());
            contactField.setText(vendor.getContactNo());
            statusLabel.setText(vendor.getAccountStatus());
            approvedLabel.setText(UiUtil.format(vendor.getDateApproved()));
            // A vendor who is not approved yet withdraws the application instead
            deleteButton.setText(vendor.isVerified() ? "Delete Account" : "Withdraw Application");
            // Allowed only for a vendor with no stalls
            boolean hasStalls = vendorDAO.hasStalls(conn(), vendorId);
            deleteButton.setEnabled(!hasStalls);
            deleteHint.setText(hasStalls ? "Your stalls' order history depends on this account." : " ");
        });
    }

    private void saveProfile() {
        String name = nameField.getText().trim();
        String email = emailField.getText().trim();
        String contactNo = contactField.getText().trim();
        run(() -> {
            String problem = UiUtil.checkProfile(name, email, contactNo,
                    vendorDAO.isEmailTaken(conn(), email, vendorId),
                    vendorDAO.isContactNoTaken(conn(), contactNo, vendorId));
            if (problem != null) {
                UiUtil.showWarning(this, problem);
                return;
            }
            vendorDAO.updateProfile(conn(), vendorId, name, email, contactNo);
            UiUtil.showMessage(this, "Profile saved.");
            refresh();
        });
    }

    private void changePassword() {
        String current = new String(currentField.getPassword());
        String newPassword = new String(newField.getPassword());
        String confirm = new String(confirmField.getPassword());
        run(() -> {
            if (!vendorDAO.isPasswordCorrect(conn(), vendorId, current)) {
                UiUtil.showWarning(this, "The current password is incorrect.");
                return;
            }
            String problem = UiUtil.checkNewPassword(newPassword, confirm);
            if (problem != null) {
                UiUtil.showWarning(this, problem);
                return;
            }
            vendorDAO.changePassword(conn(), vendorId, newPassword);
            currentField.setText("");
            newField.setText("");
            confirmField.setText("");
            UiUtil.showMessage(this, "Password changed.");
        });
    }

    private void deleteAccount() {
        String label = deleteButton.getText();
        run(() -> {
            if (vendorDAO.hasStalls(conn(), vendorId)) {
                UiUtil.showWarning(this, "Your stalls' order history depends on this account, so it cannot be deleted.");
                refresh();
                return;
            }
            JPasswordField passwordField = new JPasswordField(20);
            int answer = JOptionPane.showConfirmDialog(this, UiUtil.form("Enter your password to confirm", passwordField),
                    label, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                return;
            }
            if (!vendorDAO.isPasswordCorrect(conn(), vendorId, new String(passwordField.getPassword()))) {
                UiUtil.showWarning(this, "The password is incorrect.");
                return;
            }
            if (!UiUtil.confirm(this, label + " permanently?")) {
                return;
            }
            vendorDAO.delete(conn(), vendorId);
            app.showFirst(new LoginScreen(app, vendor.isVerified()
                    ? "Your account was deleted." : "Your application was withdrawn."));
        });
    }
}
