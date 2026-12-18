package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.Stall;
import bigherosix.pasalubong.model.Vendor;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class StallScreen extends JFrame {

    private final Vendor vendor;
    private final StallDAO stallDAO = new StallDAO();
    private List<Stall> stalls = new ArrayList<>();

    private final DefaultTableModel model = UiHelper.newTableModel(new String[]{
            "Stall", "Address", "Hours", "Status", "Products", "Open Orders"});
    private final JTable table = UiHelper.newTable(model);

    private final JButton editButton = new JButton("Edit");
    private final JButton closeButton = new JButton("Close Stall");
    private final JButton deleteButton = UiHelper.newDangerButton("Delete");
    private final JButton productsButton = new JButton("View Products");
    private final JLabel deleteHint = UiHelper.newHint(" ");

    public StallScreen(Vendor vendor) {
        this.vendor = vendor;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        JButton addButton = new JButton("Add Stall");
        JButton backButton = UiHelper.newSecondaryButton("Back");
        addButton.addActionListener(e -> addStall());
        editButton.addActionListener(e -> editStall());
        closeButton.addActionListener(e -> closeOrReopen());
        deleteButton.addActionListener(e -> deleteStall());
        productsButton.addActionListener(e -> {
            new ProductScreen(vendor, selectedStall().getStallName()).setVisible(true);
            dispose();
        });
        backButton.addActionListener(e -> {
            new VendorHomeScreen(vendor).setVisible(true);
            dispose();
        });
        // the buttons change with the selected stall
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        UiHelper.showAsBadges(table, 3);   // Open / Closed badge

        JPanel content = UiHelper.newContent();
        content.add(UiHelper.newRow(UiHelper.newTitle("My Stalls")), BorderLayout.NORTH);
        content.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(UiHelper.newRow(addButton, editButton, closeButton, deleteButton, productsButton, backButton,
                deleteHint), BorderLayout.SOUTH);
        UiHelper.setPage(this, content);

        loadStalls();
    }

    private void loadStalls() {
        int selected = table.getSelectedRow();
        try {
            stalls = stallDAO.findByVendor(vendor.getVendorId());
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not load your stalls: " + e.getMessage());
            return;
        }
        model.setRowCount(0);
        for (Stall s : stalls) {
            model.addRow(new Object[]{s.getStallName(), s.getStallAddress(),
                    UiHelper.hours(s.getOpenTime(), s.getCloseTime()), s.isActive() ? "Open" : "Closed",
                    s.getProductCount(), s.getOpenOrderCount()});
        }
        // keep the same row selected after a change
        if (selected != -1 && selected < model.getRowCount()) {
            table.setRowSelectionInterval(selected, selected);
        }
        updateButtons();
    }

    private Stall selectedStall() {
        int row = table.getSelectedRow();
        if (row == -1) {
            return null;
        }
        return stalls.get(row);
    }

    private void updateButtons() {
        Stall stall = selectedStall();
        editButton.setEnabled(stall != null);
        closeButton.setEnabled(stall != null);
        productsButton.setEnabled(stall != null);
        closeButton.setText(stall != null && !stall.isActive() ? "Reopen Stall" : "Close Stall");
        boolean canDelete = stall != null && stall.getProductCount() == 0 && stall.getOrderCount() == 0;
        deleteButton.setEnabled(canDelete);
        if (stall != null && !canDelete) {
            deleteHint.setText("Delete: the stall has products or orders. Close the stall instead.");
        } else {
            deleteHint.setText(" ");
        }
    }

    // shows the stall form in a dialog; returns true if OK was clicked
    private boolean showStallForm(String title, JTextField nameField, JTextField addressField,
                                  JComboBox<LocalTime> openBox, JComboBox<LocalTime> closeBox) {
        JPanel form = UiHelper.newForm(new String[]{"Stall Name", "Address", "Opening time", "Closing time"},
                new JComponent[]{nameField, addressField, openBox, closeBox});
        return JOptionPane.showConfirmDialog(this, form, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    // a time picker with every half hour of the day
    private JComboBox<LocalTime> newTimeBox(LocalTime selected) {
        JComboBox<LocalTime> box = new JComboBox<>();
        UiHelper.fillTimes(box, LocalTime.MIN, LocalTime.of(23, 30));
        box.setSelectedItem(selected);
        return box;
    }

    // checks the form; returns the problem, or null if the stall can be saved
    private String checkStall(String name, String address, LocalTime open, LocalTime close, int stallId)
            throws SQLException {
        if (name.isEmpty() || address.isEmpty()) {
            return "The stall name and address are required.";
        }
        if (!close.isAfter(open)) {
            return "The closing time must be after the opening time.";
        }
        if (stallDAO.isNameUsed(name, stallId)) {
            return "A stall with this name already exists.";
        }
        return null;
    }

    private void addStall() {
        JTextField nameField = new JTextField(25);
        JTextField addressField = new JTextField(25);
        JComboBox<LocalTime> openBox = newTimeBox(LocalTime.of(8, 0));
        JComboBox<LocalTime> closeBox = newTimeBox(LocalTime.of(18, 0));

        // the form opens again until the stall is saved or Cancel is clicked
        while (showStallForm("Add Stall", nameField, addressField, openBox, closeBox)) {
            String name = nameField.getText().trim();
            String address = addressField.getText().trim();
            LocalTime open = (LocalTime) openBox.getSelectedItem();
            LocalTime close = (LocalTime) closeBox.getSelectedItem();
            try {
                String problem = checkStall(name, address, open, close, 0);
                if (problem == null) {
                    stallDAO.add(new Stall(name, address, open, close, vendor.getVendorId()));
                    UiHelper.showInfo(this, "Stall added. It is open and ready for products.");
                    loadStalls();
                    return;
                }
                UiHelper.showError(this, problem);
            } catch (SQLException e) {
                UiHelper.showError(this, "Could not add the stall: " + e.getMessage());
            }
        }
    }

    private void editStall() {
        Stall stall = selectedStall();
        JTextField nameField = new JTextField(stall.getStallName(), 25);
        JTextField addressField = new JTextField(stall.getStallAddress(), 25);
        JComboBox<LocalTime> openBox = newTimeBox(stall.getOpenTime());
        JComboBox<LocalTime> closeBox = newTimeBox(stall.getCloseTime());

        while (showStallForm("Edit Stall", nameField, addressField, openBox, closeBox)) {
            String name = nameField.getText().trim();
            String address = addressField.getText().trim();
            LocalTime open = (LocalTime) openBox.getSelectedItem();
            LocalTime close = (LocalTime) closeBox.getSelectedItem();
            try {
                String problem = checkStall(name, address, open, close, stall.getStallId());
                if (problem == null) {
                    int outside = stallDAO.countOrdersOutsideHours(stall.getStallId(), open, close);
                    if (outside > 0) {
                        problem = outside + " open order(s) have a pick-up time outside these hours.\n"
                                + "The hours were not changed.";
                    }
                }
                if (problem == null) {
                    Stall changed = new Stall(name, address, open, close, vendor.getVendorId());
                    changed.setStallId(stall.getStallId());
                    if (stallDAO.update(changed)) {
                        UiHelper.showInfo(this, "Stall saved.");
                    } else {
                        UiHelper.showError(this, "The stall was not saved.");
                    }
                    loadStalls();
                    return;
                }
                UiHelper.showError(this, problem);
            } catch (SQLException e) {
                UiHelper.showError(this, "Could not save the stall: " + e.getMessage());
            }
        }
    }

    private void closeOrReopen() {
        Stall stall = selectedStall();
        try {
            if (!stall.isActive()) {
                stallDAO.reopen(stall.getStallId(), vendor.getVendorId());
                UiHelper.showInfo(this, "Stall reopened. Its active products are back in the catalog.");
            } else if (stall.getOpenOrderCount() > 0) {
                UiHelper.showError(this, "This stall has " + stall.getOpenOrderCount()
                        + " open order(s). Complete or cancel them before closing the stall.");
            } else if (UiHelper.confirm(this, "Close " + stall.getStallName()
                    + "? All its products will be hidden from the catalog.")) {
                if (stallDAO.close(stall.getStallId(), vendor.getVendorId())) {
                    UiHelper.showInfo(this, "Stall closed.");
                } else {
                    UiHelper.showError(this, "The stall could not be closed because it has open orders.");
                }
            }
            loadStalls();
        } catch (SQLException e) {
            UiHelper.showError(this, e.getMessage());
        }
    }

    private void deleteStall() {
        Stall stall = selectedStall();
        if (!UiHelper.confirm(this, "Delete " + stall.getStallName() + " permanently?")) {
            return;
        }
        try {
            if (stallDAO.delete(stall.getStallId(), vendor.getVendorId())) {
                UiHelper.showInfo(this, "Stall deleted.");
            } else {
                UiHelper.showError(this, "The stall was not deleted.");
            }
            table.clearSelection();
            loadStalls();
        } catch (SQLException e) {
            UiHelper.showError(this, "Could not delete the stall: " + e.getMessage());
        }
    }
}
