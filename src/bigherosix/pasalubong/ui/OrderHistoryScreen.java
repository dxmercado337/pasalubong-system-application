package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.model.OrderFilter;
import bigherosix.pasalubong.model.OrderSummary;
import java.awt.BorderLayout;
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

// UI-06: Order History
public class OrderHistoryScreen extends Screen {

    private final int customerId;
    private final OrderDAO orderDAO = new OrderDAO();

    private final JComboBox<String> statusBox = new JComboBox<>();
    private final JTextField orderFromField = new JTextField(9);
    private final JTextField orderToField = new JTextField(9);
    private final JTextField pickupFromField = new JTextField(9);
    private final JTextField pickupToField = new JTextField(9);
    private final JComboBox<String> stallBox = new JComboBox<>();
    private final JComboBox<String> paymentStatusBox = new JComboBox<>();
    private final DefaultTableModel model = UiUtil.tableModel("Order #", "Pick-up", "Stall", "Total", "Status",
            "Payment");
    private final JTable table = UiUtil.table(model);

    private OrderFilter filter = new OrderFilter();
    private List<OrderSummary> orders = new ArrayList<>();
    // The stalls that appear in this customer's orders, for the stall filter
    private final List<Integer> stallIds = new ArrayList<>();

    public OrderHistoryScreen(MainApp app, int customerId) {
        super(app);
        this.customerId = customerId;

        statusBox.addItem(UiUtil.ANY);
        for (String s : UiUtil.ORDER_STATUSES) {
            statusBox.addItem(s);
        }
        paymentStatusBox.addItem(UiUtil.ANY);
        for (String s : UiUtil.PAYMENT_STATUSES) {
            paymentStatusBox.addItem(s);
        }
        stallBox.addItem(UiUtil.ANY);
        run(() -> {
            for (OrderSummary o : orderDAO.findCustomerOrders(conn(), customerId, new OrderFilter())) {
                if (!stallIds.contains(o.getStallId())) {
                    stallIds.add(o.getStallId());
                    stallBox.addItem(o.getStallName());
                }
            }
        });

        JButton applyButton = new JButton("Apply Filters");
        JButton clearButton = UiUtil.secondaryButton("Clear Filters");
        JButton openButton = new JButton("Open Details");
        JButton backButton = UiUtil.secondaryButton("Back");
        applyButton.addActionListener(e -> applyFilters());
        clearButton.addActionListener(e -> clearFilters());
        openButton.addActionListener(e -> openSelected());
        backButton.addActionListener(e -> app.back());
        UiUtil.onDoubleClick(table, this::openSelected);
        // Status badges for the order and its payment
        UiUtil.badgeColumn(table, 4);
        UiUtil.badgeColumn(table, 5);

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(UiUtil.row(UiUtil.title("My Orders")));
        top.add(UiUtil.row(new JLabel("Status"), statusBox, new JLabel("Stall"), stallBox,
                new JLabel("Payment"), paymentStatusBox));
        top.add(UiUtil.row(new JLabel("Ordered from"), orderFromField, new JLabel("to"), orderToField,
                new JLabel("Pick-up from"), pickupFromField, new JLabel("to"), pickupToField,
                new JLabel("(yyyy-MM-dd)")));
        top.add(UiUtil.row(applyButton, clearButton));
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(UiUtil.row(openButton, backButton), BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        run(() -> {
            orders = orderDAO.findCustomerOrders(conn(), customerId, filter);
            model.setRowCount(0);
            for (OrderSummary o : orders) {
                model.addRow(new Object[]{o.getPreorderId(), UiUtil.format(o.getPickupDateTime()),
                        o.getStallName(), UiUtil.peso(o.getOrderTotal()),
                        o.getOrderStatus(), o.getPaymentStatus() == null ? "No payment" : o.getPaymentStatus()});
            }
        });
    }

    private void applyFilters() {
        OrderFilter f = new OrderFilter();
        try {
            f.setOrderFrom(UiUtil.readDate(orderFromField, "Ordered from"));
            f.setOrderTo(UiUtil.readDate(orderToField, "Ordered to"));
            f.setPickupFrom(UiUtil.readDate(pickupFromField, "Pick-up from"));
            f.setPickupTo(UiUtil.readDate(pickupToField, "Pick-up to"));
        } catch (IllegalArgumentException e) {
            UiUtil.showWarning(this, e.getMessage());
            return;
        }
        if (statusBox.getSelectedIndex() > 0) {
            f.getStatuses().add((String) statusBox.getSelectedItem());
        }
        if (stallBox.getSelectedIndex() > 0) {
            f.setStall(stallIds.get(stallBox.getSelectedIndex() - 1), (String) stallBox.getSelectedItem());
        }
        if (paymentStatusBox.getSelectedIndex() > 0) {
            f.setPaymentStatus((String) paymentStatusBox.getSelectedItem());
        }
        filter = f;
        refresh();
    }

    private void clearFilters() {
        statusBox.setSelectedIndex(0);
        stallBox.setSelectedIndex(0);
        paymentStatusBox.setSelectedIndex(0);
        orderFromField.setText("");
        orderToField.setText("");
        pickupFromField.setText("");
        pickupToField.setText("");
        filter = new OrderFilter();
        refresh();
    }

    private void openSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UiUtil.showWarning(this, "Select an order first.");
            return;
        }
        app.open(new OrderDetailScreen(app, customerId, orders.get(row).getPreorderId()));
    }
}
