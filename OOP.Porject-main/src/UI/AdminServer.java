package UI;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class AdminServer extends ParkEase.Screen {

    private final ParkEase.Clickable[] nav = new ParkEase.Clickable[4];
    private final ParkEase.Clickable signOut;

    public AdminServer() {
        super(ParkEase.BG);

        String[] navLabels = {"Dashboard", "Records", "Garages", "Settings"};
        int[] navKinds = {3, 2, 4, 0};

        for (int i = 0; i < navLabels.length; i++) {
            final int idx = i;
            nav[i] = new ParkEase.Clickable((g, w, h, hover) -> {
                boolean active = (idx == 0);
                if (active) ParkEase.rr(g, new Color(0x1A3A8A), 0, 0, w, h, 12);
                else if (hover) ParkEase.rr(g, new Color(0x13316E), 0, 0, w, h, 12);

                Color ic = active ? ParkEase.YELLOW : ParkEase.PALE;
                Color tc = active ? ParkEase.WHITE : ParkEase.PALE;
                if (w < 150) {                  // phone bottom bar
                    ParkEase.icon(g, navKinds[idx], w / 2.0, 22, ic);
                    ParkEase.ctxt(g, navLabels[idx], w / 2.0, 52, ParkEase.f(Font.BOLD, 12), tc);
                } else {
                    ParkEase.icon(g, navKinds[idx], 30, h / 2.0, ic);
                    ParkEase.txt(g, navLabels[idx], 60, h / 2.0 + 6, ParkEase.f(Font.BOLD, 15), tc);
                }
            }, () -> {
                if (idx == 1) ParkEase.showRecordsDialog();
                else if (idx == 2) JOptionPane.showMessageDialog(this,
                    "Garage management coming soon.", "Garages", JOptionPane.INFORMATION_MESSAGE);
                else if (idx == 3) JOptionPane.showMessageDialog(this,
                    "Settings coming soon.", "Settings", JOptionPane.INFORMATION_MESSAGE);
            });
            add(nav[i]);
        }

        signOut = ParkEase.pill("Sign out", null, ParkEase.WHITE, ParkEase.WHITE, 14, () -> {
            ParkEase.isAdmin = false;
            ParkEase.adminUser = "";
            ParkEase.booked = false;
            ParkEase.go("welcome");
        });
        add(signOut);
    }

    @Override
    protected void arrange() {
        if (compact) {
            for (int i = 0; i < nav.length; i++) place(nav[i], col() + 9 + i * 94, H - 70, 90, 64);
            place(signOut, col() + 270, 18, 100, 36);
            return;
        }
        for (int i = 0; i < nav.length; i++) place(nav[i], 20, 180 + i * 60, 220, 48);
        place(signOut, W - 140, 26, 110, 36);
    }

    @Override
    public void draw(Graphics2D g) {
        int w = W, h = H;
        
        g.setColor(ParkEase.BG);
        g.fillRect(0, 0, w, h);

        if (compact) { drawPhone(g); return; }

        ParkEase.rr(g, ParkEase.NAVY, 0, 0, w, 88, 0);
        ParkEase.txt(g, "ParkEase Admin", 280, 46, ParkEase.f(Font.BOLD, 24), ParkEase.WHITE);
        ParkEase.rtxt(g, ParkEase.adminUser.isEmpty() ? "admin" : ParkEase.adminUser, 
            w - 164, 49, ParkEase.f(Font.PLAIN, 14), ParkEase.PALE);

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
        int availableW = w - contentX - 40;
        int cardGap = 24;
        
        int cardW = (availableW - (cardGap * 2)) / 3;
        int cardH = 120;
        
        drawStatCard(g, contentX, 130, cardW, cardH, "Total Bookings", String.valueOf(totalRecords), ParkEase.YELLOW);
        drawStatCard(g, contentX + cardW + cardGap, 130, cardW, cardH, "Total Revenue", "$" + totalRevenue, ParkEase.BLUE);
        drawStatCard(g, contentX + (cardW + cardGap) * 2, 130, cardW, cardH, "Active Now", String.valueOf(ParkEase.secondsLeft() > 0 ? 1 : 0), ParkEase.CHIP);

        int tableX = contentX, tableY = 300, tableW = availableW;
        ParkEase.txt(g, "Recent bookings", tableX, tableY, ParkEase.f(Font.BOLD, 22), ParkEase.NAVY);

        ParkEase.rr(g, ParkEase.NAVY, tableX, tableY + 20, tableW, 48, 8);
        ParkEase.txt(g, "Plate Number", tableX + 24, tableY + 50, ParkEase.f(Font.BOLD, 14), ParkEase.WHITE);
        ParkEase.txt(g, "Owner Name", tableX + tableW * 0.38, tableY + 50, ParkEase.f(Font.BOLD, 14), ParkEase.WHITE);
        ParkEase.rtxt(g, "Total", tableX + tableW - 24, tableY + 50, ParkEase.f(Font.BOLD, 14), ParkEase.WHITE);

        int fits = Math.max(1, (h - (tableY + 68) - 60) / 52);   // more rows on taller windows
        int displayCount = Math.min(records.size(), fits);
        for (int i = 0; i < displayCount; i++) {
            ParkEase.RecordEntry row = records.get(i);
            int rowY = tableY + 68 + i * 52;
            
            ParkEase.rr(g, (i % 2 == 0) ? ParkEase.WHITE : ParkEase.LIGHT, tableX, rowY, tableW, 52, 0);
            ParkEase.txt(g, row.plate, tableX + 24, rowY + 31, ParkEase.f(Font.PLAIN, 15), ParkEase.NAVY);
            ParkEase.txt(g, row.owner, tableX + tableW * 0.38, rowY + 31, ParkEase.f(Font.PLAIN, 15), ParkEase.GRAY);
            ParkEase.rtxt(g, row.total, tableX + tableW - 24, rowY + 31, ParkEase.f(Font.BOLD, 15), ParkEase.NAVY);
        }

        if (displayCount == 0) {
            ParkEase.rr(g, ParkEase.WHITE, tableX, tableY + 68, tableW, 100, 0);
            ParkEase.ctxt(g, "No records found.", tableX + tableW / 2.0, tableY + 125, ParkEase.f(Font.PLAIN, 16), ParkEase.GRAY);
        }

        ParkEase.ctxt(g, "Records are loaded from parking_records.txt.", contentX + availableW / 2.0, h - 24, ParkEase.f(Font.PLAIN, 13), ParkEase.GRAY);
    }

    private void drawPhone(Graphics2D g) {
        List<ParkEase.RecordEntry> records = ParkEase.getSavedRecords();
        int revenue = 0;
        for (ParkEase.RecordEntry r : records) {
            try { revenue += Integer.parseInt(r.total.replace("$", "").trim()); }
            catch (Exception ignored) {}
        }
        int x = col() + 20, right = x + 350;

        ParkEase.rr(g, ParkEase.NAVY, 0, 0, W, 72, 0);
        ParkEase.txt(g, "ParkEase Admin", x, 44, ParkEase.f(Font.BOLD, 22), ParkEase.WHITE);

        String[] labels = {"Total Bookings", "Total Revenue", "Active Now"};
        String[] values = {String.valueOf(records.size()), "$" + revenue, ParkEase.secondsLeft() > 0 ? "1" : "0"};
        Color[] accents = {ParkEase.YELLOW, ParkEase.BLUE, ParkEase.CHIP};
        for (int i = 0; i < 3; i++) {
            int y = 88 + i * 72;
            ParkEase.rr(g, ParkEase.WHITE, x, y, 350, 62, 16);
            ParkEase.rr(g, accents[i], x + 16, y + 15, 8, 32, 8);
            ParkEase.txt(g, labels[i], x + 38, y + 37, ParkEase.f(Font.PLAIN, 16), ParkEase.GRAY);
            ParkEase.rtxt(g, values[i], right - 20, y + 41, ParkEase.f(Font.BOLD, 26), ParkEase.NAVY);
        }

        ParkEase.txt(g, "Recent bookings", x, 336, ParkEase.f(Font.BOLD, 20), ParkEase.NAVY);
        ParkEase.rr(g, ParkEase.NAVY, x, 350, 350, 44, 8);
        ParkEase.txt(g, "Plate Number", x + 14, 378, ParkEase.f(Font.BOLD, 13), ParkEase.WHITE);
        ParkEase.txt(g, "Owner Name", x + 140, 378, ParkEase.f(Font.BOLD, 13), ParkEase.WHITE);
        ParkEase.rtxt(g, "Total", right - 14, 378, ParkEase.f(Font.BOLD, 13), ParkEase.WHITE);

        int count = Math.min(records.size(), Math.max(1, (H - 394 - 112) / 46));
        for (int i = 0; i < count; i++) {
            ParkEase.RecordEntry row = records.get(i);
            int y = 394 + i * 46;
            ParkEase.rr(g, (i % 2 == 0) ? ParkEase.WHITE : ParkEase.LIGHT, x, y, 350, 46, 0);
            ParkEase.txt(g, row.plate, x + 14, y + 29, ParkEase.f(Font.PLAIN, 14), ParkEase.NAVY);
            ParkEase.txt(g, row.owner, x + 140, y + 29, ParkEase.f(Font.PLAIN, 14), ParkEase.GRAY);
            ParkEase.rtxt(g, row.total, right - 14, y + 29, ParkEase.f(Font.BOLD, 14), ParkEase.NAVY);
        }
        if (count == 0) ParkEase.ctxt(g, "No records found.", W / 2.0, 440, ParkEase.f(Font.PLAIN, 16), ParkEase.GRAY);

        ParkEase.ctxt(g, "Records are loaded from parking_records.txt.", W / 2.0, H - 88, ParkEase.f(Font.PLAIN, 12), ParkEase.GRAY);
        ParkEase.rr(g, new Color(0x081C5A), 0, H - 76, W, 76, 0);
    }

    private static void drawStatCard(Graphics2D g, int x, int y, int w, int h, String label, String value, Color accent) {
        ParkEase.rr(g, ParkEase.WHITE, x, y, w, h, 16);
        g.setColor(accent);
        g.fillRoundRect(x + 20, y + 24, 8, h - 48, 8, 8);
        ParkEase.txt(g, label, x + 44, y + 42, ParkEase.f(Font.PLAIN, 16), ParkEase.GRAY);
        ParkEase.txt(g, value, x + 44, y + 85, ParkEase.f(Font.BOLD, 34), ParkEase.NAVY);
    }
}