package bigherosix.pasalubong.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

// Database manager (Module 7-3): gives the whole application one Connection object.
// The connection is opened the first time it is needed and then reused, so it is not
// re-established for every query. The DAO classes get it through getConnection().
public class DBConnection {

    // Database created by BigHeroSixFin.sql on the local MySQL 8 server (WAMP, port 3306).
    // The server uses the computer's clock (Philippine time), which NOW() in the procedures relies on.
    private static final String URL = "jdbc:mysql://localhost:3306/pasalubong";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    private static Connection connection;

    public static Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(URL, USER, PASSWORD);
        }
        return connection;
    }

    // Called once, when the application closes
    public static void closeConnection() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
        }
        connection = null;
    }
}
