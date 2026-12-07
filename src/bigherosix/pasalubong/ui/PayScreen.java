package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.model.OrderSummary;
import java.awt.BorderLayout;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Random;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

// UI-08: Pay for Order (simulated online payment)
public class PayScreen extends Screen {

    private final int customerId;
    private final int orderId;
    private final OrderDAO orderDAO = new OrderDAO();

    public PayScreen(MainApp app, int customerId, int orderId) {
        super(app);
        this.customerId = customerId;
        this.orderId = orderId;
    }

    @Override
    public void refresh() {
        removeAll();
        JButton backButton = UiUtil.secondaryButton("Back");
        backButton.addActionListener(e -> app.back());

        run(() -> {
            OrderSummary o = orderDAO.findCustomerOrder(conn(), orderId, customerId);
            if (o == null) {
                add(UiUtil.row(new JLabel("Order #" + orderId + " was not found in your orders.")), BorderLayout.NORTH);
                return;
            }
            JPanel top = new JPanel();
            top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
            top.add(UiUtil.row(UiUtil.title("Pay for Order #" + orderId)));
            top.add(UiUtil.form(
                    "Stall", new JLabel(o.getStallName()),
                    "Pick-up", new JLabel(UiUtil.format(o.getPickupDateTime())),
                    "Amount due", new JLabel(UiUtil.peso(o.getOrderTotal())),
                    "Method", new JLabel(o.getPaymentMethod())));
            top.add(UiUtil.row(UiUtil.hint("Simulated online payment: no card numbers are entered or stored.")));
            add(top, BorderLayout.NORTH);
            add(new JScrollPane(UiUtil.linesTable(orderDAO.findLines(conn(), orderId))), BorderLayout.CENTER);

            JButton confirmButton = new JButton("Confirm Payment");
            confirmButton.addActionListener(e -> pay(o.getPaymentMethod()));
            add(UiUtil.row(confirmButton, backButton), BorderLayout.SOUTH);
        });
        keepBackButton(backButton);
    }

    private void pay(String method) {
        try {
            // sp_pay_order refuses if the order is not open, already paid, cash, or past pick-up
            orderDAO.payOrder(conn(), orderId, customerId, makeReferenceNo(method));
            OrderSummary paid = orderDAO.findCustomerOrder(conn(), orderId, customerId);
            UiUtil.showMessage(this, "Payment received. Receipt:"
                    + "\nOrder #: " + orderId
                    + "\nAmount paid: " + UiUtil.peso(paid.getOrderTotal())
                    + "\nMethod: " + paid.getPaymentMethod()
                    + "\nReference No: " + paid.getReferenceNo()
                    + "\nPaid on: " + UiUtil.format(paid.getPaidDateTime()));
            app.back();
        } catch (SQLException e) {
            UiUtil.showError(this, e);
        }
    }

    // QR-YYMMDD-###### for QRPH, CC-YYMMDD-#### for cards
    private String makeReferenceNo(String method) {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        Random random = new Random();
        if (method.equals("QRPH")) {
            return "QR-" + date + "-" + String.format("%06d", random.nextInt(1_000_000));
        }
        return "CC-" + date + "-" + String.format("%04d", random.nextInt(10_000));
    }
}
