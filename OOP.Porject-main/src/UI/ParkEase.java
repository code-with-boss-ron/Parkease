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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class ParkEase extends JFrame {

    // ---------- Design tokens ----------
    public static final int W = 390, H = 844;
    public static final Color NAVY   = new Color(0x0A2370);
    public static final Color BLUE   = new Color(0x1746D6);
    public static final Color YELLOW = new Color(0xFFC72C);
    public static final Color BG     = new Color(0xF1F5FD);
    public static final Color MAP    = new Color(0xDCE5F7);
    public static final Color GRAY   = new Color(0x5A6380);
    public static final Color LINES  = new Color(0x2F55D0);
    public static final Color CHIP   = new Color(0x0F2D8A);
    public static final Color PANEL  = new Color(0x102E8C);
    public static final Color LIGHT  = new Color(0xEFF3FD);
    public static final Color SOFT   = new Color(0xE0E8F8);
    public static final Color PALE   = new Color(0xDCE6FF);
    public static final Color WHITE  = Color.WHITE;
    public static final Color RED    = new Color(0xC0392B);

    // ---------- App state ----------
    static final String[] G_NAME = {"Central Garage", "Harbor Street Lot"};
    static final String[] G_SUB  = {"Covered \u00B7 2 min walk", "Open air \u00B7 5 min walk"};
    static final double[] G_RATE = {4.00, 2.50};
    static final int[]    G_FREE = {38, 21};
    static int sel = 0;
    static final int[] DUR = {1, 2, 4, 0};
    static final String[] DUR_LABEL = {"1 hr", "2 hrs", "4 hrs", "All day"};
    static int durIdx = 1;

    static final String[] VTYPES = {"Car", "Motorcycle", "Truck"};
    static String ownerName = "", plateNum = "", brand = "", loginError = null;
    static int vehicleIdx = 0;
    static boolean booked = false;
    static String bkIn = "--:--", bkOut = "--:--", bkType = "Car";
    static int bkMinutes, bkHours, bkRate, bkTotal;

    public static boolean isAdmin = false;
    public static String adminUser = "", adminPass = "", adminError = null;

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
            bkEndAt = java.time.LocalDateTime.now().plusHours(hours);
            bkMinutes = hours * 60;
            bkHours = hours;
            bkRate = rate;
            bkTotal = total;
            bkType = v.getVehicleType();
            RecordSystem.saveRecord(ownerName, plateNum, brand, bkType, hours, total, bkIn, bkOut);
            booked = true;
            go("receipt");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null, "Could not save booking: " + ex.getMessage(),
                "ParkEase", JOptionPane.ERROR_MESSAGE);
        }
    }

        static java.time.LocalDateTime bkEndAt = null;   // when the booking ends

    static long secondsLeft() {
        if (!booked || bkEndAt == null) return 0;
        long s = java.time.Duration.between(java.time.LocalDateTime.now(), bkEndAt).getSeconds();
        return Math.max(0, s);
    }

    static String countdown() {
        long s = secondsLeft();
        return String.format("%d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60);
    }
    

    
        /** Restores the last saved booking for this plate so Receipts works after a restart. */
    static void loadLastRecord(String plate) {
        System.out.println("Reading: " + new java.io.File("parking_records.txt").getAbsolutePath());
        booked = false;
        String[] r = RecordSystem.getLastRecord(plate);
        if (r == null) return;
        try {
            bkType = r[3];
            bkHours = Integer.parseInt(r[4]);
            bkTotal = Integer.parseInt(r[5]);
            bkEndAt = java.time.LocalDate.now().atTime(java.time.LocalTime.parse(bkIn)).plusHours(bkHours);
            bkMinutes = bkHours * 60;
            bkRate = bkHours > 0 ? bkTotal / bkHours : 0;
            bkIn  = r.length >= 8 ? r[6] : "--:--";
            bkOut = r.length >= 8 ? r[7] : "--:--";

            try {
                bkEndAt = java.time.LocalDate.now().atTime(java.time.LocalTime.parse(bkIn)).plusHours(bkHours);
                } 
            catch (Exception ex) {
                bkEndAt = null;
            }

            booked = true;
        } catch (NumberFormatException e) {
            booked = false;
        }
    }

    public static class RecordEntry {
        public final String owner, plate, total;
        public RecordEntry(String owner, String plate, String total) {
            this.owner = owner;
            this.plate = plate;
            this.total = total;
        }
    }

    public static List<RecordEntry> getSavedRecords() {
        List<RecordEntry> records = new ArrayList<>();
        PrintStream old = System.out;
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(bo, true));
            RecordSystem.showRecords();
        } catch (Exception ex) {
            bo.reset();
        } finally {
            System.setOut(old);
        }

        String text = bo.toString().trim();
        if (text.isEmpty() || text.toLowerCase().contains("no records")) return records;

        String[] lines = text.split("\n");
        String currentPlate = "", currentOwner = "", currentTotal = "";

        for (String raw : lines) {
            String line = raw.trim();
            if (line.startsWith("Plate Number:")) {
                currentPlate = line.substring("Plate Number:".length()).trim();
            } else if (line.startsWith("Customer:")) {
                currentOwner = line.substring("Customer:".length()).trim();
            } else if (line.startsWith("TOTAL PAYMENT:")) {
                currentTotal = line.substring("TOTAL PAYMENT:".length()).trim();
                if (currentTotal.isEmpty()) currentTotal = "$0";
                else if (!currentTotal.startsWith("$")) currentTotal = "$" + currentTotal;
                records.add(new RecordEntry(currentOwner, currentPlate, currentTotal));
                currentOwner = "";
                currentPlate = "";
                currentTotal = "";
            }
        }
        return records;
    }

    public static void showRecordsDialog() {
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
        if (text.isEmpty()) text = "No records yet.";

        JDialog dialog = new JDialog();
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));

        JPanel panel = new JPanel() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = aa(g0);
                rr(g, WHITE, 0, 0, getWidth(), getHeight(), 24);
                rr(g, NAVY, 0, 0, getWidth(), 56, 24);
                g.setColor(NAVY);
                g.fillRect(0, 28, getWidth(), 28);
                ctxt(g, "Saved Records", getWidth() / 2.0, 36, f(Font.BOLD, 18), WHITE);
            }
        };
        panel.setLayout(new BorderLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(56, 20, 20, 20));

        JTextArea area = new JTextArea(text, 16, 40);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        area.setBackground(LIGHT);
        area.setForeground(NAVY);
        area.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        panel.add(scroll, BorderLayout.CENTER);

        JButton close = new JButton("Close");
        close.setFont(f(Font.BOLD, 15));
        close.setForeground(WHITE);
        close.setBackground(NAVY);
        close.setFocusPainted(false);
        close.setBorder(BorderFactory.createEmptyBorder(10, 24, 10, 24));
        close.addActionListener(e -> dialog.dispose());

        JPanel btnWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnWrap.setOpaque(false);
        btnWrap.add(close);
        panel.add(btnWrap, BorderLayout.SOUTH);

        dialog.add(panel);
        dialog.pack();
        dialog.setSize(450, 500);
        dialog.setLocationRelativeTo(null);
        dialog.setVisible(true);
    }

    static final CardLayout cards = new CardLayout();
    static final JPanel root = new JPanel(cards);

    public static void go(String name) {
        cards.show(root, name);
        root.repaint();
    }

    static String money(double v) { return String.format("$%.2f", v); }
    static String rate(double v)  { return v == Math.rint(v) ? "$" + (int) v : money(v); }

    public static Font f(int style, float size) {
        return new Font("SansSerif", style, (int) size).deriveFont(style, size);
    }

    public static Graphics2D aa(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g;
    }

    public static void rr(Graphics2D g, Color c, double x, double y, double w, double h, double arc) {
        g.setColor(c);
        g.fill(new RoundRectangle2D.Double(x, y, w, h, arc, arc));
    }

    public static void rrStroke(Graphics2D g, Color c, float sw, double x, double y, double w, double h, double arc) {
        g.setColor(c);
        g.setStroke(new BasicStroke(sw));
        g.draw(new RoundRectangle2D.Double(x + sw / 2, y + sw / 2, w - sw, h - sw, arc, arc));
    }

    public static void txt(Graphics2D g, String s, double x, double y, Font f, Color c) {
        g.setFont(f);
        g.setColor(c);
        g.drawString(s, (float) x, (float) y);
    }

    public static void rtxt(Graphics2D g, String s, double rightX, double y, Font f, Color c) {
        int w = g.getFontMetrics(f).stringWidth(s);
        txt(g, s, rightX - w, y, f, c);
    }

    public static void ctxt(Graphics2D g, String s, double cx, double y, Font f, Color c) {
        int w = g.getFontMetrics(f).stringWidth(s);
        txt(g, s, cx - w / 2.0, y, f, c);
    }

    public static void boxTxt(Graphics2D g, String s, double x, double y, double w, double h, Font f, Color c) {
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

    public static void icon(Graphics2D g, int kind, double cx, double cy, Color c) {
        g.setColor(c);
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (kind) {
            case 0:
                g.draw(new Ellipse2D.Double(cx - 11, cy - 11, 22, 22));
                g.draw(new Line2D.Double(cx, cy - 6, cx, cy));
                g.draw(new Line2D.Double(cx, cy, cx + 4, cy + 3));
                break;
            case 1: {
                Path2D p = new Path2D.Double();
                p.moveTo(cx, cy - 12);
                p.lineTo(cx + 10, cy + 11);
                p.lineTo(cx, cy + 6);
                p.lineTo(cx - 10, cy + 11);
                p.closePath();
                g.draw(p);
                break;
            }
            case 2:
                g.draw(new RoundRectangle2D.Double(cx - 8, cy - 11, 16, 22, 4, 4));
                g.draw(new Line2D.Double(cx - 4, cy - 4, cx + 4, cy - 4));
                g.draw(new Line2D.Double(cx - 4, cy + 1, cx + 4, cy + 1));
                break;
            case 3: {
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
            case 4:
                g.draw(new Ellipse2D.Double(cx - 10, cy - 12, 20, 20));
                g.draw(new Ellipse2D.Double(cx - 3.5, cy - 5.5, 7, 7));
                g.draw(new Line2D.Double(cx - 5, cy + 6, cx, cy + 12));
                g.draw(new Line2D.Double(cx + 5, cy + 6, cx, cy + 12));
                break;
            case 5:
                g.draw(new RoundRectangle2D.Double(cx - 12, cy - 8, 24, 16, 8, 8));
                g.draw(new RoundRectangle2D.Double(cx - 6, cy - 3, 12, 6, 4, 4));
                break;
            default:
                g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Ellipse2D.Double(cx - 8, cy - 8, 15, 15));
                g.draw(new Line2D.Double(cx + 4, cy + 4, cx + 9, cy + 9));
        }
    }

    public interface Painter { void paint(Graphics2D g, int w, int h, boolean hover); }

    public static class Clickable extends JComponent {
        final Painter painter;
        boolean hover;

        public Clickable(Painter painter, Runnable action) {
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

    public interface Supplier { String get(); }

    public static Clickable pill(Supplier text, Color bg, Color fg, Color border, float size, Runnable action) {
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

    public static Clickable pill(String text, Color bg, Color fg, Color border, float size, Runnable action) {
        return pill(() -> text, bg, fg, border, size, action);
    }

    static Clickable searchPill(String hint, Runnable action) {
        return new Clickable((g, w, h, hover) -> {
            rr(g, new Color(20, 40, 110, 18), 0, 4, w, h - 2, h);
            rr(g, WHITE, 0, 0, w, h - 4, h);
            icon(g, 6, 31, (h - 4) / 2.0 - 1, NAVY);
            txt(g, hint, 56, (h - 4) / 2.0 + 6, f(Font.PLAIN, 17), GRAY);
        }, action);
    }

    public static class ScaleLayout implements LayoutManager {
        public void addLayoutComponent(String n, Component c) {}
        public void removeLayoutComponent(Component c) {}
        public Dimension preferredLayoutSize(Container p) { return p.getPreferredSize(); }
        public Dimension minimumLayoutSize(Container p) { return new Dimension(p.getPreferredSize().width / 2, p.getPreferredSize().height / 2); }
        public void layoutContainer(Container p) {
            int baseW = p.getPreferredSize().width;
            int baseH = p.getPreferredSize().height;
            double s = Math.min(p.getWidth() / (double) baseW, p.getHeight() / (double) baseH);
            double ox = (p.getWidth() - baseW * s) / 2.0, oy = (p.getHeight() - baseH * s) / 2.0;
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

    public static abstract class Screen extends JPanel {
        public final Color bg;
        public final int W, H;

        public Screen(Color bg) {
            this(bg, ParkEase.W, ParkEase.H);
        }

        public Screen(Color bg, int w, int h) {
            this.bg = bg;
            this.W = w;
            this.H = h;
            setLayout(new ScaleLayout());
            setBackground(bg);
            setPreferredSize(new Dimension(w, h));
        }

        public abstract void draw(Graphics2D g);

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
                g.fill(new RoundRectangle2D.Double(ox - grow, oy - grow + 8 * s,
                        W * s + grow * 2, H * s + grow * 2, (44 * s) + grow, (44 * s) + grow));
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

        public <T extends JComponent> T put(T c, int x, int y, int w, int h) {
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
    // 1. Welcome (RESPONSIVE DESKTOP HERO)
    // =====================================================================
    static class Welcome extends Screen {
        Welcome() {
            super(NAVY, 1280, 800);
            
            put(pill("Get started", WHITE, NAVY, null, 20, () -> go("login")), 740, 540, 320, 60);
            put(pill("Admin sign in", null, WHITE, WHITE, 20, () -> go("admin")), 740, 620, 320, 60);
        }
        
        @Override public void draw(Graphics2D g) {
            g.setColor(NAVY);
            g.fillRect(0, 0, W, H);
            
            g.setColor(LINES);
            g.setStroke(new BasicStroke(1.5f));
            
            g.draw(new Rectangle2D.Double(180, 150, 360, 340));
            g.draw(new Rectangle2D.Double(260, 230, 200, 180));
            
            g.draw(new Line2D.Double(180, 150, 260, 230));
            g.draw(new Line2D.Double(540, 150, 460, 230));
            g.draw(new Line2D.Double(260, 410, 180, 490));
            g.draw(new Line2D.Double(460, 410, 540, 490));
            
            g.draw(new Line2D.Double(180, 150, 0, 0));
            g.draw(new Line2D.Double(540, 150, 800, 0));
            g.draw(new Line2D.Double(180, 490, 0, 800));
            g.draw(new Line2D.Double(540, 490, 800, 800));

            txt(g, "ParkEase", 80, 100, f(Font.BOLD, 42), WHITE);
            
            rr(g, WHITE, 300, 250, 120, 120, 60);
            boxTxt(g, "P", 300, 250, 120, 120, f(Font.BOLD, 76), NAVY);
            
            rr(g, CHIP, 280, 390, 160, 44, 44);
            g.setColor(YELLOW);
            g.fill(new Ellipse2D.Double(300, 406, 12, 12));
            txt(g, "Live status", 320, 420, f(Font.BOLD, 16), YELLOW);

            txt(g, "Find a spot before", 740, 300, f(Font.BOLD, 52), WHITE);
            txt(g, "you arrive.", 740, 360, f(Font.BOLD, 52), WHITE);
            
            txt(g, "Reserve covered parking, pay in the app", 740, 430, f(Font.PLAIN, 22), PALE);
            txt(g, "and drive straight in.", 740, 465, f(Font.PLAIN, 22), PALE);

            Path2D wave = new Path2D.Double();
            wave.moveTo(0, 720);
            wave.curveTo(300, 650, 800, 800, 1280, 680);
            wave.lineTo(1280, 800);
            wave.lineTo(0, 800);
            wave.closePath();
            g.setColor(BLUE);
            g.fill(wave);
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
                () -> {
                    if (booked) go("timer");
                    else JOptionPane.showMessageDialog(this,
                        "You have no active parking session.", "Find my car",
                        JOptionPane.INFORMATION_MESSAGE);
                },
                () -> {
                    if (booked) go("receipt");
                    else JOptionPane.showMessageDialog(this, "No receipts yet.", "Receipts",
                        JOptionPane.INFORMATION_MESSAGE);
                }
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
            put(navItem(5, "Pass", false, () -> {
                if (booked) go("pass");
                else JOptionPane.showMessageDialog(this, "No active pass yet.", "Pass",
                    JOptionPane.INFORMATION_MESSAGE);
            }), 260, 765, 130, 60);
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
        @Override public void draw(Graphics2D g) {
            g.setColor(BG);
            g.fillRect(0, 0, W, H);
            txt(g, ownerName.isEmpty() ? "Good morning" : "Good morning, " + ownerName, 20, 73, f(Font.PLAIN, 16), GRAY);
            txt(g, "Looking for a Parking spot", 20, 111, f(Font.BOLD, 25), NAVY);
            txt(g, "today?", 20, 146, f(Font.BOLD, 31), NAVY);
            rr(g, BLUE, 20, 238, 350, 195, 30);
            boolean active = secondsLeft() > 0;
            Font chipF = f(Font.BOLD, 15);
            String chipText = active ? "Parked now" : "No vehicle parked";
            int chipW = g.getFontMetrics(chipF).stringWidth(chipText) + 44;
            rr(g, CHIP, 40, 258, chipW, 30, 30);
            g.setColor(YELLOW);
            g.fill(new Ellipse2D.Double(52, 269, 9, 9));
            txt(g, chipText, 68, 279, chipF, YELLOW);

            txt(g, G_NAME[0], 40, 326, f(Font.BOLD, 26), WHITE);
            txt(g, "Level 2 \u00B7 Bay 14", 40, 349, f(Font.PLAIN, 16), PALE);

            String left = countdown();
            txt(g, left, 40, 407, f(Font.BOLD, 48), YELLOW);
            int tw = g.getFontMetrics(f(Font.BOLD, 48)).stringWidth(left);
            txt(g, "left", 40 + tw + 8, 407, f(Font.PLAIN, 16), PALE);
            txt(g, "Saved places", 20, 558, f(Font.BOLD, 22), NAVY);
            rr(g, WHITE, 0, 760, W, 140, 48);
            new javax.swing.Timer(1000, e -> repaint()).start();
        }
    }

    // =====================================================================
    // 3. Map
    // =====================================================================
    static class MapScreen extends Screen {
        MapScreen() {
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
            }, () -> go("home")), 20, 62, 48, 48);

            put(searchPill("Where are you headed?", () ->
                JOptionPane.showInputDialog(this, "Where are you headed?", "Search", JOptionPane.PLAIN_MESSAGE)), 80, 56, 290, 60);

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
        @Override public void draw(Graphics2D g) {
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
        @Override public void draw(Graphics2D g) {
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
    // 5. Pass
    // =====================================================================
    static class Pass extends Screen {
        Pass() {
            super(BLUE);
            put(pill("Open gate", WHITE, NAVY, null, 19, () ->
                JOptionPane.showMessageDialog(this, "Gate opening\u2026 drive straight in!", "Open gate",
                    JOptionPane.INFORMATION_MESSAGE)), 28, 680, 334, 56);
            put(pill("Extend time", null, WHITE, WHITE, 19, () -> go("reserve")), 28, 748, 334, 56);
            put(pill("Back to home", null, WHITE, null, 17, () -> go("home")), 28, 812, 334, 28);
        }
        @Override public void draw(Graphics2D g) {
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
            put(pill("Back to home", null, WHITE, null, 17, () -> go("home")), 28, 812, 334, 28);
        }
        @Override public void draw(Graphics2D g) {
            g.setColor(NAVY);
            g.fillRect(0, 0, W, H);
            tunnel(g);
            txt(g, "ParkEase", 28, 82, f(Font.BOLD, 26), WHITE);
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
    // 7. Login (customer)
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
        @Override public void draw(Graphics2D g) {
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
    // 8. Admin Login
    // =====================================================================
    static class AdminLogin extends Screen {
        final RoundField user = new RoundField();
        final JPasswordField pass = new JPasswordField();
        AdminLogin() {
            super(NAVY);
            user.setOpaque(true);
            user.setBackground(LIGHT);
            user.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(SOFT, 1, true),
                BorderFactory.createEmptyBorder(0, 16, 0, 16)));
            user.putClientProperty("fs", 18f);
            user.addActionListener(e -> submit());
            put(user, 60, 306, 270, 48);
            pass.setOpaque(true);
            pass.setBackground(LIGHT);
            pass.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(SOFT, 1, true),
                BorderFactory.createEmptyBorder(0, 16, 0, 16)));
            pass.setForeground(NAVY);
            pass.setCaretColor(NAVY);
            pass.setSelectionColor(PALE);
            pass.setFont(f(Font.PLAIN, 18));
            pass.putClientProperty("fs", 18f);
            pass.addActionListener(e -> submit());
            put(pass, 60, 394, 270, 48);
            put(pill("Sign in", NAVY, WHITE, null, 19, this::submit), 60, 490, 270, 52);
            put(new Clickable((g, w, h, hover) -> { }, () -> go("welcome")), 16, 20, 48, 48);
            put(pill("Continue as customer", null, PALE, null, 15, () -> go("login")),
                55, 700, 280, 36);
        }
        void submit() {
            String u = user.getText().trim();
            String p = new String(pass.getPassword()).trim();
            if (u.isEmpty() || p.isEmpty()) {
                adminError = "Enter your admin username and password.";
                repaint();
                return;
            }
            if (!u.equalsIgnoreCase("admin") || !p.equals("admin123")) {
                adminError = "Invalid admin credentials.";
                repaint();
                return;
            }
            adminUser = u;
            adminError = null;
            isAdmin = true;
            go("adminDashboard");
        }
        @Override public void draw(Graphics2D g) {
            g.setColor(NAVY);
            g.fillRect(0, 0, W, H);
            int bx = 16, by = 20, bs = 48;
            rr(g, WHITE, bx, by, bs, bs, bs);
            g.setColor(NAVY);
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D arrow = new Path2D.Double();
            arrow.moveTo(bx + bs * 0.62, by + bs * 0.28);
            arrow.lineTo(bx + bs * 0.38, by + bs * 0.50);
            arrow.lineTo(bx + bs * 0.62, by + bs * 0.72);
            g.draw(arrow);
            txt(g, "ParkEase", 76, 52, f(Font.BOLD, 22), WHITE);
            rr(g, CHIP, 196, 34, 84, 26, 26);
            ctxt(g, "ADMIN", 238, 52, f(Font.BOLD, 13), YELLOW);
            rr(g, WHITE, 40, 200, 310, 400, 28);
            rr(g, NAVY, 40, 200, 310, 56, 28);
            g.setColor(NAVY);
            g.fillRect(40, 228, 310, 28);
            ctxt(g, "Admin sign in", W / 2.0, 236, f(Font.BOLD, 20), WHITE);
            txt(g, "Username", 60, 296, f(Font.BOLD, 13), GRAY);
            txt(g, "Password", 60, 384, f(Font.BOLD, 13), GRAY);
            if (adminError != null)
                ctxt(g, adminError, W / 2.0, 570, f(Font.BOLD, 13), RED);
            ctxt(g, "Restricted area \u00B7 authorized staff only",
                 W / 2.0, 640, f(Font.PLAIN, 13), PALE);
        }
    }

    // =====================================================================
    // 9. Receipt
    // =====================================================================
    static class Receipt extends Screen {
        Receipt() {
            super(BLUE);
            put(pill("Continue", WHITE, NAVY, null, 19, () -> go("pass")), 28, 640, 334, 56);
            put(pill("View all records", null, WHITE, WHITE, 19, ParkEase::showRecordsDialog), 28, 708, 334, 56);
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
        @Override public void draw(Graphics2D g) {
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

    // =====================================================================
    // Frame
    // =====================================================================
    public ParkEase() {
        super("ParkEase");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        root.add(new Welcome(), "welcome");
        root.add(new AdminLogin(), "admin");
        root.add(new AdminServer(), "adminDashboard");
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
}