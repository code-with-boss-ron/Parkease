package UI;
import FileHandling.RecordSystem;
import MODELS.Car;
import MODELS.Motorcycle;
import MODELS.Truck;
import SYSTEM.PlateNumber;
import Calculations.AdditionClass;
import javax.swing.*;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.awt.*;
import java.awt.event.*;
import java.awt.font.TextAttribute;
import java.awt.geom.*;
import java.util.Map;
import java.util.Random;

/**
 * ParkEase - a Java Swing recreation of the ParkEase mobile parking app mockups.
 *
 * Screens: Welcome -> Home -> Map -> Reserve -> Pass, plus the live Timer screen.
 * Compile:  javac ParkEase.java
 * Run:      java ParkEase
 * Tip: press ESC to jump back to Home, F11 to toggle full screen.
 * The layout scales to any window size.
 */
public class ParkEase extends JFrame {

    // ---------- Design tokens ----------
    static final int W = 390, H = 844;
    static final Color NAVY   = new Color(0x0A2370);
    static final Color BLUE   = new Color(0x1746D6);
    static final Color YELLOW = new Color(0xFFC72C);
    static final Color BG     = new Color(0xF1F5FD);
    static final Color MAP    = new Color(0xDCE5F7);
    static final Color GRAY   = new Color(0x5A6380);
    static final Color LINES  = new Color(0x2F55D0);
    static final Color CHIP   = new Color(0x0F2D8A);
    static final Color PANEL  = new Color(0x102E8C);
    static final Color LIGHT  = new Color(0xEFF3FD);
    static final Color SOFT   = new Color(0xE0E8F8);
    static final Color PALE   = new Color(0xDCE6FF);
    static final Color WHITE  = Color.WHITE;

    // ---------- App state ----------
    static final String[] G_NAME = {"Central Garage", "Harbor Street Lot"};
    static final String[] G_SUB  = {"Covered \u00B7 2 min walk", "Open air \u00B7 5 min walk"};
    static final double[] G_RATE = {4.00, 2.50};
    static final int[]    G_FREE = {38, 21};
    static int sel = 0;                       // selected garage
    static final int[] DUR = {1, 2, 4, 0};    // hours (0 = all day)
    static final String[] DUR_LABEL = {"1 hr", "2 hrs", "4 hrs", "All day"};
    static int durIdx = 1;

    // login + booking state
    static final String[] VTYPES = {"Car", "Motorcycle", "Truck"};
    static String ownerName = "", plateNum = "", brand = "", loginError = null;
    static int vehicleIdx = 0;
    static boolean booked = false;
    static String bkIn = "--:--", bkOut = "--:--", bkType = "Car";
    static int bkMinutes, bkHours, bkRate, bkTotal;

    static Car makeVehicle() {
        switch (vehicleIdx) {
            case 1:  return new Motorcycle(brand);
            case 2:  return new Truck(brand);
            default: return new Car(brand, "Car");
        }
    }
    static int hoursSel()    { return DUR[durIdx] == 0 ? 24 : DUR[durIdx]; }
    static int currentRate() { return makeVehicle().getRate(); }
    static int currentTotal(){ return new AdditionClass().GetTotalRate(currentRate(), hoursSel()); }

    /** Same logic as the console Main: build vehicle, compute total, save the record. */
    static void book() {
        try {
            Car v = makeVehicle();
            int rate = v.getRate();
            int hours = hoursSel();
            new PlateNumber(ownerName, plateNum);
            int total = new AdditionClass().GetTotalRate(rate, hours);
            java.time.LocalTime in = java.time.LocalTime.now().withSecond(0).withNano(0);
            java.time.format.DateTimeFormatter fm = java.time.format.DateTimeFormatter.ofPattern("HH:mm");
            bkIn = in.format(fm);
            bkOut = in.plusHours(hours).format(fm);
            bkMinutes = hours * 60;
            bkHours = hours;
            bkRate = rate;
            bkTotal = total;
            bkType = v.getVehicleType();
            RecordSystem.saveRecord(ownerName, plateNum, brand, bkType, hours, total);
            booked = true;
            go("receipt");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null, "Could not save booking: " + ex.getMessage(),
                "ParkEase", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** RecordSystem.showRecords() prints to the console, so capture it and show it in a dialog. */
    static void showRecords() {
        PrintStream old = System.out;
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(bo, true));
            RecordSystem.showRecords();
        } catch (Exception ex) {
            bo.reset();
            new PrintStream(bo, true).print("Could not read records: " + ex.getMessage());
        } finally {
            System.setOut(old);
        }
        String text = bo.toString().trim();
        JTextArea ta = new JTextArea(text.isEmpty() ? "No records yet." : text, 16, 48);
        ta.setEditable(false);
        ta.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JOptionPane.showMessageDialog(null, new JScrollPane(ta), "Saved records", JOptionPane.INFORMATION_MESSAGE);
    }

    static final CardLayout cards = new CardLayout();
    static final JPanel root = new JPanel(cards);

    static void go(String name) {
        cards.show(root, name);
        root.repaint();
    }

    static String money(double v) { return String.format("$%.2f", v); }
    static String rate(double v)  { return v == Math.rint(v) ? "$" + (int) v : money(v); }

    // ---------- Drawing helpers ----------
    static Font f(int style, float size) {
        return new Font("SansSerif", style, (int) size).deriveFont(style, size);
    }

    static Graphics2D aa(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    static void rr(Graphics2D g, Color c, double x, double y, double w, double h, double arc) {
        g.setColor(c);
        g.fill(new RoundRectangle2D.Double(x, y, w, h, arc, arc));
    }

    static void rrStroke(Graphics2D g, Color c, float sw, double x, double y, double w, double h, double arc) {
        g.setColor(c);
        g.setStroke(new BasicStroke(sw));
        g.draw(new RoundRectangle2D.Double(x + sw / 2, y + sw / 2, w - sw, h - sw, arc, arc));
    }

    static void txt(Graphics2D g, String s, double x, double y, Font f, Color c) {
        g.setFont(f);
        g.setColor(c);
        g.drawString(s, (float) x, (float) y);
    }

    static void rtxt(Graphics2D g, String s, double rightX, double y, Font f, Color c) {
        int w = g.getFontMetrics(f).stringWidth(s);
        txt(g, s, rightX - w, y, f, c);
    }

    static void ctxt(Graphics2D g, String s, double cx, double y, Font f, Color c) {
        int w = g.getFontMetrics(f).stringWidth(s);
        txt(g, s, cx - w / 2.0, y, f, c);
    }

    static void boxTxt(Graphics2D g, String s, double x, double y, double w, double h, Font f, Color c) {
        FontMetrics fm = g.getFontMetrics(f);
        double base = y + (h - (fm.getAscent() + fm.getDescent())) / 2.0 + fm.getAscent();
        ctxt(g, s, x + w / 2.0, base, f, c);
    }

    static void tunnel(Graphics2D g) {
        g.setColor(LINES);
        g.setStroke(new BasicStroke(1.6f));
        g.draw(new Rectangle2D.Double(70, 110, 250, 300));
        g.draw(new Rectangle2D.Double(135, 190, 120, 140));
        g.draw(new Line2D.Double(70, 110, 135, 190));
        g.draw(new Line2D.Double(320, 110, 255, 190));
        g.draw(new Line2D.Double(135, 330, 70, 410));
        g.draw(new Line2D.Double(255, 330, 320, 410));
        g.draw(new Line2D.Double(70, 110, 0, 23));
        g.draw(new Line2D.Double(320, 110, 390, 22));
        g.draw(new Line2D.Double(70, 410, 40, 446));
        g.draw(new Line2D.Double(320, 410, 348, 446));
        g.draw(new Line2D.Double(0, 0.5, W, 0.5));
    }

    static void icon(Graphics2D g, int kind, double cx, double cy, Color c) {
        g.setColor(c);
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (kind) {
            case 0: // clock
                g.draw(new Ellipse2D.Double(cx - 11, cy - 11, 22, 22));
                g.draw(new Line2D.Double(cx, cy - 6, cx, cy));
                g.draw(new Line2D.Double(cx, cy, cx + 4, cy + 3));
                break;
            case 1: { // navigation arrow
                Path2D p = new Path2D.Double();
                p.moveTo(cx, cy - 12);
                p.lineTo(cx + 10, cy + 11);
                p.lineTo(cx, cy + 6);
                p.lineTo(cx - 10, cy + 11);
                p.closePath();
                g.draw(p);
                break;
            }
            case 2: // receipt
                g.draw(new RoundRectangle2D.Double(cx - 8, cy - 11, 16, 22, 4, 4));
                g.draw(new Line2D.Double(cx - 4, cy - 4, cx + 4, cy - 4));
                g.draw(new Line2D.Double(cx - 4, cy + 1, cx + 4, cy + 1));
                break;
            case 3: { // home
                Path2D p = new Path2D.Double();
                p.moveTo(cx, cy - 11);
                p.lineTo(cx + 12, cy);
                p.lineTo(cx + 9, cy);
                p.lineTo(cx + 9, cy + 11);
                p.lineTo(cx - 9, cy + 11);
                p.lineTo(cx - 9, cy);
                p.lineTo(cx - 12, cy);
                p.closePath();
                g.draw(p);
                break;
            }
            case 4: // map pin
                g.draw(new Ellipse2D.Double(cx - 10, cy - 12, 20, 20));
                g.draw(new Ellipse2D.Double(cx - 3.5, cy - 5.5, 7, 7));
                g.draw(new Line2D.Double(cx - 5, cy + 6, cx, cy + 12));
                g.draw(new Line2D.Double(cx + 5, cy + 6, cx, cy + 12));
                break;
            case 5: // pass
                g.draw(new RoundRectangle2D.Double(cx - 12, cy - 8, 24, 16, 8, 8));
                g.draw(new RoundRectangle2D.Double(cx - 6, cy - 3, 12, 6, 4, 4));
                break;
            default: // magnifier
                g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Ellipse2D.Double(cx - 8, cy - 8, 15, 15));
                g.draw(new Line2D.Double(cx + 4, cy + 4, cx + 9, cy + 9));
        }
    }

    // ---------- Reusable components ----------
    interface Painter { void paint(Graphics2D g, int w, int h, boolean hover); }

    /** A custom-painted, clickable region. */
    static class Clickable extends JComponent {
        final Painter painter;
        boolean hover;

        Clickable(Painter painter, Runnable action) {
            this.painter = painter;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
                public void mouseReleased(MouseEvent e) {
                    if (contains(e.getPoint()) && action != null) action.run();
                }
            });
        }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = aa(g0);
        Rectangle d = (Rectangle) getClientProperty("d");
        int dw = d != null ? d.width : getWidth();
        int dh = d != null ? d.height : getHeight();
        g.scale(getWidth() / (double) dw, getHeight() / (double) dh);
        painter.paint(g, dw, dh, hover);
        g.dispose();
    }
}

    /** Pill button. bg == null means text-only; border != null draws an outline. */
    static Clickable pill(Supplier text, Color bg, Color fg, Color border, float size, Runnable action) {
        return new Clickable((g, w, h, hover) -> {
            if (bg != null) {
                rr(g, bg, 0, 0, w, h, h);
                if (hover) rr(g, new Color(0, 0, 0, 22), 0, 0, w, h, h);
            }
            if (border != null) {
                rrStroke(g, border, 2.5f, 0, 0, w, h, h);
                if (hover) rr(g, new Color(255, 255, 255, 30), 0, 0, w, h, h);
            }
            if (bg == null && border == null && hover) {
                rr(g, new Color(255, 255, 255, 25), 0, 0, w, h, h);
            }
            boxTxt(g, text.get(), 0, 0, w, h, f(Font.BOLD, size), fg);
        }, action);
    }

    interface Supplier { String get(); }

    static Clickable pill(String text, Color bg, Color fg, Color border, float size, Runnable action) {
        return pill(() -> text, bg, fg, border, size, action);
    }

    static Clickable searchPill(String hint, Runnable action) {
        return new Clickable((g, w, h, hover) -> {
            rr(g, new Color(20, 40, 110, 18), 0, 4, w, h - 2, h);   // soft shadow
            rr(g, WHITE, 0, 0, w, h - 4, h);
            icon(g, 6, 31, (h - 4) / 2.0 - 1, NAVY);
            txt(g, hint, 56, (h - 4) / 2.0 + 6, f(Font.PLAIN, 17), GRAY);
        }, action);
    }

    /** Lays children out from their design-space bounds, scaled to fit and centred in the panel. */
    static class ScaleLayout implements LayoutManager {
        public void addLayoutComponent(String n, Component c) {}
        public void removeLayoutComponent(Component c) {}
        public Dimension preferredLayoutSize(Container p) { return new Dimension(W, H); }
        public Dimension minimumLayoutSize(Container p) { return new Dimension(W / 2, H / 2); }
        public void layoutContainer(Container p) {
            double s = Math.min(p.getWidth() / (double) W, p.getHeight() / (double) H);
            double ox = (p.getWidth() - W * s) / 2.0, oy = (p.getHeight() - H * s) / 2.0;
            for (Component c : p.getComponents()) {
                Rectangle d = (Rectangle) ((JComponent) c).getClientProperty("d");
                if (d == null) continue;
                int x = (int) Math.round(ox + d.x * s), y = (int) Math.round(oy + d.y * s);
                int x2 = (int) Math.round(ox + (d.x + d.width) * s), y2 = (int) Math.round(oy + (d.y + d.height) * s);
                c.setBounds(x, y, x2 - x, y2 - y);
                Object fs = ((JComponent) c).getClientProperty("fs");
                if (fs != null) c.setFont(c.getFont().deriveFont(((Float) fs) * (float) s));
            }
        }
    }

        static abstract class Screen extends JPanel {
        final Color bg;
        Screen(Color bg) {
            this.bg = bg;
            setLayout(new ScaleLayout());
            setBackground(bg);
            setPreferredSize(new Dimension(W, H));
        }
        abstract void draw(Graphics2D g);
        @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = aa(g0);

        // 1. Stage background fills the entire window
        g.setPaint(new GradientPaint(0, 0, new Color(0x061A5A),
                getWidth(), getHeight(), new Color(0x1746D6)));
        g.fillRect(0, 0, getWidth(), getHeight());

        double s  = Math.min(getWidth() / (double) W, getHeight() / (double) H);
        double ox = (getWidth()  - W * s) / 2.0;
        double oy = (getHeight() - H * s) / 2.0;
        boolean wide = getWidth() > getHeight() * 0.8;

        // 2. Soft shadow behind the phone card
        if (wide) {
            for (int i = 14; i >= 1; i--) {
                g.setColor(new Color(0, 0, 0, 5));
                double grow = i * 2.0 * s;
                 g.fill(new RoundRectangle2D.Double(ox - grow, oy - grow + 8 * s, W * s + grow * 2, H * s + grow * 2, (44 * s) + grow, (44 * s) + grow));
    }
}

        // 3. Draw the screen, clipped to a rounded card
        g.translate(ox, oy);
        g.scale(s, s);
        if (wide) g.clip(new RoundRectangle2D.Double(0, 0, W, H, 40, 40));
        else      g.clipRect(0, 0, W, H);
        g.setColor(bg);
        g.fillRect(0, 0, W, H);
        draw(g);
        g.dispose();
    }
        <T extends JComponent> T put(T c, int x, int y, int w, int h) {
            c.putClientProperty("d", new Rectangle(x, y, w, h));
            c.setBounds(x, y, w, h);
            add(c);
            return c;
        }
    }

    static Clickable navItem(int kind, String label, boolean active, Runnable action) {
        return new Clickable((g, w, h, hover) -> {
            Color c = active ? BLUE : GRAY;
            icon(g, kind, w / 2.0, 20, c);
            ctxt(g, label, w / 2.0, 50, f(Font.BOLD, 14), c);
        }, action);
    }

    // =====================================================================
    // 1. Welcome
    // =====================================================================
    static class Welcome extends Screen {
        Welcome() {
            super(NAVY);
            put(pill("Get started", WHITE, NAVY, null, 18, () -> go("login")), 28, 700, 334, 56);
            put(pill("Admin Dashboard", null, WHITE, WHITE, 15,
                    ParkEase::openAdminDashboard), 28, 770, 334, 40);
        }

        @Override void draw(Graphics2D g) {
            g.setColor(NAVY);
            g.fillRect(0, 0, W, H);
            tunnel(g);
            txt(g, "ParkEase", 28, 82, f(Font.BOLD, 26), WHITE);

            rr(g, WHITE, 141, 206, 108, 108, 56);
            boxTxt(g, "P", 141, 206, 108, 108, f(Font.BOLD, 68), NAVY);

            rr(g, CHIP, 121, 336, 148, 34, 34);
            g.setColor(YELLOW);
            g.fill(new Ellipse2D.Double(135, 348, 9, 9));
            txt(g, "Live availability", 152, 359, f(Font.BOLD, 15), YELLOW);

            Path2D wave = new Path2D.Double();
            wave.moveTo(0, 463);
            wave.curveTo(40, 445, 110, 428, 200, 428);
            wave.curveTo(280, 428, 340, 440, 390, 448);
            wave.lineTo(W, H);
            wave.lineTo(0, H);
            wave.closePath();
            g.setColor(BLUE);
            g.fill(wave);

            txt(g, "Find a spot before", 28, 522, f(Font.BOLD, 34), WHITE);
            txt(g, "you arrive.", 28, 559, f(Font.BOLD, 34), WHITE);
            txt(g, "Reserve covered parking, pay in the app and", 28, 595, f(Font.PLAIN, 16.5f), PALE);
            txt(g, "drive straight in.", 28, 619, f(Font.PLAIN, 16.5f), PALE);
        }
    }

    // =====================================================================
    // 2. Home
    // =====================================================================
    static class Home extends Screen {
        Home() {
            super(BG);
            put(searchPill("Search a street or garage", () -> go("map")), 20, 165, 350, 60);
            put(pill("Extend", WHITE, NAVY, null, 16, () -> go("reserve")), 251, 369, 99, 44);

            String[] labels = {"Add time", "Find my car", "Receipts"};
            int[] kinds = {0, 1, 2};
            int[] xs = {20, 140, 261};
            Runnable[] acts = {
                () -> go("reserve"),
                () -> go("timer"),
                () -> { if (booked) go("receipt"); else JOptionPane.showMessageDialog(this, "No receipts yet.", "Receipts", JOptionPane.INFORMATION_MESSAGE); }
            };
            for (int i = 0; i < 3; i++) {
                final int k = kinds[i];
                final String label = labels[i];
                put(new Clickable((g, w, h, hover) -> {
                    rr(g, WHITE, 0, 0, w, h, 24);
                    if (hover) rr(g, new Color(23, 70, 214, 14), 0, 0, w, h, 24);
                    icon(g, k, w / 2.0, 24, BLUE);
                    ctxt(g, label, w / 2.0, 56, f(Font.BOLD, 15), NAVY);
                }, acts[i]), xs[i], 445, 109, 72);
            }

            put(savedRow("Office", "Harbor Street Lot", "$2.50", () -> { sel = 1; go("map"); }), 20, 574, 350, 64);
            put(savedRow("Gym", "Elm Avenue Deck", "$3", () -> go("map")), 20, 648, 350, 64);

            put(navItem(3, "Home", true, () -> go("home")), 0, 765, 130, 60);
            put(navItem(4, "Map", false, () -> go("map")), 130, 765, 130, 60);
            put(navItem(5, "Pass", false, () -> go("timer")), 260, 765, 130, 60);
        }

        static Clickable savedRow(String title, String sub, String price, Runnable action) {
            return new Clickable((g, w, h, hover) -> {
                rr(g, WHITE, 0, 0, w, h, 26);
                if (hover) rr(g, new Color(23, 70, 214, 12), 0, 0, w, h, 26);
                txt(g, title, 16, 28, f(Font.BOLD, 19), NAVY);
                txt(g, sub, 16, 49, f(Font.PLAIN, 16), GRAY);
                rtxt(g, "/hr", w - 16, 39, f(Font.PLAIN, 15), GRAY);
                int hrW = g.getFontMetrics(f(Font.PLAIN, 15)).stringWidth("/hr");
                rtxt(g, price, w - 16 - hrW, 39, f(Font.BOLD, 22), NAVY);
            }, action);
        }

        @Override void draw(Graphics2D g) {
            g.setColor(BG);
            g.fillRect(0, 0, W, H);
            txt(g, ownerName.isEmpty() ? "Good morning" : "Good morning, " + ownerName, 20, 73, f(Font.PLAIN, 16), GRAY);
            txt(g, "Looking for a Parking spot", 20, 111, f(Font.BOLD, 25), NAVY);
            txt(g, "today?", 20, 146, f(Font.BOLD, 31), NAVY);

            // Parked-now card
            rr(g, BLUE, 20, 238, 350, 195, 30);
            Font chipF = f(Font.BOLD, 15);
            String chipText = "No Vehicle parked";
                int chipW = g.getFontMetrics(chipF).stringWidth(chipText) + 44;
                rr(g, CHIP, 40, 258, chipW, 30, 30);
                g.setColor(YELLOW);
                g.fill(new Ellipse2D.Double(52, 269, 9, 9));
                txt(g, chipText, 68, 279, chipF, YELLOW);
            g.setColor(YELLOW);
            g.fill(new Ellipse2D.Double(52, 269, 9, 9));
            txt(g, "No Vehicle parked", 68, 279, f(Font.BOLD, 15), YELLOW);
            txt(g, G_NAME[0], 40, 326, f(Font.BOLD, 26), WHITE);
            txt(g, "No current Park", 40, 349, f(Font.PLAIN, 16), PALE);
            txt(g, "00:00", 40, 407, f(Font.BOLD, 48), YELLOW);
            int tw = g.getFontMetrics(f(Font.BOLD, 48)).stringWidth("1h 42m");
            txt(g, "left", 40 + tw + 8, 407, f(Font.PLAIN, 16), PALE);

            txt(g, "Saved places", 20, 558, f(Font.BOLD, 22), NAVY);

            // bottom nav
            rr(g, WHITE, 0, 760, W, 140, 48);
        }
    }

    // =====================================================================
    // 3. Map
    // =====================================================================
    static class MapScreen extends Screen {
        MapScreen() {
            super(MAP);
            put(searchPill("Where are you headed?", () ->
                JOptionPane.showInputDialog(this, "Where are you headed?", "Search", JOptionPane.PLAIN_MESSAGE)), 76, 56, 294, 60);
                    put(backBtn("home"), 20, 60, 48, 48);
            for (int i = 0; i < 2; i++) {
                final int idx = i;
                put(new Clickable((g, w, h, hover) -> {
                    boolean on = sel == idx;
                    rr(g, on ? LIGHT : WHITE, 0, 0, w, h, 26);
                    rrStroke(g, on ? BLUE : SOFT, 2f, 0, 0, w, h, 26);
                    txt(g, G_NAME[idx], 16, 37, f(Font.BOLD, 20), NAVY);
                    txt(g, G_SUB[idx], 16, 60, f(Font.PLAIN, 16), GRAY);
                    rtxt(g, "/hr", w - 16, 46, f(Font.PLAIN, 15), GRAY);
                    int hrW = g.getFontMetrics(f(Font.PLAIN, 15)).stringWidth("/hr");
                    rtxt(g, rate(G_RATE[idx]), w - 16 - hrW, 46, f(Font.BOLD, 27), NAVY);
                }, () -> { sel = idx; MapScreen.this.repaint(); }), 20, idx == 0 ? 514 : 602, 350, idx == 0 ? 76 : 75);
            }

            put(pill(() -> "Reserve " + G_NAME[sel], BLUE, WHITE, null, 19, () -> go("reserve")), 20, 760, 350, 56);
        }

        static void tag(Graphics2D g, String s, int x, int y, int w, boolean selected) {
            rr(g, selected ? YELLOW : BLUE, x, y, w, 40, 16);
            boxTxt(g, s, x, y, w, 40, f(Font.BOLD, 17), selected ? NAVY : WHITE);
        }

        @Override void draw(Graphics2D g) {
            g.setColor(MAP);
            g.fillRect(0, 0, W, H);
            g.setColor(WHITE);
            g.fillRect(112, 0, 16, 440);
            g.fillRect(285, 0, 10, 440);
            g.fillRect(0, 192, W, 16);
            g.setStroke(new BasicStroke(16f));
            g.draw(new Line2D.Double(0, 327, W, 272));

            tag(g, rate(G_RATE[0]) + "/hr", 96, 160, 72, sel == 0);
            tag(g, rate(G_RATE[1]), 250, 228, 73, sel == 1);
            tag(g, "$5", 36, 300, 47, false);

            g.setColor(WHITE);
            g.fill(new Ellipse2D.Double(190, 262, 25, 25));
            g.setColor(NAVY);
            g.fill(new Ellipse2D.Double(193, 265, 19, 19));

            // bottom sheet
            rr(g, WHITE, 0, 440, W, 500, 44);
            rr(g, new Color(0xC9D3EA), 175, 452, 40, 6, 6);
            txt(g, "Nearby garages", 20, 497, f(Font.BOLD, 22), NAVY);
        }
    }

    // =====================================================================
    // 4. Reserve
    // =====================================================================
    static class Reserve extends Screen {
        Reserve() {
            super(MAP);
            put(new Clickable((g, w, h, hover) -> {
                rr(g, new Color(20, 40, 110, 20), 0, 3, w, h, w);
                rr(g, WHITE, 0, 0, w, h - 2, w);
                g.setColor(NAVY);
                g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D p = new Path2D.Double();
                p.moveTo(w / 2.0 + 4, h / 2.0 - 9);
                p.lineTo(w / 2.0 - 4, h / 2.0 - 1);
                p.lineTo(w / 2.0 + 4, h / 2.0 + 7);
                g.draw(p);
            }, () -> go("map")), 20, 56, 48, 48);

            int[] xs = {20, 110, 199, 288};
            int[] ws = {82, 81, 82, 82};
            for (int i = 0; i < 4; i++) {
                final int idx = i;
                put(new Clickable((g, w, h, hover) -> {
                    boolean on = durIdx == idx;
                    rr(g, on ? BLUE : LIGHT, 0, 0, w, h, 24);
                    if (hover && !on) rr(g, new Color(23, 70, 214, 18), 0, 0, w, h, 24);
                    boxTxt(g, DUR_LABEL[idx], 0, 0, w, h, f(Font.BOLD, 16.5f), on ? WHITE : NAVY);
                }, () -> { durIdx = idx; Reserve.this.repaint(); }), xs[i], 496, ws[i], 48);
            }

            put(pill(() -> "Reserve \u00B7 $" + currentTotal(), YELLOW, NAVY, null, 19, ParkEase::book),
                20, 760, 350, 56);
        }

        @Override void draw(Graphics2D g) {
            g.setColor(MAP);
            g.fillRect(0, 0, W, H);
            g.setColor(WHITE);
            g.fillRect(142, 0, 16, 300);
            g.fillRect(0, 142, W, 16);
            g.setStroke(new BasicStroke(14f));
            g.draw(new Line2D.Double(0, 226, W, 194));
            MapScreen.tag(g, rate(G_RATE[sel]) + "/hr", 176, 120, 72, true);

            rr(g, WHITE, 0, 343, W, 520, 44);
            rr(g, new Color(0xC9D3EA), 175, 355, 40, 6, 6);

            txt(g, G_NAME[sel], 20, 406, f(Font.BOLD, 29), NAVY);
            txt(g, G_SUB[sel] + " \u00B7 " + G_FREE[sel] + " spots free", 20, 434, f(Font.PLAIN, 16), GRAY);
            txt(g, "How long?", 20, 481, f(Font.BOLD, 18), NAVY);

            // price summary (rate and total come from the vehicle / AdditionClass)
            rr(g, LIGHT, 20, 568, 350, 130, 26);
            int hrs = hoursSel(), rt = currentRate(), tot = currentTotal();
            txt(g, hrs + (hrs == 1 ? " hour" : " hours") + " \u00D7 $" + rt, 36, 603, f(Font.PLAIN, 17), NAVY);
            rtxt(g, "$" + tot, 354, 603, f(Font.BOLD, 17), NAVY);
            txt(g, "Vehicle", 36, 631, f(Font.PLAIN, 17), NAVY);
            rtxt(g, VTYPES[vehicleIdx], 354, 631, f(Font.BOLD, 17), NAVY);
            g.setColor(SOFT);
            g.fillRect(36, 645, 318, 2);
            txt(g, "Total", 36, 678, f(Font.BOLD, 21), NAVY);
            rtxt(g, "$" + tot, 354, 678, f(Font.BOLD, 21), NAVY);
        }
    }

    // =====================================================================
    // 5. Pass ("You're all set")
    // =====================================================================
    static class Pass extends Screen {
        Pass() {
            super(BLUE);
            put(pill("Open gate", WHITE, NAVY, null, 19, () ->
                JOptionPane.showMessageDialog(this, "Gate opening\u2026 drive straight in!", "Open gate",
                    JOptionPane.INFORMATION_MESSAGE)), 28, 680, 334, 56);
            put(pill("Extend time", null, WHITE, WHITE, 19, () -> go("reserve")), 28, 748, 334, 56);
            put(backBtn("receipt"), 28, 22, 40, 40);
        }

        @Override void draw(Graphics2D g) {
            g.setColor(BLUE);
            g.fillRect(0, 0, W, H);
            txt(g, "You\u2019re all set", 28, 95, f(Font.BOLD, 34), WHITE);
            txt(g, "Show this pass at the gate or tap to open it.", 28, 130, f(Font.PLAIN, 17), PALE);

            rr(g, WHITE, 28, 170, 334, 357, 36);

            Font track = f(Font.BOLD, 14).deriveFont(Map.of(TextAttribute.TRACKING, 0.12f));
            txt(g, "LEVEL \u00B7 SPOT", 52, 215, track, GRAY);
            rr(g, YELLOW, 273, 194, 65, 30, 30);
            boxTxt(g, "Active", 273, 194, 65, 30, f(Font.BOLD, 15), NAVY);

            txt(g, "B2 \u00B7 14", 52, 298, f(Font.BOLD, 78), NAVY);

            g.setColor(SOFT);
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{4f, 4f}, 0f));
            g.draw(new Line2D.Double(52, 328, 338, 328));

            String[][] rows = {{"Garage", G_NAME[sel]}, {"Time", booked ? bkIn + " \u2013 " + bkOut : "2:00 \u2013 5:00 PM"},
                {"Plate", plateNum.isEmpty() ? "ABC 1234" : plateNum}};
            for (int i = 0; i < 3; i++) {
                double y = 364 + i * 34.5;
                txt(g, rows[i][0], 52, y, f(Font.PLAIN, 17), GRAY);
                rtxt(g, rows[i][1], 338, y, f(Font.BOLD, 17), NAVY);
            }

            // barcode
            Random r = new Random(7);
            g.setColor(NAVY);
            double x = 52;
            while (x < 338) {
                double bw = 1 + r.nextInt(4) * 1.3;
                if (x + bw > 338) break;
                g.fill(new Rectangle2D.Double(x, 460, bw, 43));
                x += bw + 1 + r.nextInt(3) * 1.2;
            }
        }
    }

    // =====================================================================
    // 6. Timer
    // =====================================================================
    static class Timer extends Screen {
        Timer() {
            super(NAVY);
            put(pill("Extend time", WHITE, NAVY, null, 19, () -> go("reserve")), 28, 700, 334, 56);
            put(pill("Walk me to my car", null, WHITE, null, 18, () ->
                JOptionPane.showMessageDialog(this, "Head to Level 2, Bay 14.\nTake the elevator to B2 and turn left.",
                    "Walk me to my car", JOptionPane.INFORMATION_MESSAGE)), 28, 770, 334, 36);
                    put(backBtn("home"), 24, 52, 40, 40);
        }

        @Override void draw(Graphics2D g) {
            g.setColor(NAVY);
            g.fillRect(0, 0, W, H);
            tunnel(g);
            txt(g, "ParkEase", 76, 82, f(Font.BOLD, 26), WHITE);

            rr(g, YELLOW, 126, 206, 138, 36, 36);
            boxTxt(g, "Level 2 \u00B7 Bay 14", 126, 206, 138, 36, f(Font.BOLD, 16.5f), NAVY);

            ctxt(g, "1:42", W / 2.0, 348, f(Font.BOLD, 100), WHITE);
            ctxt(g, "hours left at " + G_NAME[0], W / 2.0, 385, f(Font.PLAIN, 19), PALE);

            rr(g, PANEL, 28, 438, 334, 77, 26);
            txt(g, "Entered", 48, 470, f(Font.PLAIN, 16), PALE);
            txt(g, "9:15 AM", 48, 497, f(Font.BOLD, 21), WHITE);
            rtxt(g, "Ends", 342, 470, f(Font.PLAIN, 16), PALE);
            rtxt(g, "11:15 AM", 342, 497, f(Font.BOLD, 21), WHITE); 
        }
    }

    // =====================================================================
    // Login
    // =====================================================================
    static class RoundField extends JTextField {
        RoundField() {
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 18, 0, 18));
            setForeground(NAVY);
            setCaretColor(NAVY);
            setSelectionColor(PALE);
            setFont(f(Font.PLAIN, 18));
        }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = aa(g0);
            rr(g, WHITE, 0, 0, getWidth(), getHeight(), getHeight());
            g.dispose();
            super.paintComponent(g0);
        }
    }

    static class Login extends Screen {
        final RoundField name = new RoundField(), plate = new RoundField(), brandF = new RoundField();

        Login() {
            super(BLUE);
            RoundField[] fs = {name, plate, brandF};
            int[] ys = {202, 294, 386};
            for (int i = 0; i < 3; i++) {
                fs[i].putClientProperty("fs", 18f);
                fs[i].addActionListener(e -> submit());
                put(fs[i], 28, ys[i], 334, 52);
            }

            int[] xs = {28, 142, 256};
            for (int i = 0; i < 3; i++) {
                final int idx = i;
                put(new Clickable((g, w, h, hover) -> {
                    boolean on = vehicleIdx == idx;
                    rr(g, on ? YELLOW : new Color(255, 255, 255, 45), 0, 0, w, h, h);
                    boxTxt(g, VTYPES[idx], 0, 0, w, h, f(Font.BOLD, 16), on ? NAVY : WHITE);
                }, () -> { vehicleIdx = idx; Login.this.repaint(); }), xs[i], 478, 106, 48);
            }

            put(pill("Let's Park", WHITE, NAVY, null, 19, this::submit), 28, 700, 334, 56);
            put(pill("Back", null, WHITE, null, 18, () -> go("welcome")), 28, 770, 334, 36);
        }

        void submit() {
            String n = name.getText().trim(), p = plate.getText().trim(), b = brandF.getText().trim();
            if (n.isEmpty() || p.isEmpty() || b.isEmpty()) {
                loginError = "Please fill in every field.";
                repaint();
                return;
            }
            ownerName = n;
            plateNum = p;
            brand = b;
            loginError = null;
            go("home");
        }

        @Override void draw(Graphics2D g) {
            g.setColor(NAVY);
            g.fillRect(0, 0, W, H);
            txt(g, "Sign in", 28, 95, f(Font.BOLD, 34), WHITE);
            txt(g, "Enter your details to start parking.", 28, 130, f(Font.PLAIN, 17), PALE);
            txt(g, "Your name", 32, 192, f(Font.BOLD, 14), PALE);
            txt(g, "Plate number", 32, 284, f(Font.BOLD, 14), PALE);
            txt(g, "Car brand", 32, 376, f(Font.BOLD, 14), PALE);
            txt(g, "Vehicle type", 32, 468, f(Font.BOLD, 14), PALE);
            if (loginError != null) txt(g, loginError, 32, 562, f(Font.BOLD, 15), YELLOW);
        }
    }

    // =====================================================================
    // Receipt (same fields as the console receipt)
    // =====================================================================
    static class Receipt extends Screen {
        Receipt() {
            super(BLUE);
            put(pill("Continue", WHITE, NAVY, null, 19, () -> go("pass")), 28, 640, 334, 56);
            put(pill("View all records", null, WHITE, WHITE, 19, ParkEase::showRecords), 28, 708, 334, 56);
            put(backBtn("home"), 28, 8, 36, 36);
        }

        static void dash(Graphics2D g, double y) {
            g.setColor(SOFT);
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{4f, 4f}, 0f));
            g.draw(new Line2D.Double(52, y, 338, y));
        }

        static void row(Graphics2D g, String k, String v, double y) {
            txt(g, k, 52, y, f(Font.PLAIN, 16), GRAY);
            rtxt(g, v, 338, y, f(Font.BOLD, 16), NAVY);
        }

        @Override void draw(Graphics2D g) {
            g.setColor(BLUE);
            g.fillRect(0, 0, W, H);
            rr(g, WHITE, 28, 50, 334, 560, 36);
            ctxt(g, "RON PARKING COMPANY", W / 2.0, 100, f(Font.BOLD, 20), NAVY);
            Font track = f(Font.BOLD, 14).deriveFont(Map.of(TextAttribute.TRACKING, 0.12f));
            ctxt(g, "RECEIPT", W / 2.0, 124, track, GRAY);
            dash(g, 142);
            row(g, "Customer", ownerName, 176);
            row(g, "Plate Number", plateNum, 206);
            row(g, "Vehicle Brand", brand, 236);
            row(g, "Vehicle Type", bkType, 266);
            dash(g, 284);
            row(g, "Time In", bkIn, 312);
            row(g, "Time Out", bkOut, 342);
            row(g, "Duration", bkMinutes + " min", 372);
            row(g, "Billed Hours", bkHours + " hr(s)", 402);
            dash(g, 420);
            row(g, "Rate", bkRate + " per hour", 448);
            row(g, "Computation", bkRate + " x " + bkHours, 478);
            g.setColor(NAVY);
            g.fill(new Rectangle2D.Double(52, 496, 286, 2));
            txt(g, "TOTAL PAYMENT", 52, 540, f(Font.BOLD, 17), NAVY);
            rtxt(g, String.valueOf(bkTotal), 338, 542, f(Font.BOLD, 30), NAVY);
            ctxt(g, "Thank you for parking with us!", W / 2.0, 588, f(Font.PLAIN, 15), GRAY);
        }
    }

    /** Opens the administrator dashboard in a separate window. */
    static void openAdminDashboard() {
        SwingUtilities.invokeLater(() -> new AdminServer().start());
    }

    // =====================================================================
    // Frame
    // =====================================================================
    public ParkEase() {
        super("ParkEase");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        root.add(new Welcome(), "welcome");
        root.add(new Login(), "login");
        root.add(new Home(), "home");
        root.add(new MapScreen(), "map");
        root.add(new Reserve(), "reserve");
        root.add(new Pass(), "pass");
        root.add(new Timer(), "timer");
        root.add(new Receipt(), "receipt");
        setContentPane(root);

        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ESCAPE"), "home");
        root.getActionMap().put("home", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { go("home"); }
        });

        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("F11"), "fs");
        root.getActionMap().put("fs", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { toggleFullScreen(); }
        });

        setMinimumSize(new Dimension(W / 2, H / 2));
        setSize(W, H);
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
    }

    /** F11: toggle true full screen (no title bar). */
    private void toggleFullScreen() {
        GraphicsDevice dev = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        boolean on = dev.getFullScreenWindow() == this;
        if (on) dev.setFullScreenWindow(null);
        dispose();
        setUndecorated(!on);
        setVisible(true);
        if (on) setExtendedState(JFrame.MAXIMIZED_BOTH);
        else dev.setFullScreenWindow(this);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ParkEase().setVisible(true));
    }
    static Clickable backBtn(String target) {
        return new Clickable((g, w, h, hover) -> {
            rr(g, new Color(20, 40, 110, 20), 0, 3, w, h, w);        // soft shadow
            rr(g, WHITE, 0, 0, w, h - 2, w);
            if (hover) rr(g, new Color(23, 70, 214, 18), 0, 0, w, h - 2, w);
            double k = w / 48.0;                                      // scale chevron to button size
            g.setColor(NAVY);
            g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D p = new Path2D.Double();
            p.moveTo(w / 2.0 + 4 * k, (h - 2) / 2.0 - 9 * k);
            p.lineTo(w / 2.0 - 4 * k, (h - 2) / 2.0 - 1 * k);
            p.lineTo(w / 2.0 + 4 * k, (h - 2) / 2.0 + 7 * k);
            g.draw(p);
        }, () -> go(target));
    }

}

