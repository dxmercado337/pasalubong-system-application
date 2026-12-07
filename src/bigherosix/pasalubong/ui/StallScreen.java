package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.OrderSummary;
import bigherosix.pasalubong.model.Stall;
import bigherosix.pasalubong.util.Validator;
import java.awt.BorderLayout;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

// UI-11: Stall Management
public class StallScreen extends Screen {

    private final int vendorId;
    private final StallDAO stallDAO = new StallDAO();
    private final OrderDAO orderDAO = new OrderDAO();

    private final DefaultTableModel model = UiUtil.tableModel("Stall", "Address", "Hours", "Status",
            "Products", "Open Orders");
    private final JTable table = UiUtil.table(model);
    private final JButton editButton = new JButton("Edit");
    private final JButton closeButton = new JButton("Close Stall");
    private final JButton deleteButton = UiUtil.dangerButton("Delete");
    private final JButton productsButton = new JButton("View Products");
    private final JLabel deleteHint = UiUtil.hint(" ");
    private List<Stall> stalls = new ArrayList<>();

    public StallScreen(MainApp app, int vendorId) {
        super(app);
        this.vendorId = vendorId;

        JButton addButton = new JButton("Add Stall");
        JButton backButton = UiUtil.secondaryButton("Back");
        addButton.addActionListener(e -> addStall());
        editButton.addActionListener(e -> editStall(selectedStall()));
        closeButton.addActionListener(e -> closeOrReopen(selectedStall()));
        deleteButton.addActionListener(e -> deleteStall(selectedStall()));
        productsButton.addActionListener(e ->
                app.open(new ProductScreen(app, vendorId, selectedStall().getStallId())));
        backButton.addActionListener(e -> app.back());
        // The buttons follow the selected stall
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        UiUtil.badgeColumn(table, 3);   // Open / Closed badge

        add(UiUtil.row(UiUtil.title("My Stalls")), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(UiUtil.row(addButton, editButton, closeButton, deleteButton, productsButton, backButton, deleteHint),
                BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        int selected = table.getSelectedRow();
        run(() -> {
            stalls = stallDAO.findByVendor(conn(), vendorId);
            model.setRowCount(0);
            for (Stall s : stalls) {
                model.addRow(new Object[]{s.getStallName(), s.getStallAddress(), hours(s),
                        s.isActive() ? "Open" : "Closed", s.getProductCount(), s.getOpenOrderCount()});
            }
        });
        // Keep the same row selected after the list is read again
        if (selected >= 0 && selected < model.getRowCount()) {
            table.setRowSelectionInterval(selected, selected);
        }
        updateButtons();
    }

    private Stall selectedStall() {
        int row = table.getSelectedRow();
        return row < 0 ? null : stalls.get(row);
    }

    private void updateButtons() {
        Stall stall = selectedStall();
        editButton.setEnabled(stall != null);
        closeButton.setEnabled(stall != null);
        productsButton.setEnabled(stall != null);
        closeButton.setText(stall != null && !stall.isActive() ? "Reopen Stall" : "Close Stall");
        // A stall can be deleted only when it has no products and no orders
        boolean canDelete = stall != null && stall.getProductCount() == 0 && stall.getOrderCount() == 0;
        deleteButton.setEnabled(canDelete);
        deleteHint.setText(stall != null && !canDelete ? "Delete: the stall has products or orders. Close the stall instead." : " ");
    }

    private void addStall() {
        JTextField nameField = new JTextField(25);
        JTextField addressField = new JTextField(25);
        JComboBox<LocalTime> openBox = new JComboBox<>();
        JComboBox<LocalTime> closeBox = new JComboBox<>();
        UiUtil.fillTimes(openBox, LocalTime.MIN, LocalTime.of(23, 30));
        UiUtil.fillTimes(closeBox, LocalTime.MIN, LocalTime.of(23, 30));
        openBox.setSelectedItem(LocalTime.of(8, 0));
        closeBox.setSelectedItem(LocalTime.of(18, 0));

        // The form opens again until the stall is saved or the vendor presses Cancel
        while (showStallForm("Add Stall", nameField, addressField, openBox, closeBox)) {
            String name = nameField.getText().trim();
            String address = addressField.getText().trim();
            LocalTime open = (LocalTime) openBox.getSelectedItem();
            LocalTime close = (LocalTime) closeBox.getSelectedItem();
            try {
                String problem = checkStall(name, address, open, close, 0);
                if (problem == null) {
                    stallDAO.add(conn(), vendorId, name, address, open, close);
                    UiUtil.showMessage(this, "Stall added. It is open and ready for products.");
                    refresh();
                    return;
                }
                UiUtil.showWarning(this, problem);
            } catch (SQLException e) {
                UiUtil.showError(this, e);
            }
        }
    }

    private void editStall(Stall stall) {
        JTextField nameField = new JTextField(stall.getStallName(), 25);
        JTextField addressField = new JTextField(stall.getStallAddress(), 25);
        JComboBox<LocalTime> openBox = new JComboBox<>();
        JComboBox<LocalTime> closeBox = new JComboBox<>();
        UiUtil.fillTimes(openBox, LocalTime.MIN, LocalTime.of(23, 30));
        UiUtil.fillTimes(closeBox, LocalTime.MIN, LocalTime.of(23, 30));
        openBox.setSelectedItem(stall.getOpenTime());
        closeBox.setSelectedItem(stall.getCloseTime());

        while (showStallForm("Edit Stall", nameField, addressField, openBox, closeBox)) {
            String name = nameField.getText().trim();
            String address = addressField.getText().trim();
            LocalTime open = (LocalTime) openBox.getSelectedItem();
            LocalTime close = (LocalTime) closeBox.getSelectedItem();
            try {
                String problem = checkStall(name, address, open, close, stall.getStallId());
                if (problem == null) {
                    problem = checkOpenOrders(stall, open, close);
                }
                if (problem == null) {
                    stallDAO.update(conn(), stall.getStallId(), vendorId, name, address, open, close);
                    UiUtil.showMessage(this, "Stall saved.");
                    refresh();
                    return;
                }
                UiUtil.showWarning(this, problem);
            } catch (SQLException e) {
                UiUtil.showError(this, e);
            }
        }
    }

    // New hours are refused if an open order's pick-up falls outside them
    private String checkOpenOrders(Stall stall, LocalTime open, LocalTime close) throws SQLException {
        List<OrderSummary> outside = orderDAO.findOpenOrdersOutsideHours(conn(), stall.getStallId(), open, close);
        if (outside.isEmpty()) {
            return null;
        }
        StringBuilder text = new StringBuilder("These open orders have a pick-up outside the new hours:\n");
        for (OrderSummary o : outside) {
            text.append("Order #").append(o.getPreorderId()).append("  pick-up ")
                    .append(UiUtil.format(o.getPickupDateTime())).append("  ")
                    .append(o.getCustomerName()).append("\n");
        }
        return text + "The hours were not changed.";
    }

    // Returns true when the vendor pressed OK
    private boolean showStallForm(String title, JTextField nameField, JTextField addressField,
                                  JComboBox<LocalTime> openBox, JComboBox<LocalTime> closeBox) {
        return JOptionPane.showConfirmDialog(this,
                UiUtil.form("Stall Name", nameField, "Address", addressField,
                        "Opening time", openBox, "Closing time", closeBox),
                title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    // Returns the problem with the stall form, or null when it can be saved
    private String checkStall(String name, String address, LocalTime open, LocalTime close, int stallId)
            throws SQLException {
        if (name.isEmpty() || address.isEmpty()) {
            return "The stall name and address are required.";
        }
        if (Validator.isTooLong(name, Validator.MAX_NAME)) {
            return "The stall name can have at most " + Validator.MAX_NAME + " characters.";
        }
        if (Validator.isTooLong(address, Validator.MAX_ADDRESS)) {
            return "The address can have at most " + Validator.MAX_ADDRESS + " characters.";
        }
        if (!close.isAfter(open)) {
            return "The closing time must be after the opening time.";
        }
        if (stallDAO.isNameTaken(conn(), name, stallId)) {
            return "A stall with this name already exists.";
        }
        return null;
    }

    private void closeOrReopen(Stall stall) {
        run(() -> {
            if (!stall.isActive()) {
                stallDAO.reopen(conn(), stall.getStallId(), vendorId);
                UiUtil.showMessage(this, "Stall reopened. Its active products are back in the catalog.");
            } else if (stall.getOpenOrderCount() > 0) {
                UiUtil.showWarning(this, "This stall has " + stall.getOpenOrderCount()
                        + " open order(s). Complete or cancel them before closing the stall.");
            } else if (UiUtil.confirm(this, "Close " + stall.getStallName()
                    + "? All its products will be hidden from the catalog.")) {
                if (stallDAO.close(conn(), stall.getStallId(), vendorId)) {
                    UiUtil.showMessage(this, "Stall closed.");
                } else {
                    UiUtil.showWarning(this, "The stall could not be closed because it has open orders.");
                }
            }
            refresh();
        });
    }

    private void deleteStall(Stall stall) {
        if (!UiUtil.confirm(this, "Delete " + stall.getStallName() + " permanently?")) {
            return;
        }
        run(() -> {
            stallDAO.delete(conn(), stall.getStallId(), vendorId);
            UiUtil.showMessage(this, "Stall deleted.");
            refresh();
        });
    }

    private String hours(Stall stall) {
        return UiUtil.format(stall.getOpenTime()) + " - " + UiUtil.format(stall.getCloseTime());
    }
}
