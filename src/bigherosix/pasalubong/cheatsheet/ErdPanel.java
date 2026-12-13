package bigherosix.pasalubong.cheatsheet;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.swing.JPanel;

// The ERD picture with the tables of the selected action or SQL statement outlined in the colour of
// what is done to them (C green, R blue, U orange, D red), and the joined relationships shaded.
final class ErdPanel extends JPanel {

    static final Color C = new Color(0x1E7D52);
    static final Color R = new Color(0x2F55C2);
    static final Color U = new Color(0xC47700);
    static final Color D = new Color(0xB4322B);
    private static final Color REL = new Color(26, 112, 101, 70);

    private final Map<String, int[]> boxes;
    private BufferedImage image;
    private Map<String, String> ops = Map.of();
    private Set<String> rels = Set.of();

    ErdPanel(Map<String, int[]> boxes) {
        this.boxes = boxes;
        setBackground(Color.WHITE);
        try {
            image = ImageIO.read(new File(CheatsheetData.ERD_FILE));
        } catch (IOException e) {
            image = null;
        }
        setPreferredSize(new Dimension(360, 390));
    }

    void highlight(Map<String, String> ops, Set<String> rels) {
        this.ops = ops == null ? Map.of() : ops;
        this.rels = rels == null ? Set.of() : rels;
        repaint();
    }

    static Color colorOf(char op) {
        return switch (op) {
            case 'C' -> C;
            case 'U' -> U;
            case 'D' -> D;
            default -> R;
        };
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (image == null) {
            g.setColor(Color.GRAY);
            g.drawString("ERD picture not found: " + CheatsheetData.ERD_FILE, 10, 20);
            g.dispose();
            return;
        }
        // Fit the picture inside the panel, keeping its shape
        double scale = Math.min((getWidth() - 8) / (double) image.getWidth(), (getHeight() - 8) / (double) image.getHeight());
        int w = (int) (image.getWidth() * scale);
        int h = (int) (image.getHeight() * scale);
        int x0 = (getWidth() - w) / 2;
        int y0 = (getHeight() - h) / 2;
        g.drawImage(image, x0, y0, w, h, null);

        for (String rel : rels) {
            int[] b = boxes.get(rel);
            if (b != null) {
                g.setColor(REL);
                g.fillRoundRect(x0 + (int) (b[0] * scale), y0 + (int) (b[1] * scale),
                        (int) (b[2] * scale), (int) (b[3] * scale), 8, 8);
            }
        }
        Font badgeFont = getFont().deriveFont(Font.BOLD, 11f);
        g.setFont(badgeFont);
        FontMetrics fm = g.getFontMetrics();
        for (Map.Entry<String, String> e : ops.entrySet()) {
            int[] b = boxes.get(e.getKey().toUpperCase(Locale.ROOT));
            if (b == null || e.getValue().isEmpty()) {
                continue;
            }
            int x = x0 + (int) (b[0] * scale);
            int y = y0 + (int) (b[1] * scale);
            int bw = (int) (b[2] * scale);
            int bh = (int) (b[3] * scale);
            Color main = colorOf(strongest(e.getValue()));
            g.setColor(new Color(main.getRed(), main.getGreen(), main.getBlue(), 30));
            g.fillRoundRect(x, y, bw, bh, 8, 8);
            g.setColor(main);
            g.setStroke(new BasicStroke(3f));
            g.drawRoundRect(x, y, bw, bh, 8, 8);
            // One small letter badge per operation, on the box's top-right corner
            String letters = e.getValue();
            int bx = x + bw + 4;
            for (int i = letters.length() - 1; i >= 0; i--) {
                char c = letters.charAt(i);
                int tw = fm.charWidth(c) + 8;
                bx -= tw + 2;
                g.setColor(colorOf(c));
                g.fillRoundRect(bx, y - 9, tw, 16, 5, 5);
                g.setColor(Color.WHITE);
                g.drawString(String.valueOf(c), bx + 4, y - 9 + fm.getAscent() + 1);
            }
        }
        g.dispose();
    }

    // The outline shows the change that matters most: Delete, then Update, then Create, then Read
    private static char strongest(String letters) {
        for (char c : "DUCR".toCharArray()) {
            if (letters.indexOf(c) >= 0) {
                return c;
            }
        }
        return 'R';
    }
}
