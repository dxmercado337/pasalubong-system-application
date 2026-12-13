package bigherosix.pasalubong.cheatsheet;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Everything the cheatsheet shows: the screens, every action with its SQL steps and example rows,
// the scenarios, the ERD hotspots and the CRUD matrix. Read from assets/reviewer/cheatsheet.json,
// which was taken from the PA-Salubong Program Reviewer page.
final class CheatsheetData {

    static final String DATA_FILE = "assets/reviewer/cheatsheet.json";
    static final String ERD_FILE = "assets/reviewer/erd.png";
    // The walkthrough scenarios with their presets; written for this app, not taken from the reviewer page
    static final String SCENARIO_FILE = "assets/reviewer/scenarios.json";
    static final String CRUD = "CRUD";

    record ScreenInfo(String id, String name, String who, String file) {
        @Override
        public String toString() {
            return id + "  " + name;
        }
    }

    // ops: table -> letters (C, R, U, D), with the tables of any view the step reads added as R
    record Step(String java, String sql, Map<String, String> ops, Set<String> rels, String note) {
    }

    // An example of the rows one action reads or changes (rows for R, after for C, before for D, both for U)
    record DataRow(String table, String op, List<List<Object>> rows, List<Object> before, List<Object> after,
                   String note) {
    }

    record Action(String id, String ui, String name, List<String> rules, String what, List<Step> steps,
                  List<DataRow> data, List<String> errors) {
        // The tables one step (or every step, when step < 0) touches
        Map<String, String> ops(int step) {
            Map<String, String> all = new LinkedHashMap<>();
            for (int i = 0; i < steps.size(); i++) {
                if (step < 0 || step == i) {
                    steps.get(i).ops().forEach((t, o) -> all.merge(t, o, CheatsheetData::mergeOps));
                }
            }
            return all;
        }

        Set<String> rels(int step) {
            Set<String> all = new LinkedHashSet<>();
            for (int i = 0; i < steps.size(); i++) {
                if (step < 0 || step == i) {
                    all.addAll(steps.get(i).rels());
                }
            }
            return all;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    // One step of a walkthrough: the action it shows, what to click in the app, and maybe its own preset
    record ScenarioStep(String action, String todo, Preset preset) {
    }

    record Scenario(String id, String name, String desc, Preset preset, List<ScenarioStep> steps) {
        @Override
        public String toString() {
            return name;
        }
    }

    record View(Map<String, String> tables, List<String> rels) {
    }

    final List<ScreenInfo> screens = new ArrayList<>();
    final List<Action> actions = new ArrayList<>();
    final List<Scenario> scenarios = new ArrayList<>();
    // Where each action can be seen in the app: action id -> the account and screen to open
    final Map<String, Preset> examples = new LinkedHashMap<>();
    final List<String> tables = new ArrayList<>();
    final Map<String, List<String>> columns = new LinkedHashMap<>();
    final Map<String, View> views = new LinkedHashMap<>();
    // ERD hotspots in the 865 x 941 picture: table names in capitals and relationship ids
    final Map<String, int[]> boxes = new LinkedHashMap<>();
    // table -> screen id -> letters
    final Map<String, Map<String, String>> matrix = new LinkedHashMap<>();
    // "table|screen|letter" -> the actions (and step numbers) that cause it
    final Map<String, List<String>> why = new LinkedHashMap<>();
    // The "NOW()" used in the examples
    final String exampleNow;

    @SuppressWarnings("unchecked")
    CheatsheetData() throws IOException {
        Map<String, Object> root = (Map<String, Object>) Json.parse(
                Files.readString(Path.of(DATA_FILE), StandardCharsets.UTF_8));
        exampleNow = str(root.get("NOW"));

        for (Object o : list(root.get("TABLES"))) {
            tables.add(str(o));
        }
        map(root.get("COLS")).forEach((t, cols) -> columns.put(t, strings(cols)));
        map(root.get("VIEW")).forEach((name, v) -> {
            Map<String, Object> m = map(v);
            Map<String, String> t = new LinkedHashMap<>();
            map(m.get("tables")).forEach((k, op) -> t.put(k, str(op)));
            views.put(name, new View(t, strings(m.get("rels"))));
        });
        map(root.get("BOX")).forEach((k, v) -> {
            List<Object> b = list(v);
            boxes.put(k, new int[]{num(b.get(0)), num(b.get(1)), num(b.get(2)), num(b.get(3))});
        });
        for (Object o : list(root.get("SCREENS"))) {
            Map<String, Object> m = map(o);
            screens.add(new ScreenInfo(str(m.get("id")), str(m.get("name")), str(m.get("who")), str(m.get("file"))));
        }
        for (Object o : list(root.get("ACTIONS"))) {
            actions.add(readAction(map(o)));
        }
        readScenarios();
        buildMatrix();
    }

    @SuppressWarnings("unchecked")
    private void readScenarios() throws IOException {
        Map<String, Object> root = (Map<String, Object>) Json.parse(
                Files.readString(Path.of(SCENARIO_FILE), StandardCharsets.UTF_8));
        for (Object o : list(root.get("scenarios"))) {
            Map<String, Object> m = map(o);
            List<ScenarioStep> steps = new ArrayList<>();
            for (Object s : list(m.get("steps"))) {
                Map<String, Object> st = map(s);
                if (action(str(st.get("action"))) == null) {
                    throw new IllegalArgumentException(SCENARIO_FILE + ": unknown action " + st.get("action"));
                }
                steps.add(new ScenarioStep(str(st.get("action")), str(st.get("do")), preset(st.get("preset"))));
            }
            scenarios.add(new Scenario(str(m.get("id")), str(m.get("name")), str(m.get("desc")),
                    preset(m.get("preset")), steps));
        }
        map(root.get("examples")).forEach((id, p) -> examples.put(id, preset(p)));
    }

    private static Preset preset(Object o) {
        if (o == null) {
            return null;
        }
        Map<String, Object> p = map(o);
        return new Preset(str(p.get("who")), str(p.get("role")), str(p.get("email")), str(p.get("password")),
                str(p.get("open")));
    }

    private Action readAction(Map<String, Object> m) {
        List<Step> steps = new ArrayList<>();
        for (Object o : list(m.get("steps"))) {
            Map<String, Object> s = map(o);
            Map<String, String> ops = new LinkedHashMap<>();
            map(s.get("ops")).forEach((t, op) -> ops.put(t, sortOps(str(op))));
            Set<String> rels = new LinkedHashSet<>(strings(s.get("rels")));
            for (String key : new String[]{"view", "extraView"}) {
                View v = views.get(str(s.get(key)));
                if (v != null) {
                    v.tables().forEach((t, op) -> ops.merge(t, op, CheatsheetData::mergeOps));
                    rels.addAll(v.rels());
                }
            }
            steps.add(new Step(str(s.get("java")), str(s.get("sql")), ops, rels, str(s.get("note"))));
        }
        List<DataRow> data = new ArrayList<>();
        for (Object o : list(m.get("data"))) {
            Map<String, Object> d = map(o);
            List<List<Object>> rows = new ArrayList<>();
            for (Object r : list(d.get("rows"))) {
                rows.add(list(r));
            }
            data.add(new DataRow(str(d.get("t")), str(d.get("op")), rows,
                    d.get("before") == null ? null : list(d.get("before")),
                    d.get("after") == null ? null : list(d.get("after")), str(d.get("note"))));
        }
        return new Action(str(m.get("id")), str(m.get("ui")), str(m.get("name")), strings(m.get("rules")),
                str(m.get("what")), steps, data, strings(m.get("errors")));
    }

    // The CRUD matrix is worked out from the actions, so it always agrees with them
    private void buildMatrix() {
        for (String t : tables) {
            Map<String, String> row = new LinkedHashMap<>();
            for (ScreenInfo s : screens) {
                row.put(s.id(), "");
            }
            matrix.put(t, row);
        }
        for (Action a : actions) {
            for (int i = 0; i < a.steps().size(); i++) {
                for (Map.Entry<String, String> e : a.steps().get(i).ops().entrySet()) {
                    Map<String, String> row = matrix.get(e.getKey());
                    if (row == null) {
                        continue;
                    }
                    row.merge(a.ui(), e.getValue(), CheatsheetData::mergeOps);
                    for (char c : e.getValue().toCharArray()) {
                        why.computeIfAbsent(e.getKey() + "|" + a.ui() + "|" + c, k -> new ArrayList<>())
                                .add(a.id() + "#" + i);
                    }
                }
            }
        }
    }

    ScreenInfo screen(String id) {
        for (ScreenInfo s : screens) {
            if (s.id().equals(id)) {
                return s;
            }
        }
        return null;
    }

    Action action(String id) {
        for (Action a : actions) {
            if (a.id().equals(id)) {
                return a;
            }
        }
        return null;
    }

    List<Action> actionsOf(String screenId) {
        List<Action> list = new ArrayList<>();
        for (Action a : actions) {
            if (a.ui().equals(screenId)) {
                list.add(a);
            }
        }
        return list;
    }

    // The screen whose file list names this Swing class, e.g. CartScreen -> UI-04
    String screenIdOf(String className) {
        for (ScreenInfo s : screens) {
            for (String f : s.file().split(",\\s*")) {
                if (f.equals(className + ".java")) {
                    return s.id();
                }
            }
        }
        return null;
    }

    // The tables a stored procedure touches, from the "sp_name (...)" steps of the actions
    Map<String, String> procedureOps(String procedure) {
        Map<String, String> ops = new LinkedHashMap<>();
        for (Action a : actions) {
            for (Step s : a.steps()) {
                if (s.java().startsWith(procedure + " (")) {
                    s.ops().forEach((t, o) -> ops.merge(t, o, CheatsheetData::mergeOps));
                }
            }
        }
        return ops;
    }

    static String mergeOps(String a, String b) {
        return sortOps(a + b);
    }

    // Letters in C, R, U, D order, each once
    static String sortOps(String ops) {
        StringBuilder sb = new StringBuilder();
        for (char c : CRUD.toCharArray()) {
            if (ops.indexOf(c) >= 0) {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    // ---------- JSON helpers ----------

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object o) {
        return o == null ? Map.of() : (Map<String, Object>) o;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> list(Object o) {
        return o == null ? List.of() : (List<Object>) o;
    }

    private static List<String> strings(Object o) {
        List<String> out = new ArrayList<>();
        for (Object x : list(o)) {
            out.add(str(x));
        }
        return out;
    }

    private static String str(Object o) {
        return o == null ? null : o.toString();
    }

    private static int num(Object o) {
        return ((Double) o).intValue();
    }
}
