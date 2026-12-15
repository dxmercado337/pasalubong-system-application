package bigherosix.pasalubong.ui;

import bigherosix.pasalubong.dao.OrderDAO;
import bigherosix.pasalubong.model.Order;
import bigherosix.pasalubong.model.OrderLine;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.List;

/** Shows the details and items of one order in a message box (used by customers and vendors). */
public class OrderItemsDialog {

    public static void show(Component parent, Order order) {
        List<OrderLine> lines;
        try {
            lines = new OrderDAO().findLines(order.getPreorderId());
        } catch (SQLException e) {
            UiHelper.showError(parent, "Could not load the items: " + e.getMessage());
            return;
        }

        DefaultTableModel model = UiHelper.newTableModel(new String[]{"Product", "Price", "Qty", "Subtotal"});
        for (OrderLine line : lines) {
            model.addRow(new Object[]{line.getProductName(), UiHelper.money(line.getUnitPriceAtOrder()),
                    line.getQuantity(), UiHelper.money(line.getSubtotal())});
        }
        JScrollPane itemList = new JScrollPane(new JTable(model));
        itemList.setPreferredSize(new Dimension(500, 150));

        JPanel info = new JPanel(new GridLayout(0, 1));
        info.add(new JLabel("Ordered: " + UiHelper.dateTime(order.getPreorderDateTime())));
        info.add(new JLabel("Pick-up: " + UiHelper.dateTime(order.getPickupDateTime())
                + " at " + order.getStallName()));
        info.add(new JLabel("Customer: " + order.getCustomerName() + " (" + order.getCustomerContact() + ")"));
        info.add(new JLabel("Status: " + order.getOrderStatus()));
        if (order.getPaymentMethod() != null) {
            String payment = "Payment: " + order.getPaymentMethod() + ", " + order.getPaymentStatus();
            if (order.getReferenceNo() != null) {
                payment = payment + ", ref. " + order.getReferenceNo();
            }
            info.add(new JLabel(payment));
        }
        info.add(new JLabel("Total: " + UiHelper.money(order.getOrderTotal())));

        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.add(info, BorderLayout.NORTH);
        panel.add(itemList, BorderLayout.CENTER);

        JOptionPane.showMessageDialog(parent, panel, "Order #" + order.getPreorderId(),
                JOptionPane.PLAIN_MESSAGE);
    }
}
