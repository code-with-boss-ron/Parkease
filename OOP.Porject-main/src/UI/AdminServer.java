package UI;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class AdminServer extends ParkEase.Screen {

    public AdminServer() {
        super(ParkEase.BG, 900, 844);

        put(ParkEase.pill("Sign out", null, ParkEase.WHITE, ParkEase.WHITE, 14, () -> {
            ParkEase.isAdmin = false;
            ParkEase.adminUser = "";
            ParkEase.go("welcome");
        }), 790, 22, 70, 30);

        String[] navLabels = {"Dashboard", "Records", "Garages", "Settings"};
        int[] navKinds = {3, 2, 4, 0};
        int[] navYs = {240, 296, 352, 408};

        for (int i = 0; i < navLabels.length; i++) {
            final int idx = i;
            put(new ParkEase.Clickable((g, w, h, hover) -> {
                boolean active = (idx == 0);
                if (active) ParkEase.rr(g, new Color(0x1A3A8A), 0, 0, w, h, 12);
                else if (hover) ParkEase.rr(g, new Color(0x13316E), 0, 0, w, h, 12);

                ParkEase.icon(g, navKinds[idx], 20, h / 2.0,
                    active ? ParkEase.YELLOW : ParkEase.PALE);
                ParkEase.txt(g, navLabels[idx], 44, h / 2.0 + 6,
                    ParkEase.f(Font.BOLD, 15),
                    active ? ParkEase.WHITE : ParkEase.PALE);
            }, () -> {
                if (idx == 1) ParkEase.showRecordsDialog();
                else if (idx == 2) ParkEase.go("map");
                else if (idx == 3) JOptionPane.showMessageDialog(this, "Settings coming soon.");
            }), 16, navYs[i], 180, 44);
        }
    }

    @Override
    public void draw(Graphics2D g) {
        g.setColor(ParkEase.BG);
        g.fillRect(0, 0, W, H);

        ParkEase.rr(g, ParkEase.NAVY, 0, 0, W, 76, 0);
        ParkEase.txt(g, "ParkEase Admin", 24, 46, ParkEase.f(Font.BOLD, 20), ParkEase.WHITE);
        ParkEase.txt(g, ParkEase.adminUser.isEmpty() ? "admin" : ParkEase.adminUser, 24, 64,
            ParkEase.f(Font.PLAIN, 12), ParkEase.PALE);

        ParkEase.rr(g, ParkEase.NAVY, 0, 76, 212, H - 76, 0);
        ParkEase.ctxt(g, "MENU", 106, 220, ParkEase.f(Font.BOLD, 12), ParkEase.PALE);

        // Fetch the real records dynamically
        List<ParkEase.RecordEntry> records = ParkEase.getSavedRecords();
        
        // Compute stats
        int totalRecords = records.size();
        int activeRecords = records.size();
        int totalRevenue = 0;
        for (ParkEase.RecordEntry r : records) {
            try { totalRevenue += Integer.parseInt(r.total.replace("$", "").trim()); } catch (Exception ignored) {}
        }

        int cx = 240, cardW = 200, cardH = 100;
        drawStatCard(g, cx, 110, cardW, cardH, "Total", String.valueOf(totalRecords), ParkEase.YELLOW);
        drawStatCard(g, cx + cardW + 20, 110, cardW, cardH, "Active", String.valueOf(activeRecords), ParkEase.BLUE);
        drawStatCard(g, cx + (cardW + 20) * 2, 110, cardW, cardH, "Revenue", "$" + totalRevenue, ParkEase.CHIP);

        int tableX = 240, tableY = 280, tableW = 620;
        ParkEase.txt(g, "Recent bookings", tableX, tableY, ParkEase.f(Font.BOLD, 18), ParkEase.NAVY);
        
        // Table Header
        ParkEase.rr(g, ParkEase.NAVY, tableX, tableY + 18, tableW, 36, 8);
        ParkEase.txt(g, "Plate", tableX + 16, tableY + 42, ParkEase.f(Font.BOLD, 14), ParkEase.WHITE);
        ParkEase.txt(g, "Owner", tableX + 180, tableY + 42, ParkEase.f(Font.BOLD, 14), ParkEase.WHITE);
        ParkEase.rtxt(g, "Total", tableX + tableW - 16, tableY + 42, ParkEase.f(Font.BOLD, 14), ParkEase.WHITE);

        // Table Rows (display only the first 5 for the dashboard)
        int displayCount = Math.min(records.size(), 5);
        for (int i = 0; i < displayCount; i++) {
            ParkEase.RecordEntry row = records.get(i);
            int rowY = tableY + 54 + i * 40;
            ParkEase.rr(g, (i % 2 == 0) ? ParkEase.WHITE : ParkEase.LIGHT,
                tableX, rowY, tableW, 40, 0);
            ParkEase.txt(g, row.plate, tableX + 16, rowY + 26, ParkEase.f(Font.PLAIN, 15), ParkEase.NAVY);
            ParkEase.txt(g, row.owner, tableX + 180, rowY + 26, ParkEase.f(Font.PLAIN, 15), ParkEase.GRAY);
            ParkEase.rtxt(g, row.total, tableX + tableW - 16, rowY + 26, ParkEase.f(Font.BOLD, 15), ParkEase.NAVY);
        }
        
        if (displayCount == 0) {
            ParkEase.ctxt(g, "No records found.", tableX + tableW / 2.0, tableY + 90, ParkEase.f(Font.PLAIN, 14), ParkEase.GRAY);
        }

        ParkEase.ctxt(g, "All data is sample data for demo purposes.",
            W / 2.0, H - 30, ParkEase.f(Font.PLAIN, 14), ParkEase.GRAY);
    }

    private static void drawStatCard(Graphics2D g, int x, int y, int w, int h,
                                      String label, String value, Color accent) {
        ParkEase.rr(g, ParkEase.WHITE, x, y, w, h, 16);
        g.setColor(accent);
        g.fillRoundRect(x + 16, y + 16, 8, h - 32, 8, 8);
        ParkEase.txt(g, label, x + 32, y + 38, ParkEase.f(Font.PLAIN, 14), ParkEase.GRAY);
        ParkEase.txt(g, value, x + 32, y + 75, ParkEase.f(Font.BOLD, 26), ParkEase.NAVY);
    }
}