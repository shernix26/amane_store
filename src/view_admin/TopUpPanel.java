/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JPanel.java to edit this template
 */
package view_admin;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import model.Barang;
import model.Game;
import model.barang_tabel;
/**
 *
 * @author LENOVO
 */
public class TopUpPanel extends javax.swing.JPanel {

    // === TEMA AMANE STORE ===
    private static final Color BG = new Color(3, 17, 39);
    private static final Color PANEL = new Color(4, 27, 59, 225);
    private static final Color BLUE = new Color(0, 145, 255);
    private static final Color YELLOW = new Color(255, 211, 0);
    private static final Color WHITE = new Color(238, 245, 255);
    private static final Color MUTED = new Color(153, 180, 212);
    private static final Color RED = new Color(235, 65, 75);
    private static final Color GREEN = new Color(0, 205, 130);

    private final barang_tabel model;
    private final JTable table;
    private final JTextField txtSearch = new JTextField();
    private final JComboBox<Game> cbFilterGame = new JComboBox<>();
    private final JComboBox<String> cbFilterStatus = new JComboBox<>(new String[]{"Semua Status", "ACTIVE", "INACTIVE"});
    private final JLabel lblInfo = new JLabel("Memuat data...");
    private final TableRowSorter<barang_tabel> sorter;
    private JPanel toolbarPanel;
    private AksiBarang aksi;

    /** Dipanggil panel saat user menekan tombol aksi; diimplementasikan oleh BarangController. */
    public interface AksiBarang {
        void muatUlang();
        void lihat(Barang barang);
        void ubah(Barang barang);
        void hapus(Barang barang);
    }

    /** Dipanggil dialog form saat tombol Simpan ditekan; diimplementasikan oleh BarangController. */
    public interface PenyimpanBarang {
        void simpan(Barang barang) throws SQLException;
    }

    public TopUpPanel() {
        setLayout(new BorderLayout(0, 15));
        setOpaque(false);
        setBorder(new EmptyBorder(12, 12, 12, 12));

        // Toolbar
        toolbarPanel = new JPanel(new GridBagLayout());
        toolbarPanel.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(0, 0, 0, 12);
        c.gridy = 0;
        c.fill = GridBagConstraints.HORIZONTAL;

        txtSearch.setToolTipText("Cari game atau nama produk...");
        styleInput(txtSearch);
        c.gridx = 0; c.weightx = 1; c.gridwidth = 1;
        toolbarPanel.add(txtSearch, c);

        styleCombo(cbFilterGame);
        cbFilterGame.addItem(new Game(0, "Semua Game"));
        c.gridx = 1; c.weightx = 0.25;
        toolbarPanel.add(cbFilterGame, c);

        styleCombo(cbFilterStatus);
        c.gridx = 2; c.weightx = 0.2;
        toolbarPanel.add(cbFilterStatus, c);

        JButton btnTambah = neonButton("+  Tambah Data", YELLOW, YELLOW);
        c.gridx = 3; c.weightx = 0;
        c.insets = new Insets(0, 0, 0, 0);
        toolbarPanel.add(btnTambah, c);

        // Tabel: nama kolom disesuaikan dengan skema SQL
        model = new barang_tabel();
        table = new JTable(model);
        table.setRowHeight(48);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        table.setForeground(WHITE);
        table.setOpaque(false);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(new Color(0, 110, 220, 100));
        table.setSelectionForeground(Color.WHITE);
        table.setFillsViewportHeight(true);
        table.setAutoCreateColumnsFromModel(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        table.setDefaultRenderer(Object.class, new NeonCellRenderer());
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 14));
        table.getTableHeader().setForeground(WHITE);
        table.getTableHeader().setBackground(new Color(5, 48, 100));
        table.getTableHeader().setOpaque(true);
        table.getTableHeader().setPreferredSize(new Dimension(0, 48));
        table.getTableHeader().setBorder(new MatteBorder(0, 0, 2, 0, BLUE));

        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        table.getColumnModel().getColumn(0).setPreferredWidth(55);
        table.getColumnModel().getColumn(1).setPreferredWidth(210);
        table.getColumnModel().getColumn(2).setPreferredWidth(300);
        table.getColumnModel().getColumn(3).setPreferredWidth(110);
        table.getColumnModel().getColumn(4).setPreferredWidth(150);
        table.getColumnModel().getColumn(5).setPreferredWidth(130);
        table.getColumnModel().getColumn(6).setPreferredWidth(140);
        table.getColumnModel().getColumn(7).setPreferredWidth(190);
        table.getColumnModel().getColumn(7).setCellRenderer(new ActionRenderer());
        table.getColumnModel().getColumn(7).setCellEditor(new ActionEditor());

        JScrollPane scroll = new JScrollPane(table);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createLineBorder(BLUE, 1));
        scroll.getViewport().setBackground(new Color(0, 0, 0, 0));
        add(scroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        lblInfo.setForeground(MUTED);
        footer.add(lblInfo, BorderLayout.WEST);
        JButton refresh = neonButton("⟳ Refresh", BLUE, WHITE);
        footer.add(refresh, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        this.btnTambah = btnTambah;
        this.btnRefresh = refresh;
        txtSearch.getDocument().addDocumentListener((SimpleDocumentListener) e -> applyFilter());
        cbFilterGame.addActionListener(e -> applyFilter());
        cbFilterStatus.addActionListener(e -> applyFilter());
    }

    private JButton btnTambah;
    private JButton btnRefresh;

    // ===== Getter untuk controller (BarangController) =====
    public JButton TPget_tambah_btn() { return btnTambah; }
    public JButton TPget_refresh_btn() { return btnRefresh; }

    public void TPset_aksi(AksiBarang aksi) { this.aksi = aksi; }

    // Mengosongkan tabel sebelum data dimuat ulang.
    public void kosongkanTabel() {
        model.setData(new ArrayList<Barang>());
    }

    // Mengisi pilihan filter game dengan data dari database.
    public void setDaftarGame(List<Game> games) {
        cbFilterGame.removeAllItems();
        cbFilterGame.addItem(new Game(0, "Semua Game"));
        for (Game g : games) cbFilterGame.addItem(g);
    }

    // Mengisi tabel dengan data barang dari database.
    public void setDaftarBarang(List<Barang> daftar) {
        model.setData(daftar);
        applyFilter();
    }

    // Mengambil toolbar agar dapat dipasang terpisah di dashboard_admin.
    public JPanel getToolbarPanel() {
        return toolbarPanel;
    }

    public void applyFilter() {
        String q = txtSearch.getText().trim();
        List<RowFilter<Object, Object>> filters = new ArrayList<>();
        if (!q.isEmpty()) filters.add(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(q), 1, 2));
        Game selected = (Game) cbFilterGame.getSelectedItem();
        if (selected != null && selected.getIdGame() != 0) {
            filters.add(new RowFilter<Object, Object>() {
                public boolean include(Entry<?, ?> e) {
                    Barang p = (Barang) e.getValue(7);
                    return p.getIdGame() == selected.getIdGame();
                }
            });
        }
        String status = (String) cbFilterStatus.getSelectedItem();
        if (status != null && !status.equals("Semua Status"))
            filters.add(RowFilter.regexFilter("^" + status + "$", 5));
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
        lblInfo.setText("Menampilkan " + table.getRowCount() + " dari " + model.getRowCount() + " data");
    }

    public void tampilForm(Barang old, List<Game> games, PenyimpanBarang penyimpan) {
        JDialog d = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), old == null ? "Tambah Produk Top Up" : "Edit Produk Top Up", true);
        d.setSize(540, 570);
        d.setLocationRelativeTo(jendela());
        d.setResizable(false);
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBackground(BG);
        root.setBorder(new CompoundBorder(new LineBorder(YELLOW, 2), new EmptyBorder(22, 24, 22, 24)));
        JLabel title = new JLabel(old == null ? "+  TAMBAH PRODUK TOP UP" : "✎  EDIT PRODUK TOP UP");
        title.setForeground(YELLOW); title.setFont(new Font("Segoe UI Symbol", Font.BOLD, 19));
        root.add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout()); form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints(); c.insets = new Insets(7, 4, 7, 4); c.fill = GridBagConstraints.HORIZONTAL;
        JComboBox<Game> game = new JComboBox<>(); for (Game g : games) game.addItem(g); styleCombo(game);
        JTextField nama = new JTextField(); styleInput(nama);
        JTextField nominal = new JTextField(); styleInput(nominal);
        JTextField harga = new JTextField(); styleInput(harga);
        JComboBox<String> status = new JComboBox<>(new String[]{"ACTIVE", "INACTIVE"}); styleCombo(status);
        JTextField sku = new JTextField(); styleInput(sku);
        JTextField providerSku = new JTextField(); styleInput(providerSku);
        JComboBox<String> delivery = new JComboBox<>(new String[]{"MANUAL", "AUTO", "BOTH"}); styleCombo(delivery);
        if (old != null) {
            for (int i=0; i<game.getItemCount(); i++) if (game.getItemAt(i).getIdGame() == old.getIdGame()) game.setSelectedIndex(i);
            nama.setText(old.getNamaBarang()); nominal.setText(String.valueOf(old.getNominal())); harga.setText(old.getHarga().toPlainString());
            status.setSelectedItem(old.getStatus()); sku.setText(old.getSku()); providerSku.setText(old.getProviderSku()); delivery.setSelectedItem(old.getDelivery());
        }
        addField(form, c, 0, "Game", game); addField(form, c, 1, "Nama Produk", nama);
        addField(form, c, 2, "Nominal", nominal); addField(form, c, 3, "Harga (Rp)", harga);
        addField(form, c, 4, "Status", status); addField(form, c, 5, "SKU", sku);
        addField(form, c, 6, "Provider SKU", providerSku); addField(form, c, 7, "Metode Pengiriman", delivery);
        root.add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT)); buttons.setOpaque(false);
        JButton cancel = neonButton("Batal", BLUE, WHITE);
        JButton save = neonButton("Simpan", YELLOW, WHITE);
        buttons.add(cancel); buttons.add(save); root.add(buttons, BorderLayout.SOUTH);
        cancel.addActionListener(e -> d.dispose());
        save.addActionListener(e -> {
            try {
                Game g = (Game) game.getSelectedItem();
                if (g == null) throw new IllegalArgumentException("Game harus dipilih.");
                String n = nama.getText().trim();
                if (n.isEmpty()) throw new IllegalArgumentException("Nama produk wajib diisi.");
                int nom = Integer.parseInt(nominal.getText().trim());
                BigDecimal h = new BigDecimal(harga.getText().trim());
                if (nom < 0 || h.signum() < 0) throw new IllegalArgumentException("Nominal dan harga tidak boleh negatif.");
                Barang baru = new Barang(old == null ? 0 : old.getIdBarang(), g.getIdGame(), g.getNamaGame(), n, nom, h,
                        (String) status.getSelectedItem(), sku.getText().trim(), providerSku.getText().trim(), (String) delivery.getSelectedItem());
                penyimpan.simpan(baru);
                d.dispose(); if (aksi != null) aksi.muatUlang();
            } catch (NumberFormatException ex) { showError("Nominal harus angka bulat dan harga harus angka yang valid."); }
              catch (IllegalArgumentException ex) { showError(ex.getMessage()); }
              catch (SQLException ex) { showError("Gagal menyimpan: " + ex.getMessage()); }
        });
        d.setContentPane(root); d.setVisible(true);
    }
    private java.awt.Window jendela() {
        return SwingUtilities.getWindowAncestor(this);
    }

    public void tampilDetail(Barang p) {
        String info = "ID Barang : " + p.getIdBarang() + "\nGame : " + p.getNamaGame() + "\nNama Produk : " + p.getNamaBarang() +
                "\nNominal : " + p.getNominal() + "\nHarga : " + rupiah(p.getHarga()) + "\nStatus : " + p.getStatus() +
                "\nSKU : " + (p.getSku().isEmpty()?"-":p.getSku()) + "\nProvider SKU : " + (p.getProviderSku().isEmpty()?"-":p.getProviderSku()) + "\nMetode : " + p.getDelivery();
        JTextArea area = new JTextArea(info); area.setEditable(false); area.setOpaque(false); area.setForeground(new Color(20, 28, 45));
        area.setFont(new Font("Segoe UI", Font.PLAIN, 15)); area.setBorder(new EmptyBorder(12,12,12,12));
        JOptionPane.showMessageDialog(jendela(), area, "Detail Produk Top Up", JOptionPane.INFORMATION_MESSAGE);
    }

    // Dialog konfirmasi hapus. Penghapusan data dilakukan oleh BarangController.
    public boolean konfirmasiHapus(Barang p) {
        int confirm = JOptionPane.showConfirmDialog(jendela(),
                "Hapus produk '" + p.getNamaBarang() + "'?",
                "Konfirmasi Hapus",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        return confirm == JOptionPane.YES_OPTION;
    }

    private class ActionRenderer extends JPanel implements TableCellRenderer {
        private final JButton view = smallButton("◉", BLUE), edit = smallButton("✎", YELLOW), del = smallButton("▣", RED);
        ActionRenderer() { setOpaque(false); setLayout(new FlowLayout(FlowLayout.CENTER, 6, 6)); add(view); add(edit); add(del); }
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) { return this; }
    }
    private class ActionEditor extends AbstractCellEditor implements TableCellEditor {
        private final JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 6));
        private final JButton view = smallButton("◉", BLUE), edit = smallButton("✎", YELLOW), del = smallButton("▣", RED);
        private Barang current;
        ActionEditor() {
            panel.setOpaque(false); panel.add(view); panel.add(edit); panel.add(del);
            view.addActionListener(e -> { fireEditingStopped(); if (aksi != null) aksi.lihat(current); });
            edit.addActionListener(e -> { fireEditingStopped(); if (aksi != null) aksi.ubah(current); });
            del.addActionListener(e -> { fireEditingStopped(); if (aksi != null) aksi.hapus(current); });
        }
        public Component getTableCellEditorComponent(JTable t, Object v, boolean s, int r, int c) { current = (Barang)t.getValueAt(r, 7); return panel; }
        public Object getCellEditorValue() { return current; }
    }

    private class NeonCellRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean selected, boolean focus, int row, int col) {
            super.getTableCellRendererComponent(t, value, selected, focus, row, col);
            setForeground(WHITE); setBorder(new EmptyBorder(0, 12, 0, 8));
            setBackground(selected ? new Color(0, 100, 190, 170) : (row % 2 == 0 ? new Color(2, 25, 55, 150) : new Color(4, 39, 78, 115)));
            if (col == 5) setForeground("ACTIVE".equals(value) ? GREEN : new Color(255, 105, 105));
            if (col == 4) setForeground(YELLOW);
            return this;
        }
    }

    private static void addField(JPanel p, GridBagConstraints c, int row, String label, JComponent input) {
        c.gridy = row; c.gridx = 0; c.weightx = 0; c.gridwidth = 1;
        JLabel l = new JLabel(label); l.setForeground(WHITE); l.setFont(new Font("Segoe UI", Font.BOLD, 13)); p.add(l, c);
        c.gridx = 1; c.weightx = 1; p.add(input, c);
    }
    private static void styleInput(JTextField f) {
        f.setBackground(new Color(2, 24, 52)); f.setForeground(WHITE); f.setCaretColor(YELLOW);
        f.setFont(new Font("Segoe UI", Font.PLAIN, 14)); f.setBorder(new CompoundBorder(new LineBorder(BLUE, 1), new EmptyBorder(9, 12, 9, 12)));
        f.setPreferredSize(new Dimension(150, 42));
    }
    private static void styleCombo(JComboBox<?> cb) {
        cb.setBackground(new Color(3, 35, 75)); cb.setForeground(WHITE); cb.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cb.setBorder(new LineBorder(BLUE, 1)); cb.setPreferredSize(new Dimension(150, 42));
    }
    
    private static JButton neonButton(String text, Color border, Color foreground) {
        JButton b = new JButton(text);
        b.setForeground(foreground);
        b.setBackground(new Color(3, 29, 62));
        b.setFont(new Font("Segoe UI Symbol", Font.BOLD, 13));
        b.setFocusPainted(false);
        b.setBorder(new CompoundBorder(new LineBorder(border, 2), new EmptyBorder(9, 15, 9, 15)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }
    private static JButton smallButton(String text, Color color) {
        JButton b = new JButton(text);
        b.setForeground(color);
        b.setBackground(new Color(2, 28, 60));
        b.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 16));
        b.setFocusPainted(false);
        b.setBorder(new LineBorder(color, 2));
        b.setPreferredSize(new Dimension(42, 34));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }
    
    private static String rupiah(BigDecimal n) {
        java.text.NumberFormat f = java.text.NumberFormat.getNumberInstance(new java.util.Locale("id", "ID")); f.setMaximumFractionDigits(0);
        return "Rp " + f.format(n);
    }
    public static void showError(String msg) { JOptionPane.showMessageDialog(null, msg, "AMANE STORE", JOptionPane.ERROR_MESSAGE); }

    @FunctionalInterface private interface SimpleDocumentListener extends javax.swing.event.DocumentListener {
        void update(javax.swing.event.DocumentEvent e);
        @Override default void insertUpdate(javax.swing.event.DocumentEvent e) { update(e); }
        @Override default void removeUpdate(javax.swing.event.DocumentEvent e) { update(e); }
        @Override default void changedUpdate(javax.swing.event.DocumentEvent e) { update(e); }
    }

    // Jalankan class ini langsung untuk preview mandiri.
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("AMANE STORE - Produk Top Up");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(1250, 760); frame.setLocationRelativeTo(null);
            JPanel background = new JPanel(new BorderLayout(0, 15)); background.setBackground(BG);
            TopUpPanel panel = new TopUpPanel();
            new controller.BarangController(panel);
            background.add(panel.getToolbarPanel(), BorderLayout.NORTH);
            background.add(panel, BorderLayout.CENTER);
            frame.setContentPane(background); frame.setVisible(true);
        });
    }
    
}
