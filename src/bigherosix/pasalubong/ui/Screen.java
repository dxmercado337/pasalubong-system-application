package bigherosix.pasalubong.ui;

import java.awt.BorderLayout;
import java.sql.Connection;
import java.sql.SQLException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;

// Base class of every screen: a panel that reloads its data each time it is shown
public abstract class Screen extends JPanel {

    protected final MainApp app;

    protected Screen(MainApp app) {
        super(new BorderLayout(10, 10));
        this.app = app;
        // Each screen is a white card with a thin border; MainApp puts it on the mint page
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiUtil.BORDER),
                BorderFactory.createEmptyBorder(15, 20, 15, 20)));
    }

    // Reads the screen's data again; called when the screen is opened and when Back returns to it
    public abstract void refresh();

    protected Connection conn() throws SQLException {
        return app.getConnection();
    }

    // A database action started by a button
    protected interface DbAction {
        void run() throws SQLException;
    }

    // After a screen is built: if nothing was placed at the bottom (e.g. the record was not found
    // or the database refused), the Back button is placed there so the screen is never a dead end
    protected void keepBackButton(JButton backButton) {
        if (((BorderLayout) getLayout()).getLayoutComponent(BorderLayout.SOUTH) == null) {
            add(UiUtil.row(backButton), BorderLayout.SOUTH);
        }
        revalidate();
        repaint();
    }

    // Runs a database action; if the database refuses it, the reason is shown and the screen stays
    protected void run(DbAction action) {
        try {
            action.run();
        } catch (SQLException e) {
            UiUtil.showError(this, e);
        }
    }
}
