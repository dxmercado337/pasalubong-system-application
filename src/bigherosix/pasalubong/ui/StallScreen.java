package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.Stall;
import bigherosix.pasalubong.model.Vendor;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.sql.SQLException;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class StallScreen extends JFrame {

    private final Vendor vendor;
    private final StallDAO stallDAO = new StallDAO();
    private List<Stall> stalls = new ArrayList<>();

    private final DefaultTableModel model = UiHelper.newTableModel(new String[]{
            "Stall", "Address", "Opens", "Closes", "Status", "Products", "Open Orders"});
    private final JTable table = UiHelper.newTable(model);

    private final JTextField nameField = new JTextField(25);
    private final JTextField addressField = new JTextField(25);
    private final JTextField openField = new JTextField("08:00");
    private final JTextField closeField = new JTextField("18:00");

    public StallScreen(Vendor vendor) {
        this.vendor = vendor;

        setTitle("PA-Salubong - My Stalls");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        // clicking a row copies the stall into the form
        table.getSelectionModel().addListSelectionListener(e -> fillForm());

        JPanel form = UiHelper.newForm(
                new String[]{"Stall name:", "Address:", "Opening time (hh:mm):", "Closing time (hh:mm):"},
                new JComponent[]{nameField, addressField, openField, closeField});
        form.setBorder(BorderFactory.createTitledBorder("Stall Details"));

        JButton addButton = new JButton("Add Stall");
        JButton updateButton = new JButton("Save Changes");
        JButton closeButton = new JButton("Close / Reopen");
        JButton deleteButton = UiHelper.newDangerButton("Delete");
        JButton backButton = UiHelper.newSecondaryButton("Back");
        addButton.addActionListener(e -> addStall());
        updateButton.addActionListener(e -> updateStall());
        closeButton.addActionListener(e -> closeOrReopen());
        deleteButton.addActionListener(e -> deleteStall());
        backButton.addActionListener(e -> {
            new VendorHomeScreen(vendor).setVisible(true);
            dispose();
        });

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(form, BorderLayout.CENTER);
        bottom.add(UiHelper.newButtonRow(addButton, updateButton, closeButton, deleteButton, backButton),
                BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);
        UiHelper.setPage(this, content);

        loadStalls();
        setSize(960, 670);
        setLocationRelativeTo(null);
    }

    private void loadStalls() {
        try {
            stalls = stallDAO.findByVendor(vendor.getVendorId());
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not load your stalls: " + e.getMessage());
            return;
        }
        model.setRowCount(0);
        for (Stall s : stalls) {
            model.addRow(new Object[]{s.getStallName(), s.getStallAddress(), s.getOpenTime(), s.getCloseTime(),
                    s.isActive() ? "Open" : "Closed", s.getProductCount(), s.getOpenOrderCount()});
        }
    }

    private void fillForm() {
        int row = table.getSelectedRow();
        if (row != -1) {
            Stall s = stalls.get(row);
            nameField.setText(s.getStallName());
            addressField.setText(s.getStallAddress());
            openField.setText(s.getOpenTime().toString());
            closeField.setText(s.getCloseTime().toString());
        }
    }

    private Stall selectedStall() {
        int row = table.getSelectedRow();
        if (row == -1) {
            UiHelper.showError(this, "Please select a stall first.");
            return null;
        }
        return stalls.get(row);
    }

    // reads and checks the form; returns null (with a message) if something is wrong
    private Stall readForm(int stallId) {
        String name = nameField.getText().trim();
        String address = addressField.getText().trim();
        if (name.isEmpty() || address.isEmpty()) {
            UiHelper.showError(this, "The stall name and address are required.");
            return null;
        }
        LocalTime open;
        LocalTime close;
        try {
            open = LocalTime.parse(openField.getText().trim());
            close = LocalTime.parse(closeField.getText().trim());
        } catch (DateTimeParseException e) {
            UiHelper.showError(this, "Enter the times as hh:mm in 24-hour format, for example 08:00 and 18:30.");
            return null;
        }
        if (!close.isAfter(open)) {
            UiHelper.showError(this, "The closing time must be after the opening time.");
            return null;
        }
        try {
            if (stallDAO.isNameUsed(name, stallId)) {
                UiHelper.showError(this, "Another stall already uses this name.");
                return null;
            }
        } catch (SQLException e) {
            UiHelper.showError(this, e.getMessage());
            return null;
        }
        Stall s = new Stall(name, address, open, close, vendor.getVendorId());
        s.setStallId(stallId);
        return s;
    }

    private void addStall() {
        Stall s = readForm(0);
        if (s == null) {
            return;
        }
        try {
            stallDAO.add(s);
            UiHelper.showInfo(this, "The stall was added.");
            loadStalls();
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not add the stall: " + e.getMessage());
        }
    }

    private void updateStall() {
        Stall selected = selectedStall();
        if (selected == null) {
            return;
        }
        Stall s = readForm(selected.getStallId());
        if (s == null) {
            return;
        }
        try {
            int outside = stallDAO.countOrdersOutsideHours(s.getStallId(), s.getOpenTime(), s.getCloseTime());
            if (outside > 0) {
                UiHelper.showError(this, outside + " open order(s) have a pick-up time outside these hours.\n"
                        + "Finish or cancel them first, or choose hours that include them.");
                return;
            }
            if (stallDAO.update(s)) {
                UiHelper.showInfo(this, "The stall was saved.");
            } else {
                UiHelper.showError(this, "The stall was not saved. Please reload the screen and try again.");
            }
            loadStalls();
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not save the stall: " + e.getMessage());
        }
    }

    private void closeOrReopen() {
        Stall s = selectedStall();
        if (s == null) {
            return;
        }
        if (s.isActive() && s.getOpenOrderCount() > 0) {
            UiHelper.showError(this, "This stall still has open orders, so it cannot be closed.");
            return;
        }
        String action = s.isActive() ? "Close" : "Reopen";
        if (!UiHelper.confirm(this, action + " " + s.getStallName() + "?")) {
            return;
        }
        try {
            boolean done;
            if (s.isActive()) {
                done = stallDAO.close(s.getStallId(), vendor.getVendorId());
            } else {
                done = stallDAO.reopen(s.getStallId(), vendor.getVendorId());
            }
            if (!done) {
                UiHelper.showError(this, "The stall was not changed. It may have new open orders.");
            }
            loadStalls();
        } catch (SQLException e) {
            UiHelper.showError(this, e.getMessage());
        }
    }

    private void deleteStall() {
        Stall s = selectedStall();
        if (s == null) {
            return;
        }
        if (s.getProductCount() > 0 || s.getOrderCount() > 0) {
            UiHelper.showError(this, "This stall has products or orders, so it cannot be deleted.\n"
                    + "Close the stall instead.");
            return;
        }
        if (!UiHelper.confirm(this, "Delete " + s.getStallName() + "? This cannot be undone.")) {
            return;
        }
        try {
            if (!stallDAO.delete(s.getStallId(), vendor.getVendorId())) {
                UiHelper.showError(this, "The stall was not deleted.");
            }
            loadStalls();
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not delete the stall: " + e.getMessage());
        }
    }
}
