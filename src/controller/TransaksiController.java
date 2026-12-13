package controller;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumn;

import model.Transaksi;
import model.DetailTransaksi;
import skema.transaksi.TransaksiDAO;
import view_admin.transaksi;

import java.util.function.Supplier;

public class TransaksiController {

    private final transaksi view;
    private final TransaksiDAO dao = new TransaksiDAO();

    private List<Transaksi> semuaTransaksi = new ArrayList<>();
    private List<Transaksi> transaksiDitampilkan = new ArrayList<>();

    private final Supplier<Long> actorUserIdSupplier;

    private final Color BG = new Color(5, 18, 38);
    private final Color PANEL = new Color(9, 31, 58);
    private final Color PANEL_DARK = new Color(6, 23, 45);
    private final Color BLUE = new Color(24, 105, 210);
    private final Color YELLOW = new Color(255, 205, 0);
    private final Color WHITE = new Color(235, 244, 255);
    private final Color MUTED = new Color(155, 181, 211);
    private final Color GREEN = new Color(40, 210, 145);
    private final Color ORANGE = new Color(255, 180, 50);

    private JPanel contentPanel;

    private JTable tabelTransaksi;
    private JTable tabelDetail;

    private DefaultTableModel modelTransaksi;
    private DefaultTableModel modelDetail;

    private JTextField fieldSearch;
    private JComboBox<String> filterStatus;

    private JLabel labelTotal;
    private JLabel labelPending;
    private JLabel labelSukses;

    private JLabel labelDetailInfo;

    // ======================================================
    // CONSTRUCTOR
    // ======================================================
    // Tetap mempertahankan constructor lama
    public TransaksiController(transaksi view) {
        this(view, () -> null);
    }

    // Constructor yang menerima ID admin aktif
    public TransaksiController(
            transaksi view,
            Supplier<Long> actorUserIdSupplier) {

        this.view = view;
        this.actorUserIdSupplier = actorUserIdSupplier;

        buatUI();

        view.setTransactionContent(contentPanel);

        muatDataTransaksi();
    }

    // ======================================================
    // MEMBUAT UI
    // ======================================================
    private void buatUI() {

        contentPanel = new JPanel(new BorderLayout(10, 10));
        contentPanel.setBackground(BG);
        contentPanel.setBorder(null);

        contentPanel.add(buatPanelAtas(), BorderLayout.NORTH);
        contentPanel.add(buatPanelTabel(), BorderLayout.CENTER);
    }

    // ======================================================
    // HEADER, SUMMARY, SEARCH, FILTER
    // ======================================================
    private JPanel buatPanelAtas() {

        JPanel atas = new JPanel(new BorderLayout(8, 8));
        atas.setOpaque(false);

        JPanel summary = new JPanel(
                new java.awt.GridLayout(1, 3, 10, 0)
        );
        summary.setOpaque(false);

        labelTotal = new JLabel("0");
        labelPending = new JLabel("0");
        labelSukses = new JLabel("0");

        summary.add(buatCard("TOTAL TRANSAKSI", labelTotal, BLUE));
        summary.add(buatCard("PENDING", labelPending, ORANGE));
        summary.add(buatCard("SUCCESS", labelSukses, GREEN));

        JPanel toolbar = new JPanel(new BorderLayout(8, 0));
        toolbar.setOpaque(false);

        JLabel judul = new JLabel("DATA TRANSAKSI");
        judul.setForeground(WHITE);
        judul.setFont(new Font("SansSerif", Font.BOLD, 15));

        JPanel kanan = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 8, 0)
        );
        kanan.setOpaque(false);

        fieldSearch = new JTextField(18);
        fieldSearch.setPreferredSize(new Dimension(210, 32));
        fieldSearch.setBackground(PANEL_DARK);
        fieldSearch.setForeground(WHITE);
        fieldSearch.setCaretColor(WHITE);

        fieldSearch.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BLUE),
                        BorderFactory.createEmptyBorder(4, 8, 4, 8)
                )
        );

        fieldSearch.setToolTipText(
                "Cari kode transaksi atau pelanggan"
        );

        filterStatus = new JComboBox<>(new String[]{
            "SEMUA STATUS",
            "PENDING",
            "PROCESSING",
            "SUCCESS",
            "FAILED",
            "CANCELLED"
        });

        filterStatus.setPreferredSize(new Dimension(150, 32));
        filterStatus.setBackground(PANEL_DARK);
        filterStatus.setForeground(WHITE);

        JButton tombolRefresh = buatTombol("REFRESH");

        kanan.add(fieldSearch);
        kanan.add(filterStatus);
        kanan.add(tombolRefresh);

        toolbar.add(judul, BorderLayout.WEST);
        toolbar.add(kanan, BorderLayout.EAST);

        atas.add(summary, BorderLayout.NORTH);
        atas.add(toolbar, BorderLayout.SOUTH);

        fieldSearch.getDocument().addDocumentListener(
                new DocumentListener() {

            @Override
            public void insertUpdate(DocumentEvent e) {
                terapkanFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                terapkanFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                terapkanFilter();
            }
        });

        filterStatus.addActionListener(e -> terapkanFilter());

        tombolRefresh.addActionListener(e -> muatDataTransaksi());

        return atas;
    }

    private JPanel buatCard(
            String judul,
            JLabel nilai,
            Color warna) {

        JPanel card = new JPanel(new BorderLayout(5, 5));
        card.setBackground(PANEL);

        card.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(warna, 1),
                        BorderFactory.createEmptyBorder(8, 12, 8, 12)
                )
        );

        JLabel labelJudul = new JLabel(judul);
        labelJudul.setForeground(MUTED);
        labelJudul.setFont(new Font("SansSerif", Font.BOLD, 11));

        nilai.setForeground(warna);
        nilai.setFont(new Font("SansSerif", Font.BOLD, 22));

        card.add(labelJudul, BorderLayout.NORTH);
        card.add(nilai, BorderLayout.CENTER);

        return card;
    }

    private JButton buatTombol(String teks) {

        JButton tombol = new JButton(teks);
        tombol.setBackground(BLUE);
        tombol.setForeground(WHITE);
        tombol.setFocusPainted(false);

        tombol.setBorder(
                BorderFactory.createEmptyBorder(7, 12, 7, 12)
        );

        tombol.setFont(new Font("SansSerif", Font.BOLD, 11));

        tombol.setCursor(
                new java.awt.Cursor(
                        java.awt.Cursor.HAND_CURSOR
                )
        );

        return tombol;
    }

    // ======================================================
    // TABEL TRANSAKSI DAN DETAIL
    // ======================================================
    private JPanel buatPanelTabel() {

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setOpaque(false);

        // ==========================================
        // MODEL TABEL TRANSAKSI
        // ==========================================
        modelTransaksi = new DefaultTableModel(
                new Object[]{
                    "ID",
                    "KODE TRANSAKSI",
                    "PELANGGAN",
                    "TANGGAL",
                    "METODE",
                    "TOTAL",
                    "STATUS",
                    "PEMBAYARAN"
                }, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {

                // Hanya STATUS dan PEMBAYARAN yang bisa diedit
                return column == 6 || column == 7;
            }

            @Override
            public void setValueAt(
                    Object value,
                    int row,
                    int column) {

                if (column != 6 && column != 7) {
                    return;
                }

                if (row < 0 || row >= transaksiDitampilkan.size()) {
                    return;
                }

                Transaksi transaksi = transaksiDitampilkan.get(row);

                String nilaiBaru = value == null
                        ? ""
                        : value.toString();

                String nilaiLama;

                if (column == 6) {
                    nilaiLama = transaksi.getStatus();
                } else {
                    nilaiLama = transaksi.getPaymentStatus();
                }

                // Tidak perlu update jika nilainya sama
                if (nilaiBaru.equals(nilaiLama)) {
                    return;
                }

                // Ambil ID admin yang sedang login
                Long actorUserId = actorUserIdSupplier.get();

                if (actorUserId == null) {

                    JOptionPane.showMessageDialog(
                            view,
                            "Identitas admin tidak ditemukan. Silakan login kembali.",
                            "Akses Ditolak",
                            JOptionPane.WARNING_MESSAGE
                    );

                    return;
                }

                // Catatan otomatis untuk database
                String catatan = column == 6
                        ? "Perubahan status transaksi melalui panel admin"
                        : "Perubahan status pembayaran melalui panel admin";

                try {

                    boolean berhasil;

                    // Update status transaksi
                    if (column == 6) {

                        berhasil = dao.updateStatus(
                                transaksi.getIdTransaksi(),
                                nilaiBaru,
                                actorUserId,
                                catatan
                        );

                    } else {

                        // Update status pembayaran
                        berhasil = dao.updatePaymentStatus(
                                transaksi.getIdTransaksi(),
                                nilaiBaru,
                                actorUserId,
                                catatan
                        );
                    }

                    if (berhasil) {

                        // Update object di memori
                        if (column == 6) {
                            transaksi.setStatus(nilaiBaru);
                        } else {
                            transaksi.setPaymentStatus(nilaiBaru);
                        }

                        // Update tampilan tabel
                        super.setValueAt(nilaiBaru, row, column);

                        // Perbarui summary
                        perbaruiSummary();

                        JOptionPane.showMessageDialog(
                                view,
                                "Data transaksi berhasil diperbarui.",
                                "Berhasil",
                                JOptionPane.INFORMATION_MESSAGE
                        );
                    }

                } catch (SQLException e) {

                    JOptionPane.showMessageDialog(
                            view,
                            "Gagal memperbarui transaksi:\n" + e.getMessage(),
                            "Database Error",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };

        tabelTransaksi = new JTable(modelTransaksi);

        aturTampilanTabel(tabelTransaksi);

        tabelTransaksi.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        // ==========================================
        // PANEL TABEL TRANSAKSI
        // ==========================================
        JScrollPane scrollTransaksi = new JScrollPane(
                tabelTransaksi
        );

        scrollTransaksi.getViewport()
                .setBackground(PANEL_DARK);

        scrollTransaksi.setBorder(
                BorderFactory.createLineBorder(BLUE)
        );

        JPanel panelUtama = new JPanel(
                new BorderLayout(5, 5)
        );

        panelUtama.setOpaque(false);

        JLabel judulTransaksi = new JLabel(
                "DAFTAR TRANSAKSI"
        );

        judulTransaksi.setForeground(YELLOW);

        judulTransaksi.setFont(
                new Font("SansSerif", Font.BOLD, 12)
        );

        panelUtama.add(
                judulTransaksi,
                BorderLayout.NORTH
        );

        panelUtama.add(
                scrollTransaksi,
                BorderLayout.CENTER
        );

        // ==========================================
        // MODEL TABEL DETAIL
        // ==========================================
        modelDetail = new DefaultTableModel(
                new Object[]{
                    "ID DETAIL",
                    "NAMA ITEM",
                    "JENIS ITEM",
                    "JUMLAH",
                    "HARGA SATUAN",
                    "SUBTOTAL"
                }, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tabelDetail = new JTable(modelDetail);

        aturTampilanTabel(tabelDetail);

        // ==========================================
        // PANEL TABEL DETAIL
        // ==========================================
        JScrollPane scrollDetail = new JScrollPane(
                tabelDetail
        );

        scrollDetail.getViewport().setBackground(PANEL_DARK);

        scrollDetail.setBorder(
                BorderFactory.createLineBorder(BLUE)
        );

        JPanel panelDetail = new JPanel(
                new BorderLayout(5, 5)
        );

        panelDetail.setOpaque(false);

        labelDetailInfo = new JLabel(
                "DETAIL ITEM - PILIH TRANSAKSI TERLEBIH DAHULU"
        );

        labelDetailInfo.setForeground(YELLOW);

        labelDetailInfo.setFont(
                new Font("SansSerif", Font.BOLD, 12)
        );

        panelDetail.add(
                labelDetailInfo,
                BorderLayout.NORTH
        );

        panelDetail.add(
                scrollDetail,
                BorderLayout.CENTER
        );

        // ==========================================
        // SPLIT PANEL
        // ==========================================
        JSplitPane split = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                panelUtama,
                panelDetail
        );

        split.setResizeWeight(0.62);
        split.setDividerSize(8);
        split.setBorder(null);
        split.setOpaque(false);

        panel.add(
                split,
                BorderLayout.CENTER
        );

        // ==========================================
        // EVENT PILIH TRANSAKSI
        // ==========================================
        tabelTransaksi.getSelectionModel().addListSelectionListener(e -> {

            if (!e.getValueIsAdjusting()) {

                int baris = tabelTransaksi.getSelectedRow();

                if (baris >= 0) {

                    int modelRow = tabelTransaksi
                            .convertRowIndexToModel(baris);

                    Transaksi dipilih = transaksiDitampilkan.get(
                            modelRow
                    );

                    muatDetailTransaksi(dipilih);
                }
            }
        });

        return panel;
    }

    // ======================================================
    // TAMPILAN TABEL
    // ======================================================
    private void aturTampilanTabel(JTable tabel) {

        tabel.setBackground(PANEL_DARK);
        tabel.setForeground(WHITE);
        tabel.setGridColor(new Color(28, 67, 110));

        tabel.setSelectionBackground(
                new Color(25, 75, 130)
        );

        tabel.setSelectionForeground(WHITE);
        tabel.setRowHeight(29);

        tabel.setFont(
                new Font("SansSerif", Font.PLAIN, 11)
        );

        tabel.setFillsViewportHeight(true);
        tabel.setAutoCreateRowSorter(true);

        JTableHeader header = tabel.getTableHeader();

        header.setBackground(
                new Color(13, 54, 95)
        );

        header.setForeground(YELLOW);

        header.setFont(
                new Font("SansSerif", Font.BOLD, 10)
        );

        header.setPreferredSize(
                new Dimension(0, 32)
        );
    }

    // ======================================================
    // MEMUAT DATA TRANSAKSI
    // ======================================================
    private void muatDataTransaksi() {

        try {

            semuaTransaksi = dao.getAllTransaksi();

            // Pasang dropdown setelah tabel dibuat
            pasangDropdownStatus();

            perbaruiSummary();

            terapkanFilter();

        } catch (SQLException e) {

            JOptionPane.showMessageDialog(
                    view,
                    "Gagal mengambil data transaksi:\n"
                    + e.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // ======================================================
    // SUMMARY
    // ======================================================
    private void perbaruiSummary() {

        int total = semuaTransaksi.size();
        int pending = 0;
        int sukses = 0;

        for (Transaksi t : semuaTransaksi) {

            if ("PENDING".equalsIgnoreCase(t.getStatus())) {
                pending++;
            }

            if ("SUCCESS".equalsIgnoreCase(t.getStatus())) {
                sukses++;
            }
        }

        labelTotal.setText(String.valueOf(total));
        labelPending.setText(String.valueOf(pending));
        labelSukses.setText(String.valueOf(sukses));
    }

    // ======================================================
    // SEARCH DAN FILTER
    // ======================================================
    private void terapkanFilter() {

        if (modelTransaksi == null) {
            return;
        }

        String keyword = fieldSearch.getText()
                .trim()
                .toLowerCase();

        String status = (String) filterStatus.getSelectedItem();

        transaksiDitampilkan.clear();

        modelTransaksi.setRowCount(0);

        for (Transaksi t : semuaTransaksi) {

            boolean cocokSearch
                    = t.getKodeTransaksi() != null
                    && t.getKodeTransaksi()
                            .toLowerCase()
                            .contains(keyword);

            cocokSearch = cocokSearch
                    || (t.getNamaPelanggan() != null
                    && t.getNamaPelanggan()
                            .toLowerCase()
                            .contains(keyword));

            boolean cocokStatus
                    = "SEMUA STATUS".equals(status)
                    || (t.getStatus() != null
                    && t.getStatus().equalsIgnoreCase(status));

            if (cocokSearch && cocokStatus) {

                transaksiDitampilkan.add(t);

                modelTransaksi.addRow(new Object[]{
                    t.getIdTransaksi(),
                    t.getKodeTransaksi(),
                    t.getNamaPelanggan(),
                    formatTanggal(t),
                    t.getNamaMetode(),
                    formatRupiah(t.getTotal()),
                    t.getStatus(),
                    t.getPaymentStatus()
                });
            }
        }

        modelDetail.setRowCount(0);

        labelDetailInfo.setText(
                "DETAIL ITEM - PILIH TRANSAKSI TERLEBIH DAHULU"
        );
    }

    // ======================================================
    // MEMUAT DETAIL TRANSAKSI
    // ======================================================
    private void muatDetailTransaksi(Transaksi transaksi) {

        try {

            modelDetail.setRowCount(0);

            List<DetailTransaksi> detailList
                    = dao.getDetailTransaksi(
                            transaksi.getIdTransaksi()
                    );

            labelDetailInfo.setText(
                    "DETAIL TRANSAKSI: "
                    + transaksi.getKodeTransaksi()
            );

            for (DetailTransaksi d : detailList) {

                modelDetail.addRow(new Object[]{
                    d.getIdDetail(),
                    d.getNamaItem(),
                    d.getJenisItem(),
                    d.getJumlah(),
                    formatRupiah(d.getHargaSatuan()),
                    formatRupiah(d.getSubtotal())
                });
            }

        } catch (SQLException e) {

            JOptionPane.showMessageDialog(
                    view,
                    "Gagal mengambil detail transaksi:\n"
                    + e.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    // ======================================================
    // FORMAT TANGGAL
    // ======================================================
    private String formatTanggal(Transaksi t) {

        if (t.getTanggal() == null) {
            return "-";
        }

        return new SimpleDateFormat(
                "dd-MM-yyyy HH:mm"
        ).format(t.getTanggal());
    }

    // ======================================================
    // FORMAT RUPIAH
    // ======================================================
    private String formatRupiah(BigDecimal nilai) {

        if (nilai == null) {
            nilai = BigDecimal.ZERO;
        }

        NumberFormat format
                = NumberFormat.getCurrencyInstance(
                        new Locale("id", "ID")
                );

        return format.format(nilai);
    }

    // ======================================================
    // DROPDOWN STATUS DAN PEMBAYARAN
    // ======================================================
    private void pasangDropdownStatus() {

        try {

            List<String> daftarStatus = dao.getDaftarStatus();

            List<String> daftarPayment
                    = dao.getDaftarPaymentStatus();

            JComboBox<String> comboStatus
                    = new JComboBox<>(
                            daftarStatus.toArray(new String[0])
                    );

            JComboBox<String> comboPayment
                    = new JComboBox<>(
                            daftarPayment.toArray(new String[0])
                    );

            // Dropdown langsung aktif dengan satu klik
            DefaultCellEditor editorStatus
                    = new DefaultCellEditor(comboStatus);

            editorStatus.setClickCountToStart(1);

            DefaultCellEditor editorPayment
                    = new DefaultCellEditor(comboPayment);

            editorPayment.setClickCountToStart(1);

            // Kolom STATUS
            TableColumn kolomStatus = tabelTransaksi
                    .getColumnModel()
                    .getColumn(6);

            kolomStatus.setCellEditor(editorStatus);

            // Kolom PEMBAYARAN
            TableColumn kolomPayment = tabelTransaksi
                    .getColumnModel()
                    .getColumn(7);

            kolomPayment.setCellEditor(editorPayment);

        } catch (SQLException e) {

            JOptionPane.showMessageDialog(
                    view,
                    "Gagal memuat pilihan status:\n"
                    + e.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }
}
