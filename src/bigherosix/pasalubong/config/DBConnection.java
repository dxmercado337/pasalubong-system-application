package bigherosix.pasalubong.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {
    // Database created by BigHeroSixFin.sql on the local MySQL 8 server (WAMP, port 3306).
    // The server uses the computer's clock (Philippine time), which NOW() in the procedures relies on.
    private static final String URL = "jdbc:mysql://localhost:3306/pasalubong";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
