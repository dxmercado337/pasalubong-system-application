package bigherosix.pasalubong.cheatsheet;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Works out which tables a statement the app really ran touches, and which reviewer action it belongs to
final class LiveSql {

    // ERD relationship id -> the two tables it joins
    private static final String[][] REL_TABLES = {
            {"venstall", "vendor", "stall"}, {"stallprod", "stall", "product"}, {"catprod", "category", "product"},
            {"stallpre", "stall", "preorder"}, {"custpre", "customer", "preorder"},
            {"predet", "preorder", "preorderdetail"}, {"proddet", "product", "preorderdetail"},
            {"prepay", "preorder", "payment"}};

    private static final Pattern NAMES = Pattern.compile("\\b(?:from|join|into|update)\\s+`?([a-z_]+)");
    private static final Pattern INSERT = Pattern.compile("^\\s*insert\\s+into\\s+`?([a-z_]+)");
    private static final Pattern UPDATE = Pattern.compile("^\\s*update\\s+`?([a-z_]+)");
    private static final Pattern DELETE = Pattern.compile("^\\s*delete\\s+(?:[a-z_]+\\s+)?from\\s+`?([a-z_]+)");
    private static final Pattern CALL = Pattern.compile("^\\s*\\{?\\s*call\\s+([a-z_]+)");

    record Touch(Map<String, String> ops, Set<String> rels) {
    }

    private final CheatsheetData data;

    LiveSql(CheatsheetData data) {
        this.data = data;
    }

    Touch touch(String sql) {
        Map<String, String> ops = new LinkedHashMap<>();
        Set<String> rels = new LinkedHashSet<>();
        // Drop the quoted text so values like 'Cash-in-Hand' are not read as names
        String s = sql.toLowerCase(Locale.ROOT).replaceAll("'[^']*'", "''");

        Matcher call = CALL.matcher(s);
        if (call.find()) {
            String proc = call.group(1);
            for (CheatsheetData.Action a : data.actions) {
                for (CheatsheetData.Step st : a.steps()) {
                    if (st.java().startsWith(proc + " (")) {
                        st.ops().forEach((t, o) -> ops.merge(t, o, CheatsheetData::mergeOps));
                        rels.addAll(st.rels());
                    }
                }
            }
            return new Touch(ops, rels);
        }

        Set<String> plainTables = new LinkedHashSet<>();
        Matcher m = NAMES.matcher(s);
        while (m.find()) {
            String name = m.group(1);
            CheatsheetData.View v = data.views.get(name);
            if (v != null) {
                v.tables().forEach((t, o) -> ops.merge(t, o, CheatsheetData::mergeOps));
                rels.addAll(v.rels());
            } else if (data.tables.contains(name)) {
                ops.merge(name, "R", CheatsheetData::mergeOps);
                plainTables.add(name);
            }
        }
        if (s.contains("fn_order_total")) {
            ops.merge("preorderdetail", "R", CheatsheetData::mergeOps);
        }
        if (s.contains("fn_valid_pickup")) {
            ops.merge("stall", "R", CheatsheetData::mergeOps);
        }
        // The table being written gets only its own letter
        target(INSERT, s, "C", ops);
        target(UPDATE, s, "U", ops);
        target(DELETE, s, "D", ops);

        for (String[] r : REL_TABLES) {
            if (plainTables.contains(r[1]) && plainTables.contains(r[2])) {
                rels.add(r[0]);
            }
        }
        return new Touch(ops, rels);
    }

    private void target(Pattern p, String s, String letter, Map<String, String> ops) {
        Matcher m = p.matcher(s);
        if (m.find() && data.tables.contains(m.group(1))) {
            ops.put(m.group(1), letter);
        }
    }

    // The action (and step) whose Java names this DAO method; an action on the app's current screen wins
    record Match(CheatsheetData.Action action, int step) {
    }

    Match match(String caller, String screenId) {
        Match best = null;
        for (CheatsheetData.Action a : data.actions) {
            for (int i = 0; i < a.steps().size(); i++) {
                if (methods(a.steps().get(i).java()).contains(caller)) {
                    if (a.ui().equals(screenId)) {
                        return new Match(a, i);
                    }
                    if (best == null) {
                        best = new Match(a, i);
                    }
                }
            }
        }
        return best;
    }

    // "VendorDAO.isEmailTaken / isContactNoTaken" -> VendorDAO.isEmailTaken, VendorDAO.isContactNoTaken
    static List<String> methods(String java) {
        List<String> out = new ArrayList<>();
        String cls = "";
        for (String part : java.split("\\s*[/+]\\s*")) {
            part = part.replaceAll("\\s*\\(.*$", "").trim();
            int dot = part.indexOf('.');
            if (dot > 0) {
                cls = part.substring(0, dot);
                out.add(part);
            } else if (!cls.isEmpty() && !part.isEmpty()) {
                out.add(cls + "." + part);
            }
        }
        return out;
    }
}
