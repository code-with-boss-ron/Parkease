package UI;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class AdminServer extends ParkEase.Screen {

    public AdminServer() {
        super(ParkEase.BG, 1280, 800);

        String[] navLabels = {"Dashboard", "Records", "Garages", "Settings"};
        int[] navKinds = {3, 2, 4, 0};
        int[] navYs = {200, 260, 320, 380};

        for (int i = 0; i < navLabels.length; i++) {
            final int idx = i;
            put(new ParkEase.Clickable((g, w, h, hover) -> {
                boolean active = (idx == 0);
                if (active) ParkEase.rr(g, new Color(0x1A3A8A), 0, 0, w, h, 12);
                else if (hover) ParkEase.rr(g, new Color(0x13316E), 0, 0, w, h, 12);

                ParkEase.icon(g, navKinds[idx], 30, h / 2.0, active ? ParkEase.YELLOW : ParkEase.PALE);
                ParkEase.txt(g, navLabels[idx], 60, h / 2.0 + 6, ParkEase.f(Font.BOLD, 15),
                    active ? ParkEase.WHITE : ParkEase.PALE);
            }, () -> {
                if (idx == 1) ParkEase.showRecordsDialog();
                else if (idx == 2) JOptionPane.showMessageDialog(this,
                    "Garage management coming soon.", "Garages", JOptionPane.INFORMATION_MESSAGE);
                else if (idx == 3) JOptionPane.showMessageDialog(this,
                    "Settings coming soon.", "Settings", JOptionPane.INFORMATION_MESSAGE);
            }), 20, navYs[i], 220, 48);
        }

        put(ParkEase.pill("Sign out", null, ParkEase.WHITE, ParkEase.WHITE, 14, () -> {
            ParkEase.isAdmin = false;
            ParkEase.adminUser = "";
            ParkEase.booked = false;
            ParkEase.go("welcome");
        }), 1140, 26, 110, 36);
    }

    @Override
    public void draw(Graphics2D g) {
        int w = W, h = H;
        
        g.setColor(ParkEase.BG);
        g.fillRect(0, 0, w, h);

        ParkEase.rr(g, ParkEase.NAVY, 0, 0, w, 88, 0);
        ParkEase.txt(g, "ParkEase Admin", 280, 46, ParkEase.f(Font.BOLD, 24), ParkEase.WHITE);
        ParkEase.txt(g, ParkEase.adminUser.isEmpty() ? "admin" : ParkEase.adminUser, 
            1020, 50, ParkEase.f(Font.PLAIN, 14), ParkEase.PALE);

        ParkEase.rr(g, new Color(0x081C5A), 0, 0, 260, h, 0);
        ParkEase.rr(g, ParkEase.NAVY, 0, 0, 260, 88, 0);
        ParkEase.txt(g, "ParkEase", 32, 50, ParkEase.f(Font.BOLD, 26), ParkEase.WHITE);
        ParkEase.rr(g, ParkEase.CHIP, 32, 104, 196, 1, 0); 
        ParkEase.txt(g, "MENU", 32, 160, ParkEase.f(Font.BOLD, 12), ParkEase.PALE);

        List<ParkEase.RecordEntry> records = ParkEase.getSavedRecords();
        int totalRecords = records.size();
        int totalRevenue = 0;
        for (ParkEase.RecordEntry r : records) {
            try { totalRevenue += Integer.parseInt(r.total.replace("$", "").trim()); } 
            catch (Exception ignored) {}
        }

        int contentX = 300;
        int availableW = w - contentX - 24;
        int cardGap = 24;
        
        int cardW = (availableW - (cardGap * 2)) / 3;
        int cardH = 120;
        
        drawStatCard(g, contentX, 130, cardW, cardH, "Total Bookings", String.valueOf(totalRecords), ParkEase.YELLOW);
        drawStatCard(g, contentX + cardW + cardGap, 130, cardW, cardH, "Total Revenue", "$" + totalRevenue, ParkEase.BLUE);
        drawStatCard(g, contentX + (cardW + cardGap) * 2, 130, cardW, cardH, "Active Now", String.valueOf(ParkEase.booked ? 1 : 0), ParkEase.CHIP);

        int tableX = contentX, tableY = 300, tableW = availableW;
        ParkEase.txt(g, "Recent bookings", tableX, tableY, ParkEase.f(Font.BOLD, 22), ParkEase.NAVY);

        ParkEase.rr(g, ParkEase.NAVY, tableX, tableY + 20, tableW, 48, 8);
        ParkEase.txt(g, "Plate Number", tableX + 24, tableY + 50, ParkEase.f(Font.BOLD, 14), ParkEase.WHITE);
        ParkEase.txt(g, "Owner Name", tableX + 250, tableY + 50, ParkEase.f(Font.BOLD, 14), ParkEase.WHITE);
        ParkEase.rtxt(g, "Total", tableX + tableW - 24, tableY + 50, ParkEase.f(Font.BOLD, 14), ParkEase.WHITE);

        int displayCount = Math.min(records.size(), 8);
        for (int i = 0; i < displayCount; i++) {
            ParkEase.RecordEntry row = records.get(i);
            int rowY = tableY + 68 + i * 52;
            
            ParkEase.rr(g, (i % 2 == 0) ? ParkEase.WHITE : ParkEase.LIGHT, tableX, rowY, tableW, 52, 0);
            ParkEase.txt(g, row.plate, tableX + 24, rowY + 31, ParkEase.f(Font.PLAIN, 15), ParkEase.NAVY);
            ParkEase.txt(g, row.owner, tableX + 250, rowY + 31, ParkEase.f(Font.PLAIN, 15), ParkEase.GRAY);
            ParkEase.rtxt(g, row.total, tableX + tableW - 24, rowY + 31, ParkEase.f(Font.BOLD, 15), ParkEase.NAVY);
        }

        if (displayCount == 0) {
            ParkEase.rr(g, ParkEase.WHITE, tableX, tableY + 68, tableW, 100, 0);
            ParkEase.ctxt(g, "No records found.", tableX + tableW / 2.0, tableY + 125, ParkEase.f(Font.PLAIN, 16), ParkEase.GRAY);
        }

        ParkEase.ctxt(g, "All data is sample data for demo purposes.", w / 2.0 + 130, h - 30, ParkEase.f(Font.PLAIN, 13), ParkEase.GRAY);
    }

    private static void drawStatCard(Graphics2D g, int x, int y, int w, int h, String label, String value, Color accent) {
        ParkEase.rr(g, ParkEase.WHITE, x, y, w, h, 16);
        g.setColor(accent);
        g.fillRoundRect(x + 20, y + 24, 8, h - 48, 8, 8);
        ParkEase.txt(g, label, x + 44, y + 42, ParkEase.f(Font.PLAIN, 16), ParkEase.GRAY);
        ParkEase.txt(g, value, x + 44, y + 85, ParkEase.f(Font.BOLD, 34), ParkEase.NAVY);
    }
}