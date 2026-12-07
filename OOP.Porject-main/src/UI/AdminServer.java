package UI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.table.*;
import java.awt.*;
import java.io.*;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * ParkEase administrator dashboard.
 * Record format: Owner|Plate Number|Brand|Vehicle Type|Hours|Fee
 */
public class AdminServer {
    private static final String FILE_NAME = "parking_records.txt";
    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD = "admin123";

    private static final Color NAVY = new Color(20, 35, 66);
    private static final Color NAVY_LIGHT = new Color(39, 59, 96);
    private static final Color BLUE = new Color(48, 105, 190);
    private static final Color GREEN = new Color(35, 145, 91);
    private static final Color RED = new Color(190, 57, 57);
    private static final Color BACKGROUND = new Color(244, 247, 251);
    private static final Color TEXT = new Color(40, 50, 65);
    private static final Color MUTED = new Color(115, 125, 140);
    private static final Color BORDER = new Color(225, 230, 237);

    private JFrame frame;
    private DefaultTableModel tableModel;
    private JTable recordsTable;
    private TableRowSorter<DefaultTableModel> sorter;
    private JTextField searchField;
    private JLabel earningsValue;
    private JLabel recordCountValue;

    public void start() {
        if (!login()) return;
        buildDashboard();
        refreshRecords();
        frame.setVisible(true);
    }

    private boolean login() {
        JTextField username = new JTextField(18);
        JPasswordField password = new JPasswordField(18);

        JPanel panel = new JPanel(new GridLayout(0, 1, 7, 7));
        panel.setBorder(new EmptyBorder(12, 16, 12, 16));
        panel.add(new JLabel("Admin username"));
        panel.add(username);
        panel.add(new JLabel("Password"));
        panel.add(password);

        int result = JOptionPane.showConfirmDialog(
                null, panel, "ParkEase Admin Login",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result != JOptionPane.OK_OPTION) return false;

        if (ADMIN_USERNAME.equals(username.getText().trim())
                && ADMIN_PASSWORD.equals(new String(password.getPassword()))) {
            return true;
        }

        JOptionPane.showMessageDialog(null, "Incorrect username or password.",
                "Login failed", JOptionPane.ERROR_MESSAGE);
        return false;
    }

    private void buildDashboard() {
        frame = new JFrame("ParkEase | Admin Dashboard");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setMinimumSize(new Dimension(950, 600));
        frame.setSize(1180, 720);
        frame.setLocationRelativeTo(null);
        frame.getContentPane().setBackground(BACKGROUND);
        frame.setLayout(new BorderLayout());

        // NAVY SIDEBAR
        JPanel sidebar = new JPanel();
        sidebar.setBackground(NAVY);
        sidebar.setPreferredSize(new Dimension(225, 0));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(new EmptyBorder(25, 17, 20, 17));

        JLabel brand = new JLabel("ParkEase");
        brand.setForeground(Color.WHITE);
        brand.setFont(new Font("SansSerif", Font.BOLD, 27));
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel caption = new JLabel("ADMINISTRATION");
        caption.setForeground(new Color(165, 180, 205));
        caption.setFont(new Font("SansSerif", Font.BOLD, 10));
        caption.setBorder(new EmptyBorder(5, 2, 28, 0));
        caption.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton dashboardButton = sidebarButton("Dashboard", true);
        JButton recordsButton = sidebarButton("Parking Records", false);
        JButton deleteNavButton = sidebarButton("Delete All Records", false);

        sidebar.add(brand);
        sidebar.add(caption);
        sidebar.add(dashboardButton);
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(recordsButton);
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(deleteNavButton);
        sidebar.add(Box.createVerticalGlue());

        JPanel profile = new JPanel(new BorderLayout(10, 0));
        profile.setOpaque(false);
        profile.setBorder(new EmptyBorder(12, 3, 12, 3));

        JLabel avatar = new JLabel("A", SwingConstants.CENTER);
        avatar.setOpaque(true);
        avatar.setBackground(NAVY_LIGHT);
        avatar.setForeground(Color.WHITE);
        avatar.setFont(new Font("SansSerif", Font.BOLD, 17));
        avatar.setPreferredSize(new Dimension(38, 38));

        JPanel profileLabels = new JPanel();
        profileLabels.setOpaque(false);
        profileLabels.setLayout(new BoxLayout(profileLabels, BoxLayout.Y_AXIS));
        JLabel adminName = new JLabel("Administrator");
        adminName.setForeground(Color.WHITE);
        adminName.setFont(new Font("SansSerif", Font.BOLD, 12));
        JLabel adminRole = new JLabel("ParkEase Admin");
        adminRole.setForeground(new Color(165, 180, 205));
        adminRole.setFont(new Font("SansSerif", Font.PLAIN, 11));
        profileLabels.add(adminName);
        profileLabels.add(Box.createVerticalStrut(3));
        profileLabels.add(adminRole);

        profile.add(avatar, BorderLayout.WEST);
        profile.add(profileLabels, BorderLayout.CENTER);
        sidebar.add(profile);

        JButton logoutButton = sidebarButton("Log Out", false);
        sidebar.add(logoutButton);

        dashboardButton.addActionListener(e -> {
            searchField.setText("");
            recordsTable.clearSelection();
        });
        recordsButton.addActionListener(e -> searchField.requestFocusInWindow());
        deleteNavButton.addActionListener(e -> deleteAllRecords());
        logoutButton.addActionListener(e -> {
            int answer = JOptionPane.showConfirmDialog(frame,
                    "Are you sure you want to log out?", "Confirm logout",
                    JOptionPane.YES_NO_OPTION);
            if (answer == JOptionPane.YES_OPTION) frame.dispose();
        });

        frame.add(sidebar, BorderLayout.WEST);

        // MAIN CONTENT
        JPanel content = new JPanel(new BorderLayout(0, 20));
        content.setBackground(BACKGROUND);
        content.setBorder(new EmptyBorder(28, 32, 28, 32));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel headerText = new JPanel();
        headerText.setOpaque(false);
        headerText.setLayout(new BoxLayout(headerText, BoxLayout.Y_AXIS));

        JLabel heading = new JLabel("PARK EASE ADMIN DASHBOARD");
        heading.setFont(new Font("SansSerif", Font.BOLD, 23));
        heading.setForeground(TEXT);

        JLabel subtitle = new JLabel("Monitor parking activity and manage saved records.");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitle.setForeground(MUTED);

        headerText.add(heading);
        headerText.add(Box.createVerticalStrut(6));
        headerText.add(subtitle);
        header.add(headerText, BorderLayout.WEST);

        JLabel status = new JLabel("ADMIN PANEL");
        status.setOpaque(true);
        status.setBackground(new Color(229, 238, 250));
        status.setForeground(BLUE);
        status.setFont(new Font("SansSerif", Font.BOLD, 10));
        status.setBorder(new EmptyBorder(8, 12, 8, 12));
        header.add(status, BorderLayout.EAST);
        content.add(header, BorderLayout.NORTH);

        // SUMMARY CARDS
        JPanel cards = new JPanel(new GridLayout(1, 2, 18, 0));
        cards.setOpaque(false);

        JPanel earningsCard = summaryCard("TOTAL EARNINGS");
        earningsValue = new JLabel("₱0");
        earningsValue.setFont(new Font("SansSerif", Font.BOLD, 29));
        earningsValue.setForeground(GREEN);
        earningsValue.setAlignmentX(Component.LEFT_ALIGNMENT);
        earningsCard.add(earningsValue);

        JPanel countCard = summaryCard("TOTAL PARKING RECORDS");
        recordCountValue = new JLabel("0");
        recordCountValue.setFont(new Font("SansSerif", Font.BOLD, 29));
        recordCountValue.setForeground(BLUE);
        recordCountValue.setAlignmentX(Component.LEFT_ALIGNMENT);
        countCard.add(recordCountValue);

        cards.add(earningsCard);
        cards.add(countCard);

        // RECORDS PANEL
        JPanel recordsPanel = new JPanel(new BorderLayout(0, 14));
        recordsPanel.setBackground(Color.WHITE);
        recordsPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(18, 18, 18, 18)));

        JPanel recordsHeader = new JPanel(new BorderLayout(12, 10));
        recordsHeader.setOpaque(false);

        JLabel recordsTitle = new JLabel("Parking Records");
        recordsTitle.setFont(new Font("SansSerif", Font.BOLD, 18));
        recordsTitle.setForeground(TEXT);
        recordsHeader.add(recordsTitle, BorderLayout.WEST);

        searchField = new JTextField();
        searchField.setFont(new Font("SansSerif", Font.PLAIN, 13));
        searchField.setToolTipText("Search owner, plate, brand, or vehicle type");
        searchField.setPreferredSize(new Dimension(260, 36));
        searchField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(5, 10, 5, 10)));
        recordsHeader.add(searchField, BorderLayout.EAST);
        recordsPanel.add(recordsHeader, BorderLayout.NORTH);

        String[] columns = {
                "Owner", "Plate Number", "Brand", "Vehicle Type", "Hours", "Fee"
        };
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        recordsTable = new JTable(tableModel);
        recordsTable.setFont(new Font("SansSerif", Font.PLAIN, 13));
        recordsTable.setForeground(TEXT);
        recordsTable.setBackground(Color.WHITE);
        recordsTable.setRowHeight(34);
        recordsTable.setShowVerticalLines(false);
        recordsTable.setGridColor(new Color(238, 241, 245));
        recordsTable.setSelectionBackground(new Color(226, 237, 252));
        recordsTable.setSelectionForeground(TEXT);
        recordsTable.setFillsViewportHeight(true);
        recordsTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
        recordsTable.getTableHeader().setForeground(new Color(80, 91, 108));
        recordsTable.getTableHeader().setBackground(new Color(246, 248, 251));
        recordsTable.getTableHeader().setPreferredSize(new Dimension(0, 38));
        recordsTable.getTableHeader().setReorderingAllowed(false);

        sorter = new TableRowSorter<>(tableModel);
        recordsTable.setRowSorter(sorter);

        JScrollPane scrollPane = new JScrollPane(recordsTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER));
        scrollPane.getViewport().setBackground(Color.WHITE);
        recordsPanel.add(scrollPane, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        JButton refreshButton = actionButton("Refresh", BLUE);
        JButton deleteButton = actionButton("Delete All Records", RED);
        refreshButton.addActionListener(e -> refreshRecords());
        deleteButton.addActionListener(e -> deleteAllRecords());
        actions.add(refreshButton);
        actions.add(deleteButton);
        recordsPanel.add(actions, BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout(0, 18));
        center.setOpaque(false);
        center.add(cards, BorderLayout.NORTH);
        center.add(recordsPanel, BorderLayout.CENTER);
        content.add(center, BorderLayout.CENTER);
        frame.add(content, BorderLayout.CENTER);

        // SEARCH FILTER
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            private void filterRows() {
                String query = searchField.getText().trim();
                if (query.isEmpty()) {
                    sorter.setRowFilter(null);
                } else {
                    sorter.setRowFilter(RowFilter.regexFilter(
                            "(?i)" + Pattern.quote(query)));
                }
            }

            @Override
            public void insertUpdate(DocumentEvent e) { filterRows(); }

            @Override
            public void removeUpdate(DocumentEvent e) { filterRows(); }

            @Override
            public void changedUpdate(DocumentEvent e) { filterRows(); }
        });
    }

    private JPanel summaryCard(String title) {
        JPanel card = new JPanel();
        card.setBackground(Color.WHITE);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(17, 20, 17, 20)));

        JLabel label = new JLabel(title);
        label.setFont(new Font("SansSerif", Font.BOLD, 11));
        label.setForeground(MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(label);
        card.add(Box.createVerticalStrut(9));
        return card;
    }

    private JButton sidebarButton(String text, boolean selected) {
        JButton button = new JButton(text);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 43));
        button.setPreferredSize(new Dimension(190, 43));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFont(new Font("SansSerif", Font.BOLD, 13));
        button.setForeground(Color.WHITE);
        button.setBackground(selected ? NAVY_LIGHT : NAVY);
        button.setBorder(new EmptyBorder(0, 13, 0, 8));
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private JButton actionButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setForeground(Color.WHITE);
        button.setBackground(color);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(10, 17, 10, 17));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private void refreshRecords() {
        if (tableModel == null) return;

        tableModel.setRowCount(0);
        long totalEarnings = 0;
        int recordCount = 0;
        File file = new File(FILE_NAME);

        if (file.isFile()) {
            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.trim().isEmpty()) continue;

                    String[] fields = line.split("\\|", -1);
                    if (fields.length != 6) continue;

                    String[] row = fields.clone();
                    row[5] = formatFee(fields[5]);
                    tableModel.addRow(row);
                    recordCount++;

                    try {
                        totalEarnings += parseFee(fields[5]);
                    } catch (NumberFormatException ignored) {
                        // Ignore invalid fee values when calculating earnings.
                    }
                }
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(frame,
                        "Could not read parking records:\n" + ex.getMessage(),
                        "File error", JOptionPane.ERROR_MESSAGE);
            }
        }

        earningsValue.setText("₱" + NumberFormat.getNumberInstance(Locale.US)
                .format(totalEarnings));
        recordCountValue.setText(String.valueOf(recordCount));
    }

    private long parseFee(String feeText) {
        String cleaned = feeText.replace("₱", "").replace(",", "").trim();
        return Long.parseLong(cleaned);
    }

    private String formatFee(String feeText) {
        try {
            return "₱" + NumberFormat.getNumberInstance(Locale.US)
                    .format(parseFee(feeText));
        } catch (NumberFormatException ex) {
            return feeText;
        }
    }

    private void deleteAllRecords() {
        int answer = JOptionPane.showConfirmDialog(
                frame,
                "Are you sure you want to permanently delete all parking records?",
                "Confirm deletion",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (answer != JOptionPane.YES_OPTION) return;

        // Truncate the same parking_records.txt file used by ParkEase.
        try (FileWriter writer = new FileWriter(FILE_NAME, false)) {
            writer.write("");
            refreshRecords();
            JOptionPane.showMessageDialog(frame,
                    "All parking records have been deleted.",
                    "Records deleted", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(frame,
                    "Could not delete parking records:\n" + ex.getMessage(),
                    "File error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
