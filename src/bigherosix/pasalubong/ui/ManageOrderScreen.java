package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.dao.ProductDAO;
import bigherosix.pasalubong.dao.StallDAO;
import bigherosix.pasalubong.model.OrderLine;
import bigherosix.pasalubong.model.OrderSummary;
import bigherosix.pasalubong.model.Product;
import bigherosix.pasalubong.model.Stall;
import java.awt.BorderLayout;
import java.awt.GridBagLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

// UI-07: Manage Order (customer): change items, payment method or pick-up time, or cancel
public class ManageOrderScreen extends Screen {

    private final int customerId;
    private final int orderId;
    private final OrderDAO orderDAO = new OrderDAO();
    private final ProductDAO productDAO = new ProductDAO();
    private final StallDAO stallDAO = new StallDAO();

    private OrderSummary order;
    private List<OrderLine> lines = new ArrayList<>();

    public ManageOrderScreen(MainApp app, int customerId, int orderId) {
        super(app);
        this.customerId = customerId;
        this.orderId = orderId;
    }

    @Override
    public void refresh() {
        removeAll();
        JButton backButton = new JButton("Back");
        backButton.addActionListener(e -> app.back());

        run(() -> {
            order = orderDAO.findCustomerOrder(conn(), orderId, customerId);
            if (order == null || !order.canBeChanged()) {
                add(UiUtil.row(new JLabel("This order can no longer be changed.")), BorderLayout.NORTH);
                return;
            }
            lines = orderDAO.findLines(conn(), orderId);
            Stall stall = stallDAO.findById(conn(), order.getStallId());
            // Items and payment method are locked once the order is paid (BR-09)
            boolean itemsLocked = !order.isPaymentPending();

            JPanel top = new JPanel();
            top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
            top.add(UiUtil.row(UiUtil.title("Manage Order #" + orderId)));
            top.add(UiUtil.form(
                    "Total", new JLabel(UiUtil.peso(orderDAO.getOrderTotal(conn(), orderId))),
                    "Pick-up", new JLabel(UiUtil.format(order.getPickupDateTime()) + " at " + order.getStallName()),
                    "Payment", new JLabel(order.getPaymentMethod() + ", " + order.getPaymentStatus())));
            add(top, BorderLayout.NORTH);

            // One row per item; while the payment is Pending each row has + and - buttons and a Remove button
            JPanel itemsPanel = new JPanel(new GridBagLayout());
            UiUtil.addRow(itemsPanel, 0, new JLabel("Product"), new JLabel("Quantity"), new JLabel("Unit Price"),
                    new JLabel("Subtotal"));
            for (int i = 0; i < lines.size(); i++) {
                OrderLine line = lines.get(i);
                JLabel name = new JLabel(line.getProductName());
                JLabel quantity = new JLabel(String.valueOf(line.getQuantity()));
                JLabel price = new JLabel(UiUtil.peso(line.getUnitPriceAtOrder()));
                JLabel subtotal = new JLabel(UiUtil.peso(line.getSubtotal()));
                if (itemsLocked) {
                    UiUtil.addRow(itemsPanel, i + 1, name, quantity, price, subtotal);
                    continue;
                }
                JButton plusButton = new JButton("+");
                JButton minusButton = new JButton("-");
                JButton removeButton = new JButton("Remove");
                plusButton.addActionListener(e -> changeQuantity(line, 1));
                minusButton.addActionListener(e -> changeQuantity(line, -1));
                removeButton.addActionListener(e -> removeItem(line));
                // The last item cannot be removed; the order is cancelled instead
                JLabel removeHint = UiUtil.hint(" ");
                if (lines.size() < 2) {
                    removeButton.setEnabled(false);
                    removeHint.setText("Cancel the order instead.");
                }
                UiUtil.addRow(itemsPanel, i + 1, name, quantity, price, subtotal, plusButton, minusButton,
                        removeButton, removeHint);
            }
            JPanel listPanel = new JPanel(new BorderLayout());
            listPanel.add(itemsPanel, BorderLayout.NORTH);
            add(new JScrollPane(listPanel), BorderLayout.CENTER);

            JPanel actions = new JPanel();
            actions.setLayout(new BoxLayout(actions, BoxLayout.Y_AXIS));
            if (itemsLocked) {
                actions.add(UiUtil.row(UiUtil.hint("Items and payment method are locked because the order is paid.")));
            } else {
                JButton addButton = new JButton("Add Item");
                addButton.addActionListener(e -> addItem());
                actions.add(UiUtil.row(addButton));

                JComboBox<String> methodBox = new JComboBox<>(UiUtil.PAYMENT_METHODS);
                methodBox.setSelectedItem(order.getPaymentMethod());
                JButton methodButton = new JButton("Change Payment Method");
                methodButton.addActionListener(e -> changePaymentMethod((String) methodBox.getSelectedItem()));
                actions.add(UiUtil.row(new JLabel("Payment method"), methodBox, methodButton));
            }

            JComboBox<LocalDate> dateBox = UiUtil.pickupDateBox();
            JComboBox<LocalTime> timeBox = new JComboBox<>();
            UiUtil.fillTimes(timeBox, stall.getOpenTime(), stall.getCloseTime());
            JButton rescheduleButton = new JButton("Reschedule Pick-up");
            rescheduleButton.addActionListener(e -> reschedule((LocalDate) dateBox.getSelectedItem(),
                    (LocalTime) timeBox.getSelectedItem()));
            actions.add(UiUtil.row(new JLabel("New pick-up"), dateBox, timeBox, rescheduleButton));

            JButton cancelButton = new JButton("Cancel Order");
            cancelButton.addActionListener(e -> cancel());
            actions.add(UiUtil.row(cancelButton, backButton));
            add(actions, BorderLayout.SOUTH);
        });
        keepBackButton(backButton);
    }

    private void changeQuantity(OrderLine line, int change) {
        int newQuantity = line.getQuantity() + change;
        if (newQuantity < 1) {
            UiUtil.showWarning(this, "The quantity is already 1."
                    + (lines.size() > 1 ? " Use Remove instead." : " Cancel the order instead."));
            return;
        }
        if (newQuantity > UiUtil.MAX_QUANTITY) {
            UiUtil.showWarning(this, "You can order at most " + UiUtil.MAX_QUANTITY + " of one item.");
            return;
        }
        run(() -> {
            if (!orderDAO.canEditItems(conn(), orderId, customerId)) {
                UiUtil.showWarning(this, "This order's items can no longer be changed.");
            } else {
                orderDAO.updateQuantity(conn(), orderId, line.getProductId(), newQuantity);
            }
            refresh();
        });
    }

    private void removeItem(OrderLine line) {
        if (!UiUtil.confirm(this, "Remove " + line.getProductName() + " from the order?")) {
            return;
        }
        run(() -> {
            if (!orderDAO.canEditItems(conn(), orderId, customerId)) {
                UiUtil.showWarning(this, "This order's items can no longer be changed.");
            } else {
                orderDAO.removeLine(conn(), orderId, line.getProductId());
            }
            refresh();
        });
    }

    // Only products from the order's stall are offered; an item already in the order is raised instead
    private void addItem() {
        run(() -> {
            List<Product> products = productDAO.findCatalog(conn(), null, null, order.getStallId(), null, null);
            if (products.isEmpty()) {
                UiUtil.showWarning(this, "This stall has no products to add right now.");
                return;
            }
            String[] names = new String[products.size()];
            for (int i = 0; i < products.size(); i++) {
                names[i] = products.get(i).getProductName() + "  " + UiUtil.peso(products.get(i).getUnitPrice());
            }
            JComboBox<String> productBox = new JComboBox<>(names);
            JSpinner quantitySpinner = new JSpinner(new SpinnerNumberModel(1, 1, UiUtil.MAX_QUANTITY, 1));
            int answer = JOptionPane.showConfirmDialog(this,
                    UiUtil.form("Product", productBox, "Quantity", quantitySpinner),
                    "Add Item", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) {
                return;
            }
            Product product = products.get(productBox.getSelectedIndex());
            int quantity = (Integer) quantitySpinner.getValue();
            if (!orderDAO.canEditItems(conn(), orderId, customerId)) {
                UiUtil.showWarning(this, "This order's items can no longer be changed.");
                refresh();
                return;
            }

            OrderLine existing = null;
            for (OrderLine line : lines) {
                if (line.getProductId() == product.getProductId()) {
                    existing = line;
                }
            }
            if (existing == null) {
                orderDAO.addLine(conn(), orderId, product.getProductId(), product.getUnitPrice(), quantity);
            } else if (existing.getQuantity() + quantity > UiUtil.MAX_QUANTITY) {
                UiUtil.showWarning(this, "You can order at most " + UiUtil.MAX_QUANTITY + " of one item.");
            } else {
                orderDAO.updateQuantity(conn(), orderId, product.getProductId(), existing.getQuantity() + quantity);
                UiUtil.showMessage(this, product.getProductName() + " is already in the order; quantity is now "
                        + (existing.getQuantity() + quantity) + ".");
            }
            refresh();
        });
    }

    private void changePaymentMethod(String method) {
        if (method.equals(order.getPaymentMethod())) {
            UiUtil.showWarning(this, "The order is already paid by " + method + ".");
            return;
        }
        run(() -> {
            if (!orderDAO.canEditItems(conn(), orderId, customerId)) {
                UiUtil.showWarning(this, "The payment method can no longer be changed.");
                refresh();
                return;
            }
            orderDAO.changePaymentMethod(conn(), orderId, method);
            refresh();
            if (!method.equals("Cash-in-Hand") && UiUtil.confirm(this, "Payment method changed to " + method
                    + ". Pay now?")) {
                app.open(new PayScreen(app, customerId, orderId));
            }
        });
    }

    private void reschedule(LocalDate date, LocalTime time) {
        if (date == null || time == null) {
            UiUtil.showWarning(this, "Choose a pick-up date and time.");
            return;
        }
        LocalDateTime pickup = LocalDateTime.of(date, time);
        run(() -> {
            // Checked from the current time, so the new pick-up is always at least 2 hours ahead (BR-07)
            if (!orderDAO.isValidPickup(conn(), order.getStallId(), pickup)) {
                UiUtil.showWarning(this, "That pick-up time is not allowed. Choose a time at least 2 hours from now,\n"
                        + "no more than 30 days ahead, and inside the stall's opening hours.");
                return;
            }
            if (!orderDAO.canReschedule(conn(), orderId, customerId)) {
                UiUtil.showWarning(this, "This order can no longer be rescheduled.");
                refresh();
                return;
            }
            orderDAO.reschedule(conn(), orderId, customerId, pickup);
            UiUtil.showMessage(this, "Pick-up moved to " + UiUtil.format(pickup) + ".");
            refresh();
        });
    }

    private void cancel() {
        if (!UiUtil.confirm(this, "Cancel order #" + orderId + "?")) {
            return;
        }
        run(() -> {
            orderDAO.cancelOrder(conn(), orderId, "Customer", customerId);
            if ("Paid".equals(order.getPaymentStatus())) {
                UiUtil.showMessage(this, "Order cancelled. Your payment of " + UiUtil.peso(order.getOrderTotal())
                        + " is marked Refunded.");
            } else {
                UiUtil.showMessage(this, "Order cancelled.");
            }
            app.back();
        });
    }
}
