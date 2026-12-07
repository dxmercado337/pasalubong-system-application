package bigherosix.pasalubong.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class DBConnection {
    // Database created by BigHeroSixFin.sql on the local MySQL 8 server (WAMP, port 3306)
    private static final String URL = "jdbc:mysql://localhost:3306/pasalubong";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    public static Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(URL, USER, PASSWORD);
        // The MySQL server runs on UTC. The stored procedures use NOW(),
        // so this session must run on Philippine time.
        try (PreparedStatement ps = conn.prepareStatement("SET time_zone = '+08:00'")) {
            ps.execute();
        } catch (SQLException e) {
            conn.close();
            throw e;
        }
        return conn;
    }
}
