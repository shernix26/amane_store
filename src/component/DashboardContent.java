package component;

import java.awt.*;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;
import skema.transaksi.DashboardDAO;
import skema.transaksi.DashboardDAO.RingkasanDashboard;
import skema.transaksi.DashboardDAO.PendapatanBulanan;
import skema.transaksi.DashboardDAO.TransaksiDashboard;

public class DashboardContent extends JPanel {

    // Ukuran mengikuti AbsoluteConstraints di dashboard.java
    private static final int CONTENT_WIDTH = 1525;
    private static final int CONTENT_HEIGHT = 725;

    private final Color BG = new Color(4, 22, 45);
    private final Color PANEL = new Color(5, 29, 57);
    private final Color BLUE = new Color(0, 153, 255);
    private final Color CYAN = new Color(34, 211, 238);
    private final Color YELLOW = new Color(250, 204, 21);
    private final Color WHITE = Color.WHITE;
    private final Color MUTED = new Color(160, 190, 220);

    private final DashboardDAO dashboardDAO = new DashboardDAO();

    private JTable table;
    private DefaultTableModel model;
    private TableRowSorter<DefaultTableModel> sorter;
    private JTextField searchField;
    private JComboBox<String> statusFilter;

    private JLabel totalTransaksiLabel;
    private JLabel totalPendapatanLabel;
    private JLabel totalCustomerLabel;
    private ChartPanel chartPanel;

    private SwingWorker<DashboardData, Void> refreshWorker;

    public DashboardContent() {
        setLayout(null);
        setOpaque(false);
        setPreferredSize(new Dimension(CONTENT_WIDTH, CONTENT_HEIGHT));
        setSize(CONTENT_WIDTH, CONTENT_HEIGHT);

        createSearchBar();
        createSummaryCards();
        createTransactionTable();
        createRevenueChart();
    }

    // Panggil setiap kali dashboard ditampilkan.
    public void refreshDashboard() {

        // Batalkan proses refresh sebelumnya jika masih berjalan
        if (refreshWorker != null && !refreshWorker.isDone()) {
            refreshWorker.cancel(true);
        }

        totalTransaksiLabel.setText("Memuat...");
        totalPendapatanLabel.setText("Memuat...");
        totalCustomerLabel.setText("Memuat...");

        refreshWorker = new SwingWorker<DashboardData, Void>() {

            @Override
            protected DashboardData doInBackground() throws Exception {

                DashboardData data = new DashboardData();

                // ======================================
                // 1. RINGKASAN DASHBOARD
                // Satu function untuk tiga informasi
                // ======================================
                RingkasanDashboard ringkasan
                        = dashboardDAO.getRingkasanDashboard();

                data.totalTransaksi = ringkasan.totalTransaksi;
                data.totalPendapatan = ringkasan.totalPendapatan;
                data.totalCustomer = ringkasan.totalCustomer;

                // ======================================
                // 2. TRANSAKSI TERBARU
                // ======================================
                data.transaksi
                        = dashboardDAO.getTransaksiTerbaru();

                // ======================================
                // 3. PENDAPATAN BULANAN
                // ======================================
                data.pendapatan
                        = dashboardDAO.getPendapatanBulanan();

                return data;
            }

            @Override
            protected void done() {

                if (isCancelled()) {
                    return;
                }

                try {

                    DashboardData data = get();

                    NumberFormat rupiah
                            = NumberFormat.getCurrencyInstance(
                                    new Locale("id", "ID")
                            );

                    // ======================================
                    // UPDATE KARTU RINGKASAN
                    // ======================================
                    totalTransaksiLabel.setText(
                            NumberFormat.getIntegerInstance(
                                    new Locale("id", "ID")
                            ).format(data.totalTransaksi)
                    );

                    totalPendapatanLabel.setText(
                            rupiah.format(data.totalPendapatan)
                    );

                    totalCustomerLabel.setText(
                            NumberFormat.getIntegerInstance(
                                    new Locale("id", "ID")
                            ).format(data.totalCustomer)
                    );

                    // ======================================
                    // UPDATE TABEL TRANSAKSI
                    // ======================================
                    model.setRowCount(0);

                    for (TransaksiDashboard trx : data.transaksi) {

                        model.addRow(new Object[]{
                            trx.kodeTransaksi,
                            trx.customer,
                            trx.namaItem,
                            rupiah.format(trx.total),
                            trx.status
                        });
                    }

                    // ======================================
                    // UPDATE GRAFIK PENDAPATAN
                    // ======================================
                    String[] bulan
                            = new String[data.pendapatan.size()];

                    double[] nilai
                            = new double[data.pendapatan.size()];

                    for (int i = 0;
                            i < data.pendapatan.size();
                            i++) {

                        bulan[i] = data.pendapatan.get(i).bulan;

                        nilai[i]
                                = data.pendapatan.get(i).pendapatan
                                        .doubleValue() / 1000000.0;
                    }

                    chartPanel.setData(bulan, nilai);

                    // Terapkan filter tabel
                    filterTable();

                } catch (Exception ex) {

                    ex.printStackTrace();

                    JOptionPane.showMessageDialog(
                            DashboardContent.this,
                            "Gagal memuat data dashboard:\n"
                            + ex.getMessage(),
                            "Database Error",
                            JOptionPane.ERROR_MESSAGE
                    );

                    totalTransaksiLabel.setText("-");
                    totalPendapatanLabel.setText("-");
                    totalCustomerLabel.setText("-");
                }
            }
        };

        refreshWorker.execute();
    }

    private static class DashboardData {

        long totalTransaksi;
        BigDecimal totalPendapatan;
        long totalCustomer;
        List<TransaksiDashboard> transaksi;
        List<PendapatanBulanan> pendapatan;
    }

    private void createSearchBar() {
        int gap = 12;
        int y = 7;
        int height = 42;

        JPanel searchPanel = createPanel(0, 0, CONTENT_WIDTH, 55);
        searchPanel.setBorder(null);

        int searchWidth = 680;
        int categoryWidth = 267;
        int statusWidth = 267;
        int buttonWidth = 270;

        searchField = new JTextField();
        searchField.setBounds(0, y, searchWidth, height);
        styleInput(searchField);
        searchField.setToolTipText("Cari ID transaksi, customer, atau item");

        JComboBox<String> categoryFilter = new JComboBox<>(
                new String[]{"Semua Kategori"});
        categoryFilter.setBounds(searchWidth + gap, y, categoryWidth, height);
        styleCombo(categoryFilter);

        statusFilter = new JComboBox<>(new String[]{
            "Semua Status", "SUCCESS", "PENDING", "FAILED"
        });
        statusFilter.setBounds(searchWidth + gap + categoryWidth + gap,
                y, statusWidth, height);
        styleCombo(statusFilter);

        JButton searchButton = new JButton("CARI");
        searchButton.setBounds(searchWidth + gap + categoryWidth + gap
                + statusWidth + gap, y, buttonWidth, height);
        styleButton(searchButton);

        searchPanel.add(searchField);
        searchPanel.add(categoryFilter);
        searchPanel.add(statusFilter);
        searchPanel.add(searchButton);
        add(searchPanel);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                filterTable();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filterTable();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filterTable();
            }
        });

        statusFilter.addActionListener(e -> filterTable());
        searchButton.addActionListener(e -> filterTable());
    }

    private void filterTable() {
        if (sorter == null || searchField == null || statusFilter == null) {
            return;
        }

        String keyword = searchField.getText().trim();
        String status = String.valueOf(statusFilter.getSelectedItem());

        java.util.List<javax.swing.RowFilter<Object, Object>> filters
                = new java.util.ArrayList<>();

        if (!keyword.isEmpty()) {
            filters.add(javax.swing.RowFilter.regexFilter(
                    "(?i)" + java.util.regex.Pattern.quote(keyword)));
        }

        if (!"Semua Status".equals(status)) {
            filters.add(javax.swing.RowFilter.regexFilter(
                    "(?i)^" + java.util.regex.Pattern.quote(status) + "$", 4));
        }

        sorter.setRowFilter(filters.isEmpty()
                ? null : javax.swing.RowFilter.andFilter(filters));
    }

    private void createSummaryCards() {
        int cardWidth = 490;
        int cardHeight = 140;
        int gap = 25;
        int y = 75;

        totalTransaksiLabel = createCard(0, y, cardWidth, cardHeight,
                "TOTAL TRANSAKSI", "Memuat...", "\uE7BF");
        totalPendapatanLabel = createCard(cardWidth + gap, y,
                cardWidth, cardHeight, "TOTAL PENDAPATAN",
                "Memuat...", "\uE825");
        totalCustomerLabel = createCard((cardWidth + gap) * 2, y,
                cardWidth, cardHeight, "TOTAL CUSTOMER",
                "Memuat...", "\uE716");
    }

    private JLabel createCard(int x, int y, int w, int h,
            String title, String value, String icon) {
        JPanel card = createPanel(x, y, w, h);

        JLabel iconLabel = new JLabel(icon);
        iconLabel.setForeground(CYAN);
        iconLabel.setFont(new Font("Segoe MDL2 Assets", Font.PLAIN, 20));
        iconLabel.setBounds(28, 20, 130, 30);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(MUTED);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 15));
        titleLabel.setBounds(28, 55, w - 50, 25);

        JLabel valueLabel = new JLabel(value);
        valueLabel.setForeground(WHITE);
        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 27));
        valueLabel.setBounds(28, 82, w - 50, 40);

        card.add(iconLabel);
        card.add(titleLabel);
        card.add(valueLabel);
        add(card);
        return valueLabel;
    }

    private void createTransactionTable() {
        JPanel panel = createPanel(0, 240, 750, 470);

        JLabel title = createTitle("TRANSAKSI TERBARU");
        title.setBounds(22, 15, 700, 35);

        String[] columns = {
            "ID Transaksi", "Customer", "Game / Item", "Total", "Status"
        };

        model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(model);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        table.setRowHeight(48);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setForeground(WHITE);
        table.setBackground(PANEL);
        table.setGridColor(new Color(20, 80, 130));
        table.setSelectionBackground(new Color(0, 85, 145));
        table.setSelectionForeground(WHITE);
        table.setShowVerticalLines(false);

        JTableHeader header = table.getTableHeader();
        header.setBackground(new Color(7, 49, 83));
        header.setForeground(WHITE);
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setPreferredSize(new Dimension(0, 42));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer();
        renderer.setForeground(WHITE);
        renderer.setBackground(PANEL);
        renderer.setBorder(new EmptyBorder(0, 8, 0, 8));

        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBounds(15, 65, 720, 385);
        scrollPane.getViewport().setBackground(PANEL);
        scrollPane.setBorder(new LineBorder(BLUE, 1));

        panel.add(title);
        panel.add(scrollPane);
        add(panel);
    }

    private void createRevenueChart() {
        JPanel panel = createPanel(770, 240, 755, 470);

        JLabel title = createTitle("GRAFIK PENDAPATAN");
        title.setBounds(22, 15, 700, 35);

        chartPanel = new ChartPanel();
        chartPanel.setBounds(20, 65, 715, 385);

        panel.add(title);
        panel.add(chartPanel);
        add(panel);
    }

    private class ChartPanel extends JPanel {

        private String[] months = new String[0];
        private double[] revenue = new double[0];

        ChartPanel() {
            setBackground(PANEL);
            setOpaque(true);
        }

        void setData(String[] months, double[] revenue) {
            this.months = months != null ? months : new String[0];
            this.revenue = revenue != null ? revenue : new double[0];
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();

            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            int left = 55;
            int right = getWidth() - 25;
            int top = 45;
            int bottom = getHeight() - 55;

            g.setColor(new Color(20, 70, 110));
            for (int i = 0; i <= 4; i++) {
                int y = top + (bottom - top) * i / 4;
                g.drawLine(left, y, right, y);
            }

            if (months.length == 0 || revenue.length == 0) {
                g.setColor(MUTED);
                g.drawString("Belum ada data pendapatan", left, (top + bottom) / 2);
                g.dispose();
                return;
            }

            double max = 1.0;
            for (double value : revenue) {
                max = Math.max(max, value);
            }

            int[] px = new int[revenue.length];
            int[] py = new int[revenue.length];

            for (int i = 0; i < revenue.length; i++) {
                px[i] = left + (right - left) * i
                        / Math.max(1, revenue.length - 1);
                py[i] = bottom - (int) ((bottom - top) * revenue[i] / max);
            }

            g.setColor(CYAN);
            g.setStroke(new BasicStroke(3));
            for (int i = 0; i < revenue.length - 1; i++) {
                g.drawLine(px[i], py[i], px[i + 1], py[i + 1]);
            }

            for (int i = 0; i < revenue.length; i++) {
                g.setColor(YELLOW);
                g.fillOval(px[i] - 5, py[i] - 5, 10, 10);
                g.setColor(WHITE);
                g.drawString(months[i], px[i] - 10, bottom + 25);
                g.drawString(String.format(Locale.US, "%.1f jt", revenue[i]),
                        px[i] - 20, py[i] - 12);
            }

            g.dispose();
        }
    }
    
    
    
    private JPanel createPanel(int x, int y, int w, int h) {
        JPanel panel = new JPanel(null) {
            @Override
            public void doLayout() {
                skalakanAnak(this, w, h);
            }
        };
        panel.setBounds(x, y, w, h);
        panel.setBackground(PANEL);
        panel.setBorder(new LineBorder(BLUE, 2));
        return panel;
    }
    private static void skalakanAnak(java.awt.Container induk, int desainLebar, int desainTinggi) {
        if (induk.getWidth() <= 0 || induk.getHeight() <= 0) {
            return;
        }
        double skalaX = induk.getWidth() / (double) desainLebar;
        double skalaY = induk.getHeight() / (double) desainTinggi;
        for (java.awt.Component anak : induk.getComponents()) {
            if (!(anak instanceof javax.swing.JComponent)) {
                continue;
            }
            javax.swing.JComponent komponen = (javax.swing.JComponent) anak;
            java.awt.Rectangle asal = (java.awt.Rectangle) komponen.getClientProperty("asal");
            if (asal == null) {
                asal = komponen.getBounds();
                komponen.putClientProperty("asal", asal);
            }
            komponen.setBounds(
                    (int) Math.round(asal.x * skalaX),
                    (int) Math.round(asal.y * skalaY),
                    Math.max(1, (int) Math.round(asal.width * skalaX)),
                    Math.max(1, (int) Math.round(asal.height * skalaY)));
        }
    }
    @Override
    public void doLayout() {
        skalakanAnak(this, CONTENT_WIDTH, CONTENT_HEIGHT);
    }
    
    
    
    private JLabel createTitle(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(WHITE);
        label.setFont(new Font("Segoe UI", Font.BOLD, 17));
        return label;
    }

    private void styleInput(JTextField field) {
        field.setBackground(BG);
        field.setForeground(WHITE);
        field.setCaretColor(WHITE);
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setBorder(new LineBorder(BLUE, 2));
    }

    private void styleCombo(JComboBox<String> combo) {
        combo.setBackground(BG);
        combo.setForeground(WHITE);
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
    }

    private void styleButton(JButton button) {
        button.setBackground(new Color(15, 55, 85));
        button.setForeground(YELLOW);
        button.setFont(new Font("Segoe UI", Font.BOLD, 13));
        button.setBorder(new LineBorder(YELLOW, 2));
        button.setFocusPainted(false);
    }
}
