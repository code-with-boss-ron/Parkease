package UI;

import org.jxmapviewer.JXMapViewer;
import org.jxmapviewer.OSMTileFactoryInfo;
import org.jxmapviewer.input.PanMouseInputListener;
import org.jxmapviewer.input.ZoomMouseWheelListenerCursor;
import org.jxmapviewer.viewer.DefaultTileFactory;
import org.jxmapviewer.viewer.DefaultWaypoint;
import org.jxmapviewer.viewer.GeoPosition;
import org.jxmapviewer.viewer.Waypoint;
import org.jxmapviewer.viewer.WaypointPainter;

import FileHandling.RecordSystem;
import MODELS.Car;
import MODELS.Motorcycle;
import MODELS.Truck;
import SYSTEM.PlateNumber;
import Calculations.AdditionClass;

import javax.swing.*;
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

    // ---------- Navigation History ----------
    static String currentScreen = "welcome";
    static String previousScreen = "welcome";

    public static void go(String name) {
        if (currentScreen.equals(name)) return; // Don't push history if clicking the same screen
        previousScreen = currentScreen;
        currentScreen = name;
        cards.show(root, name);
        root.repaint();
    }

    static void goBack() {
        go(previousScreen);
    }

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

    /** Single source of truth for billing, shared by ParkEase and Main. */
    public static final class Billing {
        public final int minutes, hours, rate, total;
        public Billing(int minutes, int hours, int rate, int total) {
            this.minutes = minutes; this.hours = hours; this.rate = rate; this.total = total;
        }
        public static Billing compute(String timeIn, String timeOut, int rate) {
            int minutes = toMinutes(timeOut) - toMinutes(timeIn);
            if (minutes < 0) minutes += 24 * 60;          // handles parking past midnight
            int hours = (int) Math.ceil(minutes / 60.0);  // partial hours count as a full hour
            int total = new AdditionClass().GetTotalRate(rate, hours);
            return new Billing(minutes, hours, rate, total);
        }
    }

    public static int toMinutes(String time) {
        String[] parts = time.trim().split(":");
        int h = Integer.parseInt(parts[0]);
        int m = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
        return h * 60 + m;
    }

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
            bkMinutes = bkHours * 60;
            bkRate = bkHours > 0 ? bkTotal / bkHours : 0;
            bkIn  = r.length >= 8 ? r[6] : "--:--";
            bkOut = r.length >= 8 ? r[7] : "--:--";

            try {
                java.time.LocalDateTime end = java.time.LocalDate.now()
                        .atTime(java.time.LocalTime.parse(bkIn)).plusHours(bkHours);
                // If the reconstructed window is in the past, the session is over.
                bkEndAt = end.isBefore(java.time.LocalDateTime.now()) ? null : end;
            } catch (Exception ex) {
                bkEndAt = null;
            }

            // A loaded record only counts as "active" if its window is still open.
            booked = (bkEndAt != null);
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

    /** Records from parking_records.txt, newest first. */
    public static List<RecordEntry> getSavedRecords() {
        List<RecordEntry> records = new ArrayList<>();
        for (String[] r : RecordSystem.getAllRecords()) {
            records.add(0, new RecordEntry(r[0], r[1], "$" + r[5].trim()));
        }
        return records;
    }

    /** Total revenue across all saved records. */
    static int totalRevenue(List<RecordEntry> records) {
        int sum = 0;
        for (RecordEntry r : records) {
            try { sum += Integer.parseInt(r.total.replace("$", "").trim()); }
            catch (Exception ignored) {}
        }
        return sum;
    }

    public static void showRecordsDialog() {
        List<RecordEntry> records = getSavedRecords();
        int revenue = totalRevenue(records);

        JDialog dialog = new JDialog();
        dialog.setUndecorated(true);
        dialog.setBackground(new Color(0, 0, 0, 0));
        dialog.setModal(true);

        JPanel panel = new JPanel() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = aa(g0);
                int w = getWidth(), h = getHeight();
                rr(g, WHITE, 0, 0, w, h, 24);

                // header bar
                rr(g, NAVY, 0, 0, w, 56, 24);
                g.setColor(NAVY);
                g.fillRect(0, 28, w, 28);
                ctxt(g, "Saved Records", w / 2.0, 36, f(Font.BOLD, 18), WHITE);

                // Custom Back Button (top left)
                int backX = 24, backY = 16;
                Path2D backArrow = new Path2D.Double();
                backArrow.moveTo(backX + 14, backY + 4);
                backArrow.lineTo(backX + 6, backY + 12);
                backArrow.lineTo(backX + 14, backY + 20);
                g.setColor(WHITE);
                g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(backArrow);

                // stat strip: Bookings / Revenue / Active
                int tableX = 24, tableW = w - 48;
                int statY = 76;
                drawDialogStat(g, tableX, statY, (tableW - 24) / 3, 64,
                    "Total Bookings", String.valueOf(records.size()), YELLOW);
                drawDialogStat(g, tableX + (tableW - 24) / 3 + 12, statY, (tableW - 24) / 3, 64,
                    "Total Revenue", "$" + revenue, BLUE);
                drawDialogStat(g, tableX + ((tableW - 24) / 3 + 12) * 2, statY, (tableW - 24) / 3, 64,
                    "Active Now", String.valueOf(secondsLeft() > 0 ? 1 : 0), CHIP);

                // column header row
                int headY = statY + 80;
                rr(g, LIGHT, tableX, headY, tableW, 40, 8);
                txt(g, "Plate", tableX + 16, headY + 26, f(Font.BOLD, 13), GRAY);
                txt(g, "Owner", tableX + 130, headY + 26, f(Font.BOLD, 13), GRAY);
                rtxt(g, "Total", tableX + tableW - 16, headY + 26, f(Font.BOLD, 13), GRAY);

                // rows
                int rowH = 40;
                int rowsTop = headY + 40;
                // Leave enough room at the bottom for the revenue text and the button (approx 100px)
                int maxRows = Math.max(1, (h - rowsTop - 100) / rowH);
                int shown = Math.min(records.size(), maxRows);
                for (int i = 0; i < shown; i++) {
                    RecordEntry row = records.get(i);
                    int y = rowsTop + i * rowH;
                    ParkEase.rr(g, (i % 2 == 0) ? WHITE : LIGHT, tableX, y, tableW, rowH, 0);
                    txt(g, row.plate, tableX + 16, y + 26, f(Font.PLAIN, 14), NAVY);
                    txt(g, row.owner, tableX + 130, y + 26, f(Font.PLAIN, 14), GRAY);
                    rtxt(g, row.total, tableX + tableW - 16, y + 26, f(Font.BOLD, 14), NAVY);
                }

                // empty state
                if (shown == 0) {
                    ctxt(g, "No records found.", w / 2.0, rowsTop + 72, f(Font.PLAIN, 16), GRAY);
                    ctxt(g, "Book a parking session to see it here.", w / 2.0, rowsTop + 100,
                        f(Font.PLAIN, 13), GRAY);
                }

                // footer (Total Revenue row)
                int footY = h - 70; // moved up slightly to make room for button
                g.setColor(SOFT);
                g.fillRect(24, footY, w - 48, 1);
                txt(g, "Total revenue", 24, footY + 24, f(Font.BOLD, 15), NAVY);
                rtxt(g, "$" + revenue, w - 24, footY + 24, f(Font.BOLD, 18), NAVY);

                // Custom Close Button (painted directly onto the canvas)
                int btnW = 100, btnH = 40;
                int btnX = w - btnW - 24;
                int btnY = h - btnH - 20;
                rr(g, NAVY, btnX, btnY, btnW, btnH, 8);
                boxTxt(g, "Close", btnX, btnY, btnW, btnH, f(Font.BOLD, 15), WHITE);
            }
        };
        panel.setOpaque(false);
        panel.setLayout(null); // No layout manager, we handle clicks manually

        // Add a mouse listener for the custom buttons
        panel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int w = panel.getWidth(), h = panel.getHeight();
                
                // Check Back Button click
                int backX = 24, backY = 16, backSize = 24;
                Rectangle backRect = new Rectangle(backX, backY, backSize, backSize);
                if (backRect.contains(e.getPoint())) {
                    dialog.dispose();
                    return;
                }

                // Check Close Button click
                int btnW = 100, btnH = 40;
                int btnX = w - btnW - 24;
                int btnY = h - btnH - 20;
                Rectangle btnRect = new Rectangle(btnX, btnY, btnW, btnH);
                if (btnRect.contains(e.getPoint())) {
                    dialog.dispose();
                }
            }
        });

        // Change cursor to hand when hovering over the buttons
        panel.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int w = panel.getWidth(), h = panel.getHeight();
                
                int backX = 24, backY = 16, backSize = 24;
                Rectangle backRect = new Rectangle(backX, backY, backSize, backSize);

                int btnW = 100, btnH = 40;
                int btnX = w - btnW - 24;
                int btnY = h - btnH - 20;
                Rectangle btnRect = new Rectangle(btnX, btnY, btnW, btnH);
                
                if (backRect.contains(e.getPoint()) || btnRect.contains(e.getPoint())) {
                    panel.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                } else {
                    panel.setCursor(Cursor.getDefaultCursor());
                }
            }
        });

        dialog.add(panel);
        dialog.setSize(480, 600);
        dialog.setLocationRelativeTo(null);
        dialog.setVisible(true);
    }

    private static void drawDialogStat(Graphics2D g, int x, int y, int w, int h,
                                       String label, String value, Color accent) {
        rr(g, LIGHT, x, y, w, h, 12);
        g.setColor(accent);
        g.fillRoundRect(x + 12, y + 14, 6, h - 28, 6, 6);
        txt(g, label, x + 28, y + 26, f(Font.PLAIN, 12), GRAY);
        txt(g, value, x + 28, y + 50, f(Font.BOLD, 20), NAVY);
    }

    static final CardLayout cards = new CardLayout();
    static final JPanel root = new JPanel(cards);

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
            case 7:     // person (admin)
                g.draw(new Ellipse2D.Double(cx - 5, cy - 11, 10, 10));
                g.draw(new Arc2D.Double(cx - 10, cy + 2, 20, 18, 0, 180, Arc2D.OPEN));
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

    /**
     * Base class for every screen. The UI is designed on a 1280x800 desktop canvas.
     * It scales with the window, and any extra width or height becomes extra layout
     * space (W and H grow), so there are no black bars or phone-shaped cards.
     */
    public static abstract class Screen extends JPanel {
        public static final int BASE_W = 1280, BASE_H = 800;
        public final Color bg;
        public static final int PHONE_W = 390, PHONE_H = 844;
        protected int W = BASE_W, H = BASE_H;   // current size in design units
        protected boolean compact;              // true = phone layout (narrow or tall window)

        public Screen(Color bg) {
            this.bg = bg;
            setLayout(null);
            setBackground(bg);
            setPreferredSize(new Dimension(BASE_W, BASE_H));
        }

        private double measure() {
            if (getWidth() <= 0 || getHeight() <= 0) return 1;
            compact = getWidth() < 760 || getWidth() < getHeight() * 0.85;
            double s = Math.min(getWidth() / (double) (compact ? PHONE_W : BASE_W),
                                getHeight() / (double) (compact ? PHONE_H : BASE_H));
            W = (int) Math.ceil(getWidth() / s);
            H = (int) Math.ceil(getHeight() / s);
            return s;
        }

        /** Left edge of the centred phone column. */
        protected int col() { return (W - PHONE_W) / 2; }

        /** Position the buttons and fields here using W and H. */
        protected abstract void arrange();

        public abstract void draw(Graphics2D g);

        protected void place(JComponent c, int x, int y, int w, int h) {
            double s = measure();
            c.putClientProperty("d", new Rectangle(x, y, w, h));
            c.setBounds((int) Math.round(x * s), (int) Math.round(y * s),
                        (int) Math.round(w * s), (int) Math.round(h * s));
            Object fs = c.getClientProperty("fs");
            if (fs != null) c.setFont(c.getFont().deriveFont((float) ((Float) fs * s)));
        }

        @Override public void doLayout() {
            measure();
            arrange();
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = aa(g0);
            double s = measure();
            g.scale(s, s);
            g.setColor(bg);
            g.fillRect(0, 0, W, H);
            draw(g);
            g.dispose();
        }
    }

    // ---------- Shared pieces ----------
    static Clickable backButton(Runnable action) {
        return new Clickable((g, w, h, hover) -> {
            rr(g, hover ? PALE : WHITE, 0, 0, w, h, w);
            g.setColor(NAVY);
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D p = new Path2D.Double();
            p.moveTo(w * 0.60, h * 0.30);
            p.lineTo(w * 0.40, h * 0.50);
            p.lineTo(w * 0.60, h * 0.70);
            g.draw(p);
        }, action);
    }

    /** Parking-garage perspective lines centred on (cx, cy), running out to the panel corners. */
    static void garage(Graphics2D g, double cx, double cy, double left, double right, double bottom) {
        g.setColor(LINES);
        g.setStroke(new BasicStroke(1.5f));
        g.draw(new Rectangle2D.Double(cx - 180, cy - 170, 360, 340));
        g.draw(new Rectangle2D.Double(cx - 100, cy - 90, 200, 180));
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                g.draw(new Line2D.Double(cx + sx * 180, cy + sy * 170, cx + sx * 100, cy + sy * 90));
                g.draw(new Line2D.Double(cx + sx * 180, cy + sy * 170,
                        sx < 0 ? left : right, sy < 0 ? 0 : bottom));
            }
        }
    }

    static void logoTile(Graphics2D g, double cx, double cy) {
        rr(g, WHITE, cx - 60, cy - 60, 120, 120, 60);
        boxTxt(g, "P", cx - 60, cy - 60, 120, 120, f(Font.BOLD, 76), NAVY);
    }

    /** Navy left half used by the sign-in screens. */
    static void brandPanel(Graphics2D g, int pw, int h) {
        Shape old = g.getClip();
        g.clipRect(0, 0, pw, h);
        g.setColor(NAVY);
        g.fillRect(0, 0, pw, h);
        garage(g, pw / 2.0, h / 2.0, 0, pw, h);
        logoTile(g, pw / 2.0, h / 2.0);
        g.setClip(old);
    }

    /** Navy header used by the phone versions of the sign-in screens. */
    static void phoneHeader(Graphics2D g, int w, int x) {
        g.setColor(NAVY);
        g.fillRect(0, 0, w, 104);
        txt(g, "ParkEase", x + 84, 61, f(Font.BOLD, 26), WHITE);
    }

    /** Customer screens with the top navigation bar. */
    static abstract class AppScreen extends Screen {
        static final int BAR = 80;
        private final Clickable[] nav = new Clickable[4];

        AppScreen(Color bg, int active) {
            super(bg);
            nav[0] = navItem(3, "Home", active == 0, () -> go("home"));
            nav[1] = navItem(4, "Map", active == 1, () -> go("map"));
            nav[2] = navItem(5, "Pass", active == 2, () -> {
                if (booked) go("pass");
                else JOptionPane.showMessageDialog(this, "No active pass yet.", "Pass",
                    JOptionPane.INFORMATION_MESSAGE);
            });
            nav[3] = navItem(7, "Admin", false, () -> go(isAdmin ? "adminDashboard" : "admin"));
            for (Clickable c : nav) add(c);
        }

        int bar() { return compact ? 64 : BAR; }

        @Override protected void arrange() {
            for (int i = 0; i < nav.length; i++) {
                if (compact) place(nav[i], col() + 9 + i * 94, H - 70, 90, 64);
                else         place(nav[i], W - 550 + i * 130, 18, 120, 44);
            }
        }

        /** Call at the end of draw() so the bar sits above the content. */
        void drawBar(Graphics2D g) {
            g.setColor(NAVY);
            g.fillRect(0, 0, W, bar());
            if (compact) {
                txt(g, "ParkEase", col() + 20, 41, f(Font.BOLD, 24), WHITE);
                g.setColor(NAVY);               // text above changed the colour
                g.fillRect(0, H - 76, W, 76);
            } else {
                txt(g, "ParkEase", 40, 50, f(Font.BOLD, 28), WHITE);
            }
        }
    }

    static Clickable navItem(int kind, String label, boolean active, Runnable action) {
        return new Clickable((g, w, h, hover) -> {
            if (active || hover) rr(g, CHIP, 0, 0, w, h, h);
            Color c = active ? YELLOW : PALE;
            if (h > 50) {                       // phone bottom bar: icon above label
                icon(g, kind, w / 2.0, 22, c);
                ctxt(g, label, w / 2.0, 52, f(Font.BOLD, 14), c);
            } else {
                icon(g, kind, 30, h / 2.0, c);
                txt(g, label, 52, h / 2.0 + 6, f(Font.BOLD, 16), c);
            }
        }, action);
    }

    // =====================================================================
    // 1. Welcome
    // =====================================================================
    static class Welcome extends Screen {
        private final Clickable start = pill("Get started", WHITE, NAVY, null, 20, () -> go("login"));
        private final Clickable admin = pill("Admin sign in", null, WHITE, WHITE, 20, () -> go("admin"));

        Welcome() {
            super(NAVY);
            add(start);
            add(admin);
        }

        private int textX() { return W / 2 + 60; }
        private int top()   { return (H - BASE_H) / 2; }

        @Override protected void arrange() {
            if (compact) {
                place(start, col() + 28, H - 196, 334, 56);
                place(admin, col() + 28, H - 126, 334, 56);
                return;
            }
            place(start, textX(), top() + 520, 320, 60);
            place(admin, textX(), top() + 600, 320, 60);
        }

        @Override public void draw(Graphics2D g) {
            if (compact) { drawPhone(g); return; }
            double ax = W * 0.27, ay = H / 2.0 - 40;
            garage(g, ax, ay, 0, W * 0.56, H);
            logoTile(g, ax, ay);
            rr(g, CHIP, ax - 80, ay + 76, 160, 44, 44);
            g.setColor(YELLOW);
            g.fill(new Ellipse2D.Double(ax - 60, ay + 92, 12, 12));
            txt(g, "Live status", ax - 40, ay + 104, f(Font.BOLD, 16), YELLOW);

            txt(g, "ParkEase", 80, 100, f(Font.BOLD, 42), WHITE);

            int x = textX(), y = top();
            txt(g, "Find a spot before", x, y + 290, f(Font.BOLD, 54), WHITE);
            txt(g, "you arrive.", x, y + 355, f(Font.BOLD, 54), WHITE);
            txt(g, "Reserve covered parking, pay in the app", x, y + 420, f(Font.PLAIN, 22), PALE);
            txt(g, "and drive straight in.", x, y + 455, f(Font.PLAIN, 22), PALE);

            Path2D wave = new Path2D.Double();
            wave.moveTo(0, H - 80);
            wave.curveTo(W * 0.23, H - 150, W * 0.62, H, W, H - 120);
            wave.lineTo(W, H);
            wave.lineTo(0, H);
            wave.closePath();
            g.setColor(BLUE);
            g.fill(wave);
        }

        private void drawPhone(Graphics2D g) {
            int x = col(), mid = W / 2;
            garage(g, mid, 270, 0, W, 450);
            logoTile(g, mid, 270);
            rr(g, CHIP, mid - 80, 346, 160, 44, 44);
            g.setColor(YELLOW);
            g.fill(new Ellipse2D.Double(mid - 60, 362, 12, 12));
            txt(g, "Live status", mid - 40, 374, f(Font.BOLD, 16), YELLOW);
            txt(g, "ParkEase", x + 28, 62, f(Font.BOLD, 28), WHITE);
            g.setColor(NAVY);
            g.fillRect(0, 452, W, H - 452);
            txt(g, "Find a spot before", x + 28, H - 332, f(Font.BOLD, 34), WHITE);
            txt(g, "you arrive.", x + 28, H - 290, f(Font.BOLD, 34), WHITE);
            txt(g, "Reserve covered parking, pay in the app", x + 28, H - 252, f(Font.PLAIN, 17), PALE);
            txt(g, "and drive straight in.", x + 28, H - 228, f(Font.PLAIN, 17), PALE);
            g.setColor(BLUE);
            g.fillRect(0, H - 40, W, 40);
        }
    }

    // =====================================================================
    // 2. Home
    // =====================================================================
    static class Home extends AppScreen {
        private final Clickable search, extend, office, gym;
        private final Clickable[] actions = new Clickable[3];

        Home() {
            super(BG, 0);
            search = searchPill("Search a street or garage", () -> go("map"));
            extend = pill("Extend", WHITE, NAVY, null, 17, () -> go("reserve"));
            add(search);
            add(extend);
            String[] labels = {"Add time", "Find my car", "Receipts"};
            int[] kinds = {0, 1, 2};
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
                actions[i] = new Clickable((g, w, h, hover) -> {
                    rr(g, WHITE, 0, 0, w, h, 24);
                    if (hover) rr(g, new Color(23, 70, 214, 14), 0, 0, w, h, 24);
                    icon(g, k, w / 2.0, 34, BLUE);
                    ctxt(g, label, w / 2.0, 72, f(Font.BOLD, 16), NAVY);
                }, acts[i]);
                add(actions[i]);
            }
            office = savedRow("Office", "Harbor Street Lot", "$2.50", () -> { sel = 1; go("map"); });
            gym = savedRow("Gym", "Elm Avenue Deck", "$3", () -> go("map"));
            add(office);
            add(gym);
            // one timer for the countdown (never start timers inside draw)
            new javax.swing.Timer(1000, e -> { if (isShowing()) repaint(); }).start();
        }

        private int left() { return (W - 1180) / 2; }
        private int top()  { return (H - BASE_H) / 2; }

        @Override protected void arrange() {
            super.arrange();
            if (compact) {
                int c = col() + 20;
                place(search, c, 170, 350, 56);
                place(extend, c + 232, 358, 100, 44);
                for (int i = 0; i < 3; i++) place(actions[i], c + i * 119, 436, 112, 88);
                place(office, c, 574, 350, 72);
                place(gym, c, 656, 350, 72);
                return;
            }
            int x = left(), y = top();
            place(search, x, y + 200, 720, 60);
            place(extend, x + 576, y + 470, 120, 48);
            for (int i = 0; i < 3; i++) place(actions[i], x + i * 245, y + 568, 230, 96);
            place(office, x + 760, y + 200, 420, 72);
            place(gym, x + 760, y + 288, 420, 72);
        }

        static Clickable savedRow(String title, String sub, String price, Runnable action) {
            return new Clickable((g, w, h, hover) -> {
                rr(g, WHITE, 0, 0, w, h, 26);
                if (hover) rr(g, new Color(23, 70, 214, 12), 0, 0, w, h, 26);
                txt(g, title, 20, 31, f(Font.BOLD, 19), NAVY);
                txt(g, sub, 20, 55, f(Font.PLAIN, 16), GRAY);
                rtxt(g, "/hr", w - 20, 44, f(Font.PLAIN, 15), GRAY);
                int hrW = g.getFontMetrics(f(Font.PLAIN, 15)).stringWidth("/hr");
                rtxt(g, price, w - 20 - hrW, 44, f(Font.BOLD, 22), NAVY);
            }, action);
        }

        @Override public void draw(Graphics2D g) {
            if (compact) { drawPhone(g); return; }
            int x = left(), y = top();
            txt(g, ownerName.isEmpty() ? "Good morning" : "Good morning, " + ownerName, x, y + 130, f(Font.PLAIN, 18), GRAY);
            txt(g, "Looking for a parking spot today?", x, y + 175, f(Font.BOLD, 36), NAVY);

            rr(g, BLUE, x, y + 284, 720, 260, 36);
            boolean active = secondsLeft() > 0;
            Font chipF = f(Font.BOLD, 15);
            String chipText = active ? "Parked now" : "No vehicle parked";
            int chipW = g.getFontMetrics(chipF).stringWidth(chipText) + 44;
            rr(g, CHIP, x + 28, y + 310, chipW, 30, 30);
            g.setColor(YELLOW);
            g.fill(new Ellipse2D.Double(x + 40, y + 321, 9, 9));
            txt(g, chipText, x + 56, y + 331, chipF, YELLOW);

            txt(g, G_NAME[0], x + 28, y + 390, f(Font.BOLD, 30), WHITE);
            txt(g, "Level 2 · Bay 14", x + 28, y + 420, f(Font.PLAIN, 17), PALE);

            String time = countdown();
            txt(g, time, x + 28, y + 510, f(Font.BOLD, 62), YELLOW);
            int tw = g.getFontMetrics(f(Font.BOLD, 62)).stringWidth(time);
            txt(g, "left", x + 28 + tw + 10, y + 510, f(Font.PLAIN, 18), PALE);

            txt(g, "Saved places", x + 760, y + 175, f(Font.BOLD, 24), NAVY);
            drawBar(g);
        }

        private void drawPhone(Graphics2D g) {
            int x = col() + 20;
            txt(g, ownerName.isEmpty() ? "Good morning" : "Good morning, " + ownerName, x, 96, f(Font.PLAIN, 16), GRAY);
            txt(g, "Looking for a parking", x, 126, f(Font.BOLD, 26), NAVY);
            txt(g, "spot today?", x, 156, f(Font.BOLD, 26), NAVY);
            rr(g, BLUE, x, 238, 350, 182, 30);
            String chipText = secondsLeft() > 0 ? "Parked now" : "No vehicle parked";
            Font chipF = f(Font.BOLD, 15);
            rr(g, CHIP, x + 20, 254, g.getFontMetrics(chipF).stringWidth(chipText) + 44, 30, 30);
            g.setColor(YELLOW);
            g.fill(new Ellipse2D.Double(x + 32, 265, 9, 9));
            txt(g, chipText, x + 48, 275, chipF, YELLOW);
            txt(g, G_NAME[0], x + 20, 318, f(Font.BOLD, 25), WHITE);
            txt(g, "Level 2 \u00B7 Bay 14", x + 20, 342, f(Font.PLAIN, 16), PALE);
            String time = countdown();
            txt(g, time, x + 20, 398, f(Font.BOLD, 40), YELLOW);
            int tw = g.getFontMetrics(f(Font.BOLD, 40)).stringWidth(time);
            txt(g, "left", x + 20 + tw + 8, 398, f(Font.PLAIN, 16), PALE);
            txt(g, "Saved places", x, 558, f(Font.BOLD, 21), NAVY);
            drawBar(g);
        }
    }

    // =====================================================================
    // 3. Map
    // =====================================================================
    static class MapScreen extends AppScreen {
        static final int SIDE = 460;
        private final Clickable search, reserve, back;
        private final Clickable[] garages = new Clickable[2];

                static final GeoPosition[] G_POS = {
            new GeoPosition(14.1080, 121.1410),   // Central Garage (edit these)
            new GeoPosition(14.1105, 121.1445)    // Harbor Street Lot
        };
        final JXMapViewer map = new JXMapViewer();

        void setupMap() {
            System.setProperty("http.agent", "ParkEaseSchoolProject/1.0"); // OSM rejects default Java agent
            map.setTileFactory(new DefaultTileFactory(new OSMTileFactoryInfo()));
            map.setZoom(3);
            map.setAddressLocation(G_POS[0]);

            javax.swing.event.MouseInputListener pan = new PanMouseInputListener(map);
            map.addMouseListener(pan);
            map.addMouseMotionListener(pan);
            map.addMouseWheelListener(new ZoomMouseWheelListenerCursor(map));

            WaypointPainter<Waypoint> wp = new WaypointPainter<>();
            wp.setWaypoints(new java.util.HashSet<Waypoint>(java.util.Arrays.asList(
                new DefaultWaypoint(G_POS[0]), new DefaultWaypoint(G_POS[1]))));
            wp.setRenderer((g, viewer, w) -> {
                java.awt.geom.Point2D p = viewer.getTileFactory().geoToPixel(w.getPosition(), viewer.getZoom());
                int i = (w.getPosition().equals(G_POS[0])) ? 0 : 1;
                String s = rate(G_RATE[i]) + "/hr";
                int tw = g.getFontMetrics(f(Font.BOLD, 17)).stringWidth(s) + 24;
                tag(g, s, (int) p.getX() - tw / 2, (int) p.getY() - 46, tw, sel == i);
                g.setColor(NAVY);
                g.fill(new Ellipse2D.Double(p.getX() - 5, p.getY() - 5, 10, 10));
            });
            map.setOverlayPainter(wp);

            // click a price tag to select that garage
            map.addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) {
                    Rectangle vb = map.getViewportBounds();
                    for (int i = 0; i < 2; i++) {
                        java.awt.geom.Point2D p = map.getTileFactory().geoToPixel(G_POS[i], map.getZoom());
                        double sx = p.getX() - vb.x, sy = p.getY() - vb.y;
                        if (Math.abs(e.getX() - sx) < 45 && e.getY() > sy - 50 && e.getY() < sy + 6) {
                            sel = i;
                            map.repaint();
                            MapScreen.this.repaint();
                        }
                    }
                }
            });
        }

        MapScreen() {
            super(MAP, 1);
            setupMap();
            add(map);
            back = backButton(() -> goBack()); // Use dynamic history back
            add(back);
            
            search = searchPill("Where are you headed?", () ->
                JOptionPane.showInputDialog(this, "Where are you headed?", "Search", JOptionPane.PLAIN_MESSAGE));
            add(search);
            for (int i = 0; i < 2; i++) {
                final int idx = i;
                garages[i] = new Clickable((g, w, h, hover) -> {
                    boolean on = sel == idx;
                    rr(g, on ? LIGHT : WHITE, 0, 0, w, h, 26);
                    rrStroke(g, on ? BLUE : SOFT, 2f, 0, 0, w, h, 26);
                    txt(g, G_NAME[idx], 18, 36, f(Font.BOLD, 20), NAVY);
                    txt(g, G_SUB[idx], 18, 62, f(Font.PLAIN, 16), GRAY);
                    rtxt(g, "/hr", w - 18, 48, f(Font.PLAIN, 15), GRAY);
                    int hrW = g.getFontMetrics(f(Font.PLAIN, 15)).stringWidth("/hr");
                    rtxt(g, rate(G_RATE[idx]), w - 18 - hrW, 48, f(Font.BOLD, 27), NAVY);
                }, () -> { sel = idx; map.setAddressLocation(G_POS[idx]); map.repaint(); MapScreen.this.repaint(); });
                add(garages[i]);
            }
            reserve = pill(() -> "Reserve " + G_NAME[sel], BLUE, WHITE, null, 19, () -> go("reserve"));
            add(reserve);
        }

        @Override protected void arrange() {
            super.arrange();
            map.setVisible(!compact);
            if (compact) {
                int c = col() + 20;
                place(back, c, 82, 48, 48);
                place(search, c, 80, 350, 56);
                place(garages[0], c, 466, 350, 80);
                place(garages[1], c, 558, 350, 80);
                place(reserve, c, H - 144, 350, 54);
                return;
            }
            place(back, 32, BAR + 20, 48, 48);
            place(search, 100, BAR + 28, SIDE - 132, 60);
            place(garages[0], 32, BAR + 160, SIDE - 64, 80);
            place(garages[1], 32, BAR + 254, SIDE - 64, 80);
            place(reserve, 32, H - 92, SIDE - 64, 56);
            place(map, SIDE, BAR, W - SIDE, H - BAR);
        }

        static void tag(Graphics2D g, String s, int x, int y, int w, boolean selected) {
            rr(g, selected ? YELLOW : BLUE, x, y, w, 40, 16);
            boxTxt(g, s, x, y, w, 40, f(Font.BOLD, 17), selected ? NAVY : WHITE);
        }

        /** Roads filling the area from (x0, top) to (w, h). */
        static void roads(Graphics2D g, int x0, int top, int w, int h) {
            int mw = w - x0, mh = h - top;
            g.setColor(WHITE);
            g.fillRect(x0 + (int) (mw * 0.28), top, 20, mh);
            g.fillRect(x0 + (int) (mw * 0.74), top, 14, mh);
            g.fillRect(x0, top + (int) (mh * 0.30), mw, 20);
            g.setStroke(new BasicStroke(20f));
            g.draw(new Line2D.Double(x0, top + mh * 0.76, w, top + mh * 0.58));
        }

        @Override public void draw(Graphics2D g) {
            if (compact) {
                roads(g, 0, bar(), W, 400);
                int x = col();
                tag(g, rate(G_RATE[0]) + "/hr", x + 80, 180, 72, sel == 0);
                tag(g, rate(G_RATE[1]), x + 250, 254, 73, sel == 1);
                tag(g, "$5", x + 40, 320, 47, false);
                rr(g, WHITE, 0, 396, W, H, 44);
                txt(g, "Nearby garages", x + 20, 446, f(Font.BOLD, 21), NAVY);
                drawBar(g);
                return;
            }

            g.setColor(WHITE);
            g.fillRect(0, BAR, SIDE, H - BAR);
            txt(g, "Nearby garages", 32, BAR + 136, f(Font.BOLD, 22), NAVY);
            drawBar(g);
        }
    }

    // =====================================================================
    // 4. Reserve
    // =====================================================================
    static class Reserve extends AppScreen {
        static final int SIDE = 560;
        private final Clickable back, confirm;
        private final Clickable[] durations = new Clickable[4];

        Reserve() {
            super(MAP, 1);
            back = backButton(() -> goBack());
            add(back);
            for (int i = 0; i < 4; i++) {
                final int idx = i;
                durations[i] = new Clickable((g, w, h, hover) -> {
                    boolean on = durIdx == idx;
                    rr(g, on ? BLUE : LIGHT, 0, 0, w, h, 24);
                    if (hover && !on) rr(g, new Color(23, 70, 214, 18), 0, 0, w, h, 24);
                    boxTxt(g, DUR_LABEL[idx], 0, 0, w, h, f(Font.BOLD, 16.5f), on ? WHITE : NAVY);
                }, () -> { durIdx = idx; Reserve.this.repaint(); });
                add(durations[i]);
            }
            confirm = pill(() -> "Reserve · $" + currentTotal(), YELLOW, NAVY, null, 19, ParkEase::book);
            add(confirm);
        }

        @Override protected void arrange() {
            super.arrange();

            if (compact) {
                int c = col() + 20;
                place(back, c, 78, 48, 48);
                for (int i = 0; i < 4; i++) place(durations[i], c + i * 89, 392, 83, 48);
                place(confirm, c, H - 144, 350, 54);
                return;
            }
            place(back, 40, BAR + 24, 48, 48);
            for (int i = 0; i < 4; i++) place(durations[i], 40 + i * 122, BAR + 232, 114, 52);
            place(confirm, 40, H - 96, SIDE - 80, 60);
        }

        @Override public void draw(Graphics2D g) {
            if (compact) { drawPhone(g); return; }
            MapScreen.roads(g, SIDE, BAR, W, H);
            MapScreen.tag(g, rate(G_RATE[sel]) + "/hr",
                SIDE + (int) ((W - SIDE) * 0.28) - 26, BAR + (int) ((H - BAR) * 0.30) - 40, 72, true);

            g.setColor(WHITE);
            g.fillRect(0, BAR, SIDE, H - BAR);
            g.setColor(SOFT);                       // ring so the white back button shows
            g.fill(new Ellipse2D.Double(38, BAR + 22, 52, 52));
            txt(g, G_NAME[sel], 40, BAR + 130, f(Font.BOLD, 32), NAVY);
            txt(g, G_SUB[sel] + " · " + G_FREE[sel] + " spots free", 40, BAR + 162, f(Font.PLAIN, 17), GRAY);
            txt(g, "How long?", 40, BAR + 214, f(Font.BOLD, 18), NAVY);

            int y = BAR + 312, r = SIDE - 64;
            rr(g, LIGHT, 40, y, SIDE - 80, 150, 26);
            int hrs = hoursSel(), rt = currentRate(), tot = currentTotal();
            txt(g, hrs + (hrs == 1 ? " hour" : " hours") + " × $" + rt, 64, y + 40, f(Font.PLAIN, 17), NAVY);
            rtxt(g, "$" + tot, r, y + 40, f(Font.BOLD, 17), NAVY);
            txt(g, "Vehicle", 64, y + 72, f(Font.PLAIN, 17), NAVY);
            rtxt(g, VTYPES[vehicleIdx], r, y + 72, f(Font.BOLD, 17), NAVY);
            g.setColor(SOFT);
            g.fillRect(64, y + 90, r - 64, 2);
            txt(g, "Total", 64, y + 126, f(Font.BOLD, 22), NAVY);
            rtxt(g, "$" + tot, r, y + 126, f(Font.BOLD, 22), NAVY);
            drawBar(g);
        }

        private void drawPhone(Graphics2D g) {
            int x = col() + 20, r = x + 334;
            MapScreen.roads(g, 0, bar(), W, 270);
            MapScreen.tag(g, rate(G_RATE[sel]) + "/hr", x + 150, 130, 72, true);
            rr(g, WHITE, 0, 256, W, H, 44);
            txt(g, G_NAME[sel], x, 310, f(Font.BOLD, 28), NAVY);
            txt(g, G_SUB[sel] + " \u00B7 " + G_FREE[sel] + " spots free", x, 338, f(Font.PLAIN, 16), GRAY);
            txt(g, "How long?", x, 378, f(Font.BOLD, 18), NAVY);
            rr(g, LIGHT, x, 460, 350, 140, 26);
            int hrs = hoursSel(), rt = currentRate(), tot = currentTotal();
            txt(g, hrs + (hrs == 1 ? " hour" : " hours") + " \u00D7 $" + rt, x + 16, 496, f(Font.PLAIN, 17), NAVY);
            rtxt(g, "$" + tot, r, 496, f(Font.BOLD, 17), NAVY);
            txt(g, "Vehicle", x + 16, 526, f(Font.PLAIN, 17), NAVY);
            rtxt(g, VTYPES[vehicleIdx], r, 526, f(Font.BOLD, 17), NAVY);
            g.setColor(SOFT);
            g.fillRect(x + 16, 544, 318, 2);
            txt(g, "Total", x + 16, 580, f(Font.BOLD, 21), NAVY);
            rtxt(g, "$" + tot, r, 580, f(Font.BOLD, 21), NAVY);
            drawBar(g);
        }
    }

    // =====================================================================
    // 5. Pass
    // =====================================================================
    static class Pass extends Screen {
        private final Clickable open, extend, home;

        Pass() {
            super(BLUE);
            open = pill("Open gate", WHITE, NAVY, null, 19, () ->
                JOptionPane.showMessageDialog(this, "Gate opening… drive straight in!", "Open gate",
                    JOptionPane.INFORMATION_MESSAGE));
            extend = pill("Extend time", null, WHITE, WHITE, 19, () -> go("reserve"));
            home = pill("Back to home", null, WHITE, null, 17, () -> go("home"));
            add(open);
            add(extend);
            add(home);
        }

        private int left() { return (W - 1040) / 2; }
        private int top()  { return (H - BASE_H) / 2; }

        @Override protected void arrange() {
            if (compact) {
                place(open, col() + 28, H - 196, 334, 56);
                place(extend, col() + 28, H - 128, 334, 56);
                place(home, col() + 28, H - 58, 334, 36);
                return;
            }
            place(open, left(), top() + 410, 360, 60);
            place(extend, left(), top() + 486, 360, 60);
            place(home, left(), top() + 562, 360, 40);
        }

        @Override public void draw(Graphics2D g) {
            if (compact) {
                int c = col();
                txt(g, "You\u2019re all set", c + 28, 90, f(Font.BOLD, 34), WHITE);
                txt(g, "Show this pass at the gate or tap to open it.", c + 28, 126, f(Font.PLAIN, 16), PALE);
                Graphics2D p = (Graphics2D) g.create();
                p.translate(c, 0);
                card(p);
                p.dispose();
                return;
            }
            int x = left(), y = top();
            txt(g, "You’re all set", x, y + 300, f(Font.BOLD, 48), WHITE);
            txt(g, "Show this pass at the gate or tap to open it.", x, y + 345, f(Font.PLAIN, 19), PALE);

            Graphics2D c = (Graphics2D) g.create();
            c.translate(x + 606, y + 168);
            c.scale(1.3, 1.3);
            c.translate(-28, -170);
            card(c);
            c.dispose();
        }

        private void card(Graphics2D g) {
            rr(g, WHITE, 28, 170, 334, 357, 36);
            Font track = f(Font.BOLD, 14).deriveFont(Map.of(TextAttribute.TRACKING, 0.12f));
            txt(g, "LEVEL · SPOT", 52, 215, track, GRAY);
            rr(g, YELLOW, 273, 194, 65, 30, 30);
            boxTxt(g, "Active", 273, 194, 65, 30, f(Font.BOLD, 15), NAVY);
            txt(g, "B2 · 14", 52, 298, f(Font.BOLD, 78), NAVY);
            g.setColor(SOFT);
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{4f, 4f}, 0f));
            g.draw(new Line2D.Double(52, 328, 338, 328));
            String[][] rows = {{"Garage", G_NAME[sel]}, {"Time", booked ? bkIn + " – " + bkOut : "2:00 – 5:00 PM"},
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
        private final Clickable extend, walk, home;

        Timer() {
            super(NAVY);
            extend = pill("Extend time", WHITE, NAVY, null, 19, () -> go("reserve"));
            walk = pill("Walk me to my car", null, WHITE, WHITE, 18, () ->
                JOptionPane.showMessageDialog(this, "Head to Level 2, Bay 14.\nTake the elevator to B2 and turn left.",
                    "Walk me to my car", JOptionPane.INFORMATION_MESSAGE));
            home = pill("Back to home", null, WHITE, null, 17, () -> go("home"));
            add(extend);
            add(walk);
            add(home);
        }

        private int sideX() { return W / 2 + 140; }
        private int top()   { return (H - BASE_H) / 2; }

        @Override protected void arrange() {
            if (compact) {
                place(extend, col() + 28, H - 168, 334, 56);
                place(walk, col() + 28, H - 102, 334, 48);
                place(home, col() + 28, H - 46, 334, 36);
                return;
            }
            place(extend, sideX(), top() + 400, 360, 60);
            place(walk, sideX(), top() + 476, 360, 60);
            place(home, sideX(), top() + 552, 360, 40);
        }

        @Override public void draw(Graphics2D g) {
            double cx = compact ? W / 2.0 : W * 0.33, cy = compact ? 320 : H / 2.0;
            garage(g, cx, cy, 0, compact ? W : W * 0.66, compact ? 540 : H);
            txt(g, "ParkEase", compact ? col() + 28 : 80, compact ? 62 : 100, f(Font.BOLD, compact ? 28 : 34), WHITE);
            rr(g, YELLOW, cx - 80, cy - 150, 160, 40, 40);
            boxTxt(g, "Level 2 · Bay 14", cx - 80, cy - 150, 160, 40, f(Font.BOLD, 17), NAVY);
            g.setColor(NAVY);
            g.fill(new Rectangle2D.Double(cx - 140, cy - 92, 280, 184));
            ctxt(g, "1:42", cx, cy + 30, f(Font.BOLD, 110), WHITE);
            ctxt(g, "hours left at " + G_NAME[0], cx, cy + 135, f(Font.PLAIN, 19), PALE);

            int x = compact ? col() + 15 : sideX(), y = compact ? H - 280 : top() + 276;
            rr(g, PANEL, x, y, 360, 90, 26);
            txt(g, "Entered", x + 24, y + 36, f(Font.PLAIN, 16), PALE);
            txt(g, "9:15 AM", x + 24, y + 68, f(Font.BOLD, 23), WHITE);
            rtxt(g, "Ends", x + 336, y + 36, f(Font.PLAIN, 16), PALE);
            rtxt(g, "11:15 AM", x + 336, y + 68, f(Font.BOLD, 23), WHITE);
        }
    }

    // =====================================================================
    // 7. Login (customer)
    // =====================================================================
    static void fieldStyle(JTextField t) {
        t.setOpaque(false);
        t.setBorder(BorderFactory.createEmptyBorder(0, 18, 0, 18));
        t.setForeground(NAVY);
        t.setCaretColor(NAVY);
        t.setSelectionColor(PALE);
        t.setFont(f(Font.PLAIN, 18));
        t.putClientProperty("fs", 18f);
        t.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) { t.repaint(); }
            public void focusLost(FocusEvent e)   { t.repaint(); }
        });
    }

    static void fieldBackground(Graphics g0, JComponent c) {
        Graphics2D g = aa(g0);
        rr(g, LIGHT, 0, 0, c.getWidth(), c.getHeight(), 20);
        rrStroke(g, c.hasFocus() ? BLUE : new Color(0x7D8BB5), c.hasFocus() ? 2.5f : 1f,
                 0, 0, c.getWidth(), c.getHeight(), 20);
        g.dispose();
    }

    static class RoundField extends JTextField {
        RoundField() { fieldStyle(this); }
        @Override protected void paintComponent(Graphics g0) {
            fieldBackground(g0, this);
            super.paintComponent(g0);
        }
    }

    static class RoundPasswordField extends JPasswordField {
        RoundPasswordField() { fieldStyle(this); }
        @Override protected void paintComponent(Graphics g0) {
            fieldBackground(g0, this);
            super.paintComponent(g0);
        }
    }

    static class Login extends Screen {
        final RoundField name = new RoundField(), plate = new RoundField(), brandF = new RoundField();
        private final Clickable[] types = new Clickable[3];
        private final Clickable go_, back;

        Login() {
            super(WHITE);
            for (RoundField field : new RoundField[]{name, plate, brandF}) {
                field.addActionListener(e -> submit());
                add(field);
            }
            for (int i = 0; i < 3; i++) {
                final int idx = i;
                types[i] = new Clickable((g, w, h, hover) -> {
                    boolean on = vehicleIdx == idx;
                    rr(g, on ? YELLOW : (hover ? SOFT : LIGHT), 0, 0, w, h, h);
                    boxTxt(g, VTYPES[idx], 0, 0, w, h, f(Font.BOLD, 16), NAVY);
                }, () -> { vehicleIdx = idx; Login.this.repaint(); });
                add(types[i]);
            }
            go_ = pill("Let's Park", NAVY, WHITE, null, 19, this::submit);
            back = backButton(() -> goBack());
            add(go_);
            add(back);
        }

        private int formX() { return W / 2 + (W / 2 - 420) / 2; }
        private int top()   { return (H - BASE_H) / 2; }

        @Override protected void arrange() {
            if (compact) {
                int c = col() + 24;
                place(name, c, 232, 342, 50);
                place(plate, c, 318, 342, 50);
                place(brandF, c, 404, 342, 50);
                for (int i = 0; i < 3; i++) place(types[i], c + i * 117, 490, 108, 46);
                place(go_, c, 592, 342, 56);
                place(back, col() + 20, 26, 52, 52);
                return;
            }
            int x = formX(), y = top();
            place(name, x, y + 214, 420, 54);
            place(plate, x, y + 310, 420, 54);
            place(brandF, x, y + 406, 420, 54);
            for (int i = 0; i < 3; i++) place(types[i], x + i * 143, y + 502, 134, 48);
            place(go_, x, y + 604, 420, 60);
            place(back, 40, 36, 52, 52);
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
            loadLastRecord(p);      // restore this plate's last saved booking
            go("home");
        }

        @Override public void draw(Graphics2D g) {
            if (compact) {
                int c = col() + 24;
                phoneHeader(g, W, col());
                txt(g, "Sign in", c, 160, f(Font.BOLD, 32), NAVY);
                txt(g, "Enter your details to start parking.", c, 190, f(Font.PLAIN, 16), GRAY);
                txt(g, "Your name", c, 222, f(Font.BOLD, 14), GRAY);
                txt(g, "Plate number", c, 308, f(Font.BOLD, 14), GRAY);
                txt(g, "Car brand", c, 394, f(Font.BOLD, 14), GRAY);
                txt(g, "Vehicle type", c, 480, f(Font.BOLD, 14), GRAY);
                if (loginError != null) txt(g, loginError, c, 570, f(Font.BOLD, 15), RED);
                return;
            }
            brandPanel(g, W / 2, H);
            txt(g, "ParkEase", 112, 72, f(Font.BOLD, 30), WHITE);
            int x = formX(), y = top();
            txt(g, "Sign in", x, y + 130, f(Font.BOLD, 40), NAVY);
            txt(g, "Enter your details to start parking.", x, y + 166, f(Font.PLAIN, 17), GRAY);
            txt(g, "Your name", x, y + 204, f(Font.BOLD, 14), GRAY);
            txt(g, "Plate number", x, y + 300, f(Font.BOLD, 14), GRAY);
            txt(g, "Car brand", x, y + 396, f(Font.BOLD, 14), GRAY);
            txt(g, "Vehicle type", x, y + 492, f(Font.BOLD, 14), GRAY);
            if (loginError != null) txt(g, loginError, x, y + 584, f(Font.BOLD, 15), RED);
        }
    }

    // =====================================================================
    // 8. Admin Login
    // =====================================================================
    static class AdminLogin extends Screen {
        final RoundField user = new RoundField();
        final RoundPasswordField pass = new RoundPasswordField();
        private final Clickable signIn, back, customer;

        AdminLogin() {
            super(WHITE);
            user.addActionListener(e -> submit());
            pass.addActionListener(e -> submit());
            signIn = pill("Sign in", NAVY, WHITE, null, 20, this::submit);
            back = backButton(() -> goBack());
            customer = new Clickable((g, w, h, hover) -> {
                if (hover) rr(g, LIGHT, 0, 0, w, h, h);
                boxTxt(g, "Continue as customer", 0, 0, w, h, f(Font.BOLD, 17), NAVY);
            }, () -> go("login"));
            add(user);
            add(pass);
            add(signIn);
            add(back);
            add(customer);
        }

        private int formX() { return W / 2 + (W / 2 - 420) / 2; }
        private int top()   { return (H - BASE_H) / 2; }

        @Override protected void arrange() {
            if (compact) {
                int c = col() + 24;
                place(user, c, 248, 342, 54);
                place(pass, c, 348, 342, 54);
                place(signIn, c, 460, 342, 58);
                place(customer, c + 31, 536, 280, 44);
                place(back, col() + 20, 26, 52, 52);
                return;
            }
            int x = formX(), y = top();
            place(user, x, y + 270, 420, 58);
            place(pass, x, y + 374, 420, 58);
            place(signIn, x, y + 488, 420, 62);
            place(customer, x + 70, y + 574, 280, 44);
            place(back, 40, 36, 52, 52);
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
            user.setText("");   // don't leave credentials filled in after sign out
            pass.setText("");
            go("adminDashboard");
        }

        @Override public void draw(Graphics2D g) {
            if (compact) {
                int c = col() + 24;
                phoneHeader(g, W, col());
                rr(g, CHIP, col() + 238, 37, 92, 30, 30);
                boxTxt(g, "ADMIN", col() + 238, 37, 92, 30, f(Font.BOLD, 14), YELLOW);
                txt(g, "Admin sign in", c, 184, f(Font.BOLD, 32), NAVY);
                txt(g, "Username", c, 236, f(Font.BOLD, 15), GRAY);
                txt(g, "Password", c, 336, f(Font.BOLD, 15), GRAY);
                if (adminError != null) txt(g, adminError, c, 434, f(Font.BOLD, 14), RED);
                ctxt(g, "Restricted area \u00B7 authorized staff only", W / 2.0, H - 32, f(Font.PLAIN, 14), GRAY);
                return;
            }
            brandPanel(g, W / 2, H);
            txt(g, "ParkEase", 112, 72, f(Font.BOLD, 30), WHITE);
            rr(g, CHIP, 270, 48, 92, 30, 30);
            boxTxt(g, "ADMIN", 270, 48, 92, 30, f(Font.BOLD, 14), YELLOW);
            ctxt(g, "Restricted area · authorized staff only", W / 4.0, H - 40, f(Font.PLAIN, 15), PALE);

            int x = formX(), y = top();
            txt(g, "Admin sign in", x, y + 200, f(Font.BOLD, 40), NAVY);
            txt(g, "Username", x, y + 258, f(Font.BOLD, 15), GRAY);
            txt(g, "Password", x, y + 362, f(Font.BOLD, 15), GRAY);
            if (adminError != null) txt(g, adminError, x, y + 464, f(Font.BOLD, 14), RED);
        }
    }

    // =====================================================================
    // 9. Receipt
    // =====================================================================
    static class Receipt extends Screen {
        private final Clickable next, all;

        Receipt() {
            super(BLUE);
            next = pill("Continue", WHITE, NAVY, null, 19, () -> go("pass"));
            all = pill("View all records", null, WHITE, WHITE, 19, ParkEase::showRecordsDialog);
            add(next);
            add(all);
        }

        private int left() { return (W - 1040) / 2; }
        private int top()  { return (H - BASE_H) / 2; }

        @Override protected void arrange() {
            if (compact) {
                place(next, col() + 28, H - 190, 334, 56);
                place(all, col() + 28, H - 122, 334, 56);
                return;
            }
            place(next, left(), top() + 410, 360, 60);
            place(all, left(), top() + 486, 360, 60);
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
            if (compact) {
                Graphics2D p = (Graphics2D) g.create();
                p.translate(col(), -8);
                card(p);
                p.dispose();
                return;
            }
            int x = left(), y = top();
            txt(g, "Booking saved", x, y + 340, f(Font.BOLD, 48), WHITE);
            txt(g, "Your receipt is ready.", x, y + 380, f(Font.PLAIN, 19), PALE);

            Graphics2D c = (Graphics2D) g.create();
            c.translate(x + 606, y + 64);
            c.scale(1.2, 1.2);
            c.translate(-28, -50);
            card(c);
            c.dispose();
        }

        private void card(Graphics2D g) {
            rr(g, WHITE, 28, 50, 334, 560, 36);
            double mid = 195;
            ctxt(g, "RON PARKING COMPANY", mid, 100, f(Font.BOLD, 20), NAVY);
            Font track = f(Font.BOLD, 14).deriveFont(Map.of(TextAttribute.TRACKING, 0.12f));
            ctxt(g, "RECEIPT", mid, 124, track, GRAY);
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
            ctxt(g, "Thank you for parking with us!", mid, 588, f(Font.PLAIN, 15), GRAY);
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
        setMinimumSize(new Dimension(360, 640));
        setSize(Screen.BASE_W, Screen.BASE_H);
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