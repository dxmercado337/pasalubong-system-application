package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.OrderFilter;
import bigherosix.pasalubong.model.OrderSummary;
import bigherosix.pasalubong.model.Stall;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

// UI-13: Vendor Orders
public class VendorOrdersScreen extends Screen {

    private static final String OPEN = "Open (In Progress + Ready for Pickup)";

    private final int vendorId;
    private final OrderDAO orderDAO = new OrderDAO();
    private final StallDAO stallDAO = new StallDAO();

    private final JComboBox<String> statusBox = new JComboBox<>();
    private final JTextField pickupFromField = new JTextField(9);
    private final JTextField pickupToField = new JTextField(9);
    private final JComboBox<String> stallBox = new JComboBox<>();
    private final JTextField customerField = new JTextField(12);
    private final JComboBox<String> methodBox = new JComboBox<>();
    private final JComboBox<String> paymentStatusBox = new JComboBox<>();
    private final DefaultTableModel model = UiUtil.tableModel("Order #", "Pick-up", "Customer", "Stall", "Total",
            "Status", "Method", "Payment");
    private final JTable table = UiUtil.table(model);

    private List<Stall> stalls = new ArrayList<>();
    private List<OrderSummary> orders = new ArrayList<>();
    private OrderFilter filter = new OrderFilter();

    // today = true when opened from the "Today's pick-ups" card
    public VendorOrdersScreen(MainApp app, int vendorId, boolean today) {
        super(app);
        this.vendorId = vendorId;

        statusBox.addItem(OPEN);
        statusBox.addItem(UiUtil.ANY);
        for (String s : UiUtil.ORDER_STATUSES) {
            statusBox.addItem(s);
        }
        methodBox.addItem(UiUtil.ANY);
        for (String m : UiUtil.PAYMENT_METHODS) {
            methodBox.addItem(m);
        }
        paymentStatusBox.addItem(UiUtil.ANY);
        for (String s : UiUtil.PAYMENT_STATUSES) {
            paymentStatusBox.addItem(s);
        }
        stallBox.addItem(UiUtil.ANY);
        run(() -> stalls = stallDAO.findByVendor(conn(), vendorId));
        for (Stall s : stalls) {
            stallBox.addItem(s.getStallName());
        }

        JButton applyButton = new JButton("Apply Filters");
        JButton todayButton = new JButton("Today");
        JButton clearButton = new JButton("Show Open Orders");
        JButton openButton = new JButton("Open Details");
        JButton backButton = UiUtil.secondaryButton("Back");
        applyButton.addActionListener(e -> applyFilters());
        todayButton.addActionListener(e -> {
            pickupFromField.setText(LocalDate.now().toString());
            pickupToField.setText(LocalDate.now().toString());
            applyFilters();
        });
        clearButton.addActionListener(e -> clearFilters());
        openButton.addActionListener(e -> openSelected());
        backButton.addActionListener(e -> app.back());
        UiUtil.onDoubleClick(table, this::openSelected);
        // Status badges for the order and its payment
        UiUtil.badgeColumn(table, 5);
        UiUtil.badgeColumn(table, 7);

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(UiUtil.row(UiUtil.title("Orders")));
        top.add(UiUtil.row(new JLabel("Status"), statusBox, new JLabel("Stall"), stallBox,
                new JLabel("Customer name"), customerField));
        top.add(UiUtil.row(new JLabel("Pick-up from"), pickupFromField, new JLabel("to"), pickupToField,
                new JLabel("(yyyy-MM-dd)"), todayButton, new JLabel("Method"), methodBox,
                new JLabel("Payment"), paymentStatusBox));
        top.add(UiUtil.row(applyButton, clearButton));
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(UiUtil.row(openButton, backButton), BorderLayout.SOUTH);

        if (today) {
            pickupFromField.setText(LocalDate.now().toString());
            pickupToField.setText(LocalDate.now().toString());
        }
        applyFilters();
    }

    @Override
    public void refresh() {
        run(() -> {
            orders = orderDAO.findVendorOrders(conn(), vendorId, filter);
            model.setRowCount(0);
            for (OrderSummary o : orders) {
                model.addRow(new Object[]{o.getPreorderId(), UiUtil.format(o.getPickupDateTime()), o.getCustomerName(),
                        o.getStallName(), UiUtil.peso(o.getOrderTotal()), o.getOrderStatus(),
                        o.getPaymentMethod() == null ? "-" : o.getPaymentMethod(),
                        o.getPaymentStatus() == null ? "No payment" : o.getPaymentStatus()});
            }
        });
    }

    private void applyFilters() {
        OrderFilter f = new OrderFilter();
        try {
            LocalDate from = UiUtil.readDate(pickupFromField, "Pick-up from");
            LocalDate to = UiUtil.readDate(pickupToField, "Pick-up to");
            f.setPickupFrom(from);
            // One date only means that day
            f.setPickupTo(to == null ? from : to);
        } catch (IllegalArgumentException e) {
            UiUtil.showWarning(this, e.getMessage());
            return;
        }
        if (OPEN.equals(statusBox.getSelectedItem())) {
            f.getStatuses().add("In Progress");
            f.getStatuses().add("Ready for Pickup");
        } else if (statusBox.getSelectedIndex() > 1) {
            f.getStatuses().add((String) statusBox.getSelectedItem());
        }
        if (stallBox.getSelectedIndex() > 0) {
            Stall s = stalls.get(stallBox.getSelectedIndex() - 1);
            f.setStall(s.getStallId(), s.getStallName());
        }
        String name = customerField.getText().trim();
        f.setCustomerName(name.isEmpty() ? null : name);
        if (methodBox.getSelectedIndex() > 0) {
            f.setPaymentMethod((String) methodBox.getSelectedItem());
        }
        if (paymentStatusBox.getSelectedIndex() > 0) {
            f.setPaymentStatus((String) paymentStatusBox.getSelectedItem());
        }
        filter = f;
        refresh();
    }

    // The default list: open orders, soonest pick-up first
    private void clearFilters() {
        statusBox.setSelectedIndex(0);
        stallBox.setSelectedIndex(0);
        methodBox.setSelectedIndex(0);
        paymentStatusBox.setSelectedIndex(0);
        pickupFromField.setText("");
        pickupToField.setText("");
        customerField.setText("");
        applyFilters();
    }

    private void openSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiUtil.showWarning(this, "Select an order first.");
            return;
        }
        app.open(new VendorOrderDetailScreen(app, vendorId, orders.get(row).getPreorderId()));
    }
}
