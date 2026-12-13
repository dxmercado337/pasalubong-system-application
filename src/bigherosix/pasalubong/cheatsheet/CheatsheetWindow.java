package bigherosix.pasalubong.cheatsheet;

import bigherosix.pasalubong.ui.UiUtil;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JEditorPane;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JToggleButton;
import javax.swing.JTree;
import javax.swing.ListSelectionModel;
import javax.swing.event.HyperlinkEvent;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreeNode;
import javax.swing.tree.TreePath;

/**
 * The cheatsheet: a second window beside the app that explains what each screen does to the database.
 * It follows the app: when a screen opens, its actions are listed, and every SQL statement the app
 * really runs is logged with its values and the tables it touches, outlined on the ERD.
 * Recreated from the PA-Salubong Program Reviewer page.
 */
public final class CheatsheetWindow {

    private static CheatsheetWindow instance;

    // Sample accounts from BigHeroSixFin.sql: every password is the first name in lowercase + 123
    private static final String[][] ACCOUNTS = {
            {"Rafael Domingo", "customer", "rafdomingo21@gmail.com", "rafael123", "has online order 50084 to pay"},
            {"Carla Villanueva", "customer", "cvillanueva.trips@gmail.com", "carla123", ""},
            {"Ramon Garcia", "vendor", "ramongarciacoffee@gmail.com", "ramon123", "Highland Brew Coffee Shop"},
            {"Caroline Santos", "vendor", "santoscarolineg@gmail.com", "caroline123", "has cash order 50070"},
            {"Paolo Dizon", "vendor", "paolodizon.peanuts@gmail.com", "paolo123", "Ongoing Verification"},
            {"Lea Mangaoang", "vendor", "leamangaoang88@gmail.com", "lea123", "Rejected"}};

    private static final String MONO = "Consolas, monospace";
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final Color SEL = new Color(0xDDF0EC);

    private final JFrame frame = new JFrame("PA-Salubong Cheatsheet");
    private final CheatsheetData data;
    private final LiveSql live;

    // What is shown: an action (and maybe one of its steps), a whole screen, or a live statement
    private String appScreen = "UI-01";
    private CheatsheetData.Action action;
    private int step = -1;
    private String shownScreen = "UI-01";
    private SqlSpy.Entry shownEntry;
    private boolean updatingTree;

    private final JToggleButton follow = new JToggleButton("Following the app", true);
    private final JLabel appOn = new JLabel();
    private final JEditorPane page = html();
    private final JEditorPane entryView = html();
    private final JLabel erdCaption = new JLabel(" ");
    private ErdPanel erd;
    private final JLabel matrixCaption = new JLabel(" ");
    private JTable matrix;
    private JTree screenTree;
    // The scenario being walked through, and which of its steps the app has done
    private CheatsheetData.Scenario scenario;
    private boolean[] done = new boolean[0];
    private final JEditorPane scenarioPage = html();
    private final JLabel scenarioTitle = new JLabel("Pick a scenario on the left");
    private final JButton setupButton = new JButton("Set up in the app");
    private static final int SCENARIO_TAB = 1;
    private static final int LIVE_TAB = 2;
    // Logs the app in and opens a screen for a preset; registered by MainApp
    private static Preset.Runner presetRunner;

    // Puts the demo database back to BigHeroSixFin.sql; registered by MainApp
    public interface ResetRunner {
        void reset() throws Exception;
    }

    private static ResetRunner resetRunner;
    private final JTabbedPane center = new JTabbedPane();
    private final List<SqlSpy.Entry> log = new ArrayList<>();
    private final LogModel logModel = new LogModel();
    private final JTable logTable = new JTable(logModel);

    private CheatsheetWindow(CheatsheetData data) {
        this.data = data;
        this.live = new LiveSql(data);
    }

    // ---------- Called by MainApp ----------

    // Opens the cheatsheet next to the app window; if the data file is missing, the app runs without it
    public static void open(Window app) {
        if (instance == null) {
            try {
                instance = new CheatsheetWindow(new CheatsheetData());
            } catch (Exception e) {
                System.err.println("Cheatsheet not opened: " + e.getMessage());
                return;
            }
            instance.build();
            SqlSpy.addListener(instance::onSql);
            instance.place(app);
        }
        instance.frame.setVisible(true);
        instance.frame.toFront();
    }

    public static void setPresetRunner(Preset.Runner runner) {
        presetRunner = runner;
    }

    public static void setResetRunner(ResetRunner runner) {
        resetRunner = runner;
    }

    // The app opened a screen (any ui.Screen subclass)
    public static void screenShown(Object screen) {
        if (instance == null) {
            return;
        }
        String id = instance.data.screenIdOf(screen.getClass().getSimpleName());
        if (id != null) {
            instance.onScreen(id);
        }
    }

    // ---------- Window ----------

    private void build() {
        frame.setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);   // F1 in the app shows it again
        frame.setIconImages(UiUtil.windowIcons());

        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(UiUtil.FOREST);
        header.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        JLabel title = new JLabel("PA-Salubong Program Reviewer");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        title.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Every action, SQL statement and table is taken from the app's code and BigHeroSixFin.sql");
        sub.setForeground(new Color(0xB9DCD5));
        JPanel titles = new JPanel(new BorderLayout());
        titles.setOpaque(false);
        titles.add(title, BorderLayout.NORTH);
        titles.add(sub, BorderLayout.SOUTH);
        header.add(titles, BorderLayout.WEST);
        appOn.setForeground(Color.WHITE);
        follow.setToolTipText("When on, the cheatsheet jumps to whatever the app is doing");
        follow.addActionListener(e -> {
            follow.setText(follow.isSelected() ? "Following the app" : "Follow the app");
            if (follow.isSelected()) {
                showScreen(appScreen);
            }
        });
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        right.add(appOn);
        right.add(follow);
        JButton reset = UiUtil.secondaryButton("Reset demo data");
        reset.setToolTipText("Run BigHeroSixFin.sql again: every order, payment and account goes back to the sample data");
        reset.addActionListener(e -> resetDemoData());
        right.add(reset);
        header.add(right, BorderLayout.EAST);

        JTabbedPane left = new JTabbedPane();
        screenTree = screenTree();
        left.addTab("By screen", new JScrollPane(screenTree));
        left.addTab("Scenarios", scenarioList());
        left.addTab("Accounts", new JScrollPane(accountsPage()));
        left.setPreferredSize(new Dimension(250, 400));
        left.setMinimumSize(new Dimension(220, 100));

        page.addHyperlinkListener(e -> {
            if (e.getEventType() == HyperlinkEvent.EventType.ACTIVATED) {
                onLink(e.getDescription());
            }
        });
        center.addTab("Action", new JScrollPane(page));
        center.addTab("Scenario", scenarioTab());
        center.addTab("Live SQL", liveTab());

        JSplitPane side = new JSplitPane(JSplitPane.VERTICAL_SPLIT, erdCard(), matrixCard());
        side.setResizeWeight(0.62);
        side.setBorder(null);
        JSplitPane mid = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, center, side);
        mid.setResizeWeight(0.6);
        mid.setBorder(null);
        JSplitPane all = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, mid);
        all.setResizeWeight(0);
        all.setBorder(null);

        JPanel content = new JPanel(new BorderLayout());
        content.add(header, BorderLayout.NORTH);
        content.add(all, BorderLayout.CENTER);
        frame.setContentPane(content);
        showScreen(appScreen);
    }

    // On a second monitor the cheatsheet fills it; on one monitor it takes the space beside the app
    private void place(Window app) {
        GraphicsDevice[] screens = GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices();
        GraphicsConfiguration appScreenConf = app.getGraphicsConfiguration();
        for (GraphicsDevice d : screens) {
            if (d.getDefaultConfiguration() != null && !d.equals(appScreenConf.getDevice())) {
                Rectangle b = usable(d.getDefaultConfiguration());
                frame.setBounds(b);
                frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
                return;
            }
        }
        Rectangle b = usable(appScreenConf);
        int rest = b.width - app.getWidth();
        if (rest >= 700) {
            app.setLocation(b.x, b.y + Math.max(0, (b.height - app.getHeight()) / 2));
            frame.setBounds(b.x + app.getWidth(), b.y, rest, b.height);
        } else {
            // Not enough room side by side: the cheatsheet opens behind the app, a click away
            frame.setSize(Math.min(1280, b.width), Math.min(820, b.height));
            frame.setLocationRelativeTo(null);
        }
    }

    private static Rectangle usable(GraphicsConfiguration gc) {
        Rectangle b = gc.getBounds();
        Insets in = Toolkit.getDefaultToolkit().getScreenInsets(gc);
        return new Rectangle(b.x + in.left, b.y + in.top, b.width - in.left - in.right, b.height - in.top - in.bottom);
    }

    // ---------- Left: screens, scenarios, accounts ----------

    private JTree screenTree() {
        DefaultMutableTreeNode root = new DefaultMutableTreeNode("Screens");
        for (String who : new String[]{"Everyone", "Customer", "Vendor"}) {
            DefaultMutableTreeNode group = new DefaultMutableTreeNode(who);
            for (CheatsheetData.ScreenInfo s : data.screens) {
                if (s.who().equals(who)) {
                    DefaultMutableTreeNode sn = new DefaultMutableTreeNode(s);
                    for (CheatsheetData.Action a : data.actionsOf(s.id())) {
                        sn.add(new DefaultMutableTreeNode(a));
                    }
                    group.add(sn);
                }
            }
            root.add(group);
        }
        JTree tree = tree(root);
        for (int i = 0; i < tree.getRowCount(); i++) {
            if (tree.getPathForRow(i).getPathCount() == 2) {
                tree.expandRow(i);
            }
        }
        tree.addTreeSelectionListener(e -> {
            if (updatingTree || tree.getSelectionPath() == null) {
                return;
            }
            Object o = ((DefaultMutableTreeNode) tree.getSelectionPath().getLastPathComponent()).getUserObject();
            if (o instanceof CheatsheetData.ScreenInfo s) {
                stopFollowing();
                showScreen(s.id());
            } else if (o instanceof CheatsheetData.Action a) {
                stopFollowing();
                showAction(a, -1);
            }
        });
        return tree;
    }

    // ---------- Scenarios: one card per scenario, with a Start button that sets up the app ----------

    private JComponent scenarioList() {
        JPanel list = new JPanel();
        list.setLayout(new javax.swing.BoxLayout(list, javax.swing.BoxLayout.Y_AXIS));
        list.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        JLabel intro = new JLabel("<html><body style='width:165px'>Start sets up the app for the scenario: it logs in"
                + " as the right sample account and opens the first screen.</body></html>");
        intro.setForeground(UiUtil.MUTED);
        intro.setAlignmentX(Component.LEFT_ALIGNMENT);
        list.add(intro);
        list.add(javax.swing.Box.createVerticalStrut(6));
        for (CheatsheetData.Scenario sc : data.scenarios) {
            JPanel card = new JPanel(new BorderLayout(0, 4));
            card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiUtil.BORDER),
                    BorderFactory.createEmptyBorder(7, 9, 7, 9)));
            JLabel name = new JLabel("<html><body style='width:165px'><b>" + esc(sc.name()) + "</b><br>"
                    + "<font color='#5E7D77'>as " + esc(sc.preset() == null ? "-" : sc.preset().who())
                    + " · " + sc.steps().size() + " steps</font></body></html>");
            card.add(name, BorderLayout.CENTER);
            JButton start = new JButton("Start");
            start.setToolTipText(sc.preset() == null ? null : sc.preset().describe());
            start.addActionListener(e -> startScenario(sc, true));
            JButton steps = UiUtil.secondaryButton("Steps");
            steps.setToolTipText("Show the steps without changing the app");
            steps.addActionListener(e -> startScenario(sc, false));
            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            buttons.add(start);
            buttons.add(javax.swing.Box.createHorizontalStrut(6));
            buttons.add(steps);
            card.add(buttons, BorderLayout.SOUTH);
            card.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
            list.add(card);
            list.add(javax.swing.Box.createVerticalStrut(6));
        }
        JScrollPane scroll = new JScrollPane(list);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        return scroll;
    }

    private JComponent scenarioTab() {
        scenarioTitle.setFont(scenarioTitle.getFont().deriveFont(Font.BOLD, 15f));
        setupButton.setEnabled(false);
        setupButton.addActionListener(e -> {
            if (scenario != null) {
                done = new boolean[scenario.steps().size()];
                renderScenario();
                runPreset(scenario.preset());
            }
        });
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        bar.add(scenarioTitle, BorderLayout.CENTER);
        bar.add(setupButton, BorderLayout.EAST);
        scenarioPage.addHyperlinkListener(e -> {
            if (e.getEventType() != HyperlinkEvent.EventType.ACTIVATED || scenario == null) {
                return;
            }
            String href = e.getDescription();
            if (href.startsWith("setup:")) {
                int i = Integer.parseInt(href.substring(6));
                for (int k = 0; k < done.length; k++) {
                    done[k] = k < i;   // the steps before this one count as done
                }
                renderScenario();
                runPreset(scenario.steps().get(i).preset());
            } else if (href.startsWith("action:")) {
                onLink(href);
            }
        });
        scenarioPage.setText(doc("<p style='color:#5E7D77'>Pick a scenario on the left. <b>Start</b> logs the app in"
                + " as the right account and opens the first screen; then follow the steps here. Each step is ticked"
                + " off when the app runs its SQL.</p>"));
        JPanel tab = new JPanel(new BorderLayout());
        tab.add(bar, BorderLayout.NORTH);
        tab.add(new JScrollPane(scenarioPage), BorderLayout.CENTER);
        return tab;
    }

    private JTree tree(DefaultMutableTreeNode root) {
        JTree tree = new JTree(new DefaultTreeModel(root));
        tree.setRootVisible(false);
        tree.setShowsRootHandles(true);
        tree.setRowHeight(24);
        tree.getSelectionModel().setSelectionMode(javax.swing.tree.TreeSelectionModel.SINGLE_TREE_SELECTION);
        tree.setCellRenderer(new DefaultTreeCellRenderer() {
            @Override
            public Component getTreeCellRendererComponent(JTree t, Object value, boolean sel, boolean expanded,
                                                          boolean leaf, int row, boolean focus) {
                super.getTreeCellRendererComponent(t, value, sel, expanded, leaf, row, focus);
                setIcon(null);
                Object o = ((DefaultMutableTreeNode) value).getUserObject();
                setFont(t.getFont().deriveFont(Font.PLAIN));
                if (o instanceof CheatsheetData.ScreenInfo s) {
                    boolean here = s.id().equals(appScreen);
                    setText(s.id() + "  " + s.name() + (here ? "  • app" : ""));
                    setFont(t.getFont().deriveFont(here ? Font.BOLD : Font.PLAIN));
                } else if (o instanceof String) {
                    setFont(t.getFont().deriveFont(Font.BOLD));
                }
                return this;
            }
        });
        return tree;
    }

    private JEditorPane accountsPage() {
        StringBuilder sb = new StringBuilder("<p><b>Sample log-ins</b><br><span style='color:#5E7D77'>"
                + "Every password is the first name in lowercase + 123.</span></p>");
        for (String[] a : ACCOUNTS) {
            sb.append("<p><b>").append(esc(a[0])).append("</b> <span style='color:#5E7D77'>").append(a[1])
                    .append(a[4].isEmpty() ? "" : " · " + esc(a[4])).append("</span><br>")
                    .append("<span style='font-family:").append(MONO).append(";font-size:10px'>")
                    .append(esc(a[2])).append("<br>").append(esc(a[3])).append("</span></p>");
        }
        JEditorPane p = html();
        p.setText(doc(sb.toString()));
        return p;
    }

    // ---------- Right: ERD and CRUD matrix ----------

    private JComponent erdCard() {
        erd = new ErdPanel(data.boxes);
        JPanel card = card("ERD");
        erdCaption.setForeground(UiUtil.MUTED);
        JPanel top = (JPanel) card.getComponent(0);
        top.add(erdCaption, BorderLayout.CENTER);
        card.add(erd, BorderLayout.CENTER);
        JLabel legend = new JLabel("<html>" + chip('C', "Create") + " " + chip('R', "Read") + " " + chip('U', "Update")
                + " " + chip('D', "Delete") + " <span style='background-color:#C2DCD7'>&nbsp;joined relationship&nbsp;</span></html>");
        card.add(legend, BorderLayout.SOUTH);
        return card;
    }

    private JComponent matrixCard() {
        matrix = new JTable(new MatrixModel()) {
            // Fill the card when it is wide enough; when it is not, keep every column wide enough for
            // "CRUD" and scroll sideways, so a cell's last letter (often the D) is never cut off
            @Override
            public boolean getScrollableTracksViewportWidth() {
                return getParent() == null || getParent().getWidth() >= getColumnModel().getTotalColumnWidth()
                        || getParent().getWidth() >= minimumTableWidth();
            }

            private int minimumTableWidth() {
                int total = 0;
                for (int c = 0; c < getColumnCount(); c++) {
                    total += getColumnModel().getColumn(c).getMinWidth();
                }
                return total;
            }
        };
        matrix.setRowHeight(22);
        matrix.setCellSelectionEnabled(true);
        matrix.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        matrix.getTableHeader().setReorderingAllowed(false);
        matrix.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        matrix.getColumnModel().getColumn(0).setPreferredWidth(110);
        matrix.getColumnModel().getColumn(0).setMinWidth(96);
        // The widest cell is "CRUD"; measure it in the bold cell font so all four letters always show
        int crud = matrix.getFontMetrics(matrix.getFont().deriveFont(Font.BOLD)).stringWidth("CRUD") + 6;
        for (int c = 1; c < matrix.getColumnCount(); c++) {
            matrix.getColumnModel().getColumn(c).setMinWidth(crud);
            matrix.getColumnModel().getColumn(c).setPreferredWidth(crud);
        }
        matrix.setDefaultRenderer(Object.class, new MatrixRenderer());
        // Narrow headers: the app's table header padding is too wide for 14 screen columns
        DefaultTableCellRenderer head = new DefaultTableCellRenderer();
        head.setHorizontalAlignment(JLabel.CENTER);
        head.setBackground(UiUtil.MINT);
        head.setFont(head.getFont().deriveFont(Font.BOLD, 11f));
        head.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiUtil.BORDER));
        matrix.getTableHeader().setDefaultRenderer(head);
        matrix.getTableHeader().setPreferredSize(new Dimension(10, 24));
        matrix.getTableHeader().setToolTipText("Click a screen number to open that screen");
        matrix.getTableHeader().setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        // Clicking a screen number (01 to 14) opens that screen's page, like picking it in By screen
        matrix.getTableHeader().addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int c = matrix.getTableHeader().columnAtPoint(e.getPoint());
                if (c > 0) {
                    CheatsheetData.ScreenInfo s = data.screens.get(c - 1);
                    stopFollowing();
                    showScreen(s.id());
                    selectInTree(s);
                    center.setSelectedIndex(0);
                }
            }
        });
        matrix.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int r = matrix.rowAtPoint(e.getPoint());
                int c = matrix.columnAtPoint(e.getPoint());
                if (r >= 0 && c > 0) {
                    explainCell(data.tables.get(r), data.screens.get(c - 1).id());
                }
            }
        });
        JPanel card = card("CRUD matrix");
        int cells = 0;
        for (Map<String, String> row : data.matrix.values()) {
            for (String v : row.values()) {
                cells += v.isEmpty() ? 0 : 1;
            }
        }
        JLabel count = new JLabel(cells + " cells filled · click a cell to see why and open an example in the app");
        count.setForeground(UiUtil.MUTED);
        ((JPanel) card.getComponent(0)).add(count, BorderLayout.CENTER);
        card.add(new JScrollPane(matrix), BorderLayout.CENTER);
        matrixCaption.setForeground(UiUtil.FOREST);
        matrixCaption.setMinimumSize(new Dimension(10, 10));
        card.add(matrixCaption, BorderLayout.SOUTH);
        return card;
    }

    private JPanel card(String title) {
        JPanel card = new JPanel(new BorderLayout(6, 6));
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8),
                BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UiUtil.BORDER),
                        BorderFactory.createEmptyBorder(8, 10, 8, 10))));
        JPanel top = new JPanel(new BorderLayout(8, 0));
        JLabel t = new JLabel(title);
        t.setFont(t.getFont().deriveFont(Font.BOLD, 15f));
        top.add(t, BorderLayout.WEST);
        card.add(top, BorderLayout.NORTH);
        return card;
    }

    private final class MatrixModel extends AbstractTableModel {
        @Override
        public int getRowCount() {
            return data.tables.size();
        }

        @Override
        public int getColumnCount() {
            return data.screens.size() + 1;
        }

        @Override
        public String getColumnName(int c) {
            return c == 0 ? "Table" : data.screens.get(c - 1).id().substring(3);
        }

        @Override
        public Object getValueAt(int r, int c) {
            String t = data.tables.get(r);
            return c == 0 ? t : data.matrix.get(t).get(data.screens.get(c - 1).id());
        }
    }

    private final class MatrixRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object value, boolean sel, boolean focus, int r, int c) {
            super.getTableCellRendererComponent(t, value, false, false, r, c);
            String table = data.tables.get(r);
            String screen = c == 0 ? null : data.screens.get(c - 1).id();
            setHorizontalAlignment(c == 0 ? LEFT : CENTER);
            setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
            setBackground(screen != null && screen.equals(shownScreen) ? SEL : (r % 2 == 1 ? UiUtil.ROW_ALT : Color.WHITE));
            if (c == 0) {
                setFont(t.getFont().deriveFont(Font.BOLD));
                setText(table);
                return this;
            }
            setFont(t.getFont());
            String letters = value == null ? "" : value.toString();
            StringBuilder sb = new StringBuilder("<html>");
            Map<String, String> hit = shownOps();
            String used = screen.equals(shownScreen) && hit.containsKey(table) ? hit.get(table) : "";
            for (char ch : letters.toCharArray()) {
                boolean on = used.indexOf(ch) >= 0;
                sb.append("<font color='").append(hex(ErdPanel.colorOf(ch))).append("'>")
                        .append(on ? "<b><u>" + ch + "</u></b>" : String.valueOf(ch)).append("</font>");
            }
            setText(sb.append("</html>").toString());
            if (!used.isEmpty()) {
                setBorder(BorderFactory.createLineBorder(UiUtil.TEAL, 2));
            }
            return this;
        }
    }

    // The caption wraps at the card's width; a long one would otherwise push the other panels aside
    private String captionHtml(String body) {
        int width = Math.max(200, matrix.getParent().getParent().getWidth() - 50);
        return "<html><body style='width:" + width + "px'>" + body + "</body></html>";
    }

    private void explainCell(String table, String screen) {
        String letters = data.matrix.get(table).get(screen);
        if (letters.isEmpty()) {
            matrixCaption.setText(captionHtml(table + " is not used on " + screen + "."));
            return;
        }
        StringBuilder sb = new StringBuilder("<b>" + table + " on " + screen + "</b>: ");
        // The example shown in the app is for the letter that matters most: Delete, Update, Create, then Read
        CheatsheetData.Action example = null;
        for (char c : "DUCR".toCharArray()) {
            List<String> refs = data.why.getOrDefault(table + "|" + screen + "|" + c, List.of());
            if (example == null && letters.indexOf(c) >= 0 && !refs.isEmpty()) {
                example = data.action(refs.get(0).split("#")[0]);
            }
        }
        for (char c : letters.toCharArray()) {
            sb.append(chip(c, "")).append(" ");
            List<String> names = new ArrayList<>();
            for (String ref : data.why.getOrDefault(table + "|" + screen + "|" + c, List.of())) {
                String[] p = ref.split("#");
                CheatsheetData.Action a = data.action(p[0]);
                String n = a.name() + " (step " + (Integer.parseInt(p[1]) + 1) + ")";
                if (!names.contains(n)) {
                    names.add(n);
                }
            }
            sb.append(esc(String.join(", ", names))).append("  ");
        }
        Preset preset = example == null ? null : data.examples.get(example.id());
        if (preset != null) {
            sb.append("<br>Example in the app: <b>").append(esc(example.name())).append("</b>, ")
                    .append(esc(preset.describe()));
        }
        matrixCaption.setText(captionHtml(sb.toString()));
        if (example != null) {
            stopFollowing();
            showAction(example, -1);
            // Follow stays off, so the cheatsheet keeps explaining this action while the app opens it
            runPreset(preset, false);
        }
    }

    // ---------- Live SQL tab ----------

    private JComponent liveTab() {
        logTable.setRowHeight(22);
        logTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        logTable.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        int[] widths = {64, 48, 210, 110, 600};
        for (int i = 0; i < widths.length; i++) {
            logTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        logTable.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, f, r, c);
                if (!sel) {
                    setText("<html>" + opsHtml(live.touch(log.get(log.size() - 1 - r).sql()).ops()) + "</html>");
                }
                return this;
            }
        });
        logTable.getSelectionModel().addListSelectionListener(e -> {
            int r = logTable.getSelectedRow();
            if (!e.getValueIsAdjusting() && r >= 0) {
                showEntry(log.get(log.size() - 1 - r), false);
            }
        });
        JButton clear = UiUtil.secondaryButton("Clear");
        clear.addActionListener(e -> {
            log.clear();
            logModel.fireTableDataChanged();
            entryView.setText(doc(""));
            center.setTitleAt(LIVE_TAB, "Live SQL");
        });
        JLabel hint = new JLabel("Every statement the app runs, newest first. Click one to see it filled in and on the ERD.");
        hint.setForeground(UiUtil.MUTED);
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        bar.add(hint, BorderLayout.CENTER);
        bar.add(clear, BorderLayout.EAST);
        JPanel top = new JPanel(new BorderLayout());
        top.add(bar, BorderLayout.NORTH);
        top.add(new JScrollPane(logTable), BorderLayout.CENTER);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, top, new JScrollPane(entryView));
        split.setResizeWeight(0.55);
        split.setBorder(null);
        entryView.setText(doc("<p style='color:#5E7D77'>Use the app: each statement it runs appears above.</p>"));
        return split;
    }

    private final class LogModel extends AbstractTableModel {
        private final String[] cols = {"Time", "Screen", "Java", "Tables", "SQL"};

        @Override
        public int getRowCount() {
            return log.size();
        }

        @Override
        public int getColumnCount() {
            return cols.length;
        }

        @Override
        public String getColumnName(int c) {
            return cols[c];
        }

        @Override
        public Object getValueAt(int r, int c) {
            SqlSpy.Entry e = log.get(log.size() - 1 - r);   // newest first
            return switch (c) {
                case 0 -> e.time().format(CLOCK);
                case 1 -> e.screenId();
                case 2 -> e.caller();
                case 3 -> "";
                default -> (e.error() != null ? "✖ " : "") + e.filledSql().replaceAll("\\s+", " ");
            };
        }
    }

    // ---------- Events ----------

    private void onScreen(String id) {
        appScreen = id;
        SqlSpy.setCurrentScreen(id);
        CheatsheetData.ScreenInfo s = data.screen(id);
        appOn.setText("App is on: " + id + "  " + (s == null ? "" : s.name()));
        // The "◀ app" mark moved: let the tree measure those rows again
        DefaultTreeModel model = (DefaultTreeModel) screenTree.getModel();
        var en = ((DefaultMutableTreeNode) model.getRoot()).depthFirstEnumeration();
        while (en.hasMoreElements()) {
            TreeNode n = en.nextElement();
            if (((DefaultMutableTreeNode) n).getUserObject() instanceof CheatsheetData.ScreenInfo) {
                model.nodeChanged(n);
            }
        }
        if (follow.isSelected()) {
            showScreen(id);
        }
    }

    private void onSql(SqlSpy.Entry e) {
        log.add(e);
        if (log.size() > 500) {
            log.remove(0);
        }
        int selected = logTable.getSelectedRow();
        logModel.fireTableDataChanged();
        if (selected >= 0 && selected + 1 < log.size()) {
            logTable.getSelectionModel().setSelectionInterval(selected + 1, selected + 1);   // keep the same entry
        }
        center.setTitleAt(LIVE_TAB, "Live SQL (" + log.size() + ")");
        LiveSql.Match m = live.match(e.caller(), e.screenId());
        if (m != null && e.error() == null) {
            tickScenario(m.action());
        }
        if (!follow.isSelected()) {
            return;
        }
        if (m != null) {
            action = m.action();
            step = m.step();
            shownScreen = m.action().ui();
            renderAction(e);
            selectInTree(m.action());
        }
        showEntry(e, true);
    }

    private void onLink(String href) {
        if (href.startsWith("step:") && action != null) {
            int i = Integer.parseInt(href.substring(5));
            stopFollowing();
            showAction(action, i == step ? -1 : i);
        } else if (href.startsWith("action:")) {
            CheatsheetData.Action a = data.action(href.substring(7));
            if (a != null) {
                stopFollowing();
                showAction(a, -1);
                selectInTree(a);
            }
        }
    }

    private void stopFollowing() {
        if (follow.isSelected() && !updatingTree) {
            follow.setSelected(false);
            follow.setText("Follow the app");
        }
    }

    // Selects an action or a screen in the By screen tree without reacting to it
    private void selectInTree(Object item) {
        DefaultMutableTreeNode root = (DefaultMutableTreeNode) screenTree.getModel().getRoot();
        var en = root.depthFirstEnumeration();
        while (en.hasMoreElements()) {
            TreeNode n = en.nextElement();
            if (((DefaultMutableTreeNode) n).getUserObject() == item) {
                TreePath path = new TreePath(((DefaultMutableTreeNode) n).getPath());
                updatingTree = true;
                screenTree.setSelectionPath(path);
                screenTree.scrollPathToVisible(path);
                updatingTree = false;
                return;
            }
        }
    }

    // ---------- What the middle and right show ----------

    private Map<String, String> shownOps() {
        if (shownEntry != null) {
            return live.touch(shownEntry.sql()).ops();
        }
        if (action != null) {
            return action.ops(step);
        }
        return Map.of();
    }

    private void showScreen(String id) {
        action = null;
        step = -1;
        shownEntry = null;
        shownScreen = id;
        CheatsheetData.ScreenInfo s = data.screen(id);
        if (s == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(crumb(s)).append("<h2>").append(esc(s.name())).append("</h2>")
                .append("<p style='font-family:").append(MONO).append(";color:#5E7D77;font-size:10px'>")
                .append(esc(s.file())).append("</p>");
        Map<String, String> ops = new java.util.LinkedHashMap<>();
        for (String t : data.tables) {
            String v = data.matrix.get(t).get(id);
            if (!v.isEmpty()) {
                ops.put(t, v);
            }
        }
        sb.append("<p><b>Tables used on this screen:</b> ").append(opsHtml(ops)).append("</p>");
        sb.append("<h3>What you can do here</h3>");
        for (CheatsheetData.Action a : data.actionsOf(id)) {
            sb.append(box("<a href='action:" + a.id() + "'><b>" + esc(a.name()) + "</b></a>"
                    + rules(a) + "<br>" + esc(a.what()) + "<br>" + opsHtml(a.ops(-1))));
        }
        sb.append("<p style='color:#5E7D77'>Click an action, or use the app: when it runs SQL, the matching action opens here.</p>");
        setPage(sb.toString());
        erd.highlight(ops, Set.of());
        erdCaption.setText(id + " " + s.name() + ": every table it uses");
        matrix.repaint();
    }

    private void startScenario(CheatsheetData.Scenario sc, boolean setUp) {
        scenario = sc;
        done = new boolean[sc.steps().size()];
        scenarioTitle.setText(sc.name());
        setupButton.setEnabled(sc.preset() != null);
        setupButton.setText(sc.preset() == null ? "Set up in the app" : "Set up: " + sc.preset().describe());
        renderScenario();
        scenarioPage.setCaretPosition(0);
        center.setSelectedIndex(SCENARIO_TAB);
        // The ERD shows every table the scenario touches
        Map<String, String> ops = new java.util.LinkedHashMap<>();
        Set<String> rels = new java.util.LinkedHashSet<>();
        for (CheatsheetData.ScenarioStep st : sc.steps()) {
            data.action(st.action()).ops(-1).forEach((t, o) -> ops.merge(t, o, CheatsheetData::mergeOps));
            rels.addAll(data.action(st.action()).rels(-1));
        }
        action = null;
        shownEntry = null;
        erd.highlight(ops, rels);
        erdCaption.setText(sc.name() + ": every table it touches");
        matrix.repaint();
        if (setUp && sc.preset() != null) {
            runPreset(sc.preset());
        }
    }

    // Re-runs BigHeroSixFin.sql after asking, so the scenarios that change data can be shown again
    private void resetDemoData() {
        if (resetRunner == null) {
            javax.swing.JOptionPane.showMessageDialog(frame, "The app is not connected to the cheatsheet.");
            return;
        }
        int answer = javax.swing.JOptionPane.showConfirmDialog(frame,
                "Reset the demo data?\n\nThis runs " + DemoData.SCRIPT + " again: the pasalubong database is dropped\n"
                        + "and created with the sample data. Every order, payment and account\n"
                        + "changed during the demo goes back to how it was. This cannot be undone.\n\n"
                        + "The app goes back to the log-in screen.",
                "Reset demo data", javax.swing.JOptionPane.YES_NO_OPTION, javax.swing.JOptionPane.WARNING_MESSAGE);
        if (answer != javax.swing.JOptionPane.YES_OPTION) {
            return;
        }
        frame.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.WAIT_CURSOR));
        try {
            resetRunner.reset();
            if (scenario != null) {
                done = new boolean[scenario.steps().size()];
                renderScenario();
            }
            javax.swing.JOptionPane.showMessageDialog(frame, "The demo data is back to " + DemoData.SCRIPT + ".");
        } catch (Exception ex) {
            javax.swing.JOptionPane.showMessageDialog(frame, "The reset failed:\n" + ex.getMessage(),
                    "Reset demo data", javax.swing.JOptionPane.ERROR_MESSAGE);
        } finally {
            frame.setCursor(null);
        }
    }

    private void runPreset(Preset p) {
        runPreset(p, true);
    }

    private void runPreset(Preset p, boolean followApp) {
        if (p == null) {
            return;
        }
        if (presetRunner == null) {
            javax.swing.JOptionPane.showMessageDialog(frame, "The app is not connected to the cheatsheet.");
            return;
        }
        if (followApp) {
            follow.setSelected(true);
            follow.setText("Following the app");
        }
        presetRunner.run(p);
    }

    // The app ran this action: tick the first step of the scenario that shows it
    private void tickScenario(CheatsheetData.Action a) {
        if (scenario == null) {
            return;
        }
        for (int i = 0; i < done.length; i++) {
            if (!done[i] && scenario.steps().get(i).action().equals(a.id())) {
                done[i] = true;
                renderScenario();
                return;
            }
        }
    }

    private void renderScenario() {
        CheatsheetData.Scenario sc = scenario;
        int next = 0;
        while (next < done.length && done[next]) {
            next++;
        }
        int count = 0;
        for (boolean d : done) {
            count += d ? 1 : 0;
        }
        StringBuilder sb = new StringBuilder("<p>").append(esc(sc.desc())).append("</p>");
        if (sc.preset() != null) {
            sb.append("<p style='color:#5E7D77'>Start: ").append(esc(sc.preset().describe())).append("</p>");
        }
        sb.append("<p><b>").append(count).append(" of ").append(done.length).append(" steps done</b>")
                .append(count == done.length ? " · <font color='#1E7D52'><b>scenario complete</b></font>" : "")
                .append("</p>");
        for (int i = 0; i < sc.steps().size(); i++) {
            CheatsheetData.ScenarioStep st = sc.steps().get(i);
            CheatsheetData.Action a = data.action(st.action());
            boolean isDone = done[i];
            boolean isNext = i == next;
            String mark = isDone ? "#1E7D52" : isNext ? "#E8590C" : "#00352B";
            StringBuilder b = new StringBuilder();
            b.append("<span style='background-color:").append(mark).append(";color:#FFFFFF'>&nbsp;")
                    .append(isDone ? "✓" : String.valueOf(i + 1)).append("&nbsp;</span> ")
                    .append("<span style='background-color:#EBF7F5;font-family:").append(MONO).append("'>&nbsp;")
                    .append(a.ui()).append("&nbsp;</span> <a href='action:").append(a.id()).append("'><b>")
                    .append(esc(a.name())).append("</b></a>")
                    .append(isNext ? " <font color='#E8590C'><b>next</b></font>" : "")
                    .append("<br>").append(isDone ? "<font color='#5E7D77'>" + esc(st.todo()) + "</font>" : esc(st.todo()))
                    .append("<br>").append(opsHtml(a.ops(-1)));
            if (st.preset() != null) {
                b.append("<br><a href='setup:").append(i).append("'><b>» Set up this step:</b> ")
                        .append(esc(st.preset().describe())).append("</a>");
            }
            sb.append(box(b.toString(), isNext ? "#E8590C" : "#C9E3DE", isDone ? "#F4FBFA" : "#FFFFFF"));
        }
        sb.append("<p style='color:#5E7D77'>Steps that change data (pay, cancel, complete, delete) work once."
                + " Reload BigHeroSixFin.sql to run them again.</p>");
        int caret = scenarioPage.getCaretPosition();
        scenarioPage.setText(doc(sb.toString()));
        scenarioPage.setCaretPosition(Math.min(caret, scenarioPage.getDocument().getLength()));
    }

    private void showAction(CheatsheetData.Action a, int stepIndex) {
        action = a;
        step = stepIndex;
        shownEntry = null;
        shownScreen = a.ui();
        renderAction(null);
        erd.highlight(a.ops(stepIndex), a.rels(stepIndex));
        erdCaption.setText(a.name() + (stepIndex < 0 ? ": all steps" : ": step " + (stepIndex + 1)));
        matrix.repaint();
        center.setSelectedIndex(0);
    }

    private void showEntry(SqlSpy.Entry e, boolean fromFollow) {
        shownEntry = e;
        if (!fromFollow) {
            shownScreen = e.screenId();
        }
        LiveSql.Touch t = live.touch(e.sql());
        erd.highlight(t.ops(), t.rels());
        erdCaption.setText("Live: " + e.caller() + " at " + e.time().format(CLOCK));
        StringBuilder sb = new StringBuilder();
        sb.append("<p><b>").append(esc(e.caller())).append("</b> on ").append(esc(e.screenId())).append(" at ")
                .append(e.time().format(CLOCK)).append(" · ").append(e.millis()).append(" ms");
        if (e.updateCount() >= 0) {
            sb.append(" · ").append(e.updateCount()).append(e.updateCount() == 1 ? " row changed" : " rows changed");
        }
        sb.append("</p><p>").append(opsHtml(t.ops())).append("</p>").append(pre(e.filledSql()));
        if (e.error() != null) {
            sb.append("<p style='color:#B4322B'><b>MySQL refused it:</b> ").append(esc(e.error())).append("</p>");
        }
        LiveSql.Match m = live.match(e.caller(), e.screenId());
        if (m != null) {
            sb.append("<p>Reviewer action: <a href='action:").append(m.action().id()).append("'>")
                    .append(esc(m.action().ui() + " " + m.action().name())).append("</a>, step ")
                    .append(m.step() + 1).append("</p>");
        }
        entryView.setText(doc(sb.toString()));
        entryView.setCaretPosition(0);
        matrix.repaint();
    }

    private void renderAction(SqlSpy.Entry liveEntry) {
        CheatsheetData.Action a = action;
        CheatsheetData.ScreenInfo s = data.screen(a.ui());
        StringBuilder sb = new StringBuilder();
        sb.append(crumb(s)).append("<h2>").append(esc(a.name())).append("</h2>");
        sb.append("<p>").append(esc(a.what())).append("</p>");
        sb.append("<table cellpadding='2' cellspacing='0'><tr><td style='color:#5E7D77'><b>Tables</b></td><td>")
                .append(opsHtml(a.ops(-1))).append("</td></tr>");
        if (!a.rules().isEmpty()) {
            sb.append("<tr><td style='color:#5E7D77'><b>Business rules</b></td><td>").append(rules(a)).append("</td></tr>");
        }
        sb.append("</table>");

        sb.append("<h3>SQL steps <span style='font-weight:normal;color:#5E7D77;font-size:11px'>"
                + "click a step to show only it on the ERD</span></h3>");
        for (int i = 0; i < a.steps().size(); i++) {
            CheatsheetData.Step st = a.steps().get(i);
            boolean cur = i == step;
            boolean ran = cur && liveEntry != null;
            StringBuilder b = new StringBuilder();
            b.append("<a href='step:").append(i).append("' style='text-decoration:none'>")
                    .append("<span style='background-color:#00352B;color:#FFFFFF'>&nbsp;").append(i + 1)
                    .append("&nbsp;</span> <span style='font-family:").append(MONO).append(";color:#00352B'><b>")
                    .append(esc(st.java())).append("</b></span></a> ").append(opsHtml(st.ops()));
            if (ran) {
                b.append(" <span style='background-color:#E8590C;color:#FFFFFF'>&nbsp;just ran&nbsp;</span>");
            }
            b.append(pre(st.sql()));
            if (st.note() != null) {
                b.append("<p style='margin-top:4px'>").append(esc(st.note())).append("</p>");
            }
            sb.append(box(b.toString(), cur ? "#1A7065" : "#C9E3DE", cur ? "#F4FBFA" : "#FFFFFF"));
        }

        if (!a.data().isEmpty()) {
            sb.append("<h3>What happens to the rows <span style='font-weight:normal;color:#5E7D77;font-size:11px'>"
                    + "sample data, NOW() = ").append(esc(data.exampleNow)).append("</span></h3>");
            for (CheatsheetData.DataRow d : a.data()) {
                sb.append(dataTable(d));
            }
        }
        if (!a.errors().isEmpty()) {
            StringBuilder b = new StringBuilder("<b style='color:#B4322B'>When it is refused</b><ul>");
            for (String err : a.errors()) {
                b.append("<li>").append(esc(err)).append("</li>");
            }
            sb.append(box(b.append("</ul>").toString(), "#B4322B", "#FFFFFF"));
        }
        setPage(sb.toString());
    }

    private String dataTable(CheatsheetData.DataRow d) {
        List<String> cols = data.columns.getOrDefault(d.table(), List.of());
        String label = switch (d.op()) {
            case "C" -> "New row inserted";
            case "U" -> "Row updated";
            case "D" -> "Row deleted";
            default -> "Rows read";
        };
        StringBuilder sb = new StringBuilder("<p>").append(chip(d.op().charAt(0), d.table())).append(" ").append(label).append("</p>");
        sb.append("<table border='1' cellspacing='0' cellpadding='3' style='font-family:").append(MONO)
                .append(";font-size:10px;border-color:#C9E3DE'><tr>");
        if (d.op().equals("U")) {
            sb.append("<th bgcolor='#EBF7F5'></th>");
        }
        for (String c : cols) {
            sb.append("<th bgcolor='#EBF7F5' align='left'>").append(c).append("</th>");
        }
        sb.append("</tr>");
        switch (d.op()) {
            case "R" -> {
                for (List<Object> r : d.rows()) {
                    sb.append(row(r, cols, null, null, null));
                }
            }
            case "C" -> sb.append(row(d.after(), cols, null, "#E3F4EA", null));
            case "D" -> sb.append(row(d.before(), cols, null, "#FBE5E3", "strike"));
            default -> {
                sb.append(row(d.before(), cols, d.after(), null, "before"));
                sb.append(row(d.after(), cols, d.before(), null, "after"));
            }
        }
        sb.append("</table>");
        if (d.note() != null) {
            sb.append("<p>").append(esc(d.note())).append("</p>");
        }
        return sb.toString();
    }

    // One example row; for an update, changed cells are red (before) or green (after)
    private String row(List<Object> r, List<String> cols, List<Object> other, String bg, String kind) {
        StringBuilder sb = new StringBuilder("<tr>");
        if ("before".equals(kind) || "after".equals(kind)) {
            sb.append("<td bgcolor='#EBF7F5' style='color:#5E7D77'><b>").append(kind).append("</b></td>");
        }
        for (int i = 0; i < r.size(); i++) {
            Object v = r.get(i);
            String col = i < cols.size() ? cols.get(i) : "";
            String text = fmt(v, col);
            String cellBg = bg;
            if (other != null && !java.util.Objects.equals(v, other.get(i))) {
                if ("before".equals(kind)) {
                    cellBg = "#FBE5E3";
                    text = "<font color='#B4322B'>" + text + "</font>";
                } else {
                    cellBg = "#E3F4EA";
                    text = "<font color='#1E7D52'><b>" + text + "</b></font>";
                }
            }
            if ("strike".equals(kind)) {
                text = "<s>" + text + "</s>";
            }
            sb.append("<td").append(cellBg == null ? "" : " bgcolor='" + cellBg + "'").append(" nowrap>")
                    .append(text).append("</td>");
        }
        return sb.append("</tr>").toString();
    }

    private static String fmt(Object v, String col) {
        if (v == null) {
            return "<i><font color='#5E7D77'>NULL</font></i>";
        }
        if (v instanceof Double d) {
            if (col.contains("price") || col.contains("amount")) {
                return String.format(Locale.ROOT, "%.2f", d);
            }
            if (d == Math.rint(d)) {
                return String.valueOf(d.longValue());
            }
        }
        return esc(v.toString());
    }

    // ---------- HTML helpers ----------

    private void setPage(String body) {
        page.setText(doc(body));
        page.setCaretPosition(0);
    }

    private static JEditorPane html() {
        JEditorPane p = new JEditorPane("text/html", "");
        p.setEditable(false);
        p.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        p.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        return p;
    }

    private static String doc(String body) {
        return "<html><head><style>"
                + "body{font-family:'Segoe UI',sans-serif;font-size:11px;color:#0F2A25}"
                + "h2{font-size:17px;color:#00352B;margin:4px 0 6px 0}"
                + "h3{font-size:13px;color:#00352B;margin:14px 0 6px 0}"
                + "a{color:#1A7065}"
                + "p{margin:4px 0}"
                + "</style></head><body>" + body + "</body></html>";
    }

    private String crumb(CheatsheetData.ScreenInfo s) {
        if (s == null) {
            return "";
        }
        return "<p style='color:#5E7D77'><span style='background-color:#00352B;color:#FFFFFF;font-family:" + MONO
                + "'>&nbsp;" + s.id() + "&nbsp;</span> " + esc(s.name())
                + " <span style='background-color:#EBF7F5'>&nbsp;" + esc(s.who()) + "&nbsp;</span></p>";
    }

    private static String rules(CheatsheetData.Action a) {
        StringBuilder sb = new StringBuilder();
        for (String r : a.rules()) {
            sb.append(" <span style='background-color:#00352B;color:#FFFFFF;font-family:").append(MONO)
                    .append(";font-size:10px'>&nbsp;").append(esc(r)).append("&nbsp;</span>");
        }
        return sb.toString();
    }

    private static String box(String inner) {
        return box(inner, "#C9E3DE", "#FFFFFF");
    }

    // A bordered block (Swing's HTML only draws borders on tables)
    private static String box(String inner, String border, String bg) {
        return "<table width='100%' cellspacing='0' cellpadding='1' bgcolor='" + border + "'><tr><td>"
                + "<table width='100%' cellspacing='0' cellpadding='8' bgcolor='" + bg + "'><tr><td>"
                + inner + "</td></tr></table></td></tr></table><div style='font-size:4px'>&nbsp;</div>";
    }

    private static String pre(String sql) {
        return "<table width='100%' cellspacing='0' cellpadding='7' bgcolor='#062A24'><tr><td>"
                + "<font color='#E3F5F1' face='Consolas'>" + esc(sql).replace("\n", "<br>").replace("  ", "&nbsp;&nbsp;")
                + "</font></td></tr></table>";
    }

    private static String opsHtml(Map<String, String> ops) {
        if (ops.isEmpty()) {
            return "<font color='#5E7D77'>no table</font>";
        }
        List<String> parts = new ArrayList<>();
        for (Map.Entry<String, String> e : ops.entrySet()) {
            for (char c : e.getValue().toCharArray()) {
                parts.add(chip(c, e.getKey()));
            }
        }
        return String.join(" ", parts);
    }

    private static String chip(char op, String text) {
        String[] colors = switch (op) {
            case 'C' -> new String[]{"#E3F4EA", "#1E7D52"};
            case 'U' -> new String[]{"#FBEFD9", "#9A5B00"};
            case 'D' -> new String[]{"#FBE5E3", "#B4322B"};
            default -> new String[]{"#E4ECFB", "#2F55C2"};
        };
        return "<span style='background-color:" + colors[0] + ";color:" + colors[1] + ";font-family:" + MONO
                + "'>&nbsp;<b>" + op + "</b>" + (text.isEmpty() ? "" : " " + esc(text)) + "&nbsp;</span>";
    }

    private static String hex(Color c) {
        return String.format("#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
    }

    private static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("'", "&#39;");
    }
}
