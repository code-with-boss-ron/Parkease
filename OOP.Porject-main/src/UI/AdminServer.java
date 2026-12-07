package UI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import java.awt.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AdminServer {

    // SETTINGS
    private static final String RECORDS_FILE = "parking_records.txt";
    private static final String ADMIN_USER = "admin";
    private static final String ADMIN_PASS = "admin123";

    // COLORS
    private static final Color BG_DARK = new Color(0x06, 0x1F, 0x6E);
    private static final Color BG_LIGHT = new Color(0x1B, 0x4B, 0xD8);
    private static final Color CARD = new Color(0x0A, 0x25, 0x78);
    private static final Color CARD_ALT = new Color(0x0D, 0x2E, 0x8C);
    private static final Color HEADER = new Color(0x15, 0x3A, 0xA8);
    private static final Color NAVY = new Color(0x0A, 0x25, 0x78);
    private static final Color YELLOW = new Color(0xFF, 0xC7, 0x2C);
    private static final Color CHIP = new Color(0x3A, 0x4B, 0x8C);
    private static final Color DANGER = new Color(0xE5, 0x48, 0x4D);
    private static final Color ERROR_TEXT = new Color(0xFF, 0x9A, 0x9A);

    private static final String[] TYPES = {
        "Car", "Motorcycle", "Truck"
    };

    // RECORD MODEL
    private static class Record {

        String owner;
        String plate;
        String brand;
        String type;
        int hours;
        int total;

        Record(String owner, String plate, String brand,
               String type, int hours, int total) {

            this.owner = owner.trim();
            this.plate = plate.trim().toUpperCase(Locale.ROOT);
            this.brand = brand.trim();
            this.type = normalizeType(type);
            this.hours = hours;
            this.total = total;
        }

        String toLine() {
            return owner + "|"
                    + plate + "|"
                    + brand + "|"
                    + type + "|"
                    + hours + "|"
                    + total;
        }
    }

    // DATA
    private final Path file = Paths.get(RECORDS_FILE);
    private final List<Record> records = new ArrayList<>();
    private final List<Record> shown = new ArrayList<>();

    // GUI
    private final JFrame frame = new JFrame("ParkEase Admin");
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);

    private PillField userField;
    private PillPasswordField passField;
    private JLabel loginError;

    private DefaultTableModel tableModel;
    private JTable table;
    private PillField searchField;

    private StatCard vehiclesCard;
    private StatCard hoursCard;
    private StatCard incomeCard;

    public AdminServer() {

        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(1200, 800);
        frame.setMinimumSize(new Dimension(900, 650));
        frame.setLocationRelativeTo(null);

        root.add(buildLogin(), "login");
        root.add(buildDashboard(), "dashboard");

        frame.setContentPane(root);
        cards.show(root, "login");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AdminServer().start());
    }

    public void start() {
        frame.setVisible(true);
    }

    // LOGIN SCREEN
    private JComponent buildLogin() {

        GradientPanel bg = new GradientPanel();
        bg.setLayout(new GridBagLayout());

        CardPanel card = new CardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(40, 36, 36, 36));

        JLabel title = new JLabel("Admin sign in");
        title.setFont(new Font("SansSerif", Font.BOLD, 40));
        title.setForeground(Color.WHITE);

        JLabel sub = new JLabel(
                "Enter your admin details to manage parking."
        );
        sub.setFont(new Font("SansSerif", Font.PLAIN, 17));
        sub.setForeground(Color.WHITE);

        userField = new PillField();
        passField = new PillPasswordField();

        loginError = new JLabel(" ");
        loginError.setForeground(ERROR_TEXT);

        PillButton signIn = new PillButton(
                "Sign in", Color.WHITE, NAVY
        );

        LinkButton back = new LinkButton("Back");

        card.add(left(title));
        card.add(Box.createVerticalStrut(8));
        card.add(left(sub));
        card.add(Box.createVerticalStrut(30));
        card.add(left(fieldLabel("Username")));
        card.add(fixed(userField, 64));
        card.add(left(fieldLabel("Password")));
        card.add(fixed(passField, 64));
        card.add(Box.createVerticalStrut(10));
        card.add(left(loginError));
        card.add(Box.createVerticalStrut(40));
        card.add(fixed(signIn, 70));
        card.add(Box.createVerticalStrut(14));
        card.add(centered(back));

        card.setPreferredSize(new Dimension(
                490, card.getPreferredSize().height
        ));

        bg.add(card);

        signIn.addActionListener(e -> attemptLogin());

        userField.addActionListener(
                e -> passField.requestFocusInWindow()
        );

        passField.addActionListener(e -> attemptLogin());

        back.addActionListener(e -> frame.dispose());

        return bg;
    }

    private void attemptLogin() {

        String user = userField.getText().trim();
        String pass = new String(passField.getPassword());

        if (ADMIN_USER.equals(user) && ADMIN_PASS.equals(pass)) {

            loginError.setText(" ");
            passField.setText("");

            loadRecords();
            refreshDashboard();

            cards.show(root, "dashboard");

        } else {

            loginError.setText(
                    "Wrong username or password."
            );

            passField.setText("");
        }
    }

    // DASHBOARD
    private JComponent buildDashboard() {

        GradientPanel bg = new GradientPanel();
        bg.setLayout(new BorderLayout(0, 18));
        bg.setBorder(new EmptyBorder(28, 36, 28, 36));

        JLabel title = new JLabel("Admin dashboard");
        title.setFont(new Font("SansSerif", Font.BOLD, 36));
        title.setForeground(Color.WHITE);

        PillButton logout = new PillButton(
                "Log out", CHIP, Color.WHITE
        );

        logout.setPreferredSize(new Dimension(130, 46));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(title, BorderLayout.WEST);
        header.add(logout, BorderLayout.EAST);

        vehiclesCard = new StatCard("Vehicles");
        hoursCard = new StatCard("Total hours");
        incomeCard = new StatCard("Total income");

        JPanel stats = new JPanel(
                new GridLayout(1, 3, 16, 0)
        );

        stats.setOpaque(false);
        stats.add(vehiclesCard);
        stats.add(hoursCard);
        stats.add(incomeCard);

        searchField = new PillField();
        searchField.setPlaceholder(
                "Search name, plate, brand or type"
        );

        searchField.setPreferredSize(
                new Dimension(380, 48)
        );

        PillButton addBtn = new PillButton(
                "+ Add", YELLOW, NAVY
        );

        PillButton editBtn = new PillButton(
                "Edit", Color.WHITE, NAVY
        );

        PillButton deleteBtn = new PillButton(
                "Delete", DANGER, Color.WHITE
        );

        for (PillButton b : new PillButton[]{
            addBtn, editBtn, deleteBtn
        }) {
            b.setPreferredSize(new Dimension(120, 48));
        }

        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 10, 0)
        );

        buttons.setOpaque(false);
        buttons.add(addBtn);
        buttons.add(editBtn);
        buttons.add(deleteBtn);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        toolbar.add(searchField, BorderLayout.WEST);
        toolbar.add(buttons, BorderLayout.EAST);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        top.add(lockHeight(header));
        top.add(Box.createVerticalStrut(18));
        top.add(lockHeight(stats));
        top.add(Box.createVerticalStrut(18));
        top.add(lockHeight(toolbar));

        bg.add(top, BorderLayout.NORTH);

        // TABLE
        tableModel = new DefaultTableModel(
                new Object[]{
                    "#", "Owner", "Plate", "Brand",
                    "Type", "Hours", "Fee"
                }, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);

        table.setRowHeight(38);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFont(new Font("SansSerif", Font.PLAIN, 15));
        table.setBackground(CARD);
        table.setForeground(Color.WHITE);
        table.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );
        table.setFillsViewportHeight(true);

        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(
                new Dimension(0, 42)
        );

        table.getColumnModel().getColumn(0).setMaxWidth(60);

        table.getTableHeader().setDefaultRenderer(
                new DefaultTableCellRenderer() {

            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object v, boolean s,
                    boolean f, int r, int c) {

                super.getTableCellRendererComponent(
                        t, v, false, false, r, c
                );

                setOpaque(true);
                setBackground(HEADER);
                setForeground(Color.WHITE);
                setFont(new Font(
                        "SansSerif", Font.BOLD, 14
                ));

                setBorder(new EmptyBorder(0, 12, 0, 12));

                setHorizontalAlignment(
                        c >= 5
                        ? SwingConstants.RIGHT
                        : SwingConstants.LEFT
                );

                return this;
            }
        });

        table.setDefaultRenderer(
                Object.class,
                new DefaultTableCellRenderer() {

            @Override
            public Component getTableCellRendererComponent(
                    JTable t, Object v, boolean sel,
                    boolean f, int r, int c) {

                super.getTableCellRendererComponent(
                        t, v, sel, false, r, c
                );

                setBorder(new EmptyBorder(0, 12, 0, 12));

                setHorizontalAlignment(
                        c >= 5
                        ? SwingConstants.RIGHT
                        : SwingConstants.LEFT
                );

                if (sel) {
                    setBackground(YELLOW);
                    setForeground(NAVY);
                } else {
                    setBackground(
                            r % 2 == 0 ? CARD : CARD_ALT
                    );
                    setForeground(Color.WHITE);
                }

                return this;
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(CARD);

        bg.add(scroll, BorderLayout.CENTER);

        // ACTIONS
        searchField.getDocument().addDocumentListener(
                new DocumentListener() {

            public void insertUpdate(DocumentEvent e) {
                refreshDashboard();
            }

            public void removeUpdate(DocumentEvent e) {
                refreshDashboard();
            }

            public void changedUpdate(DocumentEvent e) {
                refreshDashboard();
            }
        });

        addBtn.addActionListener(e -> onAdd());
        editBtn.addActionListener(e -> onEdit());
        deleteBtn.addActionListener(e -> onDelete());

        logout.addActionListener(e -> {
            userField.setText("");
            passField.setText("");
            cards.show(root, "login");
        });

        table.addMouseListener(new java.awt.event.MouseAdapter() {

            @Override
            public void mouseClicked(
                    java.awt.event.MouseEvent e) {

                if (e.getClickCount() == 2
                        && table.getSelectedRow() >= 0) {
                    onEdit();
                }
            }
        });

        return bg;
    }

    // REFRESH DASHBOARD
    private void refreshDashboard() {

        String q = searchField.getText()
                .trim().toLowerCase(Locale.ROOT);

        shown.clear();
        tableModel.setRowCount(0);

        for (Record r : records) {

            boolean match = q.isEmpty()
                    || r.owner.toLowerCase(Locale.ROOT).contains(q)
                    || r.plate.toLowerCase(Locale.ROOT).contains(q)
                    || r.brand.toLowerCase(Locale.ROOT).contains(q)
                    || r.type.toLowerCase(Locale.ROOT).contains(q);

            if (match) {

                shown.add(r);

                tableModel.addRow(new Object[]{
                    shown.size(),
                    r.owner,
                    r.plate,
                    r.brand,
                    r.type,
                    r.hours,
                    String.format(Locale.US, "%d", r.total)
                });
            }
        }

        int totalHours = 0;
        int totalIncome = 0;

        for (Record r : records) {
            totalHours += r.hours;
            totalIncome += r.total;
        }

        vehiclesCard.setValue(
                String.valueOf(records.size())
        );

        hoursCard.setValue(
                String.valueOf(totalHours)
        );

        incomeCard.setValue(
                String.format(Locale.US, "PHP %,d", totalIncome)
        );
    }

    // ADD RECORD
    private void onAdd() {

        Record r = showRecordDialog("Add record", null);

        if (r != null) {
            records.add(r);
            saveRecords();
            refreshDashboard();
        }
    }

    // EDIT RECORD
    private void onEdit() {

        int row = table.getSelectedRow();

        if (row < 0) {
            JOptionPane.showMessageDialog(
                    frame,
                    "Select a record first.",
                    "Edit record",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        Record old = shown.get(row);

        Record updated = showRecordDialog(
                "Edit record", old
        );

        if (updated != null) {

            int index = records.indexOf(old);

            if (index >= 0) {
                records.set(index, updated);
                saveRecords();
                refreshDashboard();
            }
        }
    }

    // DELETE RECORD
    private void onDelete() {

        int row = table.getSelectedRow();

        if (row < 0) {
            JOptionPane.showMessageDialog(
                    frame,
                    "Select a record first.",
                    "Delete record",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        Record r = shown.get(row);

        int answer = JOptionPane.showConfirmDialog(
                frame,
                "Delete " + r.owner + " (" + r.plate + ")?",
                "Delete record",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (answer == JOptionPane.YES_OPTION) {

            records.remove(r);
            saveRecords();
            refreshDashboard();
        }
    }

    // ADD / EDIT DIALOG
    private Record showRecordDialog(
            String titleText, Record existing) {

        JDialog dialog = new JDialog(
                frame, titleText, true
        );

        GradientPanel bg = new GradientPanel();
        bg.setLayout(new GridBagLayout());
        bg.setBorder(new EmptyBorder(24, 24, 24, 24));

        CardPanel card = new CardPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(30, 36, 28, 36));

        JLabel title = new JLabel(titleText);
        title.setFont(new Font(
                "SansSerif", Font.BOLD, 34
        ));
        title.setForeground(Color.WHITE);

        PillField ownerF = new PillField();
        PillField plateF = new PillField();
        PillField brandF = new PillField();
        PillField hoursF = new PillField();
        PillField feeF = new PillField();

        String[] selectedType = {
            existing == null ? "Car" : existing.type
        };

        if (existing != null) {

            ownerF.setText(existing.owner);
            plateF.setText(existing.plate);
            brandF.setText(existing.brand);
            hoursF.setText(String.valueOf(existing.hours));
            feeF.setText(String.valueOf(existing.total));
        }

        // VEHICLE TYPE BUTTONS
        PillButton[] chips = new PillButton[TYPES.length];

        JPanel chipRow = new JPanel(
                new GridLayout(1, TYPES.length, 10, 0)
        );

        chipRow.setOpaque(false);

        Runnable updateChips = () -> {

            for (int i = 0; i < chips.length; i++) {

                boolean selected = TYPES[i].equals(
                        selectedType[0]
                );

                chips[i].setColors(
                        selected ? YELLOW : CHIP,
                        selected ? NAVY : Color.WHITE
                );
            }
        };

        for (int i = 0; i < TYPES.length; i++) {

            String t = TYPES[i];

            chips[i] = new PillButton(
                    t, CHIP, Color.WHITE
            );

            chips[i].addActionListener(e -> {
                selectedType[0] = t;
                updateChips.run();
            });

            chipRow.add(chips[i]);
        }

        updateChips.run();

        JPanel hoursCol = column(
                fieldLabel("Hours"),
                fixed(hoursF, 56)
        );

        JPanel feeCol = column(
                fieldLabel("Fee / Total Payment"),
                fixed(feeF, 56)
        );

        JPanel row = new JPanel(
                new GridLayout(1, 2, 14, 0)
        );

        row.setOpaque(false);
        row.add(hoursCol);
        row.add(feeCol);

        JLabel error = new JLabel(" ");
        error.setFont(new Font(
                "SansSerif", Font.BOLD, 14
        ));
        error.setForeground(ERROR_TEXT);

        PillButton save = new PillButton(
                "Save", Color.WHITE, NAVY
        );

        LinkButton cancel = new LinkButton("Cancel");

        card.add(left(title));
        card.add(Box.createVerticalStrut(6));

        card.add(left(fieldLabel("Owner name")));
        card.add(fixed(ownerF, 56));

        card.add(left(fieldLabel("Plate number")));
        card.add(fixed(plateF, 56));

        card.add(left(fieldLabel("Vehicle brand")));
        card.add(fixed(brandF, 56));

        card.add(left(fieldLabel("Vehicle type")));
        card.add(fixed(chipRow, 52));

        card.add(lockHeight(left(row)));
        card.add(Box.createVerticalStrut(8));

        card.add(left(error));
        card.add(Box.createVerticalStrut(10));

        card.add(fixed(save, 60));
        card.add(Box.createVerticalStrut(8));
        card.add(centered(cancel));

        card.setPreferredSize(new Dimension(
                500, card.getPreferredSize().height
        ));

        bg.add(card);

        Record[] result = {null};

        save.addActionListener(e -> {

            String owner = ownerF.getText().trim();
            String plate = plateF.getText().trim();
            String brand = brandF.getText().trim();

            if (owner.isEmpty()
                    || plate.isEmpty()
                    || brand.isEmpty()) {

                error.setText(
                        "Please fill in name, plate and brand."
                );
                return;
            }

            if (owner.contains("|")
                    || plate.contains("|")
                    || brand.contains("|")) {

                error.setText(
                        "The '|' symbol is not allowed."
                );
                return;
            }

            int hours;
            int total;

            try {

                hours = Integer.parseInt(
                        hoursF.getText().trim()
                );

                if (hours <= 0) {
                    throw new NumberFormatException();
                }

            } catch (NumberFormatException ex) {

                error.setText(
                        "Hours must be a whole number above 0."
                );
                return;
            }

            try {

                total = Integer.parseInt(
                        feeF.getText().trim()
                );

                if (total < 0) {
                    throw new NumberFormatException();
                }

            } catch (NumberFormatException ex) {

                error.setText(
                        "Fee must be a whole number (0 or more)."
                );
                return;
            }

            result[0] = new Record(
                    owner,
                    plate,
                    brand,
                    selectedType[0],
                    hours,
                    total
            );

            dialog.dispose();
        });

        cancel.addActionListener(e -> dialog.dispose());

        dialog.setContentPane(bg);
        dialog.setResizable(false);
        dialog.pack();
        dialog.setLocationRelativeTo(frame);
        dialog.setVisible(true);

        return result[0];
    }

    // FILE HANDLING

    // READ RECORDS FROM RecordSystem.java FILE
    private void loadRecords() {

        records.clear();

        if (!Files.exists(file)) {
            return;
        }

        try {

            List<String> lines = Files.readAllLines(
                    file, StandardCharsets.UTF_8
            );

            int skipped = 0;

            for (String line : lines) {

                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] p = line.split("\\|", -1);

                if (p.length != 6) {
                    skipped++;
                    continue;
                }

                try {

                    int hours = Integer.parseInt(p[4].trim());
                    int total = Integer.parseInt(p[5].trim());

                    if (hours <= 0 || total < 0
                            || p[0].trim().isEmpty()
                            || p[1].trim().isEmpty()
                            || p[2].trim().isEmpty()
                            || p[3].trim().isEmpty()) {
                        skipped++;
                        continue;
                    }

                    records.add(new Record(
                            p[0], p[1], p[2],
                            p[3], hours, total
                    ));

                } catch (NumberFormatException e) {
                    skipped++;
                }
            }

            if (skipped > 0) {

                JOptionPane.showMessageDialog(
                        frame,
                        skipped + " invalid record(s) were skipped.",
                        "Records warning",
                        JOptionPane.WARNING_MESSAGE
                );
            }

        } catch (IOException e) {

            JOptionPane.showMessageDialog(
                    frame,
                    "Cannot read " + RECORDS_FILE
                    + ": " + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // SAVE RECORDS TO SAME FILE
    private void saveRecords() {

        List<String> lines = new ArrayList<>();

        for (Record r : records) {
            lines.add(r.toLine());
        }

        try {

            Files.write(
                    file,
                    lines,
                    StandardCharsets.UTF_8
            );

        } catch (IOException e) {

            JOptionPane.showMessageDialog(
                    frame,
                    "Cannot save " + RECORDS_FILE
                    + ": " + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // HELPERS
    private static String normalizeType(String type) {

        String t = type.trim().toLowerCase(Locale.ROOT);

        if (t.isEmpty()) {
            return t;
        }

        return Character.toUpperCase(t.charAt(0))
                + t.substring(1);
    }

    private static JLabel fieldLabel(String text) {

        JLabel l = new JLabel(text);

        l.setFont(new Font(
                "SansSerif", Font.BOLD, 15
        ));

        l.setForeground(Color.WHITE);
        l.setBorder(new EmptyBorder(14, 5, 6, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);

        return l;
    }

    private static <T extends JComponent> T left(T c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private static <T extends JComponent> T fixed(
            T c, int height) {

        c.setAlignmentX(Component.LEFT_ALIGNMENT);

        c.setPreferredSize(new Dimension(100, height));
        c.setMinimumSize(new Dimension(50, height));
        c.setMaximumSize(new Dimension(
                Integer.MAX_VALUE, height
        ));

        return c;
    }

    private static <T extends JComponent> T lockHeight(T c) {

        c.setAlignmentX(Component.LEFT_ALIGNMENT);

        c.setMaximumSize(new Dimension(
                Integer.MAX_VALUE,
                c.getPreferredSize().height
        ));

        return c;
    }

    private static JPanel centered(JComponent c) {

        JPanel p = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 0, 0)
        );

        p.setOpaque(false);
        p.add(c);

        return lockHeight(p);
    }

    private static JPanel column(
            JComponent label, JComponent field) {

        JPanel p = new JPanel();

        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));

        p.add(label);
        p.add(field);

        return p;
    }

    // CUSTOM COMPONENTS

    private static Graphics2D smooth(Graphics g) {

        Graphics2D g2 = (Graphics2D) g.create();

        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        g2.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON
        );

        return g2;
    }

    private static void paintPill(Graphics g, JComponent c) {

        Graphics2D g2 = smooth(g);

        g2.setColor(Color.WHITE);

        g2.fillRoundRect(
                0, 0,
                c.getWidth(),
                c.getHeight(),
                c.getHeight(),
                c.getHeight()
        );

        g2.dispose();
    }

    private static class GradientPanel extends JPanel {

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 = smooth(g);

            g2.setPaint(new GradientPaint(
                    0, 0, BG_DARK,
                    getWidth(), getHeight(), BG_LIGHT
            ));

            g2.fillRect(
                    0, 0, getWidth(), getHeight()
            );

            g2.dispose();
        }
    }

    private static class CardPanel extends JPanel {

        CardPanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 = smooth(g);

            g2.setColor(CARD);

            g2.fillRoundRect(
                    0, 0,
                    getWidth(), getHeight(),
                    44, 44
            );

            g2.dispose();

            super.paintComponent(g);
        }
    }

    private static class PillField extends JTextField {

        private String placeholder;

        PillField() {

            setOpaque(false);

            setBorder(new EmptyBorder(0, 22, 0, 22));

            setFont(new Font(
                    "SansSerif", Font.PLAIN, 17
            ));

            setForeground(NAVY);
            setCaretColor(NAVY);
        }

        void setPlaceholder(String text) {
            placeholder = text;
        }

        @Override
        protected void paintComponent(Graphics g) {

            paintPill(g, this);
            super.paintComponent(g);

            if (placeholder != null && getText().isEmpty()) {

                Graphics2D g2 = smooth(g);

                g2.setColor(new Color(
                        0x8A, 0x93, 0xB5
                ));

                g2.setFont(getFont());

                FontMetrics fm = g2.getFontMetrics();

                g2.drawString(
                        placeholder,
                        getInsets().left,
                        (getHeight() - fm.getHeight()) / 2
                        + fm.getAscent()
                );

                g2.dispose();
            }
        }
    }

    private static class PillPasswordField
            extends JPasswordField {

        PillPasswordField() {

            setOpaque(false);

            setBorder(new EmptyBorder(0, 22, 0, 22));

            setFont(new Font(
                    "SansSerif", Font.PLAIN, 17
            ));

            setForeground(NAVY);
            setCaretColor(NAVY);
        }

        @Override
        protected void paintComponent(Graphics g) {
            paintPill(g, this);
            super.paintComponent(g);
        }
    }

    private static class PillButton extends JButton {

        private Color fill;

        PillButton(
                String text,
                Color fill,
                Color textColor) {

            super(text);

            this.fill = fill;

            setForeground(textColor);

            setFont(new Font(
                    "SansSerif", Font.BOLD, 17
            ));

            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);

            setCursor(Cursor.getPredefinedCursor(
                    Cursor.HAND_CURSOR
            ));
        }

        void setColors(
                Color fill, Color textColor) {

            this.fill = fill;
            setForeground(textColor);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 = smooth(g);

            g2.setColor(
                    getModel().isPressed()
                    ? fill.darker()
                    : fill
            );

            g2.fillRoundRect(
                    0, 0,
                    getWidth(), getHeight(),
                    getHeight(), getHeight()
            );

            g2.dispose();

            super.paintComponent(g);
        }
    }

    private static class LinkButton extends JButton {

        LinkButton(String text) {

            super(text);

            setForeground(Color.WHITE);

            setFont(new Font(
                    "SansSerif", Font.BOLD, 18
            ));

            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);

            setCursor(Cursor.getPredefinedCursor(
                    Cursor.HAND_CURSOR
            ));
        }
    }

    private static class StatCard extends JPanel {

        private final JLabel value = new JLabel("0");

        StatCard(String caption) {

            setOpaque(false);

            setLayout(new BoxLayout(
                    this, BoxLayout.Y_AXIS
            ));

            setBorder(new EmptyBorder(
                    16, 24, 16, 24
            ));

            JLabel cap = new JLabel(caption);

            cap.setFont(new Font(
                    "SansSerif", Font.BOLD, 14
            ));

            cap.setForeground(new Color(
                    0xB8, 0xC4, 0xF0
            ));

            value.setFont(new Font(
                    "SansSerif", Font.BOLD, 30
            ));

            value.setForeground(YELLOW);

            add(cap);
            add(Box.createVerticalStrut(4));
            add(value);
        }

        void setValue(String text) {
            value.setText(text);
        }

        @Override
        protected void paintComponent(Graphics g) {

            Graphics2D g2 = smooth(g);

            g2.setColor(CARD);

            g2.fillRoundRect(
                    0, 0,
                    getWidth(), getHeight(),
                    30, 30
            );

            g2.dispose();

            super.paintComponent(g);
        }
    }
}
