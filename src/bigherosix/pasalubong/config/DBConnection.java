package bigherosix.pasalubong.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Database manager (Module 7-3): gives one shared Connection to the whole program.
 * The connection is opened the first time it is needed and then reused.
 */
public class DBConnection {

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

    public static void closeConnection() {
        try {
            if (connection != null) {
                connection.close();
                connection = null;
            }
        } catch (SQLException e) {
            System.out.println("Could not close the connection: " + e.getMessage());
        }
    }
}
