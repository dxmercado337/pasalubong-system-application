package bigherosix.pasalubong.cheatsheet;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Resets the demo database by running BigHeroSixFin.sql again, the same way the mysql client would:
 * the script drops the pasalubong database and creates it with the sample data.
 * JDBC runs one statement at a time, so the script is split here, following its DELIMITER lines.
 */
public final class DemoData {

    public static final Path SCRIPT = Path.of("BigHeroSixFin.sql");

    private DemoData() {
    }

    // Runs the whole script on this connection; returns how many statements ran
    public static int reset(Connection conn) throws IOException, SQLException {
        List<String> statements = split(Files.readString(SCRIPT, StandardCharsets.UTF_8));
        boolean autoCommit = conn.getAutoCommit();
        conn.setAutoCommit(true);
        int n = 0;
        try (Statement st = conn.createStatement()) {
            for (String sql : statements) {
                n++;
                try {
                    st.execute(sql);
                } catch (SQLException e) {
                    throw new SQLException("Statement " + n + " of " + statements.size() + " failed: " + e.getMessage()
                            + "\n" + preview(sql), e.getSQLState(), e.getErrorCode(), e);
                }
            }
        } finally {
            conn.setAutoCommit(autoCommit);
        }
        return n;
    }

    // Splits a mysql-client script into statements: comments are dropped, quotes are respected,
    // and "DELIMITER //" changes what ends a statement (used around procedures and triggers)
    static List<String> split(String script) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        String delimiter = ";";
        int i = 0;
        int n = script.length();
        boolean lineStart = true;
        while (i < n) {
            char c = script.charAt(i);
            // DELIMITER is a client command, only at the start of a line
            if (lineStart && cur.toString().isBlank()) {
                int j = i;
                while (j < n && (script.charAt(j) == ' ' || script.charAt(j) == '\t')) {
                    j++;
                }
                if (script.regionMatches(true, j, "DELIMITER ", 0, 10)) {
                    int end = script.indexOf('\n', j);
                    end = end < 0 ? n : end;
                    delimiter = script.substring(j + 10, end).trim();
                    cur.setLength(0);
                    i = end;
                    continue;
                }
            }
            lineStart = c == '\n';
            if (c == '-' && script.startsWith("-- ", i) || c == '-' && script.startsWith("--\n", i)
                    || c == '-' && script.startsWith("--\r", i) || c == '#') {
                int end = script.indexOf('\n', i);
                i = end < 0 ? n : end;   // keep the newline
                continue;
            }
            if (c == '/' && script.startsWith("/*", i)) {
                int end = script.indexOf("*/", i + 2);
                i = end < 0 ? n : end + 2;
                cur.append(' ');
                continue;
            }
            if (c == '\'' || c == '"' || c == '`') {
                int j = i + 1;
                while (j < n) {
                    char q = script.charAt(j);
                    if (q == '\\' && c != '`') {
                        j += 2;
                        continue;
                    }
                    if (q == c) {
                        if (j + 1 < n && script.charAt(j + 1) == c) {
                            j += 2;   // a doubled quote inside the text
                            continue;
                        }
                        break;
                    }
                    j++;
                }
                cur.append(script, i, Math.min(j + 1, n));
                i = j + 1;
                continue;
            }
            if (script.startsWith(delimiter, i)) {
                add(out, cur);
                i += delimiter.length();
                continue;
            }
            cur.append(c);
            i++;
        }
        add(out, cur);
        return out;
    }

    private static void add(List<String> out, StringBuilder cur) {
        String s = cur.toString().trim();
        if (!s.isEmpty()) {
            out.add(s);
        }
        cur.setLength(0);
    }

    private static String preview(String sql) {
        String one = sql.replaceAll("\\s+", " ");
        return one.length() > 160 ? one.substring(0, 160) + "…" : one;
    }
}
