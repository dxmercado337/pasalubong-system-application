package bigherosix.pasalubong.cheatsheet;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalTime;
import java.util.List;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;

// Watches the app's database connection and reports every SQL statement it runs, with the
// values filled in, the DAO method that ran it and how long it took. The app itself is unchanged:
// MainApp hands its connection to wrap(), and the DAOs use the wrapped connection as before.
public final class SqlSpy {

    // One statement (or BEGIN / COMMIT / ROLLBACK) the app ran
    public record Entry(LocalTime time, String screenId, String caller, String sql, String filledSql,
                        long millis, int updateCount, String error) {
    }

    private static final List<Consumer<Entry>> listeners = new CopyOnWriteArrayList<>();
    // The screen the app is on, set by the cheatsheet window
    private static volatile String currentScreen = "";

    private SqlSpy() {
    }

    // Marks a connection that is already being watched, so it is never wrapped twice
    interface Watched {
    }

    public static void addListener(Consumer<Entry> listener) {
        listeners.add(listener);
    }

    static void setCurrentScreen(String screenId) {
        currentScreen = screenId == null ? "" : screenId;
    }

    public static Connection wrap(Connection conn) {
        if (conn == null || conn instanceof Watched) {
            return conn;
        }
        return (Connection) Proxy.newProxyInstance(SqlSpy.class.getClassLoader(), new Class<?>[]{Connection.class, Watched.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    Object result = call(conn, method, args);
                    if ((name.equals("prepareStatement") || name.equals("prepareCall")) && args != null
                            && args[0] instanceof String sql) {
                        Class<?> type = name.equals("prepareCall") ? CallableStatement.class : PreparedStatement.class;
                        return statement((Statement) result, type, sql);
                    }
                    if (name.equals("setAutoCommit") && Boolean.FALSE.equals(args[0])) {
                        publish("START TRANSACTION", "START TRANSACTION", 0, -1, null);
                    } else if (name.equals("commit")) {
                        publish("COMMIT", "COMMIT", 0, -1, null);
                    } else if (name.equals("rollback")) {
                        publish("ROLLBACK", "ROLLBACK", 0, -1, null);
                    }
                    return result;
                });
    }

    private static Object statement(Statement real, Class<?> type, String sql) {
        TreeMap<Integer, Object> params = new TreeMap<>();
        InvocationHandler h = (proxy, method, args) -> {
            String name = method.getName();
            if (name.startsWith("set") && args != null && args.length >= 2 && args[0] instanceof Integer index) {
                params.put(index, name.equals("setNull") ? null : args[1]);
            } else if (name.equals("clearParameters")) {
                params.clear();
            }
            if (!name.startsWith("execute")) {
                return call(real, method, args);
            }
            long start = System.nanoTime();
            try {
                Object result = call(real, method, args);
                int count = result instanceof Integer n ? n : -1;
                publish(sql, fill(sql, params), elapsed(start), count, null);
                return result;
            } catch (java.sql.SQLException e) {
                publish(sql, fill(sql, params), elapsed(start), -1, e.getMessage());
                throw e;
            }
        };
        return Proxy.newProxyInstance(SqlSpy.class.getClassLoader(), new Class<?>[]{type}, h);
    }

    // Calls the real method and passes its own exception on (not the reflection wrapper)
    private static Object call(Object target, Method method, Object[] args) throws Throwable {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    private static long elapsed(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }

    private static void publish(String sql, String filled, long millis, int count, String error) {
        Entry e = new Entry(LocalTime.now().withNano(0), currentScreen, caller(), sql, filled, millis, count, error);
        SwingUtilities.invokeLater(() -> listeners.forEach(l -> l.accept(e)));
    }

    // The DAO method the screen called, e.g. "OrderDAO.findLines". Helpers like exists() run inside
    // that method, so the outermost DAO frame on the stack is the one to name.
    private static String caller() {
        String found = null;
        String screen = null;
        for (StackTraceElement f : Thread.currentThread().getStackTrace()) {
            String cls = f.getClassName();
            if (cls.startsWith("bigherosix.pasalubong.dao.")) {
                found = simple(cls) + "." + f.getMethodName();
            } else if (screen == null && cls.startsWith("bigherosix.pasalubong.ui.")) {
                screen = simple(cls) + "." + f.getMethodName();
            }
        }
        return found != null ? found : screen != null ? screen : "(app)";
    }

    private static String simple(String cls) {
        String s = cls.substring(cls.lastIndexOf('.') + 1);
        int inner = s.indexOf('$');
        return inner >= 0 ? s.substring(0, inner) : s;
    }

    // The SQL with each ? replaced by its value, written as a SQL literal
    static String fill(String sql, TreeMap<Integer, Object> params) {
        StringBuilder sb = new StringBuilder();
        int n = 0;
        boolean quoted = false;
        for (char c : sql.toCharArray()) {
            if (c == '\'') {
                quoted = !quoted;
            }
            if (c == '?' && !quoted) {
                n++;
                sb.append(params.containsKey(n) ? literal(params.get(n)) : "?");
            } else {
                sb.append(c);
            }
        }
        return sb.toString().replaceAll("^\\{\\s*|\\s*}$", "");   // {CALL sp(...)} -> CALL sp(...)
    }

    private static String literal(Object v) {
        if (v == null) {
            return "NULL";
        }
        if (v instanceof Number || v instanceof Boolean) {
            return v instanceof BigDecimal b ? b.toPlainString() : v.toString();
        }
        String s = v.toString();
        if (s.matches("[0-9a-f]{64}")) {
            s = s.substring(0, 8) + "…";   // a SHA-256 password hash: shortened, like the reviewer
        }
        return "'" + s.replace("'", "''") + "'";
    }
}
